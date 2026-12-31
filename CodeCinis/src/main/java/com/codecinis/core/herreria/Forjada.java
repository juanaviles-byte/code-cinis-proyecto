package com.codecinis.core.herreria;

import java.util.Arrays;

/**
 * Un arma hecha en el Fogón: tres moldes, un metal por parte y los golpes del martillo. De aquí salen sus números. Sin
 * Minecraft: se puede probar y simular aparte.
 *
 * <p>Se guarda y viaja igual que el pedido de la tablet: familia, tres moldes, tres metales de dos bytes (el alto primero) y
 * los golpes, dos bytes cada uno. De 10 a 34 bytes.
 *
 * <p>El daño por segundo depende del metal y de cuánto se trabajó la pieza, y queda siempre entre la espada de piedra y la de
 * diamante. El molde y los golpes cambian la forma, y con ella el alcance, la fuerza de cada golpe y la rapidez; no el total.
 */
public final class Forjada {
    /** Granos con que nace un arma. El mismo número que usa la tablet. */
    public static final int GRANOS = 480;
    /** Espada de piedra: 5 por 1,6. Espada de diamante: 7 por 1,6. */
    public static final float DPS_MIN = 8, DPS_MAX = 11.2F;
    /** Lingotes: tres para la punta, uno para la cruz y uno para el mango. */
    public static final int[] LINGOTES = {3, 1, 1};
    /** En el Fogón: hierro, cobre y oro, que son los tres primeros materiales. Cuatro puntas, cuatro cruces y tres mangos. */
    public static final int METALES = 3, PUNTAS = 4, CRUCES = 4, MANGOS = 3;
    private static final float MEJOR = (float) Math.pow(3, .7);

    public final int punta, cruz, mango;
    private final int[] metal;
    private final byte[] golpes;
    private final Hoja hoja;

    private Forjada(int punta, int cruz, int mango, int[] metal, byte[] golpes, Hoja hoja) {
        this.punta = punta;
        this.cruz = cruz;
        this.mango = mango;
        this.metal = metal;
        this.golpes = golpes;
        this.hoja = hoja;
    }

    /** Arma la pieza y la revisa entera. Nulo si algo no vale: un molde o un metal que el Fogón no tiene, o un golpe imposible. */
    public static Forjada de(int punta, int cruz, int mango, int metalPunta, int metalCruz, int metalMango, byte[] golpes) {
        if (punta < 0 || punta >= PUNTAS || cruz < 0 || cruz >= CRUCES || mango < 0 || mango >= MANGOS) return null;
        int[] metal = {metalPunta, metalCruz, metalMango};
        for (int m : metal) if (m < 0 || m >= METALES) return null;
        Martillo martillo = Martillo.desde(punta, cruz, mango, GRANOS, golpes);
        return martillo == null ? null : new Forjada(punta, cruz, mango, metal, golpes.clone(), martillo.hoja());
    }

    /** Lee lo guardado o lo que llegó por la red. Nulo si no vale. */
    public static Forjada lee(byte[] b) {
        if (b == null || b.length < 10 || b.length > 10 + Martillo.TOPE * 2 || b.length % 2 != 0 || b[0] != Moldes.ARMA) return null;
        int[] metal = new int[3];
        for (int i = 0; i < 3; i++) {
            int g = (b[4 + i * 2] & 255) << 8 | b[5 + i * 2] & 255;
            // En el Fogón el metal va puro: cuatro cuartos del mismo.
            if ((g & 31) != (g >> 5 & 31) || (g >> 10 & 7) != 4) return null;
            metal[i] = g & 31;
        }
        return de(b[1], b[2], b[3], metal[0], metal[1], metal[2], Arrays.copyOfRange(b, 10, b.length));
    }

    public byte[] bytes() {
        byte[] b = new byte[10 + golpes.length];
        b[0] = Moldes.ARMA;
        b[1] = (byte) punta;
        b[2] = (byte) cruz;
        b[3] = (byte) mango;
        for (int i = 0; i < 3; i++) {
            int g = new Aleacion(metal[i], metal[i], 4).guardada();
            b[4 + i * 2] = (byte) (g >> 8);
            b[5 + i * 2] = (byte) g;
        }
        System.arraycopy(golpes, 0, b, 10, golpes.length);
        return b;
    }

    /** El metal de cada parte: 0 la punta, 1 la cruz, 2 el mango. */
    public int metal(int parte) { return metal[parte]; }
    public int golpes() { return golpes.length / 2; }
    public Hoja hoja() { return hoja; }

    /**
     * @param dps     daño por segundo, entre {@link #DPS_MIN} y {@link #DPS_MAX}
     * @param dano    de cada golpe
     * @param rapidez golpes por segundo
     * @param alcance en bloques
     * @param empuje  de 0 a 1
     */
    public record Numeros(float dps, float dano, float rapidez, float alcance, float empuje) { }

    public Numeros numeros() { return numeros(hoja, metal, golpes()); }

    /** Los números de una pieza a medio hacer, sin rehacerla: la forma que tiene ahora, sus metales y los golpes que lleva. */
    public static Numeros numeros(Hoja hoja, int[] metal, int golpes) {
        float[] forma = hoja.medidas();
        float[] hecho = Aleacion.pieza(new Aleacion(metal[0], metal[0], 4), new Aleacion(metal[1], metal[1], 4), new Aleacion(metal[2], metal[2], 4));
        float filo = (hecho[0] - 1) / (MEJOR - 1), peso = (hecho[1] - 1) / (MEJOR - 1), agilidad = (hecho[3] - 1) / (MEJOR - 1);
        float dps = DPS_MIN + (DPS_MAX - DPS_MIN) * (.8F * filo + .2F * golpes / Martillo.TOPE);
        float rapidez = 1.1F + .9F * entre(forma[2], .18F, .27F) + .2F * agilidad;
        return new Numeros(dps, dps / rapidez, rapidez, 2.6F + 1.4F * entre(forma[0], .40F, .56F), Math.min(1, .5F * entre(forma[1], .19F, .36F) + .5F * peso));
    }

    private static float entre(float v, float a, float b) { return Math.max(0, Math.min(1, (v - a) / (b - a))); }
}
