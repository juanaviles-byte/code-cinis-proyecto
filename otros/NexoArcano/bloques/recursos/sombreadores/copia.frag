precision highp float;
uniform highp sampler2D uLienzo;    // el fondo guardado: se copia punto por punto
out vec4 sale;
void main() { sale = vec4(texelFetch(uLienzo, ivec2(gl_FragCoord.xy), 0).rgb, 1.0); }
