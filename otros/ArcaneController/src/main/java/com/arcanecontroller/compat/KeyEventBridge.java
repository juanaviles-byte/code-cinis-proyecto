package com.arcanecontroller.compat;

import com.arcanecontroller.core.binding.KeyEventPolicy;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Avisa a los mods de {@link KeyEventPolicy} de que el mando ha pulsado o soltado una de sus teclas (TD-012), con el
 * mismo evento de Forge que lanza el teclado. No pasa por {@code KeyboardHandler}: ninguna pantalla ni campo de texto
 * lo recibe. Llamar en el hilo principal, después de cambiar el estado de la tecla.
 */
public final class KeyEventBridge {
    private KeyEventBridge() {
    }

    public static void pressed(KeyMapping key) {
        post(key, InputConstants.PRESS);
    }

    public static void released(KeyMapping key) {
        post(key, InputConstants.RELEASE);
    }

    private static void post(KeyMapping key, int action) {
        if (KeyEventPolicy.needsKeyEvent(key.getName())) {
            MinecraftForge.EVENT_BUS.post(new InputEvent.Key(codeOf(key.getKey()), 0, action, 0));
        }
    }

    /** Sin tecla de teclado asignada, el código «desconocido» que también envía GLFW: basta para quien usa consumeClick. */
    private static int codeOf(InputConstants.Key key) {
        return key.getType() == InputConstants.Type.KEYSYM ? key.getValue() : InputConstants.UNKNOWN.getValue();
    }
}
