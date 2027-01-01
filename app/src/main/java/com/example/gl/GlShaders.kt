package com.example.gl

import android.opengl.GLES20
import android.util.Log

/**
 * GLSL ES 1.00 shaders designed for 100% compatibility across real Android GPUs
 * and software GL emulators, delivering rich atmospheric lighting, procedural
 * surface detail, animated river reflections, sky dome gradients, glowing night
 * lamps, stress heatmap visualization, and architectural wireframe mode.
 */
object GlShaders {

    // Main world PBR-inspired lit shader (bridge concrete, granite cliffs, trees, vehicles)
    // Attribute layout:
    //   aPos: vec3
    //   aNormal: vec3
    //   aColor: vec4 (rgb = albedo, a = alpha)
    //   aMat: vec4 (x = roughness 0..1, y = emissiveStrength 0..1, z = stressFactor 0..1, w = materialType: 0=concrete, 1=rock, 2=foliage, 3=metal/asphalt, 4=emissive)
    const val WORLD_VERT = """
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec4 aColor;
        attribute vec4 aMat;

        uniform mat4 uMVP;
        uniform mat4 uModel;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying vec4 vMat;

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
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val WORLD_FRAG = """
        precision mediump float;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying vec4 vMat;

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

        float hash31(vec3 p) {
            p = fract(p * 0.1031);
            p += dot(p, p.yzx + 33.33);
            return fract((p.x + p.y) * p.z);
        }

