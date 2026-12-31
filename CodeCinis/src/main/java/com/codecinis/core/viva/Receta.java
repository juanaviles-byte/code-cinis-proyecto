package com.codecinis.core.viva;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.Reader;
import java.util.List;

/** Una cosa que sale de un oficio: pasos con las manos. Se lee de {@code data/codecinis/oficios/<clase>.json}. */
public final class Receta {
    public enum Gesto {
        /** L2 con eso en la mano. */
        PON,
        /** R2 tantas veces, cada tantos ticks. */
        GOLPEA,
        /** R2 mantenido y soltado a tiempo. */
        MANTEN,
        /** Dejarlo tantos ticks y sacarlo con L2, sin pasarse. */
        ESPERA,
        /** Que pase un {@link Hecho} tantas veces: quieto, corre, ruido, recibe… */
        HECHO,
        /** L2 sobre {@code veces} bloques distintos de ese tipo. */
        TOCA,
        /** Andar tantos bloques, {@code veces}. */
        CAMINA,
        /** R2 mantenido mientras la mirada pasa por los {@code puntos} de la cara, en orden. */
        SIGUE
    }

    public static final class Paso {
        public Gesto gesto;
        /** PON: objeto o #etiqueta. TOCA: bloque o #etiqueta; vacío, cualquiera. */
        public String que;
        public int cuantos = 1;
        /** GOLPEA, HECHO, TOCA y CAMINA. */
        public int veces = 1;
        /** GOLPEA: ticks entre golpes, 0 sin ritmo. MANTEN y ESPERA: cuánto dura. */
        public int ticks;
        public int margen = 6;
        /** SIGUE: de 2 a 6 puntos [derecha, arriba] de 0 a 16, como se ve la cara. {@code margen}: a cuántos píxeles vale. */
        public float[][] puntos;
        public Hecho hecho;
        /** Lo que dice la pantalla al empezar el paso. Corto. */
        public String dice = "";
    }

    public String nombre;
    public List<Paso> pasos;
    public String sale;
    public int cuantos = 1;
    /** De cada cien, cuántas sale lo raro. Con calidad perfecta, el doble. */
    public int raroDeCada100;
    public String raro;
    /** A cuántos bloques de su taller se deja solo, y a cuántos segundos sin avanzar. */
    public int lejos = 8, dura = 60;
    /** Solo con ese modo de la cruceta izquierda. -1: con cualquiera. */
    public int modo = -1;

    private static final class Hoja { List<Receta> recetas; }

    public static List<Receta> lee(Reader r) {
        Hoja h = new Gson().fromJson(r, Hoja.class);
        if (h == null || h.recetas == null) throw new JsonSyntaxException("falta «recetas»");
        for (Receta x : h.recetas) x.revisa();
        return List.copyOf(h.recetas);
    }

    private void revisa() {
        if (nombre == null || sale == null || pasos == null || pasos.isEmpty()) throw new JsonSyntaxException("receta sin nombre, pasos o sale: " + nombre);
        for (Paso p : pasos) {
            if (p.gesto == null) throw new JsonSyntaxException(nombre + ": gesto desconocido");
            if (p.gesto == Gesto.PON && p.que == null) throw new JsonSyntaxException(nombre + ": PON sin «que»");
            if (p.gesto == Gesto.HECHO && p.hecho == null) throw new JsonSyntaxException(nombre + ": HECHO sin «hecho»");
            if (p.gesto == Gesto.SIGUE && (p.puntos == null || p.puntos.length < 2 || p.puntos.length > 6)) throw new JsonSyntaxException(nombre + ": SIGUE lleva de 2 a 6 «puntos»");
            if ((p.gesto == Gesto.MANTEN || p.gesto == Gesto.ESPERA) && p.ticks <= 0) throw new JsonSyntaxException(nombre + ": falta «ticks»");
        }
        if (raroDeCada100 > 0 && raro == null) throw new JsonSyntaxException(nombre + ": falta «raro»");
    }
}
