package com.codecinis.mas;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;

/**
 * Si un pedazo de mundo ya se puede leer sin esperar. {@code isLoaded} dice que si apenas el juego lo pide, aunque todavia no exista:
 * leerlo entonces detiene el servidor hasta que se termina de crear.
 */
public final class Cargado {
    private Cargado() { }
    public static boolean pedazo(LevelReader l, int x, int z) { return l instanceof ServerLevel s ? s.getChunkSource().getChunkNow(x, z) != null : l.hasChunk(x, z); }
    /** Hasta donde se puede mirar en linea recta sin pedir un pedazo que todavia no esta. */
    public static double hasta(LevelReader l, net.minecraft.world.phys.Vec3 de, net.minecraft.world.phys.Vec3 hacia, double max) { for (double d = 0; d < max; d += 4) if (!esta(l, BlockPos.containing(de.add(hacia.scale(d + 5))))) return d; return max; }
    public static boolean esta(LevelReader l, BlockPos b) { return pedazo(l, b.getX() >> 4, b.getZ() >> 4); }
    public static boolean esta(LevelReader l, BlockPos a, BlockPos b) { return esta(l, a.getX(), a.getZ(), b.getX(), b.getZ()); }
    public static boolean esta(LevelReader l, int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1) >> 4; x <= Math.max(x0, x1) >> 4; x++) for (int z = Math.min(z0, z1) >> 4; z <= Math.max(z0, z1) >> 4; z++) if (!pedazo(l, x, z)) return false; return true;
    }
}
