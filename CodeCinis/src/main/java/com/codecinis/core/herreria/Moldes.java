package com.codecinis.core.herreria;

import java.util.Arrays;

/**
 * Los moldes de la herrería, por familia y por partes, en una hoja de 32 por 48. Las armas llenan el molde con los granos que
 * tenga la pieza; las demás familias traen su cantidad. Sin Minecraft ni Android: es la misma cuenta en el juego y en la tablet.
 */
public final class Moldes {
    public static final int ANCHO = 32, ALTO = 48, N = ANCHO * ALTO, MINIMO = 380, MAXIMO = 600;
    public static final int ARMA = 0, ESCUDO = 1, ARCO = 2, JOYA = 3, ARMADURA = 4;
    public static final String[] FAMILIA = {"arma", "escudo", "arco", "joya", "armadura"};
    /** Nombres internos, en orden fijo: viajan por número. Lo nuevo va al final. */
    public static final String[][][] PARTES = {
        {{"espada", "mazo", "hacha", "lanza", "hoz", "pico", "sierra", "garfio"}, {"recta", "cuernos", "anillo", "sin_cruz"}, {"corto", "pomo", "trenzado"}},
        {{"redondo", "gota", "torre", "media_luna"}, {"umbo", "cruz", "estrella"}, {"borde"}},
        {{"largo", "recurvo", "de_placas"}, {"lisa", "con_guarda"}, {"cuerda"}},
        {{"anillo", "brazalete", "colgante", "broche"}, {"redonda", "gota", "cristal"}, {"engaste"}},
        {{"yelmo", "peto", "grebas", "botas"}, {"remaches", "nervio", "franja"}, {"borde"}}};
    private static final float FUERA = 9;

    private Moldes() {
    }

    /** Cuántas formas hay en una familia. */
    public static int formas(int familia) {
        int n = 1;
        for (String[] p : PARTES[familia]) n *= p.length;
        return n;
    }

    /** Llena el molde. En las armas, «granos» va de {@link #MINIMO} a {@link #MAXIMO}; en las demás no se usa. */
    public static Hoja llena(int familia, int a, int b, int c, int granos) {
        return llena(familia, a, b, c, granos, null, null);
    }

    /** Con el corrimiento que dejó el martillo. Solo las armas se martillan. */
    static Hoja llena(int familia, int a, int b, int c, int granos, float[] dx, float[] dy) {
        boolean[] hay = new boolean[N];
        byte[] parte = new byte[N];
        if (familia != ARMA) {
            for (int i = 0; i < N; i++) {
                float x = i % ANCHO + .5f - 16, y = i / ANCHO + .5f;
                hay[i] = otra(familia, a, b, x, y, parte, i);
            }
            return new Hoja(hay, parte);
        }
        granos = Math.max(MINIMO, Math.min(MAXIMO, granos));
        long[] orden = new long[N];
        for (int i = 0; i < N; i++) {
            float x0 = i % ANCHO + .5f - 16, y0 = i / ANCHO + .5f, x = x0 + (dx == null ? 0 : dx[i]), y = y0 + (dy == null ? 0 : dy[i]);
            float p = punta(a, x, y), q = cruz(b, x, y), m = mango(c, x, y);
            parte[i] = (byte) (p <= q && p <= m ? 0 : q <= m ? 1 : 2);
            float f = Math.min(p, Math.min(q, m));
            if (i / ANCHO >= ALTO - Hoja.MANGO) {
                boolean en = mango(c, x0, y0) < 0;
                f = en ? -99 : 99;
                if (en) parte[i] = 2;
            }
            f += 1e-4f * Math.abs(x0) + (dx == null ? 1e-5f * y0 : 0);
            orden[i] = (long) (int) (f * 1e6f) << 32 | i;
        }
        Arrays.sort(orden);
        for (int k = 0; k < granos; k++) hay[(int) orden[k]] = true;
        return new Hoja(hay, parte);
    }

    // ---------------------------------------------------------------- armas

