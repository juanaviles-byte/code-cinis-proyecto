package com.codecinis.core.camino;

import com.codecinis.core.viva.Receta;
import java.util.List;

/** El camino a una clase: qué la distingue, qué hay que vivir, qué se hace con las manos y qué deja al irse. */
public final class Camino {
    public static final class Eco { public String dice, hecho, efecto; public List<String> cuando = List.of(); public int cuanto, descanso; }
    /** Ser o haber sido esa clase, con ese rango al menos. */
    public static final class Antes { public String clase; public int rango; }

    public int clase;
    /** 1 abierto, 6 extremo. 0: no se ofrece nunca; se encuentra. */
    public int dificultad;
    public List<String> pilares = List.of();
    /** Tres, del que más pesa al que menos. Vacío si no se ofrece. */
    public List<Habito> habitos = List.of();
    /** Lugar del eje en la mente del libro, de 0 a 5. */
    public int eje = -1;
    public List<Antes> antes = List.of();
    public String objeto, lugar, oferta, frase, senal, despide, recibe;
    public Condicion vivencia, primerActo, otra;
    /** Otro hecho que suma a la misma vivencia, con su misma cuenta. Nulo en casi todos. */
    public Condicion tambien;
    public Receta gesto;
    public Eco eco;
    /** Solo en los que no se ofrecen: lo que dice el libro tras el gesto y el primer acto, al cumplir de una u otra manera y al dejarlo; y cómo se hace. */
    public List<String> cuenta = List.of();
    public String cumple, otraDice, deja, acto, otraManera;

    public boolean seOfrece() { return dificultad > 0; }

    /** De −10 a 110. */
    public int puntaje(Habitos h, int[] ejes) {
        int suma = 0;
        for (int i = 0; i < 3; i++) suma += (3 - i) * h.vale(habitos.get(i));
        return suma / 6 + (eje < 0 ? 0 : ejes[eje] / 10);
    }

    /** Lo que hay que parecerse para que el libro lo proponga. Las de camino largo se hacen esperar. */
    public int pide() { return 24 + 4 * dificultad; }

    /** Lo que dice el libro al ofrecerlo. Habla de tus costumbres solo si de verdad las tienes; si no, dice de qué se trata. */
    public String dice(Habitos h) { return h.vale(habitos.get(0)) >= 20 && h.vale(habitos.get(1)) >= 12 ? oferta : frase; }

    boolean seParece(Camino o) { return pilares.stream().anyMatch(o.pilares::contains) || habitos.stream().anyMatch(o.habitos::contains); }
}
