package com.example.gl

import android.opengl.GLES20
import android.util.Log

/**
 * GLSL ES 1.00 shaders designed for 100% compatibility across real Android GPUs
 * and software GL emulators:
 *  - Textured PBR-inspired world lighting (concrete formwork, granite masonry, asphalt, foliage, metal, glass)
 *  - Warm illuminated upper colonnade arcade at dusk & night matching real photos of Preobrazhensky Bridge
 *  - Animated Dnieper river water with matching mediump precision uniforms
 *  - Atmospheric sky dome with clouds, stars, sun/moon halo
 *  - Architectural blueprint wireframe & dynamic stress-flow vectors
 */
object GlShaders {

    // Vertex layout (16 floats = 64 bytes per vertex):
    //   aPos (vec3), aNormal (vec3), aColor (vec4), aMat (vec4), aUv (vec2)
    //   aMat: x = roughness (0..1), y = emissive (0..1), z = stress (0..1), w = matType
    //   matType: 0=concrete, 1=granite/rock, 2=foliage/grass, 3=metal/asphalt/glass, 4=emissive
    const val WORLD_VERT = """
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec4 aColor;
        attribute vec4 aMat;
        attribute vec2 aUv;

        uniform mat4 uMVP;
        uniform mat4 uModel;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying vec4 vMat;
        varying vec2 vUv;

        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            mat3 normalMat = mat3(
                uModel[0].xyz,
                uModel[1].xyz,
                uModel[2].xyz
            );
            vNormal = normalize(normalMat * aNormal);
            vColor = aColor;
            vMat = aMat;
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val WORLD_FRAG = """
        precision mediump float;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying vec4 vMat;
        varying vec2 vUv;

        uniform sampler2D uTex;
        uniform float uUseTex;
        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uGroundColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uNightFactor;
        uniform float uTime;
        uniform float uStressMode;
        uniform float uTrainX;
        uniform float uCutawayMode;
        uniform float uAlphaOverride;

