in vec2 uv; flat in vec3 luz; flat in vec4 mal; flat in float alumbra; flat in vec3 tono; flat in float sombra; flat in vec4 ola; flat in float cubre; uniform sampler2D Lamina; uniform float Suelo; out vec4 sale;
void main() {
    if (Suelo > 1.5) { vec4 c = texture(Lamina, uv); if (c.a < .3) discard; vec3 t = c.rgb * tono; float g = dot(t, vec3(.30, .59, .11)); t = mix(t, vec3(.80, .74, .60) * (g * .85 + .10), .80 * mal.x); if (mal.y > .0) t = mix(t, g * vec3(.40, .30, .52), mal.y); t = mix(t, t * vec3(.92, 1.10, .86) + .015, .6 * mal.z); if (mal.w > .05) t = mix(t, vec3(.80, .95, .45) * (g + .35), .55 * mal.w); t = mix(t, ola.rgb * (g + .4), .30 * min(1.0, ola.a)); sale = vec4(t * luz + vec3(.50, .66, .86) * (g + .05) * alumbra * (1.0 - mal.x) * (1.0 - mal.y), 1.0); return; }
    vec4 c = texture(Lamina, uv), l = texture(Lamina, uv + vec2(.5, 0)); float a = l.a * clamp(alumbra, 0.0, 1.0);
    if (Suelo < .5) {
        // La lamina de luz viene en gris: cada hongo pone su color, y lo mas claro tira a blanco.
        if (c.a < .5) discard; vec3 t = c.rgb * sombra; l.rgb = l.r < .6 ? tono * l.r / .6 : mix(tono, vec3(1), (l.r - .6) * 1.0); float g = dot(t, vec3(.30, .59, .11)); t = mix(t, vec3(g * .80 + .06), .84 * mal.x); if (mal.y > .3) { t = g * vec3(.62, .46, .80) * .8; l.rgb = vec3(.55, .28, .92); a *= .8; }
        l.rgb = mix(l.rgb, ola.rgb, .5 * min(1.0, ola.a)); if (mal.w > .05) l.rgb = mix(l.rgb, vec3(.93, 1.0, .62), .5 * mal.w); sale = vec4(mix(t * luz, l.rgb, a), 1.0); return;
    }
    // Marcas: el color cubre y la luz se suma encima.
    vec3 L = l.rgb * mix(tono, ola.rgb, min(1.0, ola.a * 1.4)); float q = max(c.a * cubre, a * cubre); if (q < .01) discard; vec3 b = c.a > 0.0 ? c.rgb * (l.a > 0.0 && c.a < .7 ? vec3(1) : tono) * luz : L; sale = vec4(mix(b, L, q > 0.0 ? min(1.0, a * cubre / q) : 0.0), q);
}
