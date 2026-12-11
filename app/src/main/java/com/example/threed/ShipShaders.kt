package com.example.threed

/**
 * Strict OpenGL ES 2.0 / GLSL ES 1.00 shaders for rendering the 3D Vingilot vessels
 * directly aligned with the ocean shader camera and lit by the live sea-and-sky atmosphere.
 */
object ShipShaders {

    const val VERTEX_SHADER = """
precision highp float;

attribute vec3 aPos;
attribute vec3 aNormal;
attribute vec2 aUV;
attribute vec3 aTangent;
attribute float aClothWeight;

uniform mat4 uVP;
uniform mat4 uModel;
uniform float uTime;
uniform float uWindStrength;
uniform float uIsSail;

varying vec3 vWorldPos;
varying vec3 vNormal;
varying vec3 vTangent;
varying vec2 vUV;

vec3 safeNormV(vec3 v, vec3 fallback) {
    float len2 = dot(v, v);
    return len2 > 1e-4 ? (v * inversesqrt(len2)) : fallback;
}

void main() {
    vec3 pos = aPos;
    vec3 norm = aNormal;
    if (uIsSail > 0.5 && aClothWeight > 0.001) {
        float w = aClothWeight * (0.18 + 0.82 * uWindStrength);
        float wave1 = sin(pos.x * 2.6 + pos.y * 1.4 - uTime * 3.1);
        float wave2 = cos(pos.y * 3.1 - pos.z * 2.0 + uTime * 2.2);
        float wave3 = sin(pos.x * 5.8 - pos.y * 4.4 - uTime * 4.2);
        float flutter = (wave1 * 0.55 + wave2 * 0.30 + wave3 * 0.15) * 0.075 * w;
        float swell = 0.075 * w * (0.5 + 0.5 * sin(uTime * 1.15));
        pos += norm * (flutter + swell);
        norm = safeNormV(norm + vec3((wave1 + wave3 * 0.5) * 0.11 * w, wave2 * 0.07 * w, 0.0), vec3(0.0, 0.0, 1.0));
    }
    vec4 worldPos = uModel * vec4(pos, 1.0);
    vWorldPos = worldPos.xyz;

    // uModel columns carry uniform scale along ship axes; normalizing gives exact world normal/tangent
    vNormal = safeNormV((uModel * vec4(norm, 0.0)).xyz, vec3(0.0, 1.0, 0.0));
    vTangent = safeNormV((uModel * vec4(aTangent, 0.0)).xyz, vec3(1.0, 0.0, 0.0));
    vUV = aUV;
    gl_Position = uVP * worldPos;
}
"""

