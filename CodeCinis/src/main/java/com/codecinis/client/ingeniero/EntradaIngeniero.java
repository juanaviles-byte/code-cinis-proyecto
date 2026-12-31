package com.codecinis.client.ingeniero;

import com.codecinis.ingeniero.Ingeniero.Accion;
import com.codecinis.ingeniero.RedIngeniero;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Los botones del Ingeniero, como en su primera prueba. Con algo en la mano, o sin arma en el brazo, todo funciona como en
 * Minecraft.
 *
 * <p>Cruceta abajo, mantener: la piel cubre o se guarda; un toque sigue abriendo el libro. R2 ataca con el arma; si mira un
 * bloque a su alcance, rompe como siempre, y el taladro rompe como un pico. R2 mantenido: el especial. Manda dónde empezó el
 * botón: si empezó peleando, pasar la mira por un bloque no lo pica; si empezó picando, sigue picando. L2 mantenido: cierra la piel. Cruceta izquierda, con el
 * libro guardado: cambia de arma; agachado, de armadura (provisorio: la rueda de armaduras viene después).
 */
public final class EntradaIngeniero {
    private static final int MANTIENE = 9;
    /** Quien integra pone aquí si el libro está activo. */
    public static BooleanSupplier libroActivo = () -> false;
    private static int ataca = -1, usa = -1, abajo = -1, pica;
    private static boolean antes;

    private EntradaIngeniero() { }

    private static boolean libre(LocalPlayer p) {
        return p != null && VistaIngeniero.es(p) && !libroActivo.getAsBoolean() && com.codecinis.manos.Manos.libre(p) && !p.isSpectator() && Minecraft.getInstance().screen == null;
    }

    @SubscribeEvent
    public static void alPulsarIngeniero(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance();
        if (!e.isAttack() || !libre(m.player)) return;
        // Con un bloque en la mira el juego insiste mientras se mantiene el botón; sin él, solo avisa si se volvió a apretar.
        if (ataca >= 0 && m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK) {
            e.setCanceled(true);
            e.setSwingHand(false);
            return;
        }
        if (!VistaIngeniero.armado(m.player)) {
            // Con la piel puesta y sin arma, la palma. Con alguien sujeto, el golpe que lo devuelve: eso lo decide el servidor.
            if (!VistaTraje.puesta(m.player) || !VistaTraje.sujeta(m.player) && m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK) return;
            e.setCanceled(true);
            e.setSwingHand(false);
            com.codecinis.ingeniero.RedIngeniero.pideTraje(com.codecinis.ingeniero.Traje.Accion.PALMA);
            return;
        }
        // Mirando un bloque a su alcance, rompe como siempre.
        if (m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK) return;
        e.setCanceled(true);
        ataca = 0;
        RedIngeniero.pide(Accion.ATACA);
    }

    @SubscribeEvent
    public static void alPasarIngeniero(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft m = Minecraft.getInstance();
        if (ataca >= 0) {
            if (!m.options.keyAttack.isDown() || !libre(m.player)) ataca = -1;
            // Se recogió el arma de tan caliente: no hay nada que pedir hasta soltar el botón.
            else if (!VistaIngeniero.armado(m.player)) ataca = Math.max(ataca, MANTIENE);
            else if (++ataca == MANTIENE) RedIngeniero.pide(Accion.ESPECIAL);
            // Mientras se mantiene, sigue el especial, al ritmo del arma: el servidor descarta lo que llegue antes de tiempo.
            else if (ataca > MANTIENE && ataca % 5 == 0) RedIngeniero.pide(Accion.ESPECIAL);
        }
        if (m.gameMode != null && m.gameMode.isDestroying() && libre(m.player) && VistaIngeniero.conTaladro(m.player) && m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK) {
            GestosIngeniero.muerde(m.level, m.hitResult.getLocation(), pica++);
        } else {
            pica = 0;
        }
        if (m.options.keyUse.isDown() && libre(m.player) && VistaIngeniero.cubre(m.player)) {
            if (++usa == MANTIENE) RedIngeniero.pide(Accion.CIERRA);
        } else {
            // Un toque de L2 abre la mano para atrapar; mantenerlo sigue cerrando la piel.
            if (usa >= 0 && usa < MANTIENE - 2 && libre(m.player) && VistaTraje.puesta(m.player) && (m.hitResult == null || m.hitResult.getType() != HitResult.Type.BLOCK)) com.codecinis.ingeniero.RedIngeniero.pideTraje(com.codecinis.ingeniero.Traje.Accion.ATRAPA);
            usa = -1;
        }
    }

