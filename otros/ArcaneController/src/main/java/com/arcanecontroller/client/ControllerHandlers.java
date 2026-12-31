package com.arcanecontroller.client;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.client.action.ActionRouter;
import com.arcanecontroller.client.bridge.ScreenBridge;
import com.arcanecontroller.client.camera.CameraController;
import com.arcanecontroller.client.config.ClientConfig;
import com.arcanecontroller.client.config.ClientSettings;
import com.arcanecontroller.client.diag.Diagnostics;
import com.arcanecontroller.client.movement.MovementHandler;
import com.arcanecontroller.client.screen.FreeCursor;
import com.arcanecontroller.client.screen.ScreenActions;
import com.arcanecontroller.client.screen.ScreenPointer;
import com.arcanecontroller.compat.ControllerModDetector;
import com.arcanecontroller.core.binding.BindingSet;
import com.arcanecontroller.core.binding.Layer;
import com.arcanecontroller.core.device.ControllerModPolicy;
import com.arcanecontroller.core.model.DigitalInput;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.processing.ButtonEdges;
import com.arcanecontroller.input.ControllerService;
import com.arcanecontroller.input.GlfwControllerBackend;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Manejadores por fotograma y por tick (TD-004, «Flujo por fotograma y por tick»):
 * <ul>
 *   <li>{@code RenderTickEvent} START: lectura del mando, cámara, cursor libre y puntero en pantallas (TD-010).</li>
 *   <li>{@code ClientTickEvent} START: diagnóstico, reinicio seguro y acciones de la capa activa (TD-009).</li>
 *   <li>{@code MovementInputUpdateEvent}: movimiento analógico.</li>
 * </ul>
 * Cada uno comprueba el hilo (TD-005, punto 7) y captura cualquier error (TD-005, punto 8): un fallo suelta lo del
 * mando y lo apaga, nunca el juego.
 */
public final class ControllerHandlers {
    // Solo se tocan en el hilo principal.
    private static ControllerService service;
    private static boolean started;
    private static final ScreenPointer SCREEN_POINTER = new ScreenPointer();
    /** Pantallas de otros mods con foco propio (TD-013). */
    static final ScreenBridge BRIDGE = new ScreenBridge(() -> service != null && service.isLive());
    private static final ActionRouter ROUTER = new ActionRouter(new ScreenActions(SCREEN_POINTER));
    private static final FreeCursor FREE_CURSOR = new FreeCursor();
    /** Avisos de la configuración ya escritos en el registro. */
    private static List<String> reportedMessages = List.of();
    /** Asignaciones aplicadas; al cambiar se hace un reinicio seguro. */
    private static BindingSet appliedBindings;
    private static final InputSafety SAFETY = new InputSafety();
    private static final MovementHandler MOVEMENT = new MovementHandler();
    private static final CameraController CAMERA = new CameraController();
    private static final AtomicBoolean THREAD_WARNED = new AtomicBoolean();

    private ControllerHandlers() {
    }

