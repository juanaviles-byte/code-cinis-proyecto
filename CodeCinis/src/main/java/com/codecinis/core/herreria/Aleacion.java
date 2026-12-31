package com.codecinis.core.herreria;

/**
 * Mezclar dos materiales. Cada uno reparte doce puntos entre seis naturalezas, así que ninguno es mejor que otro. Manda el que
 * más hay; si sus magias son distintas, reaccionan.
 */
public final class Aleacion {
    public static final String[] NATURALEZA = {"filo", "peso", "guarda", "agilidad", "magia", "vida"};
    public static final String[] MAGIA = {"alquimia", "vigilia", "sombras", "corrupcion", "virtud", "oficio", "naturaleza", "temple"};
    /** En orden fijo: viajan por número. Lo nuevo va al final. */
    public static final String[] MATERIAL = {"hierro", "cobre", "oro", "netherita", "diamante", "cuarzo", "amatista", "hueso", "madera", "cuero",
        "cinisita", "vigilita", "umbrio", "ambar_de_raiz", "fulgurio", "resonita", "gravita", "azogue", "verdacero", "nubarita", "vacuita", "rencorio",
        "espejuela", "escarchina", "salobrina", "ceralita", "moholita", "turbalita", "lunaria", "campanil", "solera", "goterita", "sordina", "glosita", "votivita", "grana",
        "hilvana", "tizna", "retorna", "apretina", "carmina", "deslada", "lavaria", "codicia", "ladrilla", "corolina", "perlada", "crepuscina", "espinela", "ventolina"};
    /** Los que ya existían antes de la versión 7. Una mezcla hecha solo con ellos se escribe como siempre. */
    static final int ANTIGUOS = 32;
    private static final int[] PUNTOS = {333111, 112341, 111261, 344010, 514110, 311241, 201351, 311313, 111414, 3513,
        311241, 214140, 400521, 12234, 300450, 113340, 164010, 321411, 212214, 101721, 302430, 342030,
        214131, 322131, 312312, 112233, 123114, 143022, 301350, 134022, 322113, 242031, 201531, 211260, 223131, 410412,
        311331, 321141, 123213, 145011, 321114, 212430, 431121, 321231, 135012, 301431, 310440, 321240, 224112, 201522};
    /** Magia de cada material; -1 si no tiene. */
    private static final int[] SUYA = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 0, 1, 2, 6, 5, 1, 7, 0, 6, 4, 2, 3,
        1, 0, 6, 4, 6, 7, 1, 4, 5, 0, 2, 1, 4, 7, 2, 0, 3, 7, 3, 2, 5, 3, 7, 5, 2, 1, 6, 4};
    public final int a, b, cuartos;

    /** «cuartos» es cuánto hay del primero: 4 puro, 3 manda, 2 mitad y mitad. */
    public Aleacion(int a, int b, int cuartos) {
        if (a < 0 || a >= MATERIAL.length || b < 0 || b >= MATERIAL.length || cuartos < 2 || cuartos > 4) throw new IllegalArgumentException("mezcla");
        this.a = a;
        this.b = cuartos == 4 ? a : b;
        this.cuartos = a == b ? 4 : cuartos;
    }

    public static int punto(int material, int naturaleza) {
        int p = PUNTOS[material];
        for (int i = 5; i > naturaleza; i--) p /= 10;
        return p % 10;
    }

    public static int magia(int material) {
        return SUYA[material];
    }

    /** Las seis naturalezas de la mezcla. Siempre suman doce. */
    public float[] reparte() {
        float[] r = new float[6];
        for (int i = 0; i < 6; i++) r[i] = (punto(a, i) * cuartos + punto(b, i) * (4 - cuartos)) / 4f;
        return r;
    }

    /** Número de la reacción entre las dos magias, de 0 a 35, o -1 si alguna no tiene. Da lo mismo el orden. */
    public int reaccion() {
        return cuartos == 4 ? -1 : reaccion(SUYA[a], SUYA[b]);
    }

    public static int reaccion(int m, int n) {
        if (m < 0 || n < 0) return -1;
        int x = Math.min(m, n), y = Math.max(m, n);
        return x * (17 - x) / 2 + y - x;
    }

    /** Una pieza de tres partes: la primera pesa más de la mitad. Un punto más rinde cada vez menos, para que mezclar valga la pena. */
    public static float[] pieza(Aleacion uno, Aleacion dos, Aleacion tres) {
        float[] p = uno.reparte(), q = dos.reparte(), s = tres.reparte(), r = new float[6];
        for (int i = 0; i < 6; i++) r[i] = (float) Math.pow(.55f * p[i] + .2f * q[i] + .25f * s[i], .7);
        return r;
    }

    /** Lo que se nota: el material que manda en la primera parte y el que manda en la tercera. Nunca más de dos. */
    public static int[] efectos(Aleacion uno, Aleacion tres) {
        return uno.a == tres.a ? new int[] {uno.a} : new int[] {uno.a, tres.a};
    }

    /**
     * Dos bytes, como siempre. Si los dos materiales caben en cinco bits, sale igual que antes: las armas ya forjadas y el
     * pedido de la tablet no cambian ni un bit. Si no, el bit 15 avisa la forma nueva: seis bits por material y dos de cuartos.
     * El bit 14 queda libre.
     */
    public int guardada() {
        if (a < ANTIGUOS && b < ANTIGUOS) return a | b << 5 | cuartos << 10;
        return 1 << 15 | a | b << 6 | cuartos - 2 << 12;
    }

    /** Lee la forma vieja y la nueva. Falla, igual que antes, si el dato no vale. */
    public static Aleacion lee(int g) {
        if ((g & 1 << 15) == 0) return new Aleacion(g & 31, g >> 5 & 31, g >> 10 & 7);
        if ((g & 1 << 14) != 0) throw new IllegalArgumentException("mezcla");
        return new Aleacion(g & 63, g >> 6 & 63, (g >> 12 & 3) + 2);
    }
}
