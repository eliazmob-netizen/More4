export const VERTEX_SHADER = `
attribute vec2 a;
void main() {
  gl_Position = vec4(a, 0.0, 1.0);
}
`;

export const SCENE_FRAGMENT_SHADER = `
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

uniform vec2 uRes, uTilt;
uniform float uTime, uCloud, uWind, uRain, uFog, uFlash, uMoonPh, uMoonL, uStar, uWDir, uStarRot, uBow, uBolt, uNight, uVivid, uSunsetStr;
uniform float uNightShade, uNormBase, uCamAz, uSingleScreen, uViewBoundX;
uniform vec3 uObj, uLook, uCloudLayers;
uniform vec4 uLH;
uniform vec3 uSun, uSunL, uSunD, uMoon, uAmb, uPole;
uniform vec3 uSunsetGlow, uSunsetZenith, uSunsetCloudWarm, uSunsetCloudCool, uSunsetWaterGlint;
uniform sampler2D uSky, uNrm;

float safePow(float x, float p) { return pow(max(x, 1e-5), p); }
float safeAtan(float y, float x) { return atan(y, abs(x) < 1e-5 ? (x < 0.0 ? -1e-5 : 1e-5) : x); }

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }

float noise(vec2 p) {
  vec2 i = floor(p), f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  return mix(
    mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
    mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
    f.y
  );
}

float fbm(vec2 p) {
  float a = 0.5, s = 0.0;
  for (int i = 0; i < 5; i++) {
    s += a * noise(p);
    p = mat2(1.6, 1.2, -1.2, 1.6) * p;
    a *= 0.5;
  }
  return s;
}

float fbm3(vec2 p) {
  float a = 0.5, s = 0.0;
  for (int i = 0; i < 3; i++) {
    s += a * noise(p);
    p = mat2(1.6, 1.2, -1.2, 1.6) * p;
    a *= 0.5;
  }
  return s;
}

vec3 lut(vec3 d) {
  float az = safeAtan(d.x, d.z) + uCamAz;
  float u = fract(az / 6.2831853 + 0.5);
  float el = asin(clamp(d.y, 0.0, 1.0));
  vec2 sz = vec2(128.0, 32.0);
  vec2 tc = vec2(u * sz.x - 0.5, clamp(sqrt(max(el / 1.5707963, 0.0)) * sz.y - 0.5, 0.0, sz.y - 1.0));
  vec2 i = floor(tc), fr = tc - i;
  fr = fr * fr * fr * (fr * (fr * 6.0 - 15.0) + 10.0);
  float i0 = mod(i.x + sz.x, sz.x);
  float i1 = mod(i.x + 1.0 + sz.x, sz.x);
  float j0 = clamp(i.y, 0.0, sz.y - 1.0);
  float j1 = clamp(i.y + 1.0, 0.0, sz.y - 1.0);
  vec3 c00 = texture2D(uSky, vec2((i0 + 0.5) / sz.x, (j0 + 0.5) / sz.y)).rgb;
  vec3 c10 = texture2D(uSky, vec2((i1 + 0.5) / sz.x, (j0 + 0.5) / sz.y)).rgb;
  vec3 c01 = texture2D(uSky, vec2((i0 + 0.5) / sz.x, (j1 + 0.5) / sz.y)).rgb;
  vec3 c11 = texture2D(uSky, vec2((i1 + 0.5) / sz.x, (j1 + 0.5) / sz.y)).rgb;
  vec3 c = mix(mix(c00, c10, fr.x), mix(c01, c11, fr.x), fr.y);
  return c * c * 4.0;
}

vec3 rotAxis(vec3 v, vec3 k, float a) {
  float c = cos(a), s = sin(a);
  return v * c + cross(k, v) * s + k * dot(k, v) * (1.0 - c);
}

vec3 starField(vec3 rd) {
  vec3 q = rotAxis(rd, uPole, uStarRot);
  vec3 total = vec3(0.0);

  // Layer 1: Hero August stars with stellar temperatures & crisp visibility
  {
    vec3 g = q * 58.0;
    vec3 id = floor(g);
    vec3 f = fract(g) - 0.5;
    float h = hash3(id);
    vec3 o = vec3(hash3(id + 1.7), hash3(id + 3.1), hash3(id + 5.3)) - 0.5;
    float dd = length(f - o * 0.65);
    float px = 58.0 * 1.85 / max(uNormBase, 2.0);
    float b = smoothstep(max(0.16, px), 0.0, dd) * step(0.964, h) * (0.45 + 0.85 * hash3(id + 9.1));
    float tw = 0.78 + 0.22 * sin(uTime * (2.4 + 1.8 * fract(h * 37.0)) + h * 60.0);
    float temp = hash3(id + 13.7);
    vec3 col = mix(vec3(1.0, 0.82, 0.62), mix(vec3(0.96, 0.98, 1.0), vec3(0.72, 0.86, 1.0), smoothstep(0.45, 0.95, temp)), smoothstep(0.1, 0.65, temp));
    total += col * b * tw * 1.35;
  }

  // Layer 2: Dense fine August star dust
  {
    vec3 g = q * 116.0;
    vec3 id = floor(g);
    vec3 f = fract(g) - 0.5;
    float h = hash3(id + 29.1);
    vec3 o = vec3(hash3(id + 2.3), hash3(id + 4.7), hash3(id + 7.9)) - 0.5;
    float dd = length(f - o * 0.62);
    float px = 116.0 * 1.55 / max(uNormBase, 2.0);
    float b = smoothstep(max(0.18, px), 0.0, dd) * step(0.945, h) * (0.30 + 0.55 * hash3(id + 11.3));
    total += vec3(0.86, 0.92, 1.0) * b * 0.72;
  }

  return total * smoothstep(0.0, 0.14, rd.y);
}

vec3 milky(vec3 rd) {
  vec3 q = rotAxis(rd, uPole, uStarRot);
  float galCoord = dot(q, normalize(vec3(0.44, 0.18, 0.88)));
  float g4 = galCoord * 4.2;
  float g2 = galCoord * 2.1;
  float band = exp(-(g4 * g4));
  float wide = exp(-(g2 * g2));
  vec2 muv = vec2(safeAtan(q.x, q.z) * 2.4 + q.y * 1.8, galCoord * 6.0);
  float cloudTex = fbm(muv * 1.9);
  float fineTex = fbm(muv * 4.8 + vec2(3.7, 1.9));
  // Dark cosmic dust rift down the center of the August Milky Way
  float rOff = (galCoord + (cloudTex - 0.5) * 0.09) * 16.0;
  float rift = exp(-(rOff * rOff));
  float qy = q.y - 0.15;
  float coreMask = clamp(0.45 + 0.75 * exp(-(qy * qy) * 3.0), 0.0, 1.2);
  vec3 coreCol = vec3(0.92, 0.80, 0.66);
  vec3 armCol = vec3(0.48, 0.62, 0.96);
  vec3 col = mix(armCol, coreCol, band * 0.65 * coreMask);
  float lum = (band * (0.42 + 0.75 * cloudTex) + wide * 0.22 * fineTex) * (1.0 - 0.52 * rift);
  return col * lum * 0.72 * smoothstep(0.0, 0.16, rd.y);
}

float meteor(vec3 rd) {
  float period = 6.5;
  float cyc = floor(uTime / period);
  float ph = fract(uTime / period);
  if (ph > 0.16) return 0.0;
  float t = ph / 0.16;
  float r1 = hash(vec2(cyc, 1.7));
  float r2 = hash(vec2(cyc, 5.3));
  vec2 start = vec2((r1 - 0.5) * 0.95, 0.24 + r2 * 0.28);
  vec2 dir = normalize(vec2(r1 > 0.5 ? -0.82 : 0.82, -0.52));
  vec2 p = rd.xy / max(rd.z, 0.25);
  vec2 head = start + dir * (t * 0.34);
  vec2 rel = p - head;
  float along = dot(rel, -dir);
  float perp = abs(dot(rel, vec2(-dir.y, dir.x)));
  float len = 0.085;
  float streak = smoothstep(0.0028, 0.0, perp) * smoothstep(0.0, 0.015, along) * (1.0 - smoothstep(0.02, len, along));
  float env = smoothstep(0.0, 0.15, t) * (1.0 - smoothstep(0.55, 1.0, t));
  return streak * env * step(0.12, rd.y) * step(0.2, rd.z) * 1.4;
}

vec3 skyBase(vec3 rd) {
  vec3 c = lut(rd);
  if (uVivid > 0.5) {
    float bl = dot(c, vec3(0.30, 0.59, 0.11));
    c = mix(vec3(bl), c, 1.28);
  }

  // Natural deep midnight indigo gradient at night, adjustable with uNightShade (darker <-> lighter)
  if (uNight > 0.01) {
    float nightTone = clamp(1.0 + uNightShade * 0.78, 0.24, 1.85);
    float h = clamp(rd.y, 0.0, 1.0);
    vec3 nightZenith = vec3(0.012, 0.024, 0.062) * nightTone;
    vec3 nightHorizon = vec3(0.036, 0.062, 0.128) * nightTone * (1.0 + 0.35 * uCloud);
    vec3 nightSky = mix(nightHorizon, nightZenith, smoothstep(0.0, 0.55, h));
    // Subtle silver-blue lunar atmospheric scatter near the Moon
    float moonCos = max(dot(rd, uMoon), 0.0);
    nightSky += vec3(0.06, 0.09, 0.16) * (0.65 + 0.35 * nightTone) * safePow(moonCos, 3.0) * uMoonL * (0.6 + 0.4 * uCloud);
    c = max(c * mix(1.0, nightTone, 0.45 * uNight), nightSky * uNight * (1.0 - 0.35 * uSunsetStr));
  }

  if (uSunsetStr > 0.01) {
    float lum = max(dot(c, vec3(0.30, 0.59, 0.11)), 0.08);
    vec2 rdH = vec2(rd.x, rd.z);
    vec2 sunH = vec2(uSun.x, uSun.z);
    vec2 rdDir = dot(rdH, rdH) > 1e-6 ? normalize(rdH) : vec2(0.0, 1.0);
    vec2 sunDirH = dot(sunH, sunH) > 1e-6 ? normalize(sunH) : vec2(0.0, 1.0);
    float sDir = dot(rdDir, sunDirH);
    float towardSun = safePow(clamp(sDir * 0.5 + 0.5, 0.0, 1.0), 1.6);
    float antiSun = safePow(clamp(-sDir * 0.5 + 0.5, 0.0, 1.0), 1.8);
    float lowBand = exp(-max(rd.y, 0.0) * 6.5);
    float midDiff = (max(rd.y, 0.0) - 0.11) * 7.5;
    float midBand = exp(-(midDiff * midDiff));
    float highBand = smoothstep(0.12, 0.68, max(rd.y, 0.0));

    float clearK = (1.0 - 0.55 * uRain) * (1.0 - 0.45 * uFog);
    vec3 warmHaze = uSunsetGlow * (0.42 + 0.95 * safePow(towardSun, 1.4)) * max(lum * 1.6, 0.24);
    vec3 venusBelt = mix(uSunsetGlow, uSunsetZenith, 0.48) * vec3(1.12, 0.85, 1.08) * max(lum * 1.1, 0.14);
    vec3 softAntiHz = mix(uSunsetGlow, vec3(0.68, 0.74, 0.90), 0.56) * max(lum * 1.15, 0.16);
    vec3 zenithCol = uSunsetZenith * max(lum * 1.15, 0.11);

    c = mix(c, warmHaze, uSunsetStr * lowBand * (0.34 + 0.36 * towardSun) * clearK);
    c = mix(c, softAntiHz, uSunsetStr * lowBand * antiSun * 0.28 * clearK);
    c = mix(c, venusBelt, uSunsetStr * midBand * antiSun * 0.42 * clearK);
    c = mix(c, zenithCol, uSunsetStr * highBand * 0.38);

    float sunCos = max(dot(rd, uSun), 0.0);
    float aureole = safePow(sunCos, 16.0) * 0.14 + safePow(sunCos, 85.0) * 0.24;
    c += uSunsetGlow * aureole * uSunsetStr * (1.0 - 0.65 * uCloud) * clearK;
  }

  float dayW = clamp((uSun.y + 0.04) / 0.18, 0.0, 1.0);
  // Crisp daytime azure-silver atmospheric mist near horizon so noon sky is clean blue, never muddy olive-yellow
  if (dayW > 0.01 && uSunsetStr < 0.85) {
    float h = clamp(rd.y, 0.0, 1.0);
    float hzBand = exp(-h * 7.5);
    float skyLum = max(dot(c, vec3(0.30, 0.59, 0.11)), 0.16);
    vec3 pureDayHz = vec3(0.56, 0.76, 0.98) * max(skyLum * 1.12, 0.24);
    float cleanK = dayW * (1.0 - uSunsetStr) * (1.0 - 0.35 * uCloud);
    c = mix(c, pureDayHz, hzBand * 0.72 * cleanK);
  }

  float ov = clamp((max(uCloud, uCloudLayers.y) - 0.32) * 1.25, 0.0, 1.0) * dayW * (1.0 - 0.45 * uSunsetStr);
  if (ov > 0.01) {
    float lum = max(dot(c, vec3(0.30, 0.59, 0.11)), dot(uAmb, vec3(0.33)) * 1.6 + 0.14);
    vec3 tint = mix(vec3(0.86, 0.91, 0.96), vec3(0.80, 0.89, 1.0), uVivid);
    vec3 coolOv = tint * lum * (0.82 + 0.36 * smoothstep(0.0, 0.65, rd.y));
    coolOv *= 1.0 - 0.40 * uRain;
    c = mix(c, coolOv, ov * 0.75);
  }
  return c;
}

vec4 clouds(vec3 rd) {
  float m = smoothstep(0.0, 0.065, rd.y);
  vec2 p = rd.xz / (rd.y + 0.18) * 0.55 + vec2(uTime * 0.010 * (0.4 + uWind), uTime * 0.004);
  float f1 = fbm(p * 1.4);
  float f2 = fbm(p * 3.3 + 3.1);

  float midCov = max(uCloud * 0.88, uCloudLayers.y);
  float lowCov = max(uCloud * 0.75, uCloudLayers.x);
  float thrMid = 0.74 - midCov * 0.66;
  float thrLow = 0.78 - lowCov * 0.62;
  float dMid = f1 * 0.68 + f2 * 0.32;
  float dLow = f1 * 0.52 + f2 * 0.48;
  float aMid = smoothstep(thrMid, thrMid + 0.18, dMid);
  float aLow = smoothstep(thrLow, thrLow + 0.15, dLow);
  float a = clamp(max(aMid, aLow * 1.05), 0.0, 1.0) * m;

  // At night (unless heavy rain/storm), carve natural wispy breaks so Moon & stars shine dramatically between clouds
  if (uNight > 0.05) {
    float breakNoise = fbm3(p * 0.95 + vec2(7.3, 2.1));
    float clearRift = smoothstep(0.34, 0.76, breakNoise) * (1.0 - smoothstep(0.45, 0.95, uRain));
    a *= 1.0 - 0.52 * uNight * clearRift;
  }

  float d2 = fbm3((p + uSun.xz * 0.06) * 1.4);
  float lit = clamp(0.64 + (f1 - d2) * 4.6, 0.0, 1.0);
  if (uVivid > 0.5) { lit = smoothstep(0.08, 0.94, lit); }
  float thick = clamp(max((dMid - thrMid) * 2.2, (dLow - thrLow) * 2.8), 0.0, 1.0);

  float dayW = clamp((uSun.y + 0.03) / 0.20, 0.0, 1.0);
  float sunLum = dot(uSunL, vec3(0.30, 0.59, 0.11));
  vec3 neutralSun = vec3(0.96, 0.98, 1.0) * max(sunLum, 0.35 * dayW);
  float sunsetWarmth = smoothstep(0.40, 0.02, uSun.y) * (1.0 - smoothstep(0.55, 0.92, uCloud));
  vec3 cloudSun = mix(neutralSun, uSunL, sunsetWarmth);

  float ambLum = dot(uAmb, vec3(0.30, 0.59, 0.11));
  vec3 coolSlate = mix(vec3(0.78, 0.83, 0.90), vec3(0.66, 0.76, 0.92), uVivid);
  vec3 neutralAmb = mix(uAmb, coolSlate * max(ambLum, 0.18 * dayW), dayW * clamp(uCloud * 1.35, 0.0, 1.0));
  vec3 under = neutralAmb * (0.95 - 0.26 * thick - 0.12 * lowCov * smoothstep(0.2, 0.9, rd.y));
  vec3 topCol = mix(neutralAmb * 1.08, cloudSun, 0.75) * lit * (1.0 - 0.42 * thick);
  if (uVivid > 0.5) {
    topCol = mix(topCol, vec3(1.0, 0.99, 0.97) * max(dot(topCol, vec3(0.33)), 0.32 * dayW), 0.28 * dayW);
    topCol *= 1.12;
  }
  vec3 col = mix(under, topCol, 0.42 + 0.58 * lit);

  if (uSunsetStr > 0.01) {
    float sunCos = max(dot(rd, uSun), 0.0);
    float edgeMask = smoothstep(0.05, 0.55, a) * (1.0 - 0.65 * thick);
    float lowAngle = smoothstep(0.45, 0.02, rd.y);
    float rimGlow = clamp(lit * 0.65 + safePow(sunCos, 3.5) * 0.75 + edgeMask * 0.45, 0.0, 1.35);
    float bottomLight = lowAngle * (0.55 + 0.45 * safePow(sunCos, 1.5)) * (1.0 - 0.52 * thick);
    float lightPower = max(sunLum, 0.32) * (1.0 - 0.48 * uRain);

    vec3 warmLit = uSunsetCloudWarm * (0.65 + 0.85 * rimGlow) * lightPower * (0.75 + 0.45 * bottomLight);
    vec3 coolShadow = uSunsetCloudCool * max(ambLum * 1.4, 0.16) * (0.75 + 0.35 * (1.0 - thick));
    vec3 sunsetCloud = mix(coolShadow, warmLit, clamp(lit * 0.55 + bottomLight * 0.55 + safePow(sunCos, 4.0) * 0.50, 0.0, 1.0));

    float mieEdge = safePow(sunCos, 8.0) * edgeMask * (1.0 - thick * 0.6) * (1.0 - 0.5 * uRain);
    sunsetCloud += uSunsetCloudWarm * mieEdge * 0.95;

    col = mix(col, sunsetCloud, clamp(uSunsetStr * 0.92, 0.0, 1.0));
  }

  // Beautiful Night Clouds: velvet indigo shadows + silver-blue moonlight rims + lighthouse glow
  if (uNight > 0.02) {
    float nightTone = clamp(1.0 + uNightShade * 0.78, 0.24, 1.85);
    float dMoon = fbm3((p + uMoon.xz * 0.05) * 1.4);
    float moonLit = clamp(0.55 + (f1 - dMoon) * 4.4, 0.0, 1.0);
    float moonCos = max(dot(rd, uMoon), 0.0);
    float thinEdge = (1.0 - thick * 0.72) * smoothstep(0.04, 0.45, a);
    float silverRim = safePow(moonCos, 4.5) * thinEdge * 0.85 + safePow(moonCos, 18.0) * (1.0 - 0.45 * thick) * 1.05;
    vec3 nightBase = mix(vec3(0.018, 0.032, 0.072), vec3(0.052, 0.088, 0.165), moonLit * (1.0 - 0.45 * thick)) * nightTone;
    vec3 silverGlow = vec3(0.68, 0.82, 1.0) * (0.72 + 0.28 * nightTone) * (0.14 * moonLit + silverRim) * max(uMoonL, 0.25);
    vec3 nightCloud = nightBase + silverGlow;

    // Warm lighthouse atmospheric beam tint on low clouds near lighthouse
    if (uObj.x > 0.5) {
      float ax = safeAtan(rd.x, rd.z);
      float isCot = step(uLH.w, 0.5);
      float du = abs(ax - (uLH.x - 0.0055 * isCot));
      float beamSweep = uLH.y > 0.5 ? safePow(max(sin(uTime * (uLH.y < 1.5 ? 0.25 : 0.7)), 0.0), 4.0) : 0.6;
      float lhHalo = exp(-du * du * 42.0) * smoothstep(0.32, 0.02, rd.y) * (0.25 + 0.75 * beamSweep);
      nightCloud += vec3(1.0, 0.78, 0.42) * lhHalo * 0.18 * (1.0 - 0.5 * thick);
    }

    col = mix(col, nightCloud, clamp(uNight * (1.0 - 0.35 * uSunsetStr), 0.0, 1.0));
  }

  col *= 1.0 - 0.44 * uRain;
  return vec4(col, a);
}

vec3 sky(vec3 rd, bool disk) {
  vec3 c = skyBase(rd);
  float up = step(0.0, rd.y);

  // Stars, August Milky Way & Perseids behind clouds
  if (uStar > 0.01 && rd.y > 0.0) {
    c += starField(rd) * uStar * 1.45;
    c += milky(rd) * uStar * 1.15;
    if (uStar > 0.30) {
      c += vec3(0.95, 0.97, 1.0) * meteor(rd) * uStar;
    }
  }

  // Photorealistic luminous Moon with lunar maria, crater relief, earthshine & atmospheric corona
  vec3 moonContrib = vec3(0.0);
  if (uMoon.y > -0.12) {
    float R = 0.048;
    vec3 mCross = cross(vec3(0.0, 1.0, 0.0), uMoon);
    vec3 t1 = normalize(dot(mCross, mCross) < 1e-6 ? vec3(1.0, 0.0, 0.0) : mCross);
    vec3 t2 = cross(uMoon, t1);
    vec2 l = vec2(dot(rd, t1), dot(rd, t2)) / R;
    float r2 = dot(l, l);
    if (dot(rd, uMoon) > 0.0) {
      float a = 6.2831853 * uMoonPh;
      if (r2 < 1.0) {
        vec3 n = vec3(l.x, l.y, sqrt(max(1.0 - r2, 0.0)));
        float lam = dot(n, vec3(sin(a), 0.08, -cos(a)));
        float maria = fbm(l * 2.3 + vec2(1.8, 4.2));
        float craters = fbm3(l * 8.5 + vec2(6.1, 2.3));
        float micro = noise(l * 20.0);
        float alb = (0.46 + 0.42 * smoothstep(0.28, 0.72, maria)) * (0.82 + 0.18 * craters) * (0.9 + 0.1 * micro);
        float litFace = smoothstep(-0.08, 0.28, lam);
        float earthshine = 0.075;
        float limb = smoothstep(1.0, 0.92, sqrt(max(r2, 0.0)));
        moonContrib += vec3(1.0, 0.97, 0.90) * ((litFace * 2.6 + earthshine) * alb) * uMoonL * limb;
      }
      // Crisp inner bloom + wide silver-blue atmospheric corona
      moonContrib += vec3(0.72, 0.84, 1.0) * uMoonL * (0.28 * exp(-r2 * 0.22) + 0.085 * exp(-r2 * 0.032));
    }
  }

  vec4 cl = clouds(rd);
  // Clouds partially veil stars & moon, but thin cloud edges let moonlight glow softly through
  c = mix(c, cl.rgb, cl.a);
  float moonVeil = 1.0 - cl.a * 0.82;
  c += moonContrib * (moonVeil + cl.a * 0.12 * smoothstep(0.0, 0.5, uMoonL)) * up;

  // High wispy cirrus clouds catching late sunset or moonlight
  float highK = clamp(0.35 + uCloudLayers.z * 1.1, 0.0, 1.2);
  float ci = fbm3(vec2(rd.x * 2.2, rd.z * 8.5) / (rd.y + 0.35) + uTime * 0.01) * smoothstep(0.04, 0.48, rd.y) * highK * 0.55;
  float dayW = clamp((uSun.y + 0.03) / 0.20, 0.0, 1.0);
  vec3 ciDay = mix(uAmb * 1.25 + uSunL * 0.22, vec3(0.94, 0.96, 1.0) * max(dot(uAmb, vec3(0.33)) * 1.5 + 0.25, 0.35), dayW * clamp(uCloudLayers.z + uCloud * 0.5, 0.0, 1.0));
  vec3 ciNight = vec3(0.32, 0.44, 0.68) * max(uMoonL * 0.35, 0.08);
  vec3 ciCol = mix(mix(ciDay, ciNight, uNight * 0.85), uSunsetCloudWarm * max(dot(uAmb, vec3(0.33)) * 1.6 + 0.32, 0.38), uSunsetStr * 0.85);
  c = mix(c, ciCol, clamp((ci - 0.16) * 1.35, 0.0, 0.46) * (1.0 - cl.a * 0.6));

  if (disk) {
    float sunDot = dot(rd, uSun);
    float edgeOut = mix(0.99986, 0.99974, uSunsetStr);
    float edgeIn = mix(0.99993, 0.99985, uSunsetStr);
    float s = smoothstep(edgeOut, edgeIn, sunDot);
    // Solar limb darkening: warm amber-orange rim grading into bright molten-gold core
    float limb = smoothstep(edgeOut, 0.99997, sunDot);
    vec3 sunsetSunCore = mix(uSunsetGlow * vec3(1.25, 0.68, 0.24), vec3(1.0, 0.95, 0.78), limb);
    vec3 pureSun = mix(uSunD * 0.09, sunsetSunCore * 2.9, uSunsetStr);
    float corona = safePow(max(sunDot, 0.0), 220.0) * 0.55 + safePow(max(sunDot, 0.0), 34.0) * 0.14 * uSunsetStr;
    vec3 diskCol = pureSun * s + mix(uSunL, uSunsetGlow, uSunsetStr * 0.8) * corona * (1.0 - 0.55 * uRain);
    float sunVis = (1.0 - cl.a * 0.76) * up;
    c = mix(c, c + diskCol, sunVis);
  }

  {
    float sa = dot(rd, uSun);
    if (sa > 0.35 && uSun.y > -0.04) {
      vec3 sCross = cross(vec3(0.0, 1.0, 0.0), uSun);
      vec3 t1 = normalize(dot(sCross, sCross) < 1e-6 ? vec3(1.0, 0.0, 0.0) : sCross);
      vec3 t2 = cross(uSun, t1);
      float an = safeAtan(dot(rd, t2), dot(rd, t1));
      float ray = fbm3(vec2(an * 6.0, uTime * 0.02)) * fbm3(vec2(an * 13.0 + 4.0, uTime * 0.03));
      float k = safePow(max(sa, 0.0), 7.0) * smoothstep(0.2, 0.75, uCloud) * (1.0 - 0.35 * uCloud) * smoothstep(-0.04, 0.2, uSun.y) * (1.0 - smoothstep(0.55, 0.9, uSun.y));
      vec3 rayCol = mix(uSunL, uSunsetGlow * 1.2, uSunsetStr * 0.65);
      c += rayCol * ray * k * 0.55 * (0.4 + 0.6 * (1.0 - cl.a));
    }
  }

  if (uBow > 0.01) {
    float ang = acos(clamp(dot(rd, -uSun), -0.9999, 0.9999)) * 57.2958;
    for (int i = 0; i < 2; i++) {
      float c0 = i == 0 ? 41.0 : 51.5;
      float x = (ang - (c0 - 1.6)) / 3.2;
      if (x > 0.0 && x < 1.0) {
        float hue = i == 0 ? 0.76 * (1.0 - x) : 0.76 * x;
        vec3 rb = clamp(abs(mod(hue * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
        float w = smoothstep(0.0, 0.2, x) * smoothstep(1.0, 0.8, x);
        c += rb * w * uBow * (i == 0 ? 0.9 : 0.35) * (uAmb.g * 3.0 + 0.05) * (1.0 - cl.a) * up;
      }
    }
  }

  c += vec3(0.55, 0.6, 0.8) * uFlash * (0.35 + 0.65 * smoothstep(0.0, 0.6, rd.y)) * 1.2 * up;
  if (uFlash > 0.3) {
    float x0 = (uBolt - 0.5) * 0.9;
    float yy = rd.y / max(rd.z, 0.2);
    float ax = rd.x / max(rd.z, 0.2);
    float path = x0 + (fbm(vec2(yy * 22.0, uBolt * 9.0)) - 0.5) * 0.16 + (fbm(vec2(yy * 70.0, uBolt * 5.0)) - 0.5) * 0.04;
    c += vec3(0.7, 0.75, 1.0) * smoothstep(0.012, 0.0, abs(ax - path)) * step(0.0, yy) * (1.0 - smoothstep(0.2, 0.5, yy)) * uFlash * 1.8;
  }
  return c;
}

float aaFade(float freqScale, float px) {
  return 1.0 - smoothstep(0.16, 0.58, freqScale * px);
}

float aaVal(float n, float freqScale, float px) {
  return mix(0.5, n, aaFade(freqScale, px));
}

float lhBand(float v, float lo, float hi, float px) {
  return smoothstep(-px, px, v - lo) * smoothstep(-px, px, hi - v);
}

float lhBars(float v, float freq, float thresh, float px, bool useCos) {
  float wave = useCos ? abs(cos(v * freq)) : abs(sin(v * freq));
  float duty = 1.0 - 0.63661977 * asin(clamp(thresh, 0.0, 1.0));
  float fw = max(px * freq * sqrt(max(1.0 - thresh * thresh, 0.08)), 0.015);
  float sharp = smoothstep(thresh - fw, thresh + fw, wave);
  float nyq = smoothstep(0.24, 0.58, freq * px * 0.31830989);
  return mix(sharp, duty, nyq);
}

float lhCourses(float t, float rows, float span, float px, float lo, float hi) {
  float pyCell = px * rows / max(span, 1e-4);
  float w = max(hi - lo, pyCell * 1.1);
  float d = smoothstep(lo, lo + w, abs(fract(t * rows) - 0.5));
  return mix(d, 0.86, smoothstep(0.30, 0.80, pyCell));
}

float lhRect(vec2 p, vec2 lo, vec2 hi, float pa) {
  vec2 c = (lo + hi) * 0.5;
  vec2 r = (hi - lo) * 0.5;
  vec2 d = abs(p - c) - r;
  return smoothstep(-pa, pa, -max(d.x, d.y));
}

float lhBox(vec2 p, vec2 b, float pa) {
  vec2 d = abs(p) - b;
  return smoothstep(-pa, pa, -max(d.x, d.y));
}

float lhSeg(vec2 p, vec2 a, vec2 b, float r, float pa) {
  vec2 ab = b - a;
  float h = clamp(dot(p - a, ab) / max(dot(ab, ab), 1e-6), 0.0, 1.0);
  return smoothstep(-pa, pa, r - length(p - a - ab * h));
}

float lhGothic(vec2 p, float halfW, float hRect, float hArch, float pa) {
  float inY = smoothstep(-pa, pa, p.y) * smoothstep(-pa, pa, (hRect + hArch) - p.y);
  float tArch = clamp((p.y - hRect) / max(hArch, 1e-5), 0.0, 1.0);
  float wAtY = p.y <= hRect ? halfW : halfW * max(0.0, 1.0 - tArch * tArch * 0.92 - tArch * 0.08);
  return smoothstep(-pa, pa, wAtY - abs(p.x)) * inY;
}

vec2 lhWin(vec2 p, vec2 halfSz, vec2 divs, float frameW, float pa) {
  float outer = lhBox(p, halfSz + vec2(frameW), pa);
  float inner = lhBox(p, halfSz, pa);
  float sill = lhRect(p, vec2(-halfSz.x - frameW * 1.4, -halfSz.y - frameW * 1.6), vec2(halfSz.x + frameW * 1.4, -halfSz.y), pa);
  float fx = 1.5708 * divs.x / max(halfSz.x, 1e-5);
  float fy = 1.5708 * divs.y / max(halfSz.y, 1e-5);
  float bars = max(lhBars(p.x, fx, 0.84, pa, true), lhBars(p.y, fy, 0.84, pa, true)) * inner;
  float frame = clamp(max(outer - inner, max(sill, bars)), 0.0, 1.0);
  float glass = clamp(inner * (1.0 - bars), 0.0, 1.0);
  return vec2(frame, glass);
}

vec3 lhAshlar(vec2 pos, float seed, vec3 colA, vec3 colB, float rows, float px) {
  float pyCell = px * rows;
  float rowId = floor(pos.y * rows);
  float fy = fract(pos.y * rows);
  float xShift = fract(rowId * 0.5) * 0.5;
  float cols = rows * 0.55;
  float pxCell = px * cols;
  float colId = floor(pos.x * cols + xShift);
  float fx = fract(pos.x * cols + xShift);
  float mEy = max(0.11, pyCell * 0.95);
  float mEx = max(0.10, pxCell * 0.95);
  float mortar = smoothstep(0.03, 0.03 + mEy, min(fy, 1.0 - fy)) * smoothstep(0.02, 0.02 + mEx, min(fx, 1.0 - fx));
  float blkTone = hash(vec2(colId + seed * 7.0, rowId + seed * 13.0));
  float grain = aaVal(noise(pos * 460.0 + vec2(seed * 5.0)), 460.0, px);
  vec3 stone = mix(colA, colB, blkTone * 0.68 + grain * 0.32);
  vec3 detailed = mix(colA * 0.48, stone, mortar);
  vec3 avgStone = mix(colA, colB, 0.5) * 0.90;
  return mix(detailed, avgStone, smoothstep(0.32, 0.85, pyCell));
}

vec3 lhShingles(vec2 pos, vec3 colA, vec3 colB, float rows, float px) {
  float pyCell = px * rows;
  float rId = floor(pos.y * rows);
  float fy = fract(pos.y * rows);
  float cId = floor(pos.x * rows * 1.15 + rId * 0.37);
  float tone = hash(vec2(cId, rId));
  float courseEdge = smoothstep(0.0, max(0.22, pyCell * 0.9), fy) * (0.86 + 0.14 * fy);
  float grain = aaVal(noise(pos * 520.0), 520.0, px);
  vec3 detailed = mix(colA, colB, tone * 0.65 + grain * 0.35) * courseEdge;
  vec3 avgShingle = mix(colA, colB, 0.5) * 0.91;
  return mix(detailed, avgShingle, smoothstep(0.30, 0.82, pyCell));
}

vec4 objects(vec3 rd, out vec3 glow) {
  glow = vec3(0.0);
  if (uObj.x <= 0.5) return vec4(0.0);
  if (uSingleScreen > 0.5 && abs(uLH.x) > uViewBoundX + 0.32) {
    return vec4(0.0);
  }
  float ax = safeAtan(rd.x, rd.z), ay = asin(clamp(rd.y, -1.0, 1.0));
  float u = ax - uLH.x;
  float duskWin = clamp(max(uNight, uSunsetStr * 0.72), 0.0, 1.0);
  if ((abs(u) > 0.22 || ay >= 0.16 || ay <= -0.03) && uNight <= 0.01 && duskWin <= 0.02 && abs(uLH.w - 7.0) >= 0.2) {
    return vec4(0.0);
  }
  float pa = 1.3 / (max(uNormBase, 2.0) * 1.15);
  vec3 col = vec3(0.0);
  float al = 0.0;
  float la = safeAtan(uSun.x, uSun.z);

  if (uLH.w < 2.5) {
    float isCottage = step(uLH.w, 0.5);
    float isStriped = step(0.5, uLH.w) * step(uLH.w, 1.5);
    float towerShift = -0.0055 * isCottage;
    float ut = u - towerShift;
    if (abs(u) < 0.22 && ay < 0.16 && ay > -0.03) {
      vec3 hzc = skyBase(normalize(vec3(rd.x, 0.012, max(abs(rd.z), 0.1))));
      float by = -0.0025, h = 0.072;
      float w0 = mix(0.0074, 0.0082, step(1.5, uLH.w));
      float w1 = mix(0.0046, 0.0052, step(1.5, uLH.w));
      float islSpan = mix(0.052, 0.068, isCottage);
      float ux = abs(u) / islSpan;
      float crag = 0.78 + 0.26 * aaVal(noise(vec2(u * 140.0, 1.7)), 140.0, pa) + 0.18 * aaVal(noise(vec2(u * 340.0, 5.3)), 340.0, pa);
      float sb1 = (u + 0.034) / 0.013;
      float sb2 = (u - 0.038) / 0.014;
      float sideBoulder = exp(-(sb1 * sb1)) * 0.0042 + exp(-(sb2 * sb2)) * 0.0045;
      float isl = by + (mix(0.0085, 0.0102, isCottage) * safePow(max(1.0 - ux * ux, 0.0), 1.45) + sideBoulder * isCottage) * crag;
      float ti = (ay - (by + 0.007)) / h;
      float tpa = pa / h;
      float tw = mix(w0, w1, clamp(ti, 0.0, 1.0));
      float nx = clamp(ut / max(tw, 1e-4), -1.0, 1.0);
      float lam = clamp(nx * sin(la - uLH.x) + sqrt(max(1.0 - nx * nx, 0.0)) * cos(la - uLH.x) * 0.72 + 0.18, 0.0, 1.0);
      vec3 sunTint = mix(uSunL, uSunsetGlow * 1.12, uSunsetStr * 0.48);
      vec3 lit = uAmb * 2.2 + sunTint * lam * 0.58 + vec3(0.04, 0.07, 0.13) * uNight;
      float rockTex = aaVal(noise(vec2(u * 380.0, ay * 480.0)), 430.0, pa);
      float wetBand = 1.0 - smoothstep(by - 0.0005, by + 0.0030, ay);
      float aI = smoothstep(-pa, pa, isl - ay) * smoothstep(-pa, pa, ay + 0.0018) * smoothstep(-pa, pa, islSpan - abs(u));
      vec3 rockDry = mix(vec3(0.095, 0.090, 0.084), vec3(0.195, 0.175, 0.152), rockTex);
      vec3 rockLit = mix(rockDry, vec3(0.045, 0.048, 0.052), wetBand * 0.6) * (uAmb * 2.3 + uSunL * 0.46 * (0.32 + 0.68 * lam) + vec3(0.06, 0.09, 0.15) * uNight);
      float sfD = (ay - (by + 0.0004)) / 0.0011;
      float shoreFoam = exp(-(sfD * sfD)) * smoothstep(-pa, pa, islSpan * 0.92 - abs(u)) * (0.45 + 0.55 * aaVal(noise(vec2(u * 240.0, uTime * 0.4)), 240.0, pa));
      col = mix(rockLit, vec3(0.62, 0.68, 0.74) * (uAmb * 1.8 + sunTint * 0.35 + vec3(0.14, 0.18, 0.24) * uMoonL), shoreFoam * 0.42);
      al = aI;

      if (isCottage > 0.5) {
        float uc = u - 0.0112;
        float cw = 0.0124;
        float cyBase = by + 0.0042;
        float cyRoof = by + 0.0246;
        float inWall = smoothstep(-pa, pa, cw - abs(uc)) * lhBand(ay, cyBase, cyRoof, pa);
        float mason = aaVal(noise(vec2(uc * 420.0, ay * 520.0)), 470.0, pa);
        vec3 wallBase = mix(vec3(0.84, 0.80, 0.72), vec3(0.93, 0.90, 0.83), mason);
        float stonePlinthC = 1.0 - smoothstep(cyBase + 0.0032, cyBase + 0.0054, ay);
        vec3 wallCol = mix(wallBase, vec3(0.32, 0.30, 0.28), stonePlinthC) * (lit * (0.72 + 0.28 * lam));
        float eaveShade = 1.0 - 0.28 * smoothstep(cyRoof - 0.0022, cyRoof, ay);
        wallCol *= eaveShade;
        float dW1 = abs(uc + 0.0026);
        float dW2 = abs(uc - 0.0054);
        float wyMid = by + 0.0156;
        float dyWin = abs(ay - wyMid);
        float winFrame = max(smoothstep(-pa, pa, 0.0021 - dW1), smoothstep(-pa, pa, 0.0021 - dW2)) * smoothstep(-pa, pa, 0.0038 - dyWin);
        float winGlass = max(smoothstep(-pa, pa, 0.0015 - dW1), smoothstep(-pa, pa, 0.0015 - dW2)) * smoothstep(-pa, pa, 0.0031 - dyWin);
        vec3 glassDay = vec3(0.10, 0.14, 0.18) * lit;
        vec3 glassLit = vec3(1.0, 0.78, 0.36) * (1.2 + duskWin * 3.4);
        wallCol = mix(wallCol, vec3(0.18, 0.16, 0.14) * lit, winFrame);
        wallCol = mix(wallCol, mix(glassDay, glassLit, clamp(duskWin * 1.15, 0.0, 1.0)), winGlass);
        col = mix(col, wallCol, inWall);
        al = max(al, inWall);

        float roofHalf = 0.0144;
        float rSlope = 0.0106 * max(0.0, 1.0 - abs(uc) / roofHalf);
        float roofTop = cyRoof + rSlope;
        float inRoof = smoothstep(-pa, pa, ay - (cyRoof - 0.0010)) * smoothstep(-pa, pa, roofTop - ay) * smoothstep(-pa, pa, roofHalf - abs(uc));
        float inChim = smoothstep(-pa, pa, 0.0016 - abs(uc - 0.0068)) * lhBand(ay, cyRoof + 0.0028, cyRoof + 0.0138, pa);
        float chimCap = smoothstep(-pa, pa, 0.0021 - abs(uc - 0.0068)) * lhBand(ay, cyRoof + 0.0124, cyRoof + 0.0142, pa);
        vec3 chimCol = mix(vec3(0.26, 0.23, 0.21), vec3(0.16, 0.15, 0.14), chimCap) * lit;
        col = mix(col, chimCol, max(inChim, chimCap));
        al = max(al, max(inChim, chimCap));
        float slateTex = 0.88 + 0.22 * aaVal(noise(vec2(uc * 520.0, ay * 600.0)), 560.0, pa);
        float eaveEdge = smoothstep(pa, -pa, ay - (cyRoof + 0.0012));
        vec3 rCol = mix(vec3(0.14, 0.16, 0.20) * slateTex, vec3(0.06, 0.07, 0.09), eaveEdge) * lit;
        col = mix(col, rCol, inRoof);
        al = max(al, inRoof);
      }

      float inT = smoothstep(-pa, pa, tw - abs(ut)) * lhBand(ti, -0.02, 1.0, tpa);
      float cylShade = 0.56 + 0.44 * (1.0 - abs(nx) * 0.58);
      float masonry = aaVal(noise(vec2(nx * 14.0, ti * 48.0)), 900.0, pa);
      vec3 tc;
      if (isCottage > 0.5) {
        float basePlinth = 1.0 - smoothstep(0.11, 0.17, ti);
        float topCollar = smoothstep(-tpa, tpa, ti - 0.89);
        vec3 whiteStone = mix(vec3(0.86, 0.84, 0.79), vec3(0.95, 0.93, 0.89), masonry);
        vec3 baseStone = vec3(0.38, 0.36, 0.34);
        tc = mix(mix(whiteStone, baseStone, basePlinth), vec3(0.20, 0.22, 0.26), topCollar) * lit * cylShade;
        float slitW = smoothstep(-pa, pa, 0.0009 - abs(ut)) * (lhBand(ti, 0.42, 0.49, tpa) + lhBand(ti, 0.66, 0.73, tpa));
        tc = mix(tc, mix(vec3(0.13, 0.16, 0.19) * lit, vec3(1.0, 0.78, 0.40) * (0.9 + duskWin * 2.2), duskWin), clamp(slitW, 0.0, 1.0));
      } else if (isStriped > 0.5) {
        float band = lhBand(ti, 0.40, 0.58, tpa);
        tc = mix(vec3(0.90, 0.88, 0.84), vec3(0.76, 0.12, 0.10), band) * lit * cylShade;
      } else {
        float mortar = lhCourses(ti, 17.0, h, pa, 0.06, 0.22);
        tc = mix(vec3(0.34, 0.33, 0.31), vec3(0.58, 0.54, 0.48), masonry * mortar) * lit * cylShade;
        float door = smoothstep(-pa, pa, 0.0022 - abs(ut)) * lhBand(ti, 0.0, 0.16, tpa);
        tc = mix(tc, vec3(0.12, 0.10, 0.09) * lit, door);
      }
      col = mix(col, tc, inT);
      al = max(al, inT);
      float galW = mix(0.0075, 0.0078, isCottage);
      float inG = smoothstep(-pa, pa, galW - abs(ut)) * lhBand(ti, 0.97, 1.02, tpa);
      float inRail = smoothstep(-pa, pa, galW - abs(ut)) * lhBand(ti, 1.02, 1.05, tpa) * lhBars(ut, 2200.0, 0.45, pa, true) * isCottage;
      col = mix(col, vec3(0.06, 0.07, 0.09) * lit, max(inG, inRail));
      al = max(al, max(inG, inRail));
      float lanGlow = clamp(max(uNight, uSunsetStr * 0.42), 0.0, 1.0);
      float inL = smoothstep(-pa, pa, 0.0038 - abs(ut)) * lhBand(ti, 1.02, 1.125, tpa);
      float cage = lhBars(ut, 980.0, 0.72, pa, false) * isCottage;
      vec3 lanGlass = mix(vec3(0.05, 0.07, 0.09) * lit, vec3(1.0, 0.84, 0.46) * (2.1 + uNight * 30.0), lanGlow);
      col = mix(col, mix(lanGlass, vec3(0.08, 0.09, 0.11) * lit, cage * 0.65), inL);
      al = max(al, inL);
      float ry = ti - 1.125;
      float roofPeak = mix(0.09, 0.105, isCottage);
      float inR = smoothstep(-pa, pa, 0.0060 * (1.0 - ry / roofPeak) - abs(ut)) * lhBand(ry, 0.0, roofPeak, tpa);
      float inSpire = smoothstep(-pa, pa, 0.00055 - abs(ut)) * lhBand(ry, roofPeak * 0.85, roofPeak + 0.036, tpa) * isCottage;
      vec3 roofCol = isStriped > 0.5 ? vec3(0.55, 0.08, 0.07) : vec3(0.12, 0.14, 0.17);
      col = mix(col, roofCol * lit, max(inR, inSpire));
      al = max(al, max(inR, inSpire));
      float hazeAmt = mix(0.11, 0.38, uFog);
      col = mix(col, min(hzc * (1.0 + 0.22 * uFog), vec3(0.95)), hazeAmt);
    }
    if (duskWin > 0.02 && isCottage > 0.5) {
      float uc1 = u - 0.0086, uc2 = u - 0.0166, dyw = ay - (-0.0025 + 0.0156);
      glow += vec3(1.0, 0.74, 0.34) * (exp(-(uc1 * uc1 + dyw * dyw) / (0.0052 * 0.0052)) + exp(-(uc2 * uc2 + dyw * dyw) / (0.0052 * 0.0052))) * duskWin * 0.58;
    }
    if (uNight > 0.01) {
      float u2 = ut, ayl = -0.0025 + 0.007 + 0.072 * 1.072, dy = ay - ayl;
      glow += vec3(1.0, 0.8, 0.5) * exp(-(u2 * u2 + dy * dy) / (0.0085 * 0.0085)) * uNight * 5.0;
      if (uLH.y > 0.5) {
        float spd = uLH.y < 1.5 ? 0.25 : 0.7;
        for (int i = 0; i < 2; i++) {
          float b = uTime * spd + float(i) * 3.14159;
          float d = cos(b), sn = sin(b);
          float along = u2 / (d * 0.7 + (d < 0.0 ? -0.03 : 0.03));
          if (along > 0.0 && along < 1.6) {
            float vis = smoothstep(-0.4, 0.2, sn) * smoothstep(0.0, 0.035, along) * (1.0 - smoothstep(0.45, 1.45, along));
            float wd = 0.004 + 0.012 * along * along;
            float dyw = clamp(dy / wd, -8.0, 8.0);
            glow += vec3(1.0, 0.9, 0.65) * vis * exp(-(dyw * dyw)) * exp(-along * 2.4) * uNight * 1.35;
          }
        }
        float fl = safePow(max(sin(uTime * spd), 0.0), 24.0) + safePow(max(-sin(uTime * spd), 0.0), 24.0);
        glow += vec3(1.0, 0.85, 0.6) * exp(-(u2 * u2 + dy * dy) / (0.03 * 0.03)) * fl * uNight * 4.0;
      } else {
        float b = uLH.z;
        float d = cos(b), sn = sin(b);
        float along = u2 / (d * 0.7 + (d < 0.0 ? -0.03 : 0.03));
        if (along > 0.0 && along < 1.6) {
          float vis = smoothstep(-0.4, 0.2, sn) * smoothstep(0.0, 0.035, along) * (1.0 - smoothstep(0.45, 1.45, along));
          float wd = 0.004 + 0.012 * along * along;
          float dyw = clamp(dy / wd, -8.0, 8.0);
          glow += vec3(1.0, 0.9, 0.65) * vis * exp(-(dyw * dyw)) * exp(-along * 2.4) * uNight * 1.45;
        }
        float fl = safePow(max(sn, 0.0), 24.0);
        glow += vec3(1.0, 0.85, 0.6) * exp(-(u2 * u2 + dy * dy) / (0.03 * 0.03)) * fl * uNight * 4.0;
      }
    }
    glow = clamp(glow, vec3(0.0), vec3(12.0));
    return vec4(col, al);
  }

  // Architectural styles 3..8 (#3 Portland Head, #8 Eddystone, #9 Petit Minou, #10 Fanad Head, #13 Dragonfire, #17 St. Clement)
  float S = floor(uLH.w + 0.5);
  float by = -0.0025;
  float scLh = 0.90;
  float lu = u / scLh;
  float ly = (ay - by) / scLh;
  float lpa = pa / scLh;

  float towerShift = abs(S - 3.0) < 0.2 ? 0.025 : (abs(S - 6.0) < 0.2 ? -0.007 : (abs(S - 8.0) < 0.2 ? -0.016 : 0.0));
  float baseY = abs(S - 3.0) < 0.2 ? 0.011 : (abs(S - 6.0) < 0.2 ? 0.014 : (abs(S - 8.0) < 0.2 ? 0.012 : 0.009));
  float hTower = (abs(S - 3.0) < 0.2 || abs(S - 6.0) < 0.2) ? 0.070 : (abs(S - 8.0) < 0.2 ? 0.062 : 0.066);
  float topY = baseY + hTower;
  float isFlame = (abs(S - 7.0) < 0.2) ? 1.0 : 0.0;
  float lanY = topY + (isFlame > 0.5 ? 0.013 : 0.0072);

  if (abs(lu) < 0.16 && ly > -0.01 && ly < 0.14) {
    vec3 sunTint = mix(uSunL, uSunsetGlow * 1.12, uSunsetStr * 0.48);
    vec3 ambCol = uAmb * 2.0 + vec3(0.032, 0.055, 0.11) * uNight;
    vec3 hzc = skyBase(normalize(vec3(rd.x, 0.012, max(abs(rd.z), 0.1))));
    float isWide = (abs(S - 3.0) < 0.2 || abs(S - 5.0) < 0.2 || abs(S - 6.0) < 0.2 || abs(S - 8.0) < 0.2) ? 1.0 : 0.0;
    float isReef = (abs(S - 4.0) < 0.2) ? 1.0 : 0.0;
    float islSpan = mix(0.088, 0.122, isWide);
    islSpan = mix(islSpan, 0.068, isReef);
    float uCenter = abs(S - 3.0) < 0.2 ? -0.015 : (abs(S - 5.0) < 0.2 ? 0.018 : ((abs(S - 6.0) < 0.2 || abs(S - 8.0) < 0.2) ? 0.008 : 0.0));
    float uu = lu - uCenter;
    float ux = clamp(abs(uu) / islSpan, 0.0, 1.0);
    float crag = 0.78 + 0.24 * aaVal(noise(vec2(uu * 115.0 + S * 3.1, 1.7)), 115.0, lpa) + 0.14 * aaVal(noise(vec2(uu * 290.0 + S * 7.3, 5.3)), 290.0, lpa);
    float ridge = mix(0.0155, 0.020, isWide) * safePow(max(1.0 - ux * ux, 0.0), 1.32) * crag;
    ridge = mix(ridge, 0.0085 * safePow(max(1.0 - ux * ux, 0.0), 1.45) * crag, isReef);
    float sb1 = (uu + islSpan * 0.52) / (islSpan * 0.22);
    float sb2 = (uu - islSpan * 0.54) / (islSpan * 0.22);
    float sbFade = 1.0 - smoothstep(0.72, 1.0, ux);
    float sideBoulders = (exp(-(sb1 * sb1)) * 0.0052 + exp(-(sb2 * sb2)) * 0.0048) * sbFade;
    float islTop = ridge + sideBoulders;
    al = smoothstep(-lpa, lpa, islTop - ly) * smoothstep(-lpa, lpa, ly + 0.0022) * smoothstep(-lpa, lpa, islSpan - abs(uu));

    float sunAzRel = sin(la - uLH.x);
    float sideShade = clamp(0.88 + sign(sunAzRel + 0.01) * lu * 4.5, 0.52, 1.25);
    float islShade = clamp(dot(ambCol + sunTint * 0.52 * sideShade, vec3(0.35, 0.45, 0.20)), 0.04, 1.35);
    float rockTex = aaVal(noise(vec2(uu * 360.0 + S * 1.9, ly * 460.0)), 410.0, lpa);
    float cracks = smoothstep(0.08, 0.24, abs(aaVal(noise(vec2(uu * 140.0 + S, ly * 210.0)), 175.0, lpa) - 0.5));
    float wetBand = 1.0 - smoothstep(-0.0005, 0.0038, ly);
    vec3 rockA = abs(S - 7.0) < 0.2 ? vec3(0.045, 0.048, 0.060) : vec3(0.11, 0.10, 0.095);
    vec3 rockB = abs(S - 7.0) < 0.2 ? vec3(0.14, 0.13, 0.15) : vec3(0.24, 0.22, 0.20);
    vec3 surfCol = mix(rockA, rockB, rockTex) * mix(0.66, 1.04, cracks);
    if (abs(S - 3.0) < 0.2 || abs(S - 6.0) < 0.2 || abs(S - 8.0) < 0.2) {
      float turfMask = smoothstep(islTop - 0.0070, islTop - 0.0005, ly) * (0.65 + 0.35 * aaVal(noise(vec2(uu * 240.0, ly * 240.0)), 240.0, lpa));
      surfCol = mix(surfCol, vec3(0.11, 0.24, 0.08), clamp(turfMask, 0.0, 0.92));
    }
    vec3 rockLit = mix(surfCol, surfCol * 0.42, wetBand * 0.65) * islShade;
    float sfD = (ly - 0.0006) / 0.0015;
    float shoreFoam = exp(-(sfD * sfD)) * smoothstep(-lpa, lpa, islSpan * 0.95 - abs(uu)) * (0.45 + 0.55 * aaVal(noise(vec2(uu * 220.0, uTime * 0.55 + S)), 220.0, lpa));
    vec3 foamCol = vec3(0.66, 0.74, 0.82) * max(islShade, 0.16) + vec3(0.12, 0.16, 0.22) * uMoonL;
    col = mix(rockLit, foamCol, clamp(shoreFoam * mix(0.48, 0.82, isReef), 0.0, 0.9));

    // #9 Petit Minou arched stone viaduct bridge reaching onto right rocks
    if (abs(S - 5.0) < 0.2) {
      float deckY = 0.032 - (lu - 0.008) * 0.12;
      float inBridge = lhBand(lu, 0.008, 0.072, lpa) * lhBand(ly, 0.001, deckY, lpa);
      float archX = lu - 0.036;
      float archHole = smoothstep(-lpa, lpa, 0.0115 - abs(archX)) * smoothstep(-lpa, lpa, sqrt(max(0.0115 * 0.0115 - archX * archX, 0.0)) + 0.009 - ly);
      float brWall = inBridge * (1.0 - archHole);
      vec3 brStone = lhAshlar(vec2(lu, ly), 9.0, vec3(0.24, 0.24, 0.25), vec3(0.44, 0.42, 0.39), 260.0, lpa) * (ambCol + sunTint * 0.48 * clamp(0.9 - lu * 4.0, 0.45, 1.15));
      brStone *= mix(0.88, 1.08, smoothstep(-lpa, lpa, ly - (deckY - 0.0038)));
      col = mix(col, brStone, brWall);
      al = max(al, brWall);
      float inAn = smoothstep(-lpa, lpa, 0.0085 - abs(lu - 0.016)) * lhBand(ly, 0.008, 0.044, lpa);
      col = mix(col, lhAshlar(vec2(lu, ly), 9.2, vec3(0.30, 0.29, 0.28), vec3(0.48, 0.46, 0.43), 240.0, lpa) * (ambCol + sunTint * 0.45), inAn);
      al = max(al, inAn);
    }

    // Main tower geometry
    float ut = lu - towerShift;
    float ti = (ly - baseY) / hTower;
    float tpa = lpa / hTower;
    float w0 = abs(S - 4.0) < 0.2 ? 0.0148 : (abs(S - 7.0) < 0.2 ? 0.0132 : 0.0112);
    float w1 = abs(S - 4.0) < 0.2 ? 0.0068 : (abs(S - 7.0) < 0.2 ? 0.0096 : 0.0072);
    float tw = abs(S - 4.0) < 0.2 ? mix(w0, w1, safePow(clamp(ti, 0.0, 1.0), 0.58)) : mix(w0, w1, clamp(ti, 0.0, 1.0));
    float nx = clamp(ut / max(tw, 1e-4), -1.0, 1.0);
    float cylLam = clamp(0.62 - nx * 0.56 * sign(sunAzRel + 0.01) + sqrt(max(1.0 - nx * nx, 0.0)) * 0.42, 0.22, 1.25);
    vec3 tLit = ambCol + sunTint * (cylLam * 0.66);
    float inT = smoothstep(-lpa, lpa, tw - abs(ut)) * lhBand(ti, -0.04, 1.0, tpa);
    float stonN = aaVal(noise(vec2(nx * 14.0 + S, ti * 46.0)), 850.0, lpa);
    vec3 tc;

    if (abs(S - 4.0) < 0.2) {
      float redB = lhBand(ti, 0.24, 0.40, tpa) + lhBand(ti, 0.56, 0.72, tpa) + smoothstep(-tpa, tpa, ti - 0.86);
      vec3 bandC = mix(vec3(0.92, 0.90, 0.86), vec3(0.76, 0.14, 0.11), clamp(redB, 0.0, 1.0));
      bandC = mix(vec3(0.34, 0.32, 0.30), bandC, smoothstep(-tpa, tpa, ti - 0.12));
      tc = bandC * tLit;
    } else if (abs(S - 5.0) < 0.2) {
      float mortar = lhCourses(ti, 18.0, hTower, lpa, 0.06, 0.20);
      tc = mix(vec3(0.26, 0.26, 0.25), vec3(0.48, 0.46, 0.43), stonN * mortar) * tLit;
      tc *= mix(0.74, 1.0, smoothstep(-tpa, tpa, ti - 0.22));
    } else if (abs(S - 7.0) < 0.2) {
      float bandCu = lhBand(ti, 0.32, 0.39, tpa) + lhBand(ti, 0.66, 0.73, tpa);
      tc = mix(vec3(0.09, 0.09, 0.12) * (0.65 + 0.6 * stonN), vec3(0.64, 0.34, 0.14), clamp(bandCu, 0.0, 1.0)) * tLit;
    } else if (abs(S - 8.0) < 0.2) {
      vec3 stone17 = lhAshlar(vec2(nx * 0.65, ti), 17.0, vec3(0.32, 0.30, 0.27), vec3(0.50, 0.47, 0.42), 14.0, tpa);
      tc = mix(stone17, vec3(0.41, 0.38, 0.34), 0.20) * tLit;
      float plinthT = 1.0 - smoothstep(0.09, 0.14, ti);
      tc = mix(tc, tc * 0.76, plinthT * 0.65);
      float corniceT = max(lhBand(ti, 0.44, 0.465, tpa), lhBand(ti, 0.72, 0.745, tpa));
      tc = mix(tc, vec3(0.58, 0.54, 0.47) * tLit, corniceT * 0.65);
      float mossBase = (1.0 - smoothstep(0.0, 0.20, ti)) * smoothstep(0.42, 0.76, aaVal(noise(vec2(lu * 280.0, ly * 360.0)), 320.0, lpa));
      tc = mix(tc, vec3(0.11, 0.21, 0.08) * tLit, mossBase * 0.70);
      float belfryArch = lhGothic(vec2(ut, ly - (baseY + hTower * 0.78)), 0.0024, 0.0046, 0.0028, lpa);
      float belfryLouver = lhBars(ly, 2600.0, 0.35, lpa, false);
      tc = mix(tc, mix(vec3(0.09, 0.08, 0.07), vec3(0.20, 0.17, 0.14), belfryLouver) * tLit, belfryArch);
      float towDoor = lhGothic(vec2(ut, ly - (baseY + 0.0005)), 0.0026, 0.0042, 0.0028, lpa);
      tc = mix(tc, vec3(0.13, 0.09, 0.06) * tLit, towDoor);
    } else {
      float course = 0.94 + 0.06 * sin(ti * 110.0) * aaFade(110.0 / hTower * 0.16, lpa);
      tc = mix(vec3(0.87, 0.86, 0.82), vec3(0.96, 0.95, 0.92), stonN) * course * tLit;
    }
    float twW = smoothstep(-lpa, lpa, 0.0012 - abs(ut)) * (lhBand(ti, 0.32, 0.40, tpa) + (abs(S - 8.0) < 0.2 ? 0.0 : lhBand(ti, 0.60, 0.68, tpa)));
    vec3 twCol = mix(vec3(0.10, 0.12, 0.15) * tLit, vec3(1.0, 0.76, 0.34) * (1.0 + duskWin * 2.5), duskWin);
    tc = mix(tc, twCol, clamp(twW, 0.0, 1.0));
    col = mix(col, tc, inT);
    al = max(al, inT);

    // 2.5D Foreground Houses / Chapel (#3, #10, #17)
    if (abs(S - 3.0) < 0.2) {
      vec3 sunWall = ambCol + sunTint * 0.58;
      vec3 shadeWall = ambCol + sunTint * 0.32;
      vec3 glassTint = mix(vec3(0.10, 0.14, 0.18) * (ambCol + sunTint * 0.25), vec3(1.0, 0.76, 0.32) * (1.1 + duskWin * 2.4), duskWin);
      vec3 trimGreen = vec3(0.16, 0.30, 0.22) * (ambCol + sunTint * 0.42);
      float lap3 = 0.92 + 0.08 * sin(ly * 2300.0) * aaFade(2300.0 * 0.16, lpa);

      float shedW = lhRect(vec2(lu, ly), vec2(0.002, 0.0135), vec2(0.0165, 0.0225), lpa);
      vec3 shedWallCol = mix(vec3(0.84, 0.82, 0.77), vec3(0.92, 0.90, 0.85), lap3) * sunWall;
      vec2 sw = lhWin(vec2(lu - 0.009, ly - 0.018), vec2(0.0018, 0.0022), vec2(2.0, 2.0), 0.00045, lpa);
      shedWallCol = mix(mix(shedWallCol, trimGreen, sw.x), glassTint, sw.y);
      col = mix(col, shedWallCol, shedW);
      al = max(al, shedW);
      float shedRoof = lhBand(lu, 0.001, 0.0175, lpa) * lhBand(ly, 0.0218, 0.0265 - max(0.0, lu - 0.003) * 0.30, lpa);
      col = mix(col, lhShingles(vec2(lu, ly), vec3(0.46, 0.12, 0.10), vec3(0.64, 0.18, 0.13), 420.0, lpa) * sunWall, shedRoof);
      al = max(al, shedRoof);

      float fnd3 = lhRect(vec2(lu, ly), vec2(-0.052, 0.010), vec2(0.004, 0.0148), lpa);
      col = mix(col, lhAshlar(vec2(lu, ly), 3.0, vec3(0.22, 0.21, 0.20), vec3(0.38, 0.36, 0.34), 320.0, lpa) * sunWall, fnd3);
      al = max(al, fnd3);

      float leftFacade = lhRect(vec2(lu, ly), vec2(-0.050, 0.0145), vec2(-0.0155, 0.0255), lpa);
      vec3 lfCol = vec3(0.90, 0.89, 0.85) * lap3 * sunWall;
      float inPorch = lhRect(vec2(lu, ly), vec2(-0.049, 0.0145), vec2(-0.0165, 0.0226), lpa);
      vec3 porchInt = vec3(0.14, 0.16, 0.15) * (ambCol + sunTint * 0.2);
      for (int kp = 0; kp < 3; kp++) {
        float px = -0.043 + float(kp) * 0.0095;
        vec2 pw = lhWin(vec2(lu - px, ly - 0.0185), vec2(0.0017, 0.0025), vec2(2.0, 2.0), 0.0004, lpa);
        porchInt = mix(mix(porchInt, trimGreen, pw.x), glassTint, pw.y);
      }
      lfCol = mix(lfCol, porchInt, inPorch);
      float pArchZone = lhRect(vec2(lu, ly), vec2(-0.0495, 0.0192), vec2(-0.016, 0.0235), lpa);
      float arcCut = 0.0;
      for (int ka = 0; ka < 3; ka++) {
        float dA = abs(lu - (-0.0435 + float(ka) * 0.0102));
        arcCut = max(arcCut, smoothstep(-lpa, lpa, 0.0036 - dA) * smoothstep(-lpa, lpa, 0.0192 + sqrt(max(0.0036 * 0.0036 - dA * dA, 0.0)) - ly));
      }
      float pPosts = lhBox(vec2(fract((lu + 0.0485) / 0.0102) - 0.5, ly - 0.0182), vec2(0.055, 0.0038), lpa) * lhBand(lu, -0.0495, -0.0155, lpa);
      float pRail = lhRect(vec2(lu, ly), vec2(-0.0495, 0.0145), vec2(-0.016, 0.0162), lpa);
      lfCol = mix(lfCol, trimGreen, clamp(pArchZone * (1.0 - arcCut), 0.0, 1.0));
      lfCol = mix(lfCol, vec3(0.86, 0.85, 0.82) * sunWall, clamp(max(pPosts, pRail), 0.0, 1.0));
      col = mix(col, lfCol, leftFacade);
      al = max(al, leftFacade);

      float roofPeak3 = 0.0245 + clamp((lu + 0.051) / 0.0465, 0.0, 1.0) * 0.0240;
      float inRoof3 = lhBand(lu, -0.0515, -0.004, lpa) * lhBand(ly, 0.0240, roofPeak3, lpa);
      float ch1 = lhRect(vec2(lu, ly), vec2(-0.0338, 0.034), vec2(-0.0322, 0.0432), lpa);
      float ch2 = lhRect(vec2(lu, ly), vec2(-0.0135, 0.042), vec2(-0.0119, 0.0482), lpa);
      float chCap = max(lhRect(vec2(lu, ly), vec2(-0.0342, 0.0426), vec2(-0.0318, 0.0436), lpa), lhRect(vec2(lu, ly), vec2(-0.0139, 0.0476), vec2(-0.0115, 0.0486), lpa));
      col = mix(col, vec3(0.45, 0.16, 0.12) * sunWall, max(ch1, ch2));
      col = mix(col, vec3(0.24, 0.14, 0.12) * sunWall, chCap);
      al = max(al, max(max(ch1, ch2), chCap));

      vec3 roof3Col = lhShingles(vec2(lu, ly), vec3(0.48, 0.13, 0.10), vec3(0.68, 0.21, 0.14), 380.0, lpa) * sunWall * mix(0.70, 1.0, smoothstep(0.0240, 0.0265, ly));
      col = mix(col, roof3Col, inRoof3);
      al = max(al, inRoof3);

      float dormFace = lhRect(vec2(lu, ly), vec2(-0.0355, 0.0265), vec2(-0.0210, 0.0358), lpa);
      vec3 dfCol = vec3(0.90, 0.89, 0.85) * lap3 * sunWall;
      vec2 dw1 = lhWin(vec2(lu + 0.0312, ly - 0.0312), vec2(0.0018, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
      vec2 dw2 = lhWin(vec2(lu + 0.0252, ly - 0.0312), vec2(0.0018, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
      dfCol = mix(mix(dfCol, trimGreen, max(dw1.x, dw2.x)), glassTint, max(dw1.y, dw2.y));
      col = mix(col, dfCol, dormFace);
      al = max(al, dormFace);
      float dormRoof = lhBand(lu, -0.0372, -0.0192, lpa) * lhBand(ly, 0.0352, 0.0428 - abs(lu + 0.0282) * 0.72, lpa);
      float smallDL = lhBand(lu, -0.0448, -0.0388, lpa) * lhBand(ly, 0.0275, 0.0325 - abs(lu + 0.0418) * 1.15, lpa);
      col = mix(col, lhShingles(vec2(lu, ly), vec3(0.45, 0.12, 0.09), vec3(0.65, 0.19, 0.13), 400.0, lpa) * sunWall, max(dormRoof, smallDL));
      al = max(al, max(dormRoof, smallDL));

      float gx = lu + 0.0052;
      float gableHeight = 0.0338 + 0.0148 * max(0.0, 1.0 - abs(gx) / 0.0106);
      float inGableWall = smoothstep(-lpa, lpa, 0.0098 - abs(gx)) * lhBand(ly, 0.0140, gableHeight, lpa);
      vec3 gwCol = vec3(0.84, 0.83, 0.79) * lap3 * shadeWall * (1.0 - 0.34 * smoothstep(gableHeight - 0.0024, gableHeight - 0.0005, ly));
      vec2 gwU1 = lhWin(vec2(gx + 0.0040, ly - 0.0285), vec2(0.0017, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
      vec2 gwU2 = lhWin(vec2(gx - 0.0040, ly - 0.0285), vec2(0.0017, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
      vec2 gwL1 = lhWin(vec2(gx + 0.0040, ly - 0.0190), vec2(0.0017, 0.0028), vec2(2.0, 2.0), 0.00045, lpa);
      vec2 gwL2 = lhWin(vec2(gx - 0.0040, ly - 0.0190), vec2(0.0017, 0.0028), vec2(2.0, 2.0), 0.00045, lpa);
      vec2 gwAt = lhWin(vec2(gx, ly - 0.0392), vec2(0.0014, 0.0018), vec2(1.0, 2.0), 0.0004, lpa);
      gwCol = mix(gwCol, trimGreen, max(max(max(gwU1.x, gwU2.x), max(gwL1.x, gwL2.x)), gwAt.x));
      gwCol = mix(gwCol, glassTint, max(max(max(gwU1.y, gwU2.y), max(gwL1.y, gwL2.y)), gwAt.y));
      col = mix(col, gwCol, inGableWall);
      al = max(al, inGableWall);
      float barge = smoothstep(-lpa, lpa, 0.0014 - abs(ly - (0.0338 + 0.0148 * max(0.0, 1.0 - abs(gx) / 0.0110)))) * smoothstep(-lpa, lpa, 0.0112 - abs(gx));
      col = mix(col, vec3(0.92, 0.91, 0.88) * sunWall, barge);
      al = max(al, barge);
    } else if (abs(S - 6.0) < 0.2) {
      vec3 sunW10 = ambCol + sunTint * 0.56;
      vec3 shdW10 = ambCol + sunTint * 0.34;
      vec3 winG10 = mix(vec3(0.08, 0.11, 0.14) * sunW10, vec3(1.0, 0.78, 0.34) * (1.1 + duskWin * 2.5), duskWin);
      vec3 darkSlate = vec3(0.14, 0.16, 0.18);

      float wingTop = 0.0272 - max(0.0, lu - 0.010) * 0.09;
      float inWing10 = lhBand(lu, 0.010, 0.044, lpa) * lhBand(ly, 0.012, wingTop, lpa);
      vec3 wingCol = mix(vec3(0.84, 0.82, 0.78), vec3(0.93, 0.91, 0.87), aaVal(noise(vec2(lu * 260.0, ly * 320.0)), 290.0, lpa)) * shdW10;
      wingCol = mix(wingCol, vec3(0.14, 0.22, 0.18) * shdW10, 1.0 - smoothstep(0.0165, 0.0176, ly));
      wingCol *= (1.0 - 0.30 * smoothstep(wingTop - 0.0020, wingTop, ly));
      for (int kw = 0; kw < 3; kw++) {
        float wx10 = 0.019 + float(kw) * 0.0092;
        float wy10 = 0.0218 - float(kw) * 0.0008;
        vec2 w10 = lhWin(vec2(lu - wx10, ly - wy10), vec2(0.0017, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
        wingCol = mix(mix(wingCol, darkSlate * shdW10, w10.x), winG10, w10.y);
      }
      col = mix(col, wingCol, inWing10);
      al = max(al, inWing10);

      float chm10 = max(lhRect(vec2(lu, ly), vec2(0.0185, 0.033), vec2(0.0218, 0.0435), lpa), lhRect(vec2(lu, ly), vec2(0.0345, 0.031), vec2(0.0375, 0.0410), lpa));
      col = mix(col, vec3(0.88, 0.87, 0.83) * sunW10, chm10);
      al = max(al, chm10);
      float inRoof10 = lhBand(lu, 0.006, 0.0465, lpa) * lhBand(ly, wingTop - 0.0006, 0.0365 - max(0.0, lu - 0.006) * 0.08, lpa);
      col = mix(col, lhShingles(vec2(lu, ly), vec3(0.11, 0.13, 0.16), vec3(0.24, 0.27, 0.32), 420.0, lpa) * sunW10, inRoof10);
      al = max(al, inRoof10);

      float gx10 = lu - 0.0045;
      float gh10 = 0.0272 + 0.0102 * max(0.0, 1.0 - abs(gx10) / 0.0095);
      float inFront10 = smoothstep(-lpa, lpa, 0.0088 - abs(gx10)) * lhBand(ly, 0.012, gh10, lpa);
      vec3 frCol10 = mix(vec3(0.88, 0.87, 0.83), vec3(0.96, 0.95, 0.91), aaVal(noise(vec2(lu * 280.0, ly * 300.0)), 290.0, lpa)) * sunW10 * (1.0 - 0.30 * smoothstep(gh10 - 0.0022, gh10, ly));
      vec2 fw10 = lhWin(vec2(gx10, ly - 0.0218), vec2(0.0018, 0.0026), vec2(2.0, 2.0), 0.00045, lpa);
      frCol10 = mix(mix(frCol10, darkSlate * sunW10, fw10.x), winG10, fw10.y);
      col = mix(col, frCol10, inFront10);
      al = max(al, inFront10);
      float barge10 = smoothstep(-lpa, lpa, 0.0012 - abs(ly - (0.0272 + 0.0102 * max(0.0, 1.0 - abs(gx10) / 0.0098)))) * smoothstep(-lpa, lpa, 0.0100 - abs(gx10));
      col = mix(col, vec3(0.16, 0.18, 0.20) * sunW10, barge10);
      al = max(al, barge10);

      float curveT = clamp((lu + 0.036) / 0.084, 0.0, 1.0);
      float wallTop10 = 0.0195 - 0.0055 * smoothstep(0.0, 1.0, curveT) - 0.0014 * sin(curveT * 5.4);
      float inWall10 = lhBand(lu, -0.036, 0.048, lpa) * lhBand(ly, wallTop10 - 0.0078, wallTop10, lpa);
      vec3 w10Stone = lhAshlar(vec2(lu, ly), 10.0, vec3(0.28, 0.27, 0.25), vec3(0.50, 0.47, 0.42), 340.0, lpa) * (ambCol + sunTint * (0.48 - 0.14 * curveT));
      w10Stone = mix(w10Stone, vec3(0.68, 0.65, 0.59) * sunW10, smoothstep(wallTop10 - 0.0018, wallTop10 - 0.0004, ly));
      col = mix(col, w10Stone, inWall10);
      al = max(al, inWall10);
    } else if (abs(S - 8.0) < 0.2) {
      vec3 sunS17 = ambCol + sunTint * 0.56;
      vec3 shdS17 = ambCol + sunTint * 0.33;
      vec3 trimStone = vec3(0.56, 0.52, 0.45);
      vec3 mossTone = vec3(0.11, 0.22, 0.08);
      vec3 stainedJewel = mix(vec3(0.14, 0.20, 0.30), vec3(0.32, 0.14, 0.12), aaVal(noise(vec2(lu * 640.0, ly * 720.0)), 680.0, lpa));
      vec3 stainedDay = mix(stainedJewel, vec3(0.18, 0.22, 0.24), 0.35) * shdS17;
      vec3 stainedGlow = mix(vec3(1.0, 0.72, 0.24), vec3(0.96, 0.48, 0.18), aaVal(noise(vec2(lu * 520.0, ly * 580.0)), 550.0, lpa)) * (1.30 + duskWin * 3.1);
      vec3 stained = mix(stainedDay, stainedGlow, duskWin);

      // Weathered leaning Celtic gravestones & churchyard dry-stone wall along grassy cliff
      for (int kg = 0; kg < 4; kg++) {
        float gsX = kg == 0 ? -0.0345 : (kg == 1 ? 0.0428 : (kg == 2 ? 0.0535 : 0.0608));
        float gsTilt = kg == 0 ? 0.08 : (kg == 1 ? -0.07 : (kg == 2 ? 0.09 : -0.05));
        float gsW = kg == 2 ? 0.0014 : 0.0012;
        float gsH = kg == 2 ? 0.0066 : 0.0054;
        float gdx = (lu - gsX) - (ly - islTop) * gsTilt;
        float gdy = ly - (islTop + 0.0012);
        float inStone = smoothstep(-lpa, lpa, gsW - abs(gdx)) * lhBand(gdy, 0.0, gsH, lpa);
        float celticRing = smoothstep(-lpa, lpa, 0.0016 - length(vec2(gdx, gdy - (gsH - 0.0012)))) * ((kg == 0 || kg == 2) ? 1.0 : 0.0);
        float gsMask = max(inStone, celticRing);
        vec3 gsCol = mix(vec3(0.30, 0.29, 0.26), vec3(0.46, 0.44, 0.39), aaVal(noise(vec2(lu * 420.0, ly * 420.0)), 420.0, lpa)) * shdS17;
        gsCol = mix(gsCol, mossTone * shdS17, smoothstep(0.45, 0.75, aaVal(noise(vec2(lu * 360.0 + float(kg), ly * 360.0)), 360.0, lpa)) * 0.45);
        col = mix(col, gsCol, gsMask);
        al = max(al, gsMask);
      }
      float wallMaskR = lhBand(lu, 0.0402, 0.0665, lpa) * (1.0 - lhBand(lu, 0.0462, 0.0498, lpa)) * lhBand(ly, islTop - 0.0020, islTop + 0.0034, lpa);
      float wallMaskL = lhBand(lu, -0.0465, -0.0245, lpa) * lhBand(ly, islTop - 0.0020, islTop + 0.0032, lpa);
      float wallPiers = max(lhBand(lu, 0.0450, 0.0466, lpa), lhBand(lu, 0.0494, 0.0510, lpa)) * lhBand(ly, islTop - 0.0020, islTop + 0.0052, lpa);
      float wallAll = max(max(wallMaskR, wallMaskL), wallPiers);
      vec3 wallCol17 = lhAshlar(vec2(lu, ly), 17.4, vec3(0.24, 0.23, 0.21), vec3(0.45, 0.42, 0.37), 360.0, lpa) * shdS17;
      float coping = smoothstep(-lpa, lpa, ly - (islTop + 0.0024));
      wallCol17 = mix(wallCol17, trimStone * shdS17, coping * 0.55);
      wallCol17 = mix(wallCol17, mossTone * shdS17, (1.0 - smoothstep(islTop - 0.0010, islTop + 0.0015, ly)) * 0.55);
      col = mix(col, wallCol17, wallAll);
      al = max(al, wallAll);

      // Nave ashlar wall with plinth, moss weathering, corbel table & Gothic mullioned window
      float naveWall = lhRect(vec2(lu, ly), vec2(-0.0102, 0.0105), vec2(0.0145, 0.0268), lpa);
      vec3 nwCol = lhAshlar(vec2(lu, ly), 17.1, vec3(0.26, 0.25, 0.22), vec3(0.48, 0.44, 0.39), 320.0, lpa) * sunS17;
      float nwPlinth = 1.0 - smoothstep(0.0132, 0.0148, ly);
      nwCol = mix(nwCol, nwCol * 0.72, nwPlinth * 0.65);
      float nwMoss = nwPlinth * smoothstep(0.40, 0.75, aaVal(noise(vec2(lu * 340.0, ly * 380.0)), 360.0, lpa));
      nwCol = mix(nwCol, mossTone * sunS17, nwMoss * 0.65);
      float nwEaveShd = smoothstep(0.0246, 0.0266, ly);
      float corbels = lhBand(ly, 0.0247, 0.0261, lpa) * lhBars(lu, 1850.0, 0.30, lpa, false);
      nwCol *= mix(1.0, 0.68, nwEaveShd * 0.75);
      nwCol = mix(nwCol, trimStone * sunS17 * 0.85, corbels * 0.55);
      float nwHood = lhGothic(vec2(lu + 0.0046, ly - 0.0156), 0.0024, 0.0046, 0.0031, lpa);
      float nwInner = lhGothic(vec2(lu + 0.0046, ly - 0.0158), 0.0018, 0.0043, 0.0027, lpa);
      float nwSill = lhRect(vec2(lu, ly), vec2(-0.0072, 0.0149), vec2(-0.0020, 0.0158), lpa);
      float nwMul = max(smoothstep(-lpa, lpa, 0.00028 - abs(lu + 0.0046)), max(lhBars(lu, 2300.0, 0.84, lpa, false), lhBars(ly, 1600.0, 0.84, lpa, false))) * nwInner;
      nwCol = mix(nwCol, vec3(0.18, 0.16, 0.14) * sunS17, clamp(nwHood - nwInner, 0.0, 1.0));
      nwCol = mix(nwCol, trimStone * sunS17, nwSill);
      nwCol = mix(nwCol, mix(stained, vec3(0.12, 0.11, 0.10) * sunS17, nwMul * 0.88), nwInner);
      col = mix(col, nwCol, naveWall);
      al = max(al, naveWall);

      // Stepped stone buttresses along nave
      float nwButL = max(lhRect(vec2(lu, ly), vec2(-0.0108, 0.0105), vec2(-0.0080, 0.0175), lpa), lhRect(vec2(lu, ly), vec2(-0.0104, 0.0175), vec2(-0.0084, 0.0256), lpa));
      float nwButM = max(lhRect(vec2(lu, ly), vec2(-0.0012, 0.0105), vec2(0.0016, 0.0172), lpa), lhRect(vec2(lu, ly), vec2(-0.0008, 0.0172), vec2(0.0012, 0.0250), lpa));
      float nwBut = max(nwButL, nwButM);
      vec3 butCol17 = lhAshlar(vec2(lu, ly), 17.3, vec3(0.28, 0.26, 0.23), vec3(0.52, 0.48, 0.42), 340.0, lpa) * sunS17;
      float butCap = max(lhBand(ly, 0.0170, 0.0178, lpa), lhBand(ly, 0.0246, 0.0258, lpa));
      butCol17 = mix(butCol17, trimStone * sunS17 * 1.05, butCap * 0.65);
      col = mix(col, butCol17, nwBut);
      al = max(al, nwBut);

      // Gabled stone entrance porch on nave front with recessed pointed arch, oak door & porch lantern
      float px17 = lu - 0.0072;
      float pTop17 = 0.0188 + 0.0056 * max(0.0, 1.0 - abs(px17) / 0.0054);
      float inPorch17 = smoothstep(-lpa, lpa, 0.0050 - abs(px17)) * lhBand(ly, 0.0105, pTop17, lpa);
      vec3 porchCol = lhAshlar(vec2(lu, ly), 17.5, vec3(0.26, 0.25, 0.22), vec3(0.50, 0.46, 0.40), 340.0, lpa) * sunS17;
      porchCol = mix(porchCol, porchCol * 0.72, (1.0 - smoothstep(0.0128, 0.0142, ly)) * 0.55);
      float archOuter = lhGothic(vec2(px17, ly - 0.0108), 0.0029, 0.0038, 0.0029, lpa);
      float archDoor = lhGothic(vec2(px17, ly - 0.0108), 0.0021, 0.0035, 0.0023, lpa);
      float plankGap = lhBars(px17, 2800.0, 0.82, lpa, false);
      float ironStrap = max(lhBand(ly, 0.0122, 0.0127, lpa), lhBand(ly, 0.0146, 0.0151, lpa)) * smoothstep(-lpa, lpa, 0.0014 - px17);
      vec3 oakDoor = mix(vec3(0.18, 0.11, 0.06), vec3(0.11, 0.07, 0.04), plankGap * 0.65) * sunS17;
      oakDoor = mix(oakDoor, vec3(0.07, 0.07, 0.08) * sunS17, ironStrap * 0.85);
      porchCol = mix(porchCol, trimStone * sunS17 * 0.88, clamp(archOuter - archDoor, 0.0, 1.0));
      porchCol = mix(porchCol, oakDoor, archDoor);
      float porchLan = lhBox(vec2(px17, ly - 0.0168), vec2(0.00055, 0.00075), lpa);
      vec3 pLanCol = mix(vec3(0.20, 0.18, 0.14) * sunS17, vec3(1.0, 0.80, 0.36) * (1.6 + duskWin * 3.2), duskWin);
      porchCol = mix(porchCol, pLanCol, porchLan);
      col = mix(col, porchCol, inPorch17);
      al = max(al, inPorch17);
      float pBarge = smoothstep(-lpa, lpa, 0.0009 - abs(ly - (0.0188 + 0.0056 * max(0.0, 1.0 - abs(px17) / 0.0056)))) * smoothstep(-lpa, lpa, 0.0057 - abs(px17));
      float pFinial = lhRect(vec2(px17, ly), vec2(-0.00035, 0.0242), vec2(0.00035, 0.0266), lpa);
      col = mix(col, vec3(0.22, 0.20, 0.18) * sunS17, max(pBarge, pFinial));
      al = max(al, max(pBarge, pFinial));

      // Sanctus stone bell-cote turret rising on roof ridge
      float bcX = lu - 0.0055;
      float bcTop = 0.0398 + 0.0040 * max(0.0, 1.0 - abs(bcX) / 0.0036);
      float inBellCote = smoothstep(-lpa, lpa, 0.0033 - abs(bcX)) * lhBand(ly, 0.0305, bcTop, lpa);
      vec3 bcCol = lhAshlar(vec2(lu, ly), 17.6, vec3(0.28, 0.26, 0.23), vec3(0.50, 0.46, 0.40), 360.0, lpa) * sunS17;
      float bcHole = lhGothic(vec2(bcX, ly - 0.0335), 0.0014, 0.0028, 0.0016, lpa);
      float bellShape = smoothstep(-lpa, lpa, 0.0010 - abs(bcX)) * lhBand(ly, 0.0342, 0.0365, lpa);
      bcCol = mix(bcCol, mix(vec3(0.06, 0.07, 0.08) * shdS17, vec3(0.32, 0.24, 0.12) * sunS17, bellShape), bcHole);
      float bcCross = max(lhRect(vec2(bcX, ly), vec2(-0.00035, 0.0436), vec2(0.00035, 0.0470), lpa), lhRect(vec2(bcX, ly), vec2(-0.0012, 0.0452), vec2(0.0012, 0.0459), lpa));
      col = mix(col, bcCol, inBellCote);
      col = mix(col, vec3(0.24, 0.22, 0.19) * sunS17, bcCross);
      al = max(al, max(inBellCote, bcCross));

      // Weathered mossy slate nave roof with eave shadow and lead ridge flashing
      float roofSlopeTop = 0.0245 + clamp((lu + 0.011) / 0.0375, 0.0, 1.0) * 0.0248;
      float inRoof17 = lhBand(lu, -0.0112, 0.0265, lpa) * lhBand(ly, 0.0242, roofSlopeTop, lpa);
      vec3 roof17Col = lhShingles(vec2(lu, ly), vec3(0.11, 0.12, 0.14), vec3(0.25, 0.26, 0.30), 440.0, lpa) * sunS17;
      float roofMoss = smoothstep(0.46, 0.78, aaVal(noise(vec2(lu * 310.0, ly * 350.0)), 330.0, lpa));
      roof17Col = mix(roof17Col, mossTone * sunS17 * 0.85, roofMoss * 0.42);
      roof17Col *= mix(0.72, 1.0, smoothstep(0.0242, 0.0260, ly));
      float ridgeLead = smoothstep(-lpa, lpa, ly - (roofSlopeTop - 0.0013));
      roof17Col = mix(roof17Col, vec3(0.28, 0.30, 0.33) * sunS17, ridgeLead * 0.65);
      col = mix(col, roof17Col, inRoof17);
      al = max(al, inRoof17);

      // East gable facade with corner quoins, plinth, triple lancet windows & Gothic rose window
      float gx17 = lu - 0.0265;
      float gTop17 = 0.0325 + 0.0168 * max(0.0, 1.0 - abs(gx17) / 0.0146);
      float inGable17 = smoothstep(-lpa, lpa, 0.0138 - abs(gx17)) * lhBand(ly, 0.0105, gTop17, lpa);
      vec3 gCol17 = lhAshlar(vec2(lu, ly), 17.2, vec3(0.24, 0.23, 0.20), vec3(0.49, 0.45, 0.40), 340.0, lpa) * shdS17;
      float quoinRow = floor(ly * 320.0);
      float quoinBand = step(0.0108 + 0.0010 * mod(quoinRow, 2.0), abs(gx17));
      gCol17 = mix(gCol17, trimStone * shdS17 * 0.92, quoinBand * 0.45);
      gCol17 = mix(gCol17, gCol17 * 0.68, (1.0 - smoothstep(0.0128, 0.0148, ly)) * 0.60);
      float gMoss = (1.0 - smoothstep(0.0115, 0.0165, ly)) * smoothstep(0.42, 0.74, aaVal(noise(vec2(lu * 320.0, ly * 380.0)), 350.0, lpa));
      gCol17 = mix(gCol17, mossTone * shdS17, gMoss * 0.65);
      gCol17 *= (1.0 - 0.38 * smoothstep(gTop17 - 0.0026, gTop17 - 0.0004, ly));

      float lancetSill = lhRect(vec2(gx17, ly), vec2(-0.0080, 0.0151), vec2(0.0080, 0.0161), lpa);
      float lancetHood = clamp(max(
        max(lhGothic(vec2(gx17 + 0.0052, ly - 0.0162), 0.0023, 0.0054, 0.0035, lpa), lhGothic(vec2(gx17, ly - 0.0158), 0.0028, 0.0070, 0.0044, lpa)),
        lhGothic(vec2(gx17 - 0.0052, ly - 0.0162), 0.0023, 0.0054, 0.0035, lpa)
      ), 0.0, 1.0);
      float lancetsAll = clamp(max(
        max(lhGothic(vec2(gx17 + 0.0052, ly - 0.0164), 0.0017, 0.0051, 0.0031, lpa), lhGothic(vec2(gx17, ly - 0.0160), 0.0021, 0.0067, 0.0039, lpa)),
        lhGothic(vec2(gx17 - 0.0052, ly - 0.0164), 0.0017, 0.0051, 0.0031, lpa)
      ), 0.0, 1.0);
      vec2 roseP = vec2(gx17, ly - 0.0368);
      float roseDist = length(roseP);
      float roseRim = smoothstep(-lpa, lpa, 0.0039 - roseDist);
      float roseGlass = smoothstep(-lpa, lpa, 0.0029 - roseDist);
      float roseAngle = safeAtan(roseP.y, roseP.x);
      float roseSpoke = smoothstep(-lpa, lpa, 0.00028 - abs(sin(roseAngle * 3.0)) * max(roseDist, 0.0004)) * roseGlass;
      float roseHub = smoothstep(-lpa, lpa, 0.00085 - roseDist);
      float leadBars = max(lhBars(gx17, 2400.0, 0.84, lpa, false), lhBars(ly, 1600.0, 0.84, lpa, false)) * lancetsAll;
      gCol17 = mix(gCol17, vec3(0.16, 0.14, 0.12) * shdS17, clamp(max(lancetHood - lancetsAll, roseRim - roseGlass), 0.0, 1.0));
      gCol17 = mix(gCol17, trimStone * shdS17, lancetSill);
      gCol17 = mix(gCol17, mix(stained, vec3(0.09, 0.09, 0.10) * shdS17, leadBars * 0.85), lancetsAll);
      gCol17 = mix(gCol17, mix(stained, trimStone * shdS17 * 0.85, max(roseSpoke, roseHub)), roseGlass);
      col = mix(col, gCol17, inGable17);
      al = max(al, inGable17);

      // Flanking stepped gable corner buttresses
      float gButL = max(lhRect(vec2(gx17, ly), vec2(-0.0154, 0.0105), vec2(-0.0118, 0.0205), lpa), lhRect(vec2(gx17, ly), vec2(-0.0148, 0.0205), vec2(-0.0122, 0.0332), lpa));
      float gButR = max(lhRect(vec2(gx17, ly), vec2(0.0118, 0.0105), vec2(0.0154, 0.0205), lpa), lhRect(vec2(gx17, ly), vec2(0.0122, 0.0205), vec2(0.0148, 0.0332), lpa));
      float gButAll = max(gButL, gButR);
      vec3 gButCol = lhAshlar(vec2(lu, ly), 17.7, vec3(0.24, 0.23, 0.20), vec3(0.48, 0.45, 0.39), 340.0, lpa) * shdS17;
      gButCol = mix(gButCol, trimStone * shdS17 * 1.05, max(lhBand(ly, 0.0200, 0.0210, lpa), lhBand(ly, 0.0322, 0.0334, lpa)) * 0.65);
      col = mix(col, gButCol, gButAll);
      al = max(al, gButAll);

      // Carved stone gable coping and Celtic wheel-cross finial
      float barge17 = smoothstep(-lpa, lpa, 0.0014 - abs(ly - (0.0325 + 0.0168 * max(0.0, 1.0 - abs(gx17) / 0.0148)))) * smoothstep(-lpa, lpa, 0.0150 - abs(gx17));
      float crVert = lhRect(vec2(gx17, ly), vec2(-0.00065, 0.0490), vec2(0.00065, 0.0575), lpa);
      float crHorz = lhRect(vec2(gx17, ly), vec2(-0.0026, 0.0532), vec2(0.0026, 0.0544), lpa);
      float crRingD = abs(length(vec2(gx17, ly - 0.0538)) - 0.0018);
      float crRing = smoothstep(-lpa, lpa, 0.00045 - crRingD);
      float cr17 = max(max(crVert, crHorz), crRing);
      col = mix(col, trimStone * shdS17 * 0.85, barge17);
      col = mix(col, vec3(0.32, 0.30, 0.26) * shdS17, cr17);
      al = max(al, max(barge17, cr17));
    }

    // Crown / lantern / brazier for styles 3..8
    if (abs(S - 7.0) < 0.2) {
      float merlons = lhBox(vec2(ut, ly - (topY + 0.002)), vec2(w1 + 0.0012, 0.0032), lpa) * lhBars(ut, 780.0, 0.2, lpa, false);
      col = mix(col, tc * 0.95, merlons);
      al = max(al, merlons);
      vec2 bPos = vec2(ut, ly - (topY + 0.009));
      float cage = lhBox(bPos, vec2(0.0052, 0.0038), lpa);
      col = mix(col, vec3(0.12, 0.12, 0.14), cage * 0.85);
      al = max(al, cage);
      float fWave = sin(bPos.y * 550.0 - uTime * 8.5 + bPos.x * 420.0) * 0.0018;
      float flameH = 0.0135 * (0.85 + 0.25 * sin(uTime * 6.0 + S));
      float flame = smoothstep(-lpa, lpa, bPos.y) * smoothstep(-lpa, lpa, 0.0058 * max(0.0, 1.0 - bPos.y / flameH) - abs(bPos.x + fWave));
      vec3 flCol = mix(vec3(0.15, 0.60, 1.0), vec3(0.85, 0.98, 1.0), 1.0 - clamp(bPos.y / flameH, 0.0, 1.0));
      col = mix(col, flCol * (1.8 + duskWin * 2.0), flame);
      al = max(al, flame);
    } else if (abs(S - 8.0) < 0.2) {
      float parapet17 = lhBox(vec2(ut, ly - (topY + 0.0015)), vec2(w1 + 0.0018, 0.0026), lpa);
      float merl17 = lhBox(vec2(ut, ly - (topY + 0.0042)), vec2(w1 + 0.0016, 0.0018), lpa) * lhBars(ut, 820.0, 0.25, lpa, false);
      col = mix(col, vec3(0.42, 0.39, 0.34) * tLit, max(parapet17, merl17));
      al = max(al, max(parapet17, merl17));
      float posts = max(max(lhRect(vec2(ut, ly), vec2(-0.0068, topY + 0.004), vec2(-0.0052, topY + 0.0135), lpa), lhRect(vec2(ut, ly), vec2(0.0052, topY + 0.004), vec2(0.0068, topY + 0.0135), lpa)), lhRect(vec2(ut, ly), vec2(-0.0024, topY + 0.004), vec2(-0.0014, topY + 0.0135), lpa));
      float lan17 = lhBox(vec2(ut, ly - lanY), vec2(0.0022, 0.0026), lpa);
      vec3 lanC17 = mix(vec3(0.25, 0.22, 0.16) * tLit, vec3(1.0, 0.80, 0.34) * (1.8 + uNight * 22.0), clamp(max(uNight, uSunsetStr * 0.65), 0.0, 1.0));
      col = mix(col, lanC17, lan17);
      col = mix(col, vec3(0.20, 0.15, 0.11) * tLit, posts);
      al = max(al, max(lan17, posts));
      float pyrBase = topY + 0.0130;
      float pyrRoof = smoothstep(-lpa, lpa, ly - pyrBase) * smoothstep(-lpa, lpa, 0.0102 * max(0.0, 1.0 - (ly - pyrBase) / 0.0145) - abs(ut));
      float crTop = max(lhRect(vec2(ut, ly), vec2(-0.00055, pyrBase + 0.0135), vec2(0.00055, pyrBase + 0.0200), lpa), lhRect(vec2(ut, ly), vec2(-0.0020, pyrBase + 0.0167), vec2(0.0020, pyrBase + 0.0177), lpa));
      col = mix(col, lhShingles(vec2(ut, ly), vec3(0.20, 0.15, 0.11), vec3(0.34, 0.26, 0.19), 520.0, lpa) * tLit, pyrRoof);
      col = mix(col, vec3(0.14, 0.14, 0.16) * tLit, crTop);
      al = max(al, max(pyrRoof, crTop));
    } else {
      vec3 galCol = mix(vec3(0.12, 0.14, 0.16), vec3(0.72, 0.14, 0.11), abs(S - 4.0) < 0.2 ? 1.0 : 0.0) * tLit;
      float inGal = lhBox(vec2(ut, ly - (topY + 0.0014)), vec2(w1 + 0.0026, 0.0020), lpa);
      col = mix(col, galCol, inGal);
      al = max(al, inGal);
      float lanW = w1 * 0.62;
      float inLan = lhBox(vec2(ut, ly - lanY), vec2(lanW, 0.00425), lpa);
      float mullions = abs(S - 6.0) < 0.2
        ? max(lhBars(ut + ly, 940.0, 0.76, lpa * 1.414, false), lhBars(ut - ly, 940.0, 0.76, lpa * 1.414, false))
        : lhBars(ut, 980.0, 0.72, lpa, false);
      vec3 glassC = mix(vec3(0.12, 0.18, 0.24) * tLit, vec3(1.0, 0.84, 0.44) * (2.0 + uNight * 28.0), clamp(max(uNight, uSunsetStr * 0.42), 0.0, 1.0));
      col = mix(col, mix(glassC, galCol, mullions * 0.72), inLan);
      al = max(al, inLan);
      float rBase = topY + 0.0115;
      float inCup = smoothstep(-lpa, lpa, ly - rBase) * smoothstep(-lpa, lpa, (lanW + 0.0018) * max(0.0, 1.0 - (ly - rBase) / 0.0085) - abs(ut));
      float spire = lhBox(vec2(ut, ly - (rBase + 0.0105)), vec2(0.0005, 0.003), lpa);
      vec3 cupCol = (abs(S - 4.0) < 0.2 ? vec3(0.74, 0.14, 0.11) : vec3(0.14, 0.16, 0.18)) * tLit;
      col = mix(col, cupCol, max(inCup, spire));
      al = max(al, max(inCup, spire));
    }

    float hazeAmt = mix(0.11, 0.38, uFog);
    col = mix(col, min(hzc * (1.0 + 0.22 * uFog), vec3(0.95)), hazeAmt);
  }

  // Twilight window bloom for houses/chapel (#3, #10, #17)
  if (duskWin > 0.02) {
    if (abs(S - 3.0) < 0.2) {
      vec2 wd = vec2(lu + 0.022, ly - 0.024);
      glow += vec3(1.0, 0.72, 0.28) * exp(-dot(wd, wd) / (0.015 * 0.015)) * duskWin * 0.36;
    } else if (abs(S - 6.0) < 0.2) {
      vec2 wd = vec2(lu - 0.024, ly - 0.022);
      glow += vec3(1.0, 0.74, 0.30) * exp(-dot(wd, wd) / (0.015 * 0.015)) * duskWin * 0.34;
    } else if (abs(S - 8.0) < 0.2) {
      vec2 wd1 = vec2(lu - 0.0265, ly - 0.023);
      vec2 wd2 = vec2(lu - 0.0010, ly - 0.018);
      glow += vec3(1.0, 0.68, 0.22) * (exp(-dot(wd1, wd1) / (0.013 * 0.013)) * 0.44 + exp(-dot(wd2, wd2) / (0.010 * 0.010)) * 0.28) * duskWin;
    }
  }

  // Beacon glow & optical searchlight
  float u2 = u - towerShift * scLh;
  float ayl = by + lanY * scLh;
  float dy = ay - ayl;
  if (isFlame > 0.5) {
    float flick = 0.85 + 0.22 * sin(uTime * 6.5);
    float flameVis = clamp(max(uNight, uSunsetStr * 0.45) + 0.12, 0.0, 1.0);
    glow += vec3(0.20, 0.65, 1.0) * exp(-(u2 * u2 + dy * dy) / (0.014 * 0.014)) * flameVis * (1.4 + uNight * 3.8) * flick;
  } else if (uNight > 0.01) {
    glow += vec3(1.0, 0.8, 0.5) * exp(-(u2 * u2 + dy * dy) / (0.0085 * 0.0085)) * uNight * 5.0;
    if (uLH.y > 0.5) {
      float spd = uLH.y < 1.5 ? 0.25 : 0.7;
      for (int i = 0; i < 2; i++) {
        float b = uTime * spd + float(i) * 3.14159;
        float d = cos(b), sn = sin(b);
        float along = u2 / (d * 0.7 + (d < 0.0 ? -0.03 : 0.03));
        if (along > 0.0 && along < 1.6) {
          float vis = smoothstep(-0.4, 0.2, sn) * smoothstep(0.0, 0.035, along) * (1.0 - smoothstep(0.45, 1.45, along));
          float wd = 0.004 + 0.012 * along * along;
          float dyw = clamp(dy / wd, -8.0, 8.0);
          glow += vec3(1.0, 0.9, 0.65) * vis * exp(-(dyw * dyw)) * exp(-along * 2.4) * uNight * 1.35;
        }
      }
      float fl = safePow(max(sin(uTime * spd), 0.0), 24.0) + safePow(max(-sin(uTime * spd), 0.0), 24.0);
      glow += vec3(1.0, 0.85, 0.6) * exp(-(u2 * u2 + dy * dy) / (0.03 * 0.03)) * fl * uNight * 4.0;
    } else {
      float b = uLH.z;
      float d = cos(b), sn = sin(b);
      float along = u2 / (d * 0.7 + (d < 0.0 ? -0.03 : 0.03));
      if (along > 0.0 && along < 1.6) {
        float vis = smoothstep(-0.4, 0.2, sn) * smoothstep(0.0, 0.035, along) * (1.0 - smoothstep(0.45, 1.45, along));
        float wd = 0.004 + 0.012 * along * along;
        float dyw = clamp(dy / wd, -8.0, 8.0);
        glow += vec3(1.0, 0.9, 0.65) * vis * exp(-(dyw * dyw)) * exp(-along * 2.4) * uNight * 1.45;
      }
      float fl = safePow(max(sn, 0.0), 24.0);
      glow += vec3(1.0, 0.85, 0.6) * exp(-(u2 * u2 + dy * dy) / (0.03 * 0.03)) * fl * uNight * 4.0;
    }
  }
  glow = clamp(glow, vec3(0.0), vec3(12.0));
  return vec4(col, al);
}

float swell(vec2 p, out vec2 gr) {
  float h = 0.0;
  gr = vec2(0.0);
  float S = 0.04 + 0.24 * uWind;
  for (int i = 0; i < 6; i++) {
    float fi = float(i);
    float k = 0.2 * pow(1.5, fi);
    float ang = uWDir + sin(fi * 5.31) * 0.85;
    vec2 d = vec2(cos(ang), sin(ang));
    float a = S * pow(0.88, fi) / k * 1.1;
    float th = k * dot(d, p) + sqrt(9.8 * k) * uTime * (0.45 + 0.55 * uWind) + fi * 1.7;
    float e = exp(sin(th) - 1.0);
    h += a * (e - 0.4658);
    gr += d * a * e * cos(th) * k;
  }
  return h;
}

vec3 sea(vec3 ro, vec3 rd) {
  float t = ro.y / max(-rd.y, 1e-4);
  vec2 gr;
  if (t < 500.0) {
    int maxSteps = (uSingleScreen > 0.5 && t > 90.0) ? 2 : 3;
    for (int i = 0; i < 3; i++) {
      if (i >= maxSteps) break;
      vec3 p = ro + rd * t;
      float h = swell(p.xz, gr);
      t += (p.y - h) / max(-rd.y, 1e-4) * 0.9;
    }
  }
  t = clamp(t, 0.0, 6000.0);
  vec3 p = ro + rd * t;
  float h0 = swell(p.xz, gr);
  float fade = exp(-t * 0.012);
  float mv = 0.5 + uWind;
  vec4 n1 = texture2D(uNrm, p.xz * 0.11 + vec2(uTime * 0.011, uTime * 0.007) * mv);
  vec4 n2 = texture2D(uNrm, p.xz * 0.33 + vec2(-uTime * 0.02, uTime * 0.014) * mv);
  float A = uWind * 0.8 + 0.06;
  vec2 dn = ((n1.rg * 2.0 - 1.0) * 0.7 + (n2.rg * 2.0 - 1.0) * 0.5) * A * 0.35 * (0.3 + 0.7 * fade);
  vec3 n = normalize(vec3(-gr.x + dn.x, 1.0, -gr.y + dn.y));
  n = normalize(mix(n, vec3(0.0, 1.0, 0.0), clamp(t / 400.0, 0.0, 0.85)));

  vec3 r = reflect(rd, n);
  r.y = abs(r.y);
  float F = 0.02 + 0.98 * safePow(clamp(1.0 - dot(n, -rd), 0.0, 1.0), 5.0);

  // Reflect complete sky, clouds, sunset glow & night stars/moon
  vec3 refl = sky(r, false);
  vec3 gl2;
  vec4 ob2 = objects(r, gl2);
  refl = mix(refl, ob2.rgb, ob2.a) + gl2;

  // Deep ocean body & subsurface scattering (richer midnight indigo at night, adjusted by uNightShade)
  float nightTone = clamp(1.0 + uNightShade * 0.78, 0.24, 1.85);
  float sss = clamp(h0 * 0.7 + 0.45, 0.0, 1.0);
  vec3 deepWater = mix(vec3(0.01, 0.05, 0.075), vec3(0.006, 0.075, 0.14), uVivid);
  vec3 glowWater = mix(vec3(0.04, 0.16, 0.13), vec3(0.035, 0.25, 0.22), uVivid);
  vec3 nightAmbient = vec3(0.015, 0.032, 0.068) * nightTone * uNight * (0.65 + 0.35 * uMoonL);
  vec3 body = (deepWater + glowWater * sss) * (uAmb * 2.4 * (1.0 - 0.4 * uCloud - 0.35 * uRain) + uSunL * max(dot(n, uSun), 0.0) * 0.35 + nightAmbient);

  vec3 col = mix(body, refl, F);

  // Solar & sunset glitter path ("солнечная дорожка") across ocean wave facets (day & sunset)
  float specFres = mix(0.34, 1.0, F);
  float specWave = 0.68 + 0.68 * smoothstep(0.42, 0.90, n1.b * 0.6 + n2.a * 0.4);
  if (uSun.y > -0.06) {
    float sunAbove = smoothstep(-0.06, 0.04, uSun.y);
    float sunVis = sunAbove * (1.0 - uCloud * 0.64) * (1.0 - 0.55 * uRain);
    float sunRefl = max(dot(r, uSun), 0.0);
    float sCore = safePow(sunRefl, 220.0) * specWave;
    float sPath = safePow(sunRefl, 44.0) * (0.75 + 0.45 * specWave);
    float sBroad = safePow(sunRefl, 10.0) * (0.24 + 0.76 * uSunsetStr);
    vec3 sunDaySpec = mix(vec3(1.0, 0.98, 0.93), uSunL * 0.52 + vec3(0.55, 0.52, 0.46), 0.36);
    vec3 sunGlintTint = mix(sunDaySpec, uSunsetWaterGlint * vec3(1.28, 1.08, 0.88), uSunsetStr * 0.85);
    col += sunGlintTint * (1.75 * sCore + 0.62 * sPath + 0.22 * sBroad) * sunVis * specFres;
  }

  // Lunar glitter path ("лунная дорожка") across ocean wave facets
  if (uMoonL > 0.02 && uMoon.y > -0.08) {
    float moonRefl = max(dot(r, uMoon), 0.0);
    float mCore = safePow(moonRefl, 210.0) * specWave;
    float mPath = safePow(moonRefl, 40.0) * (0.78 + 0.40 * specWave);
    float mBroad = safePow(moonRefl, 10.0);
    float mVis = uMoonL * (1.0 - uCloud * 0.56) * (1.0 - 0.55 * uRain);
    vec3 moonSparkleCol = vec3(0.86, 0.93, 1.0);
    col += moonSparkleCol * (1.38 * mCore + 0.54 * mPath + 0.18 * mBroad) * mVis * specFres;
  }

  vec2 wd = vec2(cos(uWDir), sin(uWDir));
  float fs = texture2D(uNrm, vec2(dot(p.xz, wd) * 0.09 - uTime * 0.07, dot(p.xz, vec2(-wd.y, wd.x)) * 0.36)).b;
  float crest = smoothstep(0.50, 1.0, h0 * 1.25 + fs * 0.8 - 0.25 + uWind * 0.2);
  float ftex = smoothstep(0.45, 0.75, n1.b) * smoothstep(0.35, 0.7, n2.a);
  float foam = clamp(crest * smoothstep(0.45, 0.9, uWind) * (0.25 + 1.1 * ftex) * (1.0 - clamp(t / 600.0, 0.0, 1.0)), 0.0, 1.0);
  float dayW2 = clamp((uSun.y + 0.03) / 0.20, 0.0, 1.0);
  float sunsetWarm2 = smoothstep(0.38, 0.02, uSun.y) * (1.0 - smoothstep(0.45, 0.85, uCloud));
  vec3 seaSun = mix(vec3(0.95, 0.97, 1.0) * dot(uSunL, vec3(0.30, 0.59, 0.11)), mix(uSunL, uSunsetWaterGlint, uSunsetStr * 0.65), sunsetWarm2);
  vec3 nightFoam = vec3(0.24, 0.34, 0.50) * nightTone * uNight * (0.4 + 0.6 * uMoonL);
  vec3 foamC = (uAmb * 1.8 + mix(uSunL, seaSun, dayW2) * (0.25 + 0.5 * max(dot(n, uSun), 0.0)) + nightFoam) * 0.8;
  col = mix(col, foamC, foam * 0.8);

  float spray = foam * smoothstep(0.5, 1.0, uWind);
  col += foamC * step(1.0 - spray * 0.07, hash(floor(gl_FragCoord.xy * 0.6) + floor(uTime * 28.0))) * 0.9;
  col = mix(col, foamC * 0.9, smoothstep(0.6, 1.0, uWind) * 0.18 * exp(-t * 0.004));

  float fg = 1.0 - exp(-t * (0.0007 + uFog * 0.014 + uRain * 0.003));
  vec3 horizonFogCol = skyBase(normalize(vec3(rd.x, 0.012, rd.z))) * (1.0 + uFog * 0.42);
  col = mix(col, horizonFogCol, fg);
  return col;
}

float rainL(vec2 uv) {
  float s = 0.0;
  for (int i = 0; i < 3; i++) {
    float fi = float(i);
    float N = 42.0 + fi * 38.0;
    vec2 q = vec2(uv.x + uv.y * 0.28 * (0.3 + uWind), uv.y);
    float col = floor(q.x * N);
    float rnd = hash(vec2(col, fi * 7.3 + 1.0));
    float lx = abs(fract(q.x * N) - 0.5);
    float y = fract(q.y * (1.1 + fi * 0.45) + uTime * (1.3 + fi * 0.55) * (0.7 + rnd) + rnd * 9.0);
    float len = 0.10 + 0.12 * rnd;
    float st = smoothstep(1.0 - len, 1.0, y) * (1.0 - smoothstep(0.985, 1.0, y));
    s += smoothstep(0.13, 0.05, lx) * st * step(0.42, rnd) * (0.55 - 0.16 * fi);
  }
  return s;
}

vec3 filmicTone(vec3 x) {
  vec3 acesCurve = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
  float peak = max(x.r, max(x.g, x.b));
  float compPeak = (peak * (1.95 * peak + 0.07)) / (peak * (1.88 * peak + 0.62) + 0.11);
  vec3 hueKept = x * (compPeak / max(peak, 1e-4));
  float coreDesat = smoothstep(1.1, 4.2, peak) * 0.26;
  vec3 warmCore = vec3(compPeak) * vec3(1.0, 0.94, 0.82);
  vec3 sunsetCurve = clamp(mix(hueKept, warmCore, coreDesat), 0.0, 1.0);
  return mix(acesCurve, sunsetCurve, 0.55 + 0.45 * uSunsetStr);
}

void main() {
  float normBase = max(uNormBase, 2.0);
  vec2 uv = (gl_FragCoord.xy - 0.5 * uRes) / normBase;
  vec3 ro = vec3(0.0, 4.5 + uLook.z, 0.0);
  float rl = uLook.y;
  vec2 uv2 = vec2(uv.x * cos(rl) - uv.y * sin(rl), uv.x * sin(rl) + uv.y * cos(rl));
  vec3 rd = normalize(vec3(uv2.x + uTilt.x * 0.12, uv2.y + uTilt.y * 0.12 - 0.10 + tan(uLook.x) * 1.15, 1.15));

  vec3 c = rd.y >= 0.0 ? sky(rd, true) : sea(ro, rd);
  float lhMask = 0.0;
  {
    vec3 g1;
    vec4 ob = objects(rd, g1);
    c = mix(c, ob.rgb, ob.a) + g1;
    lhMask = clamp(ob.a, 0.0, 1.0);
  }
  c *= 1.0 - 0.4 * uRain * smoothstep(0.45, 1.0, uWind);
  c = max(c, vec3(0.0));
  c = filmicTone(c);
  c = pow(max(c, vec3(1e-5)), vec3(1.0 / 2.2));
  c += vec3(0.8, 0.85, 0.95) * rainL(uv) * uRain * 0.55;

  if (uVivid > 0.5) {
    float vl = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(vl), c, 1.26);
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.30);
    c *= 1.04;
  } else {
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.20);
  }

  c += (hash(gl_FragCoord.xy + fract(uTime) * 91.0) - 0.5) * 0.018;
  vec2 vigUv = gl_FragCoord.xy / uRes - 0.5;
  c *= 1.0 - 0.09 * smoothstep(0.48, 0.90, length(vigUv));
  gl_FragColor = vec4(clamp(c, 0.0, 1.0), lhMask);
}
`;

