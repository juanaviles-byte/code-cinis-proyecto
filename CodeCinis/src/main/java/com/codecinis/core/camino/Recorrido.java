package com.codecinis.core.camino;

import java.util.*;

/** Por dónde va un jugador en el camino que aceptó. Avanza solo por hechos. Una sola misión de camino a la vez. */
public final class Recorrido {
    public enum Paso { VIVENCIA, GESTO, PRIMER_ACTO, FIN }
    public enum Pasa { NADA, SUMA, VIVENCIA_LISTA, GESTO_LISTO, CUMPLE, OTRA }

    public final Camino camino;
    private Paso paso = Paso.VIVENCIA;
    private int veces, dias, ultimoDia = -1;
    private final int[] vistos = new int[8];
    private int nVistos;

    public Recorrido(Camino c) { camino = c; }

    public Paso paso() { return paso; }
    public int veces() { return veces; }

    /**
     * @param cual con qué o quién fue, para las condiciones que piden que sean distintos; nulo si no se sabe
     * @return qué cambió. {@link Pasa#OTRA} es la otra manera de llegar: también entrega la clase
     */
    public Pasa pasa(String hecho, Set<String> marcas, String cual, int dia) {
        if (paso == Paso.VIVENCIA && camino.tambien != null && camino.tambien.vale(hecho, marcas)) return cuenta(camino.tambien, hecho, marcas, cual, dia) ? sigue(Paso.GESTO, Pasa.VIVENCIA_LISTA) : Pasa.SUMA;
        if (paso == Paso.VIVENCIA) return cuenta(camino.vivencia, hecho, marcas, cual, dia) ? sigue(Paso.GESTO, Pasa.VIVENCIA_LISTA) : conto(camino.vivencia, hecho, marcas);
        if (paso != Paso.PRIMER_ACTO) return Pasa.NADA;
        // La otra manera se mira primero: pide más, así que si calza es que el jugador la buscó.
        if (camino.otra != null && camino.otra.vale(hecho, marcas) && (camino.otra.veces == 1 || otraOtra(camino.otra, cual) && ++otraVeces >= camino.otra.veces)) return sigue(Paso.FIN, Pasa.OTRA);
        return cuenta(camino.primerActo, hecho, marcas, cual, dia) ? sigue(Paso.FIN, Pasa.CUMPLE) : conto(camino.primerActo, hecho, marcas);
    }

    private int otraVeces;
    public int otraVeces() { return otraVeces; }
    /** La otra manera también puede pedir que cada vez sea con otro. */
    private boolean otraOtra(Condicion c, String cual) {
        if (c.distinto == null) return true; if (cual == null) return false; int k = cual.hashCode() ^ 0x5A5A;
        for (int i = 0; i < nVistos; i++) if (vistos[i] == k) return false; if (nVistos < vistos.length) vistos[nVistos++] = k; return true;
    }

    /** El taller avisa que la receta del gesto salió completa. */
    public Pasa gestoListo() { return paso == Paso.GESTO ? sigue(Paso.PRIMER_ACTO, Pasa.GESTO_LISTO) : Pasa.NADA; }

    private Pasa conto(Condicion c, String h, Set<String> m) { return c.vale(h, m) ? Pasa.SUMA : Pasa.NADA; }

    private Pasa sigue(Paso p, Pasa r) { paso = p; veces = dias = nVistos = otraVeces = 0; ultimoDia = -1; return r; }

    private boolean cuenta(Condicion c, String hecho, Set<String> marcas, String cual, int dia) {
        if (!c.vale(hecho, marcas)) return false;
        if (c.distinto != null) {
            if (cual == null) return false;
            int k = cual.hashCode();
            for (int i = 0; i < nVistos; i++) if (vistos[i] == k) return false;
            if (nVistos < vistos.length) vistos[nVistos++] = k;
        }
        if (dia != ultimoDia) { dias++; ultimoDia = dia; }
        veces = Math.min(255, veces + 1);
        return veces >= c.veces && dias >= c.dias;
    }

    public int[] guarda() { int[] r = new int[7 + nVistos]; r[0] = camino.clase; r[1] = paso.ordinal(); r[2] = veces; r[3] = dias; r[4] = ultimoDia; r[5] = otraVeces; r[6] = nVistos; System.arraycopy(vistos, 0, r, 7, nVistos); return r; }

    /** Nulo si ese camino ya no existe o lo guardado viene roto: el jugador vuelve a quedar libre, sin perder nada. */
    public static Recorrido lee(int[] g, java.util.function.IntFunction<Camino> caminos) {
        if (g.length < 7 || g[1] < 0 || g[1] >= Paso.values().length || g[6] < 0 || g[6] > 8 || g.length < 7 + g[6]) return null;
        Camino c = caminos.apply(g[0]); if (c == null) return null;
        Recorrido r = new Recorrido(c); r.paso = Paso.values()[g[1]]; r.veces = g[2]; r.dias = g[3]; r.ultimoDia = g[4]; r.otraVeces = g[5]; r.nVistos = g[6]; System.arraycopy(g, 7, r.vistos, 0, r.nVistos); return r;
    }
}
