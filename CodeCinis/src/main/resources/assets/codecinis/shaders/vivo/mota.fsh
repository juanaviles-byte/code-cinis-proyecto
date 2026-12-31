// Cuadrada, plana y de un solo color. La que alumbra de noche lleva cuatro pixeles tenues al lado: una cruz, no una mancha.
flat in vec4 tinta; flat in float halo; in vec2 punto; out vec4 sale;
void main() { vec2 p = abs(punto); if (max(p.x, p.y) <= .5) { sale = tinta; return; } if (min(p.x, p.y) > .5) discard; sale = vec4(tinta.rgb, .30 * halo); }
