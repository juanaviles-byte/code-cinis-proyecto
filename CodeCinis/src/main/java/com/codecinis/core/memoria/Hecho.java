package com.codecinis.core.memoria;

import java.util.*;

/** Algo que paso, una sola vez. Lo que cambia despues es quien lo sabe, nunca lo que fue. */
public final class Hecho {
    /** Hito: no se resume. Unico: pasa una vez en la vida del mundo. Intimo: solo lo sabe quien lo hizo. Pendiente: una promesa que sigue abierta. */
    public static final int HITO = 1, UNICO = 2, INTIMO = 4, PENDIENTE = 8;
    public final long n, causa; public final int dia; public final String tipo, zona, dato; public final UUID quien; public final List<UUID> sujetos;
    public int marcas, veces = 1;
    Hecho(long n, int dia, String tipo, UUID quien, List<UUID> sujetos, String zona, String dato, long causa, int marcas) { this.n = n; this.dia = dia; this.tipo = tipo; this.quien = quien; this.sujetos = List.copyOf(sujetos); this.zona = zona; this.dato = dato; this.causa = causa; this.marcas = marcas; }
    public boolean es(int m) { return (marcas & m) != 0; }
    /** Lo que se queda aunque falte lugar. */ boolean firme() { return es(HITO | PENDIENTE); }
    /** Lo mismo, el mismo dia y en el mismo lugar, es una repeticion. */
    String igual() { return tipo + "|" + quien + "|" + (sujetos.isEmpty() ? "" : sujetos.get(0)) + "|" + dato + (es(UNICO) ? "" : "|" + dia + "|" + zona); }
}
