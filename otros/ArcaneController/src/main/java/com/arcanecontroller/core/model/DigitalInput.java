package com.arcanecontroller.core.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Entradas digitales del mando que pueden asignarse a una acción (TD-009): los 15 botones de GLFW, con el mismo
 * índice que {@link GamepadButton}, más los gatillos L2 y R2 convertidos en botón con histéresis
 * ({@code TriggerProcessor}) y el clic del panel táctil del DS4, leído del botón en bruto. El índice es el bit de la
 * máscara de {@code ButtonEdgeTracker}.
 */
public enum DigitalInput {
    CROSS(GamepadButton.CROSS),
    CIRCLE(GamepadButton.CIRCLE),
    SQUARE(GamepadButton.SQUARE),
    TRIANGLE(GamepadButton.TRIANGLE),
    L1(GamepadButton.L1),
    R1(GamepadButton.R1),
    SHARE(GamepadButton.SHARE),
    OPTIONS(GamepadButton.OPTIONS),
    PS(GamepadButton.PS),
    L3(GamepadButton.L3),
    R3(GamepadButton.R3),
    DPAD_UP(GamepadButton.DPAD_UP),
    DPAD_RIGHT(GamepadButton.DPAD_RIGHT),
    DPAD_DOWN(GamepadButton.DPAD_DOWN),
    DPAD_LEFT(GamepadButton.DPAD_LEFT),
    L2(null),
    R2(null),
    /** Clic del panel táctil del DS4 (botón en bruto 13 de DirectInput; TD-009). */
    TOUCHPAD(null);

    /** Número de entradas: 15 botones + 2 gatillos + panel táctil. */
    public static final int COUNT = 18;
    /** Máscara con todos los bits válidos. */
    public static final int ALL_MASK = (1 << COUNT) - 1;

    private final GamepadButton button;

    DigitalInput(GamepadButton button) {
        this.button = button;
    }

    /** Bit de esta entrada en las máscaras (botones: índice de GLFW; L2 = 15; R2 = 16; TOUCHPAD = 17). */
    public int bit() {
        return ordinal();
    }

    public int mask() {
        return 1 << ordinal();
    }

    /** Botón de GLFW correspondiente; vacío para los gatillos y el panel táctil. */
    public Optional<GamepadButton> button() {
        return Optional.ofNullable(button);
    }

    public static DigitalInput of(GamepadButton button) {
        return values()[button.glfwIndex()];
    }

    /** Por nombre, sin distinguir mayúsculas y sin espacios alrededor; vacío si no existe. */
    public static Optional<DigitalInput> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String wanted = name.trim().toUpperCase(Locale.ROOT);
        for (DigitalInput input : values()) {
            if (input.name().equals(wanted)) {
                return Optional.of(input);
            }
        }
        return Optional.empty();
    }
}
