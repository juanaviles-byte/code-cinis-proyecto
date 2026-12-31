package com.codecinis.client.duelo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.util.*;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/**
 * El suelo del duelo, con bloques de verdad dibujados aparte: no toca ninguno del mundo. Parte con lo que hay bajo los pies de quien
 * juega y cambia por anillos desde el medio. Cada escenario se arma una vez y queda en la tarjeta grafica.
 */
final class Escena {
    static final int R = 9, ANILLOS = 6; private record Pone(int x, int y, int z, BlockState s) { }
    /** Cielo: arriba, al medio y abajo. */
    private static final Map<String, int[]> CIELO = Map.of("", new int[] {0x5C86C8, 0xBFD4EC, 0x3A4A5E}, "pradera", new int[] {0x4E9AE0, 0xD6EEF4, 0x5E7E4E}, "desierto", new int[] {0xD08840, 0xF6DCA0, 0xA87440}, "lava", new int[] {0x2A0C0A, 0xA8381A, 0x3E0E08}, "nieve", new int[] {0x7E92B0, 0xE8EEF6, 0x9AA8BE}, "cueva", new int[] {0x080A12, 0x1E2A3C, 0x06070C}, "aldea", new int[] {0x3E4E8C, 0xF4B07A, 0x4E4A3E});
    private final RandomSource r = RandomSource.create(77); private final Map<String, VertexBuffer[]> hechas = new HashMap<>(); private final List<Pone> aqui = new ArrayList<>(); String es = "", era = ""; float cambia = 1; private final Set<String> lavas = Set.of("lava");
    int[] piso = {0x6E9A4E, 0x8A6A48};

