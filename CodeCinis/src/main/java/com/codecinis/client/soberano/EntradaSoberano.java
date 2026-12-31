package com.codecinis.client.soberano;

import com.codecinis.soberano.Hundidas;
import com.codecinis.soberano.RedSoberano;
import com.codecinis.soberano.Soberano.Accion;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Los botones de siempre, solo con la mano vacía y el libro guardado. Con algo en la mano, o mirando un bloque o un ser que se
 * usa, todo funciona como en Minecraft.
 *
 * <p>R2 saca la materia viva: ataca con la forma que haga falta o, si no hay a quién, toca lo que se mira sin romperlo.
 * Mantenido, manda a toda la corte; mantenido sobre un bloque, lo pica como siempre. L2 llama; mantenido, la marea; agachado, recoge.
 * Con piezas hundidas, R2 las usa solo; agachado frente al Pedestal, L2 hunde o saca. La cruceta izquierda abre la rueda, {@link #cambia}: a quién llamar o en qué convertirse.
 * La cruceta derecha no se usa aquí: es la de hablar con los animales.
 */
public final class EntradaSoberano {
    private static final int MANTIENE = 9;
    /** Quien integra pone aquí si el libro está activo: entonces L2 lanza conjuros y esta clase no lo toca. */
    public static BooleanSupplier libroActivo = () -> false;
    private static int ataca = -1, usa = -1, pica;
    private static boolean fuerte, marea, enBloque;

    private EntradaSoberano() { }

    private static boolean libre(LocalPlayer p) {
        return p != null && VistaSoberano.de(p).es() && com.codecinis.client.cuerpos.VistaCuerpos.mia() == null && !libroActivo.getAsBoolean() && com.codecinis.manos.Manos.libre(p) && !p.isSpectator() && Minecraft.getInstance().screen == null;
    }

    @SubscribeEvent
    public static void alPulsar(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance();
        if (!libre(m.player)) return;
        boolean bloque = m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK, ser = m.hitResult != null && m.hitResult.getType() == HitResult.Type.ENTITY;
        if (e.isAttack()) {
            // Sobre un bloque, un toque corto solo lo toca: no lo rompe. Manteniendo el botón se pica como en Minecraft.
            if (ataca < 0) enBloque = bloque;
            if (enBloque && ataca >= MANTIENE) return;
            e.setCanceled(true);
            if (ataca >= 0) e.setSwingHand(false);
            if (ataca < 0) {
                ataca = 0;
                fuerte = false;
                // Si está encendido: agachado y con algo hundido, se lo presta a la corte. Si no se puede, el servidor lo toma como un golpe común.
                RedSoberano.pide(m.player.isCrouching() && !bloque && Hundidas.PRESTAR && Hundidas.tengo() ? Accion.PRESTA : Accion.ATACA);
            }
        } else if (e.isUseItem() && e.getHand() == InteractionHand.MAIN_HAND) {
            // Agachado frente al Pedestal: ahí se hunde y se saca, no se recoge a la corte.
            if (usa < 0 && bloque && m.player.isSecondaryUseActive() && Hundidas.pedestal(mirado(m))) return;
            if (usa < 0 && (bloque && !m.player.isCrouching() || ser && !(((net.minecraft.world.phys.EntityHitResult) m.hitResult).getEntity() instanceof net.minecraft.world.entity.monster.Enemy))) return;
            corta(e);
            if (usa < 0) {
                usa = 0;
                marea = false;
                if (m.player.isCrouching()) {
                    marea = true;
                    RedSoberano.pide(Accion.RECOGE);
                }
            }
        }
    }

    private static BlockState mirado(Minecraft m) { return m.level.getBlockState(((BlockHitResult) m.hitResult).getBlockPos()); }

    /** Mientras se pica con una herramienta hundida, la materia sale con su silueta, golpea el bloque y vuelve, una y otra vez. */
    private static void pica(Minecraft m) {
        pica = 0;
        if (!(m.hitResult instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK) return;
        int silueta = Hundidas.siluetaParaPicar(m.player, mirado(m));
        if (silueta == 0) return;
        pica = MateriaViva.pica(m.player, b.getLocation(), silueta);
    }

    private static void corta(InputEvent.InteractionKeyMappingTriggered e) {
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft m = Minecraft.getInstance();
        if (ataca >= 0) {
            if (!m.options.keyAttack.isDown() || !libre(m.player)) ataca = -1;
            else if (enBloque) {
                ataca = Math.min(ataca + 1, MANTIENE);
                if (ataca >= MANTIENE && --pica <= 0) pica(m);
            }
            else if (++ataca == MANTIENE && !fuerte) {
                fuerte = true;
                RedSoberano.pide(Accion.ATACA_FUERTE);
            } else if (ataca > MANTIENE && ataca % 10 == 0) {
                RedSoberano.pide(Accion.ATACA);
            }
        }
        if (usa >= 0) {
            boolean suelto = !m.options.keyUse.isDown();
            if (!libre(m.player)) usa = -1;
            else if (suelto) {
                if (!marea) RedSoberano.pide(Accion.LLAMA);
                usa = -1;
            } else if (++usa == MANTIENE && !marea) {
                marea = true;
                RedSoberano.pide(Accion.MAREA);
            }
        }
    }

    /** La cruceta izquierda con el libro guardado. Con otro cuerpo da lo mismo qué haya en la mano. Falso si no hizo nada. */
    public static boolean cambia() {
        LocalPlayer p = Minecraft.getInstance().player;
        return (libre(p) || com.codecinis.client.cuerpos.VistaCuerpos.mia() != null) && com.codecinis.client.RuedaDeCuerpos.abre();
    }
}
