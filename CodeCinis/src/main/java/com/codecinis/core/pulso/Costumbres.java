package com.codecinis.core.pulso;

/** Lo que aprende el Peto: dos costumbres utiles y, al final, una mana. Las veces se cuentan solo cuando algo pasa. */
public enum Costumbres {
    CAIDA(6, false), FUEGO(6, false), GOLPE(25, false), FONDO(8, false), CORRE(12, true), NOCHE(3, true), COME(15, true);
    /** Cuantas veces hasta que se le queda, y si es una mana: no sirve de nada y se oye. */
    public final int veces; public final boolean mana; public static final int TOPE = 3; public static final float CAIDA_QUITA = .4F, FUEGO_QUITA = .25F, GOLPE_QUITA = .08F;
    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    Costumbres(int v, boolean m) { veces = v; mana = m; }
    /** @param sabe las que ya tiene, una por bit */
    public boolean cabe(int sabe) { if ((sabe >> ordinal() & 1) != 0 || Integer.bitCount(sabe) >= TOPE) return false; int manas = 0, utiles = 0; for (Costumbres c : values()) if ((sabe >> c.ordinal() & 1) != 0) { if (c.mana) manas++; else utiles++; } return mana ? manas < 1 : utiles < 2; }
    public static boolean sabe(int sabe, Costumbres c) { return (sabe >> c.ordinal() & 1) != 0; }
}
