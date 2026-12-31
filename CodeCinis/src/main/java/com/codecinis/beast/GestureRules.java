package com.codecinis.beast;

/**
 * Qué gesto hace un animal cuando todavía no habla. No miente: el gesto sale solo de lo que el animal percibe de verdad.
 * Sin nada del juego aquí, para poder probarlo solo.
 */
public final class GestureRules {
    /** Los cuatro gestos de la historia: gruñen, rodean, se quedan quietos o se van. El orden viaja por la red. */
    public enum Kind {
        /** Hay un monstruo cerca: gruñe hacia él. */
        GRUNE,
        /** Hay una Zarza Errante cerca: da un rodeo. */
        RODEA,
        /** Está herido o con hambre: se queda quieto, mirando. */
        QUIETO,
        /** No percibe nada ni necesita nada: se va. */
        SE_VA
    }

    /** Hasta dónde llega la vista del jugador para pedir un gesto, en bloques. */
    public static final double ASK_RANGE = 16;
    /** Hasta dónde percibe el animal una Zarza y un monstruo. */
    public static final double BRAMBLE_RANGE = 16;
    public static final double THREAT_RANGE = 12;
    /** Descanso entre un gesto y otro del mismo jugador. */
    public static final int REST_TICKS = 40;

    private GestureRules() {
    }

    /** La Zarza manda sobre todo, porque es lo que el animal más teme; después el monstruo; después lo que necesita. */
    public static Kind choose(boolean brambleNear, boolean threatNear, boolean needsSomething) {
        return brambleNear ? Kind.RODEA : threatNear ? Kind.GRUNE : needsSomething ? Kind.QUIETO : Kind.SE_VA;
    }

    /** Herido: con la mitad de la vida o menos. */
    public static boolean isHurt(float health, float maxHealth) {
        return maxHealth > 0 && health <= maxHealth / 2;
    }
}
