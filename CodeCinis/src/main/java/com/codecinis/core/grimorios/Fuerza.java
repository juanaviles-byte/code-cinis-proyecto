package com.codecinis.core.grimorios;

/**
 * Los números del duelo, en un solo lugar. El Aguante de duelo no es la vida: un golpe se mide por lo bien puesto y no por la
 * espada, así un arma cuatro veces mejor ayuda, pero no gana sola. Sin Minecraft.
 */
public final class Fuerza {
    public static final int NIVELES = 5, RADIO = 14, AFUERA = 200, DURA = 20 * 180, ENTRA = 50, SALE = 50;
    /** Lo que un lado puede quitarle a uno del otro: de golpe, y cuánto recupera por tick. */
    public static final float CABE = 14, VUELVE = .085F;
    /** Sale de la prueba de equilibrio: con esto, el parejo se gana entre 50 y 65 de cada 100. */
    private static final float[] DANO = {2.61F, 2.37F, 2.17F, 1.80F, 1.54F};
    private Fuerza() { }

    public static float aguanteDeJugador(int rango) { return 92 + 13 * c(rango); }
    /** Quien pelea en pareja, o contra una pareja de portadores, no se mide igual. */
    public static float aguanteDePortador(int nivel, boolean dePareja) { return (86 + 15 * c(nivel)) * (dePareja ? .62F : 1); }
    public static float dano(int nivel, boolean dePareja) { return DANO[c(nivel)] * (dePareja ? .71F : 1); }
    public static int aviso(int nivel, int de) { return Math.max(18, Math.round(de * (1.18F - .055F * c(nivel)))); }
    public static int pausa(int nivel, boolean dePareja) { return (dePareja ? 14 : 0) + 44 - 3 * c(nivel); }
    private static int c(int n) { return Math.max(0, Math.min(NIVELES - 1, n)); }

    /** De daño de Minecraft a aguante: 1 quita 3, 4 quita 6, 9 quita 9 y 16 quita 12. */
    public static float mide(float dano) { return dano <= 0 ? 0 : Math.min(14, 3 * (float) Math.sqrt(dano)); }
    /** Lo que pesa el rango en cada golpe, después de contar cuánto cabe. */
    public static float mano(int rango) { return 1 + .05F * c(rango); }
    /** La armadura ayuda hasta en un quinto. */
    public static float armadura(float puntos) { return 1 - Math.min(20, Math.max(0, puntos)) * .01F; }

    /** El nivel del portador que aparece: el rango pone el techo y las victorias lo van acercando. {@code azar} de 0 a 1. */
    public static int nivel(int rango, int vencidos, int desde, float azar) {
        int base = Math.min(c(rango), vencidos / 3 + (rango > 0 ? rango - 1 : 0)); if (azar > .8F && vencidos >= 2) base++; return c(Math.max(desde, base));
    }
    /** Hasta qué dificultad de clase se deja ver. Con rango 0 y sin victorias, solo las fáciles. */
    public static int techo(int rango, int vencidos) { return c(Math.max(c(rango), vencidos / 3)); }

    /** Lo que un lado todavía puede quitarle a alguien: se llena con el tiempo y se gasta con cada golpe. */
    public static final class Cuenta {
        private float queda = CABE; private long antes = Long.MIN_VALUE;
        public float gasta(float n, long ahora) { if (antes != Long.MIN_VALUE) queda = Math.min(CABE, queda + (ahora - antes) * VUELVE); antes = ahora; float r = Math.min(n, queda); queda -= r; return r; }
    }
}
