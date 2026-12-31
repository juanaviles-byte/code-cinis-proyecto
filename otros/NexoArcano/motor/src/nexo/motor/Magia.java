package nexo.motor;

/** Todo lo que brota de las páginas: cubos finos con volumen y luz propia. */
public final class Magia {
    private static final float CELDA = .5f;
    public final Malla malla = new Malla();
    private final float[][] giros = new float[4][4];
    private int tope;
    public int cuantos;
    /** Fuerza de la llama, de 0 a 1. */
    public float llama = 1;
    /** Hacia dónde se inclina la llama: sigue al dedo y a la tablet. */
    public float inclinaX, inclinaZ;
    public float escala = 1, ojoX, ojoY = 50, ojoZ, papel = 3;
    /** Rectángulos escritos {x0, z0, x1, z1}: vistos desde el ojo, ningún cubo queda delante. */
    public final float[][] textos = new float[4][4]; public int escritos;

    public Magia(int candidatos) {
        tope = candidatos;
        Malla.giro(0, 1, 0, 1, 0, 0, giros[0], 0); Malla.giro(0, 0, 1, 1, 0, 0, giros[1], 0); Malla.giro(1, 0, 0, 0, 0, 1, giros[2], 0); Malla.giro(-1, 0, 0, 0, 0, 1, giros[3], 0);
    }
    public void candidatos(int n) { tope = n; }

    public void empezar() { malla.vaciar(); cuantos = 0; }
    public void terminar() { malla.listo(); }

    /** Tres caras por cubo: las únicas que puede ver la cámara, que siempre mira desde adelante y arriba. */
    void cubo(float x, float y, float z, float lado, int rgb, float luz) {
        if (escritos > 0) { float k = (ojoY - papel) / (ojoY - y), px = ojoX + (x - ojoX) * k, pz = ojoZ + (z - ojoZ) * k; for (int i = 0; i < escritos; i++) { float[] q = textos[i]; float d = Math.max(Math.max(q[0] - px, px - q[2]), Math.max(q[1] - pz, pz - q[3])) - lado; if (d <= .32f) return; lado *= Math.min(1, .25f + d); } }
        float m = lado / 2; int base = malla.nv; cuantos++;
        while ((base + 12) * Malla.NUMEROS > malla.v.length) { malla.v = java.util.Arrays.copyOf(malla.v, malla.v.length * 2); malla.color = java.util.Arrays.copyOf(malla.color, malla.color.length * 2); }
        while ((malla.nt + 6) * 3 > malla.tri.length) malla.tri = java.util.Arrays.copyOf(malla.tri, malla.tri.length * 2);
        int costado = x > ojoX ? 3 : 2; float sx = x > ojoX ? -m : m;
        cara(0, x - m, y + m, z - m, x + m, y + m, z - m, x + m, y + m, z + m, x - m, y + m, z + m, Malla.rgb(rgb, luz), false);
        cara(1, x - m, y + m, z + m, x + m, y + m, z + m, x + m, y - m, z + m, x - m, y - m, z + m, Malla.rgb(rgb, luz * .70f), false);
        cara(costado, x + sx, y + m, z - m, x + sx, y + m, z + m, x + sx, y - m, z + m, x + sx, y - m, z - m, Malla.rgb(rgb, luz * .46f), costado == 2);
    }
    private void cara(int g, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c, boolean alReves) {
        int p = malla.nv; poner(g, ax, ay, az, 0, 0, c); poner(g, bx, by, bz, .06f, 0, c); poner(g, cx, cy, cz, .06f, .06f, c); poner(g, dx, dy, dz, 0, .06f, c);
        int t = malla.nt * 3; int[] i = malla.tri; int b = alReves ? 3 : 1, d = alReves ? 1 : 3;
        // sentido contrario al reloj visto desde afuera
        i[t] = p; i[t + 1] = p + d; i[t + 2] = p + 2; i[t + 3] = p; i[t + 4] = p + 2; i[t + 5] = p + b; malla.nt += 2;
    }
    private void poner(int g, float x, float y, float z, float u, float w, int c) {
        int i = malla.nv * Malla.NUMEROS; float[] v = malla.v; v[i] = x; v[i + 1] = y; v[i + 2] = z; System.arraycopy(giros[g], 0, v, i + 3, 4); v[i + 7] = u; v[i + 8] = w; malla.color[malla.nv++] = c;
    }

    /** Color de las chispas de la clase: de recién nacida a apagada. */
    public int chispaA = 0xffb52e, chispaB = 0xe2480b;
    static int tono(float t) { // de amarillo vivo a rojo de brasa
        int[] c = {0xffeb9a, 0xffb52e, 0xff7c14, 0xe2480b, 0xa62a08}; t = Mate.topar(t, 0, .999f) * 4; int i = (int) t; float f = t - i;
        int r = 0; for (int s = 16; s >= 0; s -= 8) r |= Math.round(Mate.mezcla(c[i] >> s & 255, c[i + 1] >> s & 255, f)) << s; return r;
    }

