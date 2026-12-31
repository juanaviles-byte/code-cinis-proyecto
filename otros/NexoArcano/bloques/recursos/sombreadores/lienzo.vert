uniform highp vec4 uCaja;           // recuadro en la pantalla, de -1 a 1: x0 y0 x1 y1
uniform highp float uFondo;
void main() { vec2 q = gl_VertexID == 0 ? vec2(0.0) : gl_VertexID == 1 ? vec2(2.0, 0.0) : vec2(0.0, 2.0); gl_Position = vec4(mix(uCaja.xy, uCaja.zw, q), uFondo, 1.0); }
