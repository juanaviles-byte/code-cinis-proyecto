package com.codecinis.core.carga;

import java.util.ArrayList;
import java.util.List;

/** Un pedazo de la carga con una sola manera de guardar. El espacio se mide siempre en montones, así todas rinden parecido. */
public final class Seccion {
    /** Viajan por número: lo nuevo va al final. */
    public static final int CASILLAS = 0, CAJONES = 1, GRANEL = 2;
    /** Montones de una misma cosa que caben en un cajón. */
    public static final int HONDO = 4;

    /** Una fila guardada: qué es y cuántas hay. */
    static final class Fila {
        final Cosa cosa;
        int cuantas;

        Fila(Cosa cosa, int cuantas) {
            this.cosa = cosa;
            this.cuantas = cuantas;
        }
    }

    final int modo, espacio;
    final List<Fila> filas = new ArrayList<>();

    Seccion(int modo, int espacio) {
        this.modo = modo;
        this.espacio = espacio;
    }

    public int cuantasFilas() { return filas.size(); }
    public Cosa cosa(int i) { return filas.get(i).cosa; }
    public int cuantas(int i) { return filas.get(i).cuantas; }

    public int modo() {
        return modo;
    }

    public int espacio() {
        return espacio;
    }

    /** Casillas: una fila por montón. Cajones y granel admiten menos cosas distintas, a cambio de no gastar un montón en cada resto. */
    public int topeDeFilas() {
        return modo == CASILLAS ? espacio : modo == CAJONES ? espacio * 3 / 4 : (espacio * 17 + 10) / 20;
    }

    private int porFila(Cosa c) {
        return modo == CASILLAS ? c.tope : modo == CAJONES ? c.tope * HONDO : espacio * c.tope;
    }

    /** Lo ocupado, en sesenta y cuatroavos de montón. Una espada pesa un montón entero. */
    private int peso() {
        int p = 0;
        for (Fila f : filas) p += f.cuantas * (64 / f.cosa.tope);
        return p;
    }

    /** Cuántas más de esta cosa caben ahora. */
    int caben(Cosa c) {
        int por = porFila(c), n = 0;
        boolean ya = false;
        for (Fila f : filas) if (f.cosa.clave.equals(c.clave)) {
            n += Math.max(0, por - f.cuantas);
            ya = true;
        }
        int libres = Math.max(0, topeDeFilas() - filas.size());
        if (modo == CASILLAS) return n + libres * por;
        if (!ya) n = libres > 0 ? por : 0;
        return Math.min(n, Math.max(0, espacio * 64 - peso()) / (64 / c.tope));
    }

    /** Mete lo que cabe y devuelve cuántas entraron. */
    int mete(Cosa c, int n) {
        int entran = Math.min(n, caben(c)), faltan = entran, por = porFila(c);
        for (Fila f : filas) {
            if (faltan == 0) break;
            if (!f.cosa.clave.equals(c.clave)) continue;
            int k = Math.min(faltan, Math.max(0, por - f.cuantas));
            f.cuantas += k;
            faltan -= k;
        }
        while (faltan > 0) {
            int k = Math.min(faltan, por);
            filas.add(new Fila(c, k));
            faltan -= k;
        }
        return entran;
    }

    static int quita(List<Fila> filas, String clave, int n) {
        int falta = n;
        for (int i = filas.size() - 1; i >= 0 && falta > 0; i--) {
            Fila f = filas.get(i);
            if (!f.cosa.clave.equals(clave)) continue;
            int k = Math.min(falta, f.cuantas);
            f.cuantas -= k;
            falta -= k;
            if (f.cuantas == 0) filas.remove(i);
        }
        return n - falta;
    }

    public int hay(String clave) {
        int n = 0;
        for (Fila f : filas) if (f.cosa.clave.equals(clave)) n += f.cuantas;
        return n;
    }
}
