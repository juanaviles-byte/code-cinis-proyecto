// De vuelta al doble, en carpa de nueve. Se suma sobre lo que ya habia en ese tamano.
in vec2 uv; out vec4 sale; uniform sampler2D Color; uniform vec2 Paso; uniform float Cuanto;
vec3 l(float x, float y) { return textureLod(Color, uv + vec2(x, y) * Paso, 0.0).rgb; }
void main() { vec3 c = l(0, 0) * 4.0 + (l(-1, 0) + l(1, 0) + l(0, -1) + l(0, 1)) * 2.0 + l(-1, -1) + l(1, -1) + l(-1, 1) + l(1, 1); sale = vec4(c / 16.0 * Cuanto, 1.0); }
