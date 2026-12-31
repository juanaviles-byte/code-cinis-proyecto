// De un punto de la pantalla a un punto del mundo, con su cara. Pide "Hondo" (la profundidad) y "Mapa" (el relieve).
uniform sampler2D Hondo; uniform sampler2D Mapa;

vec3 punto(ivec2 p) { p = clamp(p, ivec2(0), ivec2(PANTALLA.xy) - 1); return desde((vec2(p) + .5) * PANTALLA.zw, texelFetch(Hondo, p, 0).r); }
// La cara sale de los vecinos mas parejos. Si casi mira a un eje es un bloque, y se deja exacta.
vec3 cara(ivec2 p, vec3 P) {
    vec3 a = punto(p + ivec2(1, 0)) - P, b = P - punto(p - ivec2(1, 0)), c = punto(p + ivec2(0, 1)) - P, d = P - punto(p - ivec2(0, 1));
    vec3 n = cross(dot(a, a) < dot(b, b) ? a : b, dot(c, c) < dot(d, d) ? c : d); float l = length(n); if (l < 1e-9) return vec3(0, 1, 0); n /= l; if (dot(n, P) > 0.0) n = -n;
    vec3 q = abs(n); float m = max(q.x, max(q.y, q.z)); return m > .96 ? sign(n) * step(m, q) : n;
}
bool deBloque(vec3 n) { return max(abs(n.x), max(abs(n.y), abs(n.z))) > .999; }
// El centro del pixel de textura que se esta mirando: la luz cae en cuadrados del mismo tamano que los dibujos.
vec3 cuadra(vec3 P, vec3 N, float lejos) {
    float k = smoothstep(18.0, 30.0, lejos); if (k >= 1.0 || !deBloque(N)) return P; vec3 W = P + CAMARA, Q = (floor((W - N * .03) * 16.0) + .5) / 16.0; Q = mix(Q, W, abs(N)); return mix(Q, W, k) - CAMARA;
}
// R lo mas alto, G el piso sin copas, B el suelo parejo de alrededor, A donde empieza la copa (-1000 si la columna es maciza, -2000 si es agua).
vec4 columna(vec3 W) { return texelFetch(Mapa, ivec2(floor(W.xz)) & 127, 0); }
float enMapa(vec3 P) { return HAY_MAPA * (1.0 - smoothstep(46.0, 58.0, max(abs(P.x), abs(P.z)))); }
// Cuan bajo tierra esta un punto: pocos bloques bajo un techo no es una cueva.
float hondura(vec3 P, vec3 N) { float e = enMapa(P); if (e <= 0.0) return HAY_MAPA > 0.0 ? 0.0 : HONDO_YO; vec3 W = P + CAMARA; float g = textureLod(Mapa, W.xz / 128.0, 0.0).b; return smoothstep(3.0, 10.0, min(g, columna(W + N * .05).g) - W.y) * e; }
