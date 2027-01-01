// La luz que rebota. Cada casilla del cubo toma lo que hay en sus seis vecinas: por el aire pasa, en una pared vuelve con el color de la pared,
// y por un vitral sale tenida. Se da un paso o dos por cuadro, asi que un farol nuevo tarda un suspiro en llenar la pieza.
in vec2 uv; out vec4 sale; uniform sampler2D Mapa;
const ivec3 V6[6] = ivec3[](ivec3(1, 0, 0), ivec3(-1, 0, 0), ivec3(0, 1, 0), ivec3(0, -1, 0), ivec3(0, 0, 1), ivec3(0, 0, -1));
float sol(vec3 W) { if (HAY_MAPA <= 0.0 || SOMBRA <= .01) return 0.0; vec2 q = ASTRO.xz / max(ASTRO.y, .08); for (int i = 0; i < 9; i++) { float t = float(i * i) * .45; vec4 m = texelFetch(Mapa, ivec2(floor(W.xz + q * t)) & 127, 0); if (W.y + t < (m.a < -1500.0 ? -999.0 : m.r) - .1) return 0.0; } return 1.0; }
void main() {
    ivec2 p = ivec2(gl_FragCoord.xy); ivec3 c = ivec3(p.x & 63, (p.x >> 6) + (p.y >> 6) * 8, p.y & 63), o = ivec3(floor(CAJA + CAMARA + .5)); ivec3 r = (c - o) & 63; vec4 m = texelFetch(Materia, p, 0), k = texelFetch(Clase, p, 0); vec3 E = k.rgb * k.rgb * 12.0;
    if (m.a > .9) { sale = vec4(E, 0.0); return; }
    vec3 yo = texelFetch(Onda, p, 0).rgb, s = vec3(0); float da = -1.0;
    for (int i = 0; i < 6; i++) {
        ivec3 q = r + V6[i]; if (any(lessThan(q, ivec3(0))) || any(greaterThan(q, ivec3(63)))) continue; ivec2 h = hoja(c + V6[i]); vec3 n = texelFetch(Onda, h, 0).rgb; vec4 v = texelFetch(Materia, h, 0);
        if (v.a > .9) { vec3 a = mix(v.rgb, v.rgb * v.rgb, .6); s += n + yo * min(a * 1.1 + .02, vec3(.90)); float g = dot(-vec3(V6[i]), ASTRO); if (g > .05 && SOMBRA > .01) { if (da < 0.0) da = sol(vec3(r) + .5 + CAJA + CAMARA); s += a * COLOR_ASTRO * SOMBRA * g * da * 1.6; } } else s += n;
    }
    vec3 T = vec3(.986); if (m.a > .5) T = vec3(.62); else if (m.a > .3) { float x = max(m.r, max(m.g, m.b)); T = mix(vec3(1), m.rgb * m.rgb / max(x * x, .01), .8) * .95; }
    sale = vec4(min(E + s / 6.0 * T, vec3(60.0)), 1.0);
}
