#version 150
// Un pixel: cuadrado, plano y de un solo color, como los de Minecraft. El brillo es un pixel a plena luz: no hay resplandor.
in vec4 tinta; in vec2 punto; in float suave; out vec4 fragColor;
void main() { if (suave > 0.5) discard; float k = max(max(tinta.r, tinta.g), max(tinta.b, 0.001)); fragColor = vec4(tinta.rgb * (max(1.0, floor(k * 12.0 + 0.5)) / 12.0 / k), 1.0); }
