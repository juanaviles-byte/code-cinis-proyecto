// El paso final, a pantalla completa. Sale en un lienzo aparte: nunca se lee y se escribe el mismo.
in vec2 uv; out vec4 sale; uniform sampler2D Color; uniform sampler2D Brillo;
// Manchas de cuadritos: olas, nubes y charcos.
float mancha(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(azar2(i), azar2(i + vec2(1, 0)), f.x), mix(azar2(i + vec2(0, 1)), azar2(i + vec2(1, 1)), f.x), f.y); }
#ifdef MAXIMO
uniform sampler2D Sombra; uniform sampler2D Rayos;

// Lo de media resolucion se toma del vecino que esta a la misma distancia: sin halos en los bordes.
vec2 sombra(ivec2 p, float yo) {
    ivec2 b = (p - 1) / 2, m = ivec2(PANTALLA.xy) / 2 - 1; vec2 f = fract((vec2(p) - .5) * .5), t = vec2(0); float s = 1e-4;
    for (int i = 0; i < 4; i++) { ivec2 o = ivec2(i & 1, i >> 1), q = clamp(b + o, ivec2(0), m); float z = length(punto(q * 2)); vec2 g = mix(1.0 - f, f, vec2(o)); float w = (g.x * g.y + .02) / (.001 + abs(z - yo) / yo * 40.0); t += texelFetch(Sombra, q, 0).rg * w; s += w; }
    return t / s;
}
vec3 refleja(vec3 S, vec3 R, vec3 cielo) {
    mat4 D = DIRECTA; float a = .35, t = .3;
    for (int i = 0; i < 12; i++) { vec3 q = S + R * t; vec4 h = D * vec4(q, 1.0); if (h.w <= .05) break; vec2 s = h.xy / h.w * .5 + .5; if (s.x <= .001 || s.y <= .001 || s.x >= .999 || s.y >= .999) break; float d = textureLod(Hondo, s, 0.0).r; if (d < 1.0) { float ve = length(desde(s, d)), yo = length(q); if (yo > ve && yo - ve < a * 1.6 + .3) { vec3 c = textureLod(Color, s, 0.0).rgb; vec2 b = smoothstep(vec2(0), vec2(.1), s) * smoothstep(vec2(0), vec2(.1), 1.0 - s); return mix(cielo, c * c, b.x * b.y); } } t += a; a *= 1.45; }
    return cielo;
}
#endif
// El cielo hacia un lado: claro abajo, su color arriba, y encendido alrededor del astro. Con lluvia todo eso se apaga.
vec3 aire(vec3 R, float duro) {
    float g = max(dot(R, DISCO), 0.0), k = 1.0 - LLUEVE; vec3 c = mix(NIEBLA.rgb * 1.05, CIELO, smoothstep(-.02, .45, R.y)); float g4 = g * g; g4 *= g4;
    return c + COLOR_ASTRO * k * mix(1.0, .10, DE_NOCHE) * (g4 * g4 * .10 + g4 * .08 * BAJO * exp(-abs(R.y) * 4.0) + pow(g, 64.0) * .20 * duro);
}
// Las olas: dos capas que se cruzan, en pixeles del mundo. Devuelve hacia donde mira el agua ahi.
vec3 ola(vec2 w, float fuerza) { float t = TIEMPO * (1.0 - ESTADO.w * .8); vec2 a = w * .55 + vec2(t * .30, t * .12), b = w * 1.6 - vec2(t * .22, t * .38); float e = .35; vec2 d = vec2(mancha(a + vec2(e, 0)) - mancha(a - vec2(e, 0)), mancha(a + vec2(0, e)) - mancha(a - vec2(0, e))) + .6 * vec2(mancha(b + vec2(e, 0)) - mancha(b - vec2(e, 0)), mancha(b + vec2(0, e)) - mancha(b - vec2(0, e))); return normalize(vec3(-d.x * fuerza, 1.0, -d.y * fuerza)); }
// Como esta el lugar de este punto: cansado, corrupto, con vida, y el borde por donde pasa el cambio. Es la misma cuenta de shaders/vivo.
vec3 pesa(float k) { return k < .5 ? vec3(0) : k < 1.5 ? vec3(1, 0, 0) : k < 2.5 ? vec3(0, 1, 0) : k < 3.5 ? vec3(0, 0, 1) : k < 4.5 ? vec3(.10, 0, .45) : vec3(.62, 0, 0); }
float ola2(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(azar2(i), azar2(i + vec2(1, 0)), f.x), mix(azar2(i + vec2(0, 1)), azar2(i + vec2(1, 1)), f.x), f.y); }
vec4 estado(vec3 P) {
    vec4 e = vec4(0); if (LUGAR(0).z <= 0.0) return e; vec2 w = P.xz + CAMARA.xz; float q = (ola2(w * .22) - .5) * 2.0 + (ola2(w * .9) - .5) * .8;
    for (int i = 0; i < 4; i++) { vec4 A = LUGAR(i), B = CUAL(i); if (A.z <= 0.0) break; float d = length(P.xz - A.xy) + q * min(4.0, A.z * .22); if (d > A.z || abs(P.y - A.w) > A.z + 12.0) continue; float k = clamp((A.z - d) / min(4.0, A.z * .4), 0.0, 1.0) * B.w, f = abs(B.z), n = clamp((d - f) * .6 + .5, 0.0, 1.0); if (B.z < 0.0) n = 1.0 - n; e.xyz = max(e.xyz, mix(pesa(B.x), pesa(B.y), n) * k); if (B.x != B.y && B.z > 0.0) e.w = max(e.w, exp(-(d - f) * (d - f) * .5) * k); }
    e.x *= 1.0 - e.y; e.z *= (1.0 - e.x) * (1.0 - e.y); return e;
}
// Cuanta niebla baja hay entre el ojo y el punto. Cuenta exacta: no hace falta caminar el aire.
float junta(float y, float base, float grueso) { return y < base ? y - base : grueso * (1.0 - exp(-(y - base) / grueso)); }

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy); vec3 c0 = texelFetch(Color, p, 0).rgb; float d = texelFetch(Hondo, p, 0).r; vec3 P = desde(uv, d); bool cielo = d >= 1.0 || P.y + CAMARA.y > NUBES; float lejos = length(P); vec3 V = P / lejos, N = vec3(0, 1, 0), S = P;
    vec3 c = c0 * c0; float hondo = 0.0, tr = trama(p); vec3 grano = vec3(0);
    if (!cielo) { N = cara(p, P); S = cuadra(P, N, lejos); hondo = hondura(S, N); grano = floor((S + CAMARA) * 16.0); } else hondo = HAY_MAPA > 0.0 ? 0.0 : HONDO_YO;
    vec3 nieblaC = mix(NIEBLA.rgb, NIEBLA_H.rgb, hondo); float haciaAstro = max(dot(V, ASTRO), 0.0); haciaAstro *= haciaAstro; haciaAstro *= haciaAstro; nieblaC += COLOR_ASTRO * haciaAstro * .35 * (1.0 - hondo) * SOMBRA;

