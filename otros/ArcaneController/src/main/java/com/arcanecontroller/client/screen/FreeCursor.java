package com.arcanecontroller.client.screen;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.core.config.MotionSettings;
import com.arcanecontroller.core.model.GamepadAxis;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.navigation.RadialPointer;
import com.arcanecontroller.core.processing.ResponseCurve;
import com.arcanecontroller.core.processing.StickProcessor;
import com.arcanecontroller.core.processing.StickVector;
import com.arcanecontroller.input.PointerBackend;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

import java.util.Optional;

/**
 * Cursor libre sin pantalla (TD-010): menús radiales que sueltan el ratón en el juego, como la rueda de hechizos de
 * Iron's Spells ({@code SpellWheelOverlay#open} llama a {@code MouseHandler#releaseMouse}).
 * <p>
 * Se activa cuando, en el juego y sin pantalla, el ratón pasa de capturado a libre (no al cargar el mundo con el
 * ratón sin capturar). Mientras dura, la cámara del mando no gira (como la del ratón) y el stick derecho coloca el
 * puntero en el anillo ({@link RadialPointer}); con el stick en reposo, el puntero se queda donde estaba. Termina al
 * capturarse el ratón de nuevo, al abrirse una pantalla o al dejar de poder actuar el mando. Solo en el hilo
 * principal.
 */
public final class FreeCursor {
    private PointerBackend backend;
    private boolean wasGrabbed;
    private boolean active;
    private MotionSettings cachedFor;
    private StickProcessor stick;
    private long lastX = Long.MIN_VALUE;
    private long lastY = Long.MIN_VALUE;

    public void setBackend(PointerBackend backend) {
        this.backend = backend;
    }

    /**
     * Por fotograma, antes de la cámara.
     *
     * @param canActInGame el mando puede actuar en el juego (foco, sin pantalla, con jugador)
     * @return {@code true} si el cursor libre está activo: la cámara no debe girar
     */
    public boolean onFrame(Minecraft minecraft, boolean canActInGame, GamepadSnapshot snapshot,
                           MotionSettings motion) {
        boolean grabbed = minecraft.mouseHandler.isMouseGrabbed();
        if (!canActInGame || minecraft.screen != null) {
            setActive(false);
            wasGrabbed = grabbed;
            return false;
        }
        if (grabbed) {
            setActive(false);
        } else if (wasGrabbed) {
            setActive(true);
        }
        wasGrabbed = grabbed;
        if (!active || snapshot == null || backend == null) {
            return active;
        }
        if (motion != cachedFor || stick == null) {
            cachedFor = motion;
            stick = new StickProcessor((float) motion.cameraDeadzone(), (float) motion.outerDeadzone(),
                    ResponseCurve.LINEAR, false, false);
        }
        StickVector vector = stick.process(snapshot.axis(GamepadAxis.RIGHT_X), snapshot.axis(GamepadAxis.RIGHT_Y));
        Window window = minecraft.getWindow();
        Optional<RadialPointer.Point> point = RadialPointer.place(vector, window.getScreenWidth(),
                window.getScreenHeight());
        if (point.isPresent()) {
            long x = Math.round(point.get().x());
            long y = Math.round(point.get().y());
            if (x != lastX || y != lastY) {
                lastX = x;
                lastY = y;
                backend.setCursorPos(window.getWindow(), x, y);
            }
        }
        return true;
    }

    public void reset() {
        setActive(false);
        wasGrabbed = false;
    }

    private void setActive(boolean value) {
        if (value != active) {
            active = value;
            lastX = Long.MIN_VALUE;
            lastY = Long.MIN_VALUE;
            ArcaneController.LOGGER.debug(value
                    ? "Mando: cursor libre sin pantalla (menú radial): el stick derecho apunta y la cámara no gira."
                    : "Mando: fin del cursor libre.");
        }
    }
}
