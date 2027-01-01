package com.codecinis.client.luces;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.phys.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryUtil;

/**
 * De que esta hecho lo de alrededor, en un cubo de 64 bloques: color, cuanto deja pasar, cuanto alumbra y que materia es. Con el la tarjeta
 * sabe que pared tapa un farol, de que color rebota la luz y como brilla cada cosa. Va en dos laminas de 512 por 512, una hoja de 64 por
 * altura, y se envuelve: al caminar solo entran los cubos nuevos. Solo en Maxima.
 */
final class Materia {
    /** Lo que sabe la tarjeta de cada materia. El orden es el de volumen.glsl. */ enum Clase { NADA, PIEDRA, METAL, MADERA, TIERRA, VIDRIO, HOJA, TELA, PULIDO }
    static final int LADO = 64, M = LADO - 1, HOJA = 512; private static final int CUBO = 4096;
    /** color y paso; brillo propio y clase. En el orden de la tarjeta: RGBA. */ private record Ficha(int a, int b, boolean tine, int farol) { }
    private static final Map<BlockState, Ficha> FICHAS = new IdentityHashMap<>(); private static final Ficha AIRE = new Ficha(0, 0, false, 0);
    private static final class Cubo { final int[] a = new int[CUBO], b = new int[CUBO]; long clave = Long.MIN_VALUE; final List<Farol> faroles = new ArrayList<>(); }
    static final class Farol { long id; double x, y, z; float r, g, b, radio; int n; float va; boolean sigue, llama; }
    private static final Cubo[] CUBOS = new Cubo[64]; private static final List<Farol> PUESTOS = new ArrayList<>(); private static final int[] NA = new int[CUBO], NB = new int[CUBO]; private static final ByteBuffer TIRA = MemoryUtil.memAlloc(16 * 16 * 4); private static final IntBuffer TIRA_I = TIRA.asIntBuffer();
    private static int telaA, telaB, turno, ox, oy, oz; private static ClientLevel mundo; private static float listo;
    private Materia() { }
    static int telaA() { return telaA; } static int telaB() { return telaB; } static float listo() { return listo; }
    /** La esquina del cubo, en bloques. */ static int x() { return ox << 4; } static int y() { return oy << 4; } static int z() { return oz << 4; }
    static List<Farol> faroles() { return PUESTOS; }
    static void olvida() { FICHAS.clear(); for (Cubo c : CUBOS) if (c != null) c.clave = Long.MIN_VALUE; }
    static void suelta() { if (telaA != 0) { GlStateManager._deleteTexture(telaA); GlStateManager._deleteTexture(telaB); telaA = telaB = 0; } Arrays.fill(CUBOS, null); PUESTOS.clear(); FICHAS.clear(); mundo = null; listo = 0; }
    private static int tela() { int t = GlStateManager._genTexture(); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(t); GlStateManager._texParameter(3553, 10241, 9728); GlStateManager._texParameter(3553, 10240, 9728); GlStateManager._texParameter(3553, GL12C.GL_TEXTURE_MAX_LEVEL, 0); GlStateManager._texImage2D(3553, 0, GL11C.GL_RGBA8, HOJA, HOJA, 0, 6408, 5121, null); return t; }