    private static com.codecinis.client.RuedaDeGestos.Gesto gesto(String id, net.minecraft.world.item.Item icono, int brasa, java.util.function.BooleanSupplier puede, Runnable haz) {
        return new com.codecinis.client.RuedaDeGestos.Gesto("codecinis.traje." + id, new net.minecraft.world.item.ItemStack(icono), brasa, puede, haz);
    }

    /** La cruceta izquierda, con el libro guardado: la rueda del traje. Devuelve falso si no hizo nada. */
    public static boolean cambia() {
        if (com.codecinis.metal.client.ConectaMetal.mia()) return com.codecinis.metal.client.ConectaMetal.cambia();
        LocalPlayer p = Minecraft.getInstance().player;
        if (!libre(p)) return false;
        if (p.isCrouching()) { RedIngeniero.pide(Accion.ARMADURA); return true; }
        java.util.function.BooleanSupplier con = () -> VistaTraje.puesta(p), sin = () -> !VistaIngeniero.cubre(p);
        com.codecinis.client.RuedaDeGestos.abre("codecinis.traje.rueda", 0xFF9632, java.util.List.of(
            gesto("arma", net.minecraft.world.item.Items.IRON_SWORD, 0, con, () -> RedIngeniero.pide(Accion.ARMA)),
            gesto("cupula", net.minecraft.world.item.Items.SHIELD, 35, con, () -> RedIngeniero.pideTraje(com.codecinis.ingeniero.Traje.Accion.DOMO)),
            gesto("tirar", net.minecraft.world.item.Items.CHAIN, 15, con, () -> RedIngeniero.pideTraje(com.codecinis.ingeniero.Traje.Accion.TIRA)),
            gesto("armadura", net.minecraft.world.item.Items.NETHERITE_CHESTPLATE, 0, con, () -> RedIngeniero.pide(Accion.ARMADURA)),
            gesto("cuna", net.minecraft.world.item.Items.BLAST_FURNACE, 0, sin, () -> RedIngeniero.pideTraje(com.codecinis.ingeniero.Traje.Accion.CUNA))));
        return true;
    }

    /**
     * La cruceta abajo. Para quien no es Ingeniero devuelve lo mismo que recibe. Para él espera a ver si es un toque, que
     * abre o guarda el libro al soltar, o si se mantiene, que cubre o guarda la piel.
     *
     * @param pulso se apretó en este tick
     * @param sigue sigue apretada
     */
    public static boolean cruceta(boolean pulso, boolean sigue) {
        if (com.codecinis.metal.client.ConectaMetal.mia()) return com.codecinis.metal.client.ConectaMetal.cruceta(pulso, sigue);
        // Se apretó en este tick: llegó un pulso, o la tecla pasó a estar sostenida.
        boolean bajo = pulso || sigue && !antes;
        antes = sigue;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !VistaIngeniero.es(p)) {
            abajo = -1;
            return pulso;
        }
        if (abajo < 0) {
            if (!bajo) return false;
            // Un pulso sin tecla sostenida es un toque y nada más.
            if (!sigue) return true;
            abajo = 0;
            return false;
        }
        if (!sigue) {
            boolean toque = abajo < MANTIENE;
            abajo = -1;
            return toque;
        }
        if (++abajo == MANTIENE) RedIngeniero.pide(Accion.CUBRE);
        return false;
    }
}
