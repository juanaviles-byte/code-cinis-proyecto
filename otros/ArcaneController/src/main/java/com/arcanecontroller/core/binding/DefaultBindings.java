package com.arcanecontroller.core.binding;

import java.util.List;

/**
 * Esquema por defecto del DS4 (TD-004, fijado en la etapa 5 por TD-009 con el usuario), en el texto de
 * {@link BindingParser}. Incluye teclas de mods del modpack del usuario (Iron's Spells, Ars Nouveau, Sophisticated
 * Backpacks y Xaero's World Map; TD-010: el clic del panel táctil abre la rueda de hechizos y PS el mapa); sin esos mods, esos botones no hacen nada y se avisa una vez en el registro.
 */
public final class DefaultBindings {
    public static final List<String> GAME = List.of(
            "CROSS=key.jump",
            "CIRCLE=key.drop",
            "SQUARE=key.swapOffhand",
            "TRIANGLE=key.inventory",
            "R2=key.attack",
            "L2=key.use",
            "R1=hotbar.next",
            "L1=hotbar.previous",
            "L3=key.sprint",
            "R3=key.sneak",
            "DPAD_UP=key.togglePerspective",
            "DPAD_DOWN=key.irons_spellbooks.spellbook_cast",
            "DPAD_LEFT=key.irons_spellbooks.spell_bar_modifier",
            "DPAD_RIGHT=key.ars_nouveau.selection_hud",
            "SHARE=key.sophisticatedbackpacks.open_backpack",
            "TOUCHPAD=key.irons_spellbooks.spell_wheel",
            "PS=gui.xaero_open_map",
            "OPTIONS=pause");

    /** Capa de pantalla (etapa 6, TD-010). Los sticks son fijos: el izquierdo mueve el puntero y el derecho desplaza. */
    public static final List<String> SCREEN = List.of(
            "CROSS=mouse.left",
            "SQUARE=mouse.right",
            "TRIANGLE=quick_move",
            "CIRCLE=close",
            "OPTIONS=close",
            "L1=scroll.up",
            "R1=scroll.down",
            "DPAD_UP=navigate.up",
            "DPAD_DOWN=navigate.down",
            "DPAD_LEFT=navigate.left",
            "DPAD_RIGHT=navigate.right");

    private DefaultBindings() {
    }

    /** Las asignaciones por defecto ya interpretadas. */
    public static BindingSet bindings() {
        return BindingParser.parse(GAME, SCREEN).bindings();
    }
}
