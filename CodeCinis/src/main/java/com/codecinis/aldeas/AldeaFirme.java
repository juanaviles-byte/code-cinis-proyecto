package com.codecinis.aldeas;

import com.codecinis.CodeCinis;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * Una aldea que mira dónde pisa. Antes de nacer mide el terreno: si es muy empinado o hay agua, no nace ahí y el juego prueba con
 * otra. Después de nacer, lo que quedó en el aire recibe cimientos hasta el suelo.
 */
public final class AldeaFirme extends Structure {
    private static final DeferredRegister<StructureType<?>> TIPOS = DeferredRegister.create(Registries.STRUCTURE_TYPE, CodeCinis.ID);
    public static final Codec<AldeaFirme> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i), StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(a -> a.pool), Codec.intRange(0, 7).fieldOf("size").forGetter(a -> a.size), HeightProvider.CODEC.fieldOf("start_height").forGetter(a -> a.alto),
            Codec.BOOL.optionalFieldOf("sobre_el_suelo", true).forGetter(a -> a.suelo), Codec.intRange(0, 64).fieldOf("radio").forGetter(a -> a.radio), Codec.intRange(0, 64).fieldOf("desnivel").forGetter(a -> a.desnivel), Codec.BOOL.optionalFieldOf("agua", false).forGetter(a -> a.agua), Codec.intRange(0, 64).fieldOf("cimientos").forGetter(a -> a.cimientos),
            Codec.STRING.listOf().optionalFieldOf("planos", List.of()).forGetter(a -> a.planos), Codec.BOOL.optionalFieldOf("respaldo", false).forGetter(a -> a.respaldo), Codec.STRING.optionalFieldOf("cerca_de", "").forGetter(a -> a.cerca)).apply(i, AldeaFirme::new));
    private static final RegistryObject<StructureType<AldeaFirme>> TIPO = TIPOS.register("aldea_firme", () -> () -> CODEC);

    private final Holder<StructureTemplatePool> pool; private final int size, radio, desnivel, cimientos; private final HeightProvider alto; private final boolean suelo, agua;
    /** Los planos entre los que se elige. Con {@code respaldo}, si el terreno no da para ninguno sale la aldea de Minecraft de siempre. */ private final List<String> planos; private final boolean respaldo; private final String cerca;

    private AldeaFirme(StructureSettings s, Holder<StructureTemplatePool> pool, int size, HeightProvider alto, boolean suelo, int radio, int desnivel, boolean agua, int cimientos, List<String> planos, boolean respaldo, String cerca) { super(s); this.planos = planos; this.respaldo = respaldo; this.cerca = cerca; this.pool = pool; this.size = size; this.alto = alto; this.suelo = suelo; this.radio = radio; this.desnivel = desnivel; this.agua = agua; this.cimientos = cimientos; }
    public static void conecta(IEventBus bus) { TIPOS.register(bus); }
    @Override public StructureType<?> type() { return TIPO.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (!planos.isEmpty()) { Optional<GenerationStub> t = com.codecinis.aldeas.obra.Traza.hace(c, planos, cerca); if (t.isPresent() || !respaldo) return t; }
        ChunkPos k = c.chunkPos(); if (radio > 0 && !firme(c, k.getMiddleBlockX(), k.getMiddleBlockZ())) return Optional.empty();
        BlockPos b = new BlockPos(k.getMinBlockX(), alto.sample(c.random(), new WorldGenerationContext(c.chunkGenerator(), c.heightAccessor())), k.getMinBlockZ());
        return JigsawPlacement.addPieces(c, pool, Optional.empty(), size, b, respaldo, suelo ? Optional.of(Heightmap.Types.WORLD_SURFACE_WG) : Optional.empty(), 100);
    }
    /** Nueve puntos: el centro, los lados y las esquinas. */
    private boolean firme(GenerationContext c, int x, int z) {
        int menos = Integer.MAX_VALUE, mas = Integer.MIN_VALUE; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            int X = x + i * radio, Z = z + j * radio, h = c.chunkGenerator().getFirstOccupiedHeight(X, Z, Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState()); menos = Math.min(menos, h); mas = Math.max(mas, h); if (mas - menos > desnivel) return false;
            if (!agua && c.chunkGenerator().getFirstOccupiedHeight(X, Z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState()) < h) return false;
        } return true;
    }

    @Override public void afterPlace(WorldGenLevel l, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox caja, ChunkPos k, PiecesContainer piezas) {
        if (cimientos == 0) return; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (StructurePiece p : piezas.pieces()) {
            if (!(p instanceof PoolElementStructurePiece t) || !planos.isEmpty() && !com.codecinis.aldeas.obra.Suelo.pilotes(t)) continue;
            BoundingBox b = p.getBoundingBox(); if (!b.intersects(caja)) continue;
            for (int x = Math.max(b.minX(), caja.minX()); x <= Math.min(b.maxX(), caja.maxX()); x++) for (int z = Math.max(b.minZ(), caja.minZ()); z <= Math.min(b.maxZ(), caja.maxZ()); z++) {
                BlockState s = l.getBlockState(q.set(x, b.minY(), z)); if (planos.isEmpty() ? !apoya(s) : !s.is(BlockTags.LOGS) || !s.hasProperty(RotatedPillarBlock.AXIS) || s.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y) continue; int hondo = 0; while (hondo < cimientos && blando(l.getBlockState(q.set(x, b.minY() - 1 - hondo, z)))) hondo++;
                // Si ni así toca el suelo es una plataforma: esa la sostiene su árbol o su roca.
                if (hondo == 0 || hondo >= cimientos) continue; for (int y = 1; y <= hondo; y++) l.setBlock(q.set(x, b.minY() - y, z), de(s, r), 2);
            }
        }
    }
    private static boolean apoya(BlockState s) { return s.canOcclude() && !s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.getBlock() instanceof DirtPathBlock || s.getBlock() instanceof FarmBlock; }
    private static boolean blando(BlockState s) { return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS); }
    private static BlockState de(BlockState s, RandomSource r) { return s.is(BlockTags.LOGS) ? s : s.is(BlockTags.DIRT) || s.getBlock() instanceof DirtPathBlock || s.getBlock() instanceof FarmBlock ? Blocks.DIRT.defaultBlockState() : (r.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState(); }
}
