package com.codecinis.core.viva;

import java.util.ArrayList;
import java.util.List;

/**
 * Cómo es lo vivo de una clase: qué lo cambia, qué pide y cómo crece. Se escribe una vez, encadenado, y no se toca más.
 *
 * <p>Los cuatro ánimos: 0 el de siempre; 1 y 2 los que ponen los hechos por un rato; 3 cuando su necesidad llega a 70, hasta que
 * se la atiende.
 */
public final class Reglas {
    public static final int PIDE = 70;

    record Si(Hecho hecho, int necesidad, int animo, int segundos) { }
    record Crece(int rango, Hecho hecho, int veces) { }

    final List<Si> si = new ArrayList<>();
    final List<Crece> crece = new ArrayList<>();
    int sube;
    /** Los hechos que esta clase quiere oír. Los demás ni se le avisan. */
    private int oye;
    /** Los que cuenta para siempre: solo los de {@link #crece} y {@link #recuerda}. */
    private int recuerda;

    /** La necesidad sube un punto cada tantos segundos. De 0 a 70 en {@code 70 * segundos}. 0: solo con hechos. */
    public Reglas pide(int cadaCuantosSegundos) { sube = cadaCuantosSegundos; return this; }

    /**
     * Cuando pasa ese hecho, la necesidad cambia tanto (negativo la calma) y el ánimo pasa a ser ese por esos segundos.
     * Con {@code segundos} en 0 solo cambia la necesidad.
     */
    public Reglas si(Hecho h, int necesidad, int animo, int segundos) {
        si.add(new Si(h, necesidad, animo, segundos));
        oye |= h.bit;
        return this;
    }

    /** Para llegar a ese rango (1 Llama, 2 Fragua, 3 Corona, 4 Ceniza Eterna). Si se pide más de uno, hacen falta todos. */
    public Reglas crece(int rango, Hecho h, int veces) {
        crece.add(new Crece(rango, h, veces));
        return recuerda(h);
    }

    /** Lleva la cuenta de ese hecho aunque no haga crecer. Como mucho ocho por clase, contando los de {@link #crece}. */
    public Reglas recuerda(Hecho h) {
        recuerda |= h.bit;
        oye |= h.bit;
        if (Integer.bitCount(recuerda) > Vivo.MEMORIAS) throw new IllegalStateException("más de " + Vivo.MEMORIAS + " hechos para recordar");
        return this;
    }

    /** Solo quiere enterarse, sin contarlo ni cambiar de ánimo. */
    public Reglas oye(Hecho... hechos) {
        for (Hecho h : hechos) oye |= h.bit;
        return this;
    }

    public boolean quiere(Hecho h) { return (oye & h.bit) != 0; }

    boolean cuenta(Hecho h) { return (recuerda & h.bit) != 0; }
}
