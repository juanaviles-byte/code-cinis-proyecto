package com.codecinis.core.monstruos;

/**
 * Convierte un gesto en ángulos. No conoce Minecraft: recibe las partes del cuerpo como {x, y, z, giroX, giroY, giroZ}, en las
 * medidas del modelo (Y abajo), y las mueve. Lo usan el juego y las láminas, así las dos muestran lo mismo.
 */
public final class Pose {
    public static final int HUMANO = 0, CREEPER = 1, ARANA = 2, BRUJA = 3, FANTASMA = 4, SLIME = 5;

    // canales
    private static final int CY = 0, CX = 1, CZ = 2, CW = 3, TX = 4, TZ = 5, TY = 6, BAJA = 7, DX = 8, DZ = 9, DW = 10, IX = 11, IZ = 12, IW = 13, PD = 14, PZ = 15, ALTO = 16, N = 17;
    private final float[] k = new float[N];

    /** Lo que falta para saber cómo sale: cambia con el turno, el suelo, el clima y lo que le pasó. */
    public int verbo, cierre; public boolean zurdo; public float fuerza = 1; public int veces = 2;
    /** Hacia dónde, respecto del cuerpo, en radianes: positivo a su izquierda del modelo; arriba es negativo. */
    public float rumbo, altura;
    /** De 0 a 1, cuánto va del gesto; y cuánto se nota ahora, para entrar y salir suave. */
    public float t, peso;
    /** Ticks, para temblores. */
    public float reloj;
    /** La postura de su historia: adelante, de lado, giro, cabeza y ladeo; y si va del otro lado. */
    public float[] postura; public boolean espejo;
    /** Si tiene las manos ocupadas (apunta o ataca), los brazos no se tocan. */
    public boolean manosOcupadas;
    /** Postura que dejó lo último que le pasó: cojera, hombro caído, cabeza baja. Siempre puesta. */
    public int recuerdo; public int porte; public float anda, paso;

    private static float s(float x) { return (float) Math.sin(x); }
    private static float c(float x) { return (float) Math.cos(x); }
    private static final float PI = (float) Math.PI, G = PI / 180;
    private static float suave(float x) { x = x < 0 ? 0 : x > 1 ? 1 : x; return x * x * (3 - 2 * x); }
    /** Sube entre a y b, se queda, y baja entre c y d. */
    private static float mesa(float t, float a, float b, float c, float d) { return Math.min(suave((t - a) / (b - a)), 1 - suave((t - c) / (d - c))); }

    private void manoA(float arriba, float abre, float w) { if (zurdo) { k[IX] = arriba; k[IZ] = -abre; k[IW] = w; } else { k[DX] = arriba; k[DZ] = abre; k[DW] = w; } }
    private void otra(float arriba, float abre, float w) { zurdo = !zurdo; manoA(arriba, abre, w); zurdo = !zurdo; }
    private void mira(float w) { k[CY] = rumbo; k[CX] = altura; k[CW] = Math.max(k[CW], w); }

