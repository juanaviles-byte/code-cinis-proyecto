package nexo.motor;

/** Las construcciones de ejemplo. En el juego llegarán bloque por bloque; aquí se arman por código. */
public final class Maquetas {
    private Maquetas() {}
    private static float a(int x, int y, int s) { return Mate.azar(x, y, s); }
    private static final int PASTO = 0x6fae3e, TIERRA = 0x7a5233, PIEDRA = 0x8b8b90, OSCURA = 0x5d5e66, COBRE = 0xc8764a, TRONCO = 0x6b4a2c, HOJA = 0x3f7d2c, SENDA = 0xc2a066;

    static void copa(Maqueta m, int x, int y, int z, int r) { for (int j = 0; j <= r + 1; j++) for (int k = -r; k <= r; k++) for (int i = -r; i <= r; i++) { int d = Math.abs(i) + Math.abs(k); if (j == r + 1 ? d > r - 1 : d > r * 2 - (j == 0 ? 1 : 0) || d == r * 2 && a(x + i, z + k * 3 + j, 44) > .5f) continue; m.pon(x + i, y + j, z + k, a(x + i + j, z + k, 45) > .7f ? 0x56993a : HOJA); } }
    static void arbolito(Maqueta m, int x, int y, int z, int alto, int r) { for (int j = 0; j < alto; j++) m.pon(x, y + j, z, TRONCO); copa(m, x, y + alto - 1, z, r); }