    /** Copia el lugar donde esta parado el jugador: ese es el primer escenario. */
    void lee(Level l, BlockPos p) {
        aqui.clear(); int[] h = new int[(2 * R + 1) * (2 * R + 1)]; BlockState comun = Blocks.GRASS_BLOCK.defaultBlockState(); Map<BlockState, Integer> n = new HashMap<>();
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) { BlockPos b = null; for (int y = 3; y >= -5 && b == null; y--) { BlockPos q = p.offset(x, y - 1, z); BlockState s = l.getBlockState(q); if (vale(l, q, s) && !l.getBlockState(q.above()).isSolidRender(l, q.above())) b = q; } if (b == null) continue; BlockState s = l.getBlockState(b); n.merge(s, 1, Integer::sum); if (dentro(x, z)) suelo(aqui, x, z, s, 0); }
        for (var e : n.entrySet()) if (e.getValue() > n.getOrDefault(comun, 0)) comun = e.getKey(); Set<Long> ya = new HashSet<>(); for (Pone q : aqui) ya.add(BlockPos.asLong(q.x, 0, q.z)); for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) if (dentro(x, z) && !ya.contains(BlockPos.asLong(x, 0, z))) suelo(aqui, x, z, comun, 0);
        // Lo que crece cerca, solo en la orilla: nunca tapa el juego.
        for (int x = -R; x <= R; x++) for (int z = -R; z < R - 2; z++) if (orilla(x, z)) for (int y = -1; y <= 1; y++) { BlockPos q = p.offset(x, y, z); BlockState s = l.getBlockState(q); if (!s.isAir() && !vale(l, q, s) && !(Math.abs(x) < 3 && z < -5) && !s.isSolidRender(l, q) && s.getFluidState().isEmpty() && s.getRenderShape() == RenderShape.MODEL && !(s.getBlock() instanceof DoublePlantBlock)) { aqui.add(new Pone(x, 0, z, s)); break; } }
        VertexBuffer[] v = hechas.remove(""); if (v != null) cierra(v);
    }
    private static boolean vale(Level l, BlockPos q, BlockState s) { return s.isSolidRender(l, q) && s.getRenderShape() == RenderShape.MODEL || s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND) || s.getBlock() instanceof HalfTransparentBlock; }
    static boolean dentro(int x, int z) { return Math.pow(Math.abs(x) / 9.4, 4) + Math.pow(Math.abs(z) / 8.4, 4) < 1; }
    private static boolean orilla(int x, int z) { return dentro(x, z) && (Math.abs(x) > 6 || z < -6); }
    /** El bloque de arriba y, si se ve de costado, lo que lo sostiene. */
    private void suelo(List<Pone> l, int x, int z, BlockState s, int y) { l.add(new Pone(x, y - 1, z, s)); if (!dentro(x + 1, z) || !dentro(x - 1, z) || !dentro(x, z + 1) || !dentro(x, z - 1)) { BlockState b = s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT_PATH) ? Blocks.DIRT.defaultBlockState() : s; int h = 1 + r.nextInt(3); for (int i = 0; i < h; i++) l.add(new Pone(x, y - 2 - i, z, i == h - 1 && b.is(Blocks.DIRT) ? Blocks.COARSE_DIRT.defaultBlockState() : b)); } }

    private List<Pone> arma(String e) {
        if (e.isEmpty()) return aqui; List<Pone> l = new ArrayList<>(); r.setSeed(e.hashCode() * 31L);
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) if (dentro(x, z)) {
            int q = r.nextInt(100), y = 0; boolean o = orilla(x, z); BlockState s = switch (e) {
                case "pradera" -> (q < 8 && o ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState(); case "desierto" -> (q < 12 ? Blocks.SMOOTH_SANDSTONE : q < 16 ? Blocks.CHISELED_SANDSTONE : Blocks.SAND).defaultBlockState(); case "lava" -> (q < 14 ? Blocks.MAGMA_BLOCK : q < 30 ? Blocks.BLACKSTONE : q < 42 ? Blocks.BASALT : q < 46 ? Blocks.GILDED_BLACKSTONE : Blocks.NETHERRACK).defaultBlockState();
                case "nieve" -> (q < 12 ? Blocks.PACKED_ICE : q < 16 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK).defaultBlockState(); case "cueva" -> (q < 20 ? Blocks.TUFF : q < 30 ? Blocks.COBBLED_DEEPSLATE : q < 35 ? Blocks.DEEPSLATE_DIAMOND_ORE : q < 40 ? Blocks.SCULK : Blocks.DEEPSLATE).defaultBlockState(); default -> Math.abs(x) < 2 || Math.abs(z) < 1 ? Blocks.DIRT_PATH.defaultBlockState() : (q < 12 ? Blocks.COBBLESTONE : Blocks.GRASS_BLOCK).defaultBlockState();
            }; suelo(l, x, z, s, y);
            if (o && z < R - 2) { BlockState k = adorno(e, r.nextInt(100)); if (k != null && !k.isAir()) l.add(new Pone(x, 0, z, k)); }
        }
        switch (e) {
            case "pradera" -> { arbol(l, -8, -5, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4); arbol(l, 7, -7, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 5); columna(l, 8, 0, Blocks.BEE_NEST, 1); columna(l, -8, 1, Blocks.PUMPKIN, 1); }
            case "desierto" -> { columna(l, -7, -6, Blocks.CUT_SANDSTONE, 5); columna(l, -8, -2, Blocks.CACTUS, 3); columna(l, 7, -6, Blocks.CUT_SANDSTONE, 3); columna(l, 8, -4, Blocks.CACTUS, 2); columna(l, 8, 1, Blocks.CACTUS, 2); columna(l, -4, -8, Blocks.CHISELED_SANDSTONE, 2); columna(l, 4, -8, Blocks.CHISELED_SANDSTONE, 1); columna(l, -8, 3, Blocks.BONE_BLOCK, 1); }
            case "lava" -> { columna(l, -7, -6, Blocks.BASALT, 6); columna(l, -8, -5, Blocks.BASALT, 4); columna(l, 7, -6, Blocks.BASALT, 5); columna(l, 8, -4, Blocks.BASALT, 3); columna(l, 6, -7, Blocks.BLACKSTONE, 2); columna(l, -5, -8, Blocks.MAGMA_BLOCK, 2); columna(l, 8, 1, Blocks.BASALT, 2); columna(l, -8, 1, Blocks.SHROOMLIGHT, 1); columna(l, 3, -8, Blocks.NETHER_BRICKS, 3); columna(l, -3, -8, Blocks.NETHER_BRICKS, 3); for (int i = -2; i < 3; i++) l.add(new Pone(i, 3, -8, Blocks.NETHER_BRICKS.defaultBlockState())); }
            case "nieve" -> { pino(l, -8, -4); pino(l, 7, -7); columna(l, 8, -3, Blocks.PACKED_ICE, 3); columna(l, -5, -8, Blocks.BLUE_ICE, 4); columna(l, 8, 1, Blocks.PACKED_ICE, 1); columna(l, -8, 2, Blocks.SNOW_BLOCK, 1); }
            case "cueva" -> { columna(l, -8, -4, Blocks.DEEPSLATE, 6); columna(l, -7, -6, Blocks.TUFF, 4); columna(l, 8, -4, Blocks.DEEPSLATE, 5); columna(l, 6, -7, Blocks.AMETHYST_BLOCK, 3); columna(l, -4, -8, Blocks.DEEPSLATE, 3); columna(l, 8, 1, Blocks.TUFF, 1); l.add(new Pone(6, 3, -7, Blocks.AMETHYST_CLUSTER.defaultBlockState())); l.add(new Pone(8, 1, 1, Blocks.LANTERN.defaultBlockState())); l.add(new Pone(-4, 3, -8, Blocks.LANTERN.defaultBlockState())); columna(l, 2, -8, Blocks.GLOWSTONE, 1); columna(l, -8, 2, Blocks.GLOWSTONE, 1); }
            case "aldea" -> { for (int x = -3; x <= 3; x++) for (int y = 0; y < 4; y++) { boolean p = x == 0 && y < 2; if (!p) l.add(new Pone(x, y, -8, (Math.abs(x) == 3 ? Blocks.OAK_LOG : Math.abs(x) == 2 && y == 1 ? Blocks.GLASS : y == 3 ? Blocks.STRIPPED_OAK_LOG : Blocks.OAK_PLANKS).defaultBlockState())); } l.add(new Pone(0, 0, -8, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH))); l.add(new Pone(0, 1, -8, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER))); for (int x = -4; x <= 4; x++) l.add(new Pone(x, 4, -8, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)));
                columna(l, -8, -4, Blocks.HAY_BLOCK, 2); columna(l, -7, -5, Blocks.HAY_BLOCK, 1); farol(l, 8, -4); farol(l, -8, 2); columna(l, 7, -6, Blocks.BARREL, 1); columna(l, 8, 1, Blocks.BARREL, 1); columna(l, -5, -8, Blocks.COMPOSTER, 1); arbol(l, 7, -7, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4); }
            default -> { }
        }
        return l;
    }
    private BlockState adorno(String e, int q) {
        return switch (e) { case "pradera" -> (q < 14 ? Blocks.GRASS : q < 20 ? Blocks.POPPY : q < 26 ? Blocks.DANDELION : q < 30 ? Blocks.CORNFLOWER : q < 34 ? Blocks.OXEYE_DAISY : q < 38 ? Blocks.FERN : Blocks.AIR).defaultBlockState(); case "desierto" -> q < 9 ? Blocks.DEAD_BUSH.defaultBlockState() : null; case "lava" -> q < 6 ? Blocks.CRIMSON_ROOTS.defaultBlockState() : q < 10 ? Blocks.CRIMSON_FUNGUS.defaultBlockState() : null; case "nieve" -> q < 30 ? Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + q % 3) : null; case "cueva" -> q < 7 ? Blocks.AMETHYST_CLUSTER.defaultBlockState() : q < 18 ? Blocks.POINTED_DRIPSTONE.defaultBlockState() : null; default -> q < 8 ? Blocks.GRASS.defaultBlockState() : q < 12 ? Blocks.DANDELION.defaultBlockState() : null; };
    }
    private static void columna(List<Pone> l, int x, int z, Block b, int alto) { l.removeIf(q -> q.x == x && q.z == z && q.y >= 0); for (int y = 0; y < alto; y++) l.add(new Pone(x, y, z, b.defaultBlockState())); }
    private static void farol(List<Pone> l, int x, int z) { columna(l, x, z, Blocks.OAK_FENCE, 2); l.add(new Pone(x, 2, z, Blocks.LANTERN.defaultBlockState())); }
    private static void arbol(List<Pone> l, int x, int z, Block t, Block h, int alto) { columna(l, x, z, t, alto); for (int y = alto - 2; y <= alto + 1; y++) { int a = y < alto ? 2 : 1; for (int i = -a; i <= a; i++) for (int k = -a; k <= a; k++) { if (i == 0 && k == 0 && y < alto || Math.abs(i) == a && Math.abs(k) == a && (y > alto - 1 || (i + k + y) % 2 == 0)) continue; l.add(new Pone(x + i, y, z + k, h.defaultBlockState())); } } }
    private static void pino(List<Pone> l, int x, int z) { columna(l, x, z, Blocks.SPRUCE_LOG, 5); for (int y = 1; y < 7; y++) { int a = y == 6 ? 0 : y % 2 == 1 ? y < 3 ? 2 : 1 : 1; for (int i = -a; i <= a; i++) for (int k = -a; k <= a; k++) if (!(i == 0 && k == 0 && y < 5) && !(a > 1 && Math.abs(i) == a && Math.abs(k) == a)) l.add(new Pone(x + i, y, z + k, Blocks.SPRUCE_LEAVES.defaultBlockState())); } l.add(new Pone(x, 7, z, Blocks.SNOW.defaultBlockState())); }

    private static int anillo(int x, int z) { return Math.min(ANILLOS - 1, (int) (Math.sqrt(x * x + z * z) / 2)); }
    private static final RenderType TIPO = RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
    private VertexBuffer[] de(String e) {
        VertexBuffer[] v = hechas.get(e); if (v != null) return v; v = new VertexBuffer[ANILLOS]; BufferBuilder[] b = new BufferBuilder[ANILLOS]; for (int i = 0; i < ANILLOS; i++) { b[i] = new BufferBuilder(1 << 16); b[i].begin(TIPO.mode(), TIPO.format()); } var d = Minecraft.getInstance().getBlockRenderer(); PoseStack s = new PoseStack();
        for (Pone q : arma(e)) { VertexConsumer c = b[anillo(q.x, q.z)]; s.pushPose(); s.translate(q.x - .5, q.y, q.z - .5); try { for (RenderType t : d.getBlockModel(q.s).getRenderTypes(q.s, r, ModelData.EMPTY)) { d.renderSingleBlock(q.s, s, x -> c, Figuras.LUZ, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, t); break; } } catch (RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: {} no se deja dibujar en la arena", q.s, x); } s.popPose(); }
        for (int i = 0; i < ANILLOS; i++) { v[i] = new VertexBuffer(VertexBuffer.Usage.STATIC); v[i].bind(); v[i].upload(b[i].end()); } VertexBuffer.unbind(); hechas.put(e, v); return v;
    }
    private static void cierra(VertexBuffer[] v) { for (VertexBuffer x : v) x.close(); }
    void suelta() { hechas.values().forEach(Escena::cierra); hechas.clear(); }

    void pone(String e) { era = es; es = e; cambia = 0; }
    void pasa() { if (cambia < 1) cambia = Math.min(1, cambia + 1 / 34F); }
    /** Alto de un anillo mientras cambia: el viejo se hunde y el nuevo sube. Verdadero si ya es el nuevo. */
    private float sube(int i, float k, boolean nuevo) { float t = Mth.clamp((k * 1.7F - i * .11F), 0, 1); if (nuevo) { t = Mth.clamp(t * 2 - 1, 0, 1); t = 1 - (1 - t) * (1 - t) * (1 - t); return t <= 0 ? -99 : (t - 1) * 5 + Mth.sin(t * Mth.PI) * .35F; } t = Mth.clamp(t * 2, 0, 1); return t >= 1 ? -99 : -t * t * 5; }
    void dibuja(PoseStack s, Matrix4f proy, float pa) {
        float k = Math.min(1, cambia + (cambia < 1 ? pa / 34F : 0)); TIPO.setupRenderState(); RenderSystem.setShaderColor(1, 1, 1, 1); var sh = RenderSystem.getShader(); if (k < 1 && !(era.equals(es))) anillos(de(era), s, proy, k, false, sh); anillos(de(es), s, proy, k, true, sh); VertexBuffer.unbind(); TIPO.clearRenderState();
    }
    private void anillos(VertexBuffer[] v, PoseStack s, Matrix4f proy, float k, boolean nuevo, ShaderInstance sh) { for (int i = 0; i < ANILLOS; i++) { float y = k >= 1 ? 0 : sube(i, k, nuevo); if (y < -50) continue; Matrix4f m = new Matrix4f(s.last().pose()).translate(0, y, 0); v[i].bind(); v[i].drawWithShader(m, proy, sh); } }

    /** El cielo propio, que tapa el mundo de atras. */
    int[] cielo(float pa) { int[] a = CIELO.getOrDefault(era, CIELO.get("")), b = CIELO.getOrDefault(es, CIELO.get("")), c = new int[3]; float k = Math.min(1, cambia + pa / 34F); for (int i = 0; i < 3; i++) c[i] = mezcla(a[i], b[i], k); return c; }
    static int mezcla(int a, int b, float k) { return (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(k, a & 255, b & 255); }
    void cupula(PoseStack s, float pa) {
        int[] c = cielo(pa); Matrix4f m = s.last().pose(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.disableCull(); RenderSystem.disableBlend(); RenderSystem.enableDepthTest(); RenderSystem.depthMask(true); BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR); int L = 20, N = 14; float D = 52;
        for (int i = 0; i < N; i++) { float a0 = -Mth.HALF_PI + Mth.PI * i / N, a1 = -Mth.HALF_PI + Mth.PI * (i + 1) / N; int k = tono(c, (a0 + a1) / 2); for (int j = 0; j < L; j++) { float b0 = Mth.TWO_PI * j / L, b1 = Mth.TWO_PI * (j + 1) / L; punto(b, m, a0, b0, D, k); punto(b, m, a0, b1, D, k); punto(b, m, a1, b1, D, k); punto(b, m, a1, b0, D, k); } }
        BufferUploader.drawWithShader(b.end()); RenderSystem.enableCull();
    }
    private static int tono(int[] c, float a) { float k = a / Mth.HALF_PI; return k >= 0 ? mezcla(c[1], c[0], Mth.clamp(k * 1.6F, 0, 1)) : mezcla(c[1], c[2], Mth.clamp(-k * 3.2F, 0, 1)); }
    private static void punto(BufferBuilder b, Matrix4f m, float a, float o, float d, int c) { b.vertex(m, Mth.cos(a) * Mth.cos(o) * d, Mth.sin(a) * d, Mth.cos(a) * Mth.sin(o) * d).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex(); }

    /** Lo que flota en el aire de cada lugar. */
    void aire(Granitos g, int edad) {
        if (edad % 2 != 0) return; float x = g.al() * 9, z = g.al() * 8;
        switch (es) {
            case "pradera" -> { if (edad % 6 == 0) g.pon(Granitos.FLOTA, x, 4.5F, z, .02F, -.022F, .008F, g.r.nextBoolean() ? 0xF4C8D8 : 0xFFF2C0, .07F, 150); } case "desierto" -> g.pon(Granitos.FLOTA, -9, .15F + g.r.nextFloat() * 1.6F, z, .13F, 0, .01F, g.r.nextBoolean() ? 0xE8D098 : 0xCBAA6A, .05F, 130); case "lava" -> { g.pon(Granitos.SUBE, x, .05F, z, 0, .05F + .05F * g.r.nextFloat(), 0, g.r.nextInt(3) == 0 ? 0xFFE070 : 0xFF7A20, .06F, 70); }
            case "nieve" -> { for (int i = 0; i < 2; i++) g.pon(Granitos.FLOTA, g.al() * 9, 6.5F, g.al() * 8, .015F, -.05F, .01F, 0xF4F8FF, .06F, 125); } case "cueva" -> { if (edad % 6 == 0) g.pon(Granitos.FLOTA, x, .3F + g.r.nextFloat() * 3, z, .004F, .006F, 0, g.r.nextInt(3) == 0 ? 0xC8A0FF : 0x6ED8E0, .05F, 140); } case "aldea" -> { if (edad % 4 == 0) g.pon(Granitos.FLOTA, 2.5F + g.al() * .2F, 5, -8, .012F, .035F, .006F, g.r.nextBoolean() ? 0x9A9288 : 0xB8B0A4, .12F, 90); } default -> { if (edad % 10 == 0) g.pon(Granitos.FLOTA, x, 3.5F, z, .012F, -.012F, 0, 0xE8E4D0, .05F, 150); }
        }
    }
}
