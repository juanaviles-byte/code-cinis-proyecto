package com.codecinis.ingeniero;

import com.codecinis.core.piel.Especial;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * El taladro sobre un bloque: rompe lo que rompe un pico de hierro, igual de rápido, y saca lo mismo que él. Es el picar
 * de siempre, con sus permisos y sus reglas; aquí solo se le dice al juego qué herramienta hay en el brazo.
 */
public final class Taladro {
    /** Quien integra pone aquí si ese jugador, visto desde el juego de quien mira, lleva el taladro. */
    public static Predicate<Player> enCliente = p -> false;

    private static final class Pico {
        static final ItemStack HIERRO = new ItemStack(Items.IRON_PICKAXE);
    }

    private Taladro() { }

    private static boolean lleva(Player p) {
        return Especial.CON_TALADRO && com.codecinis.manos.Manos.libre(p) && (p instanceof ServerPlayer s ? Ingeniero.conTaladro(s) : enCliente.test(p));
    }

    @SubscribeEvent
    public static void alPicarConTaladro(PlayerEvent.BreakSpeed ev) {
        // Se multiplica lo que había: bajo el agua o en el aire sigue costando lo mismo que a cualquiera.
        if (ev.getState().is(BlockTags.MINEABLE_WITH_PICKAXE) && lleva(ev.getEntity())) ev.setNewSpeed(ev.getNewSpeed() * Especial.RAPIDEZ);
    }

    @SubscribeEvent
    public static void alSacarConTaladro(PlayerEvent.HarvestCheck ev) {
        if (!ev.canHarvest() && Pico.HIERRO.isCorrectToolForDrops(ev.getTargetBlock()) && lleva(ev.getEntity())) ev.setCanHarvest(true);
    }
}
