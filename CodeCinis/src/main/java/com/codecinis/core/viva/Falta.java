package com.codecinis.core.viva;

import java.util.*;

/** Qué le falta a una clase para su próximo rango. Solo lee: no cambia nada. */
public final class Falta {
    /** @param van cuántas lleva; {@code piden}, cuántas son en total desde que empezó. */
    public record Cosa(Hecho hecho, int van, int piden) { }
    private Falta() { }
    public static List<Cosa> para(Reglas r, Vivo v) {
        List<Cosa> l = new ArrayList<>();
        for (Reglas.Crece c : r.crece) if (c.rango() == v.rango() + 1) l.add(new Cosa(c.hecho(), Math.min(v.recuerda(c.hecho()), c.veces()), c.veces()));
        return l;
    }
}