    static void pasa(ClientLevel l, Vec3 p, int caben) {
        if (telaA == 0) { telaA = tela(); telaB = tela(); mundo = null; } if (l != mundo) { mundo = l; listo = 0; PUESTOS.clear(); for (int i = 0; i < 64; i++) CUBOS[i] = new Cubo(); ox = Integer.MIN_VALUE; }
        // El cubo se corre de a 16, con holgura: en la orilla no baila.
        ox = corre(ox, p.x); oy = corre(oy, p.y); oz = corre(oz, p.z); int faltan = 0, n = 0;
        for (int i = 0; i < 64; i++) { int x = ox + (i & 3), y = oy + (i >> 2 & 3), z = oz + (i >> 4); Cubo c = CUBOS[(x & 3) | (y & 3) << 2 | (z & 3) << 4]; if (c.clave == SectionPos.asLong(x, y, z)) continue; if (n < 8) { cubo(l, x, y, z, c); n++; } else faltan++; }
        // Lo que se pone o se saca: el propio cubo siempre, los de al lado seguido, el resto en rueda.
        if (n < 4) { int cx = Mth.floor(p.x) >> 4, cy = Mth.floor(p.y) >> 4, cz = Mth.floor(p.z) >> 4; repasa(l, cx, cy, cz); int k = turno % 27; repasa(l, cx + k % 3 - 1, cy + k / 9 - 1, cz + k / 3 % 3 - 1); k = turno % 64; repasa(l, ox + (k & 3), oy + (k >> 2 & 3), oz + (k >> 4)); if (Minecraft.getInstance().hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) { BlockPos b = h.getBlockPos().relative(h.getDirection()); repasa(l, b.getX() >> 4, b.getY() >> 4, b.getZ() >> 4); } }
        if (++turno % 4 == 0) elige(p, caben); for (Iterator<Farol> i = PUESTOS.iterator(); i.hasNext(); ) { Farol f = i.next(); f.va = Mth.clamp(f.va + (f.sigue ? .12F : -.12F), 0, 1); if (f.va <= 0 && !f.sigue) i.remove(); } listo = Mth.clamp(listo + (faltan > 40 ? -.1F : .06F), 0, 1);
    }
    private static int corre(int o, double p) { int q = Mth.floor(p / 16 + .5) - 2; return o == Integer.MIN_VALUE || Math.abs(p / 16 - (o + 2)) > .75 ? q : o; }
    private static void repasa(ClientLevel l, int x, int y, int z) { if (x < ox || y < oy || z < oz || x > ox + 3 || y > oy + 3 || z > oz + 3) return; cubo(l, x, y, z, CUBOS[(x & 3) | (y & 3) << 2 | (z & 3) << 4]); }

