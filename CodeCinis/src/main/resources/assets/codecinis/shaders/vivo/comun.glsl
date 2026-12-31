// Lo que saben los dos programas de lo vivo. Java llena V una vez por cuadro, en este mismo orden (Tarjeta.java). Todo movimiento es una
// cuenta del tiempo y de una semilla: el procesador solo dice donde hay algo y que esta pasando.
uniform vec4 V[90];
#define VISTA   mat4(V[0], V[1], V[2], V[3])
#define BASE    V[4].xyz    // de la base de lo sembrado al ojo
#define TIEMPO  V[4].w      // segundos
#define NOCHE   V[5].x
#define LLUVIA  V[5].y
#define HUMEDO  V[5].z      // sube con la lluvia y tarda en irse
#define SOL     V[5].w      // cuanta luz da el cielo, de 0 a 1
#define VIENTO  V[6].xy     // bloques por segundo
#define LUNA    V[6].z      // cuanto alumbra la luna
#define LEJOS   V[6].w
#define IZQ     V[7].xyz
#define ABRIR   V[7].w      // cuanto invita la hora a abrirse
#define ARR     V[8].xyz
#define PIXEL   V[8].w      // 1, o medio con los dibujos HD
#define OLAS    int(V[9].x)
#define ZONAS   int(V[9].y)
#define PASOS   int(V[9].z)
#define CALMA   V[9].w
#define OLA_A(i) V[10 + (i) * 3]   // de donde sale y hace cuantos segundos
#define OLA_B(i) V[11 + (i) * 3]   // velocidad, alcance, fuerza, gesto + 16 * medio
#define OLA_C(i) V[12 + (i) * 3]   // color y semilla
#define ZONA_A(i) V[34 + (i) * 2]  // x, z, radio, altura
#define ZONA_B(i) V[35 + (i) * 2]  // como estaba, como esta, por donde va el cambio y cuanto pesa
#define PASO(i)  V[50 + (i)]       // donde y cuanto: mas abre, menos cierra
#define REGLA(r) V[58 + ((r) >> 2)][(r) & 3]
const vec3 LUMA = vec3(.30, .59, .11);
const float TAU = 6.2831853;

float azar(float n) { return fract(sin(n * 12.9898 + 4.1414) * 43758.5453); }
float azar(float a, float b) { return fract(sin(a * 127.1 + b * 311.7) * 43758.5453); }
float azar2(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float mancha(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(azar2(i), azar2(i + vec2(1, 0)), f.x), mix(azar2(i + vec2(0, 1)), azar2(i + vec2(1, 1)), f.x), f.y); }

// Cansado, corrupto, con vida de mas.   0 sano, 1 cansado, 2 corrupto, 3 cuidado, 4 dejado solo, 5 herido
vec3 pesa(float k) { return k < .5 ? vec3(0) : k < 1.5 ? vec3(1, 0, 0) : k < 2.5 ? vec3(0, 1, 0) : k < 3.5 ? vec3(0, 0, 1) : k < 4.5 ? vec3(.10, 0, .45) : vec3(.62, 0, 0); }
// Como esta un punto: x cansado, y corrupto, z con vida, w el borde por donde pasa el cambio. El borde es irregular y se ve.
vec4 estado(vec3 p) {
    vec4 e = vec4(0); if (ZONAS == 0) return e; float q = (mancha(p.xz * .22 + 40.0) - .5) * 2.0 + (mancha(p.xz * .9) - .5) * .6;
    for (int i = 0; i < ZONAS; i++) {
        vec4 A = ZONA_A(i), B = ZONA_B(i); float d = length(p.xz - A.xy) + q * min(4.0, A.z * .22); if (d > A.z || abs(p.y - A.w) > A.z + 12.0) continue; float ancho = min(3.0, A.z * .3), k = clamp((A.z - d) / ancho, 0.0, 1.0) * B.w, f = abs(B.z), nuevo = clamp((d - f) * .7 + .5, 0.0, 1.0); if (B.z < 0.0) nuevo = 1.0 - nuevo;
        e.xyz = max(e.xyz, mix(pesa(B.x), pesa(B.y), nuevo) * k); if (B.x != B.y && B.z > 0.0) e.w = max(e.w, exp(-(d - f) * (d - f) * .55) * k);
    }
    if (e.y > 0.0) e.x *= 1.0 - e.y; e.z *= (1.0 - e.x) * (1.0 - e.y); return e;
}
// La señal que esta pasando por aqui: su color y cuanto. "medios" son los que este punto sabe oir.
vec4 pasa(vec3 p, uint medios, out int gesto, out float edad) {
    vec4 r = vec4(0); gesto = 0; edad = 99.0;
    for (int i = 0; i < OLAS; i++) {
        vec4 A = OLA_A(i), B = OLA_B(i), C = OLA_C(i); int c = int(B.w); if ((medios >> uint(c >> 4) & 1u) == 0u) continue; float d = distance(p, A.xyz); if (d > B.y) continue; float a = A.w - d / B.x; if (a <= 0.0) continue;
        float k = B.z * (1.0 - .75 * d / B.y) * smoothstep(0.0, .35, a) * (1.0 - smoothstep(.7, 2.6, a)); if (k > r.a) { r = vec4(C.rgb, k); gesto = c & 15; edad = a; }
    }
    return r;
}
// Nada se pone frente a los ojos: lo que se acerca se achica y se aparta.
float cerca(inout vec3 p) { float d = length(p); if (d < 1.6 && d > .001) p += p / d * (1.6 - d) * .7; return smoothstep(1.3, 2.4, d); }
