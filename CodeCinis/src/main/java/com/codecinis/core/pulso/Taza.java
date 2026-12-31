package com.codecinis.core.pulso;

import java.util.*;

/** Lo que sabe un Cuenco: cuanto crecio y que hilos sostiene. Crece por lo que se hace y no por lo que se le pone. */
public final class Taza {
    public enum Lazo { HUERTA, CORRAL, PUERTA, VIGILIA, MANO, CAMA; public final String id = name().toLowerCase(Locale.ROOT); public static Lazo de(int i) { return values()[Math.floorMod(i, 6)]; } }
    public static final int CALLADO = 0, RESPONDE = 1, RECUERDA = 2, AMANECERES = 3;
    /** Hasta donde llega un hilo, y hasta donde obra cada lazo desde lo que toca. La puerta no tiene limite. */
    public static final int ALCANCE = 16, HUERTA = 5, CORRAL = 8, VIGILIA = 16, MANO = 8;
    /** Un hilo tendido. {@code prestado}: hay un corazon apartado por el. Apagado, espera sin hacer nada. */
    public static final class Atadura { public final Lazo lazo; public final int x, y, z; public boolean prendido, prestado; public Atadura(Lazo l, int x, int y, int z, boolean p) { lazo = l; this.x = x; this.y = y; this.z = z; prendido = prestado = p; } }

    public int etapa, amaneceres, dia; public final List<Atadura> hilos = new ArrayList<>();
    public int caben() { return etapa + 1; }
    public Atadura de(Lazo l) { for (Atadura a : hilos) if (a.lazo == l) return a; return null; }
    /** Nulo si se puede; si no, por que. Cada lazo va una sola vez en el mismo Cuenco. */
    public String falta(Lazo l, double lejos) { return de(l) != null ? "repetido" : hilos.size() >= caben() ? "lleno" : l != Lazo.PUERTA && lejos > ALCANCE ? "lejos" : null; }
    public Atadura ata(Lazo l, int x, int y, int z) { Atadura a = new Atadura(l, x, y, z, true); hilos.add(a); return a; }

    /**
     * Amanecio. Los corazones de ayer vuelven y cada lazo pide el de hoy.
     * @param paga cuantos corazones puede prestar el dueno ahora, contando los que acaban de volver
     * @return cuantos lazos siguen prendidos
     */
    public int amanece(int d, int paga) {
        boolean sostuvo = false; int van = 0; dia = d;
        for (Atadura a : hilos) { sostuvo |= a.prendido; a.prestado = a.prendido = a.prendido && van < paga; if (a.prendido) van++; }
        amaneceres = sostuvo ? amaneceres + 1 : 0; if (etapa == CALLADO && amaneceres >= AMANECERES) etapa = RESPONDE; return van;
    }
    /** Salvo a alguien. Solo un Cuenco que ya responde lo recuerda. */
    public boolean recuerda() { if (etapa != RESPONDE) return false; etapa = RECUERDA; return true; }
    public int presta() { int n = 0; for (Atadura a : hilos) if (a.prestado) n++; return n; }
}
