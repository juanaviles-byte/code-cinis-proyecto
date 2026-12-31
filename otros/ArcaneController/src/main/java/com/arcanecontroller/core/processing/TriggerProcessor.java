package com.arcanecontroller.core.processing;

/**
 * Gatillo L2/R2 como botón (U-09). GLFW da el gatillo en [-1, 1] (−1 = suelto); se pasa a [0, 1] y se aplica un
 * umbral con histéresis: se pulsa al llegar a {@code press} y se suelta al bajar de {@code release}, así que no
 * parpadea cerca del umbral. Se usa en el juego a partir de la etapa 5.
 */
public final class TriggerProcessor {
    public static final float DEFAULT_PRESS = 0.5f;
    public static final float DEFAULT_RELEASE = 0.4f;

    private final float press;
    private final float release;
    private boolean pressed;

    public TriggerProcessor() {
        this(DEFAULT_PRESS, DEFAULT_RELEASE);
    }

    /** Requiere {@code 0 < release ≤ press ≤ 1}. */
    public TriggerProcessor(float press, float release) {
        if (!(release > 0f && release <= press && press <= 1f)) {
            throw new IllegalArgumentException("umbrales no válidos: pulsar=" + press + ", soltar=" + release);
        }
        this.press = press;
        this.release = release;
    }

    /** Valor de GLFW en [-1, 1] → [0, 1]; {@code NaN} o infinito cuentan como suelto. */
    public static float normalize(float glfwValue) {
        if (!Float.isFinite(glfwValue)) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, (glfwValue + 1f) / 2f));
    }

    /** Actualiza con el valor de GLFW y devuelve si el gatillo cuenta como pulsado. */
    public boolean update(float glfwValue) {
        float value = normalize(glfwValue);
        if (pressed) {
            if (value < release) {
                pressed = false;
            }
        } else if (value >= press) {
            pressed = true;
        }
        return pressed;
    }

    public boolean isPressed() {
        return pressed;
    }

    public void reset() {
        pressed = false;
    }
}
