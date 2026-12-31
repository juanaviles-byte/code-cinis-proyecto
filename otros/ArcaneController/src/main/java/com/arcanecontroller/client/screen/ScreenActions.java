package com.arcanecontroller.client.screen;

import com.arcanecontroller.ArcaneController;
import com.arcanecontroller.client.action.MouseEmulator;
import com.arcanecontroller.core.binding.ActionAggregator.Activity;
import com.arcanecontroller.core.binding.PressLedger;
import com.arcanecontroller.core.binding.PressLedger.Mode;
import com.arcanecontroller.core.binding.TouchscreenPolicy;
import com.arcanecontroller.core.navigation.GridNavigator;
import com.arcanecontroller.core.navigation.GridNavigator.Direction;
import com.arcanecontroller.core.navigation.GridNavigator.Target;
import com.arcanecontroller.input.PointerBackend;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import java.util.List;
import java.util.OptionalInt;

/**
 * Acciones de la capa de pantalla por tick (TD-010), en este orden:
 * <ol>
 *   <li>Cruceta: salto a la ranura o al botón vecino ({@link GridNavigator}).</li>
 *   <li>Clics ({@code mouse.left}/{@code mouse.right}) por {@code MouseHandler#onPress}, con {@link PressLedger} en
 *       modo PULSE. Si la cruceta movió el puntero en este tick, esperan al siguiente: Minecraft ve la posición nueva
 *       tras el {@code glfwPollEvents} del fotograma.</li>
 *   <li>Mover pila: {@code slotClicked(ranura bajo el puntero, índice, 0, QUICK_MOVE)} (AT 4; Mayúsculas + clic).</li>
 *   <li>Rueda: una muesca por pulsación.</li>
 * </ol>
 * El mando no emite eventos de teclado: no puede escribir en un campo de texto. Solo en el hilo principal.
 */
public final class ScreenActions {
    private final PressLedger<Integer> ledger = new PressLedger<>();
    private final ScreenPointer pointer;
    private PointerBackend backend;
    /** Pulsaciones aplazadas por un salto de la cruceta, por botón del ratón (0 izquierdo, 1 derecho). */
    private final int[] deferred = new int[2];
    private int deferredQuickMoves;
    private boolean touchscreenWarned;

    public ScreenActions(ScreenPointer pointer) {
        this.pointer = pointer;
    }

    public void setBackend(PointerBackend backend) {
        this.backend = backend;
    }

    public void apply(List<Activity> activities, Minecraft minecraft) {
        Screen screen = minecraft.screen;
        if (screen == null || backend == null) {
            return;
        }
        warnTouchscreen(minecraft);
        boolean jumped = false;
        Activity left = null;
        Activity right = null;
        int quickMoves = 0;
        int scroll = 0;
        for (Activity activity : activities) {
            switch (activity.action().kind()) {
                case NAVIGATE_UP -> jumped |= navigate(minecraft, screen, Direction.UP, activity.presses());
                case NAVIGATE_DOWN -> jumped |= navigate(minecraft, screen, Direction.DOWN, activity.presses());
                case NAVIGATE_LEFT -> jumped |= navigate(minecraft, screen, Direction.LEFT, activity.presses());
                case NAVIGATE_RIGHT -> jumped |= navigate(minecraft, screen, Direction.RIGHT, activity.presses());
                case MOUSE_LEFT -> left = activity;
                case MOUSE_RIGHT -> right = activity;
                case QUICK_MOVE -> quickMoves += activity.presses();
                case SCROLL_UP -> scroll += activity.presses();
                case SCROLL_DOWN -> scroll -= activity.presses();
                default -> {
                }
            }
        }
        if (jumped) {
            defer(left, InputConstants.MOUSE_BUTTON_LEFT);
            defer(right, InputConstants.MOUSE_BUTTON_RIGHT);
            deferredQuickMoves += quickMoves;
        } else {
            click(minecraft, left, InputConstants.MOUSE_BUTTON_LEFT);
            click(minecraft, right, InputConstants.MOUSE_BUTTON_RIGHT);
            quickMove(minecraft, quickMoves + deferredQuickMoves);
            deferredQuickMoves = 0;
        }
        for (int i = 0; i < Math.abs(scroll) && minecraft.screen == screen; i++) {
            MouseEmulator.scrollScreen(minecraft, scroll > 0 ? 1 : -1);
        }
    }