#ifdef MAXIMO
    float mojado = 0.0;
    if (!cielo) {
        vec2 s = sombra(p, lejos); vec3 W = S + CAMARA; float e = enMapa(S), aire = 1.0 - hondo;
        // Rincones: mas fuertes donde no hay sol, y nunca a negro.
        c *= mix(vec3(.34, .36, .42), vec3(1), s.r);
        // Sol y luna: lo que alumbran entibia, lo que tapan se enfria.
        float da = deBloque(N) ? smoothstep(-.02, .16, dot(N, ASTRO)) : 1.0, luz = s.g * da; vec3 sombraC = mix(vec3(.50, .58, .74), vec3(.62, .66, .74), step(.5, ESTADO.x));
        c *= mix(vec3(1), mix(sombraC, vec3(1) + COLOR_ASTRO * .30, luz), SOMBRA * aire * e);
        if (ESTADO.x > .01 && e > 0.0) { // Solo se moja lo que ve el cielo y mira hacia arriba.
            vec4 m = columna(W); float alto = m.a < -900.0 ? m.r : m.g; mojado = m.a < -1500.0 ? 0.0 : ESTADO.x * e * smoothstep(-1.1, -.9, W.y - alto) * (deBloque(N) ? step(.5, N.y) : .35) * (m.a > -900.0 ? .45 : 1.0);
            float q = mancha(W.xz * .55) * .65 + mancha(W.xz * 1.9 + 7.0) * .35, charco = deBloque(N) && m.a > -1500.0 ? step(.70 - .14 * ESTADO.x, q) * step(.05, mojado) * step(c0.g, max(c0.r, c0.b) * 1.08) : 0.0; // En el pasto no se hacen charcos.
            c *= mix(vec3(1), vec3(.52, .55, .62), mojado * (.65 + .35 * charco));
            if (m.a > -1500.0 && lejos < 40.0 && mojado > .05) { float f = pow(1.0 - max(dot(-V, N), 0.0), 3.0); vec3 R = reflect(V, N); float k = mojado * mix(.015, .60, charco) * (.12 + .88 * f) * (1.0 - smoothstep(28.0, 40.0, lejos)); if (k > .01) c = mix(c, refleja(S + N * .02, R, NIEBLA.rgb * .6), k); }
        }
    }
