package com.codecinis.maestro;

import com.codecinis.core.lugares.Zona;
import com.codecinis.core.terreno.Raices;
import com.codecinis.lugares.Lugares;
import com.codecinis.mas.Cargado;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La red en el suelo: que bloques estan unidos al Abuelo. Tierra, raices, madera y hongos la llevan; piedra, arena, agua y lo que
 * alguien construye la cortan. Crece con los dias. Tambien vale en los lugares a los que el Abuelo ya mando algo.
 */
public final class RedDelSuelo {
    private static final int NACE = 24, POR_DIA = 6, HASTA = 96;
    private static final Map<ResourceKey<Level>, Set<BlockPos>> SON = new HashMap<>();
    private RedDelSuelo() { }
    static void esta(ServerLevel l, BlockPos b) { SON.computeIfAbsent(l.dimension(), k -> new HashSet<>()).add(b.immutable()); }
    static void falta(ServerLevel l, BlockPos b) { Set<BlockPos> s = SON.get(l.dimension()); if (s != null) s.remove(b); }
    public static void olvida() { SON.clear(); }

    public static boolean lleva(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.LOGS) || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(BlockTags.WART_BLOCKS) || s.is(BlockTags.NYLIUM) || s.is(Blocks.SHROOMLIGHT); }
    public static int alcance(ServerLevel l, AbueloEntidad a) { return Math.min(HASTA, NACE + POR_DIA * Math.max(0, Lugares.dia(l.getServer()) - a.nacio())); }

    /** @param orilla los bloques que rodean la herida */
    public static boolean une(ServerLevel l, Collection<BlockPos> orilla) {
        List<int[]> desde = new ArrayList<>(); BlockPos uno = null; for (BlockPos b : orilla) if (Cargado.esta(l, b) && lleva(l.getBlockState(b))) { desde.add(new int[] {b.getX(), b.getY(), b.getZ()}); uno = b; } if (uno == null) return false;
        Zona z = Lugares.de(l.getServer()).mira(Lugares.clave(l, uno)); if (z != null && z.ajena && z.medio && Math.hypot(uno.getX() - z.x, uno.getZ() - z.z) < 48) return true;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (BlockPos c : List.copyOf(SON.getOrDefault(l.dimension(), Set.of()))) if (l.getBlockEntity(c) instanceof AbueloEntidad a && Raices.llega(desde, c.getX(), c.getY(), c.getZ(), alcance(l, a), (x, y, k) -> { m.set(x, y, k); return Cargado.esta(l, m) && lleva(l.getBlockState(m)); })) return true;
        return false;
    }
}
