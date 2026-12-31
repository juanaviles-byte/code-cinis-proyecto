package com.codecinis.lugares;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.Tags;

/** Que es del mundo y que puso alguien. Con cualquier duda, es de alguien. */
final class Suelo {
    private Suelo() { }
    /** Piedra, tierra, arena y minerales. */
    static boolean terreno(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(Tags.Blocks.ORES) || s.is(Tags.Blocks.GRAVEL) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.CLAY) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.PACKED_ICE) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.OBSIDIAN); }
    static boolean planta(BlockState s) { return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.getBlock() instanceof BushBlock || s.is(Blocks.SNOW) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.BEE_NEST) || s.is(BlockTags.CAVE_VINES) || s.is(Blocks.GLOW_LICHEN) || s.is(Blocks.PUMPKIN) || s.is(Blocks.HANGING_ROOTS) || s.is(Blocks.BAMBOO) || s.is(Blocks.LILY_PAD) || s.is(BlockTags.CORALS); }
    static boolean natural(BlockState s) { return terreno(s) || planta(s) || s.is(Blocks.BEDROCK) || s.is(Blocks.COBWEB) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.SCULK); }
    /** Nada de nadie en ese porte alrededor. */
    static boolean deNadie(ServerLevel l, BlockPos b, int r, int alto) { for (BlockPos q : BlockPos.betweenClosed(b.offset(-r, -alto, -r), b.offset(r, alto, r))) { if (!com.codecinis.mas.Cargado.esta(l, q)) return false; if (!natural(l.getBlockState(q))) return false; } return true; }
    static int alto(Level l, int x, int z) { int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1; BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, y, z); while (y > l.getMinBuildHeight() && (planta(l.getBlockState(m)) && l.getFluidState(m).isEmpty())) m.setY(--y); return y; }

    private static final TagKey<net.minecraft.world.level.biome.Biome> SECO = TagKey.create(Registries.BIOME, new ResourceLocation("forge", "is_desert"));
    /** Que escenario del duelo es este lugar. */
    static String es(ServerLevel l, BlockPos b) {
        var m = l.getBiome(b); if (l.isVillage(b)) return "aldea"; if (l.dimensionType().ultraWarm() || cerca(l, b)) return "lava"; if (l.dimensionType().hasSkyLight() && b.getY() < 50 && !l.canSeeSky(b)) return "cueva"; if (m.is(SECO) || m.is(BiomeTags.IS_BADLANDS)) return "desierto"; if (m.value().coldEnoughToSnow(b) || m.is(Tags.Biomes.IS_SNOWY)) return "nieve"; return l.dimensionType().hasSkyLight() ? "pradera" : "cueva";
    }
    private static boolean cerca(ServerLevel l, BlockPos b) { int n = 0; for (BlockPos q : BlockPos.betweenClosed(b.offset(-5, -3, -5), b.offset(5, 2, 5))) if (l.getFluidState(q).is(FluidTags.LAVA) && ++n >= 3) return true; return false; }
}
