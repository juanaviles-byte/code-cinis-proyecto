package nexo.motor;

/** Piezas torneadas abiertas al frente, para ver lo que tienen dentro: urnas, tubos, campanas. */
final class Torneado {
    private Torneado() {}
    /** Un gajo del torno: «perfil» son pares radio-altura; los grados van desde la derecha (0) hacia el frente (90). «dentro» mira hacia el eje. Un punto repetido marca un filo. */
    static Malla gajo(Malla m, float[] perfil, float desde, float hasta, int lados, boolean dentro, int c) {
        int n = perfil.length / 2, base = m.nv; float largo = 0; for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1); if (i > 0 && igual(perfil, i, i - 1)) a = i; if (i < n - 1 && igual(perfil, i, i + 1)) b = i; float dr = perfil[b * 2] - perfil[a * 2], dy = perfil[b * 2 + 1] - perfil[a * 2 + 1], s = dentro ? -1 : 1; if (i > 0) largo += Math.hypot(perfil[i * 2] - perfil[i * 2 - 2], perfil[i * 2 + 1] - perfil[i * 2 - 1]);
            for (int j = 0; j <= lados; j++) { double g = Math.toRadians(desde + (hasta - desde) * j / lados); float co = (float) Math.cos(g), se = (float) Math.sin(g), r = perfil[i * 2]; m.punto(r * co, perfil[i * 2 + 1], r * se, s * dy * co, s * -dr, s * dy * se, -se, 0, co, (float) (g * r * .1), largo * .1f, c); }
        } for (int i = 0; i + 1 < n; i++) if (!igual(perfil, i, i + 1)) for (int j = 0; j < lados; j++) { int p = base + i * (lados + 1) + j; m.cuadro(p, p + 1, p + lados + 2, p + lados + 1); } return m;
    }
    private static boolean igual(float[] p, int i, int j) { return p[i * 2] == p[j * 2] && p[i * 2 + 1] == p[j * 2 + 1]; }
    /** Un dibujo de 16×16 en letras, vuelto cubitos: centro en el cero, «px» por cuadrito. «es» dice cuáles entran y «color» qué color lleva cada letra (0 si ninguno). */
    static void cubitos(Malla m, String[] f, java.util.function.IntPredicate es, float px, float grueso, java.util.function.IntUnaryOperator color) {
        for (int y = 0; y < f.length; y++) for (int x = 0; x < f[y].length(); x++) { char q = f[y].charAt(x); if (q == '.' || !es.test(y * 16 + x)) continue; int n = x; while (n + 1 < f[y].length() && f[y].charAt(n + 1) == q && es.test(y * 16 + n + 1)) n++; ArtefactoBase.cubo(m, (x - 8) * px, (7 - y) * px, -grueso / 2, (n - 7) * px, (8 - y) * px, grueso / 2, color.applyAsInt(q)); x = n; }
    }
}
