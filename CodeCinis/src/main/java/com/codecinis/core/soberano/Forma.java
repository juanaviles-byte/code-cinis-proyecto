package com.codecinis.core.soberano;

/**
 * Las formas que toma la materia viva al salir por la mano. Nada queda flotando: sale, toma forma, golpea y vuelve al brazo.
 * El orden viaja por la red.
 */
public enum Forma {
    /** Uno cerca: 4 de daño por segundo. */
    GARRA("garra", 4, 20, 140),
    /** Uno lejos, hasta 20 bloques: 3 cada 1,2 segundos. */
    LANZA("lanza", 3, 24, 140),
    /** Dos o más cerca: 2,5 a cada uno, hasta tres, cada segundo. Con 260 granos, mantenido, pasaba del límite: va con 140. */
    LATIGO("latigo", 2.5F, 20, 140),
    /** Un bloque, un animal o nada: lo toca y vuelve. Sin daño. */
    TOQUE("toque", 0, 12, 60);

    /** Hasta dónde es «cerca» y hasta dónde llega la lanza, en bloques. */
    public static final int CERCA = 4, LEJOS = 20;
    /** A cuántos alcanza el látigo. */
    public static final int VARIOS = 3;

    private final String id;
    private final float dano;
    private final int cada, granos;

    Forma(String id, float dano, int cada, int granos) {
        this.id = id;
        this.dano = dano;
        this.cada = cada;
        this.granos = granos;
    }

    public String id() { return id; }
    public float dano() { return dano; }
    /** Ticks entre un golpe y el siguiente. */
    public int cada() { return cada; }
    /** Cuántos granos la dibujan: 60, 140 o 260. */
    public int granos() { return granos; }

    /** La forma que hace falta: según cuántos enemigos hay cerca y si se mira a uno más lejos. */
    public static Forma elige(int cerca, boolean lejos) {
        return cerca >= 2 ? LATIGO : cerca == 1 ? GARRA : lejos ? LANZA : TOQUE;
    }

    private static final Forma[] TODAS = values();

    public static Forma de(int numero) { return TODAS[Math.floorMod(numero, TODAS.length)]; }
}
