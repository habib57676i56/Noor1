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
        uniform float uLunarEclipseMag;
        uniform float uLunarEclipseProgress;
        uniform float uSolarEclipseMag;
        uniform float uSolarEclipseProgress;
        uniform float uSolarEclipseAnnular;

        // fp16-safe tiny-constant hash (used for pinpoint stars, raindrop seeds & dither)
        float hash21(float2 p) {
            float3 p3 = fract(float3(p.x, p.y, p.x) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, float3(p3.y, p3.z, p3.x) + 1.37);
            return fract((p3.x + p3.y) * p3.z);
        }

        // fp16-safe unit-sphere gradient vector hash (stays bounded in [-1, 1] with ~194 unique directions even on mediump GPUs!)
        float2 grad2(float2 p) {
            float a = p.x * 1.73 + p.y * 2.41;
            float b = p.x * 2.89 - p.y * 1.37;
            float s1 = sin(a);
            float s2 = cos(b);
            return float2(sin(s1 * 3.1 + s2 * 2.3), cos(s2 * 2.9 - s1 * 3.7));
        }

        // C2-continuous Quintic Perlin Gradient Noise (organic isotropic cotton cloud puffs, zero block seams!)
        float gnoise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
            float va = dot(grad2(i), f);
            float vb = dot(grad2(i + float2(1.0, 0.0)), f - float2(1.0, 0.0));
            float vc = dot(grad2(i + float2(0.0, 1.0)), f - float2(0.0, 1.0));
            float vd = dot(grad2(i + float2(1.0, 1.0)), f - float2(1.0, 1.0));
            return clamp(mix(mix(va, vb, u.x), mix(vc, vd, u.x), u.y) * 0.72 + 0.5, 0.0, 1.0);
        }

        // Pure gridless C-infinity smooth basis kept for Milky Way dust & continuous water/spray shimmer
        float trigNoise(float2 p) {
            return (
                0.48 * sin(p.x) * cos(p.y) +
                0.28 * sin(p.x * 1.43 - p.y * 1.17 + 1.9) +
                0.24 * cos(p.x * 0.79 + p.y * 1.61 - 0.7)
            ) * 0.5 + 0.5;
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

        // High-detail 6-octave photographic cumulus FBM with gentle cauliflower billow puffing on mid octaves
        float cloudFbm6(float2 p) {
            float v = 0.0;
            float a = 0.50;
            float norm = 0.0;
            for (int i = 0; i < 6; i++) {
                float n = gnoise(p);
                if (i == 1 || i == 2) {
                    float billow = 1.0 - abs(n * 2.0 - 1.0);
                    n = mix(n, billow * 0.90, 0.28);
                }
                v += a * n;
                norm += a;
                p = float2(0.80 * p.x - 0.60 * p.y, 0.60 * p.x + 0.80 * p.y) * 2.03 + float2(3.17, 1.93);
                a *= 0.50;
            }
            return v / max(norm, 0.0001);
        }

        float cloudFbm4(float2 p) {
            float v = 0.0;
            float a = 0.50;
            float norm = 0.0;
            for (int i = 0; i < 4; i++) {
                float n = gnoise(p);
                if (i == 1 || i == 2) {
                    float billow = 1.0 - abs(n * 2.0 - 1.0);
                    n = mix(n, billow * 0.90, 0.28);
                }
                v += a * n;
                norm += a;
                p = float2(0.80 * p.x - 0.60 * p.y, 0.60 * p.x + 0.80 * p.y) * 2.03 + float2(3.17, 1.93);
                a *= 0.50;
            }
            return v / max(norm, 0.0001);
        }

        float cloudFbm3(float2 p) {
            float v = 0.0;
            float a = 0.52;
            float norm = 0.0;
            for (int i = 0; i < 3; i++) {
                v += a * gnoise(p);
                norm += a;
                p = float2(0.80 * p.x - 0.60 * p.y, 0.60 * p.x + 0.80 * p.y) * 2.03 + float2(3.17, 1.93);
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

        // Evaluates foreground cloud opacity at any sky UV so moonlight/sunlight water reflections accurately dim under drifting clouds
        float sampleCloudOpacityAt(float2 uv, float aspect) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);
            float drift = (uTime - floor(uTime / 1800.0) * 1800.0) * (0.040 + clamp(uWindSpeed, 0.0, 50.0) * 0.0038 + uStormIntensity * 0.028);
            float ySquash = pow(max(hNorm, 0.015), 0.76);
            float px = uv.x * aspect * 1.48 - drift;
            float py = ySquash * 3.85 + 1.8;
            float wx = (gnoise(float2(px * 0.72 + 2.1, py * 0.72 + 1.4)) - 0.5) * 0.44;
            float wy = (gnoise(float2(px * 0.72 + 6.7, py * 0.72 + 4.2)) - 0.5) * 0.28;
            float field = cloudFbm4(float2(px + wx, py + wy));
            float cloudPresence = smoothstep(0.06, 0.24, clamp(uCloudCover, 0.0, 1.0));
            if (cloudPresence <= 0.004) return 0.0;
            float thresh = mix(0.82, 0.34, clamp(uCloudCover, 0.0, 1.0));
            float softness = mix(0.11, 0.16, clamp(uOvercast, 0.0, 1.0));
            float d = smoothstep(thresh, thresh + softness, field) * cloudPresence;
            d *= smoothstep(0.06, 0.24, hNorm) * (1.0 - smoothstep(0.76, 0.98, hNorm));
            return clamp(d * (0.88 + 0.10 * clamp(uOvercast, 0.0, 1.0)), 0.0, 0.96);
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

            // Real Solar Eclipse darkening of the sky dome (totality brings twilight indigo & faint overhead stars!)
            float solarEcMag = clamp(uSolarEclipseMag, 0.0, 1.0);
            float solarTotalityDark = smoothstep(0.28, 0.96, solarEcMag) * (1.0 - uSolarEclipseAnnular * 0.45);
            if (solarTotalityDark > 0.01) {
                float3 ecTwilight = mix(float3(0.05, 0.09, 0.22), float3(0.28, 0.17, 0.14), exp(-hNorm * 6.5));
                sky = mix(sky, ecTwilight, solarTotalityDark * 0.86);
            }

            // 2. Solar Mie forward scattering halo, crepuscular god-rays, photosphere & real Solar Eclipse (Total/Annular)
            float2 dSun = float2((uv.x - uSunPos.x) * aspect, uv.y - uSunPos.y);
            float sunDist = length(dSun);

            if (uSunVis > 0.01) {
                float clearFactor = 1.0 - uOvercast * 0.60;
                float lowSun = 1.0 - smoothstep(0.02, 0.42, max(uSolarElev, 0.0));
                float ecHaloAtten = 1.0 - solarTotalityDark * 0.72;
                float broadMie = exp(-sunDist * 2.15) * (0.30 + lowSun * 0.28) * uSunVis * clearFactor * ecHaloAtten;
                float tightCorona = exp(-sunDist * 5.8) * (0.48 + lowSun * 0.26) * uSunVis * clearFactor * ecHaloAtten;
                sky += uSunColor * broadMie;
                sky += mix(uSunColor, float3(1.0, 0.92, 0.70), 0.52) * tightCorona;

                // Soft layered organic crepuscular sunbeams fanning through dawn/dusk mist
                float angle = atan(dSun.y, dSun.x + 0.00001);
                float beamA = pow(max(0.0001, sin(angle * 8.0 + uTime * 0.08) * 0.5 + 0.5), 3.4);
                float beamB = pow(max(0.0001, sin(angle * 15.0 - uTime * 0.05 + 1.4) * 0.5 + 0.5), 4.0);
                float rays = beamA * 0.65 + beamB * 0.35;
                float rayFade = exp(-sunDist * 2.25) * (1.0 - smoothstep(0.0, 0.085, 0.065 - sunDist)) * (0.14 + lowSun * 0.16) * uSunVis * clearFactor * ecHaloAtten;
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
                float rimHaloContrast = exp(-(rimDelta * rimDelta)) * 0.24 * lowSun * uSunVis * ecHaloAtten;
                sky = mix(sky, sky * 0.80 + float3(1.0, 0.34, 0.10) * 0.22, rimHaloContrast * clearFactor);
                sky = mix(sky, sunDiskCol, diskAlpha);

                // Real Solar Eclipse occultation: Moon glides across Sun disk (Total = Corona + Diamond Ring, Annular = Ring of Fire!)
                if (solarEcMag > 0.01) {
                    float occShift = (uSolarEclipseProgress - 0.5) * sunR * 4.4;
                    float2 occCenter = float2(dSun.x - occShift, (dSun.y - occShift * 0.10) * flatten);
                    float occDist = length(occCenter);
                    float moonOccR = mix(sunR * 1.03, sunR * 0.89, uSolarEclipseAnnular);
                    // Shimmering pearly white solar corona streamers during near-total/total eclipse
                    float coronaVis = smoothstep(0.55, 0.96, solarEcMag) * (1.0 - uSolarEclipseAnnular * 0.82);
                    if (coronaVis > 0.01) {
                        float streamerA = pow(max(0.0001, sin(angle * 2.0 + 0.4) * 0.5 + 0.5), 2.2);
                        float streamerB = pow(max(0.0001, sin(angle * 7.0 - uTime * 0.06) * 0.5 + 0.5), 3.0);
                        float coronaFalloff = exp(-max(0.0, diskDist - moonOccR) * 14.5) * smoothstep(moonOccR * 0.92, moonOccR * 1.04, diskDist);
                        float chromoRing = exp(-pow(max(0.0001, (diskDist - moonOccR) / (sunR * 0.11)), 2.0)) * 0.42;
                        sky += float3(0.95, 0.97, 1.0) * (coronaFalloff * (0.55 + 0.72 * streamerA + 0.30 * streamerB) * coronaVis * clearFactor);
                        sky += float3(1.0, 0.44, 0.34) * (chromoRing * coronaVis * clearFactor);
                    }
                    // Iconic golden Diamond Ring burst right at second/third contact!
                    float contactProx = exp(-pow(max(0.0001, (solarEcMag - 0.86) / 0.09), 2.0)) * (1.0 - uSolarEclipseAnnular);
                    if (contactProx > 0.02) {
                        float sideDir = (uSolarEclipseProgress < 0.5) ? -1.0 : 1.0;
                        float2 diamondPos = float2(sideDir * sunR * 0.96, 0.0);
                        float dDiamond = length(dSun - diamondPos);
                        sky += float3(1.0, 0.96, 0.84) * (exp(-dDiamond * 34.0) * contactProx * 1.45 * clearFactor);
                    }
                    float moonShadowMask = (1.0 - smoothstep(moonOccR * 0.94, moonOccR * 1.03, occDist)) * uSunVis * (1.0 - uOvercast * 0.60);
                    float3 eclipseSil = mix(sky * 0.18, float3(0.02, 0.03, 0.06), 0.72);
                    sky = mix(sky, eclipseSil, moonShadowMask);
                }
            }

            // 3. Night Starfield + Diagonal Milky Way Galactic Band (also revealed faintly during total solar eclipse!)
            float effectiveStarVis = max(uStarVis, solarTotalityDark * 0.68);
            if (effectiveStarVis > 0.01 && isReflection < 0.5) {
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
                    float altGate = smoothstep(gateStart, min(1.0, gateStart + 0.28), effectiveStarVis);
                    float3 sTint = mix(float3(0.80, 0.90, 1.0), float3(1.0, 0.92, 0.76), fract(rnd * 31.3));
                    float3 chromShift = mix(float3(0.88, 0.94, 1.0), float3(1.0, 0.84, 0.70), clamp(twWave * 0.5 + 0.5, 0.0, 1.0));
                    sTint = mix(sTint, sTint * chromShift, airMass * 0.38);
                    sky += sTint * (starDot * twinkle * altGate * clearSky * effectiveStarVis * 0.94);
                }
            }

            // 3B. Physical Astronomical Moon Sphere: sharp Al-Urjun Al-Qadim crescent, low-horizon red moon scattering & real Lunar Eclipse (Blood Moon!)
            float2 dMoon = float2((uv.x - uMoonPos.x) * aspect, uv.y - uMoonPos.y);
            float mDist = length(dMoon);
            float moonHNorm = clamp((uHorizonY - uMoonPos.y) / max(uHorizonY, 0.01), 0.0, 1.0);
            float lowMoonRed = (1.0 - smoothstep(0.06, 0.28, moonHNorm)) * 0.78;
            float lunarEcMag = clamp(uLunarEclipseMag, 0.0, 1.0);
            float moonRedTint = clamp(max(lowMoonRed, lunarEcMag * 0.96), 0.0, 1.0);
            float3 moonHaloCol = mix(float3(0.76, 0.86, 1.0), float3(0.95, 0.34, 0.16), moonRedTint * 0.78);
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

                // Soft atmospheric moonlight aureole (shifts warm copper-crimson during Blood Moon / low horizon moon!)
                float mGlow = exp(-mDist * 3.8) * (0.04 + uMoonIllum * 0.09) * mix(0.42, 1.0, dirGlowWeight) * uMoonVis * moonClear * mix(1.0, 0.78, lunarEcMag * 0.6);
                sky += moonHaloCol * mGlow;

                if (uDrawMoon > 0.5) {
                    float moonR = 0.056;
                    // Smooth Gaussian corona hugging gently outside the sunlit lunar limb (zero ring discontinuity!)
                    float coronaDelta = (mDist - moonR * 1.01) / 0.042;
                    float coronaMask = smoothstep(moonR * 0.92, moonR * 1.08, mDist);
                    float3 coronaTint = mix(float3(0.94, 0.95, 0.92), float3(0.98, 0.42, 0.20), moonRedTint * 0.76);
                    float innerCorona = exp(-(coronaDelta * coronaDelta)) * coronaMask * dirGlowWeight * smoothstep(0.015, 0.14, uMoonIllum) * (0.05 + uMoonIllum * 0.14) * uMoonVis * (1.0 - uOvercast * 0.45);
                    sky += coronaTint * innerCorona;

                    if (mDist < moonR * 1.12) {
                        float edge = 1.0 - smoothstep(moonR * 0.90, moonR * 1.02, mDist);
                        float2 lUv = dMoon / moonR;
                        float r2 = dot(lUv, lUv);
                        float nz = sqrt(max(0.0, 1.0 - r2));
                        float3 normal = float3(lUv.x, -lUv.y, nz);

                        // Exact synodic phase sun vector: 0.0=New, 0.25=FirstQ(right lit), 0.5=Full, 0.75=LastQ(left lit), ~0.92=Al-Urjun Al-Qadim
                        float3 sunDir = normalize(float3(sin(phaseAng), 0.09, -cos(phaseAng)));
                        float ndl = dot(normal, sunDir);
                        // Phase-adaptive terminator sharpness: razor-delicate glowing horn on thin crescents (كالعرجون القديم!), silky feathered on gibbous/full!
                        float thinCrescent = 1.0 - smoothstep(0.05, 0.24, uMoonIllum);
                        float termLow = mix(-0.075, -0.012, thinCrescent);
                        float termHigh = mix(0.22, 0.068, thinCrescent);
                        float lit = smoothstep(termLow, termHigh, ndl);
                        float shade = pow(max(0.0001, clamp(ndl, 0.0, 1.0)), mix(0.36, 0.22, thinCrescent));

                        // Procedural near-side lunar maria (basalt plains) + highland contrast
                        float mariaN = fbm3(lUv * 2.15 + float2(1.4, -0.8));
                        float mariaDetail = fbm3(lUv * 5.2 + float2(-2.1, 3.3));
                        float mariaMask = smoothstep(0.42, 0.68, mariaN) * (0.65 + 0.35 * mariaDetail);
                        float3 highlandCol = mix(float3(0.98, 0.96, 0.89), float3(1.0, 0.90, 0.70), thinCrescent * 0.45);
                        float3 mariaCol = float3(0.70, 0.68, 0.62);
                        float3 litAlbedo = mix(highlandCol, mariaCol, mariaMask * 0.48);

                        // Real Rayleigh atmospheric reddening when moon sits low near the horizon!
                        if (lowMoonRed > 0.02) {
                            float3 lowAmber = mix(float3(0.98, 0.62, 0.34), float3(0.88, 0.36, 0.18), lowMoonRed);
                            litAlbedo = mix(litAlbedo, litAlbedo * lowAmber * 1.18, lowMoonRed * 0.72);
                        }

                        // Soft limb darkening on sunlit hemisphere (razor horn stays luminous on Al-Urjun Al-Qadim!)
                        float limb = pow(max(0.0001, nz), mix(0.28, 0.14, thinCrescent));
                        float3 litSide = litAlbedo * (0.76 + 0.24 * shade) * (0.76 + 0.24 * limb) * (1.0 + thinCrescent * 0.12);

                        // Real Total/Partial Lunar Eclipse (خسوف القمر الدامي): Earth's curved umbra & penumbra shadow with copper-crimson refraction!
                        if (lunarEcMag > 0.01) {
                            float umbraCenterX = mix(1.90, -1.90, clamp(uLunarEclipseProgress, 0.0, 1.0));
                            float dUmbra = length(float2(lUv.x - umbraCenterX, lUv.y + 0.08));
                            float umbraR = mix(1.05, 1.52, lunarEcMag);
                            float penumbra = 1.0 - smoothstep(umbraR * 0.82, umbraR + 0.48, dUmbra);
                            float deepCore = 1.0 - smoothstep(0.0, umbraR * 0.95, dUmbra);
                            float edgeCopper = clamp(penumbra - deepCore * 0.55, 0.0, 1.0);
                            float3 bloodCore = float3(0.32, 0.055, 0.032) * (1.05 - mariaMask * 0.38);
                            float3 bloodRim = float3(0.94, 0.32, 0.10) * (1.05 - mariaMask * 0.24);
                            float3 eclipsedCol = mix(bloodCore, bloodRim, edgeCopper * 0.90 + 0.12 * limb);
                            litSide = mix(litSide, eclipsedCol, penumbra * lunarEcMag * 0.96);
                        }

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

            // 4A. Delicate high-altitude wind-streaked cirrus wisps (passes behind cumulus, in front of moon/stars)
            float driftBase = (uTime - floor(uTime / 1800.0) * 1800.0) * (0.040 + clamp(uWindSpeed, 0.0, 50.0) * 0.0038 + uStormIntensity * 0.028);
            float rainDarkMix = clamp(uRainIntensity * 0.75 + uStormIntensity * 0.85, 0.0, 1.0);
            float stormFlashActive = clamp(uStormIntensity * uStormFlash, 0.0, 1.0);
            float2 strikeVec = float2((uv.x - uStrikeX) * aspect, uv.y - 0.30);
            float strikeDist2 = dot(strikeVec, strikeVec);
            float sunProx = exp(-sunDist * 1.75);

            float cirrusPresence = smoothstep(0.05, 0.30, clamp(uCloudCover, 0.0, 1.0));
            if (uStormIntensity < 0.55 && cirrusPresence > 0.005) {
                float2 cirrusUv = float2(uv.x * aspect * 2.4 - driftBase * 0.34 - 0.25, uv.y * 7.5 + 1.5);
                float cWisp = cloudFbm4(cirrusUv) * smoothstep(0.32, 0.92, hNorm);
                float cMask = smoothstep(0.66 - uCloudCover * 0.10, 0.85, cWisp) * cirrusPresence * (0.24 + 0.14 * (1.0 - uOvercast)) * (1.0 - uStormIntensity);
                float3 cirrusCol = mix(uHorizonColor, float3(1.0, 0.98, 0.95), 0.52);
                if (lowSolarArc > 0.02) {
                    float3 alpenglow = mix(float3(1.0, 0.44, 0.42), float3(1.0, 0.78, 0.38), exp(-sunDist * 1.6));
                    cirrusCol = mix(cirrusCol, alpenglow, lowSolarArc * 0.76);
                }
                if (uSolarElev < -0.10) {
                    float moonCirrusProx = exp(-mDist * 3.0) * uMoonVis * (0.35 + 0.65 * uMoonIllum);
                    cirrusCol = mix(float3(0.20, 0.31, 0.52), float3(0.68, 0.78, 0.92), moonCirrusProx * 0.42);
                }
                sky = mix(sky, cirrusCol, cMask);
            }

            // 4B. Subtle diagonal rain curtain / virga shafts dropping beneath thick live rain & storm clouds
            if (uRainIntensity > 0.22 && hNorm < 0.56) {
                float virgaBand = smoothstep(0.0, 0.26, hNorm) * (1.0 - smoothstep(0.24, 0.56, hNorm));
                float virgaX = uv.x * aspect * 7.8 + hNorm * 1.65 - driftBase * 0.95;
                float virgaPattern = smoothstep(0.36, 0.78, fbm3(float2(virgaX, hNorm * 1.6 + uTime * 0.28)));
                float virgaOp = virgaBand * virgaPattern * clamp((uRainIntensity - 0.18) * 0.42 + uStormIntensity * 0.14, 0.0, 0.34);
                float3 virgaCol = mix(float3(0.24, 0.30, 0.38), float3(0.07, 0.10, 0.15), 1.0 - smoothstep(-0.22, 0.14, uSolarElev));
                sky = mix(sky, virgaCol, virgaOp);
            }

            // 5. Photorealistic 6-octave C2 Perlin Gradient volumetric cumulus with Beer-Powder lighting
            float ySquash = pow(max(hNorm, 0.015), 0.76);
            float px = uv.x * aspect * 1.48 - driftBase;
            float py = ySquash * 3.85 + 1.8;
            float wx = (gnoise(float2(px * 0.72 + 2.1, py * 0.72 + 1.4)) - 0.5) * 0.44;
            float wy = (gnoise(float2(px * 0.72 + 6.7, py * 0.72 + 4.2)) - 0.5) * 0.28;
            float2 cCoord = float2(px + wx, py + wy);

            float baseMacro = isReflection < 0.5 ? cloudFbm6(cCoord) : cloudFbm4(cCoord);
            float edgeTuft = isReflection < 0.5 ? cloudFbm4(cCoord * 2.35 + float2(9.3, -4.1)) : baseMacro;
            float sculptedField = baseMacro * 0.78 + edgeTuft * 0.22;

            float cumulusPresence = smoothstep(0.06, 0.24, clamp(uCloudCover, 0.0, 1.0));
            float thresh = mix(0.82, 0.34, clamp(uCloudCover, 0.0, 1.0));
            float softness = mix(0.11, 0.16, clamp(uOvercast, 0.0, 1.0));
            float cloudAlpha = smoothstep(thresh, thresh + softness, sculptedField) * cumulusPresence;
            cloudAlpha *= smoothstep(0.06, 0.24, hNorm) * (1.0 - smoothstep(0.76, 0.98, hNorm));

            if (cloudAlpha > 0.005) {
                float moonLightMix = (1.0 - smoothstep(-0.18, -0.02, uSolarElev)) * clamp(uMoonVis, 0.0, 1.0);
                float2 activeLightPos = mix(uSunPos, uMoonPos, moonLightMix);
                float2 dLight = float2((activeLightPos.x - uv.x) * aspect, activeLightPos.y - uv.y);
                float activeDist = length(dLight);
                float2 toLight = dLight / max(activeDist, 0.001);
                // +y in cCoord space points UP toward the sky dome -> upward bias illuminates puffy crowns naturally!
                float ldx = toLight.x * 0.42;
                float ldy = (-toLight.y) * 0.32 + 0.68;

                float lit = 0.58;
                float occ = 0.35;
                if (isReflection < 0.5) {
                    float f1 = cloudFbm3(cCoord + float2(ldx * 0.14, ldy * 0.14));
                    float f2 = cloudFbm3(cCoord + float2(ldx * 0.36, ldy * 0.36));
                    float f3 = cloudFbm3(cCoord + float2(ldx * 0.68, ldy * 0.68));
                    occ = (clamp((f1 - thresh) * 3.1, 0.0, 1.0)
                         + clamp((f2 - thresh) * 3.1, 0.0, 1.0)
                         + clamp((f3 - thresh) * 3.1, 0.0, 1.0)) * 0.3333;
                    float fUp = cloudFbm4(cCoord + float2(ldx * 0.11, ldy * 0.11));
                    float relief = clamp((sculptedField - fUp) * 5.8 + 0.50, 0.0, 1.0);
                    float beer = exp(-occ * 1.95);
                    float powder = 1.0 - exp(-cloudAlpha * 3.6);
                    lit = clamp(mix(beer, relief, 0.45) * (0.68 + 0.32 * powder) * (0.50 + 0.55 * smoothstep(0.10, 0.68, hNorm)), 0.0, 1.0);
                } else {
                    lit = clamp(0.45 + 0.45 * smoothstep(0.10, 0.68, hNorm), 0.0, 1.0);
                }

                // Weather-adaptive realistic cloud palettes with true dual-bounce atmospheric sky lighting (never muddy gray!)
                float3 skyBounceDay = mix(uMidColor, float3(0.40, 0.52, 0.72), 0.45);
                float3 clearShadow = mix(skyBounceDay * 0.88, float3(0.18, 0.22, 0.30), clamp(uOvercast, 0.0, 1.0));
                float3 clearLit = mix(float3(1.0, 0.99, 0.96), float3(0.58, 0.62, 0.68), clamp(uOvercast, 0.0, 1.0));
                clearLit = mix(clearLit, uSunColor, 0.24 * (1.0 - uOvercast * 0.5));
                float3 rainShadow = float3(0.13, 0.17, 0.24);
                float3 rainLit = float3(0.40, 0.46, 0.54);
                float3 stormShadow = float3(0.042, 0.058, 0.100);
                float3 stormLit = float3(0.22, 0.28, 0.38);

                float3 cShadow = mix(clearShadow, rainShadow, clamp(uRainIntensity * 0.85, 0.0, 1.0));
                float3 cLit = mix(clearLit, rainLit, clamp(uRainIntensity * 0.85, 0.0, 1.0));
                cShadow = mix(cShadow, stormShadow, clamp(uStormIntensity * 0.92, 0.0, 1.0));
                cLit = mix(cLit, stormLit, clamp(uStormIntensity * 0.92, 0.0, 1.0));

                float3 rimCol = mix(float3(1.0, 1.0, 1.0), uSunColor, 0.55);
                if (lowSolarArc > 0.02) {
                    float twAtten = 1.0 - rainDarkMix * 0.68;
                    float3 twShadow = mix(float3(0.26, 0.19, 0.36), float3(0.48, 0.24, 0.34), sunProx * 0.55);
                    float3 twLit = mix(float3(1.0, 0.68, 0.44), float3(1.0, 0.88, 0.62), clamp(sunProx * 1.15, 0.0, 1.0));
                    cShadow = mix(cShadow, twShadow, lowSolarArc * 0.72 * twAtten);
                    cLit = mix(cLit, twLit, lowSolarArc * 0.84 * twAtten);
                    rimCol = mix(rimCol, float3(1.0, 0.78, 0.48), lowSolarArc * 0.72);
                }
                if (uSolarElev < -0.08) {
                    float nightMix = 1.0 - smoothstep(-0.34, -0.08, uSolarElev);
                    float moonProx = exp(-activeDist * 2.5) * moonLightMix;
                    float3 nightShadow = mix(float3(0.068, 0.108, 0.205), float3(0.032, 0.044, 0.078), uStormIntensity);
                    float3 nightMoonLit = mix(float3(0.76, 0.86, 0.98), float3(0.95, 0.36, 0.18), moonRedTint * 0.72);
                    float3 nightLit = mix(float3(0.32, 0.44, 0.66), nightMoonLit, moonProx * 0.80 * (1.0 - uStormIntensity * 0.72));
                    cShadow = mix(cShadow, nightShadow, nightMix);
                    cLit = mix(cLit, nightLit, nightMix);
                    rimCol = mix(rimCol, mix(float3(0.80, 0.90, 1.0), float3(1.0, 0.46, 0.22), moonRedTint * 0.78), nightMix);
                }
                if (solarTotalityDark > 0.01) {
                    cShadow = mix(cShadow, float3(0.04, 0.06, 0.12), solarTotalityDark * 0.72);
                    cLit = mix(cLit, float3(0.28, 0.24, 0.34), solarTotalityDark * 0.68);
                }

                // Subtle internal cauliflower crest boost & cool ambient base occlusion
                float crownLift = smoothstep(0.18, 0.72, hNorm) * 0.12;
                float3 cloudColor = mix(cShadow, cLit, clamp(lit + crownLift, 0.0, 1.0));

                // Directional silver lining strictly on thin upper/light-facing edges (turns fiery copper near Blood Moon!)
                float thinEdge = 1.0 - smoothstep(0.16, 0.72, cloudAlpha);
                float lightAlign = exp(-activeDist * 1.85);
                float topBias = clamp((0.55 - occ * 0.50) + (1.0 - uv.y) * 0.25, 0.0, 1.0);
                float silverStrength = mix(0.58, 0.38, clamp(1.0 - smoothstep(-0.34, -0.08, uSolarElev), 0.0, 1.0)) * (1.0 - uStormIntensity * 0.72);
                float silver = thinEdge * exp(-occ * 1.2) * (0.14 + 0.92 * lightAlign) * topBias * silverStrength;
                cloudColor += rimCol * silver;

                // Internal crevice-illuminated storm sheet-lightning bursting through thick thundercloud folds!
                if (stormFlashActive > 0.01) {
                    float fissure = clamp(pow(max(0.0001, edgeTuft), 1.8) * 1.45, 0.0, 1.0);
                    float burst = exp(-strikeDist2 * 10.0) * stormFlashActive * smoothstep(0.16, 0.72, cloudAlpha) * (0.28 + 0.92 * fissure);
                    float wideBounce = exp(-strikeDist2 * 3.4) * stormFlashActive * (1.0 - lit) * 0.32;
                    cloudColor += float3(0.74, 0.86, 1.0) * (burst * 1.35 + wideBounce);
                }

                // Aerial perspective haze blends lower/distant clouds softly into horizon sky for massive kilometer-deep feel!
                float aerialHaze = exp(-hNorm * 3.6) * (1.0 - uStormIntensity * 0.65) * 0.46;
                cloudColor = mix(cloudColor, uHorizonColor * 0.96, aerialHaze);

                // Real opaque cloud cores (stars cleanly disappear behind thick clouds!) while fringes stay silky wispy
                float finalAlpha = clamp(smoothstep(0.04, 0.72, cloudAlpha) * (0.90 + 0.08 * clamp(uOvercast, 0.0, 1.0)), 0.0, 0.97);
                sky = mix(sky, cloudColor, finalAlpha);
            }

            // 6. Subtle overcast haze + synchronized ambient lightning lift during live thunderstorms
            if (uOvercast > 0.01) {
                float stormNight = 1.0 - smoothstep(-0.3, 0.2, uSolarElev);
                float3 stormTint = mix(float3(0.18, 0.24, 0.32), float3(0.05, 0.08, 0.14), stormNight);
                sky = mix(sky, stormTint, uOvercast * 0.36 * smoothstep(0.0, 0.85, 1.0 - uv.y));
            }
            if (stormFlashActive > 0.01) {
                float ambientStrike = exp(-strikeDist2 * 2.4) * stormFlashActive * 0.22 + stormFlashActive * 0.08;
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

                float moonWaterH = clamp((uHorizonY - uMoonPos.y) / max(uHorizonY, 0.01), 0.0, 1.0);
                float waterMoonRed = clamp(max((1.0 - smoothstep(0.06, 0.28, moonWaterH)) * 0.78, uLunarEclipseMag * 0.96), 0.0, 1.0);
                float3 moonWaterCol = mix(float3(0.84, 0.91, 1.0), float3(0.96, 0.36, 0.16), waterMoonRed * 0.78);
                float3 moonWaterCore = mix(float3(0.95, 0.98, 1.0), float3(1.0, 0.56, 0.28), waterMoonRed * 0.76);
                float3 pColor = mix(moonWaterCol, uSunColor, useSun);
                float3 glintCore = mix(moonWaterCore, mix(float3(1.0, 0.95, 0.78), float3(1.0, 0.80, 0.44), uTwilightWeight * 0.65), useSun);
                float lightStrength = max(uSunVis * (1.0 - uSolarEclipseMag * 0.75), uMoonVis * (0.45 + uMoonIllum * 0.45)) * bodyTransmission * (1.0 - uOvercast * 0.38);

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
        strikeXNorm: Float = 0.5f,
        lunarEclipseMag: Float = 0f,
        lunarEclipseProgress: Float = 0.5f,
        solarEclipseMag: Float = 0f,
        solarEclipseProgress: Float = 0.5f,
        solarEclipseAnnular: Boolean = false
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
                strikeXNorm = strikeXNorm,
                lunarEclipseMag = lunarEclipseMag,
                lunarEclipseProgress = lunarEclipseProgress,
                solarEclipseMag = solarEclipseMag,
                solarEclipseProgress = solarEclipseProgress,
                solarEclipseAnnular = solarEclipseAnnular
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
        strikeXNorm: Float,
        lunarEclipseMag: Float,
        lunarEclipseProgress: Float,
        solarEclipseMag: Float,
        solarEclipseProgress: Float,
        solarEclipseAnnular: Boolean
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
            shader.setFloatUniform("uLunarEclipseMag", lunarEclipseMag.coerceIn(0f, 1f))
            shader.setFloatUniform("uLunarEclipseProgress", lunarEclipseProgress.coerceIn(0f, 1f))
            shader.setFloatUniform("uSolarEclipseMag", solarEclipseMag.coerceIn(0f, 1f))
            shader.setFloatUniform("uSolarEclipseProgress", solarEclipseProgress.coerceIn(0f, 1f))
            shader.setFloatUniform("uSolarEclipseAnnular", if (solarEclipseAnnular) 1f else 0f)

            drawScope.drawRect(brush = ShaderBrush(shader))
            true
        }.getOrElse { err ->
            android.util.Log.w("RealTimeSkyShader", "AGSL draw skipped on API ${Build.VERSION.SDK_INT}", err)
            false
        }
    }
}
