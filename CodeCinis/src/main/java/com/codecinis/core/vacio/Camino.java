package com.codecinis.core.vacio;

/**
 * El camino aparte, contado solo con numeros: en que etapa va, con que tono contesto y como termina. Sin nada del juego, para poder
 * recorrerlo miles de veces en una prueba. Ninguna respuesta es la correcta y todas avanzan.
 */
public final class Camino {
    public static final int ACEPTA = 0, DISCUTE = 1, CALLA = 2;
    public static final int TESTIGO = 1, TODAVIA = 2, SILENCIO = 3;
    /** Lo que abre la vela en este momento. {@code CHARLA} es una visita corta, sin etapa. */
    public enum Abre { NADA, SEGUNDA, TERCERA, CUARTA, QUINTA, CHARLA, LUGAR, MANANA, PENDIENTE, PRIMERO }

    /** De 0 a 5. */ public int etapa;
    /** Si la visita de esta etapa ya se contesto. */ public boolean hecha;
    public int fin, ultimo = -1, desde; public boolean cerrado, contacto; public final int[] tonos = new int[3];

    /** Tres Preguntas abiertas alguna vez, o esa noche pasada a solas. */
    public boolean puedeNotar(int preguntasAlguna, boolean nocheSola) { return !cerrado && !contacto && etapa == 0 && (preguntasAlguna >= 3 || nocheSola); }
    /** El unico contacto que no pide quien juega. Una vez por partida: despues de esto ya no puede repetirse. */
    public void nota(int dia) { contacto = true; pasa(1, dia); }
    private void pasa(int e, int dia) { etapa = e; hecha = false; desde = dia; }

    public boolean responde(int tono) { if (cerrado || hecha || etapa == 0 || tono < 0 || tono > 2) return false; tonos[tono]++; ultimo = tono; hecha = true; return true; }
    /** La pagina pegada, que solo se lee a oscuras. */
    public boolean lee(boolean oscuro, int dia) { if (cerrado || etapa != 1 || !hecha || !oscuro) return false; pasa(2, dia); return true; }

    /**
     * Que visita abre la vela. No cambia nada: la etapa pasa recien cuando se abre, con {@link #abre}.
     * @param enFin donde termino algo suyo @param hayUltima hay algo real que mostrar @param pendiente hay algo real que pedir
     * @param enPuesto el lugar de la ultima visita @param charloHoy ya hubo una visita corta hoy
     */
    public Abre que(int dia, boolean enFin, boolean hayUltima, boolean pendiente, boolean enPuesto, int charlo) {
        if (cerrado || etapa == 0) return Abre.NADA;
        if (etapa == 1) return Abre.PRIMERO;
        if (etapa == 5 && fin == 0 && enPuesto) return Abre.QUINTA;
        if (!hecha && etapa == 2) return Abre.SEGUNDA;
        if (!hecha && etapa == 3) return Abre.TERCERA;
        if (!hecha && etapa == 4) return pendiente ? Abre.CUARTA : charla(dia, charlo, Abre.PENDIENTE);
        if (etapa == 2) return enFin && hayUltima ? Abre.TERCERA : charla(dia, charlo, Abre.LUGAR);
        if (etapa == 3) return dia > desde ? pendiente ? Abre.CUARTA : charla(dia, charlo, Abre.PENDIENTE) : Abre.MANANA;
        return charla(dia, charlo, fin == 0 ? Abre.LUGAR : Abre.MANANA);
    }
    /** Las visitas cortas: cada tres dias, y todos los dias para quien le discutio hasta el final. Nunca llegan solas. */
    private Abre charla(int dia, int charlo, Abre si) { return fin == SILENCIO || dia - charlo < (fin == TODAVIA ? 1 : 3) ? si : Abre.CHARLA; }
    public void abre(Abre a, int dia) { if (a == Abre.TERCERA && etapa == 2) pasa(3, dia); if (a == Abre.CUARTA && etapa == 3) pasa(4, dia); }
    /** Cumplir y negarse abren la ultima por igual. */
    public boolean resuelve(int dia) { if (cerrado || etapa != 4 || !hecha) return false; pasa(5, dia); return true; }

    /** Lo que contesto casi siempre. Si hay empate, manda la ultima respuesta entre las empatadas; si no esta entre ellas, callar. */
    public int cual() { int m = Math.max(tonos[0], Math.max(tonos[1], tonos[2])); if (ultimo >= 0 && tonos[ultimo] == m) return ultimo + 1; for (int i = 2; i >= 0; i--) if (tonos[i] == m) return i + 1; return SILENCIO; }
    /** En la ultima visita se contesta una vez mas y termina. */
    public boolean termina() { if (cerrado || etapa != 5 || !hecha || fin != 0) return false; fin = cual(); return true; }
    /** Para siempre. No quita nada de lo que quien juega tiene en el mundo. */
    public void cierra() { cerrado = true; }

    /** Los numeros de sus paginas bajan: desde la cuarta etapa hay una menos cada dia, y al final dice tres, dos, dos, dos. */
    public int hojas(int dia) { return etapa < 4 ? 40 - etapa : Math.max(2, 12 - Math.max(0, dia - desde) - (etapa == 5 ? 8 : 0)); }
}
