package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Real-time GPU atmospheric physics sky shader (Android 13+ / API 33+ AGSL RuntimeShader).
 *
 * Computes per-pixel:
 * - Continuous Rayleigh & Mie atmospheric scattering tied to the exact live solar position
 * - Belt-of-Venus rose-lavender dawn/dusk horizon glow with zero prayer-boundary jumps
 * - Multi-octave drifting volumetric cumulus & wispy cirrus clouds driven by live cloud cover & wind speed
 * - Directional solar silver-lining & warm underbelly lighting on every cloud bank
 * - Subtle crepuscular light shafts, soft flattened solar photosphere & atmospheric corona
 * - Altitude-gated pinpoint spectral stars & diagonal Milky Way galactic dust band at night
 * - Real-time rippled water mirror reflection below the horizon line matching the sky & sun above
 *
 * Automatically degrades cleanly to the continuous Canvas renderer on API < 33 or headless environments.
 */
internal object RealTimeSkyShaderEngine {

    // Clean, GPU-fast AGSL sky + volumetric cloud + lunar occlusion + starfield + rain-reactive rippled water mirror shader
    private const val AGSL_SKY_SOURCE = """
        uniform float2 uResolution;
        uniform float2 uSunPos;
        uniform float2 uMoonPos;
        uniform float uSolarElev;
        uniform float uTime;
        uniform float uCloudCover;
        uniform float uWindSpeed;
        uniform float uHumidity;
        uniform float uHorizonY;
        uniform float3 uZenithColor;
        uniform float3 uMidColor;
        uniform float3 uHorizonColor;
        uniform float3 uSunColor;
        uniform float uStarVis;
        uniform float uMilkyWayVis;
        uniform float uSunVis;
        uniform float uMoonVis;
        uniform float uMoonPhase;
        uniform float uMoonIllum;
        uniform float uDrawMoon;
        uniform float uRainIntensity;
        uniform float uTwilightWeight;
        uniform float uOvercast;

        float hash21(float2 p) {
            p = fract(p * float2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise2(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + float2(1.0, 0.0));
            float c = hash21(i + float2(0.0, 1.0));
            float d = hash21(i + float2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float fbm4(float2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += a * noise2(p);
                p = p * 2.04 + float2(17.1, 31.7);
                a *= 0.5;
            }
            return v;
        }

        float fbm3(float2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 3; i++) {
                v += a * noise2(p);
                p = p * 2.12 + float2(9.3, 14.7);
                a *= 0.5;
            }
            return v;
        }

        // Single procedural cell layer of expanding concentric raindrop impact ripples on water
        float3 rainRippleLayer(float2 p, float t, float seedOffset) {
            float2 cell = floor(p);
            float2 f = fract(p);
            float h1 = hash21(cell + float2(seedOffset, seedOffset * 1.73));
            float h2 = hash21(cell + float2(seedOffset * 2.31, 4.17));
            float2 center = float2(0.22 + h1 * 0.56, 0.22 + h2 * 0.56);
            float life = fract(t * (0.85 + h1 * 0.55) + h2 * 7.13);
            float2 dv = f - center;
            float dist = length(dv);
            float ringR = life * 0.52;
            float band = dist - ringR;
            // Expanding damped wave packet (main crest + trailing harmonic)
            float env = exp(-band * band * 95.0) * (1.0 - life) * smoothstep(0.0, 0.08, life);
            float wave = sin(band * 56.0) * env;
            float2 dir = dv / max(dist, 0.001);
            float2 grad = dir * (cos(band * 56.0) * env);
            return float3(grad, max(0.0, wave));
        }

        // Evaluates the cloud opacity at any sky UV so moonlight/sunlight water reflections accurately dim under drifting clouds
        float sampleCloudOpacityAt(float2 uv, float aspect) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);
            float driftBase = uTime * (0.012 + clamp(uWindSpeed, 0.0, 50.0) * 0.0014);
            float persp = 1.0 / max(hNorm + 0.20, 0.20);
            float2 cloudUv = float2((uv.x - 0.5) * aspect * persp * 0.62 - driftBase, persp * 0.46 + 2.4);
            float cField = fbm4(cloudUv);
            float coverBias = mix(0.62, 0.30, clamp(uCloudCover, 0.0, 1.0));
            float cloudAlpha = smoothstep(coverBias, coverBias + 0.28, cField);
            cloudAlpha *= smoothstep(0.0, 0.18, hNorm) * (1.0 - smoothstep(0.86, 1.05, hNorm));
            cloudAlpha *= (0.46 + uOvercast * 0.44);
            return clamp(cloudAlpha, 0.0, 0.90);
        }

        float3 renderSkyColumn(float2 uv, float aspect, float isReflection) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);

            // 1. Continuous Rayleigh atmospheric dome gradient + humidity Mie haze
            float skyCurveMid = smoothstep(0.0, 0.52, hNorm);
            float skyCurveTop = smoothstep(0.28, 1.0, hNorm);
            float3 sky = mix(uHorizonColor, uMidColor, skyCurveMid);
            sky = mix(sky, uZenithColor, skyCurveTop);

            // Soft horizon aerial-perspective scattering glow boosted gently by real humidity
            float hazeStrength = (0.14 + uHumidity * 0.18 + uTwilightWeight * 0.14) * (1.0 - uOvercast * 0.35);
            float hazeBand = exp(-hNorm * (5.2 - uHumidity * 1.4));
            sky = mix(sky, uHorizonColor * 1.08 + uSunColor * (0.14 * uTwilightWeight), clamp(hazeBand * hazeStrength, 0.0, 0.56));

            // 1B. Authentic Belt of Venus (rose-lavender anti-solar arch) & Earth's Shadow band opposite low sun
            if (uTwilightWeight > 0.02) {
                float antiSunX = clamp(1.0 - uSunPos.x, 0.0, 1.0);
                float oppBias = exp(-pow((uv.x - antiSunX) * 1.35, 2.0));
                float twClear = (1.0 - uOvercast * 0.70) * uTwilightWeight;
                float earthShadow = (1.0 - smoothstep(0.0, 0.22, hNorm)) * oppBias * twClear * 0.34;
                float venusArch = exp(-pow((hNorm - 0.19) / 0.11, 2.0)) * oppBias * twClear * 0.22;
                sky = mix(sky, float3(0.09, 0.13, 0.26), earthShadow);
                sky += float3(0.92, 0.56, 0.68) * venusArch;
            }

            // 2. Solar Mie forward scattering halo & realistic limb-darkened photosphere disk
            float2 dSun = float2((uv.x - uSunPos.x) * aspect, uv.y - uSunPos.y);
            float sunDist = length(dSun);

            if (uSunVis > 0.01) {
                float clearFactor = 1.0 - uOvercast * 0.62;
                float lowSun = 1.0 - smoothstep(0.02, 0.42, max(uSolarElev, 0.0));
                float broadMie = exp(-sunDist * 2.55) * (0.28 + lowSun * 0.18) * uSunVis * clearFactor;
                float tightCorona = exp(-sunDist * 6.8) * (0.48 + lowSun * 0.16) * uSunVis * clearFactor;
                sky += uSunColor * broadMie;
                sky += mix(uSunColor, float3(1.0, 0.94, 0.76), 0.55) * tightCorona;

                float angle = atan(dSun.y, dSun.x);
                float rays = pow(max(0.0, sin(angle * 7.0 + uTime * 0.14) * 0.5 + 0.5), 3.0);
                float rayFade = exp(-sunDist * 3.0) * (1.0 - smoothstep(0.0, 0.09, 0.075 - sunDist)) * 0.15 * uSunVis * clearFactor;
                sky += mix(uSunColor, float3(1.0, 0.96, 0.84), 0.5) * (rays * rayFade);

                float flatten = mix(1.16, 1.0, smoothstep(0.02, 0.36, max(uSolarElev, 0.0)));
                float diskDist = length(float2(dSun.x, dSun.y * flatten));
                float sunR = mix(0.118, 0.060, smoothstep(0.02, 0.65, max(uSolarElev, 0.0)));
                float diskEdge = 1.0 - smoothstep(sunR * 0.84, sunR * 1.06, diskDist);
                float radialFrac = clamp(diskDist / max(sunR, 0.001), 0.0, 1.0);
                float3 lowRim = float3(1.0, 0.38, 0.10);
                float3 lowCore = float3(1.0, 0.92, 0.62);
                float3 highRim = float3(1.0, 0.94, 0.74);
                float3 highCore = float3(1.0, 0.995, 0.96);
                float3 limbCol = mix(lowRim, highRim, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float3 coreCol = mix(lowCore, highCore, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float limbFactor = pow(max(0.0001, 1.0 - radialFrac * radialFrac), 0.55);
                float3 sunDiskCol = mix(limbCol, coreCol, limbFactor);
                float diskAlpha = diskEdge * uSunVis * (1.0 - uOvercast * 0.72);
                float rimHaloContrast = exp(-pow((diskDist - sunR * 1.05) / 0.032, 2.0)) * 0.18 * lowSun * uSunVis;
                sky = mix(sky, sky * 0.82 + float3(0.95, 0.30, 0.08) * 0.16, rimHaloContrast * clearFactor);
                sky = mix(sky, sunDiskCol, diskAlpha);
            }

            // 3. Night Starfield + Diagonal Milky Way Galactic Band (strictly behind drifting clouds!)
            if (uStarVis > 0.01 && isReflection < 0.5) {
                float clearSky = 1.0 - uOvercast * 0.88;
                float mwCoord = (uv.x * 0.68 + uv.y * 0.73) - 0.62;
                float mwBand = exp(-mwCoord * mwCoord * 24.0) * uMilkyWayVis * clearSky * smoothstep(0.02, 0.32, hNorm);
                float mwNoise = fbm3(float2(uv.x * 5.0 + uv.y * 2.2, uv.y * 4.5 - 1.3));
                float mwDust = smoothstep(0.30, 0.82, mwNoise);
                float3 mwColor = mix(float3(0.45, 0.62, 0.95), float3(0.95, 0.86, 0.78), smoothstep(0.45, 0.75, mwNoise));
                sky += mwColor * (mwBand * mwDust * 0.24);

                float2 sGrid = float2(uv.x * 46.0 * aspect, uv.y * 24.0);
                float2 sCell = floor(sGrid);
                float2 sLocal = fract(sGrid) - 0.5;
                float rnd = hash21(sCell);
                if (rnd > 0.82) {
                    float2 jOff = (float2(hash21(sCell + 3.1), hash21(sCell + 7.7)) - 0.5) * 0.68;
                    float d = length(sLocal - jOff);
                    float sz = mix(0.045, 0.115, smoothstep(0.88, 0.995, rnd));
                    float starDot = smoothstep(sz, 0.0, d);
                    float airMass = 1.0 - smoothstep(0.08, 0.85, hNorm);
                    float twFreq = 1.6 + fract(rnd * 17.0) * 2.8 + airMass * 1.8;
                    float twDepth = 0.18 + airMass * 0.38;
                    float twWave = sin(uTime * twFreq + rnd * 62.8);
                    float twinkle = clamp(1.0 - twDepth * 0.5 + twDepth * 0.5 * twWave, 0.32, 1.15);
                    float altGate = smoothstep(uv.y * 0.88, min(1.0, uv.y * 0.88 + 0.28), uStarVis);
                    float3 sTint = mix(float3(0.80, 0.90, 1.0), float3(1.0, 0.92, 0.76), fract(rnd * 31.3));
                    float3 chromShift = mix(float3(0.88, 0.94, 1.0), float3(1.0, 0.84, 0.70), clamp(twWave * 0.5 + 0.5, 0.0, 1.0));
                    sTint = mix(sTint, sTint * chromShift, airMass * 0.38);
                    sky += sTint * (starDot * twinkle * altGate * clearSky * uStarVis * 0.94);
                }
            }

            // 3B. Physical Astronomical Moon Sphere (strictly BEHIND cirrus, volumetric cumulus clouds, & storm veil!)
            // Because it renders inside renderSkyColumn, both sky clouds AND the sea reflection occlude it accurately!
            float2 dMoon = float2((uv.x - uMoonPos.x) * aspect, uv.y - uMoonPos.y);
            float mDist = length(dMoon);
            if (uMoonVis > 0.01) {
                float moonClear = 1.0 - uOvercast * 0.58;
                // Wide atmospheric moonlight aureole
                float mGlow = exp(-mDist * 3.2) * (0.12 + uMoonIllum * 0.12) * uMoonVis * moonClear;
                sky += float3(0.76, 0.86, 1.0) * mGlow;

                if (uDrawMoon > 0.5) {
                    float moonR = 0.056;
                    // Subtle warm-silver corona right around the limb
                    float innerCorona = exp(-pow(max(0.0, mDist - moonR * 0.85) / 0.036, 2.0)) * (0.20 + uMoonIllum * 0.22) * uMoonVis * (1.0 - uOvercast * 0.45);
                    sky += float3(0.95, 0.94, 0.86) * innerCorona;

                    if (mDist < moonR * 1.12) {
                        float edge = 1.0 - smoothstep(moonR * 0.91, moonR * 1.03, mDist);
                        float2 lUv = dMoon / moonR;
                        float r2 = dot(lUv, lUv);
                        float nz = sqrt(max(0.0, 1.0 - r2));
                        float3 normal = float3(lUv.x, -lUv.y, nz);

                        // Exact synodic phase sun vector: 0.0=New, 0.25=FirstQ(right lit), 0.5=Full, 0.75=LastQ(left lit)
                        float phaseAng = uMoonPhase * 6.2831853;
                        float3 sunDir = normalize(float3(sin(phaseAng), 0.09, -cos(phaseAng)));
                        float ndl = dot(normal, sunDir);
                        float lit = smoothstep(-0.04, 0.14, ndl);
                        // Gentle realistic soft brightness roll-off across lit lunar surface
                        float shade = pow(max(0.0001, clamp(ndl, 0.0, 1.0)), 0.32);

                        // Procedural near-side lunar maria (basalt plains) + highland contrast
                        float mariaN = fbm3(lUv * 2.15 + float2(1.4, -0.8));
                        float mariaDetail = fbm3(lUv * 5.2 + float2(-2.1, 3.3));
                        float mariaMask = smoothstep(0.42, 0.68, mariaN) * (0.65 + 0.35 * mariaDetail);
                        float3 highlandCol = float3(0.99, 0.96, 0.87);
                        float3 mariaCol = float3(0.68, 0.65, 0.58);
                        float3 litAlbedo = mix(highlandCol, mariaCol, mariaMask * 0.52);

                        // Soft limb darkening on sunlit sphere + cool Da Vinci Earthshine on dark side
                        float limb = pow(max(0.0001, nz), 0.24);
                        float3 darkSide = mix(float3(0.06, 0.11, 0.20), float3(0.14, 0.22, 0.38), limb) * (0.85 - mariaMask * 0.25);
                        float3 litSide = litAlbedo * (0.78 + 0.28 * shade) * (0.72 + 0.28 * limb);
                        float3 moonCol = mix(darkSide, litSide, lit);
                        sky = mix(sky, moonCol, edge * uMoonVis * (1.0 - uOvercast * 0.15));
                    }
                }
            }

            // 4. High-altitude wispy cirrus streaks catching directional sunlight/moonlight (passes IN FRONT of Moon & stars!)
            float driftBase = uTime * (0.012 + clamp(uWindSpeed, 0.0, 50.0) * 0.0014);
            float2 cirrusUv = float2(uv.x * aspect * 2.2 - driftBase * 0.45, uv.y * 7.5 + 1.2);
            float cirrusMask = fbm3(cirrusUv) * smoothstep(0.24, 0.92, hNorm);
            cirrusMask = smoothstep(0.54 - uCloudCover * 0.18, 0.86, cirrusMask) * (0.30 + uOvercast * 0.18);
            float3 cirrusCol = mix(uHorizonColor, uSunColor, 0.42 + uTwilightWeight * 0.35);
            if (uSolarElev < -0.10) {
                float moonCirrusProx = exp(-mDist * 2.6) * uMoonVis;
                cirrusCol = mix(float3(0.28, 0.42, 0.66), float3(0.84, 0.91, 1.0), moonCirrusProx * 0.78);
            }
            sky = mix(sky, cirrusCol, cirrusMask * (0.45 + 0.55 * max(uSunVis, uMoonVis * 0.72)));

            // 5. Perspective-projected drifting volumetric cumulus cloud deck (physically OCCLUDES Sun, Moon, & Stars!)
            float persp = 1.0 / max(hNorm + 0.20, 0.20);
            float2 cloudUv = float2((uv.x - 0.5) * aspect * persp * 0.62 - driftBase, persp * 0.46 + 2.4);
            float cField = fbm4(cloudUv);
            float coverBias = mix(0.62, 0.28, clamp(uCloudCover, 0.0, 1.0));
            float cloudAlpha = smoothstep(coverBias, coverBias + 0.26, cField);
            cloudAlpha *= smoothstep(0.0, 0.16, hNorm) * (1.0 - smoothstep(0.88, 1.06, hNorm));
            cloudAlpha *= (0.48 + uOvercast * 0.44);

            if (cloudAlpha > 0.01) {
                float moonLightMix = smoothstep(-0.02, -0.18, uSolarElev) * clamp(uMoonVis, 0.0, 1.0);
                float2 activeLightPos = mix(uSunPos, uMoonPos, moonLightMix);
                float2 dLight = float2((activeLightPos.x - uv.x) * aspect, activeLightPos.y - uv.y);
                float activeDist = length(dLight);
                float2 toLight = normalize(dLight + float2(0.0001, 0.0001));
                float cLight = fbm4(cloudUv + toLight * 0.14);
                float lightSample = clamp((cField - cLight) * 2.35 + 0.52, 0.0, 1.0);
                float sunProx = exp(-sunDist * 1.9);
                float moonProx = exp(-activeDist * 2.5) * moonLightMix;

                float3 cShadow = mix(uMidColor * 0.50, float3(0.14, 0.19, 0.28), uOvercast * 0.78);
                float3 cLit = mix(float3(1.0, 0.99, 0.96), uSunColor, clamp(0.28 + uTwilightWeight * 0.68, 0.0, 1.0));
                if (uSolarElev < -0.06) {
                    float nightMix = smoothstep(-0.06, -0.32, uSolarElev);
                    cShadow = mix(cShadow, uZenithColor * 0.92 + float3(0.02, 0.03, 0.06), nightMix);
                    cLit = mix(cLit, mix(float3(0.36, 0.50, 0.72), float3(0.88, 0.93, 1.0), moonProx), nightMix);
                }
                float3 cloudColor = mix(cShadow, cLit, lightSample);
                // Warm golden/peach forward-scattering silver lining near the sun
                cloudColor += uSunColor * (sunProx * (1.0 - smoothstep(0.2, 0.85, cField)) * 0.58 * uSunVis * (1.0 - uOvercast * 0.55));
                // Authentic translucent silver-blue moonlight halo lighting the thin edges of night clouds drifting across the moon!
                float thinEdge = 1.0 - smoothstep(0.30, 0.82, cField);
                float moonSilverBacklit = exp(-mDist * 4.2) * uMoonVis * (0.36 + 0.42 * thinEdge) * (1.0 - uOvercast * 0.48);
                cloudColor += float3(0.82, 0.90, 1.0) * (moonProx * thinEdge * 0.44 * (1.0 - uOvercast * 0.55) + moonSilverBacklit);
                // Higher max opacity during overcast/rain so thick clouds genuinely conceal the moon
                float maxCloudOp = mix(0.88, 0.96, uOvercast);
                sky = mix(sky, cloudColor, clamp(cloudAlpha * (1.0 + uOvercast * 0.35), 0.0, maxCloudOp));
            }

            // 6. Subtle overcast veil for rainy/stormy live weather conditions (dims moon behind thick storm haze)
            if (uOvercast > 0.01) {
                float3 stormTint = mix(float3(0.18, 0.24, 0.32), float3(0.05, 0.08, 0.14), smoothstep(0.2, -0.3, uSolarElev));
                sky = mix(sky, stormTint, uOvercast * 0.44 * smoothstep(0.0, 0.85, 1.0 - uv.y));
            }

            return sky;
        }

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;
            float aspect = res.x / res.y;

            if (uv.y <= uHorizonY) {
                float3 skyCol = renderSkyColumn(uv, aspect, 0.0);
                return half4(clamp(skyCol, 0.0, 1.0), 1.0);
            } else {
                // Real-time perspective water surface reacting to BOTH wind AND live rainfall!
                float depth = clamp((uv.y - uHorizonY) / max(1.0 - uHorizonY, 0.01), 0.0, 1.0);
                float windFactor = 0.75 + clamp(uWindSpeed, 0.0, 50.0) * 0.018;
                float rainAmt = clamp(uRainIntensity, 0.0, 1.0);

                // Base swells + rain-roughened choppy capillary cross-waves
                float rippleX = sin(uv.y * (145.0 + rainAmt * 65.0) - uTime * (2.2 * windFactor + rainAmt * 1.1)) * (0.004 + depth * (0.012 + rainAmt * 0.014))
                              + sin(uv.y * 290.0 + uTime * (1.4 + rainAmt * 1.6) + uv.x * (24.0 + rainAmt * 38.0)) * (0.002 + depth * (0.005 + rainAmt * 0.009));

                float2 rainGrad = float2(0.0, 0.0);
                float rainCrest = 0.0;
                if (rainAmt > 0.01) {
                    // 2 staggered perspective-foreshortened raindrop impact grids (tighter near horizon, wide oval rings close up)
                    float perspY = pow(max(depth, 0.02), 0.68) * 11.5;
                    float2 rp1 = float2(uv.x * aspect * 14.0, perspY);
                    float2 rp2 = float2(uv.x * aspect * 22.0 + 3.7, perspY * 1.55 + 1.9);
                    float3 r1 = rainRippleLayer(rp1, uTime * (0.95 + rainAmt * 0.75), 1.0);
                    float3 r2 = rainRippleLayer(rp2, uTime * (1.15 + rainAmt * 0.90), 5.3);
                    rainGrad = (r1.xy + r2.xy * 0.85) * rainAmt;
                    rainCrest = clamp((r1.z + r2.z * 0.9) * rainAmt, 0.0, 1.0);
                    rippleX += rainGrad.x * (0.016 + depth * 0.026);
                }

                float reflYOffset = rainGrad.y * (0.010 + depth * 0.024) * rainAmt;
                float2 reflUv = float2(clamp(uv.x + rippleX, 0.0, 1.0), clamp(uHorizonY - depth * uHorizonY * 0.82 + reflYOffset, 0.02, uHorizonY - 0.004));
                float3 refl = renderSkyColumn(reflUv, aspect, 1.0);

                // Gentle multi-sample vertical reflection softening during rain (rough water blurs sharp mirror shapes)
                if (rainAmt > 0.05) {
                    float2 reflUvBlur = float2(clamp(reflUv.x - rainGrad.x * 0.018, 0.0, 1.0), clamp(reflUv.y - 0.024 * rainAmt, 0.02, uHorizonY - 0.004));
                    refl = mix(refl, renderSkyColumn(reflUvBlur, aspect, 1.0), 0.35 * rainAmt);
                }

                // Water body absorption tint deepens slightly under overcast rain skies while preserving bright crest glints
                float3 waterTint = mix(uMidColor * 0.38, uZenithColor * 0.28, depth);
                waterTint = mix(waterTint, waterTint * 0.72 + float3(0.03, 0.05, 0.08), rainAmt * 0.55);
                float3 col = mix(refl * (0.74 - rainAmt * 0.14), waterTint, 0.34 + depth * 0.30);

                // Determine active celestial reflector (Sun by day, Moon by night) and dim it accurately when clouds cross it!
                float useSun = step(uMoonVis, uSunVis);
                float2 activePos = mix(uMoonPos, uSunPos, useSun);
                float cloudOccAtBody = sampleCloudOpacityAt(clamp(activePos, float2(0.01, 0.01), float2(0.99, uHorizonY - 0.01)), aspect);
                float bodyTransmission = 1.0 - cloudOccAtBody * 0.78;

                float pillarTargetX = activePos.x;
                float pillarDist = abs(uv.x + rippleX * 2.1 - pillarTargetX);

                // Natural Cox-Munk glitter path: widens and shatters dramatically under rain-roughened capillary waves
                float waveA = sin(uv.y * (195.0 + rainAmt * 70.0) - uTime * (2.6 * windFactor + rainAmt * 1.4) + sin(uv.x * (38.0 + rainAmt * 35.0) + uTime * 0.9));
                float waveB = sin(uv.y * 340.0 + uTime * (1.9 * windFactor + rainAmt * 1.5) - uv.x * (62.0 + rainAmt * 42.0));
                float glintNoise = noise2(float2(uv.x * (58.0 + rainAmt * 36.0) + uTime * 0.35 * windFactor, uv.y * (145.0 + rainAmt * 60.0) - uTime * (1.8 + rainAmt * 1.6)));
                float glitterCrests = pow(max(0.0001, clamp((waveA * 0.45 + waveB * 0.30 + glintNoise * 0.55) * 0.78 + 0.22, 0.0, 1.0)), mix(3.2, 2.2, rainAmt));
                float ribbonSpread = mix(mix(22.0, 7.5, depth), mix(12.5, 4.4, depth), rainAmt);
                float baseRibbon = exp(-pillarDist * ribbonSpread) * (1.0 - depth * 0.34);
                float crispSparkles = exp(-pillarDist * (ribbonSpread * 0.70)) * glitterCrests * (1.15 - depth * 0.22);

                float3 pColor = mix(float3(0.84, 0.91, 1.0), uSunColor, useSun);
                float3 glintCore = mix(float3(0.95, 0.98, 1.0), float3(1.0, 0.96, 0.80), useSun);
                float lightStrength = max(uSunVis, uMoonVis * (0.45 + uMoonIllum * 0.45)) * bodyTransmission * (1.0 - uOvercast * 0.38);

                col += pColor * (baseRibbon * mix(0.24, 0.16, rainAmt) * lightStrength);
                col += glintCore * (crispSparkles * (0.56 + rainAmt * 0.14) * lightStrength);

                // Raindrop impact rings catch razor-sharp ambient sky + specular lunar/solar reflections!
                if (rainAmt > 0.01) {
                    float ambientSkyBoost = 0.28 + 0.72 * exp(-pillarDist * 4.5) * max(lightStrength, 0.22);
                    float3 ringHighlight = mix(float3(0.68, 0.78, 0.90), glintCore, clamp(exp(-pillarDist * 6.0) * lightStrength, 0.0, 1.0));
                    col += ringHighlight * (rainCrest * 0.44 * ambientSkyBoost);
                    // Subtle sea-surface rain spray mist hovering right at the shoreline edge
                    float spray = exp(-depth * 8.5) * rainAmt * (0.14 + 0.08 * noise2(float2(uv.x * 18.0 - uTime * 0.9, uTime * 0.5)));
                    col = mix(col, mix(float3(0.55, 0.66, 0.78), pColor, 0.25 * lightStrength), spray);
                }

                return half4(clamp(col, 0.0, 1.0), 1.0);
            }
        }
    """

