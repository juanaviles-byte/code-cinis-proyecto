package com.codecinis.core.canciller;

import com.codecinis.core.canciller.Puente.*;

/**
 * El tablero para ensayar: se mueve una sola pieza de lo que ya paso y se mira hasta donde se sabe. Sin Minecraft. Desde el punto en
 * que la jugada nueva lo cambia todo, ya no hay respuesta: solo caminos posibles. No toca el mundo, ni premia, ni dice cual era mejor.
 */
public final class Tablero {
    public enum Lugar { CAMPANA, PUENTE, SENDERO, CARGA }
    public enum Pieza { TORRE, GUARDIA, RETEN }
    /** @param sabido cuantos tramos de tres son hechos vistos @param abre caminos posibles desde ahi @param clave lo que se dice */
    public record Ensayo(int sabido, int abre, String clave) { }
    private Tablero() { }

    public static Lugar estuvo(Puente p, Pieza z) { return switch (z) { case TORRE -> p.salida == Salida.ESCOLTA ? Lugar.CARGA : p.salida == Salida.RELEVA ? Lugar.PUENTE : Lugar.CAMPANA; case GUARDIA -> p.salida == Salida.RELEVA ? Lugar.CARGA : Lugar.PUENTE; default -> p.reserva ? Lugar.SENDERO : Lugar.CAMPANA; }; }
    /** Solo se ensaya lo que ya termino y con lo que se llego a ver. */
    public static boolean puede(Puente p, int sabe) { return p != null && p.salida != Salida.NINGUNA && (p.fase == Fase.RESUELTO || p.fase == Fase.CERRADO) && (sabe & Puente.VISTOS) != 0; }
    public static Ensayo mueve(Puente p, int sabe, Pieza z, Lugar a) {
        if (!puede(p, sabe)) return new Ensayo(0, 0, "nada"); if (a == estuvo(p, z)) return new Ensayo(3, 0, "igual"); Lugar vinieron = p.porPuente ? Lugar.PUENTE : Lugar.SENDERO;
        // Hasta que se cruzan con los que vienen, todo ocurre igual que ese dia.
        if (z == Pieza.RETEN) return a == vinieron ? new Ensayo(1, 2, "avisa_antes") : new Ensayo(2, 2, "mira_otro_lado"); if (a == vinieron) return new Ensayo(2, 2, "los_encuentra"); if (a == Lugar.CARGA) return new Ensayo(1, 2, "va_con_la_carga"); return new Ensayo(1, 3, "queda_un_lado");
    }
}