#endif
    // El agua a cielo abierto devuelve el cielo que tiene encima; de cerca se ve el fondo, de lejos manda el reflejo.
    if (!cielo && N.y > .9 && EN_AGUA < .5 && HAY_MAPA > 0.0) {
        vec3 W = S + CAMARA; float e = enMapa(S); vec4 m = columna(W);
        if (e > 0.0 && m.a < -1500.0 && abs(W.y - m.r) < .3) {
            vec2 z = (floor(W.xz * 8.0) + .5) / 8.0; float cerca = 1.0 - smoothstep(14.0, 50.0, lejos); vec3 M = ola(z, mix(.10, .30, cerca) * (1.0 + LLUEVE * .8)), R = reflect(V, M); R.y = abs(R.y) + .01; R = normalize(R);
            float f = pow(1.0 - clamp(dot(-V, M), 0.0, 1.0), 4.0); vec3 arriba = aire(R, 0.0);
#ifdef MAXIMO
            arriba = refleja(S + vec3(0, .03, 0), R, arriba);
#endif
            c *= .86 + .28 * mancha(z * .11 + TIEMPO * .015); c = mix(c, vec3(dot(c, LUMA)) * vec3(.75, .95, 1.15), .55 * DE_NOCHE) * (1.0 - .30 * DE_NOCHE); // de noche el agua es oscura, no azul
            // Mientras mas agua hay debajo, menos luz vuelve: primero se va lo rojo, despues lo verde. Nunca a negro.
            float hay = honda(z) / max(-V.y, .45), va = 1.0 - exp(-hay * .055); c = mix(c, mix(c * vec3(.35, .48, .58), CIELO * vec3(.09, .19, .25) + vec3(.001, .003, .006), .55), va * e);
            c = mix(c, arriba, (.07 + .68 * f) * e);
            // El brillo del sol o de la luna: granitos finos sobre el lomo de la ola, de varias fuerzas, que nacen y se van de a poco.
            vec2 z2 = (floor(W.xz * 16.0) + .5) / 16.0; float g = max(dot(reflect(V, ola(z2, .42)), DISCO), 0.0), t = TIEMPO * mix(2.2, .6, ESTADO.w) + azar2(floor(z2 * 16.0)) * 7.0, u = fract(t); u = u * u * (3.0 - 2.0 * u);
            float chispa = mix(azar(vec3(floor(z2 * 16.0), floor(t))), azar(vec3(floor(z2 * 16.0), floor(t) + 1.0)), u), b = pow(g, 28.0) * .16 + pow(g, 90.0) * smoothstep(.35, .95, chispa) * .62; b = floor(b * 10.0 + tr) / 10.0;
            c += COLOR_ASTRO * b * (1.0 - .45 * clamp(c, 0.0, 1.0)) * mix(.80, .24, DE_NOCHE) * (1.0 - LLUEVE) * step(.01, SOMBRA) * e;
            // Donde cae una gota.
            c += (CIELO + .02) * step(.985, azar(vec3(floor(W.xz * 8.0), floor(TIEMPO * 7.0) + 3.0))) * LLUEVE * .5 * cerca * e;
        }
    }
    // Bajo el agua la luz viene de arriba: lo que esta mas abajo recibe menos, y mirar hacia lo hondo es mirar a lo oscuro.
    if (EN_AGUA > .5 && HAY_MAPA > 0.0) { vec4 m = columna(CAMARA); if (m.a < -1500.0) { float y = CAMARA.y + (cielo ? V.y * 48.0 : V.y * min(lejos, 48.0)), b = max(m.r - y, 0.0); c *= mix(vec3(1), 1.9 * mix(vec3(.42, .60, .70), vec3(1), exp(-b * .045)), HAY_MAPA); /* el agua misma se ve: mas clara cerca de la luz */ c += (CIELO * vec3(.05, .15, .19) + vec3(.0004, .0014, .002)) * (1.0 - exp(-min(lejos, 48.0) * .045)) * exp(-b * .038) * (cielo ? .4 : 1.0) * HAY_MAPA; } }
    // Con la cabeza adentro: la luz de arriba baila en el fondo, y se pierde con la hondura.
    if (!cielo && EN_AGUA > .5 && HAY_MAPA > 0.0) {
        vec3 W = S + CAMARA; vec4 m = columna(W); if (m.a < -1500.0 && W.y < m.r + .1) { vec2 z = floor((W.xz + W.y * .35) * 16.0) / 16.0; float t = TIEMPO * .35 * (1.0 - ESTADO.w * .8), k = abs(mancha(z * .9 + t) - mancha(z * .9 - t + 9.0)), r = 1.0 - smoothstep(.0, .13, k); r = floor(r * 3.0 + .5) / 3.0; c *= 1.0 + r * (.35 + .65 * step(.5, N.y)) * .85 * SOMBRA * mix(1.0, .5, DE_NOCHE) * exp(-(m.r - W.y) * .10) * enMapa(S) * (1.0 - smoothstep(10.0, 28.0, lejos)); }
    }
    // Las nubes: la cara que mira al sol se entibia, la panza se enfria, y a contraluz se les enciende el borde.
    if (cielo && d < 1.0 && P.y + CAMARA.y > NUBES) {
        vec3 M = cara(p, P); vec2 w = floor((P.xz + CAMARA.xz) / 2.0); float g = max(dot(V, DISCO), 0.0), arriba = step(.5, M.y), abajo = step(.5, -M.y), l = clamp(dot(M, DISCO) * .5 + .5, 0.0, 1.0), k = 1.0 - LLUEVE; l = mix(l, .25, abajo); l = floor(l * 4.0 + tr) / 4.0; l *= .82 + .30 * mancha(w * .16 + TIEMPO * .01);
        c = mix(c, vec3(dot(c, LUMA)), .45 * (1.0 - BAJO)); c *= mix(mix(vec3(.98, 1.05, 1.18), vec3(.66, .70, .76), max(LLUEVE, DE_NOCHE)), vec3(1.28) + COLOR_ASTRO * .16 * k, l); c += COLOR_ASTRO * k * mix(1.0, .12, DE_NOCHE) * (pow(g, 10.0) * .30 + BAJO * g * g * .10 * (1.0 - arriba)); c = mix(c, aire(normalize(vec3(V.x, max(V.y, .02), V.z)), 0.0), smoothstep(90.0, 260.0, lejos) * .75);
    } else if (cielo && EN_AGUA < .5 && HAY_MAPA > 0.0) { // El cielo limpio: el resplandor alrededor del astro, en escalones con trama.
        float g = max(dot(V, DISCO), 0.0), k = (1.0 - LLUEVE) * step(-.05, V.y) * (1.0 - HONDO_YO), g2 = g * g, h = g2 * g2 * g2 * .11 + g2 * g2 * .09 * BAJO * exp(-abs(V.y) * 3.5) + pow(g, 48.0) * .16; h = floor(h * 40.0 + tr) / 40.0; c += COLOR_ASTRO * h * k * mix(1.0, .16, DE_NOCHE);
    }
    // Focos: la forja, el altar, la Brasa del libro, un conjuro. Escalones de un pixel, con trama, y nunca por la espalda de una cara.
    if (!cielo) {
        vec3 suma = vec3(0); float esc = azar(grano); int n = int(PRESENCIA.w + .5);
        for (int i = 0; i < n; i++) { vec4 f = FOCO(i); vec3 L = f.xyz - S; float q = dot(L, L) * f.w; if (q >= 1.0) continue; float a = 1.0 - q; a *= a; a = floor(a * 16.0 + esc) / 16.0; float g = deBloque(N) ? clamp(dot(N, L) / sqrt(dot(L, L) + .02) * 1.2 + .12, 0.0, 1.0) : .7; suma += FCOLOR(i).rgb * a * g; }
        float t = max(c.r, max(c.g, c.b)); suma *= (1.0 - .8 * mix(TONO(2).w, TONO(5).w, hondo)) / (1.0 + t * 3.0); c += c / (t + .014) * suma * .30 + suma * .010;
    }
    // El lugar: lo cansado se lava y se seca, lo corrupto se come el color y se hunde, lo que sana trae la luz por el borde.
    if (!cielo) { vec4 e = estado(S); if (e.x + e.y + e.z + e.w > .004) { float g = dot(c, LUMA), arriba = .55 + .45 * step(.5, N.y); c = mix(c, vec3(g) * vec3(1.10, 1.0, .82) + .004, .62 * e.x * arriba); c = mix(c, vec3(g) * vec3(.62, .46, .80) * .62, .70 * e.y); c *= 1.0 + e.z * vec3(.02, .10, 0.0); c += vec3(.80, .95, .42) * (g * .5 + .02) * .55 * e.w * (1.0 - e.y); } }
    // Niebla: la del aire, la que se junta en lo hondo y la del horizonte.
    float ve = 1.0 - NADIE_VE; float larga = cielo ? 0.0 : 1.0 - exp(-max(lejos - 6.0, 0.0) * mix(NIEBLA.w, NIEBLA_H.w, hondo)); if (cielo) larga = (1.0 - exp(-160.0 * NIEBLA.w)) * exp(-max(V.y, 0.0) * 9.0) * (1.0 - HONDO_YO);
    c = mix(c, nieblaC, clamp(larga, 0.0, .92) * ve);
