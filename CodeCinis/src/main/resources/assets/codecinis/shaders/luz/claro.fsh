// Lo que brilla de verdad: claro y con color. La nieve y las nubes de dia son claras, pero no brillan.
in vec2 uv; out vec4 sale; uniform sampler2D Color; uniform sampler2D Hondo;
void main() {
    vec3 t = vec3(0); float s = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 q = uv + (vec2(i & 1, i >> 1) * 2.0 - 1.0) * .5 * PANTALLA.zw; vec3 c = textureLod(Color, q, 0.0).rgb; float d = texelFetch(Hondo, ivec2(clamp(q, vec2(0), vec2(.9999)) * PANTALLA.xy), 0).r; bool cielo = d >= 1.0 || desde(q, d).y + CAMARA.y > NUBES;
        float a = max(c.r, max(c.g, c.b)), b = min(c.r, min(c.g, c.b)), sat = (a - b) / max(a, .001);
        float k = smoothstep(BRILLO.x, 1.0, a) * mix(1.0, smoothstep(.12, .6, sat), BRILLO.z); if (cielo) k = smoothstep(.97, 1.0, b) * BRILLO.w;
        c = c * c * k; float w = 1.0 / (1.0 + dot(c, LUMA)); t += c * w; s += w;
    }
    sale = vec4(t / s, 1.0);
}
