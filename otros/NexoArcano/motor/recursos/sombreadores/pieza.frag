precision mediump float;
in highp vec3 vPos, vSombra;
in highp vec2 vUv;
in vec3 vNormal, vTangente, vMira, vLuz, vRumbo;
in vec4 vColor;
in float vFoco;
out vec4 sale;
#ifdef LLANO
uniform vec4 uBase;               // modo simple: el color medio del material, sin leer la textura por capas
#else
uniform mediump sampler2DArray uColores, uRelieves;
#endif
uniform highp sampler2DShadow uSombra;
uniform mediump sampler2D uTinta;
uniform highp float uCapa;
uniform float uMetal, uAspereza, uRelieve, uBrillo, uUmbral, uSol, uSuave;
uniform vec3 uSolDir, uSolColor, uAmbiente, uAmbienteAbajo, uGrieta;
uniform vec4 uTinte;             // color del cuero o del metal de cada clase, y cuánto manda
#ifdef PAGINA
uniform vec3 uPapel, uPapelAntes, uTintaColor, uBrasaA, uBrasaB;
uniform float uTintaLuz, uOnda, uLado; // la onda es el borde ardiente con que el libro cambia de clase
#endif
uniform highp vec4 uLinea;       // frontera entre luz y sombra: normal, distancia y fuerza
uniform float uLineaViva;
uniform highp vec4 uApoyos[6];   // x, z, medio ancho, medio fondo de lo que descansa en la tapa

const float PI = 3.14159265;

vec3 tono(vec3 c) { // curva de cine, cuida que la brasa no se vuelva blanca
    float m = max(c.r, max(c.g, c.b)), k = m / (1.0 + m * 0.62) * 1.12; // comprime por el canal más vivo: el naranja sigue naranja
    c *= k / max(m, 1e-4);
    return min(mix(c, vec3(dot(c, vec3(0.3, 0.55, 0.15))), smoothstep(6.0, 22.0, m) * 0.5), vec3(1.0));
}

vec4 tintaNitida(highp vec2 uv) { // letra pixelada con bordes suaves a cualquier tamaño e inclinación
    highp vec2 lado = vec2(textureSize(uTinta, 0)), p = uv * lado, c = floor(p + 0.5);
    highp vec2 w = max(fwidth(p) * 1.45, vec2(1e-3)); // el borde ocupa punto y medio: la letra inclinada no se ve en escalera
    p = c + clamp((p - c) / w, -0.5, 0.5);
    return texture(uTinta, p / lado);
}

float sombra() {
#ifdef CON_SOMBRA
    highp vec3 s = vSombra;
#ifdef SOMBRA_CUATRO
    // cuatro lecturas en cruz: la gráfica ya mezcla vecinos en cada una y el borde queda suave
    highp float a = uSuave / float(textureSize(uSombra, 0).x); highp vec2 e = vec2(1.0, 0.42) * a; s.z -= 0.00022 * uSuave;
    if (uSuave > 2.0) { // la hoja que pasa hace una sombra ancha: la cruz gira y se encoge distinto en cada punto, sin escalones
        highp float g = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))); e = vec2(1.0 - g, g) * a * (0.50 + 0.65 * fract(g * 7.0 + 0.37)); s.z -= 0.00035 * uSuave;
    }
    return (texture(uSombra, s + vec3(e, 0.0)) + texture(uSombra, s + vec3(-e.y, e.x, 0.0)) + texture(uSombra, s + vec3(-e, 0.0)) + texture(uSombra, s + vec3(e.y, -e.x, 0.0))) * 0.25;
#else
    if (uSuave < 0.5) return texture(uSombra, s);
    highp float paso = uSuave / float(textureSize(uSombra, 0).x), giro = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) * 6.2832;
    s.z -= 0.00022 * uSuave;
    highp vec2 e = vec2(cos(giro), sin(giro)) * paso, o = vec2(-e.y, e.x);
    float r = texture(uSombra, vec3(s.xy + e, s.z)) + texture(uSombra, vec3(s.xy - e * 0.93, s.z)) + texture(uSombra, vec3(s.xy + o * 0.86, s.z)) + texture(uSombra, vec3(s.xy - o * 0.79, s.z));
    if (r < 0.01 || r > 3.99) return r * 0.25; // las cuatro de afuera coinciden: no hay borde que suavizar
    e = (e + o) * 0.42; o = vec2(-e.y, e.x);
    r += texture(uSombra, vec3(s.xy + e, s.z)) + texture(uSombra, vec3(s.xy - e * 0.8, s.z)) + texture(uSombra, vec3(s.xy + o * 0.55, s.z)) + texture(uSombra, vec3(s.xy - o * 0.3, s.z));
    return r * 0.125;
