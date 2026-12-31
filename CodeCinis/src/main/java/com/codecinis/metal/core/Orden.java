package com.codecinis.metal.core;

import java.util.Locale;

/** Lo que el metal sabe leer y sabe hacer. Cada metal especial enseña un «si» y un «haz». Sin Minecraft. */
public final class Orden {
    /** El orden viaja y se guarda: lo nuevo, al final. */
    public enum Si { NADA, RODEADO, CAMBIO, TORMENTA, CERCA, CAIDA, HERIDO, AIRE, DISPARO, GOLPE }
    public enum Haz {
        NADA(0), TRAJE(0), ESPINAS(10), SALTO(12), BRAZOS(8), ATRAE(8), CIERRA(15), SOSTIENE(4), PASA(8), DEVUELVE(8);
        public final int cuesta; Haz(int c) { cuesta = c; }
    }
    /** Azogue, Fulgurio, Resonita, Gravita, Verdacero, Nubarita, Vacuita, Rencorio. Enseñan por orden: Si 2..9 y Haz 2..9. */
    public static final int METALES = 8, TODOS = 255;
    public static boolean sabe(int metales, Si s) { return s.ordinal() < 2 || (metales >> s.ordinal() - 2 & 1) != 0; }
    public static boolean sabe(int metales, Haz h) { return h.ordinal() < 2 || (metales >> h.ordinal() - 2 & 1) != 0; }
    public static String id(Enum<?> e) { return e.name().toLowerCase(Locale.ROOT); }
    private Orden() { }
}
