package com.codecinis.aldeas.obra;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * El suelo de una aldea entera: calles, plazas, terrazas, canales y los bordes que se funden con el cerro. Trabaja por columnas y
 * solo dentro del trozo de mundo que se está haciendo. Primero pone la tierra (con una piedra de paso, para que no crezcan
 * árboles en medio de la calle) y al final, cuando el bosque ya creció, pone el pasto, las plantas y los faroles.
 */
public final class Suelo extends StructurePiece {
    private static final DeferredRegister<StructurePieceType> TIPOS = DeferredRegister.create(Registries.STRUCTURE_PIECE, CodeCinis.ID);
    private static final RegistryObject<StructurePieceType> TIPO = TIPOS.register("suelo_de_aldea", () -> Suelo::new);
    public static void conecta(IEventBus bus) { TIPOS.register(bus); }
    /** Lo que se pone mientras crece el bosque: nada echa raíz ahí. */ private static final BlockState PASO = Blocks.SMOOTH_STONE.defaultBlockState();
    static final int PASO_RED = 12;

    final Plano p; final int cx, cz, giro; final long semilla; final int[] alto; /** El relieve a grandes rasgos, un punto cada ocho bloques. */ final int rx, rz, rw; final int[] red; /** Cajas que hay que secar antes de construir: un farol puesto donde había agua queda mojado y gotea. */ int[] seca = {};

    Suelo(Plano p, int cx, int cz, int giro, long semilla, int[] alto, int rx, int rz, int rw, int[] red) { super(TIPO.get(), 0, caja(p, cx, cz, giro, alto)); this.p = p; this.cx = cx; this.cz = cz; this.giro = giro; this.semilla = semilla; this.alto = alto; this.rx = rx; this.rz = rz; this.rw = rw; this.red = red; }
    public Suelo(StructurePieceSerializationContext c, CompoundTag t) { super(TIPO.get(), t); p = Plano.de(t.getString("plano")); cx = t.getInt("cx"); cz = t.getInt("cz"); giro = t.getInt("giro"); semilla = t.getLong("semilla"); alto = t.getIntArray("alto"); rx = t.getInt("rx"); rz = t.getInt("rz"); rw = t.getInt("rw"); red = t.getIntArray("red"); seca = t.getIntArray("seca"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) { t.putString("plano", p.id); t.putInt("cx", cx); t.putInt("cz", cz); t.putInt("giro", giro); t.putLong("semilla", semilla); t.putIntArray("alto", alto); t.putInt("rx", rx); t.putInt("rz", rz); t.putInt("rw", rw); t.putIntArray("red", red); t.putIntArray("seca", seca); }
    private static BoundingBox caja(Plano p, int cx, int cz, int giro, int[] alto) { int a = p.W / 2 + p.margen, b = p.D / 2 + p.margen, m = 999, M = -999; for (int h : alto) { m = Math.min(m, h); M = Math.max(M, h); } if ((giro & 1) == 1) { int t = a; a = b; b = t; } return new BoundingBox(cx - a, m - 20, cz - b, cx + a, M + 30, cz + b); }
    public String tipo() { return p.tipo; }

    // ------------------------------------------------------------------ del plano al mundo

    static int mx(int g, int a, int b) { return switch (g & 3) { case 0 -> a; case 1 -> -b; case 2 -> -a; default -> b; }; }
    static int mz(int g, int a, int b) { return switch (g & 3) { case 0 -> b; case 1 -> a; case 2 -> -b; default -> -a; }; }
    int X(int x, int z) { return cx + mx(giro, x - p.W / 2, z - p.D / 2); } int Z(int x, int z) { return cz + mz(giro, x - p.W / 2, z - p.D / 2); }
    int px(int X, int Z) { return mx(4 - giro, X - cx, Z - cz) + p.W / 2; } int pz(int X, int Z) { return mz(4 - giro, X - cx, Z - cz) + p.D / 2; }
    static final Rotation[] ROT = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};
    float relieve(int X, int Z) { float a = Mth.clamp((X - rx) / (float) PASO_RED, 0, rw - 1.001F), b = Mth.clamp((Z - rz) / (float) PASO_RED, 0, red.length / rw - 1.001F); int i = (int) a, j = (int) b; a -= i; b -= j; return Mth.lerp(b, Mth.lerp(a, red[j * rw + i], red[j * rw + i + 1]), Mth.lerp(a, red[(j + 1) * rw + i], red[(j + 1) * rw + i + 1])); }

