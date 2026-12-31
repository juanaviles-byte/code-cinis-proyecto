package com.codecinis.client.maestro;

import com.codecinis.client.ClientBook;
import com.codecinis.client.RuedaDeBestias;
import com.codecinis.client.story.StoryClient;
import com.codecinis.maestro.Esbirro;
import com.codecinis.maestro.Maestro;
import com.codecinis.maestro.Maestro.Accion;
import com.codecinis.maestro.RedMaestro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Los botones de siempre, sin teclas nuevas. Con el libro activo no toca nada: L2 lanza.
 *
 * <p>R2 sin un arma en la mano: pega; mantenido, sigue pegando. Con un arma pega el arma, y también deja esporas. Mirando un
 * bloque o un animal, todo es como en Minecraft. L2 mirando a un enemigo: los suyos van por él. L2 con la mano vacía mirando el
 * suelo: esperan ahí. L2 mantenido junto a uno caído: lo levanta. Cruceta derecha: la rueda.
 */
public final class EntradaMaestro {
    private static final double LEVANTA_A = 3.6;
    private static int ataca = -1;
    private static boolean usa, levanta;
    private static int pulso;

    private EntradaMaestro() { }

    private static boolean libre(LocalPlayer p) {
        return p != null && VistaMaestro.es() && !ClientBook.isActive() && !p.isSpectator() && p.isAlive() && Minecraft.getInstance().screen == null;
    }

    private static boolean bloque(Minecraft m) { return m.hitResult != null && m.hitResult.getType() == HitResult.Type.BLOCK; }

    /** Un ser que no es enemigo está en la mira: un aldeano, un animal, otro jugador. */
    private static boolean pacifico(Minecraft m) { return m.hitResult instanceof EntityHitResult h && !(h.getEntity() instanceof Enemy) && !com.codecinis.client.grimorios.VistaGrimorios.rival(h.getEntity()); }

    @SubscribeEvent
    public static void alPulsar(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        if (e.isCanceled() || !libre(p)) return;
        if (e.isAttack()) {
            if (!Maestro.desarmado(p.getMainHandItem()) || bloque(m) || pacifico(m)) return;
            e.setCanceled(true);
            if (ataca < 0) {
                ataca = 0;
                RedMaestro.pide(Accion.ATACA);
            }
        } else if (e.isUseItem() && e.getHand() == InteractionHand.MAIN_HAND) {
            boolean primera = !usa;
            usa = true;
            if (levanta) {
                corta(e);
                return;
            }
            if (!primera) return;
            if (caidoCerca(p)) {
                levanta = true;
                pulso = 0;
                corta(e);
                return;
            }
            if (pacifico(m)) return;
            RedMaestro.pide(Accion.ORDENA);
            // Con algo en la mano, mirando un bloque o con un escudo, el botón hace además lo de siempre.
            if (com.codecinis.manos.Manos.libre(p) && !bloque(m) && p.getOffhandItem().isEmpty()) corta(e);
        }
    }

    private static void corta(InputEvent.InteractionKeyMappingTriggered e) {
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    /** Uno de los suyos está caído a su alcance y más o menos adelante. Se mira solo al apretar el botón. */
    private static boolean caidoCerca(LocalPlayer p) {
        for (Esbirro c : p.level().getEntitiesOfClass(Esbirro.class, p.getBoundingBox().inflate(LEVANTA_A), c -> c.estado() == Esbirro.CAIDO)) {
            Vec3 v = c.position().subtract(p.position()).multiply(1, 0, 1), hacia = p.getViewVector(1).multiply(1, 0, 1);
            if (c.distanceToSqr(p) < LEVANTA_A * LEVANTA_A && (v.lengthSqr() < 1.5 || v.normalize().dot(hacia.normalize()) > .5)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft m = Minecraft.getInstance();
        if (ataca >= 0) {
            if (!m.options.keyAttack.isDown() || !libre(m.player) || !Maestro.desarmado(m.player.getMainHandItem())) ataca = -1;
            else if (++ataca % Maestro.CADA == 0) {
                m.player.swing(InteractionHand.MAIN_HAND);
                RedMaestro.pide(Accion.ATACA);
            }
        }
        if (!m.options.keyUse.isDown() || !libre(m.player)) usa = levanta = false;
        // Mientras se mantiene, un aviso cada cuarto de segundo: el servidor cuenta el tiempo de verdad.
        else if (levanta && pulso++ % 5 == 0) RedMaestro.pide(Accion.LEVANTA);
    }

    /**
     * La cruceta derecha. Mirando a un animal devuelve falso y sigue siendo la de hablarle; si no, abre la rueda.
     */
    public static boolean rueda() {
        Minecraft m = Minecraft.getInstance();
        if (m.player == null || !VistaMaestro.es() || m.player.isSpectator()) return false;
        Entity q = StoryClient.lookedAt(m.player, 6);
        if (q instanceof Animal) return false;
        com.codecinis.client.mas.Hongos.rueda();
        return true;
    }
}
