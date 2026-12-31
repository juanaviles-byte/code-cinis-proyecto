package nexo.motor;

/** Lo que vive sobre la mesa. Cada objeto es un control: farol, tintero, brújula, mochila y palanca. */
final class Objetos {
    private Objetos() {}
    private static final int HIERRO = Malla.rgb(0x3d4148), HIERRO2 = Malla.rgb(0x2c2f35), LATON = Malla.rgb(0xb08a4a), COBRE = Malla.rgb(0xc2714d), CUERO = Malla.rgb(0x9c5530), CUERO2 = Malla.rgb(0x7d4022), PALO = Malla.rgb(0x9c6238);

    static float[] aro(float cx, float cy, float cz, float rx, float ry, int plano, int n, double desde, double hasta) {
        float[] p = new float[(n + 1) * 3];
        for (int i = 0; i <= n; i++) { double a = desde + (hasta - desde) * i / n; float u = (float) Math.cos(a) * rx, w = (float) Math.sin(a) * ry; p[i * 3] = cx + u; p[i * 3 + 1] = cy + (plano == 0 ? w : 0); p[i * 3 + 2] = cz + (plano == 0 ? 0 : w); }
        return p;
    }

    /** Media tapa de cuero bajo las páginas y los objetos: -1 la izquierda, 1 la derecha. */
    static void cuero(Malla m, float y, int lado) { m.tela(24, 40, (u, w, p) -> { p[0] = (lado < 0 ? u - 1 : u) * 33; p[1] = y; p[2] = w * 55 - 22; }, 33 / 13f, 55 / 13f, false, Malla.rgb(0x4e2a19)); }

    /** Broche: deja el libro apoyado, sin hacer caso a los roces. */
    static void brocheCuero(Malla m) { m.caja(0, .12f, 0, 7.4f, .5f, 3.6f, .2f, 1 / 13f, CUERO); }
    static void broche(Malla m) {
        for (int s = -1; s <= 1; s += 2) m.caja(s * 2.2f, .75f, 0, .8f, .8f, 5.4f, .2f, .1f, COBRE).caja(0, .75f, s * 2.3f, 5.2f, .8f, .8f, .2f, .1f, COBRE);
        m.torno(new float[] {1.25f, .3f, 1.25f, .9f, 1.0f, 1.3f, .5f, 1.5f, 0, 1.55f}, 16, .1f, COBRE);
    }