    /** Reinicio seguro: suelta los botones del ratón que pulsó el mando y que el ratón real no mantiene. */
    public void releaseAll(Minecraft minecraft) {
        deferred[0] = 0;
        deferred[1] = 0;
        deferredQuickMoves = 0;
        for (Integer button : ledger.releaseAll()) {
            if (!physicalHoldCounts(minecraft, button, true)) {
                MouseEmulator.button(minecraft, button, false);
            }
        }
    }

    private boolean navigate(Minecraft minecraft, Screen screen, Direction direction, int presses) {
        boolean moved = false;
        for (int i = 0; i < presses; i++) {
            List<Target> targets = ScreenGeometry.targets(screen);
            double fromX = ScreenPointer.guiX(minecraft);
            double fromY = ScreenPointer.guiY(minecraft);
            if (moved) {
                // Varios saltos en un tick: se parte del destino anterior (MouseHandler aún no lo ve).
                fromX = lastJumpX;
                fromY = lastJumpY;
            }
            OptionalInt next = GridNavigator.next(targets, fromX, fromY, direction);
            if (next.isEmpty()) {
                break;
            }
            Target target = targets.get(next.getAsInt());
            lastJumpX = target.centerX();
            lastJumpY = target.centerY();
            Window window = minecraft.getWindow();
            pointer.jumpTo(minecraft, lastJumpX * ScreenGeometry.scaleX(window),
                    lastJumpY * ScreenGeometry.scaleY(window));
            moved = true;
        }
        return moved;
    }

    private double lastJumpX;
    private double lastJumpY;

    private void defer(Activity activity, int button) {
        if (activity != null) {
            deferred[button] += activity.presses();
        }
    }

    private void click(Minecraft minecraft, Activity activity, int button) {
        boolean held = activity != null && activity.held();
        int presses = (activity == null ? 0 : activity.presses()) + deferred[button];
        deferred[button] = 0;
        switch (ledger.update(button, held, presses, Mode.PULSE,
                physicalHoldCounts(minecraft, button, ledger.isOwned(button)))) {
            case PRESS -> {
                for (int i = 0; i < presses; i++) {
                    if (i > 0) {
                        MouseEmulator.button(minecraft, button, false); // varias pulsaciones en un tick
                    }
                    MouseEmulator.button(minecraft, button, true);
                }
            }
            case RELEASE -> MouseEmulator.button(minecraft, button, false);
            case TOGGLE, KEEP, NONE -> {
            }
        }
    }

    private void quickMove(Minecraft minecraft, int presses) {
        if (presses <= 0 || !(minecraft.screen instanceof AbstractContainerScreen<?> container)) {
            return;
        }
        Slot slot = container.getSlotUnderMouse();
        if (slot == null || !slot.isActive()) {
            return;
        }
        for (int i = 0; i < presses; i++) {
            // Lo mismo que Mayúsculas + clic izquierdo en AbstractContainerScreen#mouseClicked.
            container.slotClicked(slot, slot.index, InputConstants.MOUSE_BUTTON_LEFT, ClickType.QUICK_MOVE);
        }
        ArcaneController.LOGGER.debug("Mando: mover pila desde la ranura {} ({}).", slot.index,
                container.getClass().getSimpleName());
    }

    /** El botón físico mantenido impide pulsar o soltar el del mando, salvo lo que dice {@link TouchscreenPolicy}. */
    private boolean physicalHoldCounts(Minecraft minecraft, int button, boolean owned) {
        boolean held = backend != null && backend.isMouseButtonDown(minecraft.getWindow().getWindow(), button);
        return TouchscreenPolicy.physicalHoldCounts(minecraft.options.touchscreen().get(), owned, held);
    }

    /** Con «Pantalla táctil», un clic no toma objetos: hay que arrastrarlos. Se avisa una vez por activación. */
    private void warnTouchscreen(Minecraft minecraft) {
        boolean touchscreen = minecraft.options.touchscreen().get();
        if (touchscreen && !touchscreenWarned) {
            ArcaneController.LOGGER.warn("Mando: la opción «Pantalla táctil» de Minecraft está activada: en los "
                    + "inventarios los objetos solo se mueven arrastrándolos, no con un clic. Para usar el mando, "
                    + "desactívala en Opciones > Controles > Ajustes del ratón.");
        }
        touchscreenWarned = touchscreen;
    }
}
