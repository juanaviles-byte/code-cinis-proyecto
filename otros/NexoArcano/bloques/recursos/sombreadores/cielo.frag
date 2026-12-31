precision highp float;
uniform mediump sampler2DArray uTelas;
uniform highp vec3 uOjo, uAlto, uBajo, uAfuera;
uniform highp vec4 uAstros;         // sol y luna
uniform highp vec4 uClima;          // estrellas, nublado, rayo y dónde cae
uniform highp vec2 uOtro;           // cuánto hay de Nether y de End
uniform highp float uPaso;
in highp vec2 vUv; in highp vec3 vPos; flat in highp vec2 vCapas; in mediump vec4 vColor;
out vec4 sale;
float az(vec2 c, float s) { uvec2 q = uvec2(ivec2(c) + 4096); uint h = q.x * 374761393u + q.y * 668265263u + uint(s) * 1274126177u; h = (h ^ (h >> 13)) * 1274126177u; return float((h ^ (h >> 16)) & 65535u) / 65535.0; }
// Nether: un techo de roca con puntas que cuelgan, un mar de lava abajo y brasas que caen
vec3 nether(vec2 q, vec2 c) {
    float t = clamp((q.y + 0.05) / 0.42, 0.0, 1.0); t = floor(t * 12.0 + az(c, 1.0)) / 12.0; vec3 s = mix(vec3(0.56, 0.17, 0.07), vec3(0.24, 0.06, 0.05), t);
    float p = az(vec2(floor(q.x * 15.0), 4.0), 31.0), e = 0.37 - 0.17 * p * p * p - 0.035 * az(vec2(floor(q.x * 15.0) * 3.0 + floor(q.x * 45.0), 6.0), 32.0);
    if (q.y > e) { float cerca = clamp(1.0 - (q.y - e) * 4.5, 0.0, 1.0), v = az(floor(q * 48.0), 33.0) * 0.6 + az(floor(q * 24.0), 34.0) * 0.4; s = mix(vec3(0.17, 0.045, 0.045), vec3(0.42, 0.13, 0.09), floor((0.25 + 0.5 * cerca) * v * 8.0) / 5.0); vec2 g = floor(q * 12.0); if (az(g, 35.0) > 0.955) s = mix(s, vec3(1.0, 0.74, 0.36), step(0.35, az(floor(q * 48.0), 36.0)) * 0.9); }
    float h = 0.02 + 0.06 * az(vec2(floor(q.x * 7.0), 3.0), 37.0) + 0.02 * az(vec2(floor(q.x * 28.0), 5.0), 38.0); if (q.y < h) s = vec3(0.20, 0.055, 0.045) * (0.8 + 0.5 * az(floor(c * 0.5), 8.0)); if (q.y < 0.012 && q.y > -0.035 - 0.02 * az(vec2(floor(q.x * 18.0), 8.0), 40.0)) { float v = az(floor(vec2(q.x * 24.0 + floor(uPaso / 40.0) * 0.5, q.y * 60.0)), 39.0); s = mix(vec3(0.82, 0.26, 0.05), vec3(1.0, 0.66, 0.20), floor(v * 4.0) / 3.0); }
    for (int i = 0; i < 2; i++) { float z = 15.0 + 10.0 * float(i); vec2 v = vec2(q.x * z, q.y * z + uPaso * (0.035 + 0.02 * float(i))), k = floor(v), f = fract(v) - 0.2 - 0.6 * vec2(az(k, 41.0), az(k, 42.0)); if (az(k, 43.0 + float(i)) > 0.80 && max(abs(f.x), abs(f.y)) < 0.105) s = az(k, 45.0) > 0.5 ? vec3(1.0, 0.80, 0.36) : vec3(1.0, 0.50, 0.14); } return s;
}
// End: oscuro y quieto. Nada se mueve; unas islas de piedra pálida a lo lejos
vec3 fin(vec2 q, vec2 c) {
    float v = az(floor(c * 0.5), 51.0) * 0.55 + az(floor(c / 6.0), 52.0) * 0.45; vec3 s = mix(vec3(0.035, 0.022, 0.060), vec3(0.135, 0.095, 0.195), floor(v * 6.0) / 6.0);
    float x = floor(q.x * 40.0), h = 0.012 + 0.03 * az(vec2(floor(q.x * 6.0), 3.0), 53.0) + 0.012 * az(vec2(x, 5.0), 54.0); if (q.y < h && q.y > h - 0.03 - 0.05 * az(vec2(floor(q.x * 18.0), 8.0), 61.0) && az(vec2(floor(q.x * 3.0), 7.0), 55.0) > 0.25) s = vec3(0.40, 0.39, 0.29) * (0.55 + 0.35 * az(floor(c * 0.5), 56.0)) * (q.y > h - 0.02 ? 1.0 : 0.62);
    for (int i = 0; i < 3; i++) { vec2 m = vec2(-0.42 + 0.38 * float(i) + 0.1 * az(vec2(float(i), 1.0), 57.0), 0.10 + 0.09 * az(vec2(float(i), 2.0), 58.0)); float ancho = 0.05 + 0.03 * az(vec2(float(i), 3.0), 59.0), a = abs(floor((q.x - m.x) * 60.0) / 60.0) / ancho, b = q.y - m.y; if (a < 1.0 && b < 0.012 && b > -(0.02 + 0.045 * (1.0 - a) + 0.02 * az(vec2(x, float(i)), 60.0)) * (1.0 - a * a)) s = vec3(0.40, 0.39, 0.29) * (b > -0.006 ? 0.85 : 0.42 + 0.22 * az(floor(c * 0.5), 56.0)); } return s;
}
void main() {
    if (vCapas.x > 0.5) { // vidrio pintado: se enciende con lo que haya afuera
        vec2 t = (floor(vUv * 16.0) + 0.5) / 16.0; sale = vec4(texture(uTelas, vec3(t, vCapas.x)).rgb * (0.14 + 0.96 * uAfuera + 0.5 * uClima.z), 1.0); return;
    }
    vec3 d = vPos - uOjo; vec2 p = d.xy / max(-d.z, 0.2), c = floor(p * 96.0), q = (c + 0.5) / 96.0; // cada cuadrito del cielo
    float t = clamp((q.y + 0.02) / 0.55, 0.0, 1.0); t = floor(t * 14.0 + az(c, 1.0)) / 14.0; vec3 s = mix(uBajo, uAlto, t);
    if (uClima.x > 0.0) { float e = az(c, 7.0); if (e > 0.987) s += vec3(0.75, 0.82, 1.0) * uClima.x * (az(c + floor(uPaso / 24.0), 5.0) > 0.25 ? 1.0 : 0.45); }
    float libre = 1.0 - uClima.y; vec2 a = abs(q - uAstros.xy); float m = max(a.x, a.y);
    if (m < 0.047) s = mix(s, m < 0.032 ? vec3(1.0, 0.99, 0.88) : vec3(1.0, 0.92, 0.60), libre); else if (m < 0.078) s = mix(s, vec3(1.0, 0.86, 0.52), 0.35 * libre);
    a = q - uAstros.zw; m = max(abs(a.x), abs(a.y)); if (m < 0.042) s = mix(s, az(floor(a * 48.0), 4.0) > 0.7 ? vec3(0.66, 0.72, 0.84) : vec3(0.90, 0.94, 1.0), libre * max(0.2, uClima.x));
    if (q.y > 0.09) { vec2 n = floor(vec2(q.x * 13.0 + uPaso * 0.0025, q.y * 24.0)); float v = az(floor(n * 0.5), 11.0) * 0.62 + az(n, 12.0) * 0.38; if (v > mix(0.70, 0.36, uClima.y)) s = mix(s, mix(uAfuera, uBajo, 0.35) * mix(1.0, 0.72, uClima.y), mix(0.72, 0.55, uClima.y)); }
    if (uClima.z > 0.0) { s += uClima.z * vec3(0.30, 0.32, 0.38); float f = floor(q.y * 30.0), x = uClima.w + (az(vec2(f, 1.0), floor(uClima.w * 900.0)) - 0.5) * 0.05; if (uClima.z > 0.35 && abs(q.x - x) < 0.0085) s = vec3(0.92, 0.95, 1.0); }
    float h = 0.012 + 0.045 * az(vec2(floor(q.x * 8.0), 3.0), 2.0) + 0.018 * az(vec2(floor(q.x * 30.0), 5.0), 3.0); if (q.y < h) { float g = h - 0.055 - 0.05 * az(vec2(floor(q.x * 14.0), 9.0), 6.0); s = mix(uBajo * 0.42, uAfuera * vec3(0.16, 0.24, 0.17), q.y < g ? 0.85 : 0.6) * (q.y < g ? 0.72 : 1.0) * (0.9 + 0.2 * az(floor(c * 0.5), 8.0)); }
    if (uClima.y > 0.0) { float l = floor(p.x * 120.0), y = p.y * 5.0 + uPaso * (0.085 + 0.03 * az(vec2(l, 0.0), 21.0)) + az(vec2(l, 2.0), 22.0) * 7.0; if (fract(y) < 0.3 && az(vec2(l, floor(y)), 23.0) > 0.62) s = mix(s, uAfuera * vec3(0.80, 0.88, 1.0) + 0.06, 0.42 * uClima.y); }
    if (uOtro.x > 0.0) s = mix(s, nether(q, c), uOtro.x); if (uOtro.y > 0.0) s = mix(s, fin(q, c), uOtro.y);
    sale = vec4(s, 1.0);
}
