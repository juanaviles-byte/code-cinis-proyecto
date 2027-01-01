// A media resolucion: lo que llega directo de los faroles mas cercanos, con su sombra. RGB, lo que llegaria sin nada entremedio; A, cuanto llega de verdad.
in vec2 uv; out vec4 sale;
void main() {
    ivec2 p = min(ivec2(gl_FragCoord.xy) * 2, ivec2(PANTALLA.xy) - 1); float d = texelFetch(Hondo, p, 0).r; sale = vec4(0, 0, 0, 1); if (d >= 1.0 || FAROLES == 0) return;
    vec3 P = desde((vec2(p) + .5) * PANTALLA.zw, d); float lejos = length(P); if (lejos > 46.0) return; vec3 N = cara(p, P), S = cuadra(P, N, lejos); bool b = deBloque(N); float e = enCubo(S); if (e <= 0.0) return; vec3 g = floor((S + CAMARA) * 16.0), j = (vec3(azar(g), azar(g + 7.1), azar(g + 13.7)) - .5) * .22; vec3 todo = vec3(0), da = vec3(0);
    for (int i = 0; i < FAROLES; i++) {
        vec4 f = FAROL(i); vec3 L = f.xyz - S; float q = dot(L, L) * f.w; if (q >= 1.0) continue; float a = 1.0 - q; a *= a; float l2 = dot(L, L), n = b ? clamp(dot(N, L) / sqrt(l2 + .01) * 1.15 + .08, 0.0, 1.0) : .65; vec3 v = FTONO(i).rgb * a * n * (2.2 / (1.0 + l2 * .22)); if (v.r + v.g + v.b < .004) continue;
        vec3 o = S + N * .05, x = camina(o, f.xyz + j); if (x.r + x.g + x.b > .01) x *= bultos(o, f.xyz + j); todo += v; da += v * x;
    }
    float t = dot(todo, LUMA), k = dot(da, LUMA); sale = vec4(mix(todo, da * (t / max(k, 1e-4)), step(.001, k)) * e, t > 1e-4 ? k / t : 1.0);
}
