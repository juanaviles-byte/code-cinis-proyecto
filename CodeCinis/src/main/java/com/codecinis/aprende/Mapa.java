package com.codecinis.aprende;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.util.*;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/** Lo comun de los dos lugares: una isla en el mar, con su relieve, y las piezas que se repiten. La altura cero es donde se pisa. */
abstract class Mapa {
    static final int SIN_AVISAR = 2 | 16;
    final ServerLevel l; final BlockPos o; final RandomSource r = RandomSource.create(20261231L);
    Mapa(ServerLevel l, BlockPos o) { this.l = l; this.o = o; }

    void p(int x, int y, int z, BlockState s) { l.setBlock(o.offset(x, y, z), s, SIN_AVISAR); }
    void p(int x, int y, int z, Block b) { p(x, y, z, b.defaultBlockState()); }
    BlockState hay(int x, int y, int z) { return l.getBlockState(o.offset(x, y, z)); }
    Block uno(Block... b) { return b[r.nextInt(b.length)]; }

    // ------------------------------------------------------------------ relieve

    private static double punto(int x, int z) { long h = x * 341873128712L + z * 132897987541L + 77; h = (h ^ h >>> 13) * 1274126177L; return (h >>> 16 & 0xFFFF) / 65535.0; }
    /** Ruido suave, de 0 a 1. */
    static double ruido(double x, double z, double tam) { x /= tam; z /= tam; int a = Mth.floor(x), c = Mth.floor(z); double u = suave(x - a), v = suave(z - c); return Mth.lerp(v, Mth.lerp(u, punto(a, c), punto(a + 1, c)), Mth.lerp(u, punto(a, c + 1), punto(a + 1, c + 1))); }
    static double suave(double t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    /** Levanta una columna desde el fondo hasta esa altura. */
    void columna(int x, int z, int alto, BlockState arriba, BlockState bajo, Block hondo) { for (int y = -12; y < alto; y++) p(x, y, z, y >= alto - 3 ? bajo : hondo.defaultBlockState()); p(x, alto, z, arriba); }

    // ------------------------------------------------------------------ piezas

    void planta(ResourceKey<ConfiguredFeature<?, ?>> k, int x, int y, int z) { var f = l.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(k); if (f != null) f.place(l, l.getChunkSource().getGenerator(), r, o.offset(x, y, z)); }
    /** Una casa de las aldeas, con su esquina en ese lugar. Falso si no esta. */
    boolean casa(String cual, int x, int y, int z, Rotation gira) {
        var t = l.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("codecinis", "aldea/" + cual)).orElse(null); if (t == null) return false;
        StructurePlaceSettings s = new StructurePlaceSettings().setRotation(gira).setIgnoreEntities(true).addProcessor(JigsawReplacementProcessor.INSTANCE).addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
        BlockPos b = o.offset(x, y, z); t.placeInWorld(l, b, b, s, r, 2); return true;
    }
    Vec3i mide(String cual) { return l.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("codecinis", "aldea/" + cual)).map(StructureTemplate::getSize).orElse(Vec3i.ZERO); }
    void letrero(int x, int y, int z, BlockState s, DyeColor c, String... w) {
        p(x, y, z, s); if (!(l.getBlockEntity(o.offset(x, y, z)) instanceof SignBlockEntity g)) return; for (boolean cara : new boolean[] {true, false}) { SignText t = new SignText().setHasGlowingText(true).setColor(c); for (int i = 0; i < w.length && i < 4; i++) t = t.setMessage(i, net.minecraft.network.chat.Component.translatable(w[i])); g.setText(t, cara); } g.setWaxed(true); g.setChanged();
    }
    /** La lampara de una estacion: apagada es de alma; hecha, de fuego. */
    static BlockState lampara(boolean hecha, boolean cuelga) { return (hecha ? Blocks.LANTERN : Blocks.SOUL_LANTERN).defaultBlockState().setValue(LanternBlock.HANGING, cuelga); }

    /** Saca lo que quedo vivo de una practica: materia y fuego. */
    static void barre(ServerLevel l, BlockPos c, int radio) { for (BlockPos b : BlockPos.betweenClosed(c.offset(-radio, -1, -radio), c.offset(radio, 8, radio))) { BlockState s = l.getBlockState(b); if (s.getBlock() instanceof com.codecinis.mas.Materia || s.getBlock() instanceof BaseFireBlock) l.setBlock(b, Blocks.AIR.defaultBlockState(), 3); } }

    abstract void arma();
}
