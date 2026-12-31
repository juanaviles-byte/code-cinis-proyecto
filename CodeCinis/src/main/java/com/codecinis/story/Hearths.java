package com.codecinis.story;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;

/**
 * La fogata de cada jugador, sabida por hechos y no buscando bloques: la última que puso, que tocó (para encenderla o para
 * cocinar) o junto a la que el libro recuperó Brasa. Quien pregunte si el jugador tiene fuego cerca mira un solo bloque,
 * el de esa fogata. No se guarda: al volver a entrar, se sabe de nuevo con el primer hecho.
 */
public final class Hearths {
    private static final Map<UUID, GlobalPos> KNOWN = new HashMap<>();

    private Hearths() {
    }

    /** Ese jugador puso, tocó o tuvo al lado esa fogata. */
    public static void seen(Player player, BlockPos pos) {
        if (!player.level().isClientSide) {
            KNOWN.put(player.getUUID(), GlobalPos.of(player.level().dimension(), pos.immutable()));
        }
    }

    /** Verdadero si la fogata que se le conoce sigue encendida y está a esa distancia de él. Mira un solo bloque. */
    public static boolean near(Player player, double range) {
        GlobalPos fire = KNOWN.get(player.getUUID());
        Level level = player.level();
        if (fire == null || fire.dimension() != level.dimension() || !close(fire.pos(), player.getX(), player.getY(), player.getZ(), range)) {
            return false;
        }
        return level.isLoaded(fire.pos()) && CampfireBlock.isLitCampfire(level.getBlockState(fire.pos()));
    }

    /** La fogata está a esa distancia de ese punto, medida desde el centro del bloque. */
    static boolean close(BlockPos fire, double x, double y, double z, double range) {
        double dx = fire.getX() + 0.5 - x;
        double dy = fire.getY() + 0.5 - y;
        double dz = fire.getZ() + 0.5 - z;
        return dx * dx + dy * dy + dz * dz <= range * range;
    }

    public static void forget(UUID player) {
        KNOWN.remove(player);
    }
}
