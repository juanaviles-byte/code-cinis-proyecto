package com.codecinis.client.canciller;

import com.codecinis.client.mas.Cuaderno.Renglon;
import net.minecraft.client.gui.GuiGraphics;

/** El reverso del mazo de la clase 3: marco de laton, la torre y ocho nudos unidos. De cuadros, como las cartas. */
public final class Dorso {
    private static final int PETROLEO = 0xFF123F42, HONDO = 0xFF0C2C2F, LATON = 0xFFCB9B54, CLARO = 0xFFF0C880; private static final int[][] NUDO = {{12, 5}, {18, 9}, {21, 16}, {18, 23}, {12, 27}, {5, 23}, {2, 16}, {5, 9}}; private static final String[] TORRE = {"#.#.#", "#####", ".###.", ".###.", ".###.", "#####"};
    private Dorso() { }
    public static Renglon en(String mazo, Renglon r) { return mazo.equals("arquitecto") ? r.alto(68).dibujo((g, x, y, w, h, t) -> { int k = Math.max(1, h / 33); pinta(g, x + (w - 24 * k) / 2, y, k); }) : r; }
    /** De 24 por 33 cuadros de {@code k}. */
    public static void pinta(GuiGraphics g, int x, int y, int k) {
        c(g, x, y, k, 0, 0, 24, 33, HONDO); c(g, x, y, k, 1, 1, 22, 31, LATON); c(g, x, y, k, 2, 2, 20, 29, PETROLEO); for (int[] q : new int[][] {{2, 2}, {20, 2}, {2, 29}, {20, 29}}) c(g, x, y, k, q[0], q[1], 2, 2, LATON);
        for (int i = 0; i < 8; i++) { int[] a = NUDO[i], b = NUDO[(i + 1) % 8]; int n = Math.max(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1])); for (int j = 0; j <= n; j++) c(g, x, y, k, a[0] + Math.round((b[0] - a[0]) * j / (float) n), a[1] + Math.round((b[1] - a[1]) * j / (float) n), 1, 1, 0xFF7A6238); } for (int[] a : NUDO) { c(g, x, y, k, a[0] - 1, a[1], 3, 1, LATON); c(g, x, y, k, a[0], a[1] - 1, 1, 3, LATON); c(g, x, y, k, a[0], a[1], 1, 1, CLARO); }
        for (int j = 0; j < 6; j++) for (int i = 0; i < 5; i++) if (TORRE[j].charAt(i) == '#') c(g, x, y, k, 10 + i, 13 + j, 1, 1, j == 0 ? CLARO : LATON);
    }
    private static void c(GuiGraphics g, int x, int y, int k, int a, int b, int w, int h, int color) { g.fill(x + a * k, y + b * k, x + (a + w) * k, y + (b + h) * k, color); }
}
