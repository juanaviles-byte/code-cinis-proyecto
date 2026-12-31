// A media resolucion. R: rincones. G: si el sol o la luna llegan a ese punto, caminando por el relieve columna por columna.
in vec2 uv; out vec4 sale;
const vec3 K[10] = vec3[](vec3(.53, .0, .35), vec3(-.36, .38, .30), vec3(.03, -.62, .42), vec3(-.70, -.22, .30), vec3(.36, .62, .55), vec3(.24, -.24, .20), vec3(-.18, .12, .72), vec3(.80, .38, .25), vec3(-.42, -.70, .35), vec3(-.12, .90, .22));

float rincon(vec3 S, vec3 N, float lejos) {
    vec3 T = normalize(abs(N.y) < .9 ? cross(N, vec3(0, 1, 0)) : cross(N, vec3(1, 0, 0))), B = cross(N, T); float r = .85, o = 0.0; mat4 D = DIRECTA; S += N * (.02 + lejos * .0015);
    for (int i = 0; i < 10; i++) {
        vec3 k = K[i] * r, q = S + T * k.x + B * k.y + N * k.z; vec4 h = D * vec4(q, 1.0); if (h.w <= .05) continue; vec2 s = h.xy / h.w * .5 + .5; if (s.x <= 0.0 || s.y <= 0.0 || s.x >= 1.0 || s.y >= 1.0) continue;
        float ve = length(desde(s, textureLod(Hondo, s, 0.0).r)), yo = length(q), d = yo - ve; o += step(.02 + lejos * .002, d) * (1.0 - smoothstep(.7, 1.7, d));
    }
    return 1.0 - o / 10.0;
}
// La columna propia tambien cuenta: bajo techo no da el sol. Una copa deja pasar la mitad.
float astro(vec3 S, vec3 N) {
    float e = enMapa(S); if (e <= 0.0 || SOMBRA <= .001 || ASTRO.y <= .03) return 1.0;
    vec3 W = S + CAMARA + N * .04; vec2 d = ASTRO.xz; float largo = max(length(d), .001), sube = ASTRO.y / largo; d /= largo; vec2 paso = sign(d), inv = 1.0 / max(abs(d), vec2(1e-4)), c = floor(W.xz), t = (paso * (c - W.xz) + max(paso, 0.0) + (1.0 - abs(paso)) * 1e4) * inv; float va = 0.0, y = W.y, luz = 1.0;
    for (int i = 0; i < 40; i++) {
        float fin = min(t.x, t.y), y1 = W.y + fin * sube; vec4 m = texelFetch(Mapa, ivec2(c) & 127, 0); float piso = m.a < -900.0 ? -999.0 : m.g;
        if (i == 0) { if (y < piso - 1.05) return 1.0 - e; if (m.a < -900.0 && y < m.r - 1.05) return 1.0 - e; } else if (y < (m.a < -900.0 ? m.r : m.g) - .03) return 1.0 - e;
        if (m.a > -900.0 && y1 > m.a && y < m.r) { vec3 h = floor(vec3(W.xz + d * max(va, max(0.0, (m.a - W.y) / max(sube, .001))), m.a).xzy * 4.0); luz *= azar(h) > .72 ? .95 : .55; if (luz < .12) return 1.0 - e * (1.0 - luz); }
        va = fin; y = y1; if (t.x < t.y) { c.x += paso.x; t.x += inv.x; } else { c.y += paso.y; t.y += inv.y; } if (va > 56.0 || y > BAJA.x + 90.0) break;
    }
    return mix(1.0, luz, e);
}
void main() {
    ivec2 p = min(ivec2(gl_FragCoord.xy) * 2, ivec2(PANTALLA.xy) - 1); float d = texelFetch(Hondo, p, 0).r; if (d >= 1.0) { sale = vec4(1); return; }
    vec3 P = desde((vec2(p) + .5) * PANTALLA.zw, d); float lejos = length(P); vec3 N = cara(p, P), S = cuadra(P, N, lejos);
    sale = vec4(lejos < 48.0 ? mix(rincon(S, N, lejos), 1.0, smoothstep(30.0, 48.0, lejos)) : 1.0, astro(S, deBloque(N) ? N : vec3(0, 1, 0)), 0.0, 1.0);
}
