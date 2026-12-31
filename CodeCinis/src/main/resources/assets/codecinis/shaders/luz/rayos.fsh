// A un cuarto. Desde cada punto se camina hacia el astro contando cuanto cielo se ve.
in vec2 uv; out vec4 sale; uniform sampler2D Color; uniform sampler2D Hondo; uniform vec2 Donde;
void main() {
    vec2 v = Donde - uv; float l = length(v * vec2(PANTALLA.x * PANTALLA.w, 1.0)); v *= min(1.0, .75 / max(l, .001)) / 24.0; vec2 q = uv + v * trama(ivec2(gl_FragCoord.xy)); float s = 0.0, w = 1.0, t = 0.0;
    for (int i = 0; i < 24; i++) { vec2 r = clamp(q, vec2(.001), vec2(.999)); if (q == r) { float a = textureLod(Hondo, r, 0.0).r; float cerca = 1.0 - smoothstep(.05, .5, length((r - Donde) * vec2(PANTALLA.x * PANTALLA.w, 1.0))); s += step(1.0, a) * cerca * w; } t += w; w *= .965; q += v; }
    s /= t; sale = vec4(COLOR_ASTRO * s * s * 1.15 * (1.0 - smoothstep(.55, 1.25, l)), 1.0);
}
