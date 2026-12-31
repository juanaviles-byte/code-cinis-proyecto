#version 150
// Los granos que se juntan cuadro a cuadro: la capa, la capucha y los brazos de la cuna.
in vec3 Position; in vec4 Color; in vec2 UV0; in ivec2 UV2;
uniform sampler2D Sampler2; uniform mat4 ModelViewMat, ProjMat; out vec4 tinta; out vec2 punto; out float suave;
void main() { gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0); punto = sign(UV0); suave = abs(UV0.x) > 1.5 ? 1.0 : 0.0; tinta = suave > 0.5 ? vec4(Color.rgb * Color.a, 0.0) : vec4(Color.rgb * texelFetch(Sampler2, UV2 / 16, 0).rgb, 1.0); }
