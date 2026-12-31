package com.arcanecontroller.core.model;

import java.util.Arrays;
import java.util.Locale;

/**
 * Estado del mando en un instante: los 6 ejes y los 15 botones del estado de gamepad de GLFW. Inmutable.
 */
public final class GamepadSnapshot {
    private final float[] axes;
    private final int buttonMask;
    private final boolean touchpad;

    /**
     * @param axes       valores de los ejes en el orden de {@link GamepadAxis}; se copian y los {@code NaN} o
     *                   infinitos pasan a 0
     * @param buttonMask bit {@code i} = botón con índice de GLFW {@code i} pulsado; se ignoran los bits de más
     */
    public GamepadSnapshot(float[] axes, int buttonMask) {
        this(axes, buttonMask, false);
    }

    /**
     * @param touchpad clic del panel táctil del DS4 (no forma parte del estado de gamepad de GLFW; se lee del botón
     *                 en bruto, TD-009)
     */
    public GamepadSnapshot(float[] axes, int buttonMask, boolean touchpad) {
        if (axes == null || axes.length != GamepadAxis.COUNT) {
            throw new IllegalArgumentException("se esperan " + GamepadAxis.COUNT + " ejes");
        }
        this.axes = new float[GamepadAxis.COUNT];
        for (int i = 0; i < GamepadAxis.COUNT; i++) {
            float value = axes[i];
            this.axes[i] = Float.isFinite(value) ? value : 0f;
        }
        this.buttonMask = buttonMask & ((1 << GamepadButton.COUNT) - 1);
        this.touchpad = touchpad;
    }

    public float axis(GamepadAxis axis) {
        return axes[axis.glfwIndex()];
    }

    public boolean isPressed(GamepadButton button) {
        return (buttonMask & (1 << button.glfwIndex())) != 0;
    }

    public int buttonMask() {
        return buttonMask;
    }

    /** Clic del panel táctil (solo DS4). */
    public boolean touchpad() {
        return touchpad;
    }

    /** Mismos valores exactos (la congelación por Bluetooth deja todo idéntico). */
    public boolean sameValues(GamepadSnapshot other) {
        return other != null && buttonMask == other.buttonMask && touchpad == other.touchpad
                && Arrays.equals(axes, other.axes);
    }

    /** Ejes redondeados a pasos de {@code step} y botones mantenidos, para el volcado. */
    public String describe(float step) {
        StringBuilder text = new StringBuilder();
        for (GamepadAxis axis : GamepadAxis.values()) {
            float value = axes[axis.glfwIndex()];
            float rounded = step > 0 ? Math.round(value / step) * step : value;
            if (rounded == 0f) {
                rounded = 0f; // evita «-0,00»
            }
            text.append(axis.name()).append('=').append(String.format(Locale.ROOT, "%+.2f", rounded)).append(' ');
        }
        text.append("| mantenidos:");
        boolean any = false;
        for (GamepadButton button : GamepadButton.values()) {
            if (isPressed(button)) {
                text.append(' ').append(button.name());
                any = true;
            }
        }
        if (touchpad) {
            text.append(" TOUCHPAD");
            any = true;
        }
        if (!any) {
            text.append(" ninguno");
        }
        return text.toString();
    }

    @Override
    public String toString() {
        return describe(0f);
    }
}
