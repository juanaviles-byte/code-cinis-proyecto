package com.codecinis.monstruos;

/** El apodo sale de lo que pasó. Se guarda el número; el texto está en el idioma, {@code codecinis.fama.<nombre>}. El orden se guarda: sumar al final. */
public enum Apodo {
    AGUA, ALTURA, LEJOS, ATRAS, CUEVA, LLUVIA, CASA, OSCURO, ESCAPO, FRENTE, DOS_VECES;
    public String clave(boolean ella) { return "codecinis.fama." + name().toLowerCase(java.util.Locale.ROOT) + (ella ? ".ella" : ""); }
}
