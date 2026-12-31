package com.arcanecontroller.core.bridge;

import com.arcanecontroller.core.model.DigitalInput;

/**
 * Papel que cumple un botón en una pantalla que maneja su propio foco (TD-013). Los nombres forman parte del acuerdo con
 * los otros mods ({@code contrato-puente.txt}): no cambiarlos.
 */
public enum Role {
    ABRIR("abrir", DigitalInput.TOUCHPAD),
    ACEPTAR("aceptar", DigitalInput.CROSS),
    VOLVER("volver", DigitalInput.CIRCLE),
    ARRIBA("arriba", DigitalInput.DPAD_UP),
    ABAJO("abajo", DigitalInput.DPAD_DOWN),
    IZQUIERDA("izquierda", DigitalInput.DPAD_LEFT),
    DERECHA("derecha", DigitalInput.DPAD_RIGHT),
    ANTERIOR("anterior", DigitalInput.L2),
    SIGUIENTE("siguiente", DigitalInput.R2),
    CINTA_ANTERIOR("cinta_anterior", DigitalInput.L1),
    CINTA_SIGUIENTE("cinta_siguiente", DigitalInput.R1),
    PRINCIPAL("principal", DigitalInput.TRIANGLE),
    SECUNDARIA("secundaria", DigitalInput.SQUARE);

    private final String id;
    private final DigitalInput input;

    Role(String id, DigitalInput input) {
        this.id = id;
        this.input = input;
    }

    public String id() {
        return id;
    }

    public DigitalInput input() {
        return input;
    }
}
