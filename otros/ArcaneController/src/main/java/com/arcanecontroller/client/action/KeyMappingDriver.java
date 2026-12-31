package com.arcanecontroller.client.action;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.compat.KeyEventBridge;
import com.arcanecontroller.core.binding.ActionAggregator.Activity;
import com.arcanecontroller.core.binding.GameAction;
import com.arcanecontroller.core.binding.PressLedger;
import com.arcanecontroller.core.binding.PressLedger.Mode;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pulsa {@code KeyMapping} concretos desde los botones del mando, como lo haría el teclado (TD-004, TD-005, TD-008 y
 * TD-009). La asignación se busca por su nombre ({@code KeyMapping#getName()}) en {@code Options#keyMappings}, donde
 * Forge añade también las teclas de los mods.
 *
 * <ul>
 *   <li>Flanco de pulsar: {@code setDown(true)} y {@code clickCount} + pulsaciones.</li>
 *   <li>Mantenido: se reafirma en cada tick ({@link Mode#HOLD}); agacharse y correr en modo alternar solo actúan en
 *       el flanco ({@link Mode#TOGGLE}); otras {@code ToggleKeyMapping}, de modo desconocido, solo en los flancos
 *       ({@link Mode#PULSE}).</li>
 *   <li>Al soltar: {@code setDown(false)} solo si la tecla física de esa asignación no está pulsada.</li>
 * </ul>
 * Los mods que solo miran sus teclas con el evento de teclado de Forge lo reciben de {@link KeyEventBridge} (TD-012).
 * Solo se usa en el hilo principal, al principio del tick.
 */
public final class KeyMappingDriver {
    private final PressLedger<KeyMapping> ledger = new PressLedger<>();
    private final Map<String, KeyMapping> byName = new HashMap<>();
    private final Set<String> warnedMissing = new HashSet<>();
    private KeyMapping[] indexed;

    /** Aplica las acciones de tecla de la capa (las demás se ignoran). Los flancos ya llevan el rearme aplicado. */
    public void apply(List<Activity> activities, Minecraft minecraft) {
        Options options = minecraft.options;
        for (Activity activity : activities) {
            if (minecraft.screen != null) {
                return; // un aviso abrió una pantalla: el resto espera al reinicio seguro del tick siguiente
            }
            if (activity.action().kind() != GameAction.Kind.KEY) {
                continue;
            }
            KeyMapping key = find(options, activity.action().keyName());
            if (key == null) {
                continue;
            }
            int presses = activity.presses();
            Mode mode = modeOf(options, key);
            switch (ledger.update(key, activity.held(), presses, mode, isPhysicallyHeld(minecraft, key))) {
                case PRESS -> {
                    key.setDown(true);
                    key.clickCount += presses;
                    // Mantenida, PRESS se repite en cada tick con 0 pulsaciones: no es otro aviso.
                    for (int i = 0; i < presses && minecraft.screen == null; i++) {
                        KeyEventBridge.pressed(key);
                    }
                }
                case TOGGLE -> {
                    for (int i = 0; i < presses; i++) {
                        key.setDown(true); // en modo alternar, cada llamada invierte el estado
                    }
                    key.clickCount += presses;
                }
                case RELEASE -> {
                    key.setDown(false);
                    KeyEventBridge.released(key);
                }
                case KEEP, NONE -> {
                }
            }
        }
    }

    /** Reinicio seguro: suelta solo lo que pulsó el mando y que la tecla física no mantiene. */
    public void releaseAll(Minecraft minecraft) {
        for (KeyMapping key : ledger.releaseAll()) {
            if (!isPhysicallyHeld(minecraft, key)) {
                key.setDown(false);
                KeyEventBridge.released(key);
            }
        }
    }

    public boolean holdsAnything() {
        return !ledger.isEmpty();
    }

    private KeyMapping find(Options options, String name) {
        KeyMapping[] mappings = options.keyMappings;
        if (mappings != indexed) {
            // Forge sustituye el array al registrar teclas nuevas (RegisterKeyMappingsEvent#register).
            byName.clear();
            for (KeyMapping mapping : mappings) {
                if (mapping != null) {
                    byName.putIfAbsent(mapping.getName(), mapping);
                }
            }
            indexed = mappings;
        }
        KeyMapping key = byName.get(name);
        if (key == null && warnedMissing.add(name)) {
            ArcaneController.LOGGER.warn("Mando: no existe ninguna tecla llamada «{}»; ese botón no hará nada. Es "
                    + "normal si el mod de esa tecla no está instalado; si no, revisa bindings en "
                    + "arcanecontroller-client.toml.", name);
        }
        return key;
    }

    private static Mode modeOf(Options options, KeyMapping key) {
        if (key == options.keyShift) {
            return options.toggleCrouch().get() ? Mode.TOGGLE : Mode.HOLD;
        }
        if (key == options.keySprint) {
            return options.toggleSprint().get() ? Mode.TOGGLE : Mode.HOLD;
        }
        // Otra tecla alternable: su modo es privado. Con PULSE funciona en ambos modos (en modo alternar,
        // setDown(false) no hace nada).
        return key instanceof ToggleKeyMapping ? Mode.PULSE : Mode.HOLD;
    }

    /** El teclado o el ratón físicos mantienen la tecla de esta asignación. */
    static boolean isPhysicallyHeld(Minecraft minecraft, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key == null || key.equals(InputConstants.UNKNOWN) || key.getValue() < 0) {
            return false;
        }
        InputConstants.Type type = key.getType();
        if (type == InputConstants.Type.KEYSYM) {
            return InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue());
        }
        if (type == InputConstants.Type.MOUSE) {
            // Se pregunta a GLFW y no a MouseHandler: si el botón se suelta con una pantalla abierta (un cofre), Minecraft
            // no se entera y lo da por apretado; el gatillo quedaba pegado al soltarlo (TD-009).
            return switch (key.getValue()) {
                case 0, 1, 2 -> GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(), key.getValue()) == GLFW.GLFW_PRESS;
                default -> false;
            };
        }
        return false; // SCANCODE: no hay forma fiable de consultarlo; se suelta
    }
}
