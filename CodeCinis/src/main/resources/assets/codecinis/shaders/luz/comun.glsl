// Lo que saben todos los pasos. Java llena U una vez por cuadro, en este mismo orden (Mundo.java).
uniform vec4 U[67];
#define INVERSA   mat4(U[0], U[1], U[2], U[3])
#define DIRECTA   mat4(U[4], U[5], U[6], U[7])
#define CAMARA    U[8].xyz      // x y z del ojo; x y z van modulo 128, que es el lado del relieve
#define TIEMPO    U[8].w
#define PANTALLA  U[9]          // ancho, alto, 1/ancho, 1/alto
#define HAY_MAPA  U[10].x
#define HONDO_YO  U[10].y       // cuan bajo tierra esta el ojo
#define NADIE_VE  min(U[10].z, 1.0) // ceguera u oscuridad: la niebla propia se aparta
#define EN_AGUA   step(1.5, U[10].z)
#define ASTRO     U[11].xyz     // hacia el sol o la luna
#define SOMBRA    U[11].w
#define COLOR_ASTRO U[12].rgb
#define RAYOS     U[12].w
#define NIEBLA    U[13]         // color y espesor, a cielo abierto
#define BAJA      U[14]         // altura del suelo, grosor, espesor y cuanto pesa lo hondo
#define NIEBLA_H  U[15]         // color y espesor, bajo tierra
#define TONO(i)   U[16 + (i)]   // 0-2 a cielo abierto, 3-5 bajo tierra: sombra+saturacion, luz+contraste, exposicion+piso+borde+cuanto manda el dia sobre los focos
#define BRILLO    U[22]         // umbral, fuerza, cuanto cuenta el color, cuanto el cielo
#define ESTADO    U[23]         // humedad, brasa, deuda, calma
#define PRESENCIA U[24]         // arcano, tecnologico, corrupto, cuantos focos
#define FOCO(i)   U[25 + (i) * 2]
#define FCOLOR(i) U[26 + (i) * 2]
#define LUGAR(i)  U[57 + (i) * 2] // x, z, radio y altura de un lugar que no esta sano, desde el ojo
#define CUAL(i)   U[58 + (i) * 2] // como estaba, como esta, por donde va el cambio y cuanto pesa
#define NUBES     U[10].w       // desde esta altura lo que hay son nubes: cuentan como cielo
#define CIELO     U[65].rgb     // el color del cielo arriba, ahora
#define LLUEVE    U[65].w
#define DISCO     vec3(U[66].xy, 0.0) // donde se ve de verdad el sol o la luna; ASTRO va ladeado para que se lea la sombra
#define DE_NOCHE  U[66].z
#define BAJO      U[66].w       // 1 con el astro cerca del horizonte
const vec3 LUMA = vec3(.2126, .7152, .0722);

vec3 desde(vec2 q, float d) { vec4 p = INVERSA * vec4(vec3(q, d) * 2.0 - 1.0, 1.0); return p.xyz / p.w; }
float azar(vec3 p) { p = fract(p * vec3(.1031, .1030, .0973)); p += dot(p, p.yzx + 33.33); return fract((p.x + p.y) * p.z); }
float azar2(vec2 p) { vec3 q = fract(vec3(p.xyx) * .1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
// La trama ordenada de 4x4: reparte escalones sin que tiemblen.
float trama(ivec2 p) { int x = p.x & 3, y = p.y & 3, a = x ^ y; int v = ((a & 1) << 3) | ((y & 1) << 2) | (a & 2) | ((y & 2) >> 1); return (float(v) + .5) / 16.0; }