    private static void cubo(ClientLevel l, int x, int y, int z, Cubo c) {
        int i = l.getSectionIndexFromSectionY(y); LevelChunk q = i < 0 || i >= l.getSectionsCount() ? null : l.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false); LevelChunkSection s = q == null ? null : q.getSection(i); boolean vacio = s == null || s.hasOnlyAir(); long k = SectionPos.asLong(x, y, z); boolean nuevo = c.clave != k; c.faroles.clear();
        if (vacio) { Arrays.fill(NA, 0); Arrays.fill(NB, 0); } else {
            Map<BlockState, Integer> tintes = null; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); BlockState antes = null; Ficha f = AIRE;
            for (int a = 0; a < CUBO; a++) {
                BlockState e = s.getBlockState(a & 15, a >> 8, a >> 4 & 15); if (e != antes) { antes = e; f = e.isAir() ? AIRE : FICHAS.computeIfAbsent(e, Materia::ficha); } int A = f.a; if (f.tine) { if (tintes == null) tintes = new IdentityHashMap<>(); Integer t = tintes.get(e); if (t == null) { p.set((x << 4) + (a & 15), (y << 4) + (a >> 8), (z << 4) + (a >> 4 & 15)); t = por(f.a, Minecraft.getInstance().getBlockColors().getColor(e, l, p, 0)); tintes.put(e, t); } A = t; }
                NA[a] = A; NB[a] = f.b; if (f.farol > 0) farol(c, k, (x << 4) + (a & 15), (y << 4) + (a >> 8), (z << 4) + (a >> 4 & 15), f, e);
            }
        }
        for (Farol w : c.faroles) { w.x /= w.n; w.y /= w.n; w.z /= w.n; } boolean ca = nuevo || !Arrays.equals(NA, c.a), cb = nuevo || !Arrays.equals(NB, c.b); c.clave = k; if (ca) { System.arraycopy(NA, 0, c.a, 0, CUBO); sube(telaA, c.a, x, y, z); } if (cb) { System.arraycopy(NB, 0, c.b, 0, CUBO); sube(telaB, c.b, x, y, z); }
    }
    private static void sube(int t, int[] d, int x, int y, int z) {
        RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(t); GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, 0); GlStateManager._pixelStore(3314, 0); GlStateManager._pixelStore(3315, 0); GlStateManager._pixelStore(3316, 0); GlStateManager._pixelStore(3317, 4); int u = (x & 3) << 4, w = (z & 3) << 4;
        for (int i = 0; i < 16; i++) { int h = ((y & 3) << 4) + i; TIRA_I.clear(); TIRA_I.put(d, i << 8, 256); TIRA.clear(); GL11C.glTexSubImage2D(3553, 0, (h & 7) * LADO + u, (h >> 3) * LADO + w, 16, 16, 6408, 5121, TIRA); }
    }
    private static void farol(Cubo c, long k, int x, int y, int z, Ficha f, BlockState e) {
        long id = k * 31 + (x >> 1 & 7) * 97 + (y >> 1 & 7) * 389 + (z >> 1 & 7) * 1553; Farol w = null; for (Farol q : c.faroles) if (q.id == id) w = q; if (w == null) { w = new Farol(); w.id = id; c.faroles.add(w); float n = f.farol / 15F; float[] q = claro(f.b); w.r = q[0] * n; w.g = q[1] * n; w.b = q[2] * n; w.radio = 3 + f.farol * .62F; w.llama = f.farol > 9 && q[0] > q[2] * 2; }
        double ax = .5, ay = .5, az = .5; try { AABB b = e.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds(); ax = (b.minX + b.maxX) / 2; ay = e.getBlock() instanceof TorchBlock ? b.maxY : (b.minY + b.maxY) / 2; az = (b.minZ + b.maxZ) / 2; } catch (RuntimeException q) { /* sin forma: al centro */ } w.x += x + ax; w.y += y + ay; w.z += z + az; w.n++;
    }
    private static float[] claro(int b) { float r = (b & 255) / 255F, g = (b >> 8 & 255) / 255F, z = (b >> 16 & 255) / 255F, m = Math.max(.05F, Math.max(r, Math.max(g, z))); r /= m; g /= m; z /= m; return new float[] {r * r, g * g, z * z}; }
    private static double vale(Farol f, Vec3 p) { return (f.r + f.g + f.b) * f.radio * f.radio / (p.distanceToSqr(f.x, f.y, f.z) + 9); }
    private static void elige(Vec3 p, int caben) {
        List<Farol> t = new ArrayList<>(); for (Cubo c : CUBOS) for (Farol f : c.faroles) if (p.distanceToSqr(f.x, f.y, f.z) < 30 * 30) t.add(f); t.sort((a, b) -> Double.compare(vale(b, p), vale(a, p))); for (Farol f : PUESTOS) f.sigue = false;
        for (int i = 0; i < Math.min(caben, t.size()); i++) { Farol f = t.get(i), ya = null; for (Farol q : PUESTOS) if (q.id == f.id) ya = q; if (ya == null) { Farol w = new Farol(); w.id = f.id; PUESTOS.add(w); ya = w; } ya.sigue = true; ya.x = f.x; ya.y = f.y; ya.z = f.z; ya.r = f.r; ya.g = f.g; ya.b = f.b; ya.radio = f.radio; ya.llama = f.llama; }
    }

    // ------------------------------------------------------------------ que es cada bloque
    /** El color sale del dibujo que este puesto: con otro juego de dibujos, la luz rebota con ese. */
    private static Ficha ficha(BlockState s) {
        try {
            TextureAtlasSprite t = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(s); int w = t.contents().width(), h = t.contents().height(); boolean liq = !s.getFluidState().isEmpty(); double r = 0, g = 0, b = 0, n = 0, R = 0, G = 0, B = 0, N = 0;
            for (int i = 0; i < 64; i++) { int c = t.getPixelRGBA(0, (i & 7) * w / 8 + w / 16, (i >> 3) * h / 8 + h / 16); if ((c >>> 24) < 30) continue; double x = (c & 255) / 255.0, y = (c >> 8 & 255) / 255.0, z = (c >> 16 & 255) / 255.0, m = Math.max(x, Math.max(y, z)), k = liq ? 1 : m * m * m * m; r += x; g += y; b += z; n++; R += x * k; G += y * k; B += z * k; N += k; } if (n == 0) { r = g = b = .5; n = 1; } if (N < 1e-6) { R = r; G = g; B = b; N = n; }
            boolean solido = s.canOcclude() && s.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), liquido = !s.getFluidState().isEmpty(); Clase c = clase(s); int paso = solido ? 255 : s.is(BlockTags.LEAVES) ? 150 : c == Clase.VIDRIO ? 110 : liquido && s.getFluidState().is(FluidTags.WATER) ? 90 : 40; if (s.is(Blocks.SLIME_BLOCK) || s.is(Blocks.HONEY_BLOCK)) paso = 110;
            int luz = s.getLightEmission(); double m = Math.max(R, Math.max(G, B)) / N, k = luz == 0 ? 0 : (.25 + .75 * luz / 15.0) / m; /* la luz se ve mas viva que el dibujo que la da */ R = R / N / Math.max(m, .01); G = G / N / Math.max(m, .01); B = B / N / Math.max(m, .01); R = Math.pow(R, 1.35) * m; G = Math.pow(G, 1.35) * m; B = Math.pow(B, 1.35) * m; N = 1; boolean suyo = Focos.conoce(s); boolean tine = Minecraft.getInstance().getBlockColors().getColor(s, null, null, 0) != -1;
            return new Ficha(junta(r / n, g / n, b / n, paso), junta(R / N * k, G / N * k, B / N * k, c.ordinal()), tine, luz >= 5 && !suyo && !liquido ? luz : 0);
        } catch (RuntimeException e) { return new Ficha(junta(.5, .5, .5, s.canOcclude() ? 255 : 40), 0, false, 0); }
    }
    private static int b8(double v) { return Mth.clamp((int) Math.round(v * 255), 0, 255); }
    private static int junta(double r, double g, double b, int a) { return b8(r) | b8(g) << 8 | b8(b) << 16 | a << 24; }
    /** El tinte del lugar viene en otro orden. */ private static int por(int a, int t) { return (a & 255) * (t >> 16 & 255) / 255 | (a >> 8 & 255) * (t >> 8 & 255) / 255 << 8 | (a >> 16 & 255) * (t & 255) / 255 << 16 | a & 0xFF000000; }
    private static final Set<SoundType> METALES = Set.of(SoundType.METAL, SoundType.COPPER, SoundType.ANVIL, SoundType.LANTERN, SoundType.CHAIN, SoundType.NETHERITE_BLOCK), VIDRIOS = Set.of(SoundType.GLASS, SoundType.AMETHYST, SoundType.AMETHYST_CLUSTER, SoundType.SLIME_BLOCK, SoundType.HONEY_BLOCK), MADERAS = Set.of(SoundType.WOOD, SoundType.LADDER, SoundType.STEM, SoundType.BAMBOO, SoundType.BAMBOO_WOOD, SoundType.CHERRY_WOOD, SoundType.NETHER_WOOD, SoundType.SCAFFOLDING), TIERRAS = Set.of(SoundType.GRAVEL, SoundType.SAND, SoundType.SOUL_SAND, SoundType.SOUL_SOIL, SoundType.MUD, SoundType.ROOTED_DIRT, SoundType.NYLIUM, SoundType.SNOW, SoundType.POWDER_SNOW, SoundType.MOSS);
    static Clase clase(BlockState s) {
        String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); SoundType t = s.getSoundType(); if (s.is(BlockTags.LEAVES)) return Clase.HOJA; if (s.is(BlockTags.WOOL) || s.is(BlockTags.WOOL_CARPETS) || t == SoundType.WOOL) return Clase.TELA; if (METALES.contains(t) && !n.contains("ore")) return Clase.METAL;
        if (VIDRIOS.contains(t) || n.contains("ice")) return n.contains("packed") || n.contains("blue_ice") || n.contains("sea_lantern") ? Clase.PULIDO : Clase.VIDRIO; if (n.contains("polished") || n.contains("smooth") || n.contains("quartz") || n.contains("obsidian") || n.contains("glazed") || n.contains("tiles") || n.contains("purpur")) return Clase.PULIDO;
        if (MADERAS.contains(t)) return Clase.MADERA; if (TIERRAS.contains(t) || s.is(BlockTags.DIRT)) return Clase.TIERRA; if (t == SoundType.GRASS || !s.getFluidState().isEmpty()) return Clase.NADA; return Clase.PIEDRA;
    }
    /** Cuantos pixeles tiene de lado un dibujo de bloque, para leer su relieve al tamano justo. */
    static int grano() { try { return Mth.clamp(Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(Blocks.STONE.defaultBlockState()).contents().width(), 16, 64); } catch (RuntimeException e) { return 16; } }

    // ------------------------------------------------------------------ quien tapa la luz
    /** Los cuerpos cercanos, como bultos: centro desde el ojo y medio ancho, medio alto. */
    static int cuerpos(ClientLevel l, FloatBuffer u, Vec3 o, float pa, int caben) {
        Minecraft m = Minecraft.getInstance(); List<Entity> q = l.getEntities((Entity) null, new AABB(o, o).inflate(20, 10, 20), e -> e instanceof net.minecraft.world.entity.LivingEntity && !e.isSpectator() && !e.isInvisible() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)); q.sort(Comparator.comparingDouble(e -> e.distanceToSqr(o))); int n = 0;
        for (Entity e : q) { if (n >= caben) break; Vec3 p = e.getPosition(pa); float h = e.getBbHeight() / 2, w = Math.max(.12F, e.getBbWidth() * .5F); u.put((float) (p.x - o.x)).put((float) (p.y + h - o.y)).put((float) (p.z - o.z)).put(e == m.player && m.options.getCameraType().isFirstPerson() ? 1 : 0); u.put(1 / w).put(1 / h).put(0).put(0); n++; } return n;
    }
}
