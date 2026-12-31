precision highp float;
uniform highp sampler2D uLienzo;
uniform highp vec4 uDonde;          // esquina de arriba a la izquierda en puntos de pantalla, ampliación y alto de la pantalla
uniform highp vec2 uMedida;
out vec4 sale;
uniform highp float uCorte, uCorteLado; uniform highp vec4 uPantalla; // el barrido: columna, lado y dónde está la interfaz en la pantalla
void cortar() { if (uCorteLado == 0.0) return; vec2 q = floor(vec2(gl_FragCoord.x - uPantalla.x, uPantalla.w - gl_FragCoord.y - uPantalla.y) / uPantalla.z); if ((uCorte + 4.5 * sin(q.y * 0.31 + 1.0) + 3.0 * sin(q.y * 0.83 + 2.0) + 1.5 * sin(q.y * 2.1) - q.x) * uCorteLado <= 0.0) discard; }
void main() { cortar(); vec2 p = floor(vec2(gl_FragCoord.x - uDonde.x, uDonde.w - gl_FragCoord.y - uDonde.y) / uDonde.z); if (p.x < 0.0 || p.y < 0.0 || p.x >= uMedida.x || p.y >= uMedida.y) discard; vec4 c = texelFetch(uLienzo, ivec2(p), 0); if (c.a == 0.0) discard; sale = c; }