    const val FRAGMENT_SHADER = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

varying vec3 vWorldPos;
varying vec3 vNormal;
varying vec3 vTangent;
varying vec2 vUV;

uniform sampler2D uAlbedoMap;
uniform sampler2D uNormalMap;
uniform sampler2D uRoughAoMap;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uMoonDir;
uniform vec3 uMoonColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uOceanDeep;
uniform vec3 uSunsetGlow;
uniform vec3 uWaterGlint;
uniform vec3 uCloudWarm;
uniform float uSunsetStr;
uniform float uNight;
uniform float uOvercast;
uniform float uVivid;
uniform vec3 uSilmarilWorldPos;
uniform float uSilmarilGlow;
uniform float uWaterlineY;
uniform float uFogAmt;

uniform float uRoughness;
uniform float uMetallic;
uniform float uSpecular;
uniform float uEmissiveBoost;
uniform float uIsSail;

float safePow(float x, float p) {
    return pow(clamp(x, 1e-4, 1e6), p);
}

vec3 safeNormalize(vec3 v, vec3 fallback) {
    float len2 = dot(v, v);
    return len2 > 1e-4 ? (v * inversesqrt(len2)) : fallback;
}

float safeComp(float v) {
    return (v >= 0.0 && v <= 64.0) ? min(v, 1.0) : (v > 64.0 ? 1.0 : 0.0);
}

vec3 filmicToneShip(vec3 rawX, float sunsetStr) {
    vec3 x = max(rawX, vec3(0.0));
    vec3 acesCurve = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
    float peak = max(x.r, max(x.g, x.b));
    float compPeak = (peak * (1.95 * peak + 0.07)) / (peak * (1.88 * peak + 0.62) + 0.11);
    vec3 hueKept = x * (compPeak / max(peak, 1e-4));
    float coreDesat = smoothstep(1.1, 4.2, peak) * 0.26;
    vec3 warmCore = vec3(compPeak) * vec3(1.0, 0.94, 0.82);
    vec3 sunsetCurve = clamp(mix(hueKept, warmCore, coreDesat), 0.0, 1.0);
    return mix(acesCurve, sunsetCurve, 0.55 + 0.45 * clamp(sunsetStr, 0.0, 1.0));
}

vec3 sampleProceduralIBL(vec3 R, vec3 sunDir) {
    float upMask = smoothstep(-0.18, 0.22, R.y);
    vec3 skyEnv = mix(uSkyHorizon, uSkyZenith, safePow(clamp(R.y, 0.0, 1.0), 0.55));
    float horizonBand = 1.0 - smoothstep(-0.05, 0.35, R.y);
    skyEnv += uCloudWarm * 0.24 * uSunsetStr * horizonBand;
    vec3 seaEnv = mix(uOceanDeep * 1.45, uSkyHorizon * 0.68, smoothstep(-0.8, 0.0, R.y));
    vec2 rHoriz = vec2(R.x, R.z);
    vec2 sHoriz = vec2(sunDir.x, sunDir.z);
    float rLen2 = dot(rHoriz, rHoriz);
    float sLen2 = dot(sHoriz, sHoriz);
    float glintAlign = (rLen2 > 1e-4 && sLen2 > 1e-4)
        ? max(dot(rHoriz * inversesqrt(rLen2), sHoriz * inversesqrt(sLen2)), 0.0)
        : 0.0;
    seaEnv += uWaterGlint * 0.30 * uSunsetStr * (0.35 + 0.65 * glintAlign);
    vec3 env = mix(seaEnv, skyEnv, upMask);
    float sunGlint = safePow(max(dot(R, sunDir), 0.0), 24.0) * (1.0 - 0.65 * uOvercast);
    env += mix(uSunColor, uSunsetGlow, uSunsetStr * 0.35) * sunGlint * 0.48;
    return env;
}

void main() {
    if (vWorldPos.y < uWaterlineY - 0.42) {
        discard;
    }

    vec3 albedo = clamp(texture2D(uAlbedoMap, vUV).rgb, 0.0, 1.0);
    vec3 nSample = texture2D(uNormalMap, vUV).xyz * 2.0 - 1.0;
    vec3 rao = clamp(texture2D(uRoughAoMap, vUV).rgb, 0.0, 1.0);
    float texRough = rao.r;
    float texAo = mix(0.50, 1.0, rao.g);
    float sheenMask = rao.b;

    vec3 N = safeNormalize(vNormal, vec3(0.0, 1.0, 0.0));
    if (!gl_FrontFacing && uIsSail > 0.5) {
        N = -N;
    }
    vec3 rawT = vTangent - N * dot(vTangent, N);
    vec3 fallbackT = cross(N, abs(N.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0));
    vec3 T = safeNormalize(dot(rawT, rawT) > 1e-4 ? rawT : fallbackT, vec3(1.0, 0.0, 0.0));
    vec3 B = cross(N, T);
    vec3 worldN = safeNormalize(T * nSample.x + B * nSample.y + N * nSample.z, N);

    vec3 V = safeNormalize(uCameraPos - vWorldPos, vec3(0.0, 0.0, -1.0));
    vec3 L = safeNormalize(uSunDir, vec3(0.0, 0.3, 0.95));
    vec3 H = safeNormalize(L + V, worldN);

    float rough = clamp(mix(uRoughness, texRough, 0.65), 0.04, 0.96);
    float specScale = uSpecular;

    if (uIsSail < 0.5 && uEmissiveBoost < 0.01 && vWorldPos.y < uWaterlineY + 0.65) {
        float wet = 1.0 - smoothstep(uWaterlineY - 0.12, uWaterlineY + 0.65, vWorldPos.y);
        albedo *= mix(1.0, 0.64, wet);
        rough = mix(rough, 0.07, wet);
        specScale *= mix(1.0, 1.55, wet);
    }

    vec2 nHoriz = vec2(worldN.x, worldN.z);
    vec2 lHoriz = vec2(L.x, L.z);
    float nH2 = dot(nHoriz, nHoriz);
    float lH2 = dot(lHoriz, lHoriz);
    float sunSideBounce = (nH2 > 1e-4 && lH2 > 1e-4)
        ? clamp(dot(nHoriz * inversesqrt(nH2), lHoriz * inversesqrt(lH2)) * 0.5 + 0.5, 0.0, 1.0)
        : 0.5;

    float downFacing = clamp(-worldN.y * 0.5 + 0.5, 0.0, 1.0);
    vec3 waterBounce = uOceanDeep * (1.05 + 0.60 * (1.0 - uNight))
        + uWaterGlint * (0.30 + 0.60 * sunSideBounce) * (0.20 + 0.80 * uSunsetStr) * (1.0 - 0.55 * uOvercast)
        + uMoonColor * (0.34 + 0.30 * sunSideBounce) * uNight;
    vec3 nightSkyFloor = uSkyHorizon * (0.36 * uNight + 0.16 * uSunsetStr);
    vec3 skySideCol = max(
        mix(uSkyHorizon * 0.78, uAmbientColor * 1.24, smoothstep(-0.05, 0.85, worldN.y)),
        nightSkyFloor
    );
    skySideCol += uCloudWarm * 0.34 * uSunsetStr * (0.38 + 0.62 * sunSideBounce);
    vec3 hemiAmbient = mix(skySideCol, waterBounce, downFacing * 0.62) * texAo;

    float cloudAtten = 1.0 - 0.56 * uOvercast;
    float NdotL = max(dot(worldN, L), 0.0);
    float wrapDiff = clamp((dot(worldN, L) + 0.36 + 0.32 * uOvercast) / (1.36 + 0.32 * uOvercast), 0.0, 1.0);
    float sunKey = mix(NdotL, wrapDiff, 0.24 + 0.42 * uOvercast) * cloudAtten;
    vec3 warmSunCol = mix(uSunColor, mix(uSunColor, uSunsetGlow * 1.40, 0.38), uSunsetStr);

    float shininess = mix(165.0, 12.0, rough);
    float specPow = safePow(max(dot(worldN, H), 0.0), shininess) * cloudAtten;
    vec3 specTint = uIsSail > 0.5
        ? mix(albedo, vec3(0.92, 0.96, 1.0), 0.68)
        : mix(vec3(1.0), albedo, uMetallic);

    vec3 color = albedo * (hemiAmbient + warmSunCol * sunKey * 0.92);
    color += specTint * warmSunCol * specPow * specScale * 0.72;

    vec3 Lm = safeNormalize(uMoonDir, vec3(0.0, 0.45, 0.89));
    float mNdotL = max(dot(worldN, Lm), 0.0);
    float mWrap = clamp((dot(worldN, Lm) + 0.35) / 1.35, 0.0, 1.0);
    float mDiff = mix(mNdotL, mWrap, 0.28 + 0.20 * uNight);
    vec3 Hm = safeNormalize(Lm + V, worldN);
    float mSpec = safePow(max(dot(worldN, Hm), 0.0), shininess * 0.8) * cloudAtten;
    color += albedo * uMoonColor * mDiff * 0.96 * texAo;
    color += specTint * uMoonColor * mSpec * specScale * 0.52;

    vec3 R = reflect(-V, worldN);
    vec3 envCol = sampleProceduralIBL(R, L);
    float NdotV = clamp(dot(worldN, V), 0.0, 1.0);
    float fresnel = safePow(1.0 - NdotV, 3.8);
    float envWeight = (mix(0.08, 0.58, uMetallic) + fresnel * 0.34 + sheenMask * 0.16) * (1.0 - rough * 0.76) * texAo;
    color += mix(vec3(1.0), albedo, uMetallic * 0.8) * envCol * envWeight;

    if (uIsSail > 0.5) {
        float backLight = safePow(max(dot(V, -L), 0.0), 2.0) * (0.34 + 0.38 * uSunsetStr) * cloudAtten;
        float silverThreadSheen = safePow(1.0 - NdotV, 2.0) * (0.15 + 0.17 * sheenMask);
        color += albedo * warmSunCol * backLight;
        color += albedo * hemiAmbient * wrapDiff * 0.24;
        color += mix(vec3(0.88, 0.94, 1.0), uCloudWarm, uSunsetStr * 0.55) * silverThreadSheen;
    }

    vec3 toSil = uSilmarilWorldPos - vWorldPos;
    float silDist = length(toSil);
    vec3 silDir = toSil / max(silDist, 0.001);
    float silAtten = 1.0 / (1.0 + 0.032 * silDist + 0.0030 * silDist * silDist);
    float silDiff = max(dot(worldN, silDir), uIsSail > 0.5 ? 0.40 : 0.18);
    vec3 silLightCol = vec3(1.0, 0.96, 0.86) * uSilmarilGlow * 1.82;
    vec3 silH = safeNormalize(silDir + V, worldN);
    float silSpec = safePow(max(dot(worldN, silH), 0.0), shininess * 0.75);
    color += albedo * silLightCol * silDiff * silAtten * texAo;
    color += specTint * silLightCol * silSpec * silAtten * specScale * 0.64;

    vec3 rimCol = mix(warmSunCol, mix(max(uSkyHorizon, vec3(0.14, 0.22, 0.36)) * 1.15, uCloudWarm, uSunsetStr * 0.55), 0.58);
    color += rimCol * fresnel * (0.14 + 0.16 * uMetallic) * texAo;

    if (uEmissiveBoost > 0.01) {
        float coreGlow = 0.75 + 0.25 * NdotV;
        float duskNightEmissive = mix(0.20, 1.0, clamp(uNight * 1.2 + uSunsetStr * 0.58 + uOvercast * 0.22, 0.0, 1.0));
        vec3 emCol = uEmissiveBoost > 2.5 ? vec3(1.0, 0.97, 0.90) : vec3(0.92, 0.95, 0.98);
        float emScale = uEmissiveBoost > 2.5 ? (0.38 + 0.62 * uSilmarilGlow) : duskNightEmissive;
        color += emCol * uEmissiveBoost * emScale * coreGlow;
    }

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-dist * (0.0007 + 0.014 * uFogAmt + 0.002 * uOvercast));
    color = mix(color, uFogColor, clamp(fogFactor, 0.0, 0.92));

    color = filmicToneShip(color, uSunsetStr);
    color = pow(max(color, vec3(1e-4)), vec3(1.0 / 2.2));
    if (uVivid > 0.5) {
        float vl = dot(color, vec3(0.299, 0.587, 0.114));
        color = mix(vec3(vl), color, 1.20);
        color = mix(color, color * color * (3.0 - 2.0 * color), 0.26);
    } else {
        color = mix(color, color * color * (3.0 - 2.0 * color), 0.18);
    }
    color = vec3(safeComp(color.r), safeComp(color.g), safeComp(color.b));
    float farFade = 1.0 - smoothstep(460.0, 680.0, dist);
    gl_FragColor = vec4(color * farFade, farFade);
}
"""
}
