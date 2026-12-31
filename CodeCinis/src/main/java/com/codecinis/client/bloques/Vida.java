package com.codecinis.client.bloques;

import com.codecinis.client.calidad.Topes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.*;
import org.joml.Math;

/**
 * Los bloques sienten. Cada familia responde a su manera cuando la pisan, la golpean, la rompen o la ponen.
 * La familia se reconoce por lo que el bloque suena y por sus etiquetas, no por una lista: un bloque de otro mod tambien queda cubierto.
 * Los granos son cuadrados planos con colores sacados del dibujo del propio bloque.
 */
public final class Vida {
    enum Familia { PASTO, PLANTA, TIERRA, BARRO, ARENA, GRAVA, PIEDRA, PIZARRA, LADRILLO, TRONCO, MADERA, BAMBU, HOJAS, METAL, VIDRIO, HIELO, NIEVE, LANA, AMATISTA, REDSTONE, MENA, INFIERNO, ALMA, SCULK, MUCOSA, MIEL, HONGO, HUESO, CORAL, OBSIDIANA, FIN, LUZ, PRISMARINA }
    private static final int CAE = 0, VUELVE = 1, RESBALA = 2, SUBE = 3, HOJA = 4, SORTIJA = 5, HACIA = 6, CORRE = 7, ORBITA = 8, GOTA = 9, GRIETA = 10, REBOTA = 11, PLOMO = 12;
    private static final int MAX = Topes.GRANOS; private static final float[] D = new float[MAX * 12]; /* x y z  antes(3)  v(3)  origen(3) */ private static final float[] G = new float[MAX * 6]; /* edad vida modo tono lado piso */ private static final int[] C = new int[MAX]; private static final boolean[] B = new boolean[MAX]; private static int n;
    /** De que bloque salio cada grano y que libro se lo lleva. Cero: ninguno. */ private static final long[] DE = new long[MAX]; private static final int[] PARA = new int[MAX]; private static long actual; private static double seguidos; private static long sono;
    private static final RandomSource R = RandomSource.create(); private static final Map<Block, Familia> FAM = new IdentityHashMap<>(); private static final Map<TextureAtlasSprite, int[]> COL = new IdentityHashMap<>(); private static final Map<Integer, double[]> PASOS = new HashMap<>();
    public static long nanos, tic; public static int cuadros, ticks, maximo; static int tope; private static float carga = 1; private static long ultimo; private static BlockPos picando; private static BlockState era; private static int golpes;
    static void olvida() { Huellas.olvida(); FAM.clear(); COL.clear(); turno = null; }

