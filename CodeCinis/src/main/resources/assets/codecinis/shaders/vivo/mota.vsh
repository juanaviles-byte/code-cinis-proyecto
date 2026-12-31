// Una mota: un pixel suelto. Sale de algo, le pasa algo y termina en algo.
in vec3 Sitio; in vec4 Tinta; in uvec4 Dato; in uvec4 Mas; uniform sampler2D Claro; flat out vec4 tinta; flat out float halo; out vec2 punto;
void fuera() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); tinta = vec4(0); }
vec2 rumbo(float a) { return vec2(cos(a), sin(a)); }
void main() {
    int modo = int(Dato.y & 31u), regla = int(Dato.y >> 5u & 127u), her = int(Dato.y >> 12u), esq = gl_VertexID & 3; float s = float(Dato.x) / 65536.0, L = max(.1, float(Dato.z & 255u) * .1), lado = float(Dato.z >> 8u) / 128.0, cae = float(Dato.w & 255u) / 8.0, anda = float(Dato.w >> 8u) / 16.0;
    vec3 A = Sitio, ojo = A + BASE; float lejos = length(ojo); if (lejos > LEJOS || REGLA(regla) <= 0.0 && Mas.z == 0u) { fuera(); return; }
    vec4 e = estado(A); float n = 0.0, u, h, dens, gan = 0.0; int gesto = -1; vec3 desde = vec3(0), pinta = vec3(1);
    if (Mas.z == 0u) {
        float ph = TIEMPO / L + s * 37.0; if (modo == 3) ph = s * 37.0; n = floor(ph); u = fract(ph); h = azar(s * 971.0 + float(her == 0 ? 0 : 0), mod(n, 1024.0));
        dens = REGLA(regla) * (1.0 - .62 * e.x) * (1.0 + .7 * e.z) + e.w * .5; dens *= mix(1.0, .32, smoothstep(14.0, LEJOS, lejos));
        // Se juntan en claros que cambian de lugar despacio: hay donde mirar, y donde descansar la vista.
        if (modo == 3 || modo == 10 || modo == 9) dens *= .25 + 1.5 * smoothstep(.34, .66, mancha(A.xz * .085 + vec2(TIEMPO * .006, 7.0)));
    } else {
        // Solo nace si pasa una señal que sabe oir. La mas reciente manda.
        float mejor = 99.0; h = 1.0; dens = 0.0; u = 2.0;
        for (int i = 0; i < OLAS; i++) { vec4 O = OLA_A(i), B = OLA_B(i), C = OLA_C(i); int c = int(B.w); if ((Mas.y >> uint(c >> 4) & 1u) == 0u) continue; float d = distance(A, O.xyz); if (d > B.y) continue; float a = O.w - d / B.x - azar(s * 53.0, C.w) * (modo == 18 ? .10 : .7); if (a <= 0.0 || a >= L || a >= mejor) continue; mejor = a; u = a / L; n = C.w; gesto = c & 15; desde = O.xyz; pinta = C.rgb; h = azar(s * 971.0, C.w); dens = min(1.0, REGLA(regla)) * B.z * (1.15 - .85 * d / B.y); gan = B.z; }
        dens *= 1.0 - .7 * e.x; if (u > 1.0) { fuera(); return; }
    }
    float vive = clamp((dens - h) * 9.0, 0.0, 1.0); if (vive <= 0.0) { fuera(); return; }
    float r1 = azar(s * 311.0, mod(n, 512.0) + 1.0), r2 = azar(s * 173.0, mod(n, 512.0) + 2.0), r3 = azar(s * 97.0, mod(n, 512.0) + 3.0), t = u * L, ang = r1 * TAU, suelo = floor(A.y + .001) + .035 - A.y, tam = smoothstep(0.0, .10, u) * (1.0 - smoothstep(.82, 1.0, u)), brilla = Tinta.a, oscuro = max(1.0 - SOL, 1.0 - float(Mas.x >> 4u) / 15.0); vec3 p = vec3(0), c = Tinta.rgb; bool plana = false, larga = false; vec2 v = VIENTO;
    switch (modo) {
        case 1: { // espora: sube girando, se frena y se la lleva el aire. Cansada, da un salto y cae; corrupta, baja y se arrastra.
            float k = 1.0 - pow(1.0 - u, 1.7); vec3 sana = vec3(0, cae * k, 0); sana.xz = rumbo(ang) * anda * (.18 + .5 * k) + rumbo(ang + t * (.55 + .4 * r2)) * anda * .30 * k + v * t * .42 * k;
            float salto = sin(min(u * 2.6, 1.0) * 2.6) * (.18 + .22 * r2); vec3 mal = vec3(rumbo(ang) * anda * .35 * min(1.0, u * 2.0), 0).xzy; mal.y = u < .38 ? salto : max(suelo, salto - (u - .38) * 3.2);
            float w = floor(max(0.0, u - .18) * 26.0) / 26.0; vec3 co = vec3(rumbo(ang + sin(w * 9.0 + s * 30.0) * .5) * (.15 + anda * 1.1 * w), 0).xzy; co.y = max(suelo, -u * 6.0 * A.y + 0.0); co.y = mix(0.0, suelo, smoothstep(0.0, .18, u));
            p = mix(mix(sana, mal, e.x), co, step(.5, e.y)); } break;
        case 2: { // hoja: cae meciendose y se queda un rato en el suelo
            float baja = .75 + .35 * r2, tf = cae / baja; p.xz = rumbo(ang) * .4; float q = min(t, tf); p.y = -baja * q; p.xz += rumbo(ang + 1.0) * sin(q * 1.9 + r3 * 6.0) * anda * .35 + v * q * .35; if (t < tf) c *= .92 + .22 * sin(t * 2.4 + r3 * 6.0); if (t >= tf) { plana = true; p.y = -cae + .02; } } break;
        case 3: { // vaga: luciernagas, polillas. No parpadea: se enciende y se apaga despacio
            float w = .30 + .25 * s; p = vec3(sin(TIEMPO * w + s * 50.0) + .5 * sin(TIEMPO * w * 1.7 + s * 91.0), .45 * sin(TIEMPO * w * 1.3 + s * 23.0), cos(TIEMPO * w * .9 + s * 70.0) + .5 * cos(TIEMPO * w * 1.9 + s * 13.0)) * anda * .5; p.y += cae; float q = smoothstep(-.25, .55, sin(TIEMPO * (.75 + .5 * s) + s * 80.0)); tam = brilla > .5 ? q : 1.0; } break;
        case 4: { // corre pegado al suelo, por rachas
            vec2 d = normalize(v + vec2(.001, .0007)); float g = .5 + .5 * sin(dot(A.xz, d) * .13 - TIEMPO * .5 + sin(TIEMPO * .13) * 3.0); vive *= smoothstep(.46, .78, g * .7 + .5 * mancha(A.xz * .22 - d * TIEMPO * .5)); p.xz = d * anda * (u - .5) * (1.0 + .6 * r2) + vec2(-d.y, d.x) * ((r3 - .5) * .9 + sin(u * 5.0 + s * 20.0) * .22); p.y = .03 + abs(sin(u * (6.0 + 5.0 * r2) + s * 9.0)) * cae * .5; larga = true; } break;
        case 5: { // gota: se junta, cae y salta en tres
            float cuelga = .5 + .2 * r2, a = (u - cuelga) * L, tf = sqrt(cae / 6.0); p.xz = (vec2(r1, r3) - .5) * .5; if (her == 0) { if (a < 0.0) { p.y = -.03; tam = min(1.0, u / cuelga * 1.2); } else if (a < tf) { p.y = -6.0 * a * a; tam = 1.0; } else { fuera(); return; } }
            else { a -= tf; if (a < 0.0 || a > .42) { fuera(); return; } p.xz += rumbo(float(her) * 2.1 + ang) * a * .8; p.y = -cae + .02 + max(0.0, 1.9 * a - 5.5 * a * a); tam = .75; } } break;
        case 6: { // destello: una cruz de pixeles que crece y se va, quieta
            float a = u / .30; if (a > 1.0) { fuera(); return; } float q = sin(a * 3.14159); if (her > 0) { if (q < .62) { fuera(); return; } } tam = her == 0 ? step(.2, q) : 1.0; brilla *= float(max(Mas.x & 15u, uint(float(Mas.x >> 4u) * SOL))) / 15.0 + .15; brilla = min(1.0, brilla); c = mix(c, vec3(1), her == 0 ? .5 * q : 0.0); } break;
        case 7: { // chispa: salta, cae y rebota una vez
            vec2 d = rumbo(ang) * anda * (.4 + .6 * r2); float vy = cae * (.7 + .5 * r3), y = vy * t - 4.6 * t * t, piso = -.02; float tt = vy / 4.6; if (t > tt) { float b = t - tt; y = max(0.0, vy * .35 * b - 4.6 * b * b); d *= (tt + b * .3) / max(t, .01); } p = vec3(d.x * t, max(piso, y), d.y * t); c = mix(c, c * vec3(.7, .34, .2), smoothstep(.35, .9, u)); } break;
        case 8: { p.y = cae * u; p.xz = rumbo(t * 3.0 + s * 30.0) * .06 + rumbo(ang) * anda * .3; tam = .6 + .4 * u; } break; // burbuja
        case 9: { p.xz = rumbo(ang) * anda * (.3 + .4 * u) + v * t * .3; p.y = cae * u * (.6 + .4 * r2); tam = sin(u * 3.14159); lado *= .7 + .9 * u; } break; // vaho
        case 10: { // vilano: primero se le ve prendido a su flor, despues se suelta y se lo lleva el viento, bajo
            float suelta = .16 + .10 * r3, q = smoothstep(suelta, suelta + .35, u); t = max(0.0, t - suelta * L); p.y = cae * q * (.5 + .5 * r2) + sin(t * .7 + s * 40.0) * .14 * q; p.xz = v * t * .7 + rumbo(t * .5 + s * 60.0) * anda * .25 * q; } break; // vilano: se lo lleva el viento
        case 11: { float w = floor(u * L * 3.0) / (L * 3.0); p.xz = rumbo(ang + sin(w * 11.0 + s * 40.0) * .6) * anda * w; p.y = .025; plana = true; } break; // se arrastra a tirones
        case 12: { p.y = cae * pow(u, .85); p.xz = rumbo(ang + t * (1.1 + r2)) * anda * (.15 + .35 * u) + v * t * .35; c = mix(c, c * vec3(.62, .26, .16), smoothstep(.45, .95, u)); } break; // ascua
        case 13: { float q = 1.0 - exp(-2.6 * u); p.xz = rumbo(ang) * anda * q * (.5 + .5 * r2) + v * t * .15; p.y = cae * 3.2 * u * (1.0 - u) * (.4 + .6 * r3); tam = 1.0 - u * .55; } break; // bruma de agua que golpea
        case 14: { p.xz = (vec2(r1, r3) - .5) * .9 + rumbo(t * .6 + s * 50.0) * anda * .15 + v * t * .12; p.y = -cae * u * (.55 + .45 * u); } break; // polvo que baja
        case 15: { float a = float(her) * TAU / 8.0; p.xz = (vec2(r1, r3) - .5) * .5 + rumbo(a) * anda * u; plana = true; tam = 1.0 - smoothstep(.6, 1.0, u); } break; // anillo en el agua
        case 16: { float w = TIEMPO * (.5 + .4 * s) + s * 40.0; p.xz = rumbo(w) * anda * (.7 + .3 * sin(w * 1.7)); p.y = cae + sin(w * 2.3) * .22; tam = 1.0; } break; // ronda una luz
        case 17: { p.y = cae * u; p.xz = rumbo(ang + u * 9.0) * anda * (1.0 - .5 * u); } break; // columna que sube en espiral
        case 18: { plana = her == 0 && Mas.w == 9u; p.y = .004; tam = smoothstep(0.0, .18, u) * (1.0 - smoothstep(.30, 1.0, u)); if (tam < .1) { fuera(); return; } tam = .55 + .45 * tam; c = mix(c, c * vec3(.55, .22, .10), smoothstep(.35, 1.0, u)); } break; // la onda misma: la piedra se enciende donde pasa
        default: break;
    }
    if (gesto >= 0 && modo != 18) { // cada magia mueve la misma materia a su manera
        vec3 hacia = desde - A; hacia.y += .8; float dl = max(length(hacia), .01); vec3 d = hacia / dl; vec2 lat = vec2(-d.z, d.x);
        if (gesto == 0) p.y += .35 * u; else if (gesto == 1) { p = vec3(p.x * .4, -max(cae, .3) * u * u, p.z * .4); p.xz += (vec2(r2, r3) - .5) * .7; } else if (gesto == 2) p = p * .35 + d * min(dl, 2.6 * gan) * u * u; else if (gesto == 3) p = p * .5 - vec3(d.x, -.15, d.z) * (1.0 - exp(-3.0 * u)) * 1.9 * gan;
        else if (gesto == 4) { float w = ang + u * 7.0; p = vec3(cos(w) * (.2 + .6 * u), .2 + 1.5 * u, sin(w) * (.2 + .6 * u)); } else if (gesto == 5) p.y = mix(p.y, suelo, smoothstep(.1, .6, u)); else if (gesto == 6) { p = p / max(u, .05) * .16; p.y = .25 + .8 * r2; } else if (gesto == 8) p.xz += lat * (u - .5) * 2.4;
        c = mix(c, pinta, (Mas.y & 32u) != 0u && modo != 5 ? .72 : .5); brilla = max(brilla, .75 * gan);
    }
    // El lugar se nota en cada una: gris y sin luz si esta cansado; casi negra, con pocas moradas, si esta corrupto; clara en el borde que sana.
    float gris = dot(c, LUMA); c = mix(c, vec3(gris * .72 + .10), .86 * e.x); brilla *= 1.0 - .92 * e.x; if (e.y > .0 && modo != 1) { p.y -= (p.y - suelo) * .55 * e.y * step(0.0, p.y); }
    if (e.y > .3) { bool alma = azar(s * 57.0) < .34; c = alma ? vec3(.56, .30, .92) : vec3(.10, .065, .14); brilla = alma ? .85 : 0.0; } if (e.w > .05) { c = mix(c, vec3(.93, 1.0, .62), .75 * e.w * (1.0 - e.y)); brilla = max(brilla, e.w); }
    vec3 q = ojo + p; tam *= vive * cerca(q); tam *= 1.0 - smoothstep(LEJOS * .82, LEJOS, lejos); if (tam < .04) { fuera(); return; }
    halo = 0.0; if (modo != 6 && modo != 9 && !plana && lejos < 26.0) halo = smoothstep(.55, .85, brilla * oscuro) * (1.0 - smoothstep(18.0, 26.0, lejos)); if (halo < .05) halo = 0.0; if (modo == 10 && lejos < 20.0) halo = 1.0;
    if (modo != 3 && modo != 18 && Tinta.a < .5) lado *= clamp(lejos / 5.0, .4, 1.0); lado *= .5 * tam * (1.0 + max(0.0, lejos - 10.0) * .018); vec2 k = vec2(esq == 0 || esq == 1 ? -1.0 : 1.0, esq == 0 || esq == 3 ? -1.0 : 1.0) * lado; punto = sign(k) * (halo > 0.0 ? 1.5 : .5); if (halo > 0.0) k *= 3.0; if (larga) { vec2 d = normalize(VIENTO + vec2(.001, .0007)); q += vec3(d.x, 0.0, d.y) * k.x * (2.0 + 3.0 * r2) + ARR * k.y * .8; } else if (modo == 18 && Mas.w < 4u) q += Mas.w < 2u ? vec3(0.0, k.y, k.x) : vec3(k.x, k.y, 0.0); else q += plana ? vec3(k.x, .002 + s * .004, k.y) : IZQ * k.x + ARR * k.y;
    vec3 l = texture(Claro, (vec2(Mas.x & 15u, Mas.x >> 4u) * 16.0 + 8.0) / 256.0).rgb; brilla *= mix(.45, 1.0, oscuro); tinta = vec4(c * mix(l, vec3(1), brilla), 1.0); gl_Position = VISTA * vec4(q, 1.0);
}
