package com.codecinis.client;

/** Algo que exige mantener un botón. Soltar solo cancela, y para repetirlo hay que soltar y volver a apretar. */
public final class HoldAction {
    /** 1,5 segundos: más de lo que tarda en notarse un mando apagado. */
    public static final int TICKS = 30;

    private boolean held;
    private int ticks;

    public void press() {
        if (!held) {
            held = true;
            ticks = 0;
        }
    }

    public void release() {
        held = false;
        ticks = 0;
    }

    /** Uno por tick. Verdadero una sola vez, al completarse. */
    public boolean tick() {
        return held && ticks < TICKS && ++ticks == TICKS;
    }

    /** De 0 a 1. Vuelve a 0 al completarse. */
    public float progress() {
        return held && ticks < TICKS ? ticks / (float) TICKS : 0;
    }
}
