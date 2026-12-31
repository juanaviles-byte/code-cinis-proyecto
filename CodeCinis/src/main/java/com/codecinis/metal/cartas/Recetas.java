package com.codecinis.metal.cartas;

/** Las partes con que se dibuja la criatura de una carta. Sirve en los dos lados. */
public final class Recetas { private Recetas() { } public static String[] de(String especie) { return Baraja.receta(especie); } }
