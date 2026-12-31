#version 150
// Metal vivo, en pixeles. Todo nace del corazon: cada grano sabe a que distancia esta de el, y por ese camino llegan el metal, el color y el pulso.
in vec3 Position; in vec4 Color; in vec2 UV0; in ivec2 UV1; in ivec2 UV2; in vec3 Normal;
uniform sampler2D Sampler2; uniform mat4 ModelViewMat, ProjMat, Miembro;
uniform vec4 P0; // edad, hasta donde llego, eriza, fuerza de la luz
uniform vec4 P1; // hasta donde llego el color nuevo, holograma, repta, nada
uniform vec3 ColA, ColB; uniform vec4 Hueco; uniform vec2 Luz; uniform vec3 Forma; // lado, pasada, nada
out vec4 tinta; out vec2 punto; out float suave;
void fuera() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); tinta = vec4(0.0); }
void main() {
    float rn = abs(UV0.x) - 1.0, sn = abs(UV0.y) - 1.0, e = floor(P0.x * 0.5) * 2.0, d = Color.a * 2.0, vena = float(UV1.x) / 255.0, fib = float(UV1.y) / 255.0, pua = float(UV2.y) / 255.0; vec2 esq = sign(UV0); punto = esq; suave = Forma.y; bool luz = UV2.x > 0;
    // Las hebras se adelantan; el resto las rellena.
    float llega = d - 0.34 * pow(fib, 5.0) + 0.09 * rn, falta = P0.y - llega; if (falta < 0.0) { fuera(); return; }
    float borde = 1.0 - clamp(falta / 0.17, 0.0, 1.0), tam = 1.0; vec3 a = (Miembro * vec4(Position, 1.0)).xyz, n = normalize(mat3(Miembro) * Normal), t = normalize(cross(n, vec3(0.3, 0.9, 0.2)));
    float pul = sin(d * 17.0 - e * 0.20), man = sin(Position.x * 23.0 + e * 0.060) * sin(Position.y * 19.0 - e * 0.085 + d * 6.0) * sin(Position.z * 21.0 + e * 0.045);
    if (!luz) { a += n * floor(P1.z * (0.012 * step(0.55, pul) + 0.034 * step(0.42, man) + 0.05 * borde * (0.3 + sn)) * 64.0 + 0.5) / 64.0; a += n * P0.z * 0.36 * pua * (1.0 + 0.10 * sin(e * 1.3 + d * 30.0)); }
    if (pua > 0.0 && P0.z < 0.02) { fuera(); return; } float quema = borde;
    if (Hueco.w > 0.0) { vec3 h = a - Hueco.xyz; float r = length(h), ro = Hueco.w * (0.72 + 0.28 * sin(atan(h.y, h.x) * 5.0 + 1.0)); if (r < ro) { if (rn < 0.72) { fuera(); return; } a = Hueco.xyz + h / max(r, 0.001) * ro + n * 0.05 * sn; quema = 1.0; } else quema = max(quema, 1.0 - clamp((r - ro) / 0.05, 0.0, 1.0)); }
    vec3 ref = abs(Normal.y) > 0.7 ? vec3(0.0, 0.0, 1.0) : vec3(0.0, 1.0, 0.0), V = normalize(ref - Normal * dot(ref, Normal)), U = normalize(mat3(Miembro) * cross(Normal, V)); V = normalize(mat3(Miembro) * V); float la = Forma.x * length(Miembro[0].xyz);
    vec3 p = (ModelViewMat * vec4(a, 1.0)).xyz, m = normalize(mat3(ModelViewMat) * n), arr = normalize(mat3(ModelViewMat) * vec3(0.0, -1.0, 0.0)); float f = -dot(m, normalize(p)); if (f < -0.14 && P1.y < 0.5) { fuera(); return; }
    float esc = length(mat3(ModelViewMat) * vec3(0.0, 1.0, 0.0)) * Forma.x * tam, ar = dot(m, arr), h = max(0.0, (ar + f) * 0.60 + 0.16 * pul + 0.22 * man); h = step(0.90, ar * 0.5 + 0.40 + 0.12 * pul + 0.16 * man);
    float pasa = step(d + 0.06 * rn, P1.x), anillo = exp(-abs(d - P1.x) * 26.0) * step(0.01, P1.x) * step(P1.x, 1.9); vec3 acc = mix(ColA, ColB, pasa);
    float ola = floor(pow(0.5 + 0.5 * sin(d * 11.0 - e * 0.17), 2.0) * 4.0) / 4.0, q = P0.w * (0.40 + 0.75 * ola); vec3 c = Color.rgb * (0.86 + 0.22 * floor(ar * 2.0 + 0.5) / 2.0 - 0.08 * abs(Normal.x)) + 0.10 * h + acc * 0.05, halo = acc; float claro = 0.0, ha = 0.0;
    if (luz) { c = mix(acc, vec3(1.0), 0.30 + 0.25 * ola); claro = 1.0; if (rn < 0.7) ha = 0.42 * P0.w; }
    else if (vena > 0.3) { c = mix(c, acc * 1.05, clamp(vena * (0.25 + q), 0.0, 1.0)); claro = step(0.35, q); if (rn < 0.55) ha = 0.36 * q * vena; }
    float ca = max(quema, anillo); if (ca > 0.02) { c = mix(c, mix(acc, vec3(1.0), 0.35 + 0.3 * rn), clamp(ca * 1.2, 0.0, 1.0)); claro = max(claro, step(0.25, ca)); if (rn < 0.4) ha = max(ha, 0.5 * ca); }
    if (P0.z > 0.05 && pua > 0.62) { c = mix(c, acc, P0.z * (pua - 0.62) * 3.0); claro = 1.0; }
    if (P1.y > 0.5) { if (rn > 0.62 || f < 0.0) { fuera(); return; } float barre = exp(-abs(fract(Position.y * 0.55 + d * 0.2 - e * 0.012) - 0.5) * 22.0); c = acc * (0.35 + 0.35 * fib + 0.9 * barre + vena); claro = 1.0; ha = 0.10 + 0.4 * barre; tam *= 0.8; }
    if (Forma.y > 0.5) { if (ha <= 0.0) { fuera(); return; } p = (ModelViewMat * vec4(a + n * 0.006 + (U * esq.x + V * esq.y) * la * 2.0, 1.0)).xyz; tinta = vec4(halo * ha, 0.0); }
    else { p = (ModelViewMat * vec4(a + (U * esq.x + V * esq.y) * la * tam, 1.0)).xyz; vec3 l = claro > 0.5 ? vec3(1.0) : texelFetch(Sampler2, ivec2(Luz) / 16, 0).rgb; tinta = vec4(clamp(c, 0.0, 1.0) * l, 1.0); }
    gl_Position = ProjMat * vec4(p, 1.0);
}