    private void arma() {
        java.util.Arrays.fill(k, 0);
        float f = fuerza, v = s(t * veces * 2 * PI), m = mesa(t, 0, .22F, .78F, 1), lado = zurdo ? 1 : -1;
        switch (Verbo.de(verbo)) {
            case NADA -> { return; }
            case MIRA -> { mira(m); k[CZ] = lado * .22F * m * f; k[TX] = .08F * m; }
            case HUELE -> { mira(m); k[TX] = (.38F + .05F * v) * m * f; k[CX] += .12F * Math.max(0, v); k[TY] = rumbo * .35F * m; }
            case TOCA -> { mira(m); k[TX] = .16F * m; k[TY] = rumbo * .3F * m; manoA(-1.35F + altura * .6F + .2F * v * f, -.1F, m); otra(-.25F, .1F, m * .8F); }
            case CALIENTA -> { mira(m); k[TX] = .14F * m; k[BAJA] = 1.2F * m * f; manoA(-1.2F + .07F * v, .22F, m); otra(-1.2F - .07F * v, .22F, m); }
            case TAPA -> { k[CX] = .45F; k[CW] = m; k[TX] = .22F * m * f; k[BAJA] = .8F * m; manoA(-2.55F, -.38F, m); otra(-2.35F + .06F * v, -.38F, m); }
            case SACUDE -> { float q = s(reloj * 1.5F) * m * f; k[CY] = q * .55F; k[CW] = m * .9F; k[CZ] = q * .22F; k[TY] = -q * .3F; k[TX] = .15F * m; manoA(-.35F, .35F + q * .25F, m); otra(-.35F, .35F - q * .25F, m); }
            case ENCOGE -> { k[CX] = .35F; k[CW] = m; k[BAJA] = 2.6F * m * f; k[TX] = .3F * m; manoA(-.75F, -.32F, m); otra(-.7F, -.32F, m); }
            case ESCUCHA -> { float h = mesa(t, 0, .12F, .86F, 1); k[CY] = -rumbo * .4F; k[CW] = h * .8F; k[CZ] = lado * .55F * h * Math.min(1.15F, f); k[TZ] = lado * .07F * h; manoA(-2.35F, .15F, h); otra(-.1F, .06F, h); }
            case RASCA -> { k[CZ] = lado * .3F * m; k[CX] = .18F; k[CW] = m * .8F; manoA(-2.5F + .2F * s(reloj * 1.7F) * f, -.25F, m); otra(-.2F, .1F, m * .7F); }
            case ACOMODA -> { k[CZ] = .12F * v * m; k[CX] = .1F; k[CW] = m * .8F; k[TZ] = .05F * v * m; manoA(-2.75F, .12F + .08F * v, m); otra(-2.75F, .12F - .08F * v, m); }
            case IMITA -> { mira(m); float q = mesa(t, .12F, .3F, .42F, .56F), r = mesa(t, .52F, .64F, .74F, .9F); k[BAJA] = 3 * q * f; k[TX] = .25F * q; manoA(-1.9F * r - .2F, .08F, m); otra(-.2F, .08F, m); }
            case INCLINA -> { k[CX] = .55F + .1F * v; k[CY] = rumbo * .4F; k[CW] = m; k[TX] = .62F * m * f; k[BAJA] = 1.4F * m; manoA(-.55F - .3F * Math.max(0, v), 0, m); otra(-.35F, .1F, m); }
            case ESCONDE -> { float g = rumbo > 0 ? -1 : 1; k[TY] = g * .8F * m * f; k[CY] = rumbo; k[CX] = altura * .5F; k[CW] = m; k[TX] = .2F * m; manoA(-.9F, -.55F, m); otra(-.95F, -.5F, m); }
            case EMPINA -> { mira(m * .6F); k[CX] = -.5F; k[ALTO] = 1.1F * m; k[TX] = -.08F * m; manoA(-2.95F - .1F * v, .08F, m * Math.min(1, f)); otra(-.15F, .22F, m); }
            case BALANCEA -> { float q = s(t * veces * PI * 1.5F) * m * f; k[TZ] = q * .17F; k[CZ] = -q * .12F; k[CW] = m * .5F; manoA(-.12F, .16F + q * .16F, m); otra(-.12F, .16F - q * .16F, m); }
            case PISOTEA -> { float q = s(t * (veces + 1) * 2 * PI); k[PD] = Math.max(0, q) * m * f; k[PZ] = Math.max(0, -q) * m * f; k[CX] = .5F; k[CW] = m; k[TZ] = q * .06F * m; manoA(-.3F, .3F, m); otra(-.3F, .3F, m); }
            case GOLPETEA -> { mira(m); float q = Math.max(0, s(t * (veces + 1) * 2 * PI)); k[TX] = .08F * m; k[TY] = rumbo * .4F * m; manoA(-1.15F - .55F * q * f, 0, m); otra(-.1F, .08F, m); k[CZ] = lado * .16F * mesa(t, .6F, .75F, .9F, 1); }
            case CUENTA -> { float q = (float) Math.floor(t * (veces + 2)) / (veces + 1); k[CY] = (q - .5F) * 1.1F * lado; k[CX] = .3F; k[CW] = m; float p = t * (veces + 2); p -= (float) Math.floor(p); manoA(-1.25F - .22F * mesa(p, 0, .25F, .45F, .8F) * f, (q - .5F) * .7F, m); otra(-.8F, -.35F, m); }
            case QUIETO -> { float h = mesa(t, 0, .1F, .9F, 1); k[CW] = h; k[CX] = -.12F; k[CZ] = lado * .1F * h; manoA(-.15F * f, 1.15F * f, h); otra(-.3F, .85F * f, h); }
            case MUESTRA -> { mira(m); k[TX] = .2F * m; float q = mesa(t, .15F, .35F, .7F, .85F); manoA(-.5F - .7F * q * f, .1F, m); otra(-.45F - .7F * q * f, .1F, m); k[CZ] = lado * .15F * q; }
            case AMASA -> { float q = s(t * (veces + 1) * 2 * PI); k[CX] = .4F; k[CW] = m; k[TX] = (.2F + .1F * q) * m; k[BAJA] = (.6F + .5F * q) * m; manoA(-1.0F - .28F * q * f, -.12F, m); otra(-1.0F + .28F * q * f, -.12F, m); }
            case JALA -> { float q = mesa(t * veces % 1, 0, .35F, .45F, .8F); k[CX] = -.45F + .5F * q; k[CW] = m; k[BAJA] = 1.8F * q * m * f; k[TX] = .16F * q * m; manoA(-2.95F + 1.75F * q, -.08F, m); otra(-2.6F + 1.6F * q, -.3F, m * .8F); }
            case COSE -> { float q = t * (veces + 2) % 1, z = mesa(q, .1F, .5F, .6F, .95F); k[CX] = .5F; k[CZ] = lado * .16F * m; k[CW] = m; k[TX] = .14F * m; otra(-1.25F, -.42F, m); manoA(-1.3F - .75F * z * f, -.35F + .75F * z, m); }
            case TALA -> { float q = mesa(t * veces % 1, 0, .5F, .56F, .72F); mira(m * .7F); k[TY] = lado * .55F * q * m; k[TX] = (.3F - .3F * q) * m; k[TZ] = lado * .1F * q * m; manoA(-1.1F - 1.35F * q * f, -.3F, m); otra(-1.15F - 1.2F * q * f, -.42F, m); }
            case APUNTA -> { mira(m); float q = s(t * (veces + 1) * 2 * PI); k[TY] = rumbo * .4F * m; manoA(-1.62F + altura * .6F + .1F * q, .1F * q * f, m); otra(.25F, .12F, m); k[CZ] = lado * .1F * m; }
            case ABRAZA -> { mira(m * .8F); float q = mesa(t, .1F, .4F, .7F, .95F); k[TX] = .14F * m; k[TY] = rumbo * .5F * m; manoA(-1.45F, .75F - .95F * q * f, m); otra(-1.45F, .75F - .95F * q * f, m); k[CZ] = lado * .24F * q; }
            case SONDEA -> { mira(m); k[CX] = .7F; float q = mesa(t, .1F, .35F, .75F, .95F); k[TX] = .3F * q * m; k[BAJA] = 1.2F * q; manoA(-.62F * q - .06F * v, 0, m); otra(.35F, .2F, m); }
            case ENCUADRA -> { mira(m); float q = mesa(t, .1F, .3F, .75F, .95F); k[CZ] = lado * .3F * mesa(t, .4F, .5F, .8F, .95F); k[TY] = rumbo * .5F * m; manoA(-1.0F * q, .16F * (1 - q), m); otra(-1.0F * q, .16F * (1 - q), m); }
            case TIRITA -> { float q = s(reloj * 2.4F) * m * f; k[CZ] = q * .05F; k[CY] = q * .06F; k[CX] = .25F; k[CW] = m * .8F; k[TZ] = q * .02F; k[BAJA] = .9F * m; manoA(-.95F + q * .05F, -.5F, m); otra(-.95F - q * .05F, -.5F, m); }
        }
        float z = mesa(t, .72F, .82F, .9F, 1);
        switch (cierre) { // cómo termina: la misma idea acaba distinto
            case 1 -> { k[CY] += s(reloj * 1.4F) * .3F * z; k[CW] = Math.max(k[CW], z * .7F); }          // niega o se sacude apenas
            case 2 -> { k[CY] = k[CY] * (1 - z) + lado * 1.15F * z; k[CW] = Math.max(k[CW], z); }          // mira para atrás
            case 3 -> { k[CX] += Math.max(0, s(reloj * .7F)) * .35F * z; k[CW] = Math.max(k[CW], z * .8F); } // asiente
            default -> { }
        }
    }

