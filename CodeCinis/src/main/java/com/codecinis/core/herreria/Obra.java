package com.codecinis.core.herreria;

/** Lo que sale de una parte de la pieza: un verbo con su fuerza y su manera. El juego solo sabe hacer obras. */
public final class Obra {
    /** A quién va: a quien corresponda por el verbo, al amigo que más lo necesita, a uno mismo o a todos los de ese lugar. */
    public static final int NATURAL = 0, AMIGO = 1, YO = 2, ZONA = 3;

    public Verbo verbo, otroVerbo;
    /** Fuerza ya lista, en la unidad del verbo; y la del que se suma, donde 1 es lo normal. */
    public float vale, otraFuerza;
    /** De 0 a 1 lo que pasa al enemigo que esté tocando, y cuántos bloques más lejos llega. */
    public float pasa, lejos;
    public float dura, baja, descanso;
    /** La maña: 0 si no se nota; más de 0, incómoda; menos de 0, útil. Cuál es, lo dice su mineral. */
    public float mana;
    public int quien, espera, veces, cada, deuda, mineral, trato;
    boolean reves, sinFin;

    void limpia() {
        verbo = otroVerbo = null;
        vale = otraFuerza = pasa = lejos = baja = 0;
        dura = mana = descanso = 1;
        quien = espera = cada = deuda = mineral = trato = 0;
        veces = 1;
        reves = sinFin = false;
    }

    void suma(Verbo v, float fuerza) {
        otroVerbo = v;
        otraFuerza = fuerza;
    }
}
