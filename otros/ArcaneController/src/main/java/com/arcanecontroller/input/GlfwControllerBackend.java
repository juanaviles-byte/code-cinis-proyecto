package com.arcanecontroller.input;

import com.arcanecontroller.core.device.GuidParser;
import com.arcanecontroller.core.model.ControllerInfo;
import com.arcanecontroller.core.model.GamepadAxis;
import com.arcanecontroller.core.model.GamepadButton;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.model.RawJoystickState;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Backend real: la API de joystick y gamepad de GLFW del LWJGL 3.3.1 que trae Minecraft (TD-002). Es la única clase
 * del mod que usa {@code org.lwjgl.glfw}. GLFW solo admite estas llamadas en el hilo principal; no se registra
 * {@code glfwSetJoystickCallback} (sustituiría el callback global). Firmas verificadas en el bytecode de
 * {@code lwjgl-glfw-3.3.1.jar} (TD-007; {@code glfwSetCursorPos} y {@code glfwGetMouseButton}, TD-010).
 */
public final class GlfwControllerBackend implements ControllerBackend, PointerBackend {
    // Memoria gestionada por el GC (BufferUtils): no hay que liberarla.
    private final GLFWGamepadState state = GLFWGamepadState.create();
    /**
     * Clic del panel táctil del DS4: botón en bruto 13 del orden de DirectInput (cuadrado, cruz, círculo, triángulo,
     * L1, R1, L2, R2, Share, Options, L3, R3, PS, panel). GLFW no lo incluye en el estado de gamepad (TD-009).
     */
    static final int DS4_TOUCHPAD_RAW_BUTTON = 13;
    /** Huecos con un DS4 reconocido por VID/PID: solo en ellos se lee el panel táctil. */
    private final Set<Integer> ds4Slots = new HashSet<>();

    @Override
    public List<ControllerInfo> scan() {
        List<ControllerInfo> present = new ArrayList<>();
        ds4Slots.clear();
        for (int jid = GLFW.GLFW_JOYSTICK_1; jid <= GLFW.GLFW_JOYSTICK_LAST; jid++) {
            if (!GLFW.glfwJoystickPresent(jid)) {
                continue;
            }
            String guid = GLFW.glfwGetJoystickGUID(jid);
            String name = GLFW.glfwGetJoystickName(jid);
            boolean gamepad = GLFW.glfwJoystickIsGamepad(jid);
            String gamepadName = gamepad ? GLFW.glfwGetGamepadName(jid) : "";
            ControllerInfo info = new ControllerInfo(jid, guid, name, gamepad, gamepadName,
                    GuidParser.parse(guid).ids());
            if (info.isDualShock4()) {
                ds4Slots.add(jid);
            }
            present.add(info);
        }
        return present;
    }

    @Override
    public GamepadSnapshot readGamepad(int slot) {
        if (!GLFW.glfwGetGamepadState(slot, state)) {
            return null;
        }
        float[] axes = new float[GamepadAxis.COUNT];
        for (int i = 0; i < GamepadAxis.COUNT; i++) {
            axes[i] = state.axes(i);
        }
        int mask = 0;
        for (int i = 0; i < GamepadButton.COUNT; i++) {
            if (state.buttons(i) == GLFW.GLFW_PRESS) {
                mask |= 1 << i;
            }
        }
        return new GamepadSnapshot(axes, mask, ds4Slots.contains(slot) && touchpadPressed(slot));
    }

    private static boolean touchpadPressed(int slot) {
        ByteBuffer buttons = GLFW.glfwGetJoystickButtons(slot);
        return buttons != null && buttons.remaining() > DS4_TOUCHPAD_RAW_BUTTON
                && buttons.get(buttons.position() + DS4_TOUCHPAD_RAW_BUTTON) == GLFW.GLFW_PRESS;
    }

    @Override
    public RawJoystickState readRaw(int slot) {
        FloatBuffer axisBuffer = GLFW.glfwGetJoystickAxes(slot);
        if (axisBuffer == null) {
            return null;
        }
        float[] axes = new float[axisBuffer.remaining()];
        for (int i = 0; i < axes.length; i++) {
            axes[i] = axisBuffer.get(axisBuffer.position() + i);
        }
        ByteBuffer buttonBuffer = GLFW.glfwGetJoystickButtons(slot);
        boolean[] buttons = new boolean[buttonBuffer == null ? 0 : buttonBuffer.remaining()];
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = buttonBuffer.get(buttonBuffer.position() + i) == GLFW.GLFW_PRESS;
        }
        ByteBuffer hatBuffer = GLFW.glfwGetJoystickHats(slot);
        int[] hats = new int[hatBuffer == null ? 0 : hatBuffer.remaining()];
        for (int i = 0; i < hats.length; i++) {
            hats[i] = hatBuffer.get(hatBuffer.position() + i) & 0xFF;
        }
        return new RawJoystickState(axes, buttons, hats);
    }

    @Override
    public void setCursorPos(long window, double x, double y) {
        GLFW.glfwSetCursorPos(window, x, y);
    }

    @Override
    public boolean isMouseButtonDown(long window, int button) {
        return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
    }
}