    /** Porte y recuerdo: chicos y siempre puestos, para que dos iguales no caminen igual. */
    private void siempre() {
        float p = s(paso * .6662F) * anda;
        if (postura != null) { float e = espejo ? -1 : 1; k[TX] += postura[0]; k[TZ] += postura[1] * e; k[TY] += postura[2] * e; k[CX] += postura[3]; k[CZ] += postura[4] * e; }
        switch (porte) { case 1 -> { k[TZ] += .06F; k[CZ] -= .08F; } case 2 -> { k[TX] += .1F; k[CX] -= .06F; } case 3 -> { k[TZ] -= .07F + .05F * p; k[CZ] += .1F; } default -> { } }
        switch (Recuerdo.de(recuerdo)) {
            case CAIDA -> { k[TZ] += .1F * Math.max(0, p) + .05F; k[BAJA] += .9F * Math.max(0, p); }
            case GOLPE_DERECHA -> { k[TZ] += .11F; k[DZ] += -.12F; k[CZ] += .1F; }
            case GOLPE_IZQUIERDA -> { k[TZ] -= .11F; k[IZ] += .12F; k[CZ] -= .1F; }
            case FLECHA -> { k[CX] += .2F; k[BAJA] += .8F; k[TX] += .1F; }
            case CAYO_OTRO -> { k[CX] += .24F; k[TX] += .06F; }
            case FUEGO -> { k[TX] -= .07F; k[CZ] += .06F * s(reloj * .12F); }
            case TRUENO -> { k[BAJA] += .7F; k[CX] -= .1F; }
            default -> { }
        }
    }

