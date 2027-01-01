package com.codecinis.client.viva;

import com.codecinis.client.BookClient;
import com.codecinis.client.ClientBook;
import com.codecinis.client.story.StoryClient;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.RedViva;
import com.codecinis.viva.RedViva.Vista;
import com.codecinis.viva.Vivas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Los botones de siempre para todas las clases vivas. Con el libro activo no toca nada: L2 lanza. Con otra cosa que su arma en
 * la mano, todo es como en Minecraft. R2 mirando un bloque rompe como siempre.
 */
public final class EntradaViva {
    private static final int MANTIENE = 9, SIGUE = 5;
    private static int ataca = -1;
    private static boolean usa;

    private EntradaViva() { }

    private static boolean libre(LocalPlayer p) {
        return p != null && !p.isSpectator() && p.isAlive() && Minecraft.getInstance().screen == null && !ClientBook.isActive();
    }

    /** Está en su oficio, o por empezarlo: agachado, mirando su taller y con lo del primer paso en la mano. Si no, poner bloques es como siempre. */
    private static boolean enTaller(Minecraft m, ClaseViva c, Vista v) {
        if (v.oficio()) return true;
        return m.player.isShiftKeyDown() && m.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK && c.taller(m.level.getBlockState(b.getBlockPos()))
                && Vivas.empiezaOficio(c, v.modo(), m.player.getMainHandItem());
    }

    @SubscribeEvent
    public static void alPulsar(InputEvent.InteractionKeyMappingTriggered e) {
        Vista v = VistaViva.yo();
        if (v == null || e.isCanceled()) return;
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        ClaseViva c = VistaViva.miClase();
        if (c == null || !libre(p)) return;
        boolean suya = c.suArma(p.getMainHandItem()), bloque = m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK;
        if (e.isAttack()) {
            // Un bloque se rompe y a una vaca se le pega como en Minecraft.
            if (!v.oficio() && (!suya || ataca < 0 && (bloque || pacifico(m)))) return;
            corta(e);
            if (ataca >= 0) return;
            ataca = 0;
            p.swing(InteractionHand.MAIN_HAND);
            RedViva.golpe();
        } else if (e.isUseItem()) {
            boolean taller = enTaller(m, c, v);
            // El escudo de la otra mano se levanta igual, además de lo que haga la clase.
            boolean escudo = !taller && p.getOffhandItem().getUseAnimation() == UseAnim.BLOCK;
            if (usa) {
                // Mantenido no repite, y tampoco deja pasar el botón a lo que hay debajo.
                if (taller || suya && !escudo) corta(e);
                return;
            }
            if (e.getHand() != InteractionHand.MAIN_HAND) return;
            // Con una antorcha u otra cosa en la otra mano, mirando un bloque, es para ponerla.
            boolean pone = bloque && !escudo && !p.getOffhandItem().isEmpty();
            // Un atril con libro: agachado y con la mano vacía se saca. Ese gesto es del atril, aunque la clase también lo use.
            if (!taller && p.isShiftKeyDown() && p.getMainHandItem().isEmpty() && atrilConLibro(m)) return;
            if (!taller && (!suya || !p.isShiftKeyDown() && (pone || seUsa(m)))) return;
            usa = true;
            if (!escudo) corta(e);
            RedViva.usa();
        }
    }

    private static boolean atrilConLibro(Minecraft m) {
        if (!(m.hitResult instanceof BlockHitResult b) || b.getType() != HitResult.Type.BLOCK) return false;
        BlockState s = m.level.getBlockState(b.getBlockPos());
        return s.getBlock() instanceof net.minecraft.world.level.block.LecternBlock && s.getValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK);
    }

    private static boolean pacifico(Minecraft m) { return m.hitResult instanceof EntityHitResult h && !(h.getEntity() instanceof Enemy) && !com.codecinis.client.grimorios.VistaGrimorios.rival(h.getEntity()); }

    private static void corta(InputEvent.InteractionKeyMappingTriggered e) {
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    /** Lo que en Minecraft ya hace algo al usarlo: comerciar, montar, sentar, abrir. */
    private static boolean seUsa(Minecraft m) {
        if (m.hitResult instanceof EntityHitResult h) {
            Entity q = h.getEntity();
            return q instanceof AbstractVillager || q instanceof Saddleable || q instanceof OwnableEntity o && o.getOwnerUUID() != null || q instanceof net.minecraft.world.entity.vehicle.AbstractMinecart || q instanceof net.minecraft.world.entity.vehicle.Boat;
        }
        if (m.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
            BlockState s = m.level.getBlockState(b.getBlockPos());
            return BookClient.isUsable(b) || s.hasBlockEntity() || s.getMenuProvider(m.level, b.getBlockPos()) != null;
        }
        return false;
    }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ataca < 0 && !usa) return;
        Minecraft m = Minecraft.getInstance();
        if (!m.options.keyUse.isDown()) usa = false;
        if (ataca < 0) return;
        ClaseViva c = VistaViva.miClase();
        if (c == null || !libre(m.player) || !m.options.keyAttack.isDown()) {
            if (c != null && (ataca >= MANTIENE || VistaViva.yo().oficio())) RedViva.suelta();
            ataca = -1;
        } else if (++ataca == MANTIENE) {
            RedViva.especial();
        } else if (ataca > MANTIENE && (ataca - MANTIENE) % SIGUE == 0) {
            RedViva.sostiene();
        }
    }

    /** La cruceta izquierda, con el libro guardado. Falso si no lleva una clase viva. */
    public static boolean cambia() {
        if (VistaViva.miClase() == null || !libre(Minecraft.getInstance().player)) return false;
        RedViva.cambia();
        return true;
    }

    /** La cruceta derecha. Falso si no lleva una clase viva o mira a un animal: entonces le habla. */
    public static boolean ordena() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (VistaViva.miClase() == null || !libre(p) || StoryClient.lookedAt(p, 6) instanceof Animal) return false;
        RedViva.ordena();
        return true;
    }
}
