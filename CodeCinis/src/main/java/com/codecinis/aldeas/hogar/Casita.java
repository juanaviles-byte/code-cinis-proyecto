package com.codecinis.aldeas.hogar;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Una construccion de verdad, ya girada y en su lugar. {@code cajas}: sus cuartos, contados desde {@code min}. */
record Casita(ResourceLocation plantilla, Datos.Plano plano, BlockPos lugar, Rotation giro, BlockPos min, BoundingBox bb, List<int[]> cajas, int[] caja, long aldea, String tipo, boolean busca) {
    /** Nulo si no tiene por donde. {@code busca}: sus cuartos no estan anotados o caen afuera, y hay que encontrarlos mirando. */
    static Casita de(PoolElementStructurePiece p, Datos.Plano d, ResourceLocation id, long aldea, String tipo) {
        BoundingBox b = p.getBoundingBox(); if (b.getXSpan() > 250 || b.getYSpan() > 250 || b.getZSpan() > 250) return null; BlockPos min = new BlockPos(b.minX(), b.minY(), b.minZ()), lugar = p.getPosition(); List<int[]> cs = new ArrayList<>(); int[] t = {999, 999, 999, -999, -999, -999};
        for (int[] v : d.cajas()) { BlockPos x = StructureTemplate.transform(new BlockPos(v[0], v[1], v[2]), Mirror.NONE, p.getRotation(), BlockPos.ZERO).offset(lugar).subtract(min), y = StructureTemplate.transform(new BlockPos(v[3], v[4], v[5]), Mirror.NONE, p.getRotation(), BlockPos.ZERO).offset(lugar).subtract(min); int[] n = {Math.min(x.getX(), y.getX()), Math.min(x.getY(), y.getY()), Math.min(x.getZ(), y.getZ()), Math.max(x.getX(), y.getX()), Math.max(x.getY(), y.getY()), Math.max(x.getZ(), y.getZ())}; cs.add(n); for (int i = 0; i < 3; i++) { t[i] = Math.min(t[i], n[i]); t[i + 3] = Math.max(t[i + 3], n[i + 3]); } }
        boolean mal = cs.isEmpty() || t[0] < 0 || t[1] < 0 || t[2] < 0 || t[3] >= b.getXSpan() || t[4] >= b.getYSpan() + 1 || t[5] >= b.getZSpan(); if (mal) { cs.clear(); t = new int[]{1, 1, 1, b.getXSpan() - 2, b.getYSpan() - 2, b.getZSpan() - 2}; if (t[3] < 3 || t[4] < 3 || t[5] < 3 || t[3] * t[4] * t[5] > 12000) return null; }
        return new Casita(id, d, lugar, p.getRotation(), min, b, cs, t, aldea, tipo, mal);
    }
    private boolean en(BlockPos p, int mas) { int x = p.getX() - min.getX(), y = p.getY() - min.getY(), z = p.getZ() - min.getZ(); for (int[] v : cajas) if (x >= v[0] - mas && y >= v[1] - mas && z >= v[2] - mas && x <= v[3] + mas && y <= v[4] + mas && z <= v[5] + mas) return true; return false; }
    boolean adentro(BlockPos p) { return en(p, 0); } boolean cerca(BlockPos p) { return busca ? bb.isInside(p) : en(p, 1); }
    long clave() { return min.asLong(); } BlockPos medio() { return new BlockPos((bb.minX() + bb.maxX()) / 2, (bb.minY() + bb.maxY()) / 2, (bb.minZ() + bb.maxZ()) / 2); }
}
