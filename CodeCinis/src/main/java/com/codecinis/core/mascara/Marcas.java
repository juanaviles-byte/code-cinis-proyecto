package com.codecinis.core.mascara;

import java.util.Arrays;

/**
 * Las marcas que dejaron las 26 clases: cuáles se ganaron, cómo se decidió llevar cada una y cuáles van puestas, hasta cuatro. Y la
 * grieta, que solo crece. Sin Minecraft.
 */
public final class Marcas {
    public static final int CABEN = 4, TOPE = 100, POR_SUPERAR = 12, PELEAS = 12;
    public enum Modo { NADA, PENDIENTE, RECONOCE, SUPERA }
    private long ganadas, reconocidas, superadas;
    private final int[] puestas = {-1, -1, -1, -1};
    /** Las superadas que ya pegaron en esta pelea. */
    private long gastadas;
    private int grieta;
    private final byte[] van = new byte[44];

    /** Las visibles: de la 0 a la 24, y la 43. */
    public static boolean vale(int c) { return c >= 0 && c < 25 || c == 43; }

    public boolean gana(int c) { if (!vale(c) || (ganadas >> c & 1) != 0) return false; ganadas |= 1L << c; van[c] = 0; return true; }
    /** Una pelea ganada con lo de esa clase en la mano. Verdadero si con esa se ganó la marca. */
    public boolean pelea(int c) { return vale(c) && (ganadas >> c & 1) == 0 && ++van[c] >= PELEAS && gana(c); }
    public int van(int c) { return vale(c) ? van[c] : 0; }

    public Modo modo(int c) { return !vale(c) || (ganadas >> c & 1) == 0 ? Modo.NADA : (reconocidas >> c & 1) != 0 ? Modo.RECONOCE : (superadas >> c & 1) != 0 ? Modo.SUPERA : Modo.PENDIENTE; }
    /** Se decide una vez. Superar abre la grieta. Si hay lugar, queda puesta. */
    public boolean elige(int c, boolean supera) { if (modo(c) != Modo.PENDIENTE) return false; if (supera) { superadas |= 1L << c; agrieta(POR_SUPERAR); } else reconocidas |= 1L << c; pone(c); return true; }

    public boolean puesta(int c) { for (int x : puestas) if (x == c) return true; return false; }
    public boolean pone(int c) { if (modo(c).ordinal() < Modo.RECONOCE.ordinal() || puesta(c)) return false; for (int i = 0; i < CABEN; i++) if (puestas[i] < 0) { puestas[i] = c; return true; } return false; }
    public boolean saca(int c) { for (int i = 0; i < CABEN; i++) if (puestas[i] == c) { puestas[i] = -1; return true; } return false; }
    public int[] puestas() { return puestas.clone(); }
    public boolean ayuda(int c) { return puesta(c) && modo(c) == Modo.RECONOCE; }

    /** La próxima superada que todavía no pega en esta pelea, o −1. Al pedirla se gasta. */
    public int golpe() { for (int c : puestas) if (c >= 0 && modo(c) == Modo.SUPERA && (gastadas >> c & 1) == 0) { gastadas |= 1L << c; return c; } return -1; }
    public void terminaPelea() { gastadas = 0; }

    public void agrieta(int n) { grieta = Math.max(grieta, Math.min(TOPE, grieta + Math.max(0, n))); }
    public int grieta() { return grieta; }
    /** De 0, sin grieta, a 4. Los mismos cortes que en la clase que ella trae. */
    public int tamano() { return com.codecinis.core.soberano.Vinculo.tamano(grieta); }
    public float fuerza() { return 1 + .03F * tamano(); }
    public float quiebre() { return 1 + .03F * tamano(); }

    public long ganadas() { return ganadas; }
    public long[] guarda() { long p = 0; for (int i = 0; i < CABEN; i++) p |= (long) (puestas[i] + 1) << i * 8; return new long[] {ganadas, reconocidas, superadas, p | (long) grieta << 32}; }
    public byte[] cuentas() { return van.clone(); }
    public static Marcas lee(long[] g, byte[] v) {
        Marcas m = new Marcas(); if (v.length == 44) System.arraycopy(v, 0, m.van, 0, 44); if (g.length != 4) return m; long todas = (1L << 25) - 1 | 1L << 43; m.ganadas = g[0] & todas; m.reconocidas = g[1] & m.ganadas; m.superadas = g[2] & m.ganadas & ~m.reconocidas; m.agrieta((int) (g[3] >>> 32));
        for (int i = 0; i < CABEN; i++) { int c = (int) (g[3] >> i * 8 & 255) - 1; if (c >= 0) m.pone(c); } return m;
    }
}