    /** Hoy: la casa y su entorno. */
    static Maqueta hoy() {
        Maqueta m = new Maqueta(19, 13, 19);
        for (int z = 0; z < 19; z++) for (int x = 0; x < 19; x++) { m.pon(x, 0, z, a(x, z, 46) > .5f ? 0x6b4529 : TIERRA).pon(x, 1, z, TIERRA); double s = Math.abs(x - (9 + 2.4 * Math.sin(z * .45))); m.pon(x, 2, z, z > 9 && s < 1.6 ? SENDA : a(x, z, 47) > .75f ? 0x7fbc49 : PASTO); if (a(x, z, 48) > .93f && z > 9 && s > 2) m.pon(x, 3, z, a(x, z, 49) > .5f ? 0xf0c040 : 0xd8573a); }
        for (int y = 3; y <= 6; y++) for (int z = 4; z <= 9; z++) for (int x = 3; x <= 10; x++) if (x == 3 || x == 10 || z == 4 || z == 9) m.pon(x, y, z, (x == 3 || x == 10) && (z == 4 || z == 9) ? 0x5e3f24 : 0xa87846);
        m.quita(7, 3, 9).quita(7, 4, 9); m.pon(7, 3, 8, 0x3a2616).pon(7, 4, 8, 0x3a2616); m.pon(4, 4, 9, 0xffd277, .9f).pon(5, 4, 9, 0xffd277, .9f).pon(9, 4, 9, 0xffd277, .9f).pon(10, 4, 6, 0xffd277, .9f).pon(10, 4, 7, 0xffd277, .9f);
        for (int k = 0; k < 4; k++) for (int x = 2; x <= 11; x++) { m.pon(x, 7 + k, 3 + k, 0x8a4a2c).pon(x, 7 + k, 10 - k, 0x8a4a2c); if (k < 3) for (int z = 4 + k; z < 10 - k; z++) if (x == 3 || x == 10) m.pon(x, 7 + k, z, 0xa87846); }
        m.pon(9, 9, 4, PIEDRA).pon(9, 10, 4, PIEDRA).pon(9, 11, 4, PIEDRA);
        arbolito(m, 15, 3, 4, 4, 2); arbolito(m, 2, 3, 14, 3, 1); arbolito(m, 16, 3, 15, 3, 2);
        for (int z = 9; z <= 11; z++) for (int x = 13; x <= 15; x++) m.pon(x, 3, z, x == 14 && z == 10 ? 0x3f8fd0 : PIEDRA); m.pon(13, 4, 10, TRONCO).pon(15, 4, 10, TRONCO).pon(13, 5, 10, TRONCO).pon(15, 5, 10, TRONCO).pon(13, 6, 10, 0x8a4a2c).pon(14, 6, 10, 0x8a4a2c).pon(15, 6, 10, 0x8a4a2c);
        return m.ordenar();
    }
    static final int AX = 43, AY = 47, AZ = 19;
    /** Árbol de brasas: lo despierto arde en las puntas; lo demás espera, sin decir cuánto falta. «puntas» recibe dónde arde. */
    static Maqueta arbol(int[] tono, java.util.List<float[]> puntas) {
        Maqueta m = new Maqueta(AX, AY, AZ); float cx = AX / 2f, cz = AZ / 2f;
        for (int i = 0; i < 9; i++) { double g = Math.PI * (i + .5) / 9 * 2; rama(m, tono, null, new float[] {cx, 4, cz}, new float[] {(float) Math.cos(g), -.30f - .12f * (i % 2), (float) Math.sin(g) * .5f}, 7 + 5 * a(i, 1, 60), 1.4f, 0, i + 70); }
        rama(m, tono, puntas, new float[] {cx, 3, cz}, new float[] {.03f, 1, 0}, 13, 2.7f, 0, 3); return m.ordenar();
    }
    private static void rama(Maqueta m, int[] tono, java.util.List<float[]> puntas, float[] p, float[] d, float largo, float grueso, int nivel, int s) {
        float x = p[0], y = p[1], z = p[2], l = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), dx = d[0] / l, dy = d[1] / l, dz = d[2] / l; int n = Math.round(largo * 1.4f);
        for (int i = 0; i <= n; i++) { float t = (float) i / n, r = grueso * (1 - .45f * t); int q = (int) Math.ceil(r);
            for (int c = -q; c <= q; c++) for (int b = -q; b <= q; b++) for (int k = -q; k <= q; k++) if (c * c + b * b + k * k <= r * r + .3f) { int X = Math.round(x + k), Y = Math.max(0, Math.round(y + b)), Z = Math.round(z + c); float g = a(X * 3 + Z, Y, 61); boolean brasa = grueso > .8f && g > .92f; if (!m.hay(X, Y, Z)) m.pon(X, Y, Z, brasa ? tono[1] : g > .5f ? Aspecto.mezcla(tono[0], 0x8a7668, .28f) : tono[0], brasa ? .8f : 0); }
            x += dx / 1.4f; y += dy / 1.4f; z += dz / 1.4f; dx += (a(i / 3, s, 62) - .5f) * .20f; dy += (a(i / 3, s, 63) - .5f) * .12f + (puntas != null ? .02f : 0); dz += (a(i / 3, s, 64) - .5f) * .14f; x = Mate.topar(x, 2, AX - 3); z = Mate.topar(z, 2, AZ - 3); }
        if (puntas == null) return; int X = Math.round(x), Y = Math.round(y), Z = Math.round(z);
        if (tono[2] != 0 && nivel >= 3) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) for (int k = -2; k <= 2; k++) if (Math.abs(k) + Math.abs(b) + Math.abs(c) < 3 && a(X + k + b * 7, Z + c + s, 69) > .25f && !m.hay(X + k, Y + b, Z + c)) m.pon(X + k, Y + b, Z + c, a(X + k, Y + b + c, 59) > .6f ? Aspecto.mezcla(tono[2], 0xffffff, .22f) : tono[2]);
        if (nivel == 4) { if (a(s, 0, 65) > .52f && Y < AY - 2) { for (int k = 0; k < 4; k++) m.pon(X + (k & 1), Y + (k >> 1), Z + (tono[2] != 0 ? 2 : 0), k == 0 ? 0xffe08a : tono[3], 1); puntas.add(new float[] {X + 1, Y + 1, Z + (tono[2] != 0 ? 3 : 1)}); } return; }
        int hijos = nivel == 0 ? 4 : nivel == 2 ? 3 : 2; for (int h = 0; h < hijos; h++) { float g = (h / (hijos - 1f) - .5f) * (nivel == 0 ? 2.3f : 1.45f) + (a(s, h, 66) - .5f) * .35f, co = (float) Math.cos(g), se = (float) Math.sin(g); rama(m, tono, puntas, new float[] {x, y, z}, new float[] {dx * co + dy * se, dy * co - dx * se + .12f, dz + (a(s, h, 67) - .5f) * .7f}, largo * (.60f + .12f * a(s, h, 68)), Math.max(.4f, grueso * .56f), nivel + 1, s * 5 + h + 1); }
    }
    static final int ISLA = 23;
    /** Por dónde va la senda de la isla, de 0 a 1. */
    static float sendaX(float u) { return 2.5f + 16 * u; } static float sendaZ(float u) { return 11.5f + 7 * (float) Math.cos(u * 5.2f); }
    private static float cerca(float x, float z) { float m = 99; for (int i = 0; i <= 40; i++) m = Math.min(m, (float) Math.hypot(sendaX(i / 40f) - x, sendaZ(i / 40f) - z)); return m; }
    /** Isla de la misión: una senda con huellas que llega a un claro entre espinos. */
    static Maqueta isla(int[] tono) {
        Maqueta m = new Maqueta(ISLA, 14, ISLA); float fx = sendaX(1), fz = sendaZ(1), c = ISLA / 2f - .5f;
        for (int z = 0; z < ISLA; z++) for (int x = 0; x < ISLA; x++) {
            float centro = (float) Math.hypot(x - c, z - c), borde = 11.2f + 1.3f * (a(x / 3, z / 3, 58) - .5f) - centro; if (borde < 0) continue; float s = cerca(x, z), claro = (float) Math.hypot(x - fx, z - fz), agua = (float) Math.hypot(x - 11, (z - 13) * 1.2f); int h = 3 + (int) (Mate.topar(Math.min(s, claro) - 2, 0, 5) * .7f * (z < 9 || x < 5 ? 1.3f : .5f) * a(x / 2, z / 2, 57)); if (agua < 2.6f) h = 3;
            for (int y = Math.max(0, 3 - (int) (borde * 1.3f)); y <= h; y++) m.pon(x, y, z, y < 2 ? PIEDRA : y == 2 && a(x, z, 56) > .5f ? OSCURA : TIERRA); m.pon(x, h, z, agua < 2.2f ? 0x3d86c4 : s < 1.1f || claro < 2.4f ? tono[1] : h > 6 && a(x, z, 70) > .4f ? PIEDRA : a(x, z, 71) > .7f ? Aspecto.mezcla(tono[0], 0xffffff, .16f) : tono[0]);
            if (claro < 3.2f && claro > 2 && a(x, z, 72) > .35f && s > 1.3f) { m.pon(x, h + 1, z, tono[3]); if (a(x, z, 73) > .4f) m.pon(x, h + 2, z, tono[3]); }
            else if (s > 2.4f && claro > 4 && agua > 3 && borde > 1.6f && x % 4 == 1 && z % 4 == 2 && a(x, z, 74) > .3f) { for (int j = 1; j <= 2; j++) m.pon(x, h + j, z, TRONCO); for (int j = 0; j < 3; j++) for (int k = -1; k <= 1; k++) for (int i = -1; i <= 1; i++) if (Math.abs(i) + Math.abs(k) < (j == 2 ? 1 : 2) || j == 1) m.pon(x + i, h + 3 + j, z + k, a(x + i + j, z + k, 45) > .7f ? Aspecto.mezcla(tono[2], 0xffffff, .16f) : tono[2]); }
        }
        return m.ordenar();
    }
    /** Lo que falta poner en el altar de ejemplo. */
    static final int[][] FALTAN = {{12, 6, 12}, {7, 9, 2}};
    /** Altar de brasa: el ritual de ejemplo. */
    public static Maqueta altar() {
        Maqueta m = new Maqueta(15, 11, 15); m.caja(0, 0, 0, 14, 0, 14, OSCURA).caja(1, 1, 1, 13, 1, 13, PIEDRA); for (int z = 2; z < 13; z++) for (int x = 2; x < 13; x++) if ((x + z) % 2 == 0) m.pon(x, 1, z, 0x74757c);
        for (int s = 0; s < 4; s++) { int x = s % 2 == 0 ? 2 : 12, z = s < 2 ? 2 : 12, al = s < 2 ? 7 : 5; m.pon(x, 2, z, COBRE); for (int y = 3; y <= al; y++) m.pon(x, y, z, y % 2 == 0 ? PIEDRA : OSCURA); m.pon(x, al + 1, z, COBRE); }
        for (int x = 3; x <= 11; x++) { int y = 8 + (Math.abs(x - 7) < 3 ? 1 : 0); m.pon(x, y, 2, OSCURA); if (Math.abs(x - 7) == 3) m.pon(x, 9, 2, OSCURA); }
        m.caja(5, 2, 5, 9, 2, 9, OSCURA).caja(6, 3, 6, 8, 3, 8, COBRE).pon(7, 3, 7, 0xffb040, 1).pon(6, 2, 10, PIEDRA).pon(7, 2, 10, PIEDRA).pon(8, 2, 10, PIEDRA); for (int i = 0; i < 4; i++) { int[] q = {4, 7, 10, 7, 7, 4, 7, 10}; m.pon(q[i * 2], 1, q[i * 2 + 1], 0xff7a1c, .8f); }
        for (int[] f : FALTAN) m.quita(f[0], f[1], f[2]); return m.ordenar();
    }
    public static final int LADO = 16, TERRENO = 18; static int lugar(int c) { return c + (c >= 8 ? 2 : 0); }
    /** Terreno del Botánico: cuatro parcelas y una senda en cruz. */
    public static Maqueta terreno() {
        Maqueta m = new Maqueta(TERRENO, 3, TERRENO); for (int z = 0; z < TERRENO; z++) for (int x = 0; x < TERRENO; x++) { boolean senda = x == 8 || x == 9 || z == 8 || z == 9; m.pon(x, 0, z, a(x, z, 75) > .5f ? 0x5a3a26 : 0x6b4630).pon(x, 1, z, senda ? 0x5e412c : 0x7a5136); if (!senda) labrar(m, x, z); } return m.ordenar();
    }
    static void labrar(Maqueta m, int x, int z) { m.pon(x, 2, z, a(x, z, 76) > (x == 0 || z == 0 || x == TERRENO - 1 || z == TERRENO - 1 ? .45f : .95f) ? a(x, z, 79) > .5f ? 0x7fa83f : 0x6b9434 : z % 2 == 0 ? 0xa06a42 : 0x8a5836); }
    /** Una planta de 3×3 cubitos en el jardín fino. «t» es su turno al nacer. */
    public static void planta(Maqueta j, int cx, int cz, int cual, float t) {
        int x = cx * 3 + 1, z = cz * 3 + 1, al = 2 + (int) (a(cx, cz, 77) * 3); int[] flor = {0xff9a2a, 0xffd23c, 0xf2622e}; 
        for (int y = 0; y < al; y++) pon(j, x, y, z, 0x4f9a2f, 0, t, al); pon(j, x - 1, 0, z, 0x5fae38, 0, t, al); pon(j, x + 1, al > 3 ? 1 : 0, z, 0x6fc040, 0, t, al);
        if (cual % 4 == 3) { for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) { pon(j, x + i, al, z + k, 0x57a634, 0, t, al); if (i == 0 || k == 0) pon(j, x + i, al + 1, z + k, 0x7ccb48, .12f, t, al); } return; }
        int c = flor[cual % 4]; pon(j, x, al, z, 0xffe9a0, .7f, t, al); pon(j, x - 1, al, z, c, .45f, t, al); pon(j, x + 1, al, z, c, .45f, t, al); pon(j, x, al, z - 1, c, .45f, t, al); pon(j, x, al, z + 1, c, .45f, t, al); if (cual % 2 == 0) pon(j, x, al + 1, z, c, .5f, t, al);
    }
    private static void pon(Maqueta j, int x, int y, int z, int c, float luz, float t, int al) { j.pon(x, y, z, c, luz); j.ordenDe(x, y, z, Math.min(1, t * .8f + y / (al + 2f) * .2f)); }
}
