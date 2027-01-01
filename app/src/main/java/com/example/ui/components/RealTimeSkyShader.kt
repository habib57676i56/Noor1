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
        uniform float uStormIntensity;
        uniform float uStormFlash;
        uniform float uStrikeX;

        // fp16-safe tiny-constant hash (zero overflow at high fragCoord; used ONLY for pinpoint stars, raindrop seeds & dither)
        float hash21(float2 p) {
            float3 p3 = fract(float3(p.x, p.y, p.x) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, float3(p3.y, p3.z, p3.x) + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        // 100% gridless C-infinity smooth analytic basis (ZERO floor/fract/cells/triangles/seams on ANY GPU or fp16 precision!)
        float trigNoise(float2 p) {
            return (
                0.48 * sin(p.x) * cos(p.y) +
                0.28 * sin(p.x * 1.43 - p.y * 1.17 + 1.9) +
                0.24 * cos(p.x * 0.79 + p.y * 1.61 - 0.7)
            ) * 0.5 + 0.5;
        }

        float noise2(float2 p) {
            return trigNoise(p);
        }

        float fbm4(float2 p) {
            float v = 0.0;
            float a = 0.52;
            float norm = 0.0;
            for (int i = 0; i < 4; i++) {
                v += a * trigNoise(p);
                norm += a;
                float fi = float(i);
                float2 w = p + float2(
                    0.55 * sin(p.y * 1.18 + 1.1 + fi * 0.9),
                    0.55 * cos(p.x * 1.14 - 0.8 + fi * 1.4)
                );
                p = float2(0.78 * w.x - 0.62 * w.y, 0.62 * w.x + 0.78 * w.y) * 1.97 + float2(2.31, 1.77);
                a *= 0.50;
            }
            return v / max(norm, 0.0001);
        }

        float fbm3(float2 p) {
            float v = 0.0;
            float a = 0.52;
            float norm = 0.0;
            for (int i = 0; i < 3; i++) {
                v += a * trigNoise(p);
                norm += a;
                float fi = float(i);
                float2 w = p + float2(
                    0.50 * sin(p.y * 1.21 + 0.7 + fi * 0.8),
                    0.50 * cos(p.x * 1.16 - 0.6 + fi * 1.2)
                );
                p = float2(0.78 * w.x - 0.62 * w.y, 0.62 * w.x + 0.78 * w.y) * 1.97 + float2(1.93, 2.41);
                a *= 0.50;
            }
            return v / max(norm, 0.0001);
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

        // Evaluates the foreground cloud opacity at any sky UV so moonlight/sunlight water reflections accurately dim under drifting clouds
        float sampleCloudOpacityAt(float2 uv, float aspect) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);
            float driftBase = uTime * (0.042 + clamp(uWindSpeed, 0.0, 50.0) * 0.0046 + uStormIntensity * 0.024);
            float yScale = pow(max(hNorm, 0.01), 0.72);
            float2 cloudUv = float2(uv.x * aspect * 2.45 - driftBase + 1.2, yScale * 3.05 + 0.65);
            float warpN = fbm3(cloudUv * 0.56 + float2(driftBase * 0.14, 0.8)) - 0.5;
            float2 warped = cloudUv + float2(warpN * 1.02, warpN * 0.62);
            float cField = fbm4(warped);
            float cDetail = fbm3(warped * 2.55 - float2(driftBase * 0.14, 0.9));
            float cauli = 1.0 - abs(cDetail * 2.0 - 1.0);
            float sculpted = clamp(cField * 0.62 + cDetail * 0.22 + cauli * 0.16, 0.0, 1.0);
            float coverBias = mix(0.62, 0.36, clamp(uCloudCover, 0.0, 1.0));
            float edgeSoft = mix(0.125, 0.155, clamp(uOvercast, 0.0, 1.0));
            float cloudAlpha = smoothstep(coverBias, coverBias + edgeSoft, sculpted);
            cloudAlpha *= smoothstep(0.06, 0.24, hNorm) * (1.0 - smoothstep(0.88, 1.05, hNorm));
            cloudAlpha *= (0.58 + uOvercast * 0.38);
            return clamp(cloudAlpha, 0.0, 0.95);
        }

        float3 renderSkyColumn(float2 uv, float aspect, float isReflection) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);

            // 1. Continuous Rayleigh atmospheric dome gradient + humidity Mie haze
            float skyCurveMid = smoothstep(0.0, 0.52, hNorm);
            float skyCurveTop = smoothstep(0.28, 1.0, hNorm);
            float3 sky = mix(uHorizonColor, uMidColor, skyCurveMid);
            sky = mix(sky, uZenithColor, skyCurveTop);

            // Soft horizon aerial-perspective scattering glow boosted gently by real humidity
            float hazeStrength = (0.14 + uHumidity * 0.18 + uTwilightWeight * 0.20) * (1.0 - uOvercast * 0.32);
            float hazeBand = exp(-hNorm * (4.8 - uHumidity * 1.3));
            sky = mix(sky, uHorizonColor * 1.12 + uSunColor * (0.20 * uTwilightWeight), clamp(hazeBand * hazeStrength, 0.0, 0.62));

            // 1B. Photorealistic Sunrise/Sunset Horizon Fire (afterglow ribbon) + Belt of Venus + Earth's Shadow
            float lowSolarArc = (1.0 - smoothstep(0.03, 0.40, abs(uSolarElev))) * smoothstep(-0.22, -0.02, uSolarElev) * (1.0 - uOvercast * 0.65);
            if (uTwilightWeight > 0.02 || lowSolarArc > 0.02) {
                float twClear = (1.0 - uOvercast * 0.68) * max(uTwilightWeight, lowSolarArc);
                // Blazing golden-coral azimuth fire hugging the horizon right around the rising/setting sun
                float azDelta = (uv.x - uSunPos.x) * aspect * 1.15;
                float azGlow = exp(-(azDelta * azDelta));
                float fireRibbon = exp(-pow(max(0.0001, hNorm / 0.17), 1.65)) * azGlow * twClear;
                float3 fireCore = mix(float3(1.0, 0.40, 0.22), float3(1.0, 0.78, 0.34), exp(-hNorm * 10.0));
                sky += fireCore * (fireRibbon * 0.46);
                // Soft coral-rose panoramic glow spreading across the full horizon crest
                float wideDelta = (hNorm - 0.05) / 0.14;
                float wideHorizonBand = exp(-(wideDelta * wideDelta)) * twClear * 0.22;
                sky += mix(float3(0.98, 0.48, 0.36), uSunColor, 0.42) * wideHorizonBand;

                // Authentic Belt of Venus (rose-lavender anti-solar arch) & Earth's Shadow band opposite low sun
                float antiSunX = clamp(1.0 - uSunPos.x, 0.0, 1.0);
                float oppDelta = (uv.x - antiSunX) * 1.35;
                float oppBias = exp(-(oppDelta * oppDelta));
                float earthShadow = (1.0 - smoothstep(0.0, 0.22, hNorm)) * oppBias * twClear * 0.36;
                float venusDelta = (hNorm - 0.19) / 0.11;
                float venusArch = exp(-(venusDelta * venusDelta)) * oppBias * twClear * 0.26;
                sky = mix(sky, float3(0.08, 0.11, 0.26), earthShadow);
                sky += float3(0.94, 0.54, 0.68) * venusArch;
            }

            // 2. Solar Mie forward scattering halo, crepuscular god-rays & refraction-flattened photosphere disk
            float2 dSun = float2((uv.x - uSunPos.x) * aspect, uv.y - uSunPos.y);
            float sunDist = length(dSun);

            if (uSunVis > 0.01) {
                float clearFactor = 1.0 - uOvercast * 0.60;
                float lowSun = 1.0 - smoothstep(0.02, 0.42, max(uSolarElev, 0.0));
                float broadMie = exp(-sunDist * 2.15) * (0.30 + lowSun * 0.28) * uSunVis * clearFactor;
                float tightCorona = exp(-sunDist * 5.8) * (0.48 + lowSun * 0.26) * uSunVis * clearFactor;
                sky += uSunColor * broadMie;
                sky += mix(uSunColor, float3(1.0, 0.92, 0.70), 0.52) * tightCorona;

                // Soft layered organic crepuscular sunbeams fanning through dawn/dusk mist
                float angle = atan(dSun.y, dSun.x + 0.00001);
                float beamA = pow(max(0.0001, sin(angle * 8.0 + uTime * 0.08) * 0.5 + 0.5), 3.4);
                float beamB = pow(max(0.0001, sin(angle * 15.0 - uTime * 0.05 + 1.4) * 0.5 + 0.5), 4.0);
                float rays = beamA * 0.65 + beamB * 0.35;
                float rayFade = exp(-sunDist * 2.25) * (1.0 - smoothstep(0.0, 0.085, 0.065 - sunDist)) * (0.14 + lowSun * 0.16) * uSunVis * clearFactor;
                sky += mix(uSunColor, float3(1.0, 0.94, 0.78), 0.45) * (rays * rayFade);

                // Authentic atmospheric horizon refraction flattens the rising/setting sun disk slightly vertically
                float flatten = mix(1.24, 1.0, smoothstep(0.02, 0.34, max(uSolarElev, 0.0)));
                float diskDist = length(float2(dSun.x, dSun.y * flatten));
                float sunR = mix(0.124, 0.060, smoothstep(0.02, 0.65, max(uSolarElev, 0.0)));
                float diskEdge = 1.0 - smoothstep(sunR * 0.84, sunR * 1.06, diskDist);
                float radialFrac = clamp(diskDist / max(sunR, 0.001), 0.0, 1.0);
                float3 lowRim = float3(1.0, 0.30, 0.09);
                float3 lowCore = float3(1.0, 0.94, 0.66);
                float3 highRim = float3(1.0, 0.94, 0.74);
                float3 highCore = float3(1.0, 0.995, 0.96);
                float3 limbCol = mix(lowRim, highRim, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float3 coreCol = mix(lowCore, highCore, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float limbFactor = pow(max(0.0001, 1.0 - radialFrac * radialFrac), 0.52);
                float3 sunDiskCol = mix(limbCol, coreCol, limbFactor);
                float diskAlpha = diskEdge * uSunVis * (1.0 - uOvercast * 0.70);
                float rimDelta = (diskDist - sunR * 1.06) / 0.036;
                float rimHaloContrast = exp(-(rimDelta * rimDelta)) * 0.24 * lowSun * uSunVis;
                sky = mix(sky, sky * 0.80 + float3(1.0, 0.34, 0.10) * 0.22, rimHaloContrast * clearFactor);
                sky = mix(sky, sunDiskCol, diskAlpha);
            }

            // 3. Night Starfield + Diagonal Milky Way Galactic Band (strictly behind drifting clouds!)
            if (uStarVis > 0.01 && isReflection < 0.5) {
                float clearSky = 1.0 - uOvercast * 0.88;
                float mwCoord = (uv.x * 0.68 + uv.y * 0.73) - 0.62;
                float mwBand = exp(-mwCoord * mwCoord * 36.0) * uMilkyWayVis * clearSky * smoothstep(0.06, 0.34, hNorm);
                float mwNoise = fbm3(float2(uv.x * 3.8 + uv.y * 1.9, uv.y * 3.4 - 1.1));
                float mwDust = smoothstep(0.42, 0.84, mwNoise);
                float3 mwColor = mix(float3(0.30, 0.44, 0.76), float3(0.72, 0.74, 0.84), smoothstep(0.50, 0.82, mwNoise));
                sky += mwColor * (mwBand * mwDust * 0.085);

                float2 sGrid = float2(uv.x * 46.0 * aspect, uv.y * 24.0);
                float2 sCell = floor(sGrid);
                float2 sLocal = fract(sGrid) - 0.5;
                float rnd = hash21(sCell);
                if (rnd > 0.82) {
                    float2 jOff = (float2(hash21(sCell + 3.1), hash21(sCell + 7.7)) - 0.5) * 0.68;
                    float d = length(sLocal - jOff);
                    float sz = mix(0.045, 0.115, smoothstep(0.88, 0.995, rnd));
                    float starDot = 1.0 - smoothstep(0.0, max(0.001, sz), d);
                    float airMass = 1.0 - smoothstep(0.08, 0.85, hNorm);
                    float twFreq = 1.6 + fract(rnd * 17.0) * 2.8 + airMass * 1.8;
                    float twDepth = 0.18 + airMass * 0.38;
                    float twWave = sin(uTime * twFreq + rnd * 62.8);
                    float twinkle = clamp(1.0 - twDepth * 0.5 + twDepth * 0.5 * twWave, 0.32, 1.15);
                    float gateStart = clamp(uv.y * 0.88, 0.0, 0.90);
                    float altGate = smoothstep(gateStart, min(1.0, gateStart + 0.28), uStarVis);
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
                float phaseAng = uMoonPhase * 6.2831853;
                float fullWeight = smoothstep(0.68, 0.96, uMoonIllum);
                // Screen-space sunlit direction matches normal.y flip (-lUv.y)
                float2 sun2d = normalize(float2(sin(phaseAng), -0.09));
                float2 moonDir = dMoon / max(mDist, 0.0001);
                float litSideBias = smoothstep(-0.32, 0.68, dot(moonDir, sun2d));
                // Asymmetric glow on crescent/quarter/gibbous (ZERO white donut halo around dark side!), symmetric 360° on Full Moon
                float dirGlowWeight = mix(litSideBias, 1.0, fullWeight);

                // Soft atmospheric moonlight aureole (zero blinding white blowout!)
                float mGlow = exp(-mDist * 3.8) * (0.04 + uMoonIllum * 0.09) * mix(0.42, 1.0, dirGlowWeight) * uMoonVis * moonClear;
                sky += float3(0.76, 0.86, 1.0) * mGlow;

                if (uDrawMoon > 0.5) {
                    float moonR = 0.056;
                    // Smooth Gaussian corona hugging gently outside the sunlit lunar limb (zero ring discontinuity!)
                    float coronaDelta = (mDist - moonR * 1.01) / 0.042;
                    float coronaMask = smoothstep(moonR * 0.92, moonR * 1.08, mDist);
                    float innerCorona = exp(-(coronaDelta * coronaDelta)) * coronaMask * dirGlowWeight * smoothstep(0.02, 0.16, uMoonIllum) * (0.05 + uMoonIllum * 0.14) * uMoonVis * (1.0 - uOvercast * 0.45);
                    sky += float3(0.94, 0.95, 0.92) * innerCorona;

                    if (mDist < moonR * 1.12) {
                        float edge = 1.0 - smoothstep(moonR * 0.90, moonR * 1.02, mDist);
                        float2 lUv = dMoon / moonR;
                        float r2 = dot(lUv, lUv);
                        float nz = sqrt(max(0.0, 1.0 - r2));
                        float3 normal = float3(lUv.x, -lUv.y, nz);

                        // Exact synodic phase sun vector: 0.0=New, 0.25=FirstQ(right lit), 0.5=Full, 0.75=LastQ(left lit)
                        float3 sunDir = normalize(float3(sin(phaseAng), 0.09, -cos(phaseAng)));
                        float ndl = dot(normal, sunDir);
                        // Silky feathered lunar terminator avoids any sharp phase crack across the sphere
                        float lit = smoothstep(-0.08, 0.24, ndl);
                        // Gentle realistic soft brightness roll-off across lit lunar surface
                        float shade = pow(max(0.0001, clamp(ndl, 0.0, 1.0)), 0.36);

                        // Procedural near-side lunar maria (basalt plains) + highland contrast
                        float mariaN = fbm3(lUv * 2.15 + float2(1.4, -0.8));
                        float mariaDetail = fbm3(lUv * 5.2 + float2(-2.1, 3.3));
                        float mariaMask = smoothstep(0.42, 0.68, mariaN) * (0.65 + 0.35 * mariaDetail);
                        float3 highlandCol = float3(0.98, 0.96, 0.89);
                        float3 mariaCol = float3(0.70, 0.68, 0.62);
                        float3 litAlbedo = mix(highlandCol, mariaCol, mariaMask * 0.48);

                        // Soft limb darkening on sunlit hemisphere
                        float limb = pow(max(0.0001, nz), 0.28);
                        float3 litSide = litAlbedo * (0.76 + 0.24 * shade) * (0.76 + 0.24 * limb);

                        // Delicate barely-there Earthshine so the unlit side melts seamlessly into the real sky
                        float3 earthshineTint = mix(sky * 1.04, float3(0.20, 0.29, 0.46), 0.35) * (0.92 - mariaMask * 0.14);
                        float skyLum = dot(sky, float3(0.299, 0.587, 0.114));
                        float earthshineOp = mix(0.24, 0.05, clamp(skyLum * 2.6, 0.0, 1.0));
                        float moonBlendOp = edge * uMoonVis * (1.0 - uOvercast * 0.15);
                        float3 darkMerged = mix(sky, earthshineTint, earthshineOp * moonBlendOp * (1.0 - isReflection * 0.70));
                        float3 litMerged = mix(sky, litSide, moonBlendOp);
                        sky = mix(darkMerged, litMerged, lit);
                    }
                }
            }

            // 4A. High-altitude wispy cirrus streaks catching alpenglow rose-gold sunlight (passes IN FRONT of Moon & stars!)
            float driftBase = uTime * (0.042 + clamp(uWindSpeed, 0.0, 50.0) * 0.0046 + uStormIntensity * 0.024);
            float2 cirrusWarp = float2(0.0, fbm3(float2(uv.x * aspect * 1.6 - driftBase * 0.22, uv.y * 2.8)) - 0.5);
            float2 cirrusUv = float2(uv.x * aspect * 2.85 - driftBase * 0.42 + 0.5, uv.y * 6.4 + 1.2) + cirrusWarp * 0.55;
            float cirrusMask = fbm3(cirrusUv) * smoothstep(0.24, 0.95, hNorm);
            cirrusMask = smoothstep(0.58 - uCloudCover * 0.15, 0.82, cirrusMask) * (0.26 + lowSolarArc * 0.22 + uOvercast * 0.10) * (1.0 - uStormIntensity * 0.55);
            float3 cirrusCol = mix(uHorizonColor, uSunColor, 0.42 + uTwilightWeight * 0.38);
            if (lowSolarArc > 0.02) {
                float3 alpenglow = mix(float3(1.0, 0.44, 0.42), float3(1.0, 0.78, 0.38), exp(-sunDist * 1.6));
                cirrusCol = mix(cirrusCol, alpenglow, lowSolarArc * 0.78);
            }
            if (uSolarElev < -0.12) {
                float moonCirrusProx = exp(-mDist * 3.0) * uMoonVis * (0.35 + 0.65 * uMoonIllum);
                cirrusCol = mix(float3(0.20, 0.31, 0.52), float3(0.68, 0.78, 0.92), moonCirrusProx * 0.42);
            }
            sky = mix(sky, cirrusCol, cirrusMask * (0.48 + 0.52 * max(max(uSunVis, lowSolarArc * 0.9), uMoonVis * 0.72)));

            // 4B. Far background cloud shelf drifting slower (~54% speed) with soft aerial perspective for true 3D depth
            float moonLightMixShared = (1.0 - smoothstep(-0.18, -0.02, uSolarElev)) * clamp(uMoonVis, 0.0, 1.0);
            float2 activeLightPos = mix(uSunPos, uMoonPos, moonLightMixShared);
            float2 dLight = float2((activeLightPos.x - uv.x) * aspect, activeLightPos.y - uv.y);
            float activeDist = length(dLight);
            float2 toLight = normalize(dLight + float2(0.0001, 0.0001));
            float sunProx = exp(-sunDist * 1.75);
            float moonProx = exp(-activeDist * 2.5) * moonLightMixShared;
            float rainDarkMix = clamp(uRainIntensity * 0.75 + uStormIntensity * 0.85, 0.0, 1.0);
            float stormFlashActive = clamp(uStormIntensity * uStormFlash, 0.0, 1.0);
            float2 strikeVec = float2((uv.x - uStrikeX) * aspect, uv.y - 0.27);
            float strikeDist2 = dot(strikeVec, strikeVec);
            float sheetBurst = exp(-strikeDist2 * 9.5) * stormFlashActive;

            float farYScale = pow(max(hNorm, 0.01), 0.78);
            float2 farUv = float2(uv.x * aspect * 3.10 - driftBase * 0.54 + 4.3, farYScale * 3.65 + 2.1);
            float farWarp = fbm3(farUv * 0.50 + float2(driftBase * 0.08, 1.6)) - 0.5;
            float2 farWarpedUv = farUv + float2(farWarp * 0.82, farWarp * 0.48);
            float farField = fbm3(farWarpedUv);
            float farBias = mix(0.64, 0.39, clamp(uCloudCover, 0.0, 1.0));
            float farAlpha = smoothstep(farBias, farBias + 0.20, farField);
            farAlpha *= smoothstep(0.05, 0.28, hNorm) * (1.0 - smoothstep(0.84, 1.02, hNorm));
            farAlpha *= (0.42 + uOvercast * 0.22);
            if (farAlpha > 0.01) {
                float farLight = clamp((farField - fbm3(farWarpedUv + toLight * 0.16 + float2(0.0, -0.10))) * 2.2 + 0.56, 0.0, 1.0);
                float3 farShadow = mix(uMidColor * 0.72, float3(0.16, 0.21, 0.29), rainDarkMix * 0.80);
                float3 farLit = mix(mix(uHorizonColor, float3(0.96, 0.96, 0.98), 0.48), float3(0.32, 0.38, 0.48), rainDarkMix * 0.78);
                if (lowSolarArc > 0.02) {
                    farShadow = mix(farShadow, float3(0.34, 0.20, 0.34), lowSolarArc * 0.58);
                    farLit = mix(farLit, mix(float3(1.0, 0.56, 0.38), float3(1.0, 0.80, 0.48), sunProx), lowSolarArc * 0.65);
                }
                if (uSolarElev < -0.08) {
                    float nightMix = 1.0 - smoothstep(-0.34, -0.08, uSolarElev);
                    farShadow = mix(farShadow, uZenithColor * 0.98 + float3(0.02, 0.03, 0.06), nightMix * 0.88);
                    farLit = mix(farLit, mix(float3(0.28, 0.40, 0.60), float3(0.68, 0.78, 0.94), moonProx), nightMix * 0.85);
                }
                float3 farCol = mix(farShadow, farLit, farLight);
                farCol += float3(0.76, 0.85, 1.0) * (sheetBurst * 0.52 * smoothstep(0.12, 0.70, farAlpha));
                sky = mix(sky, farCol, clamp(farAlpha, 0.0, 0.62));
            }

            // 5. Foreground sculpted cauliflower cumulus & towering storm cumulonimbus (100% gridless C-infinity volumetric math)
            float yScale = pow(max(hNorm, 0.01), 0.72);
            float2 cloudUv = float2(uv.x * aspect * 2.45 - driftBase + 1.2, yScale * 3.05 + 0.65);
            float warpN = fbm3(cloudUv * 0.56 + float2(driftBase * 0.14, 0.8)) - 0.5;
            float2 warpedCloudUv = cloudUv + float2(warpN * 1.02, warpN * 0.62);
            float cField = fbm4(warpedCloudUv);
            float cDetail = fbm3(warpedCloudUv * 2.55 - float2(driftBase * 0.14, 0.9));
            float cauli = 1.0 - abs(cDetail * 2.0 - 1.0);
            float sculptedField = clamp(cField * 0.62 + cDetail * 0.22 + cauli * 0.16, 0.0, 1.0);
            float coverBias = mix(0.62, 0.36, clamp(uCloudCover, 0.0, 1.0));
            float edgeSoft = mix(0.125, 0.155, clamp(uOvercast, 0.0, 1.0));
            float cloudAlpha = smoothstep(coverBias, coverBias + edgeSoft, sculptedField);
            cloudAlpha *= smoothstep(0.06, 0.24, hNorm) * (1.0 - smoothstep(0.88, 1.05, hNorm));
            cloudAlpha *= (0.58 + uOvercast * 0.38);

            // Subtle diagonal rain curtain / virga shafts dropping below thickest live rain & storm clouds
            if (uRainIntensity > 0.22 && hNorm < 0.56) {
                float virgaBand = smoothstep(0.0, 0.26, hNorm) * (1.0 - smoothstep(0.24, 0.56, hNorm));
                float virgaX = uv.x * aspect * 7.8 + hNorm * 1.65 - driftBase * 0.95;
                float virgaPattern = smoothstep(0.36, 0.78, fbm3(float2(virgaX, hNorm * 1.6 + uTime * 0.28)));
                float virgaOp = virgaBand * virgaPattern * clamp((uRainIntensity - 0.18) * 0.42 + uStormIntensity * 0.14, 0.0, 0.34);
                float3 virgaCol = mix(float3(0.24, 0.30, 0.38), float3(0.07, 0.10, 0.15), 1.0 - smoothstep(-0.22, 0.14, uSolarElev));
                sky = mix(sky, virgaCol, virgaOp);
            }

            if (cloudAlpha > 0.01) {
                // Strong directional 3D self-shadowing: sample toward active light + slight upward sky-dome bias for plump crowns
                float2 lightStep = toLight * 0.28 + float2(0.0, -0.18);
                float cLightMacro = fbm4(warpedCloudUv + lightStep);
                float cLightFine = fbm3((warpedCloudUv + lightStep * 0.75) * 2.55 - float2(driftBase * 0.14, 0.9));
                float cLight = cLightMacro * 0.72 + cLightFine * 0.28;
                float crownLift = smoothstep(0.18, 0.66, hNorm) * 0.22;
                float lightSample = clamp((sculptedField - cLight) * 3.15 + 0.44 + crownLift, 0.0, 1.0);
                // Deep interior ambient occlusion along thick shaded bellies
                float bellyAO = smoothstep(0.0, 0.48, hNorm) * 0.18 + 0.82;

                // Weather-adaptive color ramps: bright crisp sunlit cotton -> pewter rain -> brooding charcoal-indigo storm
                float3 clearShadow = mix(uMidColor * 0.56, float3(0.46, 0.56, 0.72), 0.35);
                float3 clearLit = mix(float3(1.0, 0.99, 0.97), uSunColor, clamp(0.16 + uTwilightWeight * 0.72, 0.0, 1.0));
                float3 rainShadow = float3(0.14, 0.18, 0.25);
                float3 rainLit = float3(0.46, 0.52, 0.60);
                float3 stormShadow = float3(0.055, 0.072, 0.115);
                float3 stormLit = float3(0.21, 0.26, 0.34);

                float3 cShadow = mix(clearShadow, rainShadow, clamp(uRainIntensity * 0.85 + uOvercast * 0.42, 0.0, 1.0));
                float3 cLit = mix(clearLit, rainLit, clamp(uRainIntensity * 0.85 + uOvercast * 0.46, 0.0, 1.0));
                cShadow = mix(cShadow, stormShadow, clamp(uStormIntensity * 0.92, 0.0, 1.0));
                cLit = mix(cLit, stormLit, clamp(uStormIntensity * 0.90, 0.0, 1.0));

                if (lowSolarArc > 0.02) {
                    float twAtten = 1.0 - rainDarkMix * 0.65;
                    float3 twShadow = mix(float3(0.24, 0.12, 0.28), float3(0.46, 0.18, 0.30), sunProx * 0.65);
                    float3 twFireBelly = mix(float3(1.0, 0.40, 0.22), float3(1.0, 0.80, 0.36), clamp(sunProx * 1.2, 0.0, 1.0));
                    cShadow = mix(cShadow, twShadow, lowSolarArc * 0.72 * twAtten);
                    cLit = mix(cLit, twFireBelly, lowSolarArc * 0.84 * twAtten);
                }
                if (uSolarElev < -0.08) {
                    float nightMix = 1.0 - smoothstep(-0.34, -0.08, uSolarElev);
                    float3 nightShadow = mix(uZenithColor * 0.88 + float3(0.02, 0.03, 0.06), float3(0.03, 0.04, 0.07), uStormIntensity);
                    float3 nightLit = mix(float3(0.32, 0.45, 0.66), float3(0.84, 0.91, 1.0), moonProx * (1.0 - uStormIntensity * 0.65));
                    cShadow = mix(cShadow, nightShadow, nightMix);
                    cLit = mix(cLit, nightLit, nightMix);
                }

                float3 cloudColor = mix(cShadow * bellyAO, cLit, lightSample);

                // Beer-Lambert sunlit silver lining on thin outer cauliflower crests
                float thinEdge = 1.0 - smoothstep(0.28, 0.82, sculptedField);
                float silverPow = exp(-sunDist * 2.0) * thinEdge * (0.68 + lowSolarArc * 0.34) * max(uSunVis, lowSolarArc * 0.85) * (1.0 - rainDarkMix * 0.72);
                cloudColor += mix(uSunColor, float3(1.0, 0.96, 0.88), 0.35) * silverPow;

                if (lowSolarArc > 0.02) {
                    float underBelly = smoothstep(0.04, 0.50, uv.y) * clamp(1.0 - sculptedField * 0.72, 0.0, 1.0);
                    float3 bellyGlow = mix(float3(1.0, 0.34, 0.22), float3(1.0, 0.72, 0.28), sunProx);
                    cloudColor += bellyGlow * (underBelly * lowSolarArc * (0.28 + 0.38 * sunProx) * (1.0 - rainDarkMix * 0.72));
                }

                // Delicate silver-blue moonlight lining on thin night cloud edges (no blowout)
                float moonSilverBacklit = exp(-mDist * 4.8) * uMoonVis * uMoonIllum * (0.06 + 0.14 * thinEdge) * (1.0 - uOvercast * 0.55);
                cloudColor += float3(0.76, 0.86, 1.0) * (moonProx * thinEdge * 0.18 * (1.0 - uOvercast * 0.58) + moonSilverBacklit);

                // Internal volumetric sheet-lightning scattering bursting from INSIDE the thick storm deck!
                if (stormFlashActive > 0.01) {
                    float thickMask = smoothstep(0.16, 0.74, cloudAlpha);
                    float internalCore = exp(-strikeDist2 * 14.0) * (0.55 + 0.45 * cauli);
                    float wideBounce = exp(-strikeDist2 * 3.8) * thinEdge * 0.65;
                    cloudColor += mix(float3(0.68, 0.82, 1.0), float3(0.95, 0.98, 1.0), clamp(internalCore, 0.0, 1.0))
                        * ((internalCore * 1.15 + wideBounce * 0.42) * thickMask * stormFlashActive);
                }

                float maxCloudOp = mix(0.90, 0.97, clamp(uOvercast + uStormIntensity * 0.2, 0.0, 1.0));
                sky = mix(sky, cloudColor, clamp(cloudAlpha * (1.0 + uOvercast * 0.32), 0.0, maxCloudOp));
            }

            // 6. Subtle overcast haze + synchronized ambient lightning lift during live thunderstorms
            if (uOvercast > 0.01) {
                float stormNight = 1.0 - smoothstep(-0.3, 0.2, uSolarElev);
                float3 stormTint = mix(float3(0.18, 0.24, 0.32), float3(0.05, 0.08, 0.14), stormNight);
                sky = mix(sky, stormTint, uOvercast * 0.40 * smoothstep(0.0, 0.85, 1.0 - uv.y));
            }
            if (stormFlashActive > 0.01) {
                float ambientStrike = exp(-strikeDist2 * 2.2) * stormFlashActive * 0.26 + stormFlashActive * 0.09;
                sky += float3(0.76, 0.87, 1.0) * ambientStrike;
            }

            return sky;
        }

        half4 main(float2 fragCoord) {
            float2 res = max(uResolution, float2(1.0, 1.0));
            float2 uv = fragCoord / res;
            float aspect = res.x / res.y;

            if (uv.y <= uHorizonY) {
                float3 skyCol = renderSkyColumn(uv, aspect, 0.0);
                // Ultra-subtle screen-space dither eliminates 8-bit gradient banding lines across twilight skies
                float dither = (hash21(fragCoord) - 0.5) * 0.0045;
                return half4(clamp(skyCol + dither, 0.0, 1.0), 1.0);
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
                float glintNoise = trigNoise(float2(uv.x * (42.0 + rainAmt * 26.0) + 0.6 * sin(uv.y * 65.0) + uTime * 0.85 * windFactor, uv.y * (95.0 + rainAmt * 42.0) - uTime * (2.2 + rainAmt * 1.8)));
                float glitterCrests = pow(max(0.0001, clamp((waveA * 0.45 + waveB * 0.30 + glintNoise * 0.55) * 0.78 + 0.22, 0.0, 1.0)), mix(3.2, 2.2, rainAmt));
                float ribbonSpread = mix(mix(22.0, 7.5, depth), mix(12.5, 4.4, depth), rainAmt);
                float baseRibbon = exp(-pillarDist * ribbonSpread) * (1.0 - depth * 0.34);
                float crispSparkles = exp(-pillarDist * (ribbonSpread * 0.70)) * glitterCrests * (1.15 - depth * 0.22);

                float3 pColor = mix(float3(0.84, 0.91, 1.0), uSunColor, useSun);
                float3 glintCore = mix(float3(0.95, 0.98, 1.0), mix(float3(1.0, 0.95, 0.78), float3(1.0, 0.80, 0.44), uTwilightWeight * 0.65), useSun);
                float lightStrength = max(uSunVis, uMoonVis * (0.45 + uMoonIllum * 0.45)) * bodyTransmission * (1.0 - uOvercast * 0.38);

                // Boost warm molten solar glitter path on sea waves during Sunrise/Sunset for dramatic real-photo contrast
                float twilightSunPathBoost = 1.0 + uTwilightWeight * useSun * 0.42;
                col += pColor * (baseRibbon * mix(0.26, 0.16, rainAmt) * lightStrength * twilightSunPathBoost);
                col += glintCore * (crispSparkles * (0.58 + rainAmt * 0.14) * lightStrength * twilightSunPathBoost);

                // Raindrop impact rings catch razor-sharp ambient sky + specular lunar/solar reflections!
                if (rainAmt > 0.01) {
                    float ambientSkyBoost = 0.28 + 0.72 * exp(-pillarDist * 4.5) * max(lightStrength, 0.22);
                    float3 ringHighlight = mix(float3(0.68, 0.78, 0.90), glintCore, clamp(exp(-pillarDist * 6.0) * lightStrength, 0.0, 1.0));
                    col += ringHighlight * (rainCrest * 0.44 * ambientSkyBoost);
                    // Subtle sea-surface rain spray mist hovering right at the shoreline edge
                    float spray = exp(-depth * 8.5) * rainAmt * (0.14 + 0.08 * trigNoise(float2(uv.x * 18.0 - uTime * 0.9, uTime * 0.5)));
                    col = mix(col, mix(float3(0.55, 0.66, 0.78), pColor, 0.25 * lightStrength), spray);
                }

                // Synchronized electric water mirror reflection directly below live thunderstorm lightning strikes
                float waterFlash = clamp(uStormIntensity * uStormFlash, 0.0, 1.0);
                if (waterFlash > 0.01) {
                    float strikeDX = abs(uv.x + rippleX * 1.8 - uStrikeX);
                    float strikeRibbon = exp(-strikeDX * mix(16.0, 6.2, depth)) * (0.85 - depth * 0.22);
                    col += mix(float3(0.66, 0.82, 1.0), float3(0.96, 0.99, 1.0), clamp(glitterCrests, 0.0, 1.0))
                        * ((strikeRibbon * (0.48 + 0.55 * glitterCrests) + 0.14 * (1.0 - depth)) * waterFlash);
                }

                float wDither = (hash21(fragCoord + 17.3) - 0.5) * 0.0040;
                return half4(clamp(col + wDither, 0.0, 1.0), 1.0);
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
        drawMoon: Boolean = true,
        stormIntensity: Float = 0f,
        stormFlash: Float = 0f,
        strikeXNorm: Float = 0.5f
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
                drawMoon = drawMoon,
                stormIntensity = stormIntensity,
                stormFlash = stormFlash,
                strikeXNorm = strikeXNorm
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
        drawMoon: Boolean,
        stormIntensity: Float,
        stormFlash: Float,
        strikeXNorm: Float
    ): Boolean {
        val shader = (cachedShader as? RuntimeShader) ?: runCatching {
            RuntimeShader(AGSL_SKY_SOURCE).also { cachedShader = it }
        }.getOrElse { err ->
            android.util.Log.w("RealTimeSkyShader", "AGSL compile failed on API ${Build.VERSION.SDK_INT}", err)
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
            shader.setFloatUniform("uStormIntensity", stormIntensity.coerceIn(0f, 1f))
            shader.setFloatUniform("uStormFlash", stormFlash.coerceIn(0f, 1f))
            shader.setFloatUniform("uStrikeX", strikeXNorm.coerceIn(0.10f, 0.90f))

            drawScope.drawRect(brush = ShaderBrush(shader))
            true
        }.getOrElse { err ->
            android.util.Log.w("RealTimeSkyShader", "AGSL draw skipped on API ${Build.VERSION.SDK_INT}", err)
            false
        }
    }
}
