package com.codecinis.core.vivo;

/** El azar que no cambia: el mismo lugar da siempre lo mismo. Asi repasar un trozo de mundo no hace saltar nada de lo que ya se ve. */
public final class Semilla {
    private Semilla() { }
    public static int de(int x, int y, int z, int sal) { int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ y * 0x9E3779B1 ^ sal * 0x85EBCA6B; h ^= h >>> 15; h *= 0x2C1B3C6D; h ^= h >>> 12; h *= 0x297A2D39; return h ^ h >>> 15; }
    public static int otra(int s) { s ^= s >>> 16; s *= 0x7FEB352D; s ^= s >>> 15; s *= 0x846CA68B; return s ^ s >>> 16; }
    /** De 0 a 1, sin el 1. */ public static float uno(int s) { return (s >>> 8) / 16777216F; }
    public static int hasta(int s, int n) { return (int) (uno(s) * n); }
}
