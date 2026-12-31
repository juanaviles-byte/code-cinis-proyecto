package com.codecinis.aldeas.obra;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/**
 * Busca dónde y hacia dónde cabe el plano: mide el relieve cada ocho bloques, prueba los cuatro giros y unos pocos corrimientos, y se
 * queda con el que menos tierra mueve. Si ninguno sirve, ahí no hay aldea.
 */
public final class Traza {
    private final Structure.GenerationContext c; private final int cx, cz; private final Map<Long, Integer> visto = new HashMap<>();
    private final Map<Long, Integer> justo = new HashMap<>(); private final net.minecraft.world.level.levelgen.DensityFunction borrador; private final List<StructurePiece> cajas = new ArrayList<>(); private boolean mojada; private String porque = ""; private float corre; private boolean fino;
    private Traza(Structure.GenerationContext c) { this.c = c; borrador = c.chunkGenerator() instanceof net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator ? c.randomState().router().initialDensityWithoutJaggedness() : null; cx = c.chunkPos().getMiddleBlockX(); cz = c.chunkPos().getMiddleBlockZ(); }
    private static final int SECO = 1 << 20;
    /** El tope del suelo en ese punto de la red; con agua encima, el espejo del agua y una marca. */
    private int mide(int i, int j) { return visto.computeIfAbsent((long) i << 32 | j & 0xFFFFFFFFL, k -> { int X = cx + i * Suelo.PASO_RED, Z = cz + j * Suelo.PASO_RED; return borrador == null ? exacto(X, Z) : calculo(X, Z); }); }
    /** El relieve a ojo: la forma gruesa del terreno, sin el ruido chico. Cuesta cien veces menos que medir y yerra unos pocos bloques. */
    private int calculo(int X, int Z) { int lo = c.heightAccessor().getMinBuildHeight(), hi = lo + c.heightAccessor().getHeight(); while (hi - lo > 1) { int m = lo + hi >> 1; if (borrador.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(X, m, Z)) > -.703125) lo = m; else hi = m; } int n = c.chunkGenerator().getSeaLevel() - 1; return lo >= n ? lo | SECO : n; }
    /** El tope de verdad, midiendo la columna entera. */
    private int exacto(int X, int Z) {
        return justo.computeIfAbsent((long) X << 32 | Z & 0xFFFFFFFFL, k -> { NoiseColumn n = c.chunkGenerator().getBaseColumn(X, Z, c.heightAccessor(), c.randomState()); int y = Math.min(255, c.heightAccessor().getMaxBuildHeight() - 1); while (y > c.heightAccessor().getMinBuildHeight() + 1 && n.getBlock(y).isAir()) y--; return n.getBlock(y).getFluidState().isEmpty() ? y | SECO : y; });
    }
    private static int y(int v) { return (v & SECO) != 0 ? v & ~SECO : v; } private static boolean seco(int v) { return v > 0 && (v & SECO) != 0; }
    private float alto(int X, int Z) { float a = (X - cx) / (float) Suelo.PASO_RED, b = (Z - cz) / (float) Suelo.PASO_RED; int i = Mth.floor(a), j = Mth.floor(b); a -= i; b -= j; return Mth.lerp(b, Mth.lerp(a, y(mide(i, j)), y(mide(i + 1, j))), Mth.lerp(a, y(mide(i, j + 1)), y(mide(i + 1, j + 1)))); }
    private boolean tierra(int X, int Z) { return seco(mide(Math.round((X - cx) / (float) Suelo.PASO_RED), Math.round((Z - cz) / (float) Suelo.PASO_RED))); }

    private record Sitio(int x, int z, int giro, int[] alto, double cuesta) { }
    private static boolean mar(int q) { return q > 850 && q < 999; }
    /** Prueba el plano ahí. Nada si no cabe. */
    private Sitio prueba(Plano p, int X0, int Z0, int g) {
        int n = p.zonas; float[] s = new float[n]; int[] v = new int[n]; int mojado = 0, medidos = 0, cubre = 999, mar = 0, marBien = 0, puntos = 0; List<List<Float>> t = new ArrayList<>(); for (int i = 0; i < n; i++) t.add(new ArrayList<>());
        for (int i = 0; i < p.zonaN.length; i++) { int a = p.zonaX[i] - p.W / 2, b = p.zonaZ[i] - p.D / 2, X = X0 + Suelo.mx(g, a, b), Z = Z0 + Suelo.mz(g, a, b), k = p.zonaN[i]; if (k == -3) { cubre = Math.min(cubre, (int) alto(X, Z)); if (!tierra(X, Z)) mojado++; puntos++; continue; } boolean seca; float y; if (fino && k >= 0) { if (!t.get(k).isEmpty() && t.get(k).size() > 1) continue; int v2 = exacto(X, Z); seca = seco(v2); y = y(v2); corre += y - alto(X, Z); medidos++; } else { seca = tierra(X, Z); y = alto(X, Z); } if (k < 0) { mar++; if (!seca == (k == -2)) marBien++; continue; } puntos++; if (!seca) mojado++; t.get(k).add(y + (seca ? 0 : 1)); }
        if (fino && medidos > 0) corre /= medidos;
        if (puntos > 0 && mojado * 100 > p.agua * puntos || mar > 0 && marBien * 100 < 70 * mar) { porque = "agua " + mojado * 100 / Math.max(1, puntos) + " mar " + marBien * 100 / Math.max(1, mar); return null; }
        for (int i = 0; i < n; i++) { List<Float> l = t.get(i); if (l.isEmpty()) { s[i] = Float.NaN; continue; } Collections.sort(l); s[i] = l.get(l.size() / 2); }
        int nivel = c.chunkGenerator().getSeaLevel(); int[] h = new int[n]; if (Float.isNaN(s[0])) s[0] = nivel; float base = s[0]; double cuesta = 0;
        if (p.fijo) { int b = Math.round(base); if (p.orienta.equals("mar")) b = nivel - 1 + p.bajoMar;
            if (p.arriba >= 0) { int a = Math.round(s[p.arriba]), v2 = 1; if (cubre > 900) cubre = a; while (a - v2 * p.paso - p.resta + p.techo > cubre) v2++; if (v2 > p.masHondo || (b = a - v2 * p.paso - p.resta) < c.heightAccessor().getMinBuildHeight() + 14) return null; cuesta += v2 * 400; }
            for (int i = 0; i < n; i++) { h[i] = p.quiere[i] == 999 ? Math.round(s[i]) : mar(p.quiere[i]) ? nivel - 1 + p.quiere[i] - 900 : b + p.quiere[i]; if (!Float.isNaN(s[i]) && p.pesa[i] > 0) { float d = Math.abs(s[i] - h[i]); if (d > p.tope && (!p.orienta.equals("mar") || s[i] > h[i])) return null; cuesta += p.pesa[i] * d * d; } } return new Sitio(X0, Z0, g, h, cuesta); }
        // Lo que pide el plano y lo que da el cerro, a medias.
        for (int i = 0; i < n; i++) { float q = p.quiere[i] == 999 ? s[i] : mar(p.quiere[i]) ? nivel - 1 + p.quiere[i] - 900 : Float.isNaN(s[i]) ? base + p.quiere[i] : (s[i] + base + p.quiere[i]) / 2; h[i] = Float.isNaN(q) ? -99999 : Math.round(q); }
        for (int i = 0; i < n; i++) { int lo = -9999, hi = 9999; for (int j = 0; j < i; j++) { hi = Math.min(hi, h[j] + p.cota[j][i]); lo = Math.max(lo, h[j] - p.cota[i][j]); } if (h[i] == -99999) h[i] = lo < -999 ? Math.round(base) : (lo + hi) / 2; h[i] = Math.max(lo, Math.min(hi, h[i])); if (!Float.isNaN(s[i]) && p.pesa[i] > 0) { float d = Math.abs(s[i] - h[i]); if (d > p.tope) { porque = "zona " + i + " pide " + h[i] + " y el suelo es " + s[i]; return null; } cuesta += p.pesa[i] * d * d; } }
        for (int i = 0; i < n; i++) if (h[i] < nivel - 1 && p.pesa[i] > 0) return null; return new Sitio(X0, Z0, g, h, cuesta);
    }

    private static final boolean CUENTA = Boolean.getBoolean("cc.obra");
    /** Traza la aldea, o nada. */
    public static Optional<Structure.GenerationStub> hace(Structure.GenerationContext c, List<String> planos, String cerca) { long t = System.nanoTime(); var r = busca(c, planos, cerca); long d = (System.nanoTime() - t) / 1000; if (CUENTA && (r.isPresent() || d > 1500)) com.mojang.logging.LogUtils.getLogger().info("OBRA traza {} {} en {} ms", planos.get(0), r.isPresent() ? "cabe" : "no cabe", d / 1000F); return r; }
    private static Optional<Structure.GenerationStub> busca(Structure.GenerationContext c, List<String> planos, String cerca) {
        // Primero el bioma: si no es el suyo, no vale la pena medir nada.
        { int bx = c.chunkPos().getMiddleBlockX(), bz = c.chunkPos().getMiddleBlockZ(), by = Math.max(c.chunkGenerator().getSeaLevel(), y(new Traza(c).mide(0, 0))); if (!c.validBiome().test(c.biomeSource().getNoiseBiome(bx >> 2, by >> 2, bz >> 2, c.randomState().sampler()))) return Optional.empty(); }
        boolean mina = cerca.equals("mina"); if (mina && !CUENTA && c.random().nextInt(6) != 0) return Optional.empty(); /* en el mar abierto cabe siempre: que siga siendo un hallazgo */ if (cerca.equals("raro") && !CUENTA && c.random().nextInt(5) != 0) return Optional.empty();
        Plano p = Plano.de(planos.get(c.random().nextInt(planos.size()))); long semilla = c.random().nextLong(); Traza t = new Traza(c); int r = Math.max(p.W, p.D) * 2 / 5;
        if (!p.fijo && p.orienta.isEmpty()) { int m = 9999, M = -9999, w = 0; for (int i = 0; i < 5; i++) { int X = t.cx + (i == 1 ? r : i == 2 ? -r : 0), Z = t.cz + (i == 3 ? r : i == 4 ? -r : 0); int h = Math.round(t.alto(X, Z)); m = Math.min(m, h); M = Math.max(M, h); if (!t.tierra(X, Z)) w++; } if (M - m > p.tope * 3 || w > 2) return Optional.empty(); }
        List<Sitio> l = new ArrayList<>(); int g0 = c.random().nextInt(4); /* si cerca no cabe, un poco mas alla */ for (int v = 0; v < 17 && (v < 9 || l.isEmpty() && p.margen == 0); v++) { int le = v < 9 ? 24 : 44, dx = v == 0 ? 0 : (int) Math.round(le * Math.cos(v * .7854)), dz = v == 0 ? 0 : (int) Math.round(le * Math.sin(v * .7854)); for (int g = 0; g < 4; g++) { Sitio q = t.prueba(p, t.cx + dx, t.cz + dz, g0 + g & 3); if (q != null) l.add(v == 0 ? q : new Sitio(q.x, q.z, q.giro, q.alto, q.cuesta * 1.4 + 300)); } }
        // A ojo se elige; al final se mide de verdad, solo donde va a quedar.
        l.sort(Comparator.comparingDouble(q -> q.cuesta)); Sitio s = null; t.fino = t.borrador != null; if (!t.fino && !l.isEmpty()) s = l.get(0); for (int i = 0; i < l.size() && s == null && (i < 2 || t.justo.size() < 260); i++) { t.corre = 0; Sitio q = l.get(i); s = t.prueba(p, q.x, q.z, q.giro); if (CUENTA) com.mojang.logging.LogUtils.getLogger().info("OBRA {} a ojo {} corrido en {}, medidas {}, cuesta {} y al medir {}", p.id, q.x + " " + q.z, t.corre, t.justo.size(), q.cuesta, s == null ? -1 : s.cuesta); }
        if (s == null) { if (CUENTA) com.mojang.logging.LogUtils.getLogger().info("OBRA porque {}: {}", p.id, t.porque); return Optional.empty(); } Sitio e = s; return Optional.of(new Structure.GenerationStub(new BlockPos(t.cx, Math.max(s.alto[0], c.chunkGenerator().getSeaLevel()), t.cz), b -> { t.arma(p, e, semilla, b); if (mina) t.engancha(p, e, b); }));
    }
    /** Las que se paran en el mar sí se mojan: sus pilotes van dentro del agua. */ private static boolean enElMar(Plano p) { return p.orienta.equals("mar") || p.orienta.equals("agua"); }
    private void arma(Plano p, Sitio s, long semilla, net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder b) {
        mojada = enElMar(p);
        int m = Math.max(p.W, p.D) / 2 + p.margen + 2 * Suelo.PASO_RED, i0 = Mth.floor((s.x - m - cx) / (float) Suelo.PASO_RED), j0 = Mth.floor((s.z - m - cz) / (float) Suelo.PASO_RED), w = 2 * m / Suelo.PASO_RED + 2; int[] red = new int[w * w]; if (!p.letras.isEmpty()) for (int j = 0; j < w; j++) for (int i = 0; i < w; i++) red[j * w + i] = Math.round(y(mide(i0 + i, j0 + j)) + corre);
        Suelo u = new Suelo(p, s.x, s.z, s.giro, semilla, s.alto, cx + i0 * Suelo.PASO_RED, cz + j0 * Suelo.PASO_RED, w, red); b.addPiece(u); StructureTemplateManager tm = c.structureTemplateManager(); RandomSource r = RandomSource.create(semilla); Map<String[], List<String>> mazo = new IdentityHashMap<>();
        for (Plano.Pila l : p.pilas) { int X = u.X(l.x(), l.z()), Z = u.Z(l.x(), l.z()), y = s.alto[l.nodo()], tope = l.hasta() >= 0 ? s.alto[l.hasta()] : c.chunkGenerator().getFirstOccupiedHeight(X, Z, Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState()), i = 0; for (; y < tope; y += l.alto(), i++) pieza(b, tm, l.pieza()[i % l.pieza().length], X, y, Z, l.giro() + s.giro); if (!l.tapa().isEmpty()) pieza(b, tm, l.tapa(), X, y, Z, l.giro() + s.giro); }
        for (Plano.Solar q : p.solares) { if (!q.siempre() && r.nextInt(3) == 0) continue; List<String> l = mazo.computeIfAbsent(q.de(), k -> new ArrayList<>()); if (l.isEmpty()) { l.addAll(Arrays.asList(q.de())); Collections.shuffle(l, new Random(r.nextLong())); } String n = l.remove(l.size() - 1); pieza(b, tm, n, u.X(q.x(), q.z()), altura(p, s, u, q.nodo(), q.x(), q.z()) + q.dy(), u.Z(q.x(), q.z()), q.giro() + s.giro); }
        for (int i = 0; i < p.gente.length; i++) { int[] q = p.gente[i]; String n = p.quien[i]; if (n.equals("aldeano")) n = "gente/" + (r.nextInt(9) == 0 ? "nino_" : "") + p.tipo; pieza(b, tm, "aldea/" + n, u.X(q[0], q[1]), altura(p, s, u, -1, q[0], q[1]) + 1 + q[2], u.Z(q[0], q[1]), 0); }
        if (p.seca) { List<Integer> v = new ArrayList<>(); for (StructurePiece q : cajas) if (q instanceof PoolElementStructurePiece) { BoundingBox k = q.getBoundingBox(); if (k.getXSpan() > 3) Collections.addAll(v, k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ()); } u.seca = v.stream().mapToInt(Integer::intValue).toArray(); }
    }
    /** La mina de Minecraft sale del mismo trozo de mundo: se traza igual que la va a trazar el juego y se busca la galería más a mano. */
    private void engancha(Plano p, Sitio s, net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder b) {
        Structure m = c.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(new ResourceLocation("mineshaft")); if (m == null) return; StructureStart e = m.generate(c.registryAccess(), c.chunkGenerator(), c.biomeSource(), c.randomState(), c.structureTemplateManager(), c.seed(), c.chunkPos(), 0, c.heightAccessor(), k -> true); List<BoundingBox> l = new ArrayList<>(); for (StructurePiece q : e.getPieces()) l.add(q.getBoundingBox());
        int R = Math.max(p.W, p.D) / 2 - 8; BoundingBox sala = new BoundingBox(s.x - R, -64, s.z - R, s.x + R, 300, s.z + R); int van = 0; for (int[] r : p.ramal) { int a = r[0] - p.W / 2, d = r[2] - p.D / 2, dx = Suelo.mx(s.giro, r[3], r[4]), dz = Suelo.mz(s.giro, r[3], r[4]); Ramal q = Ramal.hasta(s.x + Suelo.mx(s.giro, a, d), s.alto[0] + r[1], s.z + Suelo.mz(s.giro, a, d), dx, dz, l, sala); if (q != null) { b.addPiece(q); van++; } }
        if (CUENTA) com.mojang.logging.LogUtils.getLogger().info("OBRA socavon: {} trozos de mina, {} galerías unidas", l.size(), van);
    }
    private static int altura(Plano p, Sitio s, Suelo u, int nodo, int x, int z) { if (nodo < 0) { int i = z * p.W + x; nodo = p.nodo[i]; } return nodo >= 0 && nodo < p.zonas ? s.alto[nodo] : nodo >= 0 ? u.pisa(x, z) : s.alto[0]; }
    /** Pone la pieza con su puerta justo en ese punto. */
    private void pieza(net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder b, StructureTemplateManager tm, String n, int X, int y, int Z, int g) {
        ResourceLocation id = Plano.lugar(n); Rotation r = Suelo.ROT[g & 3]; BlockPos f = Plano.frente(id.toString()), d = StructureTemplate.transform(f, Mirror.NONE, r, BlockPos.ZERO), o = new BlockPos(X - d.getX(), y - f.getY(), Z - d.getZ()); SinglePoolElement e = mojada ? StructurePoolElement.single(id.toString()).apply(StructureTemplatePool.Projection.RIGID) : PiezaSeca.de(id); PoolElementStructurePiece q = new PoolElementStructurePiece(tm, e, o, 0, r, e.getBoundingBox(tm, o, r)); b.addPiece(q); cajas.add(q);
    }
}
