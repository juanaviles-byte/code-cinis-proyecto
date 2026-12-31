in vec2 vUv; out vec4 sale; uniform mediump sampler2D uA; uniform vec2 uPaso;
void main() {
    vec3 c = texture(uA, vUv).rgb * 0.227027;
    c += (texture(uA, vUv + uPaso * 1.384615).rgb + texture(uA, vUv - uPaso * 1.384615).rgb) * 0.316216;
    c += (texture(uA, vUv + uPaso * 3.230769).rgb + texture(uA, vUv - uPaso * 3.230769).rgb) * 0.070270;
    sale = vec4(c, 1.0);
}
