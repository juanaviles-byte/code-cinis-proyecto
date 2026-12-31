package com.codecinis.core.pulso;

/** El ritmo. Sale de la hora del mundo, que los dos lados ya conocen: nadie tiene que mandarlo. Con poca vida va mas rapido. */
public final class Latido {
    /** Ticks entre un latido y el siguiente, de sano a casi vencido; y cuantos ticks antes o despues todavia valen. */
    private static final int[] PERIODO = {24, 20, 16, 12}, VENTANA = {3, 3, 2, 2};
    /** Lo que puede tardar en llegar un pedido sin que deje de creerse la hora que trae. */
    public static final int TARDA = 6;
    private Latido() { }

    private static int prisa(float vida, float tope) { float p = tope <= 0 ? 0 : vida / tope; return p > .65F ? 0 : p > .4F ? 1 : p > .2F ? 2 : 3; }
    public static int periodo(float vida, float tope) { return PERIODO[prisa(vida, tope)]; }
    /** @param escucha si aprendio a escuchar en el pozo: un tick mas a cada lado */
    public static int ventana(float vida, float tope, boolean escucha) { return VENTANA[prisa(vida, tope)] + (escucha ? 1 : 0); }
    /** Cuanto falta o sobra para el latido mas cercano: negativo si todavia no llega. */
    public static int lejos(long hora, int periodo) { int f = (int) Math.floorMod(hora, (long) periodo); return f <= periodo / 2 ? f : f - periodo; }
    public static boolean acierta(long hora, float vida, float tope, boolean escucha) { return Math.abs(lejos(hora, periodo(vida, tope))) <= ventana(vida, tope, escucha); }
    /** De 1, justo en el latido, a 0. Para dibujar. */
    public static float fuerza(float hora, int periodo) { float f = hora % periodo; return f < periodo * .4F ? (float) Math.pow(1 - f / (periodo * .4F), 1.6) : 0; }
}
