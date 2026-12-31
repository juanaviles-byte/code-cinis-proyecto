package com.codecinis.aprende;

import java.util.*;
import java.util.function.*;

/**
 * Una leccion: que es, miralo, hazlo tu, usalo. Siempre en ese orden y con las mismas palabras. Los textos salen de su nombre y del
 * numero del paso: {@code codecinis.aprende.<leccion>.<paso>}, y la pista agrega {@code .pista}.
 */
public final class Leccion {
    public enum Fase { QUE, MIRA, HAZ, USA }
    /** @param meta cuanto hay que juntar; cero, se pasa leyendo
     *  @param dura lo que toma la muestra, en ticks */
    public record Paso(Fase fase, int meta, int dura, Consumer<Ses> abre, Consumer<Ses> cada, ToIntFunction<Ses> va) { }
    private static final Consumer<Ses> NADA = s -> { };

    public final String id; public final List<Paso> pasos = new ArrayList<>();
    Consumer<Ses> cierra = NADA; double lejos = 20;
    Leccion(String id) { this.id = id; }

    Leccion que() { pasos.add(new Paso(Fase.QUE, 0, 30, NADA, NADA, s -> 0)); return this; }
    Leccion que(Consumer<Ses> abre) { pasos.add(new Paso(Fase.QUE, 0, 30, abre, NADA, s -> 0)); return this; }
    Leccion que(Consumer<Ses> abre, Consumer<Ses> cada) { pasos.add(new Paso(Fase.QUE, 0, 30, abre, cada, s -> 0)); return this; }
    Leccion mira(int dura, Consumer<Ses> cada) { pasos.add(new Paso(Fase.MIRA, 0, dura, NADA, cada, s -> 0)); return this; }
    Leccion haz(int meta, Consumer<Ses> abre, ToIntFunction<Ses> va) { pasos.add(new Paso(Fase.HAZ, meta, 0, abre, NADA, va)); return this; }
    Leccion haz(int meta, Consumer<Ses> abre, Consumer<Ses> cada, ToIntFunction<Ses> va) { pasos.add(new Paso(Fase.HAZ, meta, 0, abre, cada, va)); return this; }
    Leccion usa(int meta, Consumer<Ses> abre, ToIntFunction<Ses> va) { pasos.add(new Paso(Fase.USA, meta, 0, abre, NADA, va)); return this; }
    Leccion usa(int meta, Consumer<Ses> abre, Consumer<Ses> cada, ToIntFunction<Ses> va) { pasos.add(new Paso(Fase.USA, meta, 0, abre, cada, va)); return this; }
    /** Lo que se ordena al terminar o al irse. */
    Leccion alFinal(Consumer<Ses> c) { cierra = c; return this; }
    Leccion lejos(double d) { lejos = d; return this; }
}