    private static float punta(int k, float x, float y) {
        switch (k) {
            case 0: return poli(x, y, 0, 2, 4, 7, 3.4f, 32, -3.4f, 32, -4, 7);
            case 1: return Math.min(caja(x, y, -10, 5, 10, 18), caja(x, y, -2, 17, 2, 32));
            case 2: return Math.min(poli(x, y, 1, 6, 12, 3, 13, 13, 11, 22, 1, 17), caja(x, y, -2.2f, 4, 2, 32));
            case 3: return Math.min(poli(x, y, 0, 0, 4.5f, 9, 1.6f, 15, -1.6f, 15, -4.5f, 9), caja(x, y, -1.6f, 13, 1.6f, 32));
            case 4: {
                float g = (float) Math.max(.6, Math.min(2.9, .6 + (Math.atan2(y - 15, x) + Math.PI) * .95));
                float arco = y < 15 || x > 0 ? Math.abs(hip(x, y - 15) - 10.5f) - g : FUERA;
                return Math.min(arco, Math.min(caja(x, y, -1.8f, 24, 1.8f, 32), tramo(x, y, 9.5f, 18, 0, 27, 2.4f, 2.4f)));
            }
            case 5: return Math.min(caja(x, y, -2, 6, 2, 32), Math.min(tramo(x, y, 0, 7, -12, 14, 3, 1), tramo(x, y, 0, 7, 12, 14, 3, 1)));
            case 6: return x > 3 && (int) Math.floor(y) / 2 % 2 == 0 ? 3 : poli(x, y, -4, 4, 5.5f, 4, 5.5f, 32, -4, 32);
            default: return Math.min(y > 9 && x < 0 && y < 16 ? FUERA : Math.abs(hip(x, y - 10) - 7) - 2, caja(x, y, -1.8f, 16, 1.8f, 32));
        }
    }

    private static float cruz(int k, float x, float y) {
        switch (k) {
            case 0: return caja(x, y, -8, 32, 8, 35);
            case 1: return Math.min(tramo(x, y, 0, 34, -9, 29, 2, 1), tramo(x, y, 0, 34, 9, 29, 2, 1));
            case 2: return Math.abs(hip(x, y - 34) - 5) - 1.6f;
            default: return caja(x, y, -2.2f, 31, 2.2f, 36);
        }
    }

    private static float mango(int k, float x, float y) {
        switch (k) {
            case 0: return caja(x, y, -2, 34, 2, 48);
            case 1: return Math.min(caja(x, y, -1.6f, 34, 1.6f, 46), hip(x, y - 45) - 3);
            default: return poli(x, y, -1.8f, 34, 1.8f, 34, 2.6f, 41, 1.8f, 48, -1.8f, 48, -2.6f, 41);
        }
    }

    // ---------------------------------------------------------------- las demás familias

    private static boolean otra(int familia, int a, int b, float x, float y, byte[] parte, int i) {
        float f, borde, centro;
        if (familia == ESCUDO) {
            f = a == 0 ? hip(x, y - 24) - 13.5f : a == 1 ? poli(x, y, -12, 8, 12, 8, 12.5f, 20, 8, 32, 0, 43, -8, 32, -12.5f, 20)
                    : a == 2 ? caja(x, y, -11, 5, 11, 43) : Math.max(hip(x, y - 24) - 14, 9 - hip(x, y - 4));
            float c = a == 1 ? 21 : 24;
            borde = f < 0 ? Math.abs(f + 1.4f) - 1.4f : FUERA;
            centro = f >= 0 ? FUERA : b == 0 ? hip(x, y - c) - 4.2f : b == 1 ? Math.min(caja(x, y, -1.8f, c - 10, 1.8f, c + 10), caja(x, y, -8, c - 2, 8, c + 1.6f))
                    : Math.min(poli(x, y, 0, c - 8, 2.4f, c, 0, c + 8, -2.4f, c), poli(x, y, -8, c, 0, c - 2.4f, 8, c, 0, c + 2.4f));
        } else if (familia == ARCO) {
            f = pala(a, x, y);
            float ex = a == 2 ? -3 : -7;
            borde = b == 0 ? Math.abs(y - 24) < 5 ? Math.abs(x - ex) - 2.6f : FUERA : Math.abs(y - 24) < 6 ? Math.abs(x - ex + 1) - 3.8f : FUERA;
            centro = y > 4 && y < 44 ? Math.abs(x - CUERDA[a]) - .6f : FUERA;
            f = Math.min(f, Math.min(borde, centro));
        } else if (familia == JOYA) {
            float c = LUGAR[a], p = b == 0 ? hip(x, y - c) - 3.6f : b == 1 ? poli(x, y, 0, c - 6, 4, c + 1, 2.4f, c + 4.5f, -2.4f, c + 4.5f, -4, c + 1)
                    : poli(x, y, 0, c - 6.5f, 3.6f, c - 2, 3.6f, c + 2, 0, c + 6, -3.6f, c + 2, -3.6f, c - 2);
            f = Math.min(aro(a, x, y), p - 1.6f);
            borde = p - 1.6f;
            centro = p;
        } else {
            f = placa(a, x, y);
            borde = f < 0 ? Math.abs(f + .9f) - .9f : FUERA;
            centro = f >= 0 ? FUERA : b == 0 ? (int) x % 6 == 0 && (int) y % 6 == 0 ? -1 : FUERA : b == 1 ? Math.abs(x) - 1.4f : Math.abs(y - 20) - 1.6f;
        }
        parte[i] = (byte) (centro < 0 ? 2 : borde < 0 ? 1 : 0);
        return f < 0;
    }