#endif
#else
    return 1.0;
#endif
}

vec3 luz(vec3 n, vec3 v, vec3 l, vec3 color, vec3 difuso, vec3 f0, highp float a) {
    float nl = max(dot(n, l), 0.0);
    highp vec3 h = normalize(v + l);
    highp float nh = clamp(dot(n, h), 0.0, 1.0), lh = clamp(dot(l, h), 0.0, 1.0);
    highp float a2 = a * a, d = nh * nh * (a2 - 1.0) + 1.0;
    float espec = float(min(a2 / max(4.0 * PI * d * d * max(0.1, lh * lh) * (a + 0.5), 1e-5), 24.0));
    return color * nl * (difuso / PI + f0 * espec);
}

// Sin bucle a propósito: uno dentro de una condición, con uApoyos[i], lee fuera de la memoria en algunas gráficas y cierra la app
float cubre(highp vec4 a) { vec2 d = max(abs(vPos.xz - a.xy) - a.zw, 0.0); return 1.0 - 0.62 / (1.0 + dot(d, d) * 0.55 + (d.x + d.y) * 0.5); }

void main() {
#ifdef LLANO
    vec4 base = uBase;
#else
    vec4 base = texture(uColores, vec3(vUv, uCapa));
#endif
    vec3 albedo = base.rgb * mix(vColor.rgb, uTinte.rgb, uTinte.a);
    float asp = clamp(base.a * uAspereza, 0.06, 1.0), seco = 1.0;
    vec3 emite = vColor.rgb * vColor.a * vColor.a * uBrillo * 4.2;
    if (uCapa > 6.5 && uCapa < 7.5) { // solo brillan las grietas; el color de la roca se suma al carbón
        float grieta = max(base.r - base.b * 1.3, 0.0); albedo = mix(base.rgb * 0.9 + vColor.rgb, vec3(0.05), grieta); emite = uGrieta * grieta * vColor.a * vColor.a * uBrillo * 5.0;
    }
    float penumbra = 0.0, filo = 0.0;
    if (uLinea.w > 0.002) { // el borde avanza a cuadritos, como una grieta
        highp float lejos = dot(vPos.xz, uLinea.xy) - uLinea.z, larga = dot(vPos.xz, vec2(-uLinea.y, uLinea.x));
        if (abs(lejos) < 0.75) lejos += (fract(sin(floor(larga * 1.7) * 12.9898) * 43758.5453) - 0.5) * 0.42 + sin(larga * 0.55) * 0.38; // lejos del borde no hace falta
        penumbra = smoothstep(-0.03, 0.03, lejos) * uLinea.w; filo = (1.0 - smoothstep(0.05, 0.13, abs(lejos))) * uLinea.w;
    }
#ifdef PAGINA
    vec3 papel = uPapel, tintaColor = mix(uTintaColor, vec3(0.90, 0.84, 0.76), penumbra); float tintaLuz = mix(uTintaLuz, 0.40, penumbra), pasa = 0.0, frente = 0.0;
    if (uOnda > -0.5) {
        highp vec2 cu = floor(vUv * vec2(48.0, 64.0)); highp float az = fract(sin(dot(cu, vec2(12.9898, 78.233))) * 43758.5453), d = (uLado > 0.0 ? vUv.x : 1.0 - vUv.x) + (az - 0.5) * 0.09;
        pasa = step(d, uOnda); papel = mix(uPapelAntes, uPapel, pasa); frente = pasa * (1.0 - smoothstep(0.0, 0.10, uOnda - d));
    }
    papel = mix(papel, vec3(0.0085, 0.0070, 0.0180), penumbra); albedo *= papel;
    vec4 t = tintaNitida(vUv) * vec4(1.0 - pasa, 1.0, 1.0 - pasa, 1.0 - pasa);
    float ve = step(t.g, uUmbral), fresca = ve * smoothstep(uUmbral - 0.035, uUmbral, t.g) * step(uUmbral, 1.0) * step(0.004, t.g);
    float tinta = min(t.r * 1.06, 1.0); tinta = tinta * (1.45 - 0.45 * tinta) * ve;
    albedo = mix(albedo, tintaColor, tinta * (1.0 - t.b * 0.6));
    albedo = mix(albedo, albedo * vec3(0.035, 0.016, 0.010), min(t.a * 1.1, 1.0)); seco = (1.0 - 0.85 * max(tinta, t.a)) * mix(0.25, 1.0, smoothstep(0.02, 0.16, papel.g)); filo *= 1.0 - tinta; // el papel oscuro no espejea y el filo pasa por detrás de las letras
    float vivo = smoothstep(0.50, 0.92, t.b), halo = t.b * (1.0 - smoothstep(0.36, 0.55, t.b)) * (1.0 - t.a * 0.9);
    vec3 brasa = mix(uBrasaA, uBrasaB, vivo);
    emite = brasa * (smoothstep(0.30, 0.60, t.b) * (0.5 + 4.6 * vivo * vivo) + tinta * fresca * 2.6) + base.rgb * uGrieta * halo * 2.4 + tintaColor * (tinta * tintaLuz) + brasa * frente * 2.6 + mix(vec3(1.0), uGrieta, 0.25) * filo * uLineaViva;
#endif
#ifdef SOLO_LUZ
    sale = vec4(emite * 0.25, 1.0);
#else
    vec3 g = normalize(vNormal), n = g, v = normalize(vMira);
#ifndef LLANO
    if (uRelieve > 0.0) {
        vec3 tg = normalize(vTangente - n * dot(n, vTangente)), bt = cross(n, tg);
        vec3 m = texture(uRelieves, vec3(vUv, uCapa)).xyz * 2.0 - 1.0;
        n = normalize(tg * m.x * uRelieve + bt * m.y * uRelieve + n * m.z);
    }
#endif
    float nv = clamp(dot(n, v), 0.05, 1.0);
    vec3 f0 = mix(vec3(0.04), albedo, uMetal) * seco, difuso = albedo * (1.0 - uMetal);
#ifndef PAGINA
    difuso *= 1.0 - 0.6 * vColor.a * min(uBrillo, 1.0); // lo que arde casi no recibe luz ajena: conserva su color
#endif

    // apoyo: lo que toca la tapa la oscurece un poco alrededor
    float apoyo = 1.0;
    if (vPos.y < 1.2) apoyo = cubre(uApoyos[0]) * cubre(uApoyos[1]) * cubre(uApoyos[2]) * cubre(uApoyos[3]) * cubre(uApoyos[4]) * cubre(uApoyos[5]);
#ifdef PAGINA
    // el papel es mate y ocupa casi toda la pantalla: luz directa sin espejo, y un velo de cielo en el canto
    vec3 rumbo = normalize(vRumbo), amb = mix(uAmbienteAbajo, uAmbiente, n.y * 0.5 + 0.5) * vFoco;
    float q = 1.0 - nv, q2 = q * q; vec3 c = uSolColor * (uSol * vFoco * 0.3183 * max(dot(n, -uSolDir), 0.0) * sombra()) + vLuz * (0.3183 * max(dot(n, rumbo), 0.0) / max(dot(g, rumbo), 0.2)) + amb;
    c = c * difuso + (f0 + (max(1.0 - asp, 0.04) - 0.04) * q2 * q2 * q * seco) * amb * (1.5 - asp * 0.5);
#else
    vec3 rumbo = normalize(vRumbo), c = luz(n, v, -uSolDir, uSolColor * (uSol * vFoco * sombra()), difuso, f0, asp * asp);
    c += luz(n, v, rumbo, vLuz * (mix(1.0, apoyo, 0.6) / max(dot(g, rumbo), 0.2)), difuso, f0, asp * asp);
    vec3 amb = mix(uAmbienteAbajo, uAmbiente, n.y * 0.5 + 0.5) * (vFoco * apoyo);
    float q = 1.0 - nv, q2 = q * q; vec3 fres = f0 + (max(vec3(1.0 - asp), f0) - f0) * (q2 * q2 * q * seco);
    vec3 r = reflect(-v, n);
    vec3 cielo = mix(uAmbienteAbajo, uAmbiente * 1.5 + uSolColor * 0.8 * smoothstep(0.55, 0.95, dot(r, -uSolDir)), smoothstep(-0.3, 0.6, r.y)) * (vFoco * apoyo);
    c += difuso * amb + fres * cielo * (1.0 - asp * 0.35);
    c *= mix(vec3(1.0), vec3(0.30, 0.27, 0.44), penumbra);
#endif
    c += emite;
#ifdef VIDRIO
    float borde = pow(1.0 - nv, 2.5);
    sale = vec4(pow(tono(c + borde * uAmbiente), vec3(1.0 / 2.2)), 0.05 + 0.55 * borde + 0.5 * max(c.r - 0.8, 0.0));
#else
    vec3 s = pow(tono(c), vec3(1.0 / 2.2));
    highp float grano = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))); s += (grano - 0.5) / 255.0; // evita bandas en lo oscuro
    sale = vec4(s, 1.0);
#endif
#endif
}
