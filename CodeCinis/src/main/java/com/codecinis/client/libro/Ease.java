package com.codecinis.client.libro;

import net.minecraft.util.Mth;

/** Cómo se llega de una pose a la siguiente. */
public enum Ease {
    LINEAL, SUAVE, ENTRA, SALE, REBOTE, ELASTICO, SALTO;

    public float apply(float t) {
        t = Mth.clamp(t, 0, 1);
        return switch (this) {
            case LINEAL -> t;
            case SUAVE -> t * t * (3 - 2 * t);
            case ENTRA -> t * t;
            case SALE -> 1 - (1 - t) * (1 - t) * (1 - t);
            // Se pasa un poco y vuelve: el asentamiento de una pieza con peso.
            case REBOTE -> 1 + 2.70158F * (t - 1) * (t - 1) * (t - 1) + 1.70158F * (t - 1) * (t - 1);
            case ELASTICO -> 1 - Mth.cos(t * Mth.PI * 3.5F) * (1 - t) * (1 - t);
            case SALTO -> t < 1 ? 0 : 1;
        };
    }

    static Ease of(String name) {
        return switch (name) {
            case "lineal" -> LINEAL;
            case "entra" -> ENTRA;
            case "sale" -> SALE;
            case "rebote" -> REBOTE;
            case "elastico" -> ELASTICO;
            case "salto" -> SALTO;
            default -> SUAVE;
        };
    }

    /** De 0 a 1 mientras {@code t} recorre el tramo de {@code from} a {@code to}. */
    public static float window(float t, float from, float to) {
        return Mth.clamp((t - from) / (to - from), 0, 1);
    }
}