    /** Arranque en el hilo principal ({@code FMLClientSetupEvent#enqueueWork}); no llama todavía a GLFW. */
    static void start() {
        if (started) {
            return;
        }
        started = true;
        try {
            ClientSettings settings = ClientConfig.current();
            ControllerModPolicy.Result mods =
                    ControllerModDetector.detect(settings.extraControllerModIds(), settings.forceEnable());
            if (!mods.ignoredExtraIds().isEmpty()) {
                ArcaneController.LOGGER.warn("Mando: se ignoran modid no válidos en compat.extraControllerModIds: {}",
                        mods.ignoredExtraIds());
            }
            GlfwControllerBackend backend = new GlfwControllerBackend();
            ControllerService created = new ControllerService(backend, new Diagnostics(ArcaneController.LOGGER));
            SCREEN_POINTER.setBackend(backend);
            ROUTER.setPointerBackend(backend);
            FREE_CURSOR.setBackend(backend);
            if (!mods.readController()) {
                created.disable("hay otro mod de mando cargado " + mods.detected() + "; Arcane Controller no lo "
                        + "leerá para no usar la misma entrada a la vez. Para forzarlo: compat.forceEnable = true "
                        + "y reiniciar.");
            } else if (mods.forced()) {
                ArcaneController.LOGGER.warn("Mando: hay otro mod de mando cargado {}, pero compat.forceEnable = "
                        + "true: se leerá igualmente y ambos pueden actuar a la vez.", mods.detected());
            } else {
                ArcaneController.LOGGER.info("Mando: lectura activada (GLFW de Minecraft).");
            }
            service = created;
            ClientConfig.replaceRetiredBindings();
        } catch (Exception | LinkageError e) {
            service = null;
            ArcaneController.LOGGER.error("Mando: no se pudo iniciar la lectura; el juego sigue con teclado y ratón.",
                    e);
        }
    }

    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || service == null || !onRenderThread()) {
            return;
        }
        try {
            if (ClientConfig.current().simulateBackendFailure()) {
                service.injectFailure("debug.simulateBackendFailure = true");
            }
            Minecraft minecraft = Minecraft.getInstance();
            ClientSettings settings = ClientConfig.current();
            long now = System.nanoTime();
            service.frame(now, minecraft.isWindowActive());
            GamepadSnapshot snapshot = service.latest().orElse(null);
            boolean inGame = InputSafety.canActInGame(minecraft, service);
            boolean freeCursor = FREE_CURSOR.onFrame(minecraft, inGame, snapshot, settings.motion());
            CAMERA.onFrame(minecraft.player, inGame && !freeCursor, snapshot, settings.motion(), now);
            SCREEN_POINTER.onFrame(minecraft, InputSafety.currentLayer(minecraft, service) == Layer.SCREEN
                            && !BRIDGE.handles(minecraft.screen),
                    snapshot, settings.motion(), settings.screen(), now);
        } catch (Exception e) {
            shutDown(e);
        }
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || service == null || !onRenderThread()) {
            return;
        }
        try {
            ClientSettings settings = ClientConfig.current();
            ButtonEdges edges = service.tick(settings.dumpState());
            Minecraft minecraft = Minecraft.getInstance();
            if (!settings.messages().equals(reportedMessages)) {
                reportedMessages = settings.messages();
                for (String message : reportedMessages) {
                    ArcaneController.LOGGER.warn("Mando: aviso de arcanecontroller-client.toml: {}", message);
                }
            }
            boolean bindingsChanged = !settings.bindings().equals(appliedBindings);
            if (bindingsChanged) {
                if (appliedBindings != null) {
                    ArcaneController.LOGGER.info("Mando: asignaciones nuevas aplicadas.");
                }
                appliedBindings = settings.bindings();
            }
            Layer layer = SAFETY.tick(minecraft, service, ROUTER, bindingsChanged);
            if (layer == null) {
                BRIDGE.onSafeReset();
            } else if (layer == Layer.SCREEN && BRIDGE.handles(minecraft.screen)) {
                BRIDGE.tick(minecraft, edges, service.latest().orElse(null), settings.motion());
                closeWithOptions(edges, minecraft);
            } else {
                ROUTER.apply(layer, appliedBindings, edges, minecraft);
            }
        } catch (Exception e) {
            shutDown(e);
        }
    }

    /** Options no tiene papel: sigue cerrando la pantalla, como en todas. */
    private static void closeWithOptions(ButtonEdges edges, Minecraft minecraft) {
        if (edges.wasPressed(DigitalInput.OPTIONS) && minecraft.screen != null && minecraft.screen.shouldCloseOnEsc()) {
            minecraft.screen.onClose();
        }
    }

    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (service == null || !(event.getEntity() instanceof LocalPlayer player) || !onRenderThread()) {
            return;
        }
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (player == minecraft.player && InputSafety.canActInGame(minecraft, service)) {
                MOVEMENT.apply(player, event.getInput(), service.latest().orElse(null),
                        ClientConfig.current().motion());
            }
        } catch (Exception e) {
            shutDown(e);
        }
    }

    private static boolean onRenderThread() {
        if (RenderSystem.isOnRenderThread()) {
            return true;
        }
        if (THREAD_WARNED.compareAndSet(false, true)) {
            ArcaneController.LOGGER.warn("Mando: evento recibido fuera del hilo principal ({}); se ignora.",
                    Thread.currentThread().getName());
        }
        return false;
    }

    private static void shutDown(Exception e) {
        service = null;
        CAMERA.reset();
        SCREEN_POINTER.reset();
        FREE_CURSOR.reset();
        try {
            SAFETY.shutDown(Minecraft.getInstance(), ROUTER);
        } catch (Exception | LinkageError releaseError) {
            e.addSuppressed(releaseError);
        }
        ArcaneController.LOGGER.error("Mando: error inesperado; el mando queda desactivado y el juego sigue con "
                + "teclado y ratón.", e);
    }
}
