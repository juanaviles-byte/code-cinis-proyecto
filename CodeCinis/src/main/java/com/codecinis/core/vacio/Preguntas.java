package com.codecinis.core.vacio;

import com.codecinis.core.vacio.Escena.Reverso;
import java.util.*;

/**
 * Las paginas pegadas y las Preguntas que dejan, de cero a cinco. Como maximo una pagina al dia, y con cinco abiertas no se abre
 * ninguna mas. Sin nada del juego.
 */
public final class Preguntas {
    public static final int TOPE = 5, MIRA = 0, ESCUCHA = 1, CIERRA = 2;
    /** Lo que espera en el libro, o nulo. Se puede ignorar para siempre. */ public Escena pegada;
    /** El ultimo dia en que se ofrecio y en que se abrio una. */ public int ofrecio = -99, abrio = -99, alguna;
    /** Cada pregunta abierta, con el dia en que se abrio. */ public final LinkedHashMap<Escena, Integer> abiertas = new LinkedHashMap<>();
    /** Las que ya se vieron hasta el final, y las que ademas se cerraron. */ public final EnumSet<Escena> vistas = EnumSet.noneOf(Escena.class), cerradas = EnumSet.noneOf(Escena.class);
    /** Cerrar tambien es una respuesta: esa pagina no insiste antes de siete dias. */ public final EnumMap<Escena, Integer> espera = new EnumMap<>(Escena.class);
    public final EnumSet<Reverso> sabe = EnumSet.noneOf(Reverso.class);

    /** Puede ofrecerse hoy. Una de la que Corrige vuelve una vez, cerrada su Pregunta, si falta su otro Reverso. */
    public boolean ofrecible(Escena e, int dia) {
        if (pegada != null || ofrecio == dia || abrio == dia || abiertas.containsKey(e) || dia < espera.getOrDefault(e, -99)) return false;
        return !vistas.contains(e) || e.voz == Escena.Voz.CORRIGE && cerradas.contains(e) && !(sabe.contains(e.mira) && sabe.contains(e.escucha)) && !espera.containsKey(e);
    }
    public boolean ofrece(Escena e, int dia) { if (!ofrecible(e, dia)) return false; pegada = e; ofrecio = dia; return true; }
    public boolean llena() { return abiertas.size() >= TOPE; }
    public boolean abrible(int dia) { return pegada != null && !llena() && abrio != dia; }

    /** Lo que se eligio. Devuelve el Reverso aprendido, o nulo. Cerrar no deja saber ni Pregunta. */
    public Reverso elige(int que, int dia) {
        Escena e = pegada; if (e == null || !abrible(dia)) return null; pegada = null; abrio = dia;
        if (que == CIERRA) { espera.put(e, dia + 7); return null; }
        // La segunda vez ensena el otro, se elija lo que se elija, y ya no vuelve.
        boolean otra = !vistas.add(e); if (otra) espera.put(e, Integer.MAX_VALUE); else espera.remove(e); abiertas.put(e, dia); alguna++;
        if (e.voz != Escena.Voz.CORRIGE) return null; Reverso r = que == MIRA ? e.mira : e.escucha; if (sabe.contains(r)) r = r == e.mira ? e.escucha : e.mira; sabe.add(r); return r;
    }
    public boolean cierra(Escena e) { if (abiertas.remove(e) == null) return false; cerradas.add(e); return true; }
    public Escena masVieja() { return abiertas.isEmpty() ? null : abiertas.keySet().iterator().next(); }
    /** Con quien la tapa se pierde tambien el saber. */
    public List<Reverso> olvida(Escena e) { List<Reverso> l = new ArrayList<>(); if (e.voz == Escena.Voz.CORRIGE) for (Reverso r : new Reverso[] {e.mira, e.escucha}) if (sabe.remove(r)) l.add(r); return l; }
}
