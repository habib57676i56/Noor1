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

    // Clean, GPU-fast AGSL sky + volumetric cloud + starfield + rippled water mirror shader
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

        float3 renderSkyColumn(float2 uv, float aspect, float isReflection) {
            float hNorm = clamp((uHorizonY - uv.y) / max(uHorizonY, 0.01), 0.0, 1.0);

            // 1. Continuous Rayleigh atmospheric dome gradient + humidity Mie haze
            float skyCurveMid = smoothstep(0.0, 0.52, hNorm);
            float skyCurveTop = smoothstep(0.28, 1.0, hNorm);
            float3 sky = mix(uHorizonColor, uMidColor, skyCurveMid);
            sky = mix(sky, uZenithColor, skyCurveTop);

            // Soft horizon aerial-perspective scattering glow boosted gently by real humidity (kept restrained so sun disk pops crisply)
            float hazeStrength = (0.14 + uHumidity * 0.18 + uTwilightWeight * 0.14) * (1.0 - uOvercast * 0.35);
            float hazeBand = exp(-hNorm * (5.2 - uHumidity * 1.4));
            sky = mix(sky, uHorizonColor * 1.08 + uSunColor * (0.14 * uTwilightWeight), clamp(hazeBand * hazeStrength, 0.0, 0.56));

            // 1B. Authentic Belt of Venus (rose-lavender anti-solar arch) & Earth's Shadow band opposite the rising/setting sun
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
                // Controlled warm forward-scattering aureole framing the disk instead of washing it out
                float broadMie = exp(-sunDist * 2.55) * (0.28 + lowSun * 0.18) * uSunVis * clearFactor;
                float tightCorona = exp(-sunDist * 6.8) * (0.48 + lowSun * 0.16) * uSunVis * clearFactor;
                sky += uSunColor * broadMie;
                sky += mix(uSunColor, float3(1.0, 0.94, 0.76), 0.55) * tightCorona;

                // Subtle crepuscular fanning light shafts near the sun
                float angle = atan(dSun.y, dSun.x);
                float rays = pow(max(0.0, sin(angle * 7.0 + uTime * 0.14) * 0.5 + 0.5), 3.0);
                float rayFade = exp(-sunDist * 3.0) * (1.0 - smoothstep(0.0, 0.09, 0.075 - sunDist)) * 0.15 * uSunVis * clearFactor;
                sky += mix(uSunColor, float3(1.0, 0.96, 0.84), 0.5) * (rays * rayFade);

                // Realistic photosphere disk: horizon magnification + atmospheric flattening + authentic limb darkening
                float flatten = mix(1.16, 1.0, smoothstep(0.02, 0.36, max(uSolarElev, 0.0)));
                float diskDist = length(float2(dSun.x, dSun.y * flatten));
                float sunR = mix(0.118, 0.060, smoothstep(0.02, 0.65, max(uSolarElev, 0.0)));
                float diskEdge = 1.0 - smoothstep(sunR * 0.84, sunR * 1.06, diskDist);
                float radialFrac = clamp(diskDist / max(sunR, 0.001), 0.0, 1.0);
                // Authentic solar limb darkening: blazing gold-white core transitioning to fiery amber-crimson edge at sunrise/sunset
                float3 lowRim = float3(1.0, 0.38, 0.10);
                float3 lowCore = float3(1.0, 0.92, 0.62);
                float3 highRim = float3(1.0, 0.94, 0.74);
                float3 highCore = float3(1.0, 0.995, 0.96);
                float3 limbCol = mix(lowRim, highRim, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float3 coreCol = mix(lowCore, highCore, smoothstep(0.0, 0.42, max(uSolarElev, 0.0)));
                float limbFactor = pow(max(0.0, 1.0 - radialFrac * radialFrac), 0.55);
                float3 sunDiskCol = mix(limbCol, coreCol, limbFactor);
                float diskAlpha = diskEdge * uSunVis * (1.0 - uOvercast * 0.72);
                // Deepen immediate rim contrast slightly at low sun so the fiery solar sphere unmistakably pops
                float rimHaloContrast = exp(-pow((diskDist - sunR * 1.05) / 0.032, 2.0)) * 0.18 * lowSun * uSunVis;
                sky = mix(sky, sky * 0.82 + float3(0.95, 0.30, 0.08) * 0.16, rimHaloContrast * clearFactor);
                sky = mix(sky, sunDiskCol, diskAlpha);
            }

            // Soft moonlight sky scattering aureole when sun is below horizon
            if (uMoonVis > 0.01) {
                float2 dMoon = float2((uv.x - uMoonPos.x) * aspect, uv.y - uMoonPos.y);
                float mDist = length(dMoon);
                float mGlow = exp(-mDist * 3.8) * 0.14 * uMoonVis * (1.0 - uOvercast * 0.72);
                sky += float3(0.76, 0.85, 1.0) * mGlow;
            }

            // 3. Night Starfield + Diagonal Milky Way Galactic Band (strictly behind drifting clouds!)
            if (uStarVis > 0.01 && isReflection < 0.5) {
                float clearSky = 1.0 - uOvercast * 0.88;
                // Smooth diagonal Milky Way band with subtle dust rifts
                float mwCoord = (uv.x * 0.68 + uv.y * 0.73) - 0.62;
                float mwBand = exp(-mwCoord * mwCoord * 24.0) * uMilkyWayVis * clearSky * smoothstep(0.02, 0.32, hNorm);
                float mwNoise = fbm3(float2(uv.x * 5.0 + uv.y * 2.2, uv.y * 4.5 - 1.3));
                float mwDust = smoothstep(0.30, 0.82, mwNoise);
                float3 mwColor = mix(float3(0.45, 0.62, 0.95), float3(0.95, 0.86, 0.78), smoothstep(0.45, 0.75, mwNoise));
                sky += mwColor * (mwBand * mwDust * 0.24);

                // Multi-depth crisp pinpoint twinkling stars (highest zenith stars appear FIRST at dusk!)
                float2 sGrid = float2(uv.x * 46.0 * aspect, uv.y * 24.0);
                float2 sCell = floor(sGrid);
                float2 sLocal = fract(sGrid) - 0.5;
                float rnd = hash21(sCell);
                if (rnd > 0.82) {
                    float2 jOff = (float2(hash21(sCell + 3.1), hash21(sCell + 7.7)) - 0.5) * 0.68;
                    float d = length(sLocal - jOff);
                    float sz = mix(0.045, 0.115, smoothstep(0.88, 0.995, rnd));
                    float starDot = smoothstep(sz, 0.0, d);
                    // Physically grounded scintillation: stronger & faster near the dense horizon air, steady at zenith
                    float airMass = 1.0 - smoothstep(0.08, 0.85, hNorm);
                    float twFreq = 1.6 + fract(rnd * 17.0) * 2.8 + airMass * 1.8;
                    float twDepth = 0.18 + airMass * 0.38;
                    float twWave = sin(uTime * twFreq + rnd * 62.8);
                    float twinkle = clamp(1.0 - twDepth * 0.5 + twDepth * 0.5 * twWave, 0.32, 1.15);
                    float altGate = smoothstep(uv.y * 0.88, min(1.0, uv.y * 0.88 + 0.28), uStarVis);
                    float3 sTint = mix(float3(0.80, 0.90, 1.0), float3(1.0, 0.92, 0.76), fract(rnd * 31.3));
                    // Subtle horizon chromatic scintillation shimmer
                    float3 chromShift = mix(float3(0.88, 0.94, 1.0), float3(1.0, 0.84, 0.70), clamp(twWave * 0.5 + 0.5, 0.0, 1.0));
                    sTint = mix(sTint, sTint * chromShift, airMass * 0.38);
                    sky += sTint * (starDot * twinkle * altGate * clearSky * uStarVis * 0.94);
                }
            }

            // 4. High-altitude wispy cirrus streaks catching directional sunlight
            float driftBase = uTime * (0.012 + clamp(uWindSpeed, 0.0, 50.0) * 0.0014);
            float2 cirrusUv = float2(uv.x * aspect * 2.2 - driftBase * 0.45, uv.y * 7.5 + 1.2);
            float cirrusMask = fbm3(cirrusUv) * smoothstep(0.28, 0.92, hNorm);
            cirrusMask = smoothstep(0.56 - uCloudCover * 0.16, 0.88, cirrusMask) * 0.28;
            float3 cirrusCol = mix(uHorizonColor, uSunColor, 0.42 + uTwilightWeight * 0.35);
            if (uSolarElev < -0.10) {
                cirrusCol = mix(float3(0.32, 0.46, 0.72), float3(0.68, 0.82, 0.98), 0.5);
            }
            sky = mix(sky, cirrusCol, cirrusMask * (0.45 + 0.55 * max(uSunVis, uMoonVis * 0.55)));

            // 5. Perspective-projected drifting volumetric cumulus cloud deck
            float persp = 1.0 / max(hNorm + 0.20, 0.20);
            float2 cloudUv = float2((uv.x - 0.5) * aspect * persp * 0.62 - driftBase, persp * 0.46 + 2.4);
            float cField = fbm4(cloudUv);
            // Real live cloud density threshold modulated seamlessly by Open-Meteo cloudCoverPercent
            float coverBias = mix(0.62, 0.30, clamp(uCloudCover, 0.0, 1.0));
            float cloudAlpha = smoothstep(coverBias, coverBias + 0.28, cField);
            cloudAlpha *= smoothstep(0.0, 0.18, hNorm) * (1.0 - smoothstep(0.86, 1.05, hNorm));
            cloudAlpha *= (0.46 + uOvercast * 0.40);

            if (cloudAlpha > 0.01) {
                // Switch active directional light seamlessly between Sun (day/twilight) and Moon (night)
                float moonLightMix = smoothstep(-0.02, -0.18, uSolarElev) * clamp(uMoonVis, 0.0, 1.0);
                float2 activeLightPos = mix(uSunPos, uMoonPos, moonLightMix);
                float2 dLight = float2((activeLightPos.x - uv.x) * aspect, activeLightPos.y - uv.y);
                float activeDist = length(dLight);
                float2 toLight = normalize(dLight + float2(0.0001, 0.0001));
                float cLight = fbm4(cloudUv + toLight * 0.14);
                float lightSample = clamp((cField - cLight) * 2.35 + 0.52, 0.0, 1.0);
                float sunProx = exp(-sunDist * 1.9);
                float moonProx = exp(-activeDist * 2.6) * moonLightMix;

                float3 cShadow = mix(uMidColor * 0.52, float3(0.18, 0.23, 0.32), uOvercast * 0.72);
                float3 cLit = mix(float3(1.0, 0.99, 0.96), uSunColor, clamp(0.28 + uTwilightWeight * 0.68, 0.0, 1.0));
                if (uSolarElev < -0.06) {
                    float nightMix = smoothstep(-0.06, -0.32, uSolarElev);
                    cShadow = mix(cShadow, uZenithColor * 1.08, nightMix);
                    cLit = mix(cLit, mix(float3(0.46, 0.62, 0.86), float3(0.84, 0.90, 1.0), moonProx), nightMix);
                }
                float3 cloudColor = mix(cShadow, cLit, lightSample);
                // Warm golden/peach forward-scattering silver lining near the sun
                cloudColor += uSunColor * (sunProx * (1.0 - smoothstep(0.2, 0.85, cField)) * 0.58 * uSunVis * (1.0 - uOvercast * 0.55));
                // Authentic silver-blue moonlight halo lining cloud rims at night
                cloudColor += float3(0.76, 0.86, 1.0) * (moonProx * (1.0 - smoothstep(0.24, 0.82, cField)) * 0.42 * (1.0 - uOvercast * 0.65));
                sky = mix(sky, cloudColor, clamp(cloudAlpha, 0.0, 0.88));
            }

            // 6. Subtle overcast veil for rainy/stormy live weather conditions
            if (uOvercast > 0.01) {
                float3 stormTint = mix(float3(0.18, 0.24, 0.32), float3(0.06, 0.09, 0.15), smoothstep(0.2, -0.3, uSolarElev));
                sky = mix(sky, stormTint, uOvercast * 0.42 * smoothstep(0.0, 0.85, 1.0 - uv.y));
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
                // Rippled real-time calm water mirror reflection below the horizon line
                float depth = clamp((uv.y - uHorizonY) / max(1.0 - uHorizonY, 0.01), 0.0, 1.0);
                float rippleX = sin(uv.y * 145.0 - uTime * 2.2) * (0.004 + depth * 0.012)
                              + sin(uv.y * 290.0 + uTime * 1.4 + uv.x * 24.0) * (0.002 + depth * 0.005);
                float2 reflUv = float2(clamp(uv.x + rippleX, 0.0, 1.0), max(0.02, uHorizonY - depth * uHorizonY * 0.82));
                float3 refl = renderSkyColumn(reflUv, aspect, 1.0);

                // Darken water gently with angle & add delicate solar/lunar shimmering glint column
                float3 waterTint = mix(uMidColor * 0.38, uZenithColor * 0.30, depth);
                float3 col = mix(refl * 0.72, waterTint, 0.34 + depth * 0.30);

                float useSun = step(uMoonVis, uSunVis);
                float pillarTargetX = mix(uMoonPos.x, uSunPos.x, useSun);
                float pillarDist = abs(uv.x + rippleX * 2.0 - pillarTargetX);
                float windFactor = 0.75 + clamp(uWindSpeed, 0.0, 50.0) * 0.018;
                // Natural Cox-Munk water glitter path: breaks into fine wind-driven horizontal sparkles widening near the shore
                float waveA = sin(uv.y * 195.0 - uTime * (2.6 * windFactor) + sin(uv.x * 38.0 + uTime * 0.9));
                float waveB = sin(uv.y * 340.0 + uTime * (1.9 * windFactor) - uv.x * 62.0);
                float glintNoise = noise2(float2(uv.x * 58.0 + uTime * 0.35 * windFactor, uv.y * 145.0 - uTime * 1.8));
                float glitterCrests = pow(clamp((waveA * 0.45 + waveB * 0.30 + glintNoise * 0.55) * 0.78 + 0.22, 0.0, 1.0), 3.2);
                float ribbonSpread = mix(22.0, 7.5, depth);
                float baseRibbon = exp(-pillarDist * ribbonSpread) * (1.0 - depth * 0.36);
                float crispSparkles = exp(-pillarDist * (ribbonSpread * 0.72)) * glitterCrests * (1.15 - depth * 0.25);
                float3 pColor = mix(float3(0.84, 0.91, 1.0), uSunColor, useSun);
                float3 glintCore = mix(float3(0.95, 0.98, 1.0), float3(1.0, 0.96, 0.80), useSun);
                float lightStrength = max(uSunVis, uMoonVis * 0.78) * (1.0 - uOvercast * 0.55);
                col += pColor * (baseRibbon * 0.22 * lightStrength);
                col += glintCore * (crispSparkles * 0.56 * lightStrength);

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
     * Draws the GPU atmospheric sky + live clouds + stars + rippled water mirror.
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
        horizonYFrac: Float = 0.80f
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
                horizonYFrac = horizonYFrac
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
        horizonYFrac: Float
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
