// El cubo de materia: 64 por lado, envuelto. Lo llena Materia.java; F la escribe Luces.java.
uniform sampler2D Materia; uniform sampler2D Clase; uniform sampler2D Onda; uniform vec4 F[42];
#define CAJA   F[0].xyz      // la esquina del cubo, desde el ojo
#define LISTO  F[0].w
#define FAROLES int(F[1].x + .5)
#define CUERPOS int(F[1].y + .5)
#define GRANO  F[1].z        // pixeles por lado de un dibujo
#define FAROL(i)  F[2 + (i) * 2]  // donde, y 1/radio^2
#define FTONO(i)  F[3 + (i) * 2]
#define BULTO(i)  F[18 + (i) * 2] // centro; 1 si es quien mira
#define MEDIDA(i) F[19 + (i) * 2]
ivec2 hoja(ivec3 c) { c &= 63; return ivec2((c.y & 7) * 64 + c.x, (c.y >> 3) * 64 + c.z); }
ivec3 celda(vec3 P) { return ivec3(floor(P + CAMARA)); }
float enCubo(vec3 P) { vec3 q = min(P - CAJA, CAJA + 64.0 - P); return LISTO * smoothstep(1.0, 6.0, min(q.x, min(q.y, q.z))); }
// Camina de un punto a otro, de bloque en bloque. Devuelve el color que llega: negro si algo lo tapa, tenido si paso por un vitral.
vec3 camina(vec3 A, vec3 B) {
    vec3 D = B - A; float l = length(D); if (l < .02) return vec3(1); D /= l; vec3 w = A + CAMARA; ivec3 c = ivec3(floor(w)), fin = celda(B), yo = c, s = ivec3(sign(D)); vec3 inv = 1.0 / max(abs(D), vec3(1e-4)), t = (vec3(s) * (floor(w) - w) + vec3(greaterThan(s, ivec3(0))) ) * inv, luz = vec3(1);
    for (int i = 0; i < 28; i++) {
        if (t.x < t.y && t.x < t.z) { if (t.x > l) break; c.x += s.x; t.x += inv.x; } else if (t.y < t.z) { if (t.y > l) break; c.y += s.y; t.y += inv.y; } else { if (t.z > l) break; c.z += s.z; t.z += inv.z; }
        if (c == fin) break; vec4 m = texelFetch(Materia, hoja(c), 0); if (m.a > .9) return vec3(0); if (m.a > .5) luz *= .50; else if (m.a > .3) { float x = max(m.r, max(m.g, m.b)); luz *= mix(vec3(1), m.rgb * m.rgb / max(x * x, .01), .92) * .92; } if (luz.r + luz.g + luz.b < .05) return vec3(0);
    }
    return luz;
}
// La gente y los animales tambien tapan. Cada uno es un huevo del alto y el ancho de su cuerpo.
float bultos(vec3 A, vec3 B) {
    float s = 1.0; for (int i = 0; i < CUERPOS; i++) { vec3 k = MEDIDA(i).xyx, o = (A - BULTO(i).xyz) * k, d = (B - A) * k; if (dot(o, o) < 1.35) continue; float t = clamp(-dot(o, d) / max(dot(d, d), 1e-4), 0.0, 1.0); vec3 q = o + d * t; if (t < .96) s *= smoothstep(.62, .98, dot(q, q)); } return s;
}
