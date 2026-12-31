package com.codecinis.monstruos;

import com.codecinis.core.monstruos.Cosa;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Una mirada alrededor de un monstruo: qué hay y dónde. Se hace cada tres segundos y solo cerca de un jugador. No carga mundo. */
final class Mirada {
    /** Un bit por {@link Cosa}. */
    int hay;
    private final double[] x = new double[Cosa.CUANTAS], y = new double[Cosa.CUANTAS], z = new double[Cosa.CUANTAS], cerca = new double[Cosa.CUANTAS];
    private double ox, oy, oz;
    private static final Map<BlockState, Integer> QUE = new IdentityHashMap<>();
    private final BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();

    private void pon(Cosa c, double a, double b, double d) {
        int i = c.ordinal(); double k = (a - ox) * (a - ox) + (b - oy) * (b - oy) + (d - oz) * (d - oz); if ((hay >> i & 1) != 0 && k >= cerca[i]) return;
        hay |= 1 << i; cerca[i] = k; x[i] = a; y[i] = b; z[i] = d;
    }
    /** Algo que avisaron desde afuera: un ruido, uno que cayó. */
    void suma(Cosa c, Vec3 p) { pon(c, p.x, p.y, p.z); }

    /** Lo que ese bloque es para ellos; −1 nada. */
    private static int que(BlockState s) {
        return QUE.computeIfAbsent(s, b -> {
            Block t = b.getBlock(); Cosa c = null;
            if (t instanceof DoorBlock || t instanceof FenceGateBlock || t instanceof TrapDoorBlock) c = Cosa.PUERTA;
            else if (b.is(BlockTags.FIRE) || b.is(BlockTags.CAMPFIRES) && b.getValue(CampfireBlock.LIT) || b.getFluidState().is(FluidTags.LAVA)) c = Cosa.FUEGO;
            else if (t instanceof WebBlock) c = Cosa.TELA; else if (t instanceof BedBlock) c = Cosa.CAMA; else if (t instanceof AbstractChestBlock<?> || t instanceof BarrelBlock) c = Cosa.COFRE;
            else if (t instanceof CropBlock || t instanceof StemBlock) c = Cosa.CULTIVO; else if (b.is(BlockTags.FLOWERS)) c = Cosa.FLOR; else if (b.is(BlockTags.LOGS)) c = Cosa.TRONCO;
            else if (b.getLightEmission() >= 10) c = Cosa.LUZ; else if (b.getFluidState().is(Fluids.WATER)) c = Cosa.AGUA;
            return c == null ? -1 : c.ordinal();
        });
    }

    void mira(ServerLevel m, Mob e) {
        hay = 1; BlockPos p = e.blockPosition(); ox = e.getX(); oy = e.getY(); oz = e.getZ();
        var trozo = m.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4); if (trozo == null) return;
        for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) {
            int bx = p.getX() + a, bz = p.getZ() + c; var t = trozo; if (bx >> 4 != t.getPos().x || bz >> 4 != t.getPos().z) { t = m.getChunkSource().getChunkNow(bx >> 4, bz >> 4); if (t == null) continue; }
            for (int b = -1; b <= 2; b++) { BlockState s = t.getBlockState(q.set(bx, p.getY() + b, bz)); if (s.isAir()) continue; int k = que(s); if (k >= 0) pon(Cosa.de(k), bx + .5, p.getY() + b + .4, bz + .5); }
        }
        boolean cielo = m.canSeeSky(p.above()); int alto = (int) Math.ceil(e.getBbHeight());
        for (int i = 0; i < 4; i++) { // pared al lado, borde al frente
            int a = i == 0 ? 1 : i == 1 ? -1 : 0, c = i == 2 ? 1 : i == 3 ? -1 : 0;
            if (!cielo && trozo(m, q.set(p.getX() + a, p.getY() + 1, p.getZ() + c)).isSolidRender(m, q)) pon(Cosa.PARED, ox + a, oy + 1.3, oz + c);
            boolean hueco = true; for (int b = 0; b >= -4 && hueco; b--) hueco = trozo(m, q.set(p.getX() + a * 2, p.getY() + b, p.getZ() + c * 2)).isAir(); if (hueco) pon(Cosa.ALTURA, ox + a * 2, oy - 1, oz + c * 2);
        }
        if (!trozo(m, q.set(p.getX(), p.getY() + alto, p.getZ())).isAir()) pon(Cosa.TECHO, ox, oy + alto + 1, oz);
        if (cielo) {
            if (m.isRaining()) { Biome.Precipitation l = m.getBiome(p).value().getPrecipitationAt(p); if (l == Biome.Precipitation.RAIN) pon(Cosa.LLUVIA, ox, oy + 6, oz); else if (l == Biome.Precipitation.SNOW) pon(Cosa.NIEVE, ox, oy + 6, oz); }
            long h = m.getDayTime() % 24000; if (h > 22600 || h < 600) pon(Cosa.SOL, ox + 20, oy + 6, oz);
        }
        for (Entity o : m.getEntities(e, e.getBoundingBox().inflate(7, 3, 7))) {
            if (o instanceof LivingEntity w && !w.isAlive()) continue; // el que está cayendo ya no es uno de los suyos: es el caído
            if (o instanceof ItemEntity) pon(Cosa.COSA, o.getX(), o.getY(), o.getZ());
            else if (o.getType() == e.getType()) pon(Cosa.IGUAL, o.getX(), o.getEyeY(), o.getZ());
            else if (o instanceof Enemy) pon(Cosa.OTRO, o.getX(), o.getEyeY(), o.getZ());
            else if (o instanceof Animal) pon(Cosa.ANIMAL, o.getX(), o.getEyeY(), o.getZ());
        }
        for (ServerPlayer j : m.players()) { // solo si de verdad lo está mirando
            double d = j.distanceToSqr(e); if (d > 256 || d < 1 || j.isSpectator()) continue; Vec3 v = j.getViewVector(1); double a = ox - j.getX(), b = e.getEyeY() - j.getEyeY(), c = oz - j.getZ(), n = Math.sqrt(a * a + b * b + c * c);
            if ((v.x * a + v.y * b + v.z * c) / n > .97) pon(Cosa.JUGADOR, j.getX(), j.getEyeY(), j.getZ());
        }
    }
    private static BlockState trozo(ServerLevel m, BlockPos p) { var t = m.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4); return t == null ? Blocks.STONE.defaultBlockState() : t.getBlockState(p); }

    /** Hacia dónde queda, en 32 partes de la vuelta. */
    int rumbo(int c, Mob e) { double a = c == 0 ? 0 : x[c] - ox, b = c == 0 ? 0 : z[c] - oz; float g = a * a + b * b < .04 ? e.yBodyRot : (float) (Math.atan2(b, a) * 180 / Math.PI) - 90; return Math.floorMod(Math.round(g / 11.25F), 32); }
    /** 0 al suelo, 1 a su altura, 2 arriba, 3 muy arriba. */
    int altura(int c, Mob e) { if (c == 0) return 1; double d = y[c] - e.getEyeY(); return d < -1 ? 0 : d < .9 ? 1 : d < 3 ? 2 : 3; }
}