    /** Radio del cuerpo de la llama, del pie a la punta. */
    private static final float[] CUERPO = {.78f, 1f, .97f, .82f, .66f, .52f, .41f, .32f, .23f, .14f, .05f};
    /** Cinco corrientes: el cuerpo y cuatro lenguas. {parte de los cubos, dónde nace, alto, ancho, cuánto se abre} */
    private static final float[][] CORRIENTES = {{.66f, 0, 1, .92f, 0}, {.09f, -.74f, .46f, .28f, -.34f}, {.09f, .76f, .52f, .28f, .36f}, {.08f, -.40f, .70f, .26f, -.36f}, {.08f, .44f, .62f, .26f, .38f}};
    /**
     * Llama con volumen: cada cubo sube por su corriente, gira alrededor del eje y se achica hacia la punta.
     * Nace a ras del papel, en una mancha de borde irregular, y se levanta hacia quien mira. «alto» es su largo sobre la página.
     */
    public void llama(float ox, float oy, float oz, float t, float alto) {
        if (llama < .02f) return;
        float c = CELDA * escala * 1.12f, sy = .62f, sz = .785f, fuerza = Math.min(1, llama), H = alto * (.36f + .64f * fuerza) * (1 + .03f * Mate.vaiven(t * 1.3f)), R = Math.min(4.3f, alto * .275f) * (.55f + .45f * fuerza);
        int n = (int) ((tope < 1500 ? 620 : 960) * (.45f + .55f * fuerza)), i = 0;
        for (int k = 0; k < 5; k++) {
            float[] q = CORRIENTES[k]; int hasta = k == 4 ? n : i + (int) (n * q[0]); float h = q[2] * (1 + .10f * Mate.vaiven(t * (.9f + k * .23f) + k * 2.1f));
            for (; i < hasta; i++) {
                float a = Mate.azar(i, 1, 71), b = Mate.azar(i, 2, 71), d = Mate.azar(i, 3, 71), g = Mate.azar(i, 4, 71), e = (a + t * (.17f + .07f * b) / q[2]) % 1; e = e * (.62f + .38f * e); // abajo van lentos y apretados
                float f = e * 10; int j = Math.min(9, (int) f); float radio = R * q[3] * Mate.mezcla(CUERPO[j], CUERPO[j + 1], f - j), giro = (float) Math.PI * (d * 1.16f - .08f) , fuera = (float) Math.sqrt(.10f + .90f * g), bulto = .86f + .28f * Mate.vaiven(e * 9 - t * 2.3f + d * 6);
                float x = (float) Math.cos(giro) * radio * fuera * bulto, z = (float) Math.sin(giro) * radio * fuera * bulto * .85f; // «z» sale del eje hacia quien mira
                float largo = e * h * H, onda = R * ((float) Math.sin(e * h * 5.4f - t * 1.5f) * .50f * e * h + .06f * Mate.vaiven(t * 5 + e * 14)), abre = R * (q[1] * (1 - .18f * e) + q[4] * (float) Math.sin(e * 2.6f)) * (.55f + .45f * fuerza);
                float pie = 1 - Mate.paso(0, .16f, e), ladoZ = (Mate.azar(i, 5, 71) - .5f) * R * .62f; // en el pie, los cubos están regados sobre el papel
                float px = ox + abre + x * (1 + .16f * pie) + onda + inclinaX * e * e * h * 5, py = oy + .10f + largo * sy + z * sz * (1 - .75f * pie), pz = oz - largo * sz + z * .30f + ladoZ * pie + inclinaZ * e * e * 4;
                float lado = c * (.72f + .92f * b * b) * (1 - .50f * e) * Mate.paso(0, .05f, e + .012f) * (1 - Mate.paso(.90f, 1, e)); if (lado < .05f) continue;
                float lejos = Math.abs(x) / (R * .9f), calor = -.04f + .50f * lejos * lejos + .30f * lejos + .86f * e * h + (k == 0 ? 0 : .12f) + (Mate.azar(i, 6, 71) - .5f) * .17f;
                cubo(px, py, pz, lado, tono(calor), Mate.topar(.94f - calor * .40f, .36f, 1));
            }
        }
        for (i = 0; i < 26; i++) { // papel quemado y brasitas alrededor del pie
            float a = Mate.azar(i, 7, 72) * 6.283f, r = R * (.72f + .62f * Mate.azar(i, 8, 72)), b = Mate.azar(i, 9, 72), late = .5f + .5f * Mate.vaiven(t * 1.6f + i * 2.4f);
            cubo(ox + (float) Math.cos(a) * r, oy + .08f, oz + (float) Math.sin(a) * r * .46f + .1f, c * (.34f + .55f * b) * fuerza, b < .55f ? 0x2a1710 : tono(.62f + .25f * late), b < .55f ? .04f : .28f + .30f * late);
        }
    }

