package com.arcanecontroller.client.camera;

import com.arcanecontroller.core.config.MotionSettings;
import com.arcanecontroller.core.model.GamepadAxis;
import com.arcanecontroller.core.model.GamepadSnapshot;
import com.arcanecontroller.core.processing.CameraMath;
import com.arcanecontroller.core.processing.StickProcessor;
import com.arcanecontroller.core.processing.StickVector;
import net.minecraft.client.player.LocalPlayer;

/**
 * Cámara con el stick derecho (TD-004, TD-008). Por fotograma ({@code RenderTickEvent} START): grados por segundo
 * por el tiempo real del fotograma, pasados a {@code Entity#turn}, que multiplica por 0,15 (por eso
 * {@link CameraMath#toTurnUnits(double)} divide). Es la misma vía que el ratón, así que ambos se suman sin saltos
 * (TD-005, punto 3). No toca el renderizado. Solo en el hilo principal.
 */
public final class CameraController {
    private final CameraMath clock = new CameraMath();
    private MotionSettings cachedFor;
    private StickProcessor processor;

    /**
     * @param player   jugador, o {@code null}
     * @param canAct   el mando puede actuar en el juego (si no, se reinicia el reloj para evitar giros bruscos)
     * @param snapshot último estado del mando, o {@code null}
     */
    public void onFrame(LocalPlayer player, boolean canAct, GamepadSnapshot snapshot, MotionSettings settings,
                        long nowNanos) {
        if (!canAct || player == null || snapshot == null) {
            clock.reset();
            return;
        }
        double seconds = clock.frameSeconds(nowNanos);
        StickVector stick = processor(settings).process(snapshot.axis(GamepadAxis.RIGHT_X),
                snapshot.axis(GamepadAxis.RIGHT_Y));
        CameraMath.Turn turn = CameraMath.turn(stick, settings.horizontalSpeed(), settings.verticalSpeed(), seconds);
        if (!turn.isNone()) {
            player.turn(CameraMath.toTurnUnits(turn.yawDegrees()), CameraMath.toTurnUnits(turn.pitchDegrees()));
        }
    }

    public void reset() {
        clock.reset();
    }

    private StickProcessor processor(MotionSettings settings) {
        if (settings != cachedFor || processor == null) {
            cachedFor = settings;
            processor = settings.cameraStick();
        }
        return processor;
    }
}