export const GLASS_FRAGMENT_SHADER = `
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

uniform sampler2D uScene, uOv, uShip;
uniform vec2 uRes, uSceneRes;
uniform vec4 uShipReflect;
uniform float uTime, uRain, uFog, uDrops;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float safeAtan(float y, float x) { return atan(y, abs(x) < 1e-5 ? (x < 0.0 ? -1e-5 : 1e-5) : x); }

vec3 bicubic(vec2 uv) {
  vec2 tc = uv * uSceneRes, tc1 = floor(tc - 0.5) + 0.5, f = tc - tc1;
  vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f)), w1 = 1.0 + f * f * (-2.5 + 1.5 * f), w2 = f * (0.5 + f * (2.0 - 1.5 * f)), w3 = f * f * (-0.5 + 0.5 * f);
  vec2 w12 = w1 + w2, o12 = w2 / w12;
  vec2 t0 = (tc1 - 1.0) / uSceneRes, t3 = (tc1 + 2.0) / uSceneRes, t12 = (tc1 + o12) / uSceneRes;
  vec3 c = texture2D(uScene, vec2(t12.x, t0.y)).rgb * (w12.x * w0.y)
         + texture2D(uScene, vec2(t0.x, t12.y)).rgb * (w0.x * w12.y)
         + texture2D(uScene, t12).rgb * (w12.x * w12.y)
         + texture2D(uScene, vec2(t3.x, t12.y)).rgb * (w3.x * w12.y)
         + texture2D(uScene, vec2(t12.x, t3.y)).rgb * (w12.x * w3.y);
  return max(c / (w12.x * w0.y + w0.x * w12.y + w12.x * w12.y + w3.x * w12.y + w12.x * w3.y), 0.0);
}

vec4 dropShape(vec2 p, vec2 c, vec2 rad, float seed, out float caus) {
  vec2 q = (p - c) / rad;
  float an = safeAtan(q.y, q.x);
  float wob = max(1.0 + 0.1 * sin(3.0 * an + seed * 6.0) + 0.06 * sin(5.0 * an + seed * 11.0), 0.5);
  float r = length(q) / wob;
  float inside = smoothstep(1.0, 0.88, r);
  vec2 off = -q * rad * (1.5 + 0.9 * r * r) * inside;
  float hl = smoothstep(0.3, 0.0, length(q - vec2(-0.38, 0.42))) * inside;
  float edge = smoothstep(0.5, 1.0, r) * inside;
  caus = smoothstep(0.5, 0.95, r) * smoothstep(-0.2, 0.9, -q.y / (length(q) + 0.001)) * inside;
  return vec4(off, hl, edge);
}

void layerStatic(vec2 uv, float sc, float seed, float prob, out vec2 off, out float hl, out float edge, out float caus) {
  float asp = uRes.x / uRes.y;
  vec2 st = vec2(uv.x * asp, uv.y) * sc;
  vec2 id = floor(st), f = fract(st);
  float h = hash(id + seed), h2 = hash(id + seed + 11.3), h3 = hash(id + seed + 23.7);
  float life = fract(uTime * (0.008 + 0.012 * h2) + h3);
  float vis = smoothstep(0.0, 0.1, life) * smoothstep(1.0, 0.8, life) * step(h, prob);
  vec2 c = vec2(0.25 + 0.5 * h2, 0.25 + 0.5 * h3);
  float rr = 0.08 + 0.22 * h * h / (prob + 0.01);
  rr = min(rr, 0.3);
  vec2 rad = vec2(rr, rr * (1.1 + 0.25 * h2));
  vec4 d = dropShape(f, c, rad, h + seed, caus);
  caus *= vis;
  off = d.xy * vis / vec2(sc * asp, sc);
  hl = d.z * vis;
  edge = d.w * vis;
}

void layerSlide(vec2 uv, float sc, float seed, float prob, out vec2 off, out float hl, out float edge, out float caus, out float trail) {
  float asp = uRes.x / uRes.y;
  vec2 st = vec2(uv.x * asp, uv.y * 0.55) * sc;
  vec2 id = floor(st), f = fract(st);
  float h = hash(id + seed), h2 = hash(id + seed + 11.3), h3 = hash(id + seed + 23.7);
  off = vec2(0.0);
  hl = edge = caus = trail = 0.0;
  float on = step(h, prob);
  if (on < 0.5) return;
  float ph = uTime * (0.045 + 0.05 * h2) + h3;
  float y = fract(ph + 0.05 * sin(ph * 21.0 + h * 9.0));
  float head = 1.0 - y;
  float xh = 0.5 + (h2 - 0.5) * 0.4 + 0.03 * sin(f.y * 8.0 + h3 * 6.0);
  float L = 1.1;
  float above = f.y - head;
  float tw = 0.02 * (1.0 - 0.5 * clamp(above / L, 0.0, 1.0));
  float tl = smoothstep(tw, tw * 0.3, abs(f.x - xh)) * step(0.0, above) * step(above, L) * (1.0 - above / L);
  trail = tl;
  off += vec2((f.x - xh) / tw * 0.0016, 0.0) * tl;
  for (int i = 0; i < 4; i++) {
    float fi = float(i);
    float by = head + 0.16 + fi * 0.17;
    float bh = hash(id + seed + fi * 7.7);
    if (bh > 0.35 && by < head + L) {
      float rr = 0.03 + 0.015 * (1.0 - fi * 0.2);
      float cc;
      vec4 d = dropShape(f, vec2(xh + (bh - 0.5) * 0.03, by), vec2(rr, rr * 1.15), bh, cc);
      off += d.xy / vec2(sc * asp, sc * 0.55);
      hl += d.z;
      edge = max(edge, d.w);
      caus += cc;
    }
  }
  float rr = 0.06 + 0.05 * h2;
  float cc;
  vec4 d = dropShape(f, vec2(xh, head), vec2(rr, rr * 1.55), h, cc);
  off += d.xy / vec2(sc * asp, sc * 0.55);
  hl += d.z;
  edge = max(edge, d.w);
  caus += cc;
}

void main() {
  vec2 uv = gl_FragCoord.xy / uRes;
  vec2 off = vec2(0.0);
  float hl = 0.0, edge = 0.0, caus = 0.0, tr = 0.0;
  if (uDrops > 0.5 && uRain > 0.03) {
    vec2 o;
    float a, b, c, t;
    layerSlide(uv, 8.0, 3.1, uRain * 0.8 + 0.06, o, a, b, c, t);
    off += o; hl += a; edge = max(edge, b); caus += c; tr = max(tr, t);
    layerStatic(uv, 9.0, 17.0, uRain * 0.8 + 0.04, o, a, b, c);
    off += o; hl += a; edge = max(edge, b); caus += c;
    layerStatic(uv, 17.0, 41.0, uRain * 0.85 + 0.05, o, a, b, c);
    off += o * 0.9; hl += a; edge = max(edge, b); caus += c;
    layerStatic(uv, 52.0, 71.0, uRain * 0.7 + uFog * 0.3, o, a, b, c);
    off += o * 0.5; hl += a * 0.5; edge = max(edge, b * 0.6);
  }
  vec2 suv = clamp(uv + off, 0.001, 0.999);
  vec3 c = bicubic(suv);
  c += (c - texture2D(uScene, suv).rgb) * 0.16;
  if (uShipReflect.w > 0.5) {
    float behindLh = step(1.5, uShipReflect.w);
    float wl = uShipReflect.x;
    if (suv.y < wl) {
      float dy = wl - suv.y;
      float ripple = uShipReflect.z * (sin(suv.y * 135.0 + uTime * 3.6) + 0.55 * cos(suv.x * 70.0 - uTime * 2.3));
      vec2 ruv = vec2(clamp(suv.x + ripple, 0.001, 0.999), clamp(wl + dy * (0.94 + 0.12 * sin(suv.y * 45.0 + uTime * 2.1)), 0.001, 0.999));
      vec4 rCol = texture2D(uShip, ruv);
      float rOcc = behindLh > 0.5 ? (1.0 - smoothstep(0.15, 0.85, texture2D(uScene, ruv).a)) : 1.0;
      float atten = exp(-dy * 11.5) * uShipReflect.y;
      c = mix(c, rCol.rgb * 0.88, rCol.a * atten * rOcc);
    }
    vec4 shipCol = texture2D(uShip, suv);
    float lhOcc = behindLh > 0.5 ? (1.0 - smoothstep(0.15, 0.85, texture2D(uScene, suv).a)) : 1.0;
    float sAlpha = shipCol.a * lhOcc;
    c = c * (1.0 - sAlpha) + clamp(shipCol.rgb * lhOcc, 0.0, sAlpha);
  }
  {
    vec4 ov = texture2D(uOv, vec2(suv.x, 1.0 - suv.y));
    c = mix(c, ov.rgb, ov.a);
  }
  float lum = dot(c, vec3(0.33));
  c *= 1.0 - edge * 0.42;
  c += vec3(0.9, 0.95, 1.0) * caus * 0.22 * (0.35 + lum);
  c += vec3(1.0) * hl * 0.55;
  c = mix(c, c * 1.2 + 0.03, tr * 0.8);
  c = mix(c, vec3(dot(c, vec3(0.33))) * 1.04 + 0.01, uFog * 0.22);
  c += (hash(gl_FragCoord.xy) + hash(gl_FragCoord.xy + 17.3) - 1.0) / 255.0;
  gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
`;
