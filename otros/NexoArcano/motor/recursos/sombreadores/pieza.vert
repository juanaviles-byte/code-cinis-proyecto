layout(location=0) in vec3 aPos;
layout(location=1) in vec4 aGiro;
layout(location=2) in vec2 aUv;
layout(location=3) in vec4 aColor;
uniform highp mat4 uModelo, uVP, uSombraVP;
uniform highp vec3 uOjo;
uniform highp vec4 uLuzPos[5];   // xyz y potencia
uniform highp vec3 uLuzColor[5];
out highp vec3 vPos, vSombra;
out highp vec2 vUv;
out mediump vec3 vNormal, vTangente, vMira, vLuz, vRumbo;
out mediump vec4 vColor;
out mediump float vFoco;
void main() {
    vec4 p = uModelo * vec4(aPos, 1.0);
    vec4 q = aGiro;
    vec3 n = vec3(0,0,1) + vec3(2,-2,-2) * q.x * q.zwx + vec3(2,2,-2) * q.y * q.wzy;
    vec3 t = vec3(1,0,0) + vec3(-2,2,-2) * q.y * q.yxw + vec3(-2,2,2) * q.z * q.zwx;
    mat3 m = mat3(uModelo);
    vPos = p.xyz; vNormal = normalize(m * n); vTangente = normalize(m * t); vUv = aUv;
    vColor = vec4(pow(aColor.rgb, vec3(2.2)), aColor.a);
    gl_Position = uVP * p;
#ifndef SOLO_LUZ
    // las cinco luces cercanas cambian lento: se suman aquí, y cada punto solo calcula una
    vMira = normalize(uOjo - p.xyz); vec3 suma = vec3(0.0), rumbo = vec3(0.0);
    for (int i = 0; i < 5; i++) {
        vec3 d = uLuzPos[i].xyz - p.xyz; float l = dot(d, d); d *= inversesqrt(l);
        float f = uLuzPos[i].w / (l + 1.0), nl = max(dot(vNormal, d), 0.0);
        suma += uLuzColor[i] * f * nl; rumbo += d * f * (nl + 0.02);
    }
    vLuz = suma; vRumbo = normalize(rumbo + vNormal * 1e-3);
    float foco = 1.0 / (1.0 + dot(p.xz, p.xz) * 0.00035); vFoco = foco * foco;
    vSombra = (uSombraVP * vec4(p.xyz + vNormal * 0.06, 1.0)).xyz * 0.5 + 0.5;
#endif
}
