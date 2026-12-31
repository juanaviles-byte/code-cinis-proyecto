package com.codecinis.core.herreria;

import java.util.Arrays;

/**
 * La forma final, a golpes. Se guardan los golpes y no los granos: dos bytes cada uno. La cantidad de metal no cambia y un golpe
 * que cortaría la pieza no entra.
 */
public final class Martillo {
    public static final int ANCHA = 0, LARGA = 1, CURVA = 2, TOPE = 12;
    private static final int LIBRE = 31;
    private final int punta, cruz, mango, granos;
    private final float[] dx = new float[Moldes.N];
    private final byte[] golpes = new byte[TOPE * 2];
    private int cuantos;
    private Hoja hoja;

    public Martillo(int punta, int cruz, int mango, int granos) {
        this.punta = punta;
        this.cruz = cruz;
        this.mango = mango;
        this.granos = granos;
        hoja = Moldes.llena(Moldes.ARMA, punta, cruz, mango, granos);
    }

    /** x e y son puntos de la hoja. Falso si cayó fuera de la punta, si ya no quedan golpes o si la cortaría. */
    public boolean golpea(int x, int y, int modo) {
        if (cuantos >= TOPE || x < 0 || x >= Moldes.ANCHO || y < 0 || y >= LIBRE || modo < 0 || modo > CURVA) return false;
        float[] antes = dx.clone();
        float gx = x + .5f - 16;
        for (int i = 0; i < Moldes.N; i++) {
            float px = i % Moldes.ANCHO + .5f - 16, py = i / Moldes.ANCHO + .5f, w = Math.max(0, Math.min(1, (33 - py) / 8));
            if (w == 0) continue;
            float g = (float) Math.exp(-((px - gx) * (px - gx) / 90 + (py - y - .5f) * (py - y - .5f) / 60)), b = Math.max(0, Math.min(1, (33 - py) / 26));
            float mas = modo == ANCHA ? -.16f * px * g * w : modo == LARGA ? .15f * px * w : -(gx < 0 ? -1.5f : 1.5f) * b * b;
            dx[i] = Math.max(-9, Math.min(9, dx[i] + mas));
        }
        Hoja h = Moldes.llena(Moldes.ARMA, punta, cruz, mango, granos, dx, null);
        if (!h.entera()) {
            System.arraycopy(antes, 0, dx, 0, dx.length);
            return false;
        }
        hoja = h;
        golpes[cuantos * 2] = (byte) (x | modo << 5);
        golpes[cuantos++ * 2 + 1] = (byte) y;
        return true;
    }

    public Hoja hoja() {
        return hoja;
    }

    public int quedan() {
        return TOPE - cuantos;
    }

    /** Lo que se guarda y lo que viaja. */
    public byte[] golpes() {
        return Arrays.copyOf(golpes, cuantos * 2);
    }

    /** Rehace la pieza desde sus golpes. Devuelve nulo si alguno no vale: así revisa el juego lo que llega de la tablet. */
    public static Martillo desde(int punta, int cruz, int mango, int granos, byte[] g) {
        if (g == null || g.length % 2 != 0 || g.length > TOPE * 2 || punta < 0 || punta > 7 || cruz < 0 || cruz > 3 || mango < 0 || mango > 2 || granos < Moldes.MINIMO || granos > Moldes.MAXIMO) return null;
        Martillo m = new Martillo(punta, cruz, mango, granos);
        for (int i = 0; i < g.length; i += 2) if (!m.golpea(g[i] & 31, g[i + 1], (g[i] & 255) >> 5)) return null;
        return m;
    }
}
