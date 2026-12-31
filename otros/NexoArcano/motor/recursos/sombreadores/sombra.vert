layout(location=0) in vec3 aPos;
uniform mat4 uModelo, uVP;
void main() { gl_Position = uVP * uModelo * vec4(aPos, 1.0); }
