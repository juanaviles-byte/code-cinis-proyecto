package com.arcanecontroller.core.model;

import java.util.Optional;

/**
 * Botones del mando con los nombres del DualShock 4 y su índice en el estado de gamepad de GLFW
 * ({@code GLFW_GAMEPAD_BUTTON_*} de LWJGL 3.3.1; TD-002). El orden de las constantes es el de esos índices.
 */
public enum GamepadButton {
    CROSS(0),
    CIRCLE(1),
    SQUARE(2),
    TRIANGLE(3),
    L1(4),
    R1(5),
    SHARE(6),
    OPTIONS(7),
    PS(8),
    L3(9),
    R3(10),
    DPAD_UP(11),
    DPAD_RIGHT(12),
    DPAD_DOWN(13),
    DPAD_LEFT(14);

    /** Número de botones del estado de gamepad de GLFW ({@code GLFW_GAMEPAD_BUTTON_LAST + 1}). */
    public static final int COUNT = 15;

    private static final GamepadButton[] BY_INDEX = new GamepadButton[COUNT];

    static {
        for (GamepadButton button : values()) {
            BY_INDEX[button.glfwIndex] = button;
        }
    }

    private final int glfwIndex;

    GamepadButton(int glfwIndex) {
        this.glfwIndex = glfwIndex;
    }

    /** Índice del botón en {@code GLFWGamepadState#buttons}. */
    public int glfwIndex() {
        return glfwIndex;
    }

    /** Botón con ese índice de GLFW, o vacío si el índice no existe. */
    public static Optional<GamepadButton> fromGlfwIndex(int index) {
        if (index < 0 || index >= COUNT) {
            return Optional.empty();
        }
        return Optional.of(BY_INDEX[index]);
    }
}