    // ------------------------------------------------------------------ a qué altura queda cada cosa

    /** Alturas en medios bloques: 2h es un bloque entero con el tope en h; 2h+1 lleva media losa encima. */
    private static final class Mapa { int w, d; int[] h2; float[] lejos; int[] de; byte[] que; float[] base; }
    private volatile Mapa mapa;
    private static final byte NADA = 0, LIBRE = 1, PISO = 2, AGUA = 3, PUENTE = 4, CERCO = 5;
    private int[] nodos() {
        int n = p.nodos; int[] h = new int[n], lo = new int[n], hi = new int[n]; boolean[] esc = new boolean[n]; Arrays.fill(lo, -9999); Arrays.fill(hi, 9999); double[] s = new double[n]; int[] c = new int[n];
        for (int z = 0; z < p.D; z++) for (int x = 0; x < p.W; x++) { int i = z * p.W + x, k = p.nodo[i]; if (k < p.zonas) continue; s[k] += relieve(X(x, z), Z(x, z)); c[k]++; Plano.Letra l = p.letra(i); if (l != null && l.escala != null) esc[k] = true; }
        for (int i = 0; i < p.zonas; i++) h[i] = lo[i] = hi[i] = 2 * alto[i];
        for (boolean otra = true; otra; ) { otra = false; for (int e = 0; e < p.ea.length; e++) { int a = p.ea[e], b = p.eb[e], k = p.ek[e]; for (int q = 0; q < 2; q++, a ^= b, b ^= a, a ^= b) if (b >= p.zonas) { if (lo[a] - k > lo[b]) { lo[b] = lo[a] - k; otra = true; } if (hi[a] + k < hi[b]) { hi[b] = hi[a] + k; otra = true; } } } }
        for (int i = p.zonas; i < n; i++) { int v = c[i] == 0 ? 0 : (int) Math.round(2 * s[i] / c[i]); h[i] = esc[i] ? 2 * Math.floorDiv(lo[i] + hi[i], 4) : Math.max(Math.min(lo[i], hi[i]), Math.min(Math.max(lo[i], hi[i]), v)); }
        for (boolean otra = true; otra; ) { otra = false; for (int e = 0; e < p.ea.length; e++) { int a = p.ea[e], b = p.eb[e], k = p.ek[e]; for (int q = 0; q < 2; q++, a ^= b, b ^= a, a ^= b) if (b >= p.zonas && h[b] > h[a] + k && h[a] + k >= lo[b]) { h[b] = h[a] + k; otra = true; } } }
        return h;
    }
    /** Cuánto puede separarse el suelo libre de lo construido, según la distancia. */
    private static float suelta(float d) { return d <= 1.5F ? .4F : d <= 4 ? .4F + (d - 1.5F) * .45F : 1.5F + (d - 4) * .85F; }
    private Mapa mapa() {
        Mapa m = mapa; if (m != null) return m; synchronized (this) { if (mapa != null) return mapa; m = new Mapa(); int M = p.margen; m.w = p.W + 2 * M; m.d = p.D + 2 * M; int N = m.w * m.d; m.h2 = new int[N]; m.lejos = new float[N]; m.de = new int[N]; m.que = new byte[N]; m.base = new float[N]; int[] h = nodos(); Arrays.fill(m.lejos, 999);
            for (int z = 0; z < p.D; z++) for (int x = 0; x < p.W; x++) { int i = z * p.W + x, k = (z + M) * m.w + x + M; Plano.Letra l = p.letra(i); if (l == null || l.es("nada")) continue; m.que[k] = l.es("libre") ? LIBRE : l.es("agua") ? AGUA : l.es("puente") ? PUENTE : PISO; if (m.que[k] == LIBRE) continue; m.lejos[k] = 0; m.de[k] = k; m.h2[k] = p.nodo[i] >= 0 ? h[p.nodo[i]] : 2 * alto[0]; }
            // Lo construido manda sobre lo de al lado; más lejos, manda el cerro.
            for (int v = 0; v < 2; v++) { for (int k = 0; k < N; k++) { int x = k % m.w; if (x > 0) toma(m, k, k - 1, 1); if (k >= m.w) { toma(m, k, k - m.w, 1); if (x > 0) toma(m, k, k - m.w - 1, 1.41F); if (x < m.w - 1) toma(m, k, k - m.w + 1, 1.41F); } } for (int k = N - 1; k >= 0; k--) { int x = k % m.w; if (x < m.w - 1) toma(m, k, k + 1, 1); if (k < N - m.w) { toma(m, k, k + m.w, 1); if (x < m.w - 1) toma(m, k, k + m.w + 1, 1.41F); if (x > 0) toma(m, k, k + m.w - 1, 1.41F); } } }
            for (int k = 0; k < N; k++) if (m.que[k] <= LIBRE) { int x = k % m.w - M, z = k / m.w - M; m.base[k] = relieve(X(x, z), Z(x, z)); m.h2[k] = 2 * libre(m, k, m.base[k]); }
            // Donde se puede caer de tres o más, un murete con baranda.
            int[] v8 = {1, -1, m.w, -m.w, m.w + 1, m.w - 1, 1 - m.w, -1 - m.w}; List<int[]> cerca = new ArrayList<>(); for (int k = m.w + 1; k < N - m.w - 1; k++) if (m.que[k] <= LIBRE) { int mas = -9999; for (int o : v8) if (m.que[k + o] == PISO || m.que[k + o] == PUENTE) mas = Math.max(mas, m.h2[k + o]); if (mas - m.h2[k] >= 5) cerca.add(new int[]{k, mas & ~1}); } for (int[] q : cerca) { m.que[q[0]] = CERCO; m.h2[q[0]] = q[1]; }
            return mapa = m; }
    }
    /** El tope del suelo en ese punto del plano, ya con las calles resueltas. */ int pisa(int x, int z) { Mapa m = mapa(); return Math.floorDiv(m.h2[(z + p.margen) * m.w + x + p.margen], 2); }
    private static void toma(Mapa m, int k, int o, float c) { if (m.lejos[o] + c < m.lejos[k]) { m.lejos[k] = m.lejos[o] + c; m.de[k] = m.de[o]; } }
    private int libre(Mapa m, int k, float natural) {
        float r = natural; if (m.lejos[k] < 900) { float s = suelta(m.lejos[k]), h = Math.floorDiv(m.h2[m.de[k]], 2); r = Mth.clamp(natural, h - s, h + s); } int x = k % m.w - p.margen, z = k / m.w - p.margen; if (p.cerro != null && x >= 0 && z >= 0 && x < p.W && z < p.D) { int c = p.cerro[z * p.W + x]; if (c != 0) r = Math.max(r, alto[0] + c); } return Math.round(r);
    }
    /** Manchas en el suelo: ruido suave con el borde deshecho. Parejo entre 0 y 1. */
    private float mancha(int x, int z, float c) { float n = 0; for (int o = 0; o < 2; o++, c *= .4F) { float a = x / c, b = z / c; int i = Mth.floor(a), j = Mth.floor(b); a -= i; b -= j; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); n += (o == 0 ? .72F : .28F) * Mth.lerp(b, Mth.lerp(a, punto(i, j, o), punto(i + 1, j, o)), Mth.lerp(a, punto(i, j + 1, o), punto(i + 1, j + 1, o))); } n += (punto(x, z, 9) - .5F) * .10F; return Mth.clamp((n - .5F) * 1.75F + .5F, 0, .9999F); }
    private float punto(int i, int j, int o) { long h = Mth.getSeed(i, o * 31 + 7, j) ^ semilla; h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL; h = (h ^ h >>> 33) * 0xc4ceb9fe1a85ec53L; return (h >>> 40) / (float) (1 << 24); }
    /** El bloque de arriba de cada punto: el mismo la primera vez y en el remate. */
    private BlockState piel(Plano.Letra l, int x, int z) { return l.lleno == null ? Blocks.GRASS_BLOCK.defaultBlockState() : l.lleno.de(mancha(x, z, l.es("libre") ? 9 : 5)); }
    private RandomSource azar(int x, int z, int q) { return new LegacyRandomSource(Mth.getSeed(x, q, z) ^ semilla); }

    // ------------------------------------------------------------------ la tierra

    /** Bajo la tarima no puede asomar una loma: el suelo se rebaja y sale en talud hacia afuera. */
    private void rebaja(WorldGenLevel l, BoundingBox caja, BlockPos.MutableBlockPos q) {
        for (int X = Math.max(caja.minX(), boundingBox.minX()); X <= Math.min(caja.maxX(), boundingBox.maxX()); X++) for (int Z = Math.max(caja.minZ(), boundingBox.minZ()); Z <= Math.min(caja.maxZ(), boundingBox.maxZ()); Z++) {
            int x = px(X, Z), z = pz(X, Z), fuera = Math.max(0, Math.max(Math.max(-x, x - p.W + 1), Math.max(-z, z - p.D + 1))), tope = alto[0] - 2 + fuera, y = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, X, Z); if (y <= tope) continue;
            boolean corta = false; for (; y > tope; y--) { BlockState s = l.getBlockState(q.set(X, y, Z)); if (s.isAir()) continue; corta |= s.canOcclude(); l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
            if (corta && firme(l.getBlockState(q.set(X, tope, Z)))) { l.setBlock(q, Blocks.GRASS_BLOCK.defaultBlockState(), 2); if (firme(l.getBlockState(q.set(X, tope - 1, Z)))) l.setBlock(q, Blocks.DIRT.defaultBlockState(), 2); }
        }
    }
    @Override public void postProcess(WorldGenLevel l, StructureManager sm, ChunkGenerator g, RandomSource r0, BoundingBox caja, ChunkPos ch, BlockPos o) {
        if (p.letras.isEmpty()) return; long t0 = System.nanoTime(); Mapa m = mapa(); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        if (p.tipo.equals("palafitos")) { rebaja(l, caja, q); return; }
        for (int i = 0; i + 5 < seca.length; i += 6) for (int X = Math.max(caja.minX(), seca[i]); X <= Math.min(caja.maxX(), seca[i + 3]); X++) for (int Z = Math.max(caja.minZ(), seca[i + 2]); Z <= Math.min(caja.maxZ(), seca[i + 5]); Z++) for (int y = seca[i + 1] - 1; y <= seca[i + 4] + 1; y++) if (!l.getBlockState(q.set(X, y, Z)).getFluidState().isEmpty()) l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
        for (int X = Math.max(caja.minX(), boundingBox.minX()); X <= Math.min(caja.maxX(), boundingBox.maxX()); X++) for (int Z = Math.max(caja.minZ(), boundingBox.minZ()); Z <= Math.min(caja.maxZ(), boundingBox.maxZ()); Z++) {
            int x = px(X, Z), z = pz(X, Z), a = x + p.margen, b = z + p.margen; if (a < 1 || b < 1 || a >= m.w - 1 || b >= m.d - 1) continue; int k = b * m.w + a; byte que = m.que[k]; boolean dentro = x >= 0 && z >= 0 && x < p.W && z < p.D; Plano.Letra t = dentro ? p.letra(z * p.W + x) : null; boolean lomo = dentro && p.cerro != null && p.cerro[z * p.W + x] != 0; if (que == NADA && p.fijo && m.lejos[k] > 12 && !lomo) continue;
            // El suelo de verdad, sin contar plantas ni nieve.
            int y = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, X, Z), agua = -999; BlockState s; while (y > l.getMinBuildHeight() + 5) { s = l.getBlockState(q.set(X, y, Z)); if (!s.getFluidState().isEmpty()) { if (agua < -900) agua = y; } else if (!s.isAir() && !s.canBeReplaced() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS) && !s.is(Blocks.SNOW) && !s.is(BlockTags.ICE)) break; y--; }
            int N = y; BlockState arriba = l.getBlockState(q.set(X, N, Z)), abajo = l.getBlockState(q.set(X, N - 1, Z)); if (!abajo.canOcclude()) abajo = arriba; RandomSource r = azar(X, Z, 1); int T; boolean media = false;
            if (que <= LIBRE) {
                T = libre(m, k, N); if (agua > N && (T < agua || m.lejos[k] > 3) && (que == NADA || T < agua)) continue; if (que == NADA && T == N) continue; if (m.lejos[k] >= 900 && que == NADA && !lomo) continue;
            } else { T = Math.floorDiv(m.h2[k], 2); media = (m.h2[k] & 1) == 1; }
            int menos = T; for (int f : new int[]{k + 1, k - 1, k + m.w, k - m.w}) menos = Math.min(menos, Math.floorDiv(m.h2[f], 2) - (m.que[f] == AGUA || m.que[f] == PUENTE ? 1 : 0)); if (que <= LIBRE && T - menos < 2) menos = T;
            // Se saca lo que sobra por arriba y se rellena por abajo hasta tocar suelo firme.
            for (y = Math.max(N, T + (que > LIBRE ? 5 : 1)); y > T; y--) if (!l.getBlockState(q.set(X, y, Z)).isAir()) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); if (agua > T) for (y = agua; y > T; y--) l.setBlock(q.set(X, y, Z), Blocks.AIR.defaultBlockState(), 2);
            Plano.Letra L = t == null || que == NADA ? p.letras.get('.') : t; Plano.Mezcla muro = L == null ? null : L.muro; BlockState cima;
            if (que == AGUA || que == PUENTE) cima = Blocks.WATER.defaultBlockState(); else if (que == CERCO) cima = muro == null ? Blocks.COBBLESTONE.defaultBlockState() : muro.de(r); else if (que == PISO) cima = piel(L, X, Z); else cima = t != null && t.lleno != null ? piel(t, X, Z) : arriba.getFluidState().isEmpty() && arriba.canOcclude() ? arriba : Blocks.GRASS_BLOCK.defaultBlockState();
            if (lomo && que <= LIBRE && T - N > 3 && !cima.is(BlockTags.DIRT)) { cima = Blocks.GRASS_BLOCK.defaultBlockState(); abajo = Blocks.DIRT.defaultBlockState(); } if (cima.is(BlockTags.DIRT) && que != NADA) cima = PASO; 
            pon(l, q.set(X, T, Z), cima);
            for (int i = 1; i < 40; i++) { q.set(X, T - i, Z); boolean visto = T - i > menos; if (!visto && i > (que == NADA ? 0 : 2) && firme(l.getBlockState(q))) break; BlockState f; if (visto) f = que <= LIBRE && (T - menos < 3 || muro == null) ? (i < 3 && muro == null ? abajo : piedra(T - i, r)) : muro != null ? muro.de(r) : Blocks.COBBLESTONE.defaultBlockState(); else if ((que == AGUA || que == PUENTE) && i == 1) f = L.bajo != null ? L.bajo.de(r) : Blocks.GRAVEL.defaultBlockState(); else f = i < 4 ? (abajo.canOcclude() && abajo.getFluidState().isEmpty() ? abajo : Blocks.DIRT.defaultBlockState()) : piedra(T - i, r); if (f.is(Blocks.SAND) || f.is(Blocks.GRAVEL) && !(que == AGUA)) f = Blocks.SANDSTONE.defaultBlockState(); if (f.is(Blocks.GRASS_BLOCK) || f.is(Blocks.MYCELIUM) || f.is(Blocks.PODZOL)) f = Blocks.DIRT.defaultBlockState(); l.setBlock(q, f, 2); }
            if (media && L.media != null) pon(l, q.set(X, T + 1, Z), L.media.de(r));
            if (que == PUENTE) pon(l, q.set(X, T + 1, Z), L.media.de(r));
            if (que == PISO && L.escala != null && !media) { Direction d = sube(m, k); if (d != null) pon(l, q.set(X, T, Z), L.escala.de(r).setValue(StairBlock.FACING, ROT[giro].rotate(d))); }
            if (que == AGUA || que == PUENTE) { int cae = T; for (int f : new int[]{k + 1, k - 1, k + m.w, k - m.w}) if (m.que[f] == AGUA || m.que[f] == PUENTE) cae = Math.max(cae, Math.floorDiv(m.h2[f], 2)); for (y = T + 1; y <= cae; y++) pon(l, q.set(X, y, Z), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8)); }
        }
        if (CUENTA) { gasto += System.nanoTime() - t0; if (++van % 40 == 0) com.mojang.logging.LogUtils.getLogger().info("OBRA suelo: {} trozos, {} ms cada uno", van, gasto / 1000 / van / 1000F); }
    }
    private static final boolean CUENTA = Boolean.getBoolean("cc.obra"); private static long gasto; private static int van;
    /** Hacia dónde sube la escalera en ese punto, en el plano. */
    private Direction sube(Mapa m, int k) { int[] o = {k - m.w, k + m.w, k - 1, k + 1}; Direction[] d = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}; for (int i = 0; i < 4; i++) if (m.que[o[i]] == PISO && m.h2[o[i]] == m.h2[k] - 2) return d[i].getOpposite(); for (int i = 0; i < 4; i++) if (m.que[o[i]] == PISO && m.h2[o[i]] == m.h2[k] - 1) return null; return null; }
    private static boolean firme(BlockState s) { return s.canOcclude() && s.getFluidState().isEmpty() && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS); }
    private static BlockState piedra(int y, RandomSource r) { return (y < 0 ? Blocks.DEEPSLATE : r.nextInt(6) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState(); }
    static void pon(WorldGenLevel l, BlockPos b, BlockState s) { l.setBlock(b, s, 2); if (!s.getFluidState().isEmpty() || s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock) l.getChunk(b).markPosForPostprocessing(b); }

    // ------------------------------------------------------------------ el remate, cuando ya creció el bosque

    /** Hojas y enredaderas que crecieron solas; las que puso el plano se quedan. */ private static boolean silvestre(BlockState s) { return s.is(Blocks.VINE) || s.is(BlockTags.LEAVES) && s.hasProperty(BlockStateProperties.PERSISTENT) && !s.getValue(BlockStateProperties.PERSISTENT); }
    void remata(WorldGenLevel l, StructureStart e, ChunkPos ch) {
        if (p.letras.isEmpty()) return; Mapa m = mapa(); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); BoundingBox c = new BoundingBox(ch.getMinBlockX(), l.getMinBuildHeight(), ch.getMinBlockZ(), ch.getMaxBlockX(), l.getMaxBuildHeight(), ch.getMaxBlockZ()); List<BoundingBox> casas = new ArrayList<>(); for (StructurePiece s : e.getPieces()) if (s instanceof PoolElementStructurePiece t && s.getBoundingBox().intersects(c) && !trozo(t)) casas.add(s.getBoundingBox());
        // En la roca que cubre la cueva brotan vertientes de agua o de lava del mundo: se tapan todas menos el chorro que puso el plano (49 a 51, 16, 10).
        if (p.tipo.equals("cascada")) for (StructurePiece s : e.getPieces()) if (s instanceof PoolElementStructurePiece t && t.getElement().toString().contains("cueva_a") && s.getBoundingBox().intersects(c)) { BoundingBox b = s.getBoundingBox(); for (int X = Math.max(b.minX(), c.minX()); X <= Math.min(b.maxX(), c.maxX()); X++) for (int Z = Math.max(b.minZ(), c.minZ()); Z <= Math.min(b.maxZ(), c.maxZ()); Z++) for (int y = alto[0] + 1; y <= alto[0] + 21; y++) { var v = l.getBlockState(q.set(X, y, Z)).getFluidState(); if (!v.isSource()) continue; int a = px(X, Z) - 6, d = pz(X, Z) - 4, h = y - alto[0]; if (v.is(net.minecraft.tags.FluidTags.WATER) && (h == 4 || h == 16 && d == 10 && a >= 49 && a <= 51)) continue; l.setBlock(q, Blocks.STONE.defaultBlockState(), 2); } }
        // Un árbol del trozo vecino, que crece después, también asoma: se limpia cinco bloques más allá.
        BoundingBox gc = new BoundingBox(c.minX() - 5, c.minY(), c.minZ() - 5, c.maxX() + 5, c.maxY(), c.maxZ() + 5);
        if (p.tipo.equals("palafitos")) for (StructurePiece s : e.getPieces()) if (s instanceof PoolElementStructurePiece t && pilotes(t) && s.getBoundingBox().intersects(gc)) { BoundingBox b = s.getBoundingBox(); for (int X = Math.max(b.minX(), gc.minX()); X <= Math.min(b.maxX(), gc.maxX()); X++) for (int Z = Math.max(b.minZ(), gc.minZ()); Z <= Math.min(b.maxZ(), gc.maxZ()); Z++) { BlockState piso = l.getBlockState(q.set(X, alto[0], Z)); if (piso.isAir() || piso.is(BlockTags.LEAVES) || !piso.getFluidState().isEmpty()) continue; for (int y = alto[0] + 1; y <= alto[0] + 3; y++) if (silvestre(l.getBlockState(q.set(X, y, Z)))) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); } }
        for (BoundingBox b : casas) for (int X = Math.max(b.minX(), c.minX()); X <= Math.min(b.maxX(), c.maxX()); X++) for (int Z = Math.max(b.minZ(), c.minZ()); Z <= Math.min(b.maxZ(), c.maxZ()); Z++) for (int y = b.minY(); y <= b.maxY(); y++) { BlockState s = l.getBlockState(q.set(X, y, Z)); if (s.is(BlockTags.LEAVES) && s.hasProperty(BlockStateProperties.PERSISTENT) && !s.getValue(BlockStateProperties.PERSISTENT) || s.is(Blocks.VINE) && y > b.minY() + 1 && !p.tipo.equals("cascada")) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
        for (int X = Math.max(c.minX(), boundingBox.minX()); X <= Math.min(c.maxX(), boundingBox.maxX()); X++) for (int Z = Math.max(c.minZ(), boundingBox.minZ()); Z <= Math.min(c.maxZ(), boundingBox.maxZ()); Z++) {
            int x = px(X, Z), z = pz(X, Z), k = (z + p.margen) * m.w + x + p.margen; if (x < 0 || z < 0 || x >= p.W || z >= p.D) continue; byte que = m.que[k]; if (que == NADA) continue; Plano.Letra L = p.letra(z * p.W + x); if (L == null) continue; RandomSource r = azar(X, Z, 1); int T = Math.floorDiv(m.h2[k], 2); boolean media = (m.h2[k] & 1) == 1;
            if (que == LIBRE) { for (T += 7; T > l.getMinBuildHeight() + 4 && !l.getBlockState(q.set(X, T, Z)).is(PASO.getBlock()); T--) if (m.h2[k] / 2 - T > 9) { T = -999; break; } if (T < -900) continue; } if (en(casas, X, T + 1, Z)) { if (l.getBlockState(q.set(X, T, Z)) == PASO) l.setBlock(q, piel(L, X, Z), 2); continue; }
            BlockState cima = l.getBlockState(q.set(X, T, Z)); if (cima == PASO) { l.setBlock(q, piel(L, X, Z), 2); }
            // Una vertiente del cerro puede haber brotado en el corte: se tapa antes de que corra calle abajo.
            boolean canal = que == AGUA || que == PUENTE; for (int f : new int[]{k + 1, k - 1, k + m.w, k - m.w}) canal |= m.que[f] == AGUA || m.que[f] == PUENTE; if (!canal) for (int y = T - 6; y <= T + 7; y++) if (!l.getBlockState(q.set(X, y, Z)).getFluidState().isEmpty()) l.setBlock(q, (y > T ? Blocks.AIR : Blocks.COBBLESTONE).defaultBlockState(), 2);
            for (int y = T + 1; y <= T + 7; y++) { BlockState s = l.getBlockState(q.set(X, y, Z)); if (que != LIBRE && s.is(BlockTags.LEAVES) || s.getBlock() instanceof BushBlock && que != LIBRE || s.is(Blocks.VINE)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
            if (que == CERCO) { if (L.baranda != null) pon(l, q.set(X, T + 1, Z), L.baranda.de(r)); continue; }
            if (que == PISO && L.baranda != null) { boolean cae = false; for (int f : new int[]{k + 1, k - 1, k + m.w, k - m.w}) if (m.que[f] == PISO && m.h2[k] - m.h2[f] >= 6) cae = true; if (cae && l.getBlockState(q.set(X, T + 1, Z)).isAir()) { pon(l, q, L.baranda.de(r)); continue; } }
            if (L.planta != null && !media && que != AGUA && azar(X, Z, 5).nextFloat() < L.brota) { BlockState f = L.planta.de(azar(X, Z, 6)); if (l.getBlockState(q.set(X, T + 1, Z)).isAir() && (f.getBlock() instanceof CropBlock || f.canSurvive(l, q) || !(f.getBlock() instanceof BushBlock))) { if (f.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) { if (l.getBlockState(q.above()).isAir()) { l.setBlock(q, f, 2); l.setBlock(q.above(), f.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2); } } else pon(l, q, f); } }
        }
        for (Plano.Cosa o : p.cosas) { int X = X(o.x(), o.z()), Z = Z(o.x(), o.z()); if (X < c.minX() - 12 || X > c.maxX() + 12 || Z < c.minZ() - 12 || Z > c.maxZ() + 12) continue; int k = (o.z() + p.margen) * m.w + o.x() + p.margen, y = Math.floorDiv(m.h2[k], 2) + 1 + (m.h2[k] & 1) + o.dy(), g = o.giro() + giro & 3;
            for (int i = 0; i < o.p().length; i++) { BlockPos b = o.p()[i]; q.set(X + mx(g, b.getX(), b.getZ()), y + b.getY(), Z + mz(g, b.getX(), b.getZ())); if (c.isInside(q)) pon(l, q, o.b()[i].rotate(ROT[g])); } }
    }
    /** Un pedazo de algo grande (la cueva, los árboles, las islas) y no un edificio. */ public static boolean trozo(PoolElementStructurePiece p) { return TROZO.matcher(p.getElement().toString()).find(); } private static final java.util.regex.Pattern TROZO = java.util.regex.Pattern.compile("_a_-?\\d"), PILOTE = java.util.regex.Pattern.compile("(arbol|tarima|isla|caida)_a_|mercado_|bajada_a|muelle_|flotante"); /** Lo que se para sobre palos: esos bajan hasta tocar fondo. */ public static boolean pilotes(PoolElementStructurePiece p) { return PILOTE.matcher(p.getElement().toString()).find(); }
    private static boolean en(List<BoundingBox> l, int x, int y, int z) { for (BoundingBox b : l) if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ() && y >= b.minY() - 1 && y <= b.maxY()) return true; return false; }
}
