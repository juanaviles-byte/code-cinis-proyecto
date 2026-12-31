package com.codecinis.core.vestuario;

/** La hoja con todos los materiales, grano por grano. Se dibuja por código: no hay imagen que mantener. */
public final class Hoja {
    private Hoja() { }

    /** 512 × 512, en AARRGGBB. */
    public static int[] pinta(Vestuario v) {
        int n = Vestuario.HOJA, l = Vestuario.CUADRO; int[] px = new int[n * n];
        for (Vestuario.Material m : v.materiales.values()) { int ox = m.lugar() % 16 * l, oy = m.lugar() / 16 * l; long s = m.nombre().hashCode() * 0x9E3779B97F4A7C15L;
            for (int y = 0; y < l; y++) for (int x = 0; x < l; x++) px[(oy + y) * n + ox + x] = 0xff000000 | m.color()[grano(m.grano(), x, y, s)]; }
        return px;
    }
    private static int az(long s, int x, int y) { return Armado.revuelve(s, x * 73 + y * 1511 + 5) % 100; }
    /** Manchas: el mismo azar, más ancho y más alto. */
    private static int mancha(long s, int x, int y, int w, int h) { return Armado.revuelve(s, Math.floorDiv(x, w) * 131 + Math.floorDiv(y, h) * 977 + 11) % 100; }
    /** De 0, claro, a 3, oscuro. */
    private static int grano(String g, int x, int y, long s) {
        int a = az(s, x, y), b;
        switch (g) {
            case "liso": return a < 6 ? 0 : a < 90 ? 1 : 2;
            case "arena": return a < 22 ? 0 : a < 68 ? 1 : a < 93 ? 2 : 3;
            case "veta": b = mancha(s, x + mancha(s, 0, y, 1, 1) % 9, y, 7, 1); return b < 25 ? 0 : b < 68 ? 1 : b < 92 ? 2 : 3;
            case "tabla": if (y % 5 == 4) return 3; b = mancha(s, x + y * 5, y, 6, 1); if ((x + y / 5 * 11) % 17 == 0) return 3; return b < 28 ? 0 : b < 80 ? 1 : 2;
            case "corteza": b = mancha(s, x, y + mancha(s, x, 0, 1, 1) % 7, 1, 6); return b < 18 ? 0 : b < 50 ? 1 : b < 78 ? 2 : 3;
            case "tejido": return (x + y & 1) == 0 ? (a < 80 ? 1 : 0) : (x % 4 == 1 ? 2 : a < 50 ? 1 : 2);
            case "punto": { int q = x % 4, r = y + (q == 1 || q == 2 ? 1 : 0); return q == 0 ? 2 : r % 3 == 0 ? (a < 50 ? 2 : 1) : r % 3 == 1 ? 0 : 1; }
            case "ladrillo": if (y % 4 == 3 || (x + (y / 4 % 2) * 4) % 8 == 7) return 3; b = mancha(s, x + (y / 4 % 2) * 4, y, 8, 4); return a < 10 ? 2 : b < 30 ? 0 : b < 75 ? 1 : 2;
            case "hoja": b = mancha(s, x + y / 2 % 2, y, 2, 2); return (b + a / 4) < 26 ? 0 : b < 58 ? 1 : b < 88 ? 2 : 3;
            case "metal": if (y % 8 == 0) return 0; if (y % 8 == 7) return 2; return a < 5 ? 0 : a < 86 ? 1 : a < 97 ? 2 : 3;
            case "papel": return y % 4 == 2 && x % 13 > 1 && a < 74 ? 2 : a < 40 ? 0 : a < 97 ? 1 : 2;
            case "teja": { int q = (x + (y / 4 % 2) * 3) % 6; if (y % 4 == 3) return 3; if (q == 5) return 2; b = mancha(s, x + (y / 4 % 2) * 3, y, 6, 4); return b < 35 ? 0 : 1; }
            case "hilo": return (x + y) % 4 == 0 ? 2 : (x + y) % 4 == 1 ? 0 : a < 80 ? 1 : 2;
            case "pelo": b = mancha(s, x, y + mancha(s, x, 3, 1, 1) % 4, 1, 3); return b < 30 ? 0 : b < 65 ? 1 : b < 92 ? 2 : 3;
            default: throw new IllegalArgumentException("no conozco el grano «" + g + "»");
        }
    }
}
