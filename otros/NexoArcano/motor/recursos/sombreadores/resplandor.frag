in vec2 vUv; out vec4 sale; uniform mediump sampler2D uA, uB; uniform float uFuerza;
void main() { vec3 c = texture(uA, vUv).rgb * 0.55 + texture(uB, vUv).rgb * 0.95; c *= uFuerza; sale = vec4(c * (1.6 - 0.6 * c), 1.0); }
