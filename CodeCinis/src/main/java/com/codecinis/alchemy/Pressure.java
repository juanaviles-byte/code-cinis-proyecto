package com.codecinis.alchemy;

/**
 * Las cuentas del Matraz de Presión, sin nada del juego: así se prueban solas. La presión es el tiempo que lleva apretado
 * el botón de usar. Los números se simularon contra las criaturas reales (docs/dia/matraz-simulacion.md) y son los de
 * {@code tools/equilibrio/matraz.json}: una prueba comprueba que sigan iguales. Cambiarlos aquí no toca nada más.
 */
public final class Pressure {
    /** Ticks hasta el rojo vivo: dos segundos. */
    public static final int FULL_TICKS = 40;
    /** Al rojo vivo queda un segundo antes de estallar. */
    public static final int BURST_TICKS = FULL_TICKS + 20;
    /** Con menos presión que esta, soltar no lanza nada. */
    public static final int MIN_TICKS = 6;
    /** Cuántos ticks antes de estallar cuenta como soltar a último momento. Solo para un sonido. */
    public static final int LAST_TICKS = 6;
    /**
     * Soltar la presión de a poco, agachado. Es de la parte 4: queda guardado y apagado hasta entonces (decisión del
     * 26-12-2026). Mientras sea falso, agacharse no cambia nada: el matraz carga igual de pie que agachado.
     */
    public static final boolean VENTING = false;
    /** Agachado, la presión baja el doble de rápido de lo que sube. Solo con {@link #VENTING}. */
    public static final int VENT_PER_TICK = 2;
    /** Descanso después de lanzar: un segundo. Después de estallar en la mano, el doble. */
    public static final int REST_TICKS = 20;
    /** Etapas del dibujo: frío, tibio, caliente y rojo vivo. */
    public static final int STAGES = 4;
    /** Lo que duele el estallido en la mano. */
    public static final float HAND_DAMAGE = 6;
    /** Hasta dónde corre el fuego del primer estallido, en bloques. */
    public static final int FIRST_FIRE_REACH = 6;

    private Pressure() {
    }

    /** Ticks de presión acumulada, a partir de lo que le queda al uso del objeto. */
    public static int charged(int remaining) {
        return Math.max(0, Math.min(BURST_TICKS, BURST_TICKS - remaining));
    }

    /** De 0 (frío) a 1 (rojo vivo). */
    public static float heat(int charged) {
        return Math.max(0, Math.min(1, charged / (float) FULL_TICKS));
    }

    /** 0 frío, 1 tibio, 2 caliente, 3 rojo vivo. */
    public static int stage(int charged) {
        return charged >= FULL_TICKS ? 3 : charged >= FULL_TICKS * 2 / 3 ? 2 : charged >= FULL_TICKS / 3 ? 1 : 0;
    }

    public static boolean launches(int charged) {
        return charged >= MIN_TICKS;
    }

    /** Soltó en los últimos ticks antes de estallar. No cambia el lanzamiento: es solo para el oído. */
    public static boolean lastMoment(int charged) {
        return charged >= BURST_TICKS - LAST_TICKS && charged < BURST_TICKS;
    }

    /** Daño del matraz lanzado donde cae: de 2 a 8. */
    public static float damage(int charged) {
        return 2 + 6 * heat(charged);
    }

    /** Radio del golpe donde cae: de 1,5 a 3 bloques. */
    public static float radius(int charged) {
        return 1.5F + 1.5F * heat(charged);
    }

    /** Cuánto empuja a lo que alcanza: de 0,4 (como un golpe de Minecraft) a 1. */
    public static float knockback(int charged) {
        return 0.4F + 0.6F * heat(charged);
    }

    /** Verdadero si en este tick la presión se va como vapor: agachado, y solo cuando esa función esté encendida. */
    public static boolean vents(boolean crouched) {
        return VENTING && crouched;
    }

    /** Con qué fuerza sale de la mano. */
    public static float speed(int charged) {
        return 0.6F + 0.9F * heat(charged);
    }

    /**
     * Lo que le queda al uso después de un tick agachado: la presión baja en vez de subir. El juego descuenta uno por su
     * cuenta después, por eso se suma uno más.
     */
    public static int ventedRemaining(int remaining) {
        return Math.min(BURST_TICKS + 1, remaining + VENT_PER_TICK + 1);
    }

    /** Agachado y sin presión que soltar: ya no sale vapor. */
    public static boolean ventedOut(int remaining) {
        return remaining >= BURST_TICKS;
    }

    /** El primer estallido duele, pero no mata: deja al menos medio corazón. Los siguientes pegan entero. */
    public static float handDamage(float health, boolean first) {
        return first ? Math.max(0, Math.min(HAND_DAMAGE, health - 1)) : HAND_DAMAGE;
    }
}
