// Los hongos, sus laminas y lo que queda marcado en el suelo. Respirar es crecer un poco y volver; abrirse es soltar la orilla.
in vec3 Sitio; in vec4 Tinta; in uvec4 Dato; in uvec4 Mas; uniform sampler2D Claro; uniform float Suelo;
out vec2 uv; flat out vec3 luz; flat out vec4 mal; flat out float alumbra; flat out vec3 tono; flat out float sombra; flat out vec4 ola; flat out float cubre;
// Una mata: el viento la recorre en rachas, se abre para quien pasa, se agacha si el lugar esta cansado y se aparta de lo corrupto.
void mata(vec2 cp, float s, float g) {
    float alto = g * 2.0; vec3 pie = vec3(floor(Sitio.xz - cp + .5) + cp, Sitio.y - float(Mas.w) / 100.0).xzy, q = Sitio - pie; vec4 e = estado(pie); int gesto; float edad; ola = pasa(pie, 50u, gesto, edad); mal = e; alumbra = 0.0; cubre = 1.0; sombra = 1.0; float cielo = float(Mas.x >> 4u) / 15.0;
    float w = length(VIENTO) * cielo; vec2 d = normalize(VIENTO + vec2(.001, .0007)), al = vec2(-d.y, d.x); float racha = smoothstep(.40, .85, mancha(vec2(dot(pie.xz, d) * .10 - TIEMPO * .42, dot(pie.xz, al) * .06))), t = TIEMPO * (1.3 + .4 * s) + s * 6.0 + pie.x * .3;
    vec2 cede = d * (.05 * w + (.16 + .30 * min(w, 1.6)) * racha * cielo) + vec2(sin(t), cos(t * .83)) * (.018 + .03 * w);
    for (int i = 0; i < PASOS; i++) { vec3 r = pie - PASO(i).xyz; cede += normalize(r.xz + .001) * .62 * exp(-dot(r, r) * .95) * smoothstep(0.0, .3, abs(PASO(i).w)); }
    for (int i = 0; i < ZONAS; i++) { vec4 A = ZONA_A(i); if (ZONA_B(i).y != 2.0) continue; vec2 r = pie.xz - A.xy; float l = length(r), hasta = ZONA_B(i).z < 0.0 ? min(A.z, -ZONA_B(i).z) : A.z; cede += r / max(l, .1) * .75 * smoothstep(hasta + 5.0, hasta - 1.0, l) * smoothstep(0.0, 2.0, l); }
    if (ola.a > 0.0) { vec3 o = vec3(0); float k = -1.0; for (int i = 0; i < OLAS; i++) if (OLA_C(i).rgb == ola.rgb) o = pie - OLA_A(i).xyz; cede += normalize(o.xz + .001) * ola.a * (gesto == 2 ? -.5 : .45); }
    vec2 suya = vec2(cos(s * 40.0), sin(s * 40.0)); cede += suya * .42 * e.x; float n = length(cede); if (n > .95) cede *= .95 / n; float h = alto; q.xz += cede * h * (.35 + .65 * min(h, 1.0)); q.y *= (1.0 - .34 * dot(cede, cede)) * (1.0 - .24 * e.x) * (1.0 + .10 * e.z);
    vec3 p = pie + q + BASE; float lejos = length(p); if (lejos > LEJOS * 2.2) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); return; } luz = texture(Claro, (vec2(Mas.x & 15u, Mas.x >> 4u) * 16.0 + 8.0) / 256.0).rgb; tono = Tinta.rgb * (1.0 + .34 * racha * cielo * min(h, 1.0) * min(1.0, .4 + w)); alumbra = racha * NOCHE * cielo * (1.0 - LLUVIA) * .30 * LUNA; /* la racha se ve pasar bajo la luna */ gl_Position = VISTA * vec4(p, 1.0);
}
void main() {
    uint parte = Mas.y & 15u; float s = float(Dato.w) / 65536.0, g = float(Mas.z) / 255.0; uv = Suelo > 1.5 ? vec2(Dato.xy) / 65535.0 : vec2(Dato.xy) / 128.0 / vec2(128.0, 256.0); vec3 A = Sitio, pie = parte <= 2u ? vec3(floor(Sitio.x + .0), floor(Sitio.y + .001), floor(Sitio.z)) : Sitio;
    vec2 cp = vec2(Dato.z >> 8u, Dato.z & 255u) / 128.0; if (parte <= 2u) { /* el pie: la esquina del bloque sale de restar el eje */ pie.xz = floor(Sitio.xz - cp + .5) + cp; }
    if (parte == 9u) { mata(cp, s, g); return; }
    float cielo = float(Mas.x >> 4u) / 15.0, oscuro = max(1.0 - SOL, 1.0 - cielo); vec4 e = estado(parte <= 2u ? pie : floor(Sitio + .001)); int gesto; float edad; ola = pasa(parte >= 4u ? A : pie, 3u, gesto, edad); mal = e; tono = Tinta.rgb; sombra = Tinta.a; cubre = 1.0;
    float ab = smoothstep(s * .45, s * .45 + .42, max(ABRIR, (1.0 - cielo) * .85)); ab *= 1.0 - .92 * smoothstep(.45 + .3 * s, .75 + .3 * s, LLUVIA) * step(.93, cielo); vec2 inclina = vec2(0);
    for (int i = 0; i < PASOS; i++) { vec4 P = PASO(i); vec3 d = pie - P.xyz; float q = exp(-dot(d, d) * (P.w < 0.0 ? .10 : .16)); ab += P.w * q; inclina += normalize(d.xz + .001) * -P.w * q * .55; }
    if (ola.a > 0.0) { if (gesto == 0 || gesto == 4 || gesto == 9) ab += ola.a * .8; else if (gesto == 1 || gesto == 7 || gesto == 5) ab -= ola.a; else if (gesto == 2 || gesto == 3) { vec3 d = vec3(0); for (int i = 0; i < 1; i++) d = pie - OLA_A(i).xyz; inclina += normalize(d.xz + .001) * ola.a * (gesto == 2 ? -.5 : .5); } }
    float respira = sin(TIEMPO * (.55 + .30 * s) + s * 40.0) * (1.0 - .8 * e.x) * (1.0 - .5 * CALMA); ab = clamp(ab, 0.0, 1.0); ab = mix(ab, .10, e.x); ab = mix(ab, .22 + .1 * respira, step(.3, e.y)); ab = clamp(ab + e.w * .5, 0.0, 1.0);
    alumbra = (.16 + .84 * oscuro) * (.10 + .90 * ab) * (1.0 + .05 * respira) + ola.a * .5; alumbra *= 1.0 - .96 * e.x;
    vec3 p = Sitio;
    if (parte <= 2u) {
        vec3 q = Sitio - pie; float copa = float(Mas.w) / 128.0, sube = q.y / max(copa, .01);
        if (parte > 0u) { float ancho = mix(.68, 1.14, ab) + .024 * respira; q.xz *= mix(mix(.86, 1.0, ab), ancho, g); q.y += (mix(-2.0, -.6, ab) * g * g + mix(.4, .8, ab) * (1.0 - g) + .3) / 16.0; }
        q.y *= 1.0 + .035 * respira; float cansa = e.x * (.55 + .45 * s); q.y *= 1.0 - .20 * cansa; vec2 cede = vec2(cos(s * 40.0), sin(s * 40.0)) * cansa * .55 + inclina + VIENTO * .010 * sin(TIEMPO * 1.1 + s * 20.0 + pie.x * .4) + vec2(cos(s * 71.0), sin(s * 71.0)) * step(.3, e.y) * .5; q.xz += cede * q.y * min(1.0, sube);
        if (e.y > .3) { float a = (s - .5) * 1.6 * sube; q.xz = mat2(cos(a), -sin(a), sin(a), cos(a)) * q.xz; } p = pie + q;
    } else if (parte == 3u) { p.y += g * .5 * (1.0 - mix(.42, 1.0, ab) - .05 * respira); p.xz += VIENTO * .02 * g * sin(TIEMPO * .9 + s * 9.0); alumbra *= .42 + .38 * s; }
    else { // Marcas: quietas. Cada una aparece solo si su lugar esta asi.
        float turno = azar(s * 91.0); p.y += .004 + s * .006; alumbra = oscuro;
        if (parte == 4u) { cubre = (.55 + .45 * oscuro) * (1.0 - e.x) * (1.0 - e.y); alumbra = .10 * oscuro + ola.a; } else if (parte == 5u) { cubre = ab * oscuro * .62 * (1.0 - e.x) * (1.0 - e.y) * smoothstep(0.0, .5, oscuro); alumbra = 1.0; }
        else if (parte == 6u) cubre = step(turno * .85 + .08, e.x) * min(1.0, e.x + .25); else if (parte == 7u) { cubre = step(turno * .8 + .1, e.y); alumbra = .42 + .30 * sin(TIEMPO * .8 - length(Sitio.xz) * .35); } else if (parte == 8u) { cubre = step(turno * .8 + .05, max(e.w * 1.4, e.z * .5)); alumbra = max(e.w, .35 * oscuro); }
        if (cubre < .02) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); return; }
    }
    luz = texture(Claro, (vec2(Mas.x & 15u, Mas.x >> 4u) * 16.0 + 8.0) / 256.0).rgb; vec3 q = p + BASE; float lejos = length(q); if (lejos > LEJOS * (parte == 3u ? 1.5 : 1.15)) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); return; } cubre *= 1.0 - smoothstep(LEJOS * .85, LEJOS, lejos) * step(4.0, float(parte)); gl_Position = VISTA * vec4(q, 1.0);
}