        vec3 heatColor(float t) {
            vec3 c0 = vec3(0.08, 0.52, 0.96);
            vec3 c1 = vec3(0.18, 0.84, 0.48);
            vec3 c2 = vec3(1.00, 0.72, 0.16);
            vec3 c3 = vec3(1.00, 0.25, 0.24);
            if (t < 0.33) return mix(c0, c1, t / 0.33);
            if (t < 0.66) return mix(c1, c2, (t - 0.33) / 0.33);
            return mix(c2, c3, (t - 0.66) / 0.34);
        }

        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);

            float matType = vMat.w;
            float roughness = vMat.x;
            float emissive = vMat.y;
            float stressBase = vMat.z;

            // Sample real procedural mipmapped surface texture modulated by vertex albedo
            vec3 texSample = uUseTex > 0.5 ? texture2D(uTex, vUv).rgb : vec3(1.0);
            vec3 baseColor = vColor.rgb;

            if (matType < 0.5) {
                // Aged weathered sandy-limestone concrete + contact AO near waterline & arch soffit
                float waterAO = smoothstep(-2.0, 9.0, vWorldPos.y);
                float soffitAO = mix(0.76, 1.0, smoothstep(-0.8, 0.3, N.y));
                baseColor = mix(baseColor, baseColor * texSample * 1.24, 0.86) * mix(0.66, 1.0, waterAO) * soffitAO;
            } else if (matType < 1.5) {
                // Granite masonry piers & Khortytsia rock bluffs
                float shoreAO = smoothstep(-1.0, 5.5, vWorldPos.y);
                baseColor = mix(baseColor, baseColor * texSample * 1.32, 0.88) * mix(0.56, 1.0, shoreAO);
            } else if (matType < 2.5) {
                // Natural foliage, pines & grassy steppe plateau
                baseColor = mix(baseColor, baseColor * texSample * 1.22, 0.82);
            } else if (matType < 3.5) {
                // Asphalt, steel rails, Meteor aluminum hull & glazed cabin windows
                baseColor = mix(baseColor, baseColor * texSample * 1.28, uUseTex * 0.55);
            }

            // Cutaway / tier-color highlight mode
            if (uCutawayMode > 0.5 && stressBase > 0.01) {
                if (vWorldPos.y > 46.5) {
                    baseColor = mix(baseColor, vec3(0.31, 0.76, 0.97), 0.55);
                } else if (vWorldPos.y > 35.8) {
                    baseColor = mix(baseColor, vec3(0.96, 0.65, 0.14), 0.55);
                } else if (vWorldPos.y > 5.0 && abs(vWorldPos.z) > 3.5) {
                    baseColor = mix(baseColor, vec3(0.40, 0.85, 0.55), 0.40);
                }
            }

            // Dynamic stress heatmap mode reacting live to passing train
            if (uStressMode > 0.5 && stressBase > 0.01) {
                float dxTrain = abs(vWorldPos.x - uTrainX);
                float trainInfluence = exp(-(dxTrain * dxTrain) / (2.0 * 50.0 * 50.0));
                float dynamicStress = clamp(stressBase * 0.78 + trainInfluence * 0.48 * stressBase, 0.05, 1.0);
                float pulse = 0.90 + 0.10 * sin(uTime * 3.8 - vWorldPos.y * 0.22);
                vec3 hc = heatColor(dynamicStress) * pulse;
                baseColor = mix(baseColor, hc, 0.78);
            }

            // Hemisphere sky/river ambient + directional Blinn-Phong sun
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * baseColor * 1.06;
            float diff = max(dot(N, L), 0.0);
            float wrapDiff = max((dot(N, L) + 0.28) / 1.28, 0.0);
            vec3 diffuse = baseColor * uSunColor * mix(diff, wrapDiff, 0.34);

            // Crisp specular glint on glossy Meteor hull/glass, rails, road, and wet granite
            float shininess = mix(64.0, 7.0, roughness);
            float specStrength = mix(0.68, 0.05, roughness);
            float spec = pow(max(dot(N, H), 0.0), shininess) * specStrength * step(0.0, diff);
            vec3 specular = uSunColor * spec;

            // Subtle Fresnel rim highlight for sculptural depth
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2);
            vec3 rim = uSkyColor * fresnel * (0.18 + 0.20 * uNightFactor);

            // Signature illuminated upper railway arcade & warm tower uplighting at dusk/night!
            vec3 floodLight = vec3(0.0);
            if (uNightFactor > 0.04 && stressBase > 0.05 && abs(vWorldPos.x) < 290.0) {
                float arcadeBand = smoothstep(37.5, 42.0, vWorldPos.y) * (1.0 - smoothstep(46.2, 50.8, vWorldPos.y));
                float bayMod = 0.65 + 0.35 * cos(vWorldPos.x * 0.62);
                float arcadeGlow = arcadeBand * bayMod * smoothstep(2.0, 6.2, abs(vWorldPos.z) + 1.5);

                float dyArch = vWorldPos.y - 22.0;
                float archGlow = exp(-(dyArch * dyArch) / 180.0) * smoothstep(2.0, 12.0, vWorldPos.y) * 0.16;
                float towerGlow = smoothstep(50.0, 56.0, vWorldPos.y) * (1.0 - smoothstep(59.0, 64.0, vWorldPos.y)) * 0.28;
                floodLight = vec3(1.0, 0.78, 0.44) * (arcadeGlow * 0.92 + archGlow + towerGlow) * uNightFactor;
            }

            // Emissive lamps, Meteor searchlight, train windows & red beacons
            float emissiveActive = matType > 3.5 ? mix(0.42, 1.55, uNightFactor) : (emissive * mix(0.18, 1.35, uNightFactor));
            vec3 emisColor = baseColor * emissiveActive;

            vec3 lit = ambient + diffuse + specular + rim + floodLight + emisColor;

            if (uStressMode > 0.5 && stressBase > 0.01) {
                lit = mix(lit, baseColor * 1.15, 0.42);
            }

            // Exponential atmospheric distance fog matching sky horizon
            float dist = length(uCamPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.52)), 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);

            // Subtle ACES-like filmic tone mapping
            finalColor = finalColor / (finalColor + vec3(0.86));
            finalColor = pow(max(finalColor, vec3(0.0)), vec3(1.0 / 1.08));

            gl_FragColor = vec4(finalColor, vColor.a * uAlphaOverride);
        }
    """

    // Animated Dnieper river water shader v2.0 (explicitly matched mediump uniforms!)
    const val WATER_VERT = """
        attribute vec3 aPos;
        uniform mat4 uMVP;
        uniform mediump float uTime;
        uniform mediump float uWaveAmp;
        uniform mediump vec2 uMeteorPos;
        uniform mediump vec2 uMeteorFwd;
        uniform mediump float uShowMeteor;

        varying vec3 vWorldPos;
        varying float vWaveHeight;

        void main() {
            vec3 p = aPos;
            float dist = length(p.xz);
            float fade = clamp(1.0 - dist / 1400.0, 0.05, 1.0);
            float w1 = sin(p.x * 0.055 + uTime * 1.35) * cos(p.z * 0.045 + uTime * 0.92);
            float w2 = sin(p.x * 0.11 - p.z * 0.09 + uTime * 1.85) * 0.45;
            float w3 = cos(p.x * 0.025 + p.z * 0.075 - uTime * 0.7) * 0.75;
            float h = (w1 + w2 + w3) * uWaveAmp * fade;

            // Physical Kelvin V-wake crest lifting behind the speeding Soviet Meteor
            if (uShowMeteor > 0.5) {
                vec2 rel = p.xz - uMeteorPos;
                vec2 right = vec2(uMeteorFwd.y, -uMeteorFwd.x);
                float fwd = dot(rel, uMeteorFwd);
                float lat = abs(dot(rel, right));
                if (fwd < 16.0 && fwd > -110.0 && lat < 42.0) {
                    float back = max(0.0, 12.0 - fwd);
                    float wakeEdge = 2.6 + back * 0.27;
                    float band = abs(lat - wakeEdge);
                    float crest = exp(-(band * band) / 14.0) * (1.0 - smoothstep(10.0, 105.0, back));
                    h += crest * sin(band * 1.15 - uTime * 6.0) * 0.55;
                }
            }

            p.y += h;
            vWorldPos = p;
            vWaveHeight = h;
            gl_Position = uMVP * vec4(p, 1.0);
        }
    """

    const val WATER_FRAG = """
        precision mediump float;

        varying vec3 vWorldPos;
        varying float vWaveHeight;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyZenith;
        uniform vec3 uSkyHorizon;
        uniform vec3 uWaterDeep;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform mediump float uTime;
        uniform float uNightFactor;
        uniform mediump float uWaveAmp;
        uniform mediump vec2 uMeteorPos;
        uniform mediump vec2 uMeteorFwd;
        uniform mediump float uShowMeteor;
        uniform float uTrainX;
        uniform float uShowTrain;

        // Evaluates the analytical Preobrazhensky Bridge silhouette height mask at plane z = 0
        // Returns vec2(solidMask, arcadeGlowMask)
        vec2 bridgeSilhouette(float x, float y) {
            if (abs(x) > 306.0 || y < 0.0 || y > 63.0) return vec2(0.0);

            // Solid pier trunks + tall open-portal pylon towers at -232, -116, 0, +116, +232
            float nearPier = 0.0;
            for (int i = -2; i <= 2; i++) {
                float px = float(i) * 116.0;
                float dx = abs(x - px);
                if (dx < 6.4) {
                    float pierH = (dx < 5.0 && y > 52.0 && y < 62.0) ? 1.0 : (y < 52.5 ? 1.0 : 0.0);
                    nearPier = max(nearPier, pierH);
                }
            }

            // Double deck bands: lower road (36.0..39.2) and upper rail (48.0..52.4)
            float lowerDeck = step(35.8, y) * (1.0 - step(39.4, y));
            float upperDeck = step(48.0, y) * (1.0 - step(52.4, y));

            // 4 soaring parabolic river arches spanning between piers (center -174, -58, +58, +174)
            float archSolid = 0.0;
            float arcadeLight = 0.0;
            if (abs(x) < 232.0) {
                float local = mod(x + 232.0, 116.0) - 58.0;
                float u = clamp(local / 53.4, -1.0, 1.0);
                float intrados = 34.4 - 29.2 * u * u;
                float extrados = intrados + 2.15 + 1.30 * u * u;
                if (y >= intrados && y <= extrados) {
                    archSolid = 1.0;
                }
                // Spandrel columns under road deck
                if (y > extrados && y < 36.2) {
                    float colWave = abs(sin((local + 58.0) * 0.34));
                    if (colWave > 0.78) archSolid = max(archSolid, 0.85);
                }
                // Upper colonnade gallery between road & rail decks (glows warm amber at night!)
                if (y > 39.2 && y < 48.2) {
                    float galWave = abs(sin((local + 58.0) * 0.62));
                    if (galWave > 0.65) archSolid = max(archSolid, 0.82);
                    else arcadeLight = 0.92;
                }
            }

            float solid = max(nearPier, max(max(lowerDeck, upperDeck), archSolid));
            return vec2(solid, arcadeLight);
        }

        void main() {
            vec2 uv = vWorldPos.xz;

            // Multi-octave procedural animated river ripples
            float nx = cos(uv.x * 0.22 + uTime * 1.7) * 0.12
                     + sin(uv.x * 0.52 - uv.y * 0.37 + uTime * 2.4) * 0.06
                     + cos(uv.x * 0.08 + uv.y * 0.11 - uTime * 0.9) * 0.09
                     + sin(uv.x * 1.15 + uv.y * 0.85 + uTime * 3.1) * 0.03;
            float nz = sin(uv.y * 0.24 + uTime * 1.5) * 0.12
                     + cos(uv.y * 0.48 + uv.x * 0.31 - uTime * 2.1) * 0.06
                     + sin(uv.y * 0.09 - uv.x * 0.06 + uTime * 1.2) * 0.09
                     + cos(uv.y * 1.05 - uv.x * 0.92 + uTime * 2.8) * 0.03;

            // Dynamic Kelvin V-wake normal ripples & foam behind the speeding Soviet Meteor
            float meteorFoam = 0.0;
            vec3 meteorGlow = vec3(0.0);
            if (uShowMeteor > 0.5) {
                vec2 rel = uv - uMeteorPos;
                vec2 right = vec2(uMeteorFwd.y, -uMeteorFwd.x);
                float fwd = dot(rel, uMeteorFwd);
                float lat = dot(rel, right);
                float absLat = abs(lat);

                if (fwd < 42.0 && fwd > -108.0 && absLat < 46.0) {
                    if (fwd < 16.0) {
                        float back = max(0.0, 13.0 - fwd);
                        float fade = 1.0 - smoothstep(10.0, 102.0, back);
                        float wakeEdge = 2.6 + back * 0.27;
                        float dArm = abs(absLat - wakeEdge);
                        // Oscillating diverging Kelvin wave bands
                        float waveBand = sin(dArm * 1.45 - uTime * 7.2) * exp(-(dArm * dArm) / 18.0) * fade;
                        float armSign = lat >= 0.0 ? 1.0 : -1.0;
                        nx += right.x * armSign * waveBand * 0.34;
                        nz += right.y * armSign * waveBand * 0.34;

                        // Frothy twin V-wake foam ribbons
                        float armFoam = (1.0 - smoothstep(0.6, 3.8 + back * 0.04, dArm)) * fade;
                        // Rooster-tail prop-wash turbulence directly aft of hydrofoil struts
                        float jetFade = 1.0 - smoothstep(8.0, 56.0, back);
                        float jetWidth = 1.8 + back * 0.08;
                        float jetFoam = (1.0 - smoothstep(0.4, jetWidth, absLat)) * jetFade
                            * (0.62 + 0.38 * sin(back * 0.65 - uTime * 9.5 + nx * 8.0));
                        // Bright bow-foil spray splash around forward wings (fwd ~ 8)
                        float bowDist = length(vec2(absLat - 4.8, fwd - 8.2));
                        float bowSpray = (1.0 - smoothstep(0.8, 5.2, bowDist)) * 0.95;

                        meteorFoam = clamp(max(max(armFoam * 0.78, jetFoam * 0.88), bowSpray), 0.0, 0.96);
                    }
                    // Meteor bow searchlight cone reflecting ahead on dark water
                    if (uNightFactor > 0.06 && fwd > 6.0 && fwd < 42.0) {
                        float coneW = 2.5 + (fwd - 6.0) * 0.22;
                        float coneMask = (1.0 - smoothstep(0.0, coneW, absLat))
                            * (1.0 - smoothstep(10.0, 42.0, fwd));
                        meteorGlow += vec3(0.95, 0.94, 0.80) * coneMask * 0.42 * uNightFactor;
                    }
                    // Subtle red/green navigation reflection under the hull
                    if (uNightFactor > 0.1 && abs(fwd - 4.0) < 10.0 && absLat < 12.0) {
                        float navFade = (1.0 - smoothstep(2.0, 12.0, absLat)) * (1.0 - smoothstep(3.0, 10.0, abs(fwd - 4.0)));
                        vec3 navCol = lat < 0.0 ? vec3(1.0, 0.18, 0.16) : vec3(0.18, 0.95, 0.45);
                        meteorGlow += navCol * navFade * 0.28 * uNightFactor;
                    }
                }
            }

            float scale = clamp(0.45 + uWaveAmp * 1.15, 0.35, 1.8);
            vec3 N = normalize(vec3(nx * scale, 1.0, nz * scale));
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 R = reflect(-V, N);

            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0), 3.2);
            fresnel = clamp(0.12 + fresnel * 0.84, 0.0, 0.96);

            // Natural depth gradient: deep cobalt channel -> translucent emerald-olive shallows near granite banks
            float shallowMask = smoothstep(200.0, 268.0, abs(vWorldPos.x));
            float caustic = 0.5 + 0.5 * sin(uv.x * 0.42 + uv.y * 0.35 + uTime * 2.1);
            vec3 shallowColor = mix(vec3(0.09, 0.28, 0.30), vec3(0.06, 0.13, 0.19), uNightFactor)
                * (0.90 + 0.20 * caustic);
            vec3 deepTint = mix(uWaterDeep, uWaterDeep * 1.52, clamp(vWaveHeight * 0.6 + 0.5, 0.0, 1.0));
            vec3 baseWater = mix(deepTint, shallowColor, shallowMask * 0.68);

            // Reflected sky dome gradient
            vec3 reflSky = mix(uSkyHorizon, uSkyZenith, clamp(R.y * 1.65, 0.0, 1.0));
            vec3 col = mix(baseWater, reflSky, fresnel);

            // TRUE ANALYTICAL BRIDGE REFLECTION (arches, pylon towers, decks & glowing arcade!)
            if (R.y > 0.01 && vWorldPos.z * R.z < 0.0 && abs(vWorldPos.z) < 340.0) {
                float tHit = -vWorldPos.z / R.z;
                if (tHit > 0.0 && tHit < 520.0) {
                    float hitX = vWorldPos.x + R.x * tHit;
                    float hitY = R.y * tHit;
                    vec2 sil = bridgeSilhouette(hitX, hitY);
                    float distFade = 1.0 - smoothstep(140.0, 340.0, abs(vWorldPos.z));

                    if (sil.x > 0.05) {
                        vec3 dayConcrete = vec3(0.54, 0.47, 0.37) * mix(vec3(0.75), uSunColor * 1.05, 0.55);
                        vec3 nightConcrete = vec3(0.08, 0.09, 0.13);
                        vec3 bridgeReflCol = mix(dayConcrete, nightConcrete, uNightFactor * 0.88);
                        float reflStrength = sil.x * distFade * clamp(0.28 + fresnel * 0.58, 0.0, 0.72);
                        col = mix(col, bridgeReflCol, reflStrength);
                    }
                    if (sil.y > 0.05 && uNightFactor > 0.05) {
                        col += vec3(1.0, 0.74, 0.34) * sil.y * distFade * 0.58 * uNightFactor;
                    }
                }
            }

            // Glittering sun/moon specular ribbon across water
            vec3 H = normalize(L + V);
            float sunSpec = pow(max(dot(N, H), 0.0), 210.0) * 1.65;
            float sunBroad = pow(max(dot(N, H), 0.0), 24.0) * 0.26;
            col += uSunColor * (sunSpec + sunBroad);

            // Shimmering warm amber & cool white bridge reflection columns + moving train lights at night
            if (uNightFactor > 0.05 && abs(vWorldPos.z) < 250.0) {
                float bridgeDist = abs(vWorldPos.z);
                float withinSpan = 1.0 - smoothstep(235.0, 300.0, abs(vWorldPos.x));
                float warmColumns = 0.5 + 0.5 * sin(vWorldPos.x * 0.19 + nx * 9.0);
                float shimmer = exp(-(bridgeDist * bridgeDist) / 4600.0) * withinSpan;
                col += vec3(1.0, 0.72, 0.30) * shimmer * warmColumns * 0.44 * uNightFactor;
                float whiteStars = pow(max(0.0, sin(vWorldPos.x * 0.08 + nz * 14.0)), 6.0);
                col += vec3(0.86, 0.95, 1.0) * shimmer * whiteStars * 0.24 * uNightFactor;

                // Live moving reflection of the passing train & locomotive headlight!
                if (uShowTrain > 0.5 && abs(vWorldPos.x - uTrainX + 45.0) < 120.0) {
                    float alongTrain = uTrainX - vWorldPos.x;
                    if (alongTrain > 0.0 && alongTrain < 110.0) {
                        float carMask = 0.55 + 0.45 * sin(alongTrain * 0.85 + nx * 6.0);
                        float trainStreak = exp(-(bridgeDist * bridgeDist) / 3600.0) * carMask;
                        col += vec3(1.0, 0.80, 0.42) * trainStreak * 0.36 * uNightFactor;
                    }
                    float dxHead = abs(vWorldPos.x - (uTrainX + 12.0));
                    if (dxHead < 26.0) {
                        float headBeam = (1.0 - smoothstep(0.0, 26.0, dxHead))
                            * exp(-(bridgeDist * bridgeDist) / 2800.0);
                        col += vec3(1.0, 0.96, 0.82) * headBeam * 0.46 * uNightFactor;
                    }
                }
            }

            col += meteorGlow;

            // Soft shoreline foam, around the 5 piers, plus dynamic Meteor V-wake & spray!
            float shoreFoam = smoothstep(226.0, 268.0, abs(vWorldPos.x));
            float foamWave = 0.5 + 0.5 * sin(uv.y * 0.32 + uTime * 1.9 + uv.x * 0.2);
            float pierFoam = 0.0;
            for (int i = -2; i <= 2; i++) {
                float px = float(i) * 116.0;
                float d = length(vec2((vWorldPos.x - px) * 1.15, vWorldPos.z * 0.52));
                pierFoam = max(pierFoam, 1.0 - smoothstep(8.2, 14.0, d));
            }
            float totalFoam = clamp(
                max((shoreFoam * 0.44 + pierFoam * 0.72) * (0.55 + 0.45 * foamWave), meteorFoam * 0.92),
                0.0, 0.92
            );
            vec3 foamColor = mix(vec3(0.89, 0.94, 0.99), vec3(0.36, 0.48, 0.60), uNightFactor);
            col = mix(col, foamColor, totalFoam);

            // Distance fog matching atmospheric horizon
            float dist = length(uCamPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-pow(max(dist * uFogDensity, 0.0), 1.48)), 0.0, 1.0);
            col = mix(col, uFogColor, fogFactor);

            gl_FragColor = vec4(col, 0.96);
        }
    """

    const val SKY_VERT = """
        attribute vec3 aPos;
        uniform mat4 uMVP;
        varying vec3 vDir;

        void main() {
            vDir = normalize(aPos);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SKY_FRAG = """
        precision mediump float;
        varying vec3 vDir;

        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uZenithColor;
        uniform vec3 uMidColor;
        uniform vec3 uHorizonColor;
        uniform float uTime;
        uniform float uNightFactor;

        float cloudNoise(vec2 p) {
            float c = sin(p.x * 1.7 + uTime * 0.025) * cos(p.y * 2.1 - uTime * 0.015);
            c += sin(p.x * 3.8 - p.y * 2.9 + uTime * 0.04) * 0.5;
            c += cos(p.x * 6.3 + p.y * 5.2 - uTime * 0.03) * 0.25;
            return c;
        }

        void main() {
            vec3 dir = normalize(vDir);
            float h = clamp(dir.y, 0.0, 1.0);

            vec3 sky = mix(uHorizonColor, uMidColor, smoothstep(0.0, 0.28, h));
            sky = mix(sky, uZenithColor, smoothstep(0.22, 0.85, h));

            if (dir.y < 0.0) {
                sky = mix(uHorizonColor, uZenithColor * 0.35, clamp(-dir.y * 3.0, 0.0, 1.0));
            }

            vec3 L = normalize(uSunDir);
            float sunDot = max(dot(dir, L), 0.0);
            float halo = pow(sunDot, 10.0) * mix(0.38, 0.12, uNightFactor);
            float glow = pow(sunDot, 96.0) * mix(0.75, 0.45, uNightFactor);
            float disc = smoothstep(0.9985, 0.9994, sunDot);
            sky += uSunColor * (halo + glow + disc * 1.8);

            if (dir.y > 0.04) {
                vec2 cloudUv = dir.xz / (dir.y + 0.18);
                float n = cloudNoise(cloudUv * 1.25);
                float cloudMask = smoothstep(0.28, 1.25, n) * smoothstep(0.04, 0.25, dir.y) * (1.0 - smoothstep(0.35, 0.95, dir.y));
                vec3 cloudLit = mix(vec3(0.95, 0.93, 0.92), uSunColor * 1.15, 0.38 + 0.4 * pow(sunDot, 3.0));
                cloudLit = mix(cloudLit, vec3(0.16, 0.22, 0.34), uNightFactor * 0.88);
                sky = mix(sky, cloudLit, cloudMask * mix(0.42, 0.22, uNightFactor));
            }

            if (uNightFactor > 0.35 && dir.y > 0.1) {
                vec2 starCell = floor(dir.xz * 260.0 / (dir.y + 0.4));
                float rnd = fract(sin(dot(starCell, vec2(127.1, 311.7))) * 43758.5453);
                if (rnd > 0.995) {
                    float twinkle = 0.65 + 0.35 * sin(uTime * 2.5 + rnd * 90.0);
                    sky += vec3(0.85, 0.92, 1.0) * twinkle * smoothstep(0.35, 0.95, uNightFactor) * smoothstep(0.1, 0.4, dir.y);
                }
            }

            gl_FragColor = vec4(sky, 1.0);
        }
    """

    const val LINE_VERT = """
        attribute vec3 aPos;
        attribute vec4 aColor;
        uniform mat4 uMVP;
        varying vec4 vColor;

        void main() {
            vColor = aColor;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val LINE_FRAG = """
        precision mediump float;
        varying vec4 vColor;
        uniform float uAlpha;

        void main() {
            gl_FragColor = vec4(vColor.rgb, vColor.a * uAlpha);
        }
    """

    fun compileProgram(vertSrc: String, fragSrc: String, name: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc, "$name.vert")
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc, "$name.frag")
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("GlShaders", "Failed to link $name: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String, label: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("GlShaders", "Compile error in $label: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
