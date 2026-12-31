precision highp float;
uniform mediump sampler2DArray uTelas;
uniform mediump vec4 uTinte;        // color y cuánto tapa
uniform mediump vec3 uNieblaColor;
uniform highp float uPaso; uniform mediump float uEncanto;
in highp vec2 vUv; in highp vec3 vPos; flat in highp vec2 vCapas; flat in mediump float vEntre;
in mediump vec4 vColor; in mediump vec3 vLuz; in mediump float vNiebla;
out vec4 sale;
uniform highp float uCorte, uCorteLado; uniform highp vec4 uPantalla; // el barrido: columna, lado y dónde está la interfaz en la pantalla
void cortar() { if (uCorteLado == 0.0) return; vec2 q = floor(vec2(gl_FragCoord.x - uPantalla.x, uPantalla.w - gl_FragCoord.y - uPantalla.y) / uPantalla.z); if ((uCorte + 4.5 * sin(q.y * 0.31 + 1.0) + 3.0 * sin(q.y * 0.83 + 2.0) + 1.5 * sin(q.y * 2.1) - q.x) * uCorteLado <= 0.0) discard; }
void main() {
    cortar();
    vec2 s = (floor(vUv * 16.0) + 0.5) / 16.0, a = dFdx(vUv), b = dFdy(vUv);
    vec4 t = textureGrad(uTelas, vec3(s, vCapas.x), a, b); if (vEntre > 0.0) t = mix(t, textureGrad(uTelas, vec3(s, vCapas.y), a, b), vEntre);
    if (t.a * vColor.a < 0.1) discard;
    vec3 c = t.rgb * vColor.rgb;
#ifdef OBJETO
    if (vLuz.b < 0.999) { vec3 n = normalize(cross(dFdx(vPos), dFdy(vPos))); c *= min(1.0, 0.4 + 0.6 * (max(dot(n, vec3(0.16, 0.81, -0.57)), 0.0) + max(dot(n, vec3(-0.16, 0.81, 0.57)), 0.0))); }
#endif
    c *= vLuz;
    if (uEncanto > 0.0) { vec2 g = floor(vUv * 16.0); float o = sin(g.x * 0.55 + g.y * 0.35 + uPaso * 0.16) + sin(g.x * 0.3 - g.y * 0.5 - uPaso * 0.09); c += vec3(0.50, 0.25, 0.80) * uEncanto * (o > 1.1 ? 0.75 : o > 0.45 ? 0.38 : 0.0); }
    c = mix(c, uTinte.rgb, uTinte.a); sale = vec4(mix(c, uNieblaColor, vNiebla), t.a * vColor.a);
}
