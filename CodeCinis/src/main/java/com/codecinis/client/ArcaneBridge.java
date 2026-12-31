package com.codecinis.client;

import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * El otro extremo del puente de Arcane Controller: las pantallas del libro reciben los botones como papeles. Los dos mods
 * se hablan con funciones y tipos de Java corrientes; el acuerdo está en {@code contrato-puente.txt}, igual en ambos.
 * Sin Arcane Controller, o si algo falla, el libro se maneja con teclado y ratón.
 */
public final class ArcaneBridge {
    public static final int PROTOCOL = 1;
    private static final Logger LOGGER = LogUtils.getLogger();
    @Nullable
    private static volatile BiFunction<String, Object, Object> port;

    /** Una pantalla que se maneja con papeles. */
    public interface RoleScreen {
        void pressRole(String role);

        default void releaseRole(String role) {
        }

        /** El mando soltó todo: hay que cancelar lo que se estuviera manteniendo. */
        default void resetRoles() {
        }
    }

    /** Verdadero mientras se entrega un botón del mando: así una pantalla sabe si lo que llega viene del mando o del teclado. */
    private static boolean delivering;

    private ArcaneBridge() {
    }

    /** Lo que se está recibiendo ahora viene del mando, no del teclado. Solo en el hilo del juego. */
    static boolean fromController() {
        return delivering;
    }

    public static void onEnqueue(InterModEnqueueEvent event) {
        InterModComms.sendTo("arcanecontroller", "puente", ArcaneBridge::greeting);
    }

    public static Map<String, Object> greeting() {
        Map<String, Object> greeting = new HashMap<>();
        greeting.put("nombre", "Code Cinis");
        greeting.put("protocolo", PROTOCOL);
        greeting.put("minimo", PROTOCOL);
        greeting.put("puerto", (BiFunction<String, Object, Object>) ArcaneBridge::receive);
        return greeting;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static Object receive(String message, @Nullable Object data) {
        switch (message) {
            case "enlace" -> {
                if (data instanceof Map<?, ?> answer && answer.get("puerto") instanceof BiFunction<?, ?, ?> theirs) {
                    port = (BiFunction<String, Object, Object>) theirs;
                    LOGGER.info("Code Cinis: enlazado con Arcane Controller.");
                }
            }
            case "rechazo" -> LOGGER.warn("Code Cinis: Arcane Controller no aceptó el enlace: {}", data);
            // El gatillo está a medio camino, sin pantalla abierta: con el libro activo se marca dónde caería el conjuro.
            case "apunta" -> Apunta.pon(Boolean.TRUE.equals(data));
            default -> {
                if (Minecraft.getInstance().screen instanceof RoleScreen screen) {
                    delivering = true;
                    try {
                        switch (message) {
                            case "pulsar" -> screen.pressRole(String.valueOf(data));
                            case "soltar" -> screen.releaseRole(String.valueOf(data));
                            case "reinicio" -> screen.resetRoles();
                            default -> { }
                        }
                    } finally {
                        delivering = false;
                    }
                }
            }
        }
        return null;
    }

    /** La pantalla abierta quiere papeles. Vale solo para ella: Arcane Controller lo olvida al cambiar de pantalla. */
    static <T extends Screen & RoleScreen> void focus(T screen) {
        ask("contexto", "libro");
    }

    /**
     * El botón del mando que tiene esa tecla (por su nombre, como {@code key.codecinis.open_book}), para las ayudas que
     * nombran botones. Nulo si ninguno la tiene o si no está Arcane Controller: entonces se muestra la tecla, como siempre.
     */
    @Nullable
    public static String boton(String tecla) {
        return ask("boton", tecla) instanceof String boton && !boton.isEmpty() ? boton : null;
    }

    /** Hay un mando enviando datos: el libro muestra botones en vez de teclas. */
    public static boolean controllerLive() {
        return ask("consulta", null) instanceof Map<?, ?> state && Boolean.TRUE.equals(state.get("mando"));
    }

    @Nullable
    private static Object ask(String message, @Nullable Object data) {
        BiFunction<String, Object, Object> theirs = port;
        if (theirs == null) {
            return null;
        }
        try {
            return theirs.apply(message, data);
        } catch (RuntimeException | LinkageError e) {
            port = null;
            LOGGER.warn("Code Cinis: falló el puente con Arcane Controller; el libro sigue con teclado y ratón.", e);
            return null;
        }
    }
}
