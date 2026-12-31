package com.codecinis.core.monstruos;

/** La única cosa que cada uno recuerda. Una nueva borra la anterior. El orden viaja por la red y se guarda. */
public enum Recuerdo {
    NADA("nada"), FUEGO("se quemó"), AGUA("se empapó"), CAYO_OTRO("vio caer a uno de los suyos"), FLECHA("le llegó un tiro de lejos"), CAIDA("se cayó de alto"),
    ANIMAL("un animal lo correteó"), PUERTA("se quedó afuera de una puerta"), LUZ("le molestó una luz"), GOLPE_DERECHA("le pegaron por la derecha"),
    GOLPE_IZQUIERDA("le pegaron por la izquierda"), GOLPE_ATRAS("le pegaron por la espalda"), TRUENO("le cayó cerca un trueno"), SE_LE_ESCAPO("se le escapó alguien"),
    COSA("le quitaron algo del suelo"), CAMPANA("oyó una campana");

    public final String dice;
    Recuerdo(String dice) { this.dice = dice; }
    private static final Recuerdo[] TODOS = values();
    public static Recuerdo de(int n) { return TODOS[n & 15]; }
}
