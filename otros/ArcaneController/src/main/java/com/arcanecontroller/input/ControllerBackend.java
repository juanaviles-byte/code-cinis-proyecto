package com.arcanecontroller.input;

import com.arcanecontroller.core.model.ControllerInfo;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.model.RawJoystickState;

import java.util.List;

/**
 * Lectura del mando aislada tras una interfaz (TD-002, TD-004): {@link GlfwControllerBackend} es la implementación
 * real; las pruebas usan una falsa. Todas las llamadas ocurren en el hilo principal.
 */
public interface ControllerBackend {
    /** Joysticks presentes en este momento, en orden de hueco. */
    List<ControllerInfo> scan();

    /**
     * Estado de gamepad del hueco, o {@code null} si ya no se puede leer (desconectado o sin mapeo de gamepad).
     */
    GamepadSnapshot readGamepad(int slot);

    /** Estado en bruto del hueco (sin mapeo), o {@code null} si no hay joystick. */
    RawJoystickState readRaw(int slot);
}
