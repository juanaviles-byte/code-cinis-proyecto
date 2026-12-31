// A la mitad, con trece muestras: no titila al moverse.
in vec2 uv; out vec4 sale; uniform sampler2D Color; uniform vec2 Paso;
vec3 l(float x, float y) { return textureLod(Color, uv + vec2(x, y) * Paso, 0.0).rgb; }
void main() {
    vec3 c = l(0, 0) * .125; c += (l(-1, -1) + l(1, -1) + l(-1, 1) + l(1, 1)) * .125; c += (l(-2, 0) + l(2, 0) + l(0, -2) + l(0, 2)) * .0625; c += (l(-2, -2) + l(2, -2) + l(-2, 2) + l(2, 2)) * .03125; sale = vec4(c, 1.0);
}