    /** Mueve las partes. {@code h} en el orden de {@link Cuerpos}: cada una {x, y, z, giroX, giroY, giroZ}. */
    public void aplica(int cuerpo, float[][] h) {
        if (verbo != 0 && peso > .001F) { arma(); for (int i = 0; i < N; i++) if (i != CY && i != CX && i != DX && i != IX) k[i] *= peso; } else java.util.Arrays.fill(k, 0);
        if (manosOcupadas) { k[DW] = k[IW] = 0; k[TY] = 0; }
        float gx = k[CX], gy = k[CY], w = k[CW]; k[CX] = 0; k[CY] = 0;
        siempre();
        float exX = k[CX], exY = k[CY];
        switch (cuerpo) {
            case HUMANO, BRUJA -> {
                float[] C = h[0], T = h[1];
                C[4] += (Math.max(-1.35F, Math.min(1.35F, gy)) - C[4]) * w + exY; C[3] += (Math.max(-1.1F, Math.min(1.1F, gx)) - C[3]) * w + exX; C[5] += k[CZ];
                float cadera = T[1] + 12, vuelta = k[TY] = Math.max(-.55F, Math.min(.55F, k[TY])); // las piernas acompañan: la cintura no se despega de ellas
                if (cuerpo == HUMANO) { brazo(h[2], k[DX], k[DZ], k[DW]); brazo(h[3], k[IX], k[IZ], k[IW]); torso(h, cadera, 0, 1, 2, 3); }
                else { h[2][3] -= .42F * Math.max(0, -Math.min(k[DX], k[IX]) - .6F) * Math.max(k[DW], k[IW]); torso(h, cadera, 0, 1, 2); }
                int a = cuerpo == HUMANO ? 4 : 3; h[a][4] += vuelta * .6F; h[a + 1][4] += vuelta * .6F;
                h[a][3] -= k[PD] * .75F; h[a + 1][3] -= k[PZ] * .75F; h[a][1] -= k[PD] * 1.6F; h[a + 1][1] -= k[PZ] * 1.6F;
                if (k[BAJA] > 0) { float b = k[BAJA], g = (float) Math.acos(1 - Math.min(5, b) / 12) * .55F; for (int i = 0; i < a; i++) h[i][1] += b; h[a][3] -= g; h[a + 1][3] += g; h[a][2] += -b * .25F; h[a + 1][2] += b * .25F; h[a][1] += b * .55F; h[a + 1][1] += b * .55F; }
                if (k[ALTO] > 0) for (int i = 0; i < a; i++) h[i][1] -= k[ALTO] * .8F;
            }
            case CREEPER -> {
                h[0][4] += (Math.max(-1.35F, Math.min(1.35F, gy)) - h[0][4]) * w + exY; h[0][3] += (gx - h[0][3]) * w + exX; h[0][5] += k[CZ];
                torso(h, 18, 0, 1);
                float d = k[DW] * Math.min(1, -k[DX] * .4F), i = k[IW] * Math.min(1, -k[IX] * .4F); if (d > i) i *= .3F; else d *= .3F; // apoya una mientras levanta la otra
                h[2][3] -= d * .9F + k[PD] * .8F; h[3][3] -= i * .9F + k[PZ] * .8F; h[2][1] -= d + k[PD]; h[3][1] -= i + k[PZ];
                for (int j = 0; j < 2; j++) h[j][1] += k[BAJA] * .7F - k[ALTO];
            }
            case ARANA -> {
                h[0][4] += (Math.max(-1.2F, Math.min(1.2F, gy)) - h[0][4]) * w + exY; h[0][3] += (gx - h[0][3]) * w + exX; h[0][5] += k[CZ];
                float b = k[BAJA] * .9F - k[ALTO] * 1.2F; h[2][3] += k[TX] * .55F; h[2][5] += k[TZ] * 1.6F; h[1][5] += k[TZ]; h[2][4] += k[TY] * .5F;
                for (int j = 0; j < 3; j++) h[j][1] += b;
                for (int j = 3; j < 11; j++) { h[j][1] += b * .8F; h[j][5] += (j % 2 == 1 ? 1 : -1) * b * .045F; } // pares: derechas
                float d = k[DW] * Math.min(1.1F, -k[DX] * .42F), i = k[IW] * Math.min(1.1F, -k[IX] * .42F);
                h[3][5] += d * .95F; h[3][4] -= d * .55F; h[4][5] -= i * .95F; h[4][4] += i * .55F;
                h[5][5] += k[PD] * .5F; h[8][5] -= k[PZ] * .5F;
            }
            case FANTASMA -> {
                h[1][4] += Math.max(-.8F, Math.min(.8F, gy)) * w + exY; h[1][3] += gx * .6F * w + exX; h[1][5] += k[CZ] * 1.4F; h[0][5] += k[TZ] * 1.5F; h[0][3] += k[TX] * .5F;
                h[2][5] += k[DW] * .3F; h[4][5] -= k[IW] * .3F; h[6][3] += k[TX] * .8F; h[6][4] += k[TY] + k[CY] * .3F;
            }
            default -> { }
        }
    }

