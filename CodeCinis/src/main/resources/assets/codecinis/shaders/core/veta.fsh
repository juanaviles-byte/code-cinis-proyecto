#version 150
in vec3 lugar; in vec2 celda; in vec3 cara; uniform sampler2D Sampler0; uniform vec4 ColorModulator; uniform float Frente, Radio, Lado; out vec4 fragColor;
float azar(vec3 p) { p = fract(p * vec3(.1031, .1030, .0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
void main() {
    if (texture(Sampler0, celda).r < 0.5) discard;
    // Todo el pixel del bloque comparte distancia: por eso se prende entero y no como mancha redonda.
    vec3 q = (floor(lugar * Lado + cara * 0.5) + 0.5) / Lado; float d = length(q), z = azar(floor(q * Lado) + 400.0), t = Frente - d - z * 0.8;
    if (t < 0.0 || t > 6.5) discard;
    float a = t < 0.3 ? 1.0 : 1.0 - (t - 0.3) / (2.5 + 4.0 * z); a *= clamp((Radio - d) / 3.0, 0.0, 1.0); a = ceil(a * 5.0) / 5.0; if (a <= 0.03) discard;
    vec3 c = ColorModulator.rgb; c = t < 0.35 ? vec3(1.0, min(1.0, c.g + 0.43), min(1.0, c.b + 0.43)) : vec3(c.r, c.g * (0.45 + 0.55 * a), c.b * (0.35 + 0.65 * a)); fragColor = vec4(c * a, 0.0);
}
