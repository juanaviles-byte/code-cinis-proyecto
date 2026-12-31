package com.codecinis.client.bloques;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.*;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

/**
 * Los vidrios y los paneles iguales se ven como una sola pieza: el marco queda solo en el borde de todo el paño, y el brillo aparece de
 * a poco, no una vez por bloque. No cambia ningun bloque: se decide al dibujar cada trozo, con el mismo dibujo que tenga el paquete.
 */
public final class VidrioUnido extends BakedModelWrapper<BakedModel> {
    /** Por cara, ocho vecinos en bits y uno mas si le toca brillo: nueve bits por seis caras. */ private static final ModelProperty<Long> UNE = new ModelProperty<>();
    private static final int IZQ = 1, DER = 2, ABAJO = 4, ARRIBA = 8, IA = 16, DA = 32, IB = 64, DB = 128, BRILLA = 256, /* la punta de un panel que termina en el aire */ PUNTA_A = 512, PUNTA_B = 1024; private static final float P = 1 / 16F;
    private final Map<BakedQuad, Map<Integer, List<BakedQuad>>> hechos = new ConcurrentHashMap<>();
    private VidrioUnido(BakedModel m) { super(m); }
    public static void conecta(IEventBus bus) { bus.addListener((ModelEvent.ModifyBakingResult e) -> e.getModels().replaceAll((k, m) -> k instanceof ModelResourceLocation r && !r.getVariant().equals("inventory") && m != null && r.getNamespace().equals("minecraft") && es(BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("minecraft", r.getPath()))) ? new VidrioUnido(m) : m)); }
    /** Los barrotes tambien son de la clase de los paneles, y no son vidrio. */
    private static boolean es(Block b) { return b instanceof AbstractGlassBlock || b instanceof StainedGlassPaneBlock || b == Blocks.GLASS_PANE; }

    // ---------------------------------------------------------------- quien esta al lado

    private static Direction masH(Direction d) { return d.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST; }
    private static Direction masK(Direction d) { return d.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP; }
    private static boolean igual(BlockAndTintGetter l, BlockPos p, BlockState s) { return l.getBlockState(p).getBlock() == s.getBlock(); }
    /** Un panel solo sigue hacia donde tiene brazo; hacia arriba y abajo siempre. */
    private static boolean sigue(BlockAndTintGetter l, BlockPos p, BlockState s, Direction a) { return (a.getAxis() == Direction.Axis.Y || !(s.getBlock() instanceof CrossCollisionBlock) || s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(a))) && igual(l, p.relative(a), s); }
    private static int cara(BlockAndTintGetter l, BlockPos p, BlockState s, Direction d) {
        Direction h = masH(d), k = masK(d); int n = 0; boolean i = sigue(l, p, s, h.getOpposite()), e = sigue(l, p, s, h), b = sigue(l, p, s, k.getOpposite()), a = sigue(l, p, s, k); if (i) n |= IZQ; if (e) n |= DER; if (b) n |= ABAJO; if (a) n |= ARRIBA; if (n == 0) return 0;
        if (i && a && igual(l, p.relative(h.getOpposite()).relative(k), s)) n |= IA; if (e && a && igual(l, p.relative(h).relative(k), s)) n |= DA; if (i && b && igual(l, p.relative(h.getOpposite()).relative(k.getOpposite()), s)) n |= IB; if (e && b && igual(l, p.relative(h).relative(k.getOpposite()), s)) n |= DB;
        int x = p.get(h.getAxis()), y = p.get(k.getAxis()), z = p.get(d.getAxis()); if (Math.floorMod(x * 3 + y * 5 + z * 7, 11) == 0) n |= BRILLA; return n;
    }
    @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { long n = 0; for (Direction c : Direction.values()) n |= (long) cara(l, p, s, c) << c.ordinal() * 9; if (n != 0 && s.getBlock() instanceof CrossCollisionBlock) for (Direction c : Direction.Plane.HORIZONTAL) if (!s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(c)) && s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(c.getOpposite()))) n |= 1L << 54 + c.get2DDataValue(); ModelData q = super.getModelData(l, p, s, d); return n == 0 ? q : q.derive().with(UNE, n).build(); }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction d, RandomSource r, ModelData x, @Nullable RenderType t) {
        List<BakedQuad> l = super.getQuads(s, d, r, x, t); Long n = x.get(UNE); if (n == null || l.isEmpty()) return l; List<BakedQuad> o = new ArrayList<>(l.size() + 8);
        int lado = (int) (n >> Direction.NORTH.ordinal() * 9 & 511); /* el canto de un panel que sigue arriba o abajo no se ve: quedaba una raya en cada bloque */ boolean sube = (lado & ARRIBA) != 0, baja = (lado & ABAJO) != 0;
        for (BakedQuad q : l) { boolean canto = q.getSprite().contents().name().getPath().endsWith("_pane_top"); if (canto && (q.getDirection() == Direction.UP && sube || q.getDirection() == Direction.DOWN && baja)) continue; int m = (int) (n >> q.getDirection().ordinal() * 9 & 511); if (!canto && (n >>> 54) != 0 && q.getDirection().getAxis() != Direction.Axis.Y) { Direction h = masH(q.getDirection()); if ((n >>> 54 + h.getOpposite().get2DDataValue() & 1) != 0) m |= PUNTA_A; if ((n >>> 54 + h.get2DDataValue() & 1) != 0) m |= PUNTA_B; } if (m == 0 || canto) o.add(q); else o.addAll(hechos.computeIfAbsent(q, z -> new ConcurrentHashMap<>()).computeIfAbsent(m, z -> parte(q, z))); } return o;
    }

    // ---------------------------------------------------------------- el dibujo por partes

    /** Un punto liso del centro del dibujo: el color que mas se repite. El segundo dato, si se ve. */
    private record Liso(float u, float v, boolean seVe) { } private static final Map<TextureAtlasSprite, Liso> LISOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static Liso liso(TextureAtlasSprite s) { return LISOS.computeIfAbsent(s, q -> { int w = q.contents().width(), h = q.contents().height(), b = Math.max(1, w / 16) * 2; Map<Integer, int[]> son = new HashMap<>(); int[] mas = {w / 2, h / 2, 0, 0}; for (int y = b; y < h - b; y++) for (int x = b; x < w - b; x++) { int c = q.getPixelRGBA(0, x, y); if (c >>> 24 == 0) c = 0; int[] n = son.computeIfAbsent(c, z -> new int[3]); if (n[2]++ == 0) { n[0] = x; n[1] = y; } if (n[2] > mas[2]) mas = new int[] {n[0], n[1], n[2], c}; } return new Liso(q.getU0() + (q.getU1() - q.getU0()) * (mas[0] + .5F) / w, q.getV0() + (q.getV1() - q.getV0()) * (mas[1] + .5F) / h, mas[3] >>> 24 != 0); }); }

    private static float h(int[] v, int i, Direction d) { return Float.intBitsToFloat(v[i * 8 + (d.getAxis() == Direction.Axis.X ? 2 : 0)]); } private static float k(int[] v, int i, Direction d) { return Float.intBitsToFloat(v[i * 8 + (d.getAxis() == Direction.Axis.Y ? 2 : 1)]); }
    static List<BakedQuad> parte(BakedQuad q, int m) {
        int[] v = q.getVertices(); Direction d = q.getDirection(); if (v.length != 32) return List.of(q); float h0 = 9, h1 = -9, k0 = 9, k1 = -9; for (int i = 0; i < 4; i++) { h0 = Math.min(h0, h(v, i, d)); h1 = Math.max(h1, h(v, i, d)); k0 = Math.min(k0, k(v, i, d)); k1 = Math.max(k1, k(v, i, d)); } if (h1 - h0 < .001F || k1 - k0 < .001F) return List.of(q);
        // Como va el dibujo sobre la cara: con tres esquinas basta para saberlo en cualquier punto.
        float[] a = null, b = null, c = null; for (int i = 0; i < 4; i++) { boolean ih = h(v, i, d) - h0 < .001F, ik = k(v, i, d) - k0 < .001F; float[] uv = {Float.intBitsToFloat(v[i * 8 + 4]), Float.intBitsToFloat(v[i * 8 + 5])}; if (ih && ik) a = uv; else if (!ih && ik) b = uv; else if (ih) c = uv; } if (a == null || b == null || c == null) return List.of(q);
        // Donde el paño termina en el aire no hay borde del bloque: el marco se le pone al poste, y sin el la pared casi no se veia.
        boolean pa = (m & PUNTA_A) != 0 && Math.abs(h0 - 7 * P) < .001F, pb = (m & PUNTA_B) != 0 && Math.abs(h1 - 9 * P) < .001F; if (pa || pb) {
            List<BakedQuad> o = new ArrayList<>(8); float x0 = pa ? h0 : h1 - P, k01 = Math.max(k0, P), k12 = Math.min(k1, 1 - P); float[] kk = {k0, k01, k12, k1}; for (int j = 0; j < 3; j++) if (kk[j + 1] - kk[j] > .0005F) o.add(marco(q, v, d, h0, h1, k0, k1, x0, x0 + P, kk[j], kk[j + 1], a, b, c, pa ? 0 : 1 - P, j == 0 && (m & ABAJO) != 0 || j == 2 && (m & ARRIBA) != 0));
            BakedQuad r = corta(q, v, d, h0, h1, k0, k1, pa ? h0 + P : h0, pa ? h1 : h1 - P, a, b, c); o.addAll((m & 511) == 0 ? List.of(r) : parte(r, m & 511)); return List.copyOf(o);
        } m &= 511; if (m == 0) return List.of(q);
        Liso l = liso(q.getSprite()); float[] ch = {h0, Math.max(h0, Math.min(h1, P)), Math.max(h0, Math.min(h1, 1 - P)), h1}, ck = {k0, Math.max(k0, Math.min(k1, P)), Math.max(k0, Math.min(k1, 1 - P)), k1}; List<BakedQuad> o = new ArrayList<>(9); boolean todo = (m & 255) == 255;
        if (todo && (m & BRILLA) == 0) { if (l.seVe) o.add(hace(q, v, d, h0, h1, k0, k1, h0, h1, k0, k1, a, b, c, l, 3)); return o; }
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (ch[i + 1] - ch[i] < .0005F || ck[j + 1] - ck[j] < .0005F) continue; boolean uh = i == 0 && (m & IZQ) != 0 || i == 2 && (m & DER) != 0, uk = j == 0 && (m & ABAJO) != 0 || j == 2 && (m & ARRIBA) != 0; int que;
            if (i == 1 && j == 1) que = (m & BRILLA) != 0 ? 0 : 3; else if (i == 1) que = uk ? 3 : 0; else if (j == 1) que = uh ? 3 : 0; else if (uh && uk) que = (m & (i == 0 ? j == 0 ? IB : IA : j == 0 ? DB : DA)) != 0 ? 3 : 0; else que = uh ? 1 : uk ? 2 : 0;
            if (que == 3 && !l.seVe) continue; o.add(hace(q, v, d, h0, h1, k0, k1, ch[i], ch[i + 1], ck[j], ck[j + 1], a, b, c, l, que));
        } return List.copyOf(o);
    }
    /** El mismo dibujo, en una parte de la cara. */
    private static BakedQuad corta(BakedQuad q, int[] v, Direction d, float h0, float h1, float k0, float k1, float a0, float a1, float[] a, float[] b, float[] c) { return hace(q, v, d, h0, h1, k0, k1, a0, a1, k0, k1, a, b, c, null, 0); }
    /** Una tira de marco: se ve lo que el dibujo tiene en su orilla, aunque este a mitad del bloque. @param de donde empieza la orilla en el dibujo @param sigue el marco pasa de largo hacia el de arriba o el de abajo */
    private static BakedQuad marco(BakedQuad q, int[] v, Direction d, float h0, float h1, float k0, float k1, float a0, float a1, float b0, float b1, float[] a, float[] b, float[] c, float de, boolean sigue) {
        int[] n = v.clone(); int eh = d.getAxis() == Direction.Axis.X ? 2 : 0; for (int i = 0; i < 4; i++) { boolean ih = h(v, i, d) - h0 < .001F, ik = k(v, i, d) - k0 < .001F; n[i * 8 + eh] = Float.floatToRawIntBits(ih ? a0 : a1); n[i * 8 + 1] = Float.floatToRawIntBits(ik ? b0 : b1); float fh = (de + (ih ? .1F : .9F) * P - h0) / (h1 - h0), fk = ((sigue ? .5F : ik ? b0 : b1) - k0) / (k1 - k0); n[i * 8 + 4] = Float.floatToRawIntBits(a[0] + (b[0] - a[0]) * fh + (c[0] - a[0]) * fk); n[i * 8 + 5] = Float.floatToRawIntBits(a[1] + (b[1] - a[1]) * fh + (c[1] - a[1]) * fk); } return new BakedQuad(n, q.getTintIndex(), d, q.getSprite(), q.isShade(), q.hasAmbientOcclusion());
    }
    /** @param que 0 el dibujo tal cual, 1 el borde de arriba o abajo seguido, 2 el de los lados seguido, 3 liso */
    private static BakedQuad hace(BakedQuad q, int[] v, Direction d, float h0, float h1, float k0, float k1, float a0, float a1, float b0, float b1, float[] a, float[] b, float[] c, Liso l, int que) {
        int[] n = v.clone(); int eh = d.getAxis() == Direction.Axis.X ? 2 : 0, ek = d.getAxis() == Direction.Axis.Y ? 2 : 1; for (int i = 0; i < 4; i++) {
            float x = h(v, i, d) - h0 < .001F ? a0 : a1, y = k(v, i, d) - k0 < .001F ? b0 : b1; n[i * 8 + eh] = Float.floatToRawIntBits(x); n[i * 8 + ek] = Float.floatToRawIntBits(y); float fh = ((que == 1 ? medio(h0, h1) : x) - h0) / (h1 - h0), fk = ((que == 2 ? medio(k0, k1) : y) - k0) / (k1 - k0);
            n[i * 8 + 4] = Float.floatToRawIntBits(que == 3 ? l.u : a[0] + (b[0] - a[0]) * fh + (c[0] - a[0]) * fk); n[i * 8 + 5] = Float.floatToRawIntBits(que == 3 ? l.v : a[1] + (b[1] - a[1]) * fh + (c[1] - a[1]) * fk); }
        return new BakedQuad(n, q.getTintIndex(), d, q.getSprite(), q.isShade(), q.hasAmbientOcclusion());
    }
    /** Un punto de esa cara que no sea el borde del bloque. */ private static float medio(float a, float b) { return Math.max(a, Math.min(b, .5F)); }
}
