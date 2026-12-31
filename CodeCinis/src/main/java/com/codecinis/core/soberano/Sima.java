package com.codecinis.core.soberano;

/** Las piezas que el Soberano hunde. No las elige: la materia viva toma la que sirve para lo que tiene enfrente. */
public final class Sima {
    /** Piezas que caben por rango. */
    public static final int[] CABEN = {2, 3, 4, 5, 6};
    /** Lo que hay enfrente. */
    public static final int CERCA = 0, LEJOS = 1, VARIOS = 2, GOLPE = 3, PIEDRA = 4, MADERA = 5, TIERRA = 6;
    public static final int ESPADA = 0, MAZO = 1, HACHA = 2, LANZA = 3, HOZ = 4, PICO = 5, PALA = 6, ESCUDO = 7, ARCO = 8, PIEZAS = 9;
    /** Cuánto sirve cada pieza para cada cosa. Cero: no la usa y queda la forma de siempre: garra, lanza o látigo. */
    private static final int[][] SIRVE = {
        {3, 0, 1, 0, 0, 0, 0}, {2, 0, 2, 0, 0, 0, 0}, {2, 0, 0, 0, 0, 3, 0}, {1, 2, 0, 0, 0, 0, 0}, {1, 0, 3, 0, 0, 0, 0},
        {0, 0, 0, 0, 3, 0, 0}, {0, 0, 0, 0, 0, 0, 3}, {0, 0, 0, 3, 0, 0, 0}, {0, 3, 0, 0, 0, 0, 0}};
    public static final int CANSADA = 400, COSTRAS = 4;
    private final int[] que = new int[6], costra = new int[6];
    private final long[] libre = new long[6];
    private final boolean[] clavada = new boolean[6];
    private int cuantas;

    public boolean hunde(int pieza, int rango) {
        if (pieza < 0 || pieza >= PIEZAS || cuantas >= CABEN[rango]) return false;
        que[cuantas] = pieza;
        costra[cuantas] = 0;
        libre[cuantas] = 0;
        clavada[cuantas++] = false;
        return true;
    }

    /** La saca entera, con su costra. Falso si la tiene un corrupto. */
    public boolean saca(int lugar) {
        if (lugar < 0 || lugar >= cuantas || clavada[lugar]) return false;
        for (int i = lugar; i < cuantas - 1; i++) {
            que[i] = que[i + 1];
            costra[i] = costra[i + 1];
            libre[i] = libre[i + 1];
            clavada[i] = clavada[i + 1];
        }
        cuantas--;
        return true;
    }

    public int cuantas() {
        return cuantas;
    }

    /** El lugar de la pieza que toma la materia, o -1 si toma la forma de siempre. A igual utilidad, la que tiene más costra. */
    public int toma(int enfrente, long ahora) {
        int mejor = -1, vale = 0;
        for (int i = 0; i < cuantas; i++) {
            if (clavada[i] || ahora < libre[i]) continue;
            int s = SIRVE[que[i]][enfrente] * 10 + costra[i];
            if (SIRVE[que[i]][enfrente] > 0 && s > vale) {
                vale = s;
                mejor = i;
            }
        }
        return mejor;
    }

    /** Clavarla en el suelo: un corrupto de ese puesto sale empuñándola. El escudo llama a un muro; arco y lanza, a un tirador; lo demás, a un filo. */
    public static int puesto(int pieza) {
        return pieza == ESCUDO || pieza == MAZO ? 0 : pieza == ARCO || pieza == LANZA ? 2 : 1;
    }

    public boolean clava(int lugar, long ahora) {
        if (lugar < 0 || lugar >= cuantas || clavada[lugar] || ahora < libre[lugar]) return false;
        return clavada[lugar] = true;
    }

    /** El corrupto se deshizo: la pieza se hunde sola y descansa. {@code nueva} si venció a una especie que esa pieza no conocía. */
    public void vuelve(int lugar, long ahora, boolean nueva) {
        if (lugar < 0 || lugar >= cuantas || !clavada[lugar]) return;
        clavada[lugar] = false;
        libre[lugar] = ahora + CANSADA;
        if (nueva && costra[lugar] < COSTRAS) costra[lugar]++;
    }

    public int costra(int lugar) {
        return costra[lugar];
    }

    /** Lo que suma el corrupto por empuñarla: poco, y un poco más por costra. */
    public float empunada(int lugar) {
        return 1.12f + .03f * costra[lugar];
    }
}
