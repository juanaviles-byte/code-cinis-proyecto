package com.codecinis.core.micelio;

/**
 * Mezcla colores como pigmentos, no como luces: amarillo con azul da verde y los contrarios dan tierra.
 * El resultado siempre queda dentro de un rango orgánico. No conoce la pantalla ni el juego. Colores en 0xRRGGBB.
 */
public final class Paleta {
    private Paleta() {}

    /** Los seis hongos, en su orden fijo, y tres pigmentos: turquesa del micelio, tinta y hueso. */
    public static final int RISUENO = 0, DEL_REVES = 1, ECO = 2, GIGANTE = 3, MANSO = 4, FAROL = 5, MICELIO = 6, TINTA = 7, HUESO = 8;
    private static final int[] PIGMENTO = {0xC9A227, 0x2F6FA8, 0xA83232, 0x6F3FA0, 0x5C8F3A, 0xC96A24, 0x1F8F8C, 0x2A201C, 0xD8CCB0};
    public static final int GOTAS = 8;

    public static int pigmento(int i) { return PIGMENTO[i]; }

    /** Mezcla pigmentos según sus gotas. {@code gotas[i]} es cuántas hay del pigmento i. */
    public static int deGotas(int[] gotas) {
        int n = 0, c = 0; int[] col = new int[PIGMENTO.length]; double[] peso = new double[PIGMENTO.length];
        for (int i = 0; i < gotas.length && i < PIGMENTO.length; i++) if (gotas[i] > 0) { col[n] = PIGMENTO[i]; peso[n++] = gotas[i]; c += gotas[i]; }
        if (c == 0) return PIGMENTO[MICELIO];
        return organico(mezcla(col, peso, n));
    }

    /** Un hongo nuevo: el primero manda con dos partes, el segundo pone una. */
    public static int deHongos(int manda, int acompana) {
        return manda == acompana ? PIGMENTO[manda] : organico(mezcla(new int[]{PIGMENTO[manda], PIGMENTO[acompana]}, new double[]{2, 1}, 2));
    }

    /**
     * Un segundo color entra en vetas, sin mezclarse con la base: así el turquesa nunca se pierde.
     * Dice si el cubo (x, y) lleva veta. {@code cuanto} va de 0 a 0,4: la base siempre es la mayoría.
     */
    public static boolean veta(int x, int y, int semilla, double cuanto) {
        double k = Math.max(0, Math.min(.4, cuanto)), a = semilla * .7;
        double onda = Math.sin(x * .55 + 1.9 * Math.sin(y * .37 + a) + a) + .7 * Math.sin(y * .62 + 1.4 * Math.sin(x * .41 - a));
        return onda > 1.55 - 3.4 * k && k > 0;
    }

    public static int sombra(int c) { return conLuz(c, .62, .9); }
    public static int motas(int c) { return conLuz(c, 1.42, .75); }

    /** Pigmentos según Kubelka y Munk, canal por canal, corrigiendo la luz para que mezclar no ensucie. */
    static int mezcla(int[] col, double[] peso, int n) {
        double total = 0, luz = 0; for (int i = 0; i < n; i++) total += peso[i];
        double[] sal = new double[3];
        for (int k = 0; k < 3; k++) {
            double ks = 0;
            for (int i = 0; i < n; i++) { double r = Math.max(.02, Math.min(.98, lineal(canal(col[i], k)))); ks += peso[i] / total * (1 - r) * (1 - r) / (2 * r); }
            sal[k] = 1 + ks - Math.sqrt(ks * ks + 2 * ks);
        }
        for (int i = 0; i < n; i++) luz += peso[i] / total * aLab(lineal(canal(col[i], 0)), lineal(canal(col[i], 1)), lineal(canal(col[i], 2)))[0];
        double[] lab = aLab(sal[0], sal[1], sal[2]);
        double l = lab[0] * .45 + luz * .55, sube = lab[0] > 0 ? Math.min(1.5, l / lab[0]) : 1;
        return deLab(l, lab[1] * sube, lab[2] * sube);
    }

    /** Ni neón ni negro: luz entre 0,30 y 0,80 y un tope de viveza. */
    public static int organico(int c) {
        double[] lab = aLab(lineal(canal(c, 0)), lineal(canal(c, 1)), lineal(canal(c, 2)));
        double viveza = Math.hypot(lab[1], lab[2]), k = viveza > .135 ? .135 / viveza : 1;
        return deLab(Math.max(.30, Math.min(.80, lab[0])), lab[1] * k, lab[2] * k);
    }

    private static int conLuz(int c, double f, double v) {
        double[] lab = aLab(lineal(canal(c, 0)), lineal(canal(c, 1)), lineal(canal(c, 2)));
        return deLab(Math.min(.88, lab[0] * f), lab[1] * v, lab[2] * v);
    }

    /** Qué tan distintos se ven dos colores. Bajo 0,05 cuesta separarlos. */
    public static double distancia(int a, int b) {
        double[] x = aLab(lineal(canal(a, 0)), lineal(canal(a, 1)), lineal(canal(a, 2))), y = aLab(lineal(canal(b, 0)), lineal(canal(b, 1)), lineal(canal(b, 2)));
        return Math.sqrt((x[0] - y[0]) * (x[0] - y[0]) + (x[1] - y[1]) * (x[1] - y[1]) + (x[2] - y[2]) * (x[2] - y[2]));
    }

    private static int canal(int c, int k) { return c >> (16 - 8 * k) & 255; }
    private static double lineal(int v) { double s = v / 255.0; return s <= .04045 ? s / 12.92 : Math.pow((s + .055) / 1.055, 2.4); }
    private static int byteDe(double l) { l = Math.max(0, Math.min(1, l)); return (int) Math.round(255 * (l <= .0031308 ? 12.92 * l : 1.055 * Math.pow(l, 1 / 2.4) - .055)); }

    private static double[] aLab(double r, double g, double b) {
        double l = Math.cbrt(.4122214708 * r + .5363325363 * g + .0514459929 * b), m = Math.cbrt(.2119034982 * r + .6806995451 * g + .1073969566 * b), s = Math.cbrt(.0883024619 * r + .2817188376 * g + .6299787005 * b);
        return new double[]{.2104542553 * l + .7936177850 * m - .0040720468 * s, 1.9779984951 * l - 2.4285922050 * m + .4505937099 * s, .0259040371 * l + .7827717662 * m - .8086757660 * s};
    }

    private static int deLab(double L, double a, double b) {
        double l = L + .3963377774 * a + .2158037573 * b, m = L - .1055613458 * a - .0638541728 * b, s = L - .0894841775 * a - 1.2914855480 * b;
        l = l * l * l; m = m * m * m; s = s * s * s;
        return byteDe(4.0767416621 * l - 3.3077115913 * m + .2309699292 * s) << 16 | byteDe(-1.2684380046 * l + 2.6097574011 * m - .3413193965 * s) << 8 | byteDe(-.0041960863 * l - .7034186147 * m + 1.7076147010 * s);
    }
}