        vec3 heatColor(float t) {
            vec3 c0 = vec3(0.08, 0.52, 0.96); // low blue
            vec3 c1 = vec3(0.18, 0.84, 0.48); // moderate green
            vec3 c2 = vec3(1.00, 0.72, 0.16); // high amber
            vec3 c3 = vec3(1.00, 0.25, 0.24); // peak coral-red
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

            // Procedural surface micro-grain so concrete, granite, and foliage never look flat
            vec3 baseColor = vColor.rgb;
            if (matType < 0.5) {
                // Architectural concrete: subtle formwork striations and weathering AO near waterline
                float strata = sin(vWorldPos.y * 0.85) * 0.025 + sin(vWorldPos.x * 0.22) * 0.015;
                float grain = (hash31(floor(vWorldPos * 0.65)) - 0.5) * 0.04;
                float waterAO = smoothstep(-2.0, 9.5, vWorldPos.y);
                baseColor = baseColor * (0.97 + strata + grain) * mix(0.68, 1.0, waterAO);
            } else if (matType < 1.5) {
                // Khortytsia granite rock: layered mineral variation & darker damp shore base
                float veins = sin(vWorldPos.x * 0.14 + vWorldPos.y * 0.28 + sin(vWorldPos.z * 0.11) * 2.0) * 0.08;
                float speck = (hash31(floor(vWorldPos * 0.35)) - 0.5) * 0.09;
                float shoreAO = smoothstep(-1.0, 6.0, vWorldPos.y);
                baseColor = baseColor * (1.0 + veins + speck) * mix(0.55, 1.0, shoreAO);
            } else if (matType < 2.5) {
                // Foliage / meadow grass variation
                float patchNoise = sin(vWorldPos.x * 0.09) * cos(vWorldPos.z * 0.08) * 0.07;
                baseColor *= (1.0 + patchNoise);
            }

            // Cutaway / tier-color highlight mode
            if (uCutawayMode > 0.5) {
                if (stressBase > 0.01) {
                    if (vWorldPos.y > 46.5) {
                        baseColor = mix(baseColor, vec3(0.31, 0.76, 0.97), 0.55); // upper railway deck cyan
                    } else if (vWorldPos.y > 35.8) {
                        baseColor = mix(baseColor, vec3(0.96, 0.65, 0.14), 0.55); // lower road deck amber
                    } else if (vWorldPos.y > 5.0 && abs(vWorldPos.z) > 3.5) {
                        baseColor = mix(baseColor, vec3(0.40, 0.85, 0.55), 0.40); // parabolic arches emerald
                    }
                }
            }

            // Stress / force-flow heatmap mode reacting dynamically to passing train
            if (uStressMode > 0.5 && stressBase > 0.01) {
                float dxTrain = abs(vWorldPos.x - uTrainX);
                float trainInfluence = exp(-(dxTrain * dxTrain) / (2.0 * 48.0 * 48.0));
                float dynamicStress = clamp(stressBase * 0.78 + trainInfluence * 0.48 * stressBase, 0.05, 1.0);
                float pulse = 0.90 + 0.10 * sin(uTime * 3.8 - vWorldPos.y * 0.22);
                vec3 hc = heatColor(dynamicStress) * pulse;
                baseColor = mix(baseColor, hc, 0.78);
            }

            // Hemisphere sky/river ambient + directional Blinn-Phong sun
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * baseColor;
            float diff = max(dot(N, L), 0.0);
            float wrapDiff = max((dot(N, L) + 0.25) / 1.25, 0.0);
            vec3 diffuse = baseColor * uSunColor * mix(diff, wrapDiff, 0.35);

            // Soft specular glint on rails, concrete edges, vehicles
            float shininess = mix(48.0, 6.0, roughness);
            float specStrength = mix(0.55, 0.06, roughness);
            float spec = pow(max(dot(N, H), 0.0), shininess) * specStrength * step(0.0, diff);
            vec3 specular = uSunColor * spec;

            // Subtle architectural rim light for dramatic silhouette separation
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
            vec3 rim = uSkyColor * fresnel * (0.20 + 0.18 * uNightFactor);

            // Warm bridge architectural floodlighting at dusk & night along piers/arches
            vec3 floodLight = vec3(0.0);
            if (uNightFactor > 0.05 && stressBase > 0.05 && abs(vWorldPos.x) < 270.0) {
                float lampSpacing = abs(mod(vWorldPos.x + 9.5, 19.0) - 9.5);
                float deckGlow = exp(-pow(vWorldPos.y - 40.5, 2.0) / 18.0) * exp(-lampSpacing * lampSpacing / 12.0);
                float archGlow = exp(-pow(vWorldPos.y - 21.0, 2.0) / 200.0) * smoothstep(2.0, 12.0, vWorldPos.y);
                float pierNearest = min(abs(vWorldPos.x - 116.0), min(abs(vWorldPos.x + 116.0), abs(vWorldPos.x)));
                float pierGlow = exp(-pierNearest * pierNearest / 220.0) * smoothstep(0.0, 8.0, vWorldPos.y) * (1.0 - smoothstep(16.0, 42.0, vWorldPos.y));
                floodLight = vec3(1.0, 0.72, 0.36) * (deckGlow * 0.55 + archGlow * 0.14 + pierGlow * 0.32) * uNightFactor;
            }

            // Emissive lamps, headlights, taillights, train windows
            float emissiveActive = matType > 3.5 ? mix(0.35, 1.45, uNightFactor) : (emissive * mix(0.18, 1.35, uNightFactor));
            vec3 emisColor = baseColor * emissiveActive;

            vec3 lit = ambient + diffuse + specular + rim + floodLight + emisColor;

            // If stress mode active, keep glow crisp even at night
            if (uStressMode > 0.5 && stressBase > 0.01) {
                lit = mix(lit, baseColor * 1.15, 0.42);
            }

            // Exponential atmospheric distance fog matching sky horizon
            float dist = length(uCamPos - vWorldPos);
            float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.55));
            fogFactor = clamp(fogFactor, 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);

            // Subtle ACES-like filmic tone mapping
            finalColor = finalColor / (finalColor + vec3(0.88));
            finalColor = pow(max(finalColor, vec3(0.0)), vec3(1.0 / 1.08));

            gl_FragColor = vec4(finalColor, vColor.a * uAlphaOverride);
        }
    """

    // Animated Dnieper river water shader with Gerstner-like wave displacement & Fresnel sky reflection
    const val WATER_VERT = """
        attribute vec3 aPos;
        uniform mat4 uMVP;
        uniform mediump float uTime;
        uniform mediump float uWaveAmp;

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

        void main() {
            vec2 uv = vWorldPos.xz;
            // Multi-octave procedural animated wave normal
            float nx = cos(uv.x * 0.18 + uTime * 1.6) * 0.12
                     + sin(uv.x * 0.43 - uv.y * 0.31 + uTime * 2.2) * 0.06
                     + cos(uv.x * 0.07 + uv.y * 0.09 - uTime * 0.9) * 0.09;
            float nz = sin(uv.y * 0.21 + uTime * 1.4) * 0.12
                     + cos(uv.y * 0.39 + uv.x * 0.27 - uTime * 2.0) * 0.06
                     + sin(uv.y * 0.08 - uv.x * 0.05 + uTime * 1.1) * 0.09;
            float scale = clamp(0.4 + uWaveAmp * 1.2, 0.35, 1.8);
            vec3 N = normalize(vec3(nx * scale, 1.0, nz * scale));
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 R = reflect(-V, N);

            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.6);
            fresnel = clamp(0.08 + fresnel * 0.88, 0.0, 0.96);

            vec3 reflSky = mix(uSkyHorizon, uSkyZenith, clamp(R.y * 1.8, 0.0, 1.0));
            vec3 shallowTint = uWaterDeep * 1.55;
            vec3 baseWater = mix(uWaterDeep, shallowTint, clamp(vWaveHeight * 0.6 + 0.5, 0.0, 1.0));

            vec3 col = mix(baseWater, reflSky, fresnel);

            // Glittering sun/moon specular path across water
            vec3 H = normalize(L + V);
            float sunSpec = pow(max(dot(N, H), 0.0), 190.0) * 1.55;
            float sunBroad = pow(max(dot(N, H), 0.0), 22.0) * 0.28;
            col += uSunColor * (sunSpec + sunBroad);

            // Soft reflection of warm bridge deck lights across the river at night!
            if (uNightFactor > 0.05 && abs(vWorldPos.z) < 200.0) {
                float bridgeDist = abs(vWorldPos.z);
                float withinSpan = 1.0 - smoothstep(210.0, 285.0, abs(vWorldPos.x));
                float lampBand = 0.6 + 0.4 * sin(vWorldPos.x * 0.33 + nx * 6.0);
                float shimmer = exp(-(bridgeDist * bridgeDist) / 2600.0) * withinSpan * lampBand;
                col += vec3(1.0, 0.66, 0.26) * shimmer * 0.48 * uNightFactor;
            }

            // Soft shoreline foam near riverbanks and around the 5 bridge piers
            float shoreFoam = smoothstep(225.0, 268.0, abs(vWorldPos.x));
            float foamWave = 0.5 + 0.5 * sin(uv.y * 0.32 + uTime * 1.9 + uv.x * 0.2);
            float pierFoam = 0.0;
            for (int i = -2; i <= 2; i++) {
                float px = float(i) * 116.0;
                float d = length(vec2((vWorldPos.x - px) * 1.15, vWorldPos.z * 0.52));
                pierFoam = max(pierFoam, 1.0 - smoothstep(8.2, 13.5, d));
            }
            float totalFoam = clamp((shoreFoam * 0.45 + pierFoam * 0.72) * (0.55 + 0.45 * foamWave), 0.0, 0.78);
            vec3 foamColor = mix(vec3(0.84, 0.91, 0.96), vec3(0.32, 0.42, 0.52), uNightFactor);
            col = mix(col, foamColor, totalFoam);

            // Distance fog
            float dist = length(uCamPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.48)), 0.0, 1.0);
            col = mix(col, uFogColor, fogFactor);

            gl_FragColor = vec4(col, 0.94);
        }
    """

    // Atmospheric sky dome shader with sun disc, halo, and subtle drifting horizon clouds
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

            // Below horizon mirrors warm haze smoothly
            if (dir.y < 0.0) {
                sky = mix(uHorizonColor, uZenithColor * 0.35, clamp(-dir.y * 3.0, 0.0, 1.0));
            }

            // Soft sun / moon halo & glowing disc
            vec3 L = normalize(uSunDir);
            float sunDot = max(dot(dir, L), 0.0);
            float halo = pow(sunDot, 10.0) * mix(0.38, 0.12, uNightFactor);
            float glow = pow(sunDot, 96.0) * mix(0.75, 0.45, uNightFactor);
            float disc = smoothstep(0.9985, 0.9994, sunDot);
            sky += uSunColor * (halo + glow + disc * 1.8);

            // Subtle high-altitude clouds
            if (dir.y > 0.04) {
                vec2 cloudUv = dir.xz / (dir.y + 0.18);
                float n = cloudNoise(cloudUv * 1.25);
                float cloudMask = smoothstep(0.28, 1.25, n) * smoothstep(0.04, 0.25, dir.y) * (1.0 - smoothstep(0.35, 0.95, dir.y));
                vec3 cloudLit = mix(vec3(0.95, 0.93, 0.92), uSunColor * 1.15, 0.38 + 0.4 * pow(sunDot, 3.0));
                cloudLit = mix(cloudLit, vec3(0.16, 0.22, 0.34), uNightFactor * 0.88);
                sky = mix(sky, cloudLit, cloudMask * mix(0.42, 0.22, uNightFactor));
            }

            // Subtle stars at night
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

    // Unlit colored line/wireframe & force-vector arrow shader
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
