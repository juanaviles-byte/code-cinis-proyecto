package com.codecinis.core;

import java.nio.ByteBuffer;

/**
 * Progreso sin repetición: las cinco reglas de {@code code-cinis-equilibrio.md} para todos los roles. Repetir algo sin riesgo
 * ni consecuencia no es vivirlo, así que no cuenta; no hay castigo, solo deja de sumar.
 *
 * <ol>
 *   <li>Tuvo riesgo o consecuencia.</li>
 *   <li>Repetir pesa menos: el mismo hecho cuenta entero la primera vez del día, la mitad la segunda y nada desde la tercera.</li>
 *   <li>Subir de rango pide variedad: al menos tres hechos distintos, en días distintos.</li>
 *   <li>No vale lo que uno mismo provoca.</li>
 *   <li>No valen los generadores ni las granjas.</li>
 * </ol>
 *
 * <p>Todavía no lo usa ninguna clase: queda listo para las que vienen. Solo se consulta cuando ocurre un hecho, nunca por
 * tick, y ocupa {@value #BYTES} bytes.
 */
public final class Progreso {
    /** Hechos distintos que se recuerdan en un día. Pasado ese número, uno nuevo cuenta entero pero no se anota. */
    public static final int FACTS = 16;
    /** Hechos distintos que se recuerdan para subir de rango. */
    public static final int VARIETY = 8;
    public static final int NEEDED = 3;
    public static final int BYTES = 4 + 1 + FACTS * 3 + 1 + VARIETY * 4;

    /**
     * Algo que pasó.
     *
     * @param kind      qué fue, con lo que lo distingue: el tipo de rival, el lugar, el par de elementos. De 1 a 65535
     * @param risk      hubo un enemigo que podía dañar, algo que perder o alguien a quien le cambió algo
     * @param selfMade  lo provocó el mismo jugador: herir para curar, romper para reparar
     * @param farmed    salió de un generador o de una granja
     */
    public record Fact(int kind, boolean risk, boolean selfMade, boolean farmed) {
        public static Fact real(int kind) {
            return new Fact(kind, true, false, false);
        }
    }

    private int day;
    private int used;
    private final short[] kinds = new short[FACTS];
    private final byte[] counts = new byte[FACTS];
    private int varied;
    private final short[] variedKinds = new short[VARIETY];
    private final short[] variedDays = new short[VARIETY];

    /** Anota el hecho y dice cuánto cuenta hoy: 1, 0,5 o 0. */
    public float record(Fact fact, int today) {
        if (today != day) {
            day = today;
            used = 0;
        }
        if (!fact.risk() || fact.selfMade() || fact.farmed()) {
            return 0;
        }
        short kind = (short) fact.kind();
        int slot = 0;
        while (slot < used && kinds[slot] != kind) {
            slot++;
        }
        if (slot == used) {
            if (used == FACTS) {
                remember(kind, today);
                return 1;
            }
            kinds[used] = kind;
            counts[used++] = 0;
        }
        int times = Math.min(Byte.MAX_VALUE, counts[slot] + 1);
        counts[slot] = (byte) times;
        float weight = times == 1 ? 1 : times == 2 ? 0.5F : 0;
        if (times == 1) {
            remember(kind, today);
        }
        return weight;
    }

    private void remember(short kind, int today) {
        for (int i = 0; i < varied; i++) {
            if (variedKinds[i] == kind) {
                return;
            }
        }
        if (varied < VARIETY) {
            variedKinds[varied] = kind;
            variedDays[varied++] = (short) today;
        }
    }

    /** Regla 3: hay al menos tres hechos distintos, vividos en tres días distintos. */
    public boolean canRankUp() {
        int days = 0;
        for (int i = 0; i < varied; i++) {
            boolean seen = false;
            for (int j = 0; j < i; j++) {
                seen |= variedDays[j] == variedDays[i];
            }
            days += seen ? 0 : 1;
        }
        return varied >= NEEDED && days >= NEEDED;
    }

    /** Al subir de rango, la variedad empieza de nuevo. */
    public void rankedUp() {
        varied = 0;
    }

    public byte[] save() {
        ByteBuffer out = ByteBuffer.allocate(BYTES);
        out.putInt(day).put((byte) used);
        for (int i = 0; i < FACTS; i++) {
            out.putShort(kinds[i]).put(counts[i]);
        }
        out.put((byte) varied);
        for (int i = 0; i < VARIETY; i++) {
            out.putShort(variedKinds[i]).putShort(variedDays[i]);
        }
        return out.array();
    }

    /** Lo guardado; con datos de otro tamaño, empieza vacío. */
    public static Progreso load(byte[] saved) {
        Progreso progress = new Progreso();
        if (saved.length != BYTES) {
            return progress;
        }
        ByteBuffer in = ByteBuffer.wrap(saved);
        progress.day = in.getInt();
        progress.used = Math.max(0, Math.min(FACTS, in.get()));
        for (int i = 0; i < FACTS; i++) {
            progress.kinds[i] = in.getShort();
            progress.counts[i] = in.get();
        }
        progress.varied = Math.max(0, Math.min(VARIETY, in.get()));
        for (int i = 0; i < VARIETY; i++) {
            progress.variedKinds[i] = in.getShort();
            progress.variedDays[i] = in.getShort();
        }
        return progress;
    }
}