    /** Cubos sueltos al pie de la llama y otros que se desprenden de sus puntas. */
    public void sueltos(float ox, float oy, float oz, float t, float alto) {
        if (llama < .3f) return;
        for (int i = 0; i < 8; i++) { float vida = 3.4f + Mate.azar(i, 1, 34) * 2, e = (t + 9 * Mate.azar(i, 2, 34)) / vida; int n = (int) e; e -= n; float d = (Mate.azar(i, n, 35) - .5f) * 2, v = Mate.paso(0, .1f, e) * (1 - Mate.paso(.6f, 1, e)), l = alto * (.45f + .6f * e); if (v > .05f) cubo(ox + d * (2.2f + 2 * e) * escala + inclinaX * e * 4, oy + l * .62f, oz - l * .72f, CELDA * escala * 1.1f * v, tono(.18f + e * .5f), .8f); }
    }

    /** Chispas que nacen en la veta y se dejan llevar. «viento» viene del soplo o del dedo. */
    public void chispas(float ox, float oy, float t, int cuantas, float viento, float largo) {
        for (int i = 0; i < cuantas; i++) {
            float vida = 2.6f + 3.2f * Mate.azar(i, 1, 21), e = (t + vida * Mate.azar(i, 2, 21)) / vida; int ciclo = (int) e; e -= ciclo;
            float z0 = (Mate.azar(i, ciclo, 22) - .5f) * largo, sx = (Mate.azar(i, ciclo, 23) - .5f), sz = Mate.azar(i, ciclo, 24) - .5f;
            float y = oy + e * (7 + 13 * Mate.azar(i, ciclo, 25)) * (1 + viento * .5f), giro = e * 7 + i;
            float x = ox + sx * 1.2f + (sx * 7 + (float) Math.sin(giro) * .9f) * e + inclinaX * e * 6, z = z0 + sz * 4 * e + (float) Math.cos(giro) * .5f * e;
            float vive = Mate.paso(0, .06f, e) * (1 - Mate.paso(.55f, 1, e));
            if (vive > .03f) cubo(x, y, z, (.12f + .16f * Mate.azar(i, ciclo, 26)) * (.4f + .6f * vive), Aspecto.mezcla(chispaA, chispaB, e * 1.3f), .25f + .75f * vive);
        }
    }

    /** Lo que flota sobre las páginas de cada clase: pocas motas, lentas y muy chicas. */
    public void flotar(float t, String que, int n, int a, int b, float medio, float largo, float cx, float presencia) {
        boolean lluvia = que.equals("lluvia"), baja = lluvia || que.equals("hojas") || que.equals("ceniza");
        for (int i = 0; i < n; i++) {
            float vida = lluvia ? 1.3f + Mate.azar(i, 1, 51) : 7 + 5 * Mate.azar(i, 1, 51), e = (t + vida * Mate.azar(i, 2, 51)) / vida; int c = (int) e; e -= c; float s = baja ? 1 - e : e, v = Mate.paso(0, .14f, e) * (1 - Mate.paso(.8f, 1, e)) * presencia; if (v < .05f) continue;
            float x = cx + (Mate.azar(i, c, 52) * 2 - 1) * medio + Mate.vaiven(t * .5f + i * 2) * .9f, z = (Mate.azar(i, c, 53) - .5f) * largo - (lluvia ? 0 : e * 1.5f); cubo(x, papel + .5f + s * 8, z, (lluvia ? .13f : .17f + .13f * Mate.azar(i, 3, 51)) * v, i % 3 == 0 ? b : a, que.equals("ceniza") ? .1f : .55f + .35f * Mate.vaiven(t * 1.4f + i));
        }
    }
    /** Dibujo vivo: un cubo por cuadrito, de pie sobre la página como la llama. Crece desde abajo; «queda» de 0 a 1. */
    public void dibujo(Aspecto.Dibujo d, float ox, float oy, float oz, float alto, float ancho, float t, float queda) {
        if (queda < .02f || d.filas.isEmpty()) return; int f = d.filas.size(); float c = Math.min(alto / f, ancho / d.ancho), sy = .62f, sz = .785f;
        for (int j = 0; j < f; j++) { String l = d.filas.get(j); float h = f - 1 - j; for (int i = 0; i < l.length(); i++) {
            float[] q = d.tintas.get(l.charAt(i)); if (q == null) continue; float nace = Mate.topar((queda * 1.35f - h / f * .8f - Mate.azar(i, j, 56) * .25f) / .3f, 0, 1); if (nace <= .02f) continue;
            float x = (i + .5f - d.ancho / 2f) * c, mece = q[3] == 1 ? h * h / f * .012f * c : 0, luz = q[1] * (q[3] == 2 ? .72f + .28f * Mate.vaiven(t * 1.7f + i * .5f + j * .8f) : 1);
            x += mece * (6 * Mate.vaiven(t * 1.1f + h * .04f) + inclinaX * 14); cubo(ox + x, oy + .12f + h * c * sy + q[2] * c, oz - h * c * sz, c * (.25f + .78f * nace), (int) q[0], luz);
        } }
    }
}