    private static final float[] LUGAR = {17, 10, 34, 24}, CUERDA = {5, 3, 6};

    private static float pala(int k, float x, float y) {
        float t = (y - 24) / 20, u = Math.abs(t);
        if (u > 1) return FUERA;
        float cx = k == 0 ? -7 + 13 * t * t : k == 1 ? -7 + 17 * t * t - 7 * u * u * u * u * u : -3 + 9 * (float) Math.pow(u, 1.2);
        return Math.abs(x - cx) - ((k == 0 ? 1.9f : k == 1 ? 2.1f : 3) - u);
    }

    private static float aro(int k, float x, float y) {
        switch (k) {
            case 0: return Math.abs(hip(x, y - 29) - 9.5f) - 2.1f;
            case 1: return y > 31 && Math.abs(x) < 5 ? FUERA : Math.abs(hip(x, y - 24) - 13) - 2.4f;
            case 2: return Math.min(y < 24 ? Math.abs(hip(x, (y - 14) * .95f) - 11) - 1.1f : FUERA, Math.min(tramo(x, y, -7.5f, 22, 0, 29, 1.1f, 1.1f), tramo(x, y, 7.5f, 22, 0, 29, 1.1f, 1.1f)));
            default: return Math.min(Math.abs((hip(x / 13, (y - 24) / 9) - 1) * 9 + 1.6f) - 1.6f, Math.abs(x) < 12 ? Math.abs(y - 24) - .9f : FUERA);
        }
    }

    private static float placa(int k, float x, float y) {
        float s = Math.abs(x);
        switch (k) {
            case 0: return Math.max(Math.min((hip(x / 12, (y - 22) / 15) - 1) * 12, caja(x, y, -12, 22, 12, 36)), -Math.min(caja(x, y, -8, 23, 8, 27), caja(x, y, -2, 26, 2, 37)));
            case 1: return poli(x, y, -14, 9, -6, 9, -3, 13, 3, 13, 6, 9, 14, 9, 12, 20, 9.5f, 24, 10, 40, -10, 40, -9.5f, 24, -12, 20);
            case 2: return Math.min(caja(x, y, -11, 8, 11, 16), poli(s, y, 11, 14, 2, 14, 3, 42, 10, 42));
            default: return Math.min(poli(s, y, 12, 14, 5, 14, 4, 32, 2, 36, 2, 41, 14, 41, 13, 34), caja(x, y, -6, 24, 6, 26));
        }
    }

    // ---------------------------------------------------------------- distancias: menos de cero es adentro

    private static float hip(float a, float b) {
        return (float) Math.sqrt(a * a + b * b);
    }

    private static float tramo(float x, float y, float ax, float ay, float bx, float by, float r0, float r1) {
        float dx = bx - ax, dy = by - ay, t = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
        return hip(x - ax - t * dx, y - ay - t * dy) - (r0 + (r1 - r0) * t);
    }

    private static float caja(float x, float y, float a, float b, float c, float d) {
        return poli(x, y, a, b, c, b, c, d, a, d);
    }

    private static float poli(float x, float y, float... p) {
        boolean en = false;
        float d = 1e9f;
        for (int i = 0, n = p.length; i < n; i += 2) {
            float a = p[i], b = p[i + 1], c = p[(i + 2) % n], e = p[(i + 3) % n];
            d = Math.min(d, tramo(x, y, a, b, c, e, 0, 0));
            if (b > y != e > y && x < (c - a) * (y - b) / (e - b) + a) en = !en;
        }
        return en ? -d : d;
    }
}
