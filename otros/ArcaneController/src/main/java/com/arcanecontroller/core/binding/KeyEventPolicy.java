package com.arcanecontroller.core.binding;

import java.util.List;

/**
 * Teclas de otros mods que solo se consultan cuando llega el evento de teclado de Forge ({@code InputEvent.Key}), no en
 * cada tick (TD-012). Con el mando no actuarían, o actuarían tarde, con la siguiente tecla del teclado. Comprobado en el
 * bytecode de los mods del usuario; es una lista cerrada para no avisar a quien no lo necesita.
 */
public final class KeyEventPolicy {
    private static final List<String> PREFIXES = List.of(
            "key.ars_nouveau.",
            "key.occultism.",
            "key.runicskills.",
            "key.jade.",
            "bloodmagic.keybind.");

    private KeyEventPolicy() {
    }

    /** @param keyName {@code KeyMapping#getName()} */
    public static boolean needsKeyEvent(String keyName) {
        return keyName != null && PREFIXES.stream().anyMatch(keyName::startsWith);
    }
}