    private static void brazo(float[] b, float x, float z, float w) { b[3] += (x - b[3]) * w; b[4] *= 1 - w; b[5] = b[5] * (1 - w) + z * w; if (w == 0) b[5] += z; }

    /** Dobla el torso desde la cadera: cabeza, pecho y brazos van juntos. */
    private void torso(float[][] h, float cadera, int... quienes) {
        float x = k[TX], z = k[TZ], y = k[TY]; if (x == 0 && z == 0 && y == 0) return;
        float cx = c(x), sx = s(x), cz = c(z), sz = s(z), cy = c(y), sy = s(y);
        for (int q : quienes) {
            float[] p = h[q]; float px = p[0], py = p[1] - cadera, pz = p[2];
            float a = px * cy + pz * sy, b = -px * sy + pz * cy; px = a; pz = b;                    // giro
            a = py * cx - pz * sx; b = py * sx + pz * cx; py = a; pz = b;                            // adelante: la cabeza va hacia −Z
            a = px * cz - py * sz; b = px * sz + py * cz; px = a; py = b;                            // de lado
            p[0] = px; p[1] = py + cadera; p[2] = pz;
            if (q == 0) { p[5] += z * .5F; } else { p[3] += x * (q == 1 ? 1 : .6F); p[4] += y; p[5] += z; }
        }
    }
}