#ifdef MAXIMO
    if (BAJA.z > 0.0) {
        float base = BAJA.x, hueco = 1.0, tramo = cielo ? 90.0 : lejos, y1 = CAMARA.y + V.y * tramo;
        if (!cielo && enMapa(S) > 0.0) { vec3 W = S + CAMARA; float suelo = textureLod(Mapa, W.xz / 128.0, 0.0).b; hueco = mix(1.0, clamp(1.0 + (suelo - W.y) * .22, .55, 1.9), enMapa(S) * BAJA.w); vec2 z = (floor((W.xz + vec2(TIEMPO * .25, 0)) * 4.0)) / 4.0; hueco *= .72 + .56 * mancha(z * .16); }
        float dy = y1 - CAMARA.y, a = abs(dy) < .01 ? (CAMARA.y < base ? 1.0 : exp(-(CAMARA.y - base) / BAJA.y)) : (junta(y1, base, BAJA.y) - junta(CAMARA.y, base, BAJA.y)) / dy; float m = 1.0 - exp(-max(a, 0.0) * max(tramo - 2.0, 0.0) * BAJA.z * hueco); m = mix(m, floor(m * 14.0 + tr) / 14.0, .5); c = mix(c, nieblaC * 1.12, clamp(m, 0.0, .80) * (1.0 - hondo) * ve);
    }
    if (RAYOS > 0.0) c += textureLod(Rayos, uv, 0.0).rgb * RAYOS * ve;
