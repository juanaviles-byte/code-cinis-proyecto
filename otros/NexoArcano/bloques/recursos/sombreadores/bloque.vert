layout(location=0) in vec3 aPos;
layout(location=1) in vec4 aDato;   // capa, cuadros y pasos, luz de bloque, luz de cielo
layout(location=2) in vec2 aUv;
layout(location=3) in vec4 aColor;
uniform highp mat4 uModelo, uVP;
uniform highp float uPaso;          // pasos de juego: 20 por segundo
uniform highp vec4 uLuz;            // luz de bloque y cielo de los objetos sueltos, parpadeo, brillo de la pantalla
uniform highp vec3 uCielo, uOjo;
uniform highp vec2 uNiebla;
out highp vec2 vUv; out highp vec3 vPos; flat out highp vec2 vCapas; flat out mediump float vEntre;
out mediump vec4 vColor; out mediump vec3 vLuz; out mediump float vNiebla;
float curva(float l) { l /= 15.0; return l / (4.0 - 3.0 * l); }
void main() {
    highp vec4 p = uModelo * vec4(aPos, 1.0); vPos = p.xyz; gl_Position = uVP * p; vUv = aUv; vColor = aColor;
    highp float a = aDato.y, suave = 0.0; if (a >= 4096.0) { a -= 4096.0; suave = 1.0; } highp float pasos = floor(a / 64.0), n = a - pasos * 64.0, f = uPaso / max(pasos, 1.0), c = floor(f);
    vCapas = vec2(aDato.x + mod(c, n), aDato.x + mod(c + 1.0, n)); vEntre = suave * (f - c);
    highp float lb = aDato.z < 0.0 ? uLuz.x : aDato.z, ls = aDato.w < 0.0 ? uLuz.y : aDato.w;
    if (lb > 15.5) vLuz = vec3(1.0); else {
        highp float b = curva(lb) * uLuz.z; vec3 l = vec3(b, b * ((b * 0.6 + 0.4) * 0.6 + 0.4), b * (b * b * 0.6 + 0.4)) + uCielo * curva(ls);
        l = clamp(mix(l, vec3(0.75), 0.04), 0.0, 1.0); vec3 g = 1.0 - l; g = 1.0 - g * g * g * g; vLuz = clamp(mix(mix(l, g, uLuz.w), vec3(0.75), 0.04), 0.0, 1.0);
    }
    vNiebla = clamp((distance(p.xyz, uOjo) - uNiebla.x) / (uNiebla.y - uNiebla.x), 0.0, 1.0);
}
