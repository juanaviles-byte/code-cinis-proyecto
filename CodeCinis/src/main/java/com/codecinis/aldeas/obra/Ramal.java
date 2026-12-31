package com.codecinis.aldeas.obra;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** La galería que une el socavón con una galería de la mina de Minecraft que tiene cerca: va derecho, dobla una vez y sube o baja por escalones. */
public final class Ramal extends StructurePiece {
    private static final DeferredRegister<StructurePieceType> TIPOS = DeferredRegister.create(Registries.STRUCTURE_PIECE, CodeCinis.ID);
    private static final RegistryObject<StructurePieceType> TIPO = TIPOS.register("ramal_a_la_mina", () -> Ramal::new);
    static void conecta(IEventBus bus) { TIPOS.register(bus); }
    /** x, y del piso, z, y hacia dónde va (0 norte, 1 este, 2 sur, 3 oeste), por cada paso. */ private final int[] v;
    private Ramal(int[] v, BoundingBox b) { super(TIPO.get(), 0, b); this.v = v; }
    public Ramal(StructurePieceSerializationContext c, CompoundTag t) { super(TIPO.get(), t); v = t.getIntArray("pasos"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) { t.putIntArray("pasos", v); }
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    /** El camino desde la boca hasta la galería más cercana hacia ese lado. Nada si ninguna calza. */
    static Ramal hasta(int x, int y, int z, int dx, int dz, List<BoundingBox> mina, BoundingBox sala) {
        BlockPos m = null; int menos = 9999; for (BoundingBox b : mina) { BlockPos c = b.getCenter(); int X = c.getX() - x, Z = c.getZ() - z, d = Math.abs(X) + Math.abs(Z), alto = Math.abs(b.minY() - y); if (sala.isInside(new BlockPos(c.getX(), sala.minY() + 1, c.getZ())) || X * dx + Z * dz < 4 || d > 80 || alto > d - 6) continue; if (d + alto < menos) { menos = d + alto; m = new BlockPos(c.getX(), b.minY(), c.getZ()); } }
        if (m == null) return null; List<Integer> l = new ArrayList<>(); int X = x, Y = y, Z = z, i = 0; boolean porX = dx != 0;
        for (int tramo = 0; tramo < 2; tramo++, porX = !porX) while (porX ? X != m.getX() : Z != m.getZ()) { int d = porX ? (m.getX() > X ? 1 : 3) : m.getZ() > Z ? 2 : 0; X += DX[d]; Z += DZ[d]; if (++i > 3 && Y != m.getY()) Y += m.getY() > Y ? 1 : -1; l.add(X); l.add(Y); l.add(Z); l.add(d); }
        if (l.isEmpty() || Y != m.getY()) return null; int[] v = l.stream().mapToInt(Integer::intValue).toArray(); BoundingBox b = new BoundingBox(new BlockPos(v[0], v[1], v[2])); for (int k = 0; k < v.length; k += 4) b.encapsulate(new BlockPos(v[k], v[k + 1], v[k + 2])); return new Ramal(v, b.inflatedBy(4));
    }
    @Override public void postProcess(WorldGenLevel l, StructureManager sm, ChunkGenerator g, RandomSource r, BoundingBox c, ChunkPos ch, BlockPos o) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); int antes = v[1]; for (int i = 0; i < v.length; i += 4) {
            int x = v[i], y = v[i + 1], z = v[i + 2], d = v[i + 3], lx = DZ[d] != 0 ? 1 : 0, lz = 1 - lx, n = i / 4; boolean marco = n % 6 == 3; int sube = Integer.compare(y, antes);
            for (int a = -1; a <= 1; a++) { int X = x + a * lx, Z = z + a * lz; if (!c.isInside(new BlockPos(X, y, Z))) continue;
                for (int h = 1; h <= 3 + (sube == 0 ? 0 : 1); h++) l.setBlock(q.set(X, y + h - (sube > 0 ? 0 : 0), Z), Blocks.CAVE_AIR.defaultBlockState(), 2);
                BlockState s = l.getBlockState(q.set(X, y, Z)); if (!s.canOcclude() || !s.getFluidState().isEmpty()) l.setBlock(q, Blocks.OAK_PLANKS.defaultBlockState(), 2);
                if (sube > 0) l.setBlock(q.set(X, y, Z), Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue(d + 2 & 3)), 2); if (sube < 0) l.setBlock(q.set(X, y + 1, Z), Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue(d & 3)), 2);
                if (sube != 0) Suelo.pon(l, q.immutable(), l.getBlockState(q));
                if (marco && sube == 0) { l.setBlock(q.set(X, y + 3, Z), Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, lx == 1 ? Direction.Axis.X : Direction.Axis.Z), 2); if (a != 0) for (int h = 1; h < 3; h++) Suelo.pon(l, q.set(X, y + h, Z), Blocks.OAK_FENCE.defaultBlockState()); else if (n % 12 == 3) l.setBlock(q.set(X, y + 2, Z), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2); }
                else if (a == 0 && sube == 0 && n % 5 != 0) Suelo.pon(l, q.set(X, y + 1, Z), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, lx == 1 ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST));
            } antes = y;
        }
    }
}