#endif
    c += textureLod(Brillo, uv, 0.0).rgb * BRILLO.y * (1.0 - .75 * clamp(c, 0.0, 1.0)); // Lo que ya brilla conserva su dibujo.

    // Color del lugar.
    c = sqrt(max(c, 0.0)); vec4 A = mix(TONO(0), TONO(3), hondo), B = mix(TONO(1), TONO(4), hondo), C = mix(TONO(2), TONO(5), hondo); vec2 o = (uv - .5) * vec2(1.0, .9); float borde = smoothstep(.10, .55, dot(o, o) * 2.0);
    float l = dot(c, LUMA), deuda = ESTADO.z; c = mix(vec3(l), c, A.w * (1.0 - deuda * (.30 + .45 * borde))); c *= mix(A.rgb, B.rgb, smoothstep(.04, .72, l)) * C.x;
    // Lo que se pasa de claro se aplana sin cambiar de color, y recien ahi se marca el contraste.
    float w = max(c.r, max(c.g, c.b)); if (w > .80) c *= (.80 + .20 * (1.0 - exp(-(w - .80) * 9.0))) / w; c = clamp(c, 0.0, 1.0); c = mix(c, c * c * (3.0 - 2.0 * c), B.w);
    c *= 1.0 - borde * (C.z + deuda * .22) * (cielo ? .45 : 1.0);
    // Oscuro no es ciego: lo que ya casi no se ve se levanta un poco, con el color de la sombra.
    float m = dot(c, LUMA); if (!cielo) { float falta = C.y * (1.0 - smoothstep(0.0, .24, m)); c = c * (1.0 + falta * 26.0) + A.rgb * falta * .35; }
    c = max(c, c0 * .55); sale = vec4(c + (tr - .5) / 255.0, 1.0);
}
