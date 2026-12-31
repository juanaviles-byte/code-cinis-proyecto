package com.arcanecontroller.core.bridge;

import com.arcanecontroller.core.processing.StickVector;

/**
 * El stick izquierdo como cruceta (TD-013): un paso al inclinarlo y, si se mantiene, otro cada pocos ticks. Manda el eje
 * más inclinado. Una llamada por tick.
 */
public final class StickSteps {
    static final double THRESHOLD = 0.6;
    static final int FIRST_REPEAT = 8;
    static final int REPEAT = 4;

    private Role held;
    private int ticks;

    /** @return el papel del paso de este tick, o {@code null} */
    public Role tick(StickVector stick) {
        Role now = direction(stick);
        if (now == null || now != held) {
            held = now;
            ticks = 0;
            return now;
        }
        ticks++;
        return ticks >= FIRST_REPEAT && (ticks - FIRST_REPEAT) % REPEAT == 0 ? now : null;
    }

    public void reset() {
        held = null;
        ticks = 0;
    }

    private static Role direction(StickVector stick) {
        double x = stick.x();
        double y = stick.y();
        if (Math.max(Math.abs(x), Math.abs(y)) < THRESHOLD) {
            return null;
        }
        if (Math.abs(x) > Math.abs(y)) {
            return x > 0 ? Role.DERECHA : Role.IZQUIERDA;
        }
        return y > 0 ? Role.ABAJO : Role.ARRIBA;
    }
}
