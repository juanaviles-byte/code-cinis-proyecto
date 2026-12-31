#version 150
// Cada grano es un pixel pegado a su cara. Cuando se suelta, mira a la camara. Se mueve a saltos de medio pixel, como un dibujo de pocos bits.
in vec3 Position; in vec4 Color; in vec2 UV0; in ivec2 UV1; in ivec2 UV2; in vec3 Normal;
uniform sampler2D Sampler2; uniform mat4 ModelViewMat, ProjMat, Miembro;
uniform vec4 P0; // edad, cuanto vive, metal, fuerza de la luz
uniform vec4 P1; // k del viaje (-999: no viaja), dura, abre (-1: no), cae (-1: no)
uniform vec3 Base, Medio, Centro, Caliente; uniform vec4 Onda; uniform vec2 Luz; uniform vec4 Forma; // lado, pasada, dos caras, parte que falta
out vec4 tinta; out vec2 punto; out float suave;
void fuera() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); tinta = vec4(0.0); }
void main() {
    float rn = abs(UV0.x) - 1.0, sn = abs(UV0.y) - 1.0, e = floor(P0.x * 0.5) * 2.0; vec2 esq = sign(UV0); punto = esq; suave = Forma.y; if (sn < Forma.w || Forma.y > 0.5) { fuera(); return; }
    // El alfa dice cuanto sigue a su miembro; el resto se queda con el cuerpo.
    vec3 a = mix(Position, (Miembro * vec4(Position, 1.0)).xyz, Color.a), n = normalize(mix(Normal, mat3(Miembro) * Normal, Color.a)); float dc = distance(a, Centro), calor = 0.0, tam = 1.0; bool suelto = false;
    if (P1.x > -900.0) {
        float ini = rn * P1.y * 0.58, va = P1.y * 0.42, s = (P1.x - ini) / va; if (s <= 0.0) { fuera(); return; }
        if (s < 1.0) { suelto = true; float u = s * s * (3.0 - 2.0 * s), v = 1.0 - u, g = sin(u * 3.14159) * 0.11 + 0.02, an = sn * 6.283 + u * 5.0 + e * 0.05; a = Base * v * v + Medio * 2.0 * u * v + a * u * u + vec3(cos(an), 0.0, sin(an)) * g * (0.4 + 0.6 * rn) + vec3(0.0, sin(an * 1.3) * g * 0.5, 0.0); calor = 1.0;  }
        else calor = clamp(1.0 - (P1.x - ini - va) / 9.0, 0.0, 1.0);
    }
    if (P1.w >= 0.0) { float s = P1.w - rn * 9.0 - dc * 8.0; if (s > 0.0) { suelto = true; float an = sn * 6.283; a += vec3(cos(an) * s * 0.012, 0.0052 * s * s, sin(an) * s * 0.012); if (a.y > 1.49) { a.y = 1.49 - 0.02 * rn; tam = s > 16.0 + 12.0 * rn ? 0.0 : 1.0; } if (tam < 0.05) { fuera(); return; } } }
    if (P1.z >= 0.0) { float s = (P1.z - rn * 5.0) / 34.0; if (s > 0.0 && s < 1.0) { suelto = true; float d = sin(s * 3.14159) * (0.30 + 0.35 * sn), an = rn * 40.0; a += n * d + vec3(cos(an) * 0.4, -0.3 + 0.2 * s, sin(an) * 0.4) * d; calor = max(calor, 1.0 - s); } }
    if (suelto) a = floor(a * 64.0 + 0.5) / 64.0;
    float ola = sin(dc * 15.0 - e * 0.17); if (!suelto) a += n * 0.0156 * step(0.80, ola) * min(1.0, P0.y);
    vec3 ref = abs(n.y) > 0.7 ? vec3(0.0, 0.0, 1.0) : vec3(0.0, 1.0, 0.0), V = normalize(ref - n * dot(ref, n)), U = cross(n, V); if (Color.a > 0.99) { ref = abs(Normal.y) > 0.7 ? vec3(0.0, 0.0, 1.0) : vec3(0.0, 1.0, 0.0); V = normalize(ref - Normal * dot(ref, Normal)); U = normalize(mat3(Miembro) * cross(Normal, V)); V = normalize(mat3(Miembro) * V); }
    vec3 p = (ModelViewMat * vec4(a, 1.0)).xyz, m = normalize(mat3(ModelViewMat) * n), arr = normalize(mat3(ModelViewMat) * vec3(0.0, -1.0, 0.0)); float f = -dot(m, normalize(p)); float hondo = 1.0; if (Forma.z > 0.5) { if (f < 0.0) { f = -f; m = -m; hondo = 0.42; } } else if (!suelto && f < -0.12) { fuera(); return; }
    float esc = length(mat3(ModelViewMat) * vec3(0.0, 1.0, 0.0)) * length(Miembro[0].xyz) * Forma.x * tam, ar = dot(m, arr), h = step(0.93, ar * 0.55 + 0.42 + 0.10 * ola * P0.y);
    vec3 c = Color.rgb * (suelto ? 1.12 : 0.80 + 0.20 * floor(ar * 2.0 + 0.5) / 2.0 ) * hondo, propia = vec3(float(UV1.x), float(UV1.y), float(UV2.x)) / 255.0, halo = vec3(0.0); bool tiene = UV2.y > 0; float claro = 0.0, ha = 0.0, hr = 2.0;
    bool on = Onda.w > 0.5 && rn < 0.30 && abs(fract(dc * 1.1 - e * 0.018) - 0.5) < 0.035;
    if (calor > 0.0) { c = mix(c, mix(Caliente, vec3(1.0, 0.94, 0.75), rn * 0.6), calor); claro = step(0.3, calor); if (rn < 0.5) { ha = 0.55 * calor; halo = Caliente; } }
    else if (tiene) { float q = clamp(P0.w * (0.72 + 0.28 * sin(dc * 11.0 - e * 0.12)), 0.0, 1.3); c = mix(c, propia, min(1.0, 0.25 + q)); claro = 1.0; if (rn < 0.6) { ha = 0.42 * min(1.2, q); halo = propia; } }
    else if (on) { c = mix(c, Onda.rgb, 0.75); claro = 1.0; ha = 0.45; halo = Onda.rgb; }
    if (Forma.y > 0.5) { if (ha <= 0.0 || !suelto) { fuera(); return; } if (suelto) p += vec3(esq * esc * hr, 0.004); else { p = (ModelViewMat * vec4(a + n * 0.006 + (U * esq.x + V * esq.y) * Forma.x * length(Miembro[0].xyz) * hr, 1.0)).xyz; } tinta = vec4(halo * ha, 0.0); }
    else { if (suelto) p += vec3(esq * esc, 0.0); else p = (ModelViewMat * vec4(a + (U * esq.x + V * esq.y) * Forma.x * length(Miembro[0].xyz) * 1.03, 1.0)).xyz; vec3 l = claro > 0.5 ? vec3(1.0) : texelFetch(Sampler2, ivec2(Luz) / 16, 0).rgb; tinta = vec4(clamp(c, 0.0, 1.0) * l, 1.0); }
    gl_Position = ProjMat * vec4(p, 1.0);
}
