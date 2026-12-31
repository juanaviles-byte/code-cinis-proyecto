package com.codecinis.core.micelio;

/** El altar de esta clase: donde se siembran, crecen, sanan y esperan los esbirros que no andan con el jugador. Los plantados no son criaturas. */
public final class Vivero {
    public static final int CAMA = 0, VIVERO = 1, INVERNADERO = 2, JARDIN = 3;
    public static final String[] ETAPA = {"cama", "vivero", "invernadero", "jardin"};
    /** Lugares como máximo en cada etapa. La cama trae dos; cada maceta suma dos. */
    public static final int[] LUGARES = {2, 6, 12, 20};
    /** Lo que se cuenta para crecer: bit por cosa distinta. Tener diez iguales vale como una. */
    public static final int MACETA = 1, COMPOSTADOR = 2, REGADERA = 4, TECHO = 8, LUZ = 16, INJERTADOR = 32, ABUELO = 64, OTRA_CLASE = 128;
    private static final int[] PIDE = {0, MACETA | COMPOSTADOR, MACETA | COMPOSTADOR | REGADERA | TECHO | LUZ, MACETA | COMPOSTADOR | REGADERA | TECHO | LUZ | INJERTADOR | ABUELO};
    /** Minutos de juego para brotar con agua; días sin agua que aguanta una siembra, que todavía no es nadie; y los de un esbirro, que nunca muere por eso. */
    public static final int BROTA = 20, SECA = 3, CAIDO = 400;
    /** Se esconde una vez por pelea al bajar de aquí; si lo siguen golpeando, cae. */
    public static final float ESCONDE = .15f;

    /** Con qué nace el que brota en cada etapa: su etapa y las lecciones que ya trae para la siguiente. */
    private static final int[][] NACE = {{Ramas.BROTE, 0}, {Ramas.BROTE, 2}, {Ramas.JOVEN, 0}, {Ramas.JOVEN, 4}};
    /** Lo que puede traer un encantado. Es algo distinto, no más fuerza. Lo nuevo va al final. */
    public static final String[] DON = {"dos_hongos", "luz_propia", "bocado_doble", "segunda_magia", "nunca_se_cansa", "renace_una_vez"};
    /** De cada mil siembras, y las que pueden pasar sin que salga ninguno. */
    private static final int[] ENCANTA = {20, 30, 40, 60};
    public static final int PACIENCIA = 40;

    private Vivero() {
    }

    public static int[] nace(int etapa) {
        return NACE[etapa].clone();
    }

    /** El don con que nace, o -1. {@code sinSalir} son las siembras seguidas sin encantado. Se decide al sembrar, no al brotar. */
    public static int encantado(int etapa, int sinSalir, int semilla) {
        long z = (semilla ^ 0x5DEECE66DL) * 0xBF58476D1CE4E5B9L;
        z ^= z >>> 29;
        z *= 0x94D049BB133111EBL;
        z ^= z >>> 32;
        if (sinSalir < PACIENCIA - 1 && Math.floorMod(z, 1000L) >= ENCANTA[etapa]) return -1;
        return (int) Math.floorMod(z >>> 24, (long) DON.length);
    }

    public static int etapa(int cosas) {
        int e = 0;
        while (e < JARDIN && (cosas & PIDE[e + 1]) == PIDE[e + 1]) e++;
        return e;
    }

    public static int lugares(int cosas, int macetas) {
        return Math.min(LUGARES[etapa(cosas)], 2 + 2 * Math.max(0, macetas));
    }

    /** Minutos que faltan para que brote. Seco no avanza; con abono, el doble de rápido. */
    public static float crece(float faltan, float minutos, boolean regado, boolean conAbono) {
        return regado ? Math.max(0, faltan - minutos * (conAbono ? 2 : 1)) : faltan;
    }

    /** Vida por minuto: plantado sana un cuarto; andando, sin pelear, un doceavo. */
    public static float sana(float vidaEntera, boolean plantado, int etapaDelVivero) {
        return plantado ? vidaEntera * (.25f + .05f * etapaDelVivero) : vidaEntera / 12;
    }

    /** Se cambian cerca del vivero y fuera de pelea. Con el Frasco se lleva uno de reserva a cualquier parte. */
    public static boolean cambia(boolean cerca, boolean enPelea, boolean conFrasco) {
        return !enPelea && (cerca || conFrasco);
    }

    /** El que parte con el jugador: hongo y carácter. Uno solo y al azar, siempre el mismo para ese jugador en ese mundo. */
    public static int[] primero(long mundo, long jugador, int hongos, int caracteres) {
        long z = mundo * 0x9E3779B97F4A7C15L ^ jugador;
        z ^= z >>> 30;
        z *= 0xBF58476D1CE4E5B9L;
        z ^= z >>> 27;
        z *= 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return new int[] {(int) Math.floorMod(z, (long) hongos), (int) Math.floorMod(z >>> 20, (long) caracteres)};
    }

    /** Caído: 0 sigue esperando, 1 lo levantaron y va al vivero, 2 murió de verdad. Levantar toma un segundo y medio seguidos. */
    public static int caido(int pasosCaido, int pasosLevantando) {
        return pasosLevantando >= 30 ? 1 : pasosCaido >= CAIDO ? 2 : 0;
    }

    /** Bloques a la redonda que son del vivero. Solo ahí se levantan los plantados, y no pasan de ahí. */
    public static final int[] TERRITORIO = {6, 8, 12, 16};
    /** Los que se levantan a la vez en cada etapa, y los pasos de calma antes de volver a su maceta. */
    public static final int[] DEFIENDEN = {1, 2, 3, 4};
    public static final int CALMA = 200;

    /** Cuántos se levantan: uno por enemigo, hasta el tope de la etapa, y solo los que están bien. Las siembras no. Se revisa una vez por segundo, con alguien cerca. */
    public static int defienden(int etapa, int enemigosDentro, int plantadosBien, int yaDePie) {
        return Math.max(0, Math.min(Math.min(DEFIENDEN[etapa], enemigosDentro), plantadosBien) - yaDePie);
    }

    /** A quién va primero el que se levanta: 0 el que ataca a un aldeano, 1 el que ataca a un aliado, 2 el que rompe el vivero, 3 los demás. */
    public static int apuro(boolean contraAldeano, boolean contraAliado, boolean contraVivero) {
        return contraAldeano ? 0 : contraAliado ? 1 : contraVivero ? 2 : 3;
    }

    /** Rebaja en las ofertas de un aldeano, en centésimas: ocho por cada día distinto en que lo salvaron, hasta 24. Se olvida de a una cada tres días. */
    public static final int GRATITUD = 8, GRATITUD_TOPE = 24, OLVIDA = 3;

    public static int gratitud(int diasSalvado, int diasDesdeElUltimo) {
        return Math.max(0, Math.min(GRATITUD_TOPE, diasSalvado * GRATITUD) - GRATITUD * Math.max(0, diasDesdeElUltimo / OLVIDA));
    }

    /** El que cae defendiendo vuelve a su maceta herido. Muere solo si le rompieron la maceta. */
    public static boolean muereDefendiendo(boolean macetaEntera) {
        return !macetaEntera;
    }
}