    @Volatile
    private var cachedShader: Any? = null

    @Volatile
    private var shaderInitFailed: Boolean = false

    fun isSupported(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !shaderInitFailed

    /**
     * Draws the GPU atmospheric sky + live clouds + cloud-occluded moon + stars + rain-reactive rippled water mirror.
     * Returns true if rendered via AGSL RuntimeShader; false if caller should use Canvas fallback.
     */
    fun drawGpuAtmosphericSky(
        drawScope: DrawScope,
        skyState: ContinuousSkyState,
        sunPos: Offset,
        moonPos: Offset,
        timeSeconds: Float,
        cloudCoverFraction: Float,
        windSpeedKmh: Float,
        humidityFraction: Float,
        overcastFraction: Float,
        zenithColor: Color,
        midColor: Color,
        horizonColor: Color,
        sunColor: Color,
        horizonYFrac: Float = 0.80f,
        rainIntensity: Float = 0f,
        moonPhaseFraction: Float = 0.5f,
        moonIllumination: Float = 1f,
        drawMoon: Boolean = true
    ): Boolean {
        if (!isSupported()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            drawWithRuntimeShaderApi33(
                drawScope = drawScope,
                skyState = skyState,
                sunPos = sunPos,
                moonPos = moonPos,
                timeSeconds = timeSeconds,
                cloudCoverFraction = cloudCoverFraction,
                windSpeedKmh = windSpeedKmh,
                humidityFraction = humidityFraction,
                overcastFraction = overcastFraction,
                zenithColor = zenithColor,
                midColor = midColor,
                horizonColor = horizonColor,
                sunColor = sunColor,
                horizonYFrac = horizonYFrac,
                rainIntensity = rainIntensity,
                moonPhaseFraction = moonPhaseFraction,
                moonIllumination = moonIllumination,
                drawMoon = drawMoon
            )
        } else {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun drawWithRuntimeShaderApi33(
        drawScope: DrawScope,
        skyState: ContinuousSkyState,
        sunPos: Offset,
        moonPos: Offset,
        timeSeconds: Float,
        cloudCoverFraction: Float,
        windSpeedKmh: Float,
        humidityFraction: Float,
        overcastFraction: Float,
        zenithColor: Color,
        midColor: Color,
        horizonColor: Color,
        sunColor: Color,
        horizonYFrac: Float,
        rainIntensity: Float,
        moonPhaseFraction: Float,
        moonIllumination: Float,
        drawMoon: Boolean
    ): Boolean {
        val shader = (cachedShader as? RuntimeShader) ?: runCatching {
            RuntimeShader(AGSL_SKY_SOURCE).also { cachedShader = it }
        }.getOrElse {
            shaderInitFailed = true
            return false
        }

        val w = drawScope.size.width.coerceAtLeast(1f)
        val h = drawScope.size.height.coerceAtLeast(1f)
        return runCatching {
            shader.setFloatUniform("uResolution", w, h)
            shader.setFloatUniform("uSunPos", (sunPos.x / w).coerceIn(-0.4f, 1.4f), (sunPos.y / h).coerceIn(-0.4f, 1.3f))
            shader.setFloatUniform("uMoonPos", (moonPos.x / w).coerceIn(-0.4f, 1.4f), (moonPos.y / h).coerceIn(-0.4f, 1.3f))
            shader.setFloatUniform("uSolarElev", skyState.solarElevation.coerceIn(-1f, 1f))
            shader.setFloatUniform("uTime", timeSeconds)
            shader.setFloatUniform("uCloudCover", cloudCoverFraction.coerceIn(0f, 1f))
            shader.setFloatUniform("uWindSpeed", windSpeedKmh.coerceIn(0f, 60f))
            shader.setFloatUniform("uHumidity", humidityFraction.coerceIn(0f, 1f))
            shader.setFloatUniform("uHorizonY", horizonYFrac.coerceIn(0.60f, 0.92f))
            shader.setFloatUniform("uZenithColor", zenithColor.red, zenithColor.green, zenithColor.blue)
            shader.setFloatUniform("uMidColor", midColor.red, midColor.green, midColor.blue)
            shader.setFloatUniform("uHorizonColor", horizonColor.red, horizonColor.green, horizonColor.blue)
            shader.setFloatUniform("uSunColor", sunColor.red, sunColor.green, sunColor.blue)
            shader.setFloatUniform("uStarVis", skyState.starVisibility.coerceIn(0f, 1f))
            shader.setFloatUniform("uMilkyWayVis", skyState.milkyWayAlpha.coerceIn(0f, 1f))
            shader.setFloatUniform("uSunVis", skyState.sunVisibility.coerceIn(0f, 1f))
            shader.setFloatUniform("uMoonVis", skyState.moonVisibility.coerceIn(0f, 1f))
            shader.setFloatUniform("uMoonPhase", moonPhaseFraction.coerceIn(0f, 1f))
            shader.setFloatUniform("uMoonIllum", moonIllumination.coerceIn(0f, 1f))
            shader.setFloatUniform("uDrawMoon", if (drawMoon) 1f else 0f)
            shader.setFloatUniform("uRainIntensity", rainIntensity.coerceIn(0f, 1f))
            shader.setFloatUniform("uTwilightWeight", skyState.twilightWeight.coerceIn(0f, 1f))
            shader.setFloatUniform("uOvercast", overcastFraction.coerceIn(0f, 1f))

            drawScope.drawRect(brush = ShaderBrush(shader))
            true
        }.getOrElse {
            shaderInitFailed = true
            false
        }
    }
}