    static Familia de(BlockState s) { return FAM.computeIfAbsent(s.getBlock(), b -> deduce(s)); }
    private static Familia deduce(BlockState s) {
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); SoundType q = s.getSoundType(); Block b = s.getBlock();
        if (id.contains("sculk") || q == SoundType.SCULK) return Familia.SCULK; if (q == SoundType.AMETHYST || q == SoundType.AMETHYST_CLUSTER || id.contains("crystal")) return Familia.AMATISTA; if (id.contains("redstone") || id.contains("repeater") || id.contains("comparator")) return Familia.REDSTONE;
        if (id.endsWith("_ore") || id.equals("ancient_debris") || s.is(net.minecraftforge.common.Tags.Blocks.ORES)) return Familia.MENA; if (s.is(BlockTags.LEAVES)) return Familia.HOJAS; if (id.contains("bamboo") || q == SoundType.BAMBOO || q == SoundType.BAMBOO_WOOD) return Familia.BAMBU; if (s.is(BlockTags.LOGS)) return Familia.TRONCO;
        if (id.contains("soul_s")) return Familia.ALMA; if (id.contains("obsidian") || id.contains("respawn_anchor")) return Familia.OBSIDIANA; if (id.contains("glowstone") || id.contains("shroomlight") || id.contains("lantern") || id.contains("froglight") || id.contains("beacon")) return Familia.LUZ;
        if (id.contains("mushroom") || id.contains("fung") || id.contains("mycelium") || id.contains("wart") || q == SoundType.FUNGUS || q == SoundType.SHROOMLIGHT) return Familia.HONGO; if (id.contains("prismarine") || id.contains("sponge")) return Familia.PRISMARINA; if (q == SoundType.CORAL_BLOCK || id.contains("coral") || id.contains("kelp")) return Familia.CORAL; if (q == SoundType.SLIME_BLOCK) return Familia.MUCOSA; if (q == SoundType.HONEY_BLOCK || id.contains("honey")) return Familia.MIEL;
        if (id.contains("ice")) return Familia.HIELO; if (q == SoundType.GLASS) return Familia.VIDRIO; if (q == SoundType.SNOW || q == SoundType.POWDER_SNOW) return Familia.NIEVE; if (q == SoundType.WOOL) return Familia.LANA; if (q == SoundType.BONE_BLOCK) return Familia.HUESO; if (id.contains("mud") || id.contains("clay") && !id.contains("terra") || q == SoundType.MUD || q == SoundType.PACKED_MUD) return Familia.BARRO;
        if (id.startsWith("end_") || id.contains("purpur") || id.contains("chorus")) return Familia.FIN; if (q == SoundType.NETHERRACK || q == SoundType.NYLIUM || q == SoundType.BASALT || q == SoundType.NETHER_BRICKS || id.contains("magma") || id.contains("blackstone")) return Familia.INFIERNO; if (b instanceof BushBlock || q == SoundType.CROP || q == SoundType.VINE) return Familia.PLANTA;
        if (q == SoundType.GRASS || id.contains("moss")) return Familia.PASTO; if (q == SoundType.SAND || id.contains("powder")) return Familia.ARENA; if (s.is(BlockTags.DIRT) || q == SoundType.ROOTED_DIRT || id.contains("farmland") || id.contains("dirt")) return Familia.TIERRA; if (q == SoundType.GRAVEL) return Familia.GRAVA; if (q == SoundType.METAL || q == SoundType.COPPER || q == SoundType.CHAIN || q == SoundType.ANVIL || q == SoundType.NETHERITE_BLOCK || q == SoundType.LANTERN) return Familia.METAL;
        if (q == SoundType.DEEPSLATE || q == SoundType.DEEPSLATE_BRICKS || q == SoundType.DEEPSLATE_TILES || q == SoundType.POLISHED_DEEPSLATE) return Familia.PIZARRA; if (id.contains("brick") || id.contains("terracotta") || id.contains("concrete")) return Familia.LADRILLO; if (q == SoundType.WOOD || q == SoundType.CHERRY_WOOD || q == SoundType.NETHER_WOOD || q == SoundType.HANGING_SIGN || q == SoundType.LADDER || q == SoundType.SCAFFOLDING) return Familia.MADERA; return Familia.PIEDRA;
    }
    /** Colores del dibujo del bloque, por la cara que se toca y con el tinte del bioma. */
    private static int color(BlockState s, BlockPos p, Direction d) {
        Minecraft mc = Minecraft.getInstance(); var m = mc.getBlockRenderer().getBlockModel(s); var q = m.getQuads(s, d, R); if (q.isEmpty()) q = m.getQuads(s, null, R); if (q.isEmpty()) q = m.getQuads(s, Direction.UP, R); if (q.isEmpty()) q = m.getQuads(s, Direction.NORTH, R); BakedQuad b = q.isEmpty() ? null : q.get(0); TextureAtlasSprite t = b == null ? m.getParticleIcon() : b.getSprite();
        int[] c = COL.computeIfAbsent(t, k -> { int w = k.contents().width(), h = k.contents().height(); int[] o = new int[64]; int i = 0; for (int j = 0; j < 400 && i < 64; j++) { int z = k.getPixelRGBA(0, R.nextInt(w), R.nextInt(h)); if ((z >>> 24) > 60) o[i++] = (z & 255) << 16 | z & 0xFF00 | z >> 16 & 255; } if (i == 0) o[i++] = 0x888888; for (; i < 64; i++) o[i] = o[i % java.lang.Math.max(1, i / 2)]; return o; }); int k = c[R.nextInt(64)];
        if (b != null && b.isTinted()) { int z = mc.getBlockColors().getColor(s, mc.level, p, b.getTintIndex()); if (z != -1) k = (k >> 16 & 255) * (z >> 16 & 255) / 255 << 16 | (k >> 8 & 255) * (z >> 8 & 255) / 255 << 8 | (k & 255) * (z & 255) / 255; } return k;
    }
    private static float luz(BlockPos p) { Level l = Minecraft.getInstance().level; float c = l.getBrightness(LightLayer.SKY, p) * Minecraft.getInstance().level.getSkyDarken(1F), k = java.lang.Math.max(c, l.getBrightness(LightLayer.BLOCK, p)) / 15F; return .22F + .78F * k * k; }
    /** Un grano. Si no cabe mas, no nace: nunca se pasa del tope. */
    private static int nace(int modo, double x, double y, double z, double vx, double vy, double vz, int color, float luz, boolean brilla, float vida, float tam) {
        if (n >= tope) return -1; int i = n++, d = i * 12, g = i * 6; D[d] = D[d + 3] = D[d + 9] = (float) (x - ox); D[d + 1] = D[d + 4] = D[d + 10] = (float) (y - oy); D[d + 2] = D[d + 5] = D[d + 11] = (float) (z - oz); D[d + 6] = (float) vx; D[d + 7] = (float) vy; D[d + 8] = (float) vz; G[g] = 0; G[g + 1] = vida * (.75F + .5F * R.nextFloat()); G[g + 2] = modo; G[g + 3] = R.nextFloat(); G[g + 4] = tam; G[g + 5] = (float) (y - oy);
        if (!brilla) color = (int) ((color >> 16 & 255) * luz) << 16 | (int) ((color >> 8 & 255) * luz) << 8 | (int) ((color & 255) * luz); C[i] = color; B[i] = brilla; DE[i] = actual; PARA[i] = 0; maximo = java.lang.Math.max(maximo, n); return i;
    }
    private static double ox, oy, oz; private static final float PX = 1 / 16F;
    private static double r() { return R.nextDouble() * 2 - 1; } private static int cuanto(float k) { k *= carga * Topes.suelta(Venas.lado > 16); int e = (int) k; return e + (R.nextFloat() < k - e ? 1 : 0); } private static float tam() { return Venas.lado > 16 && R.nextFloat() < .6F ? PX * .5F : PX; } private static int mezcla(int a, int b, float k) { return (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(k, a & 255, b & 255); }

    /** Lo pisan. La fuerza va de 1 (un paso) a 4 (caer de alto). */
    static void pisa(net.minecraft.world.entity.Entity quien, BlockPos p, BlockState s, double x, double z, float f, double qx, double qz) {
        Familia F = de(s); huella(F, p, s, quien, f); double y = p.getY() + s.getShape(Minecraft.getInstance().level, p).max(Direction.Axis.Y); if (Double.isInfinite(y)) y = p.getY() + 1; y += .01; float L = luz(BlockPos.containing(x, y + .2, z)); Direction U = Direction.UP;
        switch (F) {
            case PASTO -> { for (int i = cuanto(2 * f); i-- > 0; ) nace(CAE, x + r() * .15, y, z + r() * .15, -qx * .25 + r() * .02, .05 + .03 * R.nextDouble() * f, -qz * .25 + r() * .02, color(s, p, U), L, false, 18, tam()); }
            case PLANTA -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(HOJA, x + r() * .3, y - .2 * R.nextDouble(), z + r() * .3, r() * .02, .05, r() * .02, color(s, p, null), L, false, 30, tam()); }
            case TIERRA -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(CAE, x + r() * .25, y, z + r() * .25, -qx * .3 + r() * .03, .06 + .04 * R.nextDouble() * f, -qz * .3 + r() * .03, color(s, p, U), L, false, 20, PX); }
            case BARRO -> { for (int i = cuanto(5 * f); i-- > 0; ) nace(GOTA, x + r() * .28, y, z + r() * .28, r() * .02, .07 + .05 * f * R.nextDouble(), r() * .02, color(s, p, U), L, false, 34, PX); }
            case ARENA -> { for (int i = cuanto(3 * f); i-- > 0; ) nace(RESBALA, x + r() * .15, y, z + r() * .15, -qx * .18 + r() * .015, 0, -qz * .18 + r() * .015, color(s, p, U), L, false, 24, tam()); }
            case GRAVA -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(CAE, x + r() * .3, y, z + r() * .3, r() * .06, .07 * f, r() * .06, color(s, p, U), L, false, 18, PX * 1.4F); }
            case PIEDRA, LADRILLO -> { if (f > 1.5F) grieta(p, x, y, z, 3 + (int) f, (int) (5 * f), 0x20242C, L, false, 26); for (int i = cuanto(1.6F * f); i-- > 0; ) nace(CAE, x + r() * .3, y, z + r() * .3, r() * .05, .06, r() * .05, color(s, p, U), L, false, 14, tam()); }
            case PIZARRA -> { for (int i = cuanto(3 * f); i-- > 0; ) nace(PLOMO, x + r() * .4, y + .02 + .05 * R.nextInt(3), z + r() * .4, 0, .05, 0, color(s, p, U), L, false, 16, PX); }
            case TRONCO, MADERA, BAMBU -> { double ty = java.lang.Math.floor((z - java.lang.Math.floor(z)) * 4) / 4 + .125; for (int i = cuanto(5 * f); i-- > 0; ) nace(RESBALA, x + r() * .15, y, java.lang.Math.floor(z) + ty, (R.nextBoolean() ? 1 : -1) * .07 * f, 0, 0, mezcla(color(s, p, U), 0xFFE2A8, .25F), L, false, 14, tam()); }
            case HOJAS -> { for (int i = cuanto(5 * f); i-- > 0; ) nace(HOJA, x + r() * .5, y - 1.02, z + r() * .5, r() * .02, -.01, r() * .02, color(s, p, null), L, false, 60, PX * 1.3F); }
            case METAL -> { for (int i = cuanto(1.5F * f); i-- > 0; ) nace(CAE, x + r() * .2, y, z + r() * .2, r() * .10, .08 + .05 * f, r() * .10, R.nextBoolean() ? 0xFFF3C0 : 0xFFB24A, 1, true, 9, PX * .7F); }
            case VIDRIO -> { double k = R.nextDouble() * .4; for (int i = 0; i < cuanto(8); i++) { int j = nace(GRIETA, p.getX() + k + i * PX, y, p.getZ() + .2 + i * PX, 0, 0, 0, 0xF4FCFF, 1, true, 7, PX); edad(j, -i * .7F); } }
            case HIELO -> grieta(p, x, y, z, 4 + (int) f, (int) (9 * f), 0xF6FDFF, 1, true, 34);
            case NIEVE -> { for (int i = cuanto(6 * f); i-- > 0; ) nace(HOJA, x + r() * .35, y, z + r() * .35, r() * .03, .05 + .03 * f, r() * .03, 0xF2F8FF, L, false, 44, tam()); }
            case LANA -> { for (int i = cuanto(3 * f); i-- > 0; ) nace(SUBE, x + r() * .3, y, z + r() * .3, r() * .006, .012, r() * .006, mezcla(color(s, p, U), 0xFFFFFF, .3F), L, false, 34, tam()); }
            case AMATISTA -> { for (int i = 0; i < cuanto(5 * f); i++) { int j = nace(SUBE, p.getX() + .5 + java.lang.Math.cos(i * 1.257) * .38, y, p.getZ() + .5 + java.lang.Math.sin(i * 1.257) * .38, 0, .035, 0, mezcla(color(s, p, U), 0xF0DCFF, .5F), 1, true, 26, PX); edad(j, -i * 2.5F); } }
            case REDSTONE -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(CORRE, x, y, z, .16, 0, 0, R.nextBoolean() ? 0xFF5A3C : 0xFFB090, 1, true, 30, PX); }
            case MENA -> { for (int i = cuanto(2 * f); i-- > 0; ) nace(CAE, x + r() * .3, y, z + r() * .3, r() * .05, .06, r() * .05, viva(s, p, U), L, false, 14, tam()); }
            case INFIERNO -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(SUBE, x + r() * .35, y, z + r() * .35, r() * .01, .03 + .02 * R.nextDouble(), r() * .01, R.nextInt(3) == 0 ? 0xFFC060 : 0xE8541E, 1, true, 22, tam()); }
            case ALMA -> { for (int i = cuanto(4 * f); i-- > 0; ) { double a = R.nextDouble() * 6.283; nace(VUELVE, x + java.lang.Math.cos(a) * .25, y, z + java.lang.Math.sin(a) * .25, java.lang.Math.cos(a) * .10, .10, java.lang.Math.sin(a) * .10, R.nextInt(3) == 0 ? 0xD0FFFF : 0x4FB8C8, 1, true, 34, PX); } }
            case SCULK -> { for (int i = cuanto(6 * f); i-- > 0; ) { double a = R.nextDouble() * 6.283, d = 1.2 + 1.6 * R.nextDouble(); nace(HACIA, x + java.lang.Math.cos(a) * d, y, z + java.lang.Math.sin(a) * d, .07, 0, 0, R.nextInt(3) == 0 ? 0xB8FFFF : 0x2FB6C4, 1, true, 40, PX); } }
            case MUCOSA -> { for (int i = cuanto(6 * f); i-- > 0; ) { double a = R.nextDouble() * 6.283; nace(REBOTA, x + java.lang.Math.cos(a) * .3, y, z + java.lang.Math.sin(a) * .3, java.lang.Math.cos(a) * .03, .16 * java.lang.Math.min(f, 2), java.lang.Math.sin(a) * .03, color(s, p, U), L, false, 40, PX * 1.3F); } }
            case MIEL -> { for (int i = cuanto(5 * f); i-- > 0; ) nace(GOTA, x + r() * .3, y, z + r() * .3, 0, .035, 0, color(s, p, U), 1, false, 50, PX); }
            case HONGO -> { for (int i = cuanto(6 * f); i-- > 0; ) nace(SUBE, x + r() * .4, y, z + r() * .4, r() * .012, .014 + .012 * R.nextDouble(), r() * .012, mezcla(color(s, p, U), 0xFFF0D0, .45F), L, false, 60, PX * .7F); }
            case HUESO -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(PLOMO, x + r() * .3, y, z + r() * .3, r() * .03, .07, r() * .03, 0xEFE9D4, L, false, 20, tam()); }
            case CORAL, PRISMARINA -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(SUBE, x + r() * .35, y, z + r() * .35, 0, .03, 0, mezcla(color(s, p, U), 0xD8FFFF, .5F), L, false, 32, tam()); }
            case OBSIDIANA -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(GOTA, x + r() * .35, y, z + r() * .35, 0, .04, 0, R.nextInt(3) == 0 ? 0xC48AFF : 0x5A2A9A, 1, true, 36, tam()); }
            case FIN -> { for (int i = cuanto(4 * f); i-- > 0; ) { int j = nace(REBOTA, x + r() * .35, y, z + r() * .35, r() * .01, .055, r() * .01, color(s, p, U), L, false, 60, tam()); if (j >= 0) G[j * 6 + 3] = 2; } }
            case LUZ -> { for (int i = cuanto(4 * f); i-- > 0; ) nace(ORBITA, x, y + .1 + .3 * R.nextDouble(), z, .3 + .25 * R.nextDouble(), 0, .16, mezcla(color(s, p, U), 0xFFFFFF, .3F), 1, true, 40, tam()); }
        }
    }
    private static void edad(int i, float e) { if (i >= 0) G[i * 6] = e; }
    /** De una mena, solo los pixeles que no son piedra. */
    private static int viva(BlockState s, BlockPos p, Direction d) { int c = 0, m = -1; for (int i = 0; i < 6; i++) { int k = color(s, p, d), a = k >> 16 & 255, b = k >> 8 & 255, e = k & 255, z = java.lang.Math.max(a, java.lang.Math.max(b, e)) - java.lang.Math.min(a, java.lang.Math.min(b, e)); if (z > m) { m = z; c = k; } } return c; }
    /** La raja camina pixel a pixel por la cara y despues se cierra. */
    private static void grieta(BlockPos p, double x, double y, double z, int ramas, int largo, int color, float L, boolean brilla, float vida) { ramas = cuanto(ramas); double a0 = R.nextDouble() * 6.283; for (int r = 0; r < ramas; r++) { double a = a0 + r * 6.283 / ramas, X = java.lang.Math.floor(x * 16) / 16 + PX / 2, Z = java.lang.Math.floor(z * 16) / 16 + PX / 2; for (int i = 0; i < largo; i++) { a += r() * .7; if (java.lang.Math.abs(java.lang.Math.cos(a)) > java.lang.Math.abs(java.lang.Math.sin(a))) X += java.lang.Math.signum(java.lang.Math.cos(a)) * PX; else Z += java.lang.Math.signum(java.lang.Math.sin(a)) * PX; if (!Minecraft.getInstance().level.getBlockState(BlockPos.containing(X, y - .1, Z)).isSolid()) break; edad(nace(GRIETA, X, y, Z, 0, 0, 0, i % 4 == 0 ? mezcla(color, 0xFFFFFF, .4F) : color, L, brilla, vida, PX), -i * .8F); } } }

    /** Una capa delgada, como la nieve caida, tambien se marca. Lo que cruje por dentro sigue en lo que suena, no en anillos. */
    private static void huella(Familia F, BlockPos p, BlockState s, net.minecraft.world.entity.Entity q, float f) { var c = s.getShape(Minecraft.getInstance().level, p); double y = c.isEmpty() ? 0 : c.max(Direction.Axis.Y); if (y < .1 && !(s.getBlock() instanceof SnowLayerBlock) || F == Familia.PLANTA || F == Familia.REDSTONE) return; Huellas.deja(F, p, s, q, p.getY() + java.lang.Math.max(y, .125), f); }
    /** La piel del bloque responde: pixeles de su misma grilla que se encienden o se hunden, con un dibujo distinto por familia. */
    private static void marca(Familia F, BlockPos p, BlockState s, Vec3 h, Direction d, float f, float L) {
        int patron, tinte, vida = 12; float claro = .38F; boolean b = false;
        switch (F) {
            case PASTO, HOJAS -> { patron = 0; tinte = 0xF4FFC0; vida = 15; } case ARENA, NIEVE -> { patron = 0; tinte = 0x3A2C18; claro = F == Familia.NIEVE ? .22F : .46F; vida = 28; } case TIERRA, GRAVA, BARRO -> { patron = 5; tinte = 0x140C08; claro = .58F; vida = 26; }
            case PIEDRA, PIZARRA, LADRILLO -> { patron = 4; tinte = 0x101216; claro = .68F; vida = 22; } case HUESO, FIN -> { patron = 5; tinte = 0xFFFFFF; vida = 18; } case MADERA, BAMBU, TRONCO -> { patron = 1; tinte = 0xFFE9B8; claro = .42F; }
            case METAL -> { patron = 3; tinte = 0xFFFFFF; claro = .75F; vida = 6; b = true; } case VIDRIO -> { patron = 2; tinte = 0xFFFFFF; claro = .9F; vida = 6; b = true; } case HIELO -> { patron = 4; tinte = 0xFFFFFF; claro = .9F; vida = 24; b = true; }
            case LANA, HONGO -> { patron = 5; tinte = 0xFFF4E0; claro = .3F; vida = 22; } case AMATISTA -> { patron = 7; tinte = 0xF4DCFF; claro = .7F; vida = 14; b = true; } case REDSTONE -> { patron = 6; tinte = 0xFFC8A8; claro = .7F; vida = 10; b = true; }
            case MENA -> { patron = 4; tinte = 0xFFFFFF; claro = .25F; } case INFIERNO -> { patron = 4; tinte = 0xFF8A2C; claro = .85F; vida = 20; b = true; } case ALMA -> { patron = 8; tinte = 0x7FE6F2; claro = .75F; vida = 16; b = true; } case SCULK -> { patron = 9; tinte = 0x4FE8F0; claro = .85F; vida = 14; b = true; }
            case MUCOSA, MIEL -> { patron = 3; tinte = 0xFFFFE0; claro = .35F; vida = F == Familia.MIEL ? 22 : 10; } case CORAL, PRISMARINA -> { patron = 0; tinte = 0xD8FFFF; claro = .5F; vida = 14; } case OBSIDIANA -> { patron = 4; tinte = 0xA45CF0; claro = .8F; vida = 26; b = true; } case LUZ -> { patron = 7; tinte = 0xFFFFFF; claro = .6F; vida = 18; b = true; } default -> { return; }
        }
        Direction.Axis e = d.getAxis(); int ux = e == Direction.Axis.X ? 0 : 1, uz = e == Direction.Axis.X ? 1 : 0, vy = e == Direction.Axis.Y ? 0 : 1, vz = e == Direction.Axis.Y ? 1 : 0; double X = java.lang.Math.floor(h.x * 16) / 16 + PX / 2, Y = java.lang.Math.floor(h.y * 16) / 16 + PX / 2, Z = java.lang.Math.floor(h.z * 16) / 16 + PX / 2; if (e == Direction.Axis.X) X = h.x + d.getStepX() * .006; if (e == Direction.Axis.Y) Y = h.y + d.getStepY() * .006; if (e == Direction.Axis.Z) Z = h.z + d.getStepZ() * .006;
        int r = java.lang.Math.round(11 * f), cod = e == Direction.Axis.X ? 1 : e == Direction.Axis.Y ? 2 : 3; float dens = carga * (Venas.lado > 16 ? 1 : .6F);
        if (patron == 4 || patron == 6) { int m = java.lang.Math.max(2, java.lang.Math.round(4 * f)); for (int q = 0; q < m; q++) { int u = 0, v = 0, dir = R.nextInt(4), pr = dir; for (int i = 0; i < r; i++) { if (R.nextInt(patron == 6 ? 4 : 2) == 0) pr = patron == 6 ? (R.nextBoolean() ? dir : (dir + 1) % 4) : (dir + R.nextInt(3) + 3) % 4; u += pr == 0 ? 1 : pr == 2 ? -1 : 0; v += pr == 1 ? 1 : pr == 3 ? -1 : 0; punto(p, s, d, X + u * ux * PX, Y + v * vy * PX, Z + (u * uz + v * vz) * PX, cod, tinte, claro, L, b, vida, i * .5F); } } return; }
        for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
            double q = java.lang.Math.sqrt(u * u + v * v); if (q > r) continue; int c = java.lang.Math.max(java.lang.Math.abs(u), java.lang.Math.abs(v)); float t; boolean si; int z = (u * 73856093 ^ v * 19349663) >>> 3 & 7;
            switch (patron) { case 0 -> { int k = (int) java.lang.Math.round(q); si = (k == 4 || k == 8 || k == 12 || k == 16) && z < 6; t = (float) q * .8F; } case 1 -> { si = (v == 0 || v == 2 && z < 4 || v == -3 && z < 3) && java.lang.Math.abs(u) <= r - java.lang.Math.abs(v); t = java.lang.Math.abs(u) * .45F; } case 2 -> { si = (u + v & 15) < 2 && z < 7; t = (u - v + 2 * r) * .16F; } case 3 -> { si = c == r - 1 || c == r / 2 && z < 5; t = (r - c) * .3F + (c == r - 1 ? 2 : 0); } case 5 -> { si = z == 0 && q > 1; t = (float) q * .4F; } case 7 -> { int A = java.lang.Math.floorDiv(u, 3), B1 = java.lang.Math.floorDiv(v, 3); si = ((A * 7 + B1 * 13 + golpes) & 3) == 0 && java.lang.Math.floorMod(u, 3) < 2 && java.lang.Math.floorMod(v, 3) < 2; t = (float) q * .9F; } case 8 -> { int k = (int) java.lang.Math.round(q); si = k == r - 1 || k == r - 4 && z < 4; t = (r - k) * 1.2F; } default -> { si = (u == 0 || v == 0 || u == v || u == -v) && q > 2 && z < 6; t = (float) (r - q) * .9F; } }
            if (si && R.nextFloat() < dens) punto(p, s, d, X + u * ux * PX, Y + v * vy * PX, Z + (u * uz + v * vz) * PX, cod, tinte, claro, L, b, vida, t); }
    }
    private static void punto(BlockPos p, BlockState s, Direction d, double x, double y, double z, int cod, int tinte, float claro, float L, boolean b, float vida, float espera) { BlockPos q = BlockPos.containing(x - d.getStepX() * .05, y - d.getStepY() * .05, z - d.getStepZ() * .05); if (!q.equals(p)) { var l = Minecraft.getInstance().level; BlockState w = l.getBlockState(q); if (!w.isSolid() && w.getBlock() != s.getBlock() || l.getBlockState(q.relative(d)).isSolid()) return; if (de(w) != de(s)) return; } int i = nace(GRIETA, x, y, z, cod, 0, 0, mezcla(color(s, p, d), tinte, claro), L, b, vida, PX); edad(i, -espera); }

    /** Lo golpean, en el punto y la cara donde cae el golpe. */
    static void golpea(BlockPos p, BlockState s, Vec3 h, Direction d) {
        Familia F = de(s); double x = h.x + d.getStepX() * .02, y = h.y + d.getStepY() * .02, z = h.z + d.getStepZ() * .02, nx = d.getStepX(), ny = d.getStepY(), nz = d.getStepZ(); float L = luz(p.relative(d)); golpes++; marca(F, p, s, h, d, .8F, L);
        switch (F) {
            case TRONCO -> sortija(p, s, L);
            case HOJAS, PLANTA -> { for (int i = cuanto(4); i-- > 0; ) nace(HOJA, x + r() * .3, y + r() * .3, z + r() * .3, nx * .04 + r() * .02, 0, nz * .04 + r() * .02, color(s, p, null), L, false, 60, PX * 1.3F); }
            case METAL -> { for (int i = cuanto(7); i-- > 0; ) nace(CAE, x, y, z, nx * .16 + r() * .10, ny * .16 + .08 + r() * .08, nz * .16 + r() * .10, R.nextInt(3) == 0 ? 0xFFFFFF : R.nextBoolean() ? 0xFFE08A : 0xFF9632, 1, true, 14, PX * .7F); }
            case MENA -> { for (int i = cuanto(4); i-- > 0; ) nace(CAE, x, y, z, nx * .10 + r() * .07, ny * .10 + .08, nz * .10 + r() * .07, mezcla(viva(s, p, d), 0xFFFFFF, R.nextFloat() * .4F), 1, true, 20, PX); }
            case AMATISTA -> { for (int i = cuanto(5); i-- > 0; ) nace(SUBE, x + r() * .2, y + r() * .2, z + r() * .2, nx * .02, .02 + golpes % 5 * .012, nz * .02, mezcla(color(s, p, d), 0xF0DCFF, .5F), 1, true, 24, PX); }
            case REDSTONE -> { for (int i = cuanto(5); i-- > 0; ) nace(CAE, x, y, z, nx * .10 + r() * .12, .05 + r() * .10, nz * .10 + r() * .12, R.nextBoolean() ? 0xFF5A3C : 0xFFC0A8, 1, true, 9, PX * .7F); }
            case SCULK -> { var q = Minecraft.getInstance().player; for (int i = cuanto(5); i-- > 0; ) nace(VUELVE, x + r() * .3, y + r() * .3, z + r() * .3, (q.getX() - x) * .10, .04, (q.getZ() - z) * .10, R.nextInt(3) == 0 ? 0xB8FFFF : 0x2FB6C4, 1, true, 26, PX); }
            case VIDRIO, HIELO -> { for (int i = cuanto(4); i-- > 0; ) nace(CAE, x, y, z, nx * .08 + r() * .05, .06, nz * .08 + r() * .05, 0xE8FAFF, 1, true, 14, tam()); }
            case INFIERNO, OBSIDIANA -> { boolean o = F == Familia.OBSIDIANA; for (int i = cuanto(5); i-- > 0; ) nace(o ? GOTA : SUBE, x + r() * .2, y + r() * .2, z + r() * .2, nx * .03, .03, nz * .03, o ? 0xA45CF0 : R.nextInt(3) == 0 ? 0xFFC060 : 0xE8541E, 1, true, 24, tam()); }
            case ARENA -> { for (int i = cuanto(7); i-- > 0; ) nace(GOTA, x + r() * .3, y + r() * .1, z + r() * .3, nx * .02, 0, nz * .02, color(s, p, d), L, false, 24, tam()); }
            case MUCOSA, MIEL, BARRO -> { for (int i = cuanto(5); i-- > 0; ) nace(VUELVE, x + r() * .1, y + r() * .1, z + r() * .1, nx * .16 + r() * .05, ny * .16 + r() * .05, nz * .16 + r() * .05, color(s, p, d), L, false, 26, PX); }
            default -> { for (int i = cuanto(4); i-- > 0; ) nace(F == Familia.PIZARRA || F == Familia.HUESO ? PLOMO : CAE, x + r() * .1, y + r() * .1, z + r() * .1, nx * .08 + r() * .06, ny * .08 + .06, nz * .08 + r() * .06, color(s, p, d), L, false, 18, tam()); }
        }
    }
    /** El golpe se siente en todo el arbol: un anillo claro sube por el tronco. */
    private static void sortija(BlockPos p, BlockState s, float L) { int k = Venas.lado > 16 ? 28 : 16; for (int i = 0; i < k * carga; i++) { double t = i * 4.0 / k; int q = (int) t; double u = t - q - .5; double X = q == 0 ? u : q == 1 ? .51 : q == 2 ? -u : -.51, Z = q == 0 ? -.51 : q == 1 ? u : q == 2 ? .51 : -u; nace(SORTIJA, p.getX() + .5 + X, p.getY() + .5, p.getZ() + .5 + Z, 0, .16, 0, mezcla(color(s, p, Direction.NORTH), 0xFFE2A8, .65F), java.lang.Math.min(1, L + .25F), false, 34, PX); } }
    private static int modo(Familia F) { return switch (F) { case PASTO, TIERRA, PIEDRA, LADRILLO, GRAVA, METAL, REDSTONE, VIDRIO, HIELO, MADERA, BAMBU, TRONCO, MENA -> CAE; case PIZARRA, HUESO -> PLOMO; case HOJAS, PLANTA, NIEVE -> HOJA; case ARENA, BARRO, MIEL, OBSIDIANA -> GOTA; case AMATISTA, INFIERNO, LANA, HONGO, CORAL, PRISMARINA -> SUBE; case ALMA -> SUBE; case SCULK -> HACIA; case MUCOSA, FIN -> REBOTA; case LUZ -> ORBITA; }; }
    /** Mientras se pica, la cara pierde sus pixeles de a uno: donde el dibujo del desgaste abre un hueco, ese mismo pixel se suelta y cae. */
    private static void desgasta(BlockPos p, BlockState s, Direction d, int desde, int hasta) {
        int[][] q = lugares(); if (q == null) return; Familia F = de(s); int modo = F == Familia.LUZ || F == Familia.SCULK || F == Familia.MUCOSA ? CAE : modo(F); float L = luz(p.relative(d)); var caja = s.getShape(Minecraft.getInstance().level, p); if (caja.isEmpty()) return; var c = caja.bounds(); actual = p.asLong();
        Vector3f o = celda(0, 0, 0, d), ex = celda(1, 0, 0, d).sub(o), ey = celda(0, 1, 0, d).sub(o), ez = celda(0, 0, 1, d).sub(o); double quien = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? c.max(d.getAxis()) : c.min(d.getAxis());
        for (int e = java.lang.Math.max(0, desde + 1); e <= hasta && e < 10; e++) { int[] z = q[e]; int van = java.lang.Math.min(z.length, cuanto(13)); for (int k = 0, i = z.length == 0 ? 0 : R.nextInt(z.length); k < van; k++, i = (i + 1) % z.length) {
            float u = (z[i] % 16 + .5F) / 16, v = (z[i] / 16 + .5F) / 16; double[] a = {quien, quien, quien}; for (int j = 0; j < 3; j++) { if (d.getAxis().ordinal() == j) continue; Vector3f w = j == 0 ? ex : j == 1 ? ey : ez; double t = java.lang.Math.abs(w.x) > .5 ? (u - o.x) / w.x : (v - o.y) / w.y; a[j] = t - java.lang.Math.floor(t); }
            if (a[0] < c.minX - .01 || a[0] > c.maxX + .01 || a[1] < c.minY - .01 || a[1] > c.maxY + .01 || a[2] < c.minZ - .01 || a[2] > c.maxZ + .01) continue; double f = modo == GOTA ? .012 : .035 + .02 * R.nextDouble();
            int j = nace(modo, p.getX() + a[0] + d.getStepX() * .03, p.getY() + a[1] + d.getStepY() * .03, p.getZ() + a[2] + d.getStepZ() * .03, d.getStepX() * f + r() * .012, d.getStepY() * f + (modo == GOTA ? 0 : .02), d.getStepZ() * f + r() * .012, F == Familia.MENA && R.nextInt(3) == 0 ? viva(s, p, d) : color(s, p, d), L, false, modo == HOJA ? 50 : 26, PX * 1.15F); if (j >= 0) { G[j * 6] = -R.nextInt(4); G[j * 6 + 5] = (float) (p.getY() + .02 - oy); }
        } }
        actual = 0;
    }
    /** Donde cae ese punto del bloque en el dibujo del desgaste. Es la misma cuenta que hace Minecraft al pintarlo. */
    private static Vector3f celda(float x, float y, float z, Direction d) { Vector3f v = new Vector3f(x, y, z); v.rotateY((float) java.lang.Math.PI); v.rotateX((float) (-java.lang.Math.PI / 2)); v.rotate(d.getRotation()); return new Vector3f(-v.x, -v.y, 0); }
    private static int[][] turno;
    private static int[][] lugares() {
        if (turno != null) return turno.length == 0 ? null : turno; turno = new int[0][]; var q = Minecraft.getInstance().getResourceManager().getResource(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("codecinis", "desgaste.txt")); if (q.isEmpty()) return null;
        try (var b = q.get().openAsReader()) { List<List<Integer>> l = new ArrayList<>(); for (int i = 0; i < 10; i++) l.add(new ArrayList<>()); int y = 0; for (String f; (f = b.readLine()) != null && y < 16; ) { if (f.startsWith("#") || f.length() < 16) continue; for (int x = 0; x < 16; x++) { int e = Character.digit(f.charAt(x), 16); if (e < 10) l.get(e).add(y * 16 + x); } y++; } turno = l.stream().map(k -> k.stream().mapToInt(Integer::intValue).toArray()).toArray(int[][]::new); return turno; } catch (java.io.IOException e) { return null; }
    }
    private static int etapa = -1;

    /** Se rompe: el bloque entero se suelta en granos, con el modo de su familia. */
    static void rompe(BlockPos p, BlockState s) {
        if (!Gusto.BLOQUES.si() || s.isAir()) return; if (tope == 0) tope = Topes.granos(false); if (n == 0) { ox = p.getX(); oy = p.getY(); oz = p.getZ(); }
        // picando rapido, cada bloque suelta menos: el total casi no cambia
        seguidos = java.lang.Math.min(10, seguidos + 1); float menos = (float) java.lang.Math.max(.2, 1 / (1 + .5 * (seguidos - 1))); actual = p.asLong();
        Familia F = de(s); float L = luz(p); for (Direction d : Direction.values()) L = java.lang.Math.max(L, luz(p.relative(d))); int modo = modo(F);
        boolean b = switch (F) { case AMATISTA, INFIERNO, ALMA, SCULK, LUZ, REDSTONE -> true; default -> false; }; int c = switch (F) { case INFIERNO -> 0xF07A28; case ALMA -> 0x5FD8E8; case SCULK -> 0x2FB6C4; default -> -1; };
        for (int i = java.lang.Math.max(6, cuanto((F == Familia.HOJAS ? 34 : 60) * menos)); i-- > 0; ) { double x = p.getX() + .1 + .8 * R.nextDouble(), y = p.getY() + .1 + .8 * R.nextDouble(), z = p.getZ() + .1 + .8 * R.nextDouble(); int k = F == Familia.MENA && R.nextInt(3) > 0 ? viva(s, p, Direction.UP) : color(s, p, R.nextInt(4) == 0 ? Direction.UP : Direction.NORTH); if (c >= 0) k = mezcla(k, c, .4F + .5F * R.nextFloat()); double a = modo == ORBITA ? .5 : modo == HACIA ? .09 : (x - p.getX() - .5) * .12, v = modo == SUBE ? .025 + .02 * R.nextDouble() : modo == HOJA ? .02 : modo == GOTA ? 0 : .08 + .06 * R.nextDouble(); int j = nace(modo, x, y, z, a, v, modo == ORBITA ? .14 : (z - p.getZ() - .5) * .12, k, L, b || F == Familia.MENA && k != 0 && R.nextInt(3) == 0, modo == HOJA ? 60 : 34, R.nextInt(3) == 0 ? tam() : PX * 1.25F); if (j >= 0) { G[j * 6 + 5] = (float) (p.getY() + .02 - oy); /* se deshace desde arriba */ G[j * 6] = -(float) java.lang.Math.floor((1 - (y - p.getY())) * 4); } }
        actual = 0;
    }
    /** Al ponerlo, el borde se asienta: los granos llegan desde afuera y calzan. */
    static void pone(BlockPos p, BlockState s) { float L = luz(p.above()); for (int i = cuanto(14); i-- > 0; ) { double a = R.nextDouble() * 4; int q = (int) a; double u = a - q - .5, X = q == 0 ? u : q == 1 ? .52 : q == 2 ? -u : -.52, Z = q == 0 ? -.52 : q == 1 ? u : q == 2 ? .52 : -u, x = p.getX() + .5 + X, z = p.getZ() + .5 + Z, y = p.getY() + R.nextInt(16) * PX; int j = nace(VUELVE, x, y, z, 0, 0, 0, color(s, p, Direction.NORTH), L, false, 13, tam()); if (j >= 0) { D[j * 12] = D[j * 12 + 3] += X * .7F; D[j * 12 + 2] = D[j * 12 + 5] += Z * .7F; D[j * 12 + 1] = D[j * 12 + 4] += .1F; } } }
    /** Con la herramienta que corresponde en la mano, la mena que ya se ve suelta un destello. Nunca una tapada: no regala nada. */
    private static void menas(Minecraft mc) {
        var j = mc.player; if (j.getMainHandItem().isEmpty()) return; for (int i = 0; i < 24; i++) { BlockPos p = j.blockPosition().offset(R.nextInt(13) - 6, R.nextInt(9) - 4, R.nextInt(13) - 6); BlockState s = mc.level.getBlockState(p); if (s.isAir() || de(s) != Familia.MENA || !j.getMainHandItem().isCorrectToolForDrops(s)) continue; Direction d = Direction.values()[R.nextInt(6)]; if (!Block.shouldRenderFace(s, mc.level, p, d, p.relative(d))) continue;
            double u = R.nextInt(16) * PX + PX / 2, v = R.nextInt(16) * PX + PX / 2, x = p.getX() + (d.getAxis() == Direction.Axis.X ? d.getStepX() > 0 ? 1.01 : -.01 : u), y = p.getY() + (d.getAxis() == Direction.Axis.Y ? d.getStepY() > 0 ? 1.01 : -.01 : v), z = p.getZ() + (d.getAxis() == Direction.Axis.Z ? d.getStepZ() > 0 ? 1.01 : -.01 : d.getAxis() == Direction.Axis.X ? u : v); var h = mc.level.clip(new ClipContext(j.getEyePosition(), new Vec3(x, y, z), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, j)); if (h.getType() != HitResult.Type.MISS && !h.getBlockPos().equals(p)) continue; int c = mezcla(viva(s, p, d), 0xFFFFFF, .5F); for (int k = 0; k < 5; k++) edad(nace(GRIETA, x + (d.getAxis() == Direction.Axis.X ? 0 : k == 1 ? PX : k == 2 ? -PX : 0), y + (k == 3 ? PX : k == 4 ? -PX : 0), z + (d.getAxis() != Direction.Axis.X ? 0 : k == 1 ? PX : k == 2 ? -PX : 0), 0, 0, 0, k == 0 ? 0xFFFFFF : c, 1, true, 7, PX), k == 0 ? 0 : -3); return; }
    }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) { n = 0; PASOS.clear(); era = null; return; } if (mc.isPaused()) return; seguidos = java.lang.Math.max(0, seguidos - .25); if (!Gusto.BLOQUES.si()) { n = 0; PASOS.clear(); return; } long t0 = System.nanoTime(); Venas.lee(); tope = Topes.granos(Venas.lado > 16); double oye = Topes.pasos(); oye *= oye; if (n == 0) { ox = java.lang.Math.floor(mc.player.getX()); oy = java.lang.Math.floor(mc.player.getY()); oz = java.lang.Math.floor(mc.player.getZ()); }
        // pasos y caidas: el jugador y los vivos que esten cerca
        for (var q : mc.level.entitiesForRendering()) { if (!(q instanceof LivingEntity v) || q.distanceToSqr(mc.player) > oye || v.isSpectator() || v.isInvisible()) continue; /* primero lo que casi siempre descarta */ double[] a = PASOS.get(q.getId()); if (a == null) PASOS.put(q.getId(), a = new double[]{q.getX(), q.getZ(), 0, 0, q.getY()}); double dx = q.getX() - a[0], dz = q.getZ() - a[1], dd = java.lang.Math.sqrt(dx * dx + dz * dz); a[2] += dd; a[0] = q.getX(); a[1] = q.getZ(); boolean cae = a[3] == 0 && q.onGround(); if (!q.onGround() && q.getY() > a[4]) a[4] = q.getY(); double alto = a[4] - q.getY(); a[3] = q.onGround() ? 1 : 0;
            if (q.onGround()) { a[4] = q.getY(); if (cae && alto > 1.2 || a[2] > (q.isSprinting() ? 1.3 : 1.05)) { a[2] = 0; if (q.isShiftKeyDown()) continue; BlockPos p = q.getOnPosLegacy(); BlockState s = mc.level.getBlockState(p); BlockState m = mc.level.getBlockState(q.blockPosition()); if (!s.isAir()) pisa(q, p, s, q.getX(), q.getZ(), cae && alto > 1.2 ? (float) Mth.clamp(1 + alto * .35, 1.4, 4) : q.isSprinting() ? 1.25F : 1, dx, dz); if (!m.isAir() && m.getFluidState().isEmpty()) { Familia f = de(m); if (f == Familia.PLANTA || f == Familia.NIEVE || f == Familia.REDSTONE || f == Familia.LANA) pisa(q, q.blockPosition(), m, q.getX(), q.getZ(), 1, dx, dz); } } } }
        if (mc.level.getGameTime() % 200 == 0) PASOS.keySet().removeIf(k -> mc.level.getEntity(k) == null);
        // golpes: mientras se pica. Romper lo avisa el propio bloque, lo rompa quien lo rompa
        if (picando != null && era != null && mc.level.getBlockState(picando).isAir()) { era = null; picando = null; etapa = -1; }
        if (mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && mc.screen == null && !mc.player.isSpectator()) { BlockState s = mc.level.getBlockState(h.getBlockPos()); if (!s.isAir()) { if (!h.getBlockPos().equals(picando)) { golpes = 0; etapa = -1; } picando = h.getBlockPos().immutable(); era = s; if (mc.level.getGameTime() % 5 == 0) golpea(picando, s, h.getLocation(), h.getDirection()); int et = mc.gameMode == null ? -1 : mc.gameMode.getDestroyStage(); if (et < etapa) etapa = -1; if (et > etapa) { desgasta(picando, s, h.getDirection(), etapa, et); etapa = et; } } } else etapa = -1;
        if (!puestos.isEmpty()) { for (Iterator<BlockPos> i = puestos.iterator(); i.hasNext(); ) { BlockPos p = i.next(); BlockState s = mc.level.getBlockState(p); if (!s.isAir() && s.getFluidState().isEmpty()) pone(p, s); i.remove(); } }
        if (mc.level.getGameTime() % 6 == 0) menas(mc);
        mueve(mc); tic += System.nanoTime() - t0; ticks++;
    }
    private static final List<BlockPos> puestos = new ArrayList<>();
    @SubscribeEvent public static void alUsar(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) { if (e.getLevel().isClientSide && Gusto.BLOQUES.si() && e.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem) { BlockPos p = e.getPos(); if (!e.getLevel().getBlockState(p).canBeReplaced()) p = p.relative(e.getFace()); if (e.getLevel().getBlockState(p).canBeReplaced()) puestos.add(p); } }
    private static void mueve(Minecraft mc) {
        for (int i = 0; i < n; i++) {
            int d = i * 12, g = i * 6; float t = G[g]++; if (t < 0) continue; if (t >= G[g + 1]) { int u = --n; if (u != i) { System.arraycopy(D, u * 12, D, d, 12); System.arraycopy(G, u * 6, G, g, 6); C[i] = C[u]; B[i] = B[u]; DE[i] = DE[u]; PARA[i] = PARA[u]; } i--; continue; }
            float x = D[d], y = D[d + 1], z = D[d + 2], vx = D[d + 6], vy = D[d + 7], vz = D[d + 8], s = G[g + 3], piso = G[g + 5]; D[d + 3] = x; D[d + 4] = y; D[d + 5] = z;
            if (PARA[i] != 0 && t >= 3 + s * 4) { vaAlLibro(mc, i, d, g, x, y, z); continue; }
            switch ((int) G[g + 2]) {
                case CAE -> { vy -= .035F; x += vx; y += vy; z += vz; if (y < piso && vy < 0) if (s < .5F && t < 12) { y = piso; vy *= -.45F; vx *= .6F; vz *= .6F; } else if (y < piso - .9F) G[g] = 999; }
                case PLOMO -> { vy -= .06F; x += vx; y += vy; z += vz; if (y < piso && vy < 0) { y = piso; vx = vy = vz = 0; } }
                case VUELVE -> { vx += (D[d + 9] - x) * .06F; vy += (D[d + 10] - y) * .06F; vz += (D[d + 11] - z) * .06F; vx *= .84F; vy *= .84F; vz *= .84F; x += vx; y += vy; z += vz; }
                case RESBALA -> { x += vx; z += vz; vx *= .90F; vz *= .90F; if (((int) t & 3) == 0 && !mc.level.getBlockState(BlockPos.containing(x + ox, y + oy - .1, z + oz)).isSolid()) vy -= .06F; y += vy; }
                case SUBE -> { x += vx; z += vz; if (((int) t & 1) == 0) y += vy * 2; vy *= .985F; }
                case HOJA -> { vy = java.lang.Math.max(vy - .006F, -.035F); x += vx + Mth.sin(t * .22F + s * 6.28F) * .025F; z += vz + Mth.cos(t * .19F + s * 6.28F) * .02F; y += vy; vx *= .95F; vz *= .95F; if (y < piso - 6) G[g] = 999; if (((int) t & 3) == 0 && vy < 0 && mc.level.getBlockState(BlockPos.containing(x + ox, y + oy, z + oz)).isSolid()) { D[d + 6] = D[d + 8] = 0; G[g + 2] = GRIETA; } }
                case SORTIJA -> { y += vy; if (((int) (t * vy + .5F)) != ((int) ((t - 1) * vy + .5F))) { BlockPos p = BlockPos.containing(D[d + 9] + ox + java.lang.Math.signum(0), y + oy, D[d + 11] + oz); boolean hay = false; for (int a = -1; a <= 1 && !hay; a++) for (int b = -1; b <= 1; b++) if (mc.level.getBlockState(BlockPos.containing(D[d + 9] + ox + a * .05, y + oy, D[d + 11] + oz + b * .05)).is(BlockTags.LOGS)) { hay = true; break; } if (!hay) G[g] = 999; } }
                case HACIA -> { double qx = mc.player.getX() - ox - x, qz = mc.player.getZ() - oz - z, m = java.lang.Math.sqrt(qx * qx + qz * qz); if (m < .3) G[g] = 999; else { x += qx / m * vx; z += qz / m * vx; } if (y > piso) y = java.lang.Math.max(piso, y - .1F); }
                case CORRE -> { corre(mc, i, d); x = D[d]; y = D[d + 1]; z = D[d + 2]; vx = D[d + 6]; vy = D[d + 7]; vz = D[d + 8]; }
                case ORBITA -> { float a = s * 6.283F + t * .16F, r0 = vx * (.4F + .6F * java.lang.Math.min(1, t / 8)); x = D[d + 9] + Mth.cos(a) * r0; z = D[d + 11] + Mth.sin(a) * r0; y += .006F; }
                case GOTA -> { if (t > 5 + s * 8) vy -= .008F; else vy *= .7F; x += vx; z += vz; vx *= .85F; vz *= .85F; y += vy; if (y < piso - .02F) y = java.lang.Math.min(piso - .02F, y); if (y < piso - .9F) G[g] = 999; }
                case REBOTA -> { boolean fin = s > 1.5F; vy -= fin ? .0028F : .02F; x += vx; y += vy; z += vz; if (y < piso && vy < 0) { y = piso; vy *= fin ? -.3F : -.78F; } }
                default -> { }
            }
            D[d] = x; D[d + 1] = y; D[d + 2] = z; D[d + 6] = vx; D[d + 7] = vy; D[d + 8] = vz;
        }
    }
    /** El libro se lo lleva: primero lento, despues de golpe. Entra en menos de medio segundo. */
    private static void vaAlLibro(Minecraft mc, int i, int d, int g, float x, float y, float z) {
        if (!(mc.level.getEntity(PARA[i]) instanceof net.minecraft.world.entity.player.Player q)) { G[g] = 999; return; } Vec3 a = libro(mc, q); G[g + 2] = CAE; float k = java.lang.Math.min(.9F, D[d + 9] = D[d + 9] < 0 || D[d + 9] > 1 ? .10F : D[d + 9] + .06F), dx = (float) (a.x - ox) - x, dy = (float) (a.y - oy) - y, dz = (float) (a.z - oz) - z;
        D[d] = x + dx * k; D[d + 1] = y + dy * k + .07F * (1 - k) * (1 - k); D[d + 2] = z + dz * k; G[g + 1] = java.lang.Math.max(G[g + 1], G[g] + 6); if (dx * dx + dy * dy + dz * dz > .05F && k < .9F) return; G[g] = 999;
        if (q == mc.player && mc.level.getGameTime() - sono > 5) { sono = mc.level.getGameTime(); mc.level.playLocalSound(a.x, a.y, a.z, net.minecraft.sounds.SoundEvents.BOOK_PUT, net.minecraft.sounds.SoundSource.PLAYERS, .12F, 1.4F + .3F * R.nextFloat(), false); }
    }
    /** Guardado va al costado izquierdo, a la altura del pecho. Abierto al frente, bajo la linea de la vista. */
    private static Vec3 libro(Minecraft mc, net.minecraft.world.entity.player.Player p) {
        if (p == mc.player && com.codecinis.client.ClientBook.isActive() && mc.options.getCameraType().isFirstPerson()) return p.getEyePosition().add(p.getLookAngle().scale(.9)).add(0, -.45, 0);
        double a = java.lang.Math.toRadians(p.yBodyRot); return new Vec3(p.getX() + java.lang.Math.cos(a) * .55, p.getY() + 1.05, p.getZ() + java.lang.Math.sin(a) * .55);
    }
    /** El servidor dice que lo de ese bloque ya entro. */
    static void recoge(BlockPos p, int quien) { long q = p.asLong(); for (int i = 0; i < n; i++) if (DE[i] == q && PARA[i] == 0 && G[i * 6 + 2] != GRIETA) { PARA[i] = quien; D[i * 12 + 9] = -1; } }
    /** La corriente va por el cable de verdad: en cada cruce toma uno de los caminos que hay. */
    private static void corre(Minecraft mc, int i, int d) {
        float x = D[d], y = D[d + 1], z = D[d + 2]; int q = (int) D[d + 7]; double wx = x + ox, wz = z + oz, cx = java.lang.Math.floor(wx) + .5, cz = java.lang.Math.floor(wz) + .5; BlockPos p = BlockPos.containing(wx, y + oy + .02, wz); boolean cable = mc.level.getBlockState(p).is(Blocks.REDSTONE_WIRE); if (G[i * 6] < 2 || java.lang.Math.abs(wx - cx) + java.lang.Math.abs(wz - cz) < .10) { Direction ya = q == 0 ? null : Direction.from2DDataValue(q - 1), el = null; int m = 0; for (Direction a : Direction.Plane.HORIZONTAL) if ((ya == null || a != ya.getOpposite()) && (!cable || mc.level.getBlockState(p.relative(a)).is(Blocks.REDSTONE_WIRE))) if (R.nextInt(++m) == 0) el = a; if (el == null) { G[i * 6] = 999; return; } if (el != ya) { x = (float) (cx - ox); z = (float) (cz - oz); } D[d + 7] = el.get2DDataValue() + 1; q = el.get2DDataValue() + 1; }
        Direction a = Direction.from2DDataValue(q - 1); D[d] = x + a.getStepX() * .125F; D[d + 2] = z + a.getStepZ() * .125F;
    }
    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return; long t0 = System.nanoTime(); // si el equipo va justo, nacen menos granos; nunca al reves
        if (ultimo != 0) { float ms = (t0 - ultimo) / 1e6F; if (ms < 200) carga = Mth.clamp(carga + (ms > Topes.justo() ? -.01F : .004F), .4F, 1); } ultimo = t0; if (n == 0) return;
        var cam = e.getCamera(); Vec3 c = cam.getPosition(); float pa = e.getPartialTick(); Matrix4f M = e.getPoseStack().last().pose(); Vector3f u = M.transformDirection(cam.getUpVector(), new Vector3f()), l = M.transformDirection(cam.getLeftVector(), new Vector3f()), ex = M.transformDirection(1, 0, 0, new Vector3f()), ey = M.transformDirection(0, 1, 0, new Vector3f()), ez = M.transformDirection(0, 0, 1, new Vector3f()), o3 = new Vector3f(); /* la camara se gira una vez por cuadro, no una por esquina */ BufferBuilder b = Tesselator.getInstance().getBuilder(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.enableDepthTest(); RenderSystem.disableBlend(); RenderSystem.disableCull(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); float X0 = (float) (ox - c.x), Y0 = (float) (oy - c.y), Z0 = (float) (oz - c.z);
        for (int i = 0; i < n; i++) {
            int d = i * 12, g = i * 6; float t = G[g] + pa - 1; if (G[g] < 0 || t < 0) continue; float k = t / G[g + 1], h = G[g + 4] * (k > .85F ? .3F : k > .65F ? .4F : .5F), x = Mth.lerp(pa, D[d + 3], D[d]) + X0, y = Mth.lerp(pa, D[d + 4], D[d + 1]) + Y0, z = Mth.lerp(pa, D[d + 5], D[d + 2]) + Z0; if (PARA[i] != 0) { /* cerca de los ojos se achica: no tapa la vista */ float o = x * x + y * y + z * z; if (o < 4) h *= .25F + .75F * o / 4; } int q = C[i], cr = q >> 16 & 255, cg = q >> 8 & 255, cb = q & 255; if (B[i] && k > .6F) { cr = cr * 7 / 10; cg = cg * 13 / 20; cb = cb * 7 / 10; }
            float ax = l.x * h, ay = l.y * h, az = l.z * h, bx = u.x * h, by = u.y * h, bz = u.z * h; int w = G[g + 2] == GRIETA ? (int) D[d + 6] : 0; if (w > 0) { h = G[g + 4] * .5F; Vector3f p = w == 1 ? ez : ex, q3 = w == 2 ? ez : ey; ax = p.x * h; ay = p.y * h; az = p.z * h; bx = q3.x * h; by = q3.y * h; bz = q3.z * h; } M.transformPosition(x, y, z, o3); x = o3.x; y = o3.y; z = o3.z;
            b.vertex(x - ax - bx, y - ay - by, z - az - bz).color(cr, cg, cb, 255).endVertex(); b.vertex(x - ax + bx, y - ay + by, z - az + bz).color(cr, cg, cb, 255).endVertex(); b.vertex(x + ax + bx, y + ay + by, z + az + bz).color(cr, cg, cb, 255).endVertex(); b.vertex(x + ax - bx, y + ay - by, z + az - bz).color(cr, cg, cb, 255).endVertex();
        }
        var hecho = b.end(); nanos += System.nanoTime() - t0; cuadros++; BufferUploader.drawWithShader(hecho); RenderSystem.enableCull();
    }
}