    static void farolHierro(Malla m) {
        m.caja(0, .45f, 0, 7.4f, .9f, 7.4f, .16f, .1f, HIERRO).caja(0, 1.15f, 0, 6.2f, .6f, 6.2f, .12f, .1f, HIERRO2);
        for (int e = 0; e < 4; e++) m.caja((e & 1) * 5 - 2.5f, 4.9f, (e >> 1) * 5 - 2.5f, .7f, 7, .7f, .1f, .1f, HIERRO);
        for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k += 2) { // rejas en cruz de cada vidrio
            m.en(Mate.mover(0, 4.9f, s * 2.55f), Mate.girar(2, k * 52)).caja(0, 0, 0, 7.6f, .16f, .16f, .04f, .1f, HIERRO2);
            m.en(Mate.mover(s * 2.55f, 4.9f, 0), Mate.girar(0, k * 52)).caja(0, 0, 0, .16f, .16f, 7.6f, .04f, .1f, HIERRO2);
        }
        m.en().caja(0, 8.6f, 0, 8, .8f, 8, .16f, .1f, HIERRO).caja(0, 9.4f, 0, 6.4f, .9f, 6.4f, .2f, .1f, HIERRO2).caja(0, 10.3f, 0, 4.4f, 1.1f, 4.4f, .24f, .1f, HIERRO).caja(0, 11.2f, 0, 2.2f, .9f, 2.2f, .2f, .1f, HIERRO2);
        m.tubo(aro(0, 13.1f, 0, 1.7f, 1.7f, 0, 20, 0, Math.PI * 2), .2f, 1, 8, true, .1f, HIERRO);
    }
    static void farolVidrio(Malla m) { int c = Malla.rgb(0xffd9a0); for (int s = -1; s <= 1; s += 2) m.caja(0, 4.9f, s * 2.4f, 4.6f, 6.6f, .08f, .02f, .1f, c).caja(s * 2.4f, 4.9f, 0, .08f, 6.6f, 4.6f, .02f, .1f, c); }
    static void farolLlama(Malla m) { m.caja(0, 2, 0, 1.5f, 1.3f, 1.5f, .15f, .1f, Malla.rgb(0xe8d9b8, .05f)).caja(0, 3.5f, 0, 1.0f, 1.5f, 1.0f, .12f, .1f, Malla.rgb(0xff9d2e, .8f)).caja(.08f, 4.5f, 0, .6f, 1.0f, .6f, .1f, .1f, Malla.rgb(0xffcf62, 1)); }

    // Frasco cuadrado de hombros altos, como el de la imagen aprobada: se ve la tinta por dentro.
    static void tinteroVidrio(Malla m) { int c = Malla.rgb(0xc4d6da); m.caja(0, 2.5f, 0, 6.6f, 4.8f, 5.6f, .7f, .1f, c); m.torno(new float[] {2.3f, 4.8f, 1.7f, 5.2f, 1.7f, 6.3f, 2.3f, 6.5f, 2.3f, 7.1f, 1.6f, 7.2f}, 20, .1f, c); }
    static void tinteroTinta(Malla m) { m.caja(0, 1.95f, 0, 5.9f, 3.3f, 4.9f, .5f, .1f, Malla.rgb(0x10131f)).caja(0, 3.62f, 0, 5.7f, .06f, 4.7f, .02f, .1f, Malla.rgb(0x2c3a5c)); }
    static void pluma(Malla m) {
        float[] eje = new float[27]; for (int i = 0; i < 9; i++) { float t = i / 8f; eje[i * 3] = -t * t * 3.4f; eje[i * 3 + 1] = t * 13.5f; eje[i * 3 + 2] = -t * 1.5f; }
        m.tubo(eje, .11f, 1, 6, false, .1f, Malla.rgb(0xd9d2c2));
        for (int lado = -1; lado <= 1; lado += 2) { final int s = lado; m.tela(18, 3, (u, w, p) -> { // barbas: anchas al centro, con cortes
            float t = .24f + u * .78f, corte = Mate.azar((int) (u * 18.99f), s + 3, 71) * .35f, an = (float) (Math.pow(Math.sin(Math.min(1, u * 1.04f) * Math.PI), .6) * 1.75f) * (1 - corte * w);
            p[0] = -t * t * 3.4f + s * an * w * .93f - w * .2f; p[1] = t * 13.5f + an * w * .55f; p[2] = -t * 1.5f + w * w * .35f; }, 1, .3f, true, Malla.rgb(0xf4f0e6, .17f)); }
    }

    static void brujula(Malla m) {
        m.torno(new float[] {0, .05f, 3.1f, .05f, 3.1f, .05f, 3.4f, .35f, 3.4f, .95f, 3.2f, 1.25f, 2.85f, 1.3f, 2.85f, 1.3f, 2.7f, .95f}, 32, .1f, LATON);
        m.tubo(aro(4.15f, .5f, 1.6f, .95f, .95f, 1, 16, 0, Math.PI * 2), .17f, 1, 8, true, .1f, LATON).caja(3.45f, .55f, 1.25f, .7f, .5f, .6f, .1f, .1f, LATON);
    }
    static void brujulaEsfera(Malla m) {
        m.torno(new float[] {2.72f, .93f, 0, .93f}, 32, .1f, Malla.rgb(0xe6d3a6)); int t = Malla.rgb(0x5a3b20), claro = Malla.rgb(0xb79a68);
        for (int i = 0; i < 4; i++) for (int k = 0; k < 6; k++) m.en(Mate.girar(1, i * 90)).caja(0, .95f, .45f + k * .33f, (6 - k) * .13f, .03f, .33f, .01f, .1f, claro); // rosa de los vientos hecha de cuadritos
        m.en().caja(-.24f, .97f, -2.25f, .13f, .04f, .62f, .01f, .1f, t).caja(.24f, .97f, -2.25f, .13f, .04f, .62f, .01f, .1f, t).caja(0, .97f, -2.25f, .16f, .04f, .3f, .01f, .1f, t); // la N
    }
    /** Una sola aguja: roja, larga y afinada, con su eje de latón. */
    static void brujulaAguja(Malla m) { int c = Malla.rgb(0xd0341c, .22f); for (int k = 0; k < 7; k++) m.caja(0, 1.14f, -.1f - k * .33f, .62f - k * .08f, .14f, .35f, .04f, .1f, c); m.torno(new float[] {.42f, 1.05f, .42f, 1.3f, 0, 1.38f}, 14, .1f, LATON); }

    static void mochila(Malla m) {
        m.caja(0, 3, 0, 9.6f, 6, 4.8f, .7f, .11f, CUERO).caja(0, 4.7f, .35f, 10, 3.6f, 5, .55f, .11f, CUERO2).caja(0, 2, 2.6f, 5.6f, 2.8f, .9f, .3f, .11f, CUERO2);
        for (int s = -1; s <= 1; s += 2) m.caja(s * 5.1f, 2.4f, 0, 1.2f, 3.4f, 3.2f, .35f, .11f, CUERO2);
        m.caja(0, 3.6f, 3, 1.2f, 3.8f, .25f, .08f, .11f, PALO);
        m.tubo(aro(0, 6.3f, -.6f, 1.7f, 1.5f, 0, 12, 0, Math.PI), .3f, .7f, 8, false, .1f, CUERO2);
        float[] c = {5.3f, 4.4f, 0, 6.1f, 3.4f, .8f, 6.3f, 1.6f, 1.8f, 6.0f, .4f, 2.6f, 5.0f, .3f, 3.3f, 3.4f, .3f, 4.0f}; m.tubo(c, .42f, .4f, 8, false, .1f, CUERO);
    }
    static void mochilaMetal(Malla m) { for (int s = -1; s <= 1; s += 2) m.caja(s * .85f, 3.1f, 3.15f, .28f, 1.6f, .3f, .08f, .1f, LATON).caja(0, 3.1f + s * .72f, 3.15f, 1.9f, .28f, .3f, .08f, .1f, LATON); m.caja(.1f, 3.1f, 3.3f, 1.3f, .2f, .16f, .05f, .1f, LATON); }

    static void palancaBase(Malla m) { m.caja(0, .6f, 0, 8, 1.2f, 7, .28f, 1 / 12f, Malla.rgb(0x5a3520)).caja(0, 1.4f, 0, 5.4f, .6f, 5, .16f, 1 / 12f, Malla.rgb(0x4a2a18)); }
    static void palancaMetal(Malla m) {
        for (int e = 0; e < 4; e++) m.en(Mate.mover((e & 1) * 6 - 3, 1.2f, (e >> 1) * 5 - 2.5f)).torno(new float[] {.55f, 0, .5f, .22f, .25f, .38f, 0, .42f}, 12, .1f, COBRE);
        for (int s = -1; s <= 1; s += 2) m.en(Mate.mover(s * 1.35f, 1.6f, 0), Mate.girar(1, 90)).tubo(aro(0, 0, 0, 2, 2.1f, 0, 16, 0, Math.PI), .34f, .8f, 8, false, .1f, COBRE);
        m.en(Mate.mover(0, 1.9f, 0), Mate.girar(2, 90)).torno(new float[] {.45f, -1.9f, .45f, 1.9f}, 12, .1f, HIERRO); m.en();
    }
    /** El mango gira alrededor del eje: su origen es el centro del eje. */
    static void palancaMango(Malla m) { m.torno(new float[] {.32f, 0, .32f, 3.6f}, 12, .1f, COBRE); m.torno(new float[] {.45f, 3.4f, .62f, 3.7f, .8f, 5.2f, .72f, 7, .5f, 7.5f, 0, 7.6f}, 14, .1f, Malla.rgb(0x7b3f22)); }
}
