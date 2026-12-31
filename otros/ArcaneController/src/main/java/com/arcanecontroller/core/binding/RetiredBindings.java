package com.arcanecontroller.core.binding;

import com.arcanecontroller.core.config.Profile;
import com.arcanecontroller.core.config.ProfileSet;
import com.arcanecontroller.core.model.DigitalInput;

import java.util.List;
import java.util.Map;

/**
 * Botones que apuntan a Iron's Spells cuando ese mod ya no está y sí está Code Cinis, que lo reemplaza (TD-013). Va por
 * acción, no por botón: si el usuario la movió, se cambia donde esté. Todo lo demás queda igual. Se puede repetir.
 */
public final class RetiredBindings {
    private static final Map<String, String> REPLACEMENTS = Map.of(
            "key.irons_spellbooks.spell_wheel", "key.codecinis.open_book",
            "key.irons_spellbooks.spellbook_cast", "key.codecinis.activate_book",
            "key.irons_spellbooks.spell_bar_modifier", "key.codecinis.bookmark_wheel");

    private RetiredBindings() {
    }

    /** Los tres perfiles, con esas acciones cambiadas. Si la nueva ya está en otro botón, el viejo queda sin asignar. */
    public static ProfileSet replace(ProfileSet profiles) {
        List<Profile> changed = profiles.profiles().stream()
                .map(profile -> profile.withBindings(replace(profile.bindings()))).toList();
        return new ProfileSet(profiles.active(), changed);
    }

    private static BindingSet replace(BindingSet before) {
        BindingSet after = before;
        for (Map.Entry<DigitalInput, GameAction> entry : before.layer(Layer.GAME).entrySet()) {
            String replacement = REPLACEMENTS.get(String.valueOf(entry.getValue().keyName()));
            if (replacement != null) {
                GameAction action = GameAction.key(replacement);
                boolean taken = after.layer(Layer.GAME).containsValue(action);
                after = after.with(Layer.GAME, entry.getKey(), taken ? null : action);
            }
        }
        return after;
    }
}
