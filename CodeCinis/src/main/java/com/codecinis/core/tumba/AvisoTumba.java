package com.codecinis.core.tumba;

import java.util.UUID;

/** Cuándo tocar una tumba vuelve a abrir la carga: solo la propia, y solo la de la última caída. */
public final class AvisoTumba {
    private AvisoTumba() {
    }

    public static boolean reabre(UUID quien, UUID dueno, UUID muerteDeLaTumba, UUID ultimaMuerte) {
        return quien != null && quien.equals(dueno) && muerteDeLaTumba != null && muerteDeLaTumba.equals(ultimaMuerte);
    }
}
