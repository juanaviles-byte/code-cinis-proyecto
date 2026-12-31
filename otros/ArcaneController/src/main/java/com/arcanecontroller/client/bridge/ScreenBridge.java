package com.arcanecontroller.client.bridge;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.core.bridge.BridgeLink;
import com.arcanecontroller.core.bridge.Role;
import com.arcanecontroller.core.bridge.StickSteps;
import com.arcanecontroller.core.config.MotionSettings;
import com.arcanecontroller.core.model.GamepadAxis;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.processing.ButtonEdges;
import com.arcanecontroller.core.processing.ResponseCurve;
import com.arcanecontroller.core.processing.StickProcessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Pantallas de otros mods que manejan su propio foco (TD-013). El mod saluda al arrancar por el buzón de Forge
 * ({@code puente}) y, al abrir su pantalla, pide el contexto {@code libro}: mientras siga abierta, los botones llegan
 * como papeles y el mando no mueve el puntero ni hace clic. Vale solo para esa pantalla; con cualquier otra, o si el otro
 * mod falla, todo sigue como siempre. Solo en el hilo principal, salvo el saludo.
 */
public final class ScreenBridge {
    private volatile BridgeLink link;
    private Screen focused;
    private final StickSteps steps = new StickSteps();
    private MotionSettings cachedFor;
    private StickProcessor stick;
    private final BooleanSupplier live;

    /** @param live el mando está conectado y envía datos */
    public ScreenBridge(BooleanSupplier live) {
        this.live = live;
    }

    /** Llega en un hilo de carga: solo se guarda el enlace. */
    public void onGreetings(InterModProcessEvent event) {
        event.getIMCStream("puente"::equals).forEach(message -> {
            BridgeLink greeted = BridgeLink.greet(message.messageSupplier().get(), this::receive, ScreenBridge::log);
            if (greeted != null) {
                link = greeted;
                ArcaneController.LOGGER.info("Mando: puente con {} listo.", greeted.mod());
            }
        });
    }

    private static void log(String text, Throwable error) {
        ArcaneController.LOGGER.warn("Mando: puente: {}", text, error);
    }

    private Object receive(String message, Object data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            return null;
        }
        return switch (message) {
            case "contexto" -> {
                focused = "libro".equals(data) ? minecraft.screen : null;
                steps.reset();
                yield focused != null;
            }
            case "consulta" -> {
                Map<String, Object> buttons = new HashMap<>();
                for (Role role : Role.values()) {
                    buttons.put(role.id(), role.input().name());
                }
                Map<String, Object> state = new HashMap<>();
                state.put("mando", live.getAsBoolean());
                state.put("botones", buttons);
                yield state;
            }
            default -> null;
        };
    }

    /** La pantalla abierta recibe papeles en vez de puntero y clics. */
    public boolean handles(Screen screen) {
        BridgeLink current = link;
        return screen != null && screen == focused && current != null && !current.isOff();
    }

    /** Por tick, en lugar de las acciones de pantalla. */
    public void tick(Minecraft minecraft, ButtonEdges edges, GamepadSnapshot snapshot, MotionSettings motion) {
        Screen screen = minecraft.screen;
        for (Role role : Role.values()) {
            for (int i = 0; i < edges.pressCount(role.input()) && handles(minecraft.screen); i++) {
                link.send("pulsar", role.id());
            }
            if (edges.wasReleased(role.input()) && minecraft.screen == screen) {
                link.send("soltar", role.id());
            }
        }
        if (snapshot == null || !handles(minecraft.screen)) {
            return;
        }
        if (motion != cachedFor || stick == null) {
            cachedFor = motion;
            stick = new StickProcessor((float) motion.movementDeadzone(), (float) motion.outerDeadzone(),
                    ResponseCurve.LINEAR, false, false);
        }
        Role step = steps.tick(stick.process(snapshot.axis(GamepadAxis.LEFT_X), snapshot.axis(GamepadAxis.LEFT_Y)));
        if (step != null) {
            link.send("pulsar", step.id());
            link.send("soltar", step.id());
        }
    }

    /** El mando soltó todo (desconexión, foco, cambio de pantalla o de asignaciones): el otro mod también debe hacerlo. */
    public void onSafeReset() {
        steps.reset();
        BridgeLink current = link;
        if (current != null) {
            current.send("reinicio", null);
        }
    }
}
