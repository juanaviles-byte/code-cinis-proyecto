package com.arcanecontroller.core.binding;

/**
 * Botones del ratón emulados con la opción «Pantalla táctil» de Minecraft (TD-010). En ese modo
 * {@code MouseHandler#onPress} cuenta pulsaciones y sueltas, e ignora los clics mientras la cuenta no vuelva a cero:
 * si el mando pulsó y no suelta porque el ratón físico mantiene el botón, los clics quedan bloqueados hasta reiniciar.
 * Soltar es seguro: con otro botón pendiente, Minecraft solo descuenta.
 */
public final class TouchscreenPolicy {
    private TouchscreenPolicy() {
    }

    /** Si el botón físico mantenido debe impedir que el mando pulse o suelte el suyo. */
    public static boolean physicalHoldCounts(boolean touchscreen, boolean ownedByController, boolean physicallyHeld) {
        return physicallyHeld && !(touchscreen && ownedByController);
    }
}
