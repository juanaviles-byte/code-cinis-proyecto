#version 150
// La veta: una cara del bloque es un solo cuadrado. Que pixel se enciende y cuanto lo resuelve la tarjeta.
in vec3 Position; in vec2 UV0; in vec4 Color;
uniform mat4 ModelViewMat, ProjMat; out vec3 lugar; out vec2 celda; out vec3 cara;
void main() { gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0); lugar = Position; celda = UV0; cara = Color.rgb; }
