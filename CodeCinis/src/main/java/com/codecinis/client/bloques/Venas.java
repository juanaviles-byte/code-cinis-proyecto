package com.codecinis.client.bloques;

import com.google.gson.*;
import com.mojang.blaze3d.platform.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La costura del mundo. El procesador solo dice que caras hay cerca, una vez por onda y con un tope de tiempo por tick;
 * encender, correr y apagar cada pixel lo hace la tarjeta. La mascara sale del paquete de texturas, a su resolucion;
 * los bloques de otros mods usan sus propios pixeles mas oscuros.
 */
public final class Venas {
    static ShaderInstance programa; static final int RADIO = 12; private static final float PASO = .26F; private static final long TOPE = 400_000L;
    /** 16 con el paquete Normal, 32 con el HD. De aqui sale tambien cuanto adorno se permite. */
    static int lado = 16;
    private static Map<String, int[]> dichas; private static final Map<TextureAtlasSprite, Integer> CELDA = new IdentityHashMap<>(); private static NativeImage lamina; private static DynamicTexture tela; private static int usadas, porFila, filas; private static Iterator<String> porCalentar;
    private static final class Anillo_ { VertexBuffer b; float d0, d1; }
    private static final class Onda { Vec3 o; BlockPos c; int color, t, r, x, radio; boolean lista; BufferBuilder p; final List<Anillo_> a = new ArrayList<>(); }
    private static final List<Onda> ONDAS = new ArrayList<>(); private static List<int[]>[] orden;
    public static long nanos, junta, peor; public static int cuadros, ticks, caras, trazos;

    /** Al cambiar de paquete todo se vuelve a leer. */
    static void olvida() { dichas = null; CELDA.clear(); usadas = 0; for (Onda w : ONDAS) suelta(w); ONDAS.clear(); if (tela != null) { tela.close(); tela = null; lamina = null; } }
    static void lee() {
        if (dichas != null) return; dichas = new HashMap<>(); lado = 16; var r = Minecraft.getInstance().getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("codecinis", "vetas.json"));
        if (r.isPresent()) try (Reader q = r.get().openAsReader()) { JsonObject j = JsonParser.parseReader(q).getAsJsonObject(); lado = j.get("lado").getAsInt(); for (var e : j.getAsJsonObject("vetas").entrySet()) { JsonArray a = e.getValue().getAsJsonArray(); int[] f = new int[lado]; for (int i = 0; i < lado; i++) f[i] = (int) a.get(i).getAsLong(); dichas.put(e.getKey(), f); } } catch (IOException | RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Sin mascara de vetas en el paquete; se deducen de cada textura", x); dichas.clear(); lado = 16; }
        porFila = lado == 16 ? 64 : 64; filas = 32; lamina = new NativeImage(porFila * lado, filas * lado, true); tela = new DynamicTexture(lamina); tela.setFilter(false, false); tela.upload(); porCalentar = new ArrayList<>(dichas.keySet()).iterator();
    }
    private static int celda(TextureAtlasSprite s) {
        Integer k = CELDA.get(s); if (k != null) return k; int n = usadas >= porFila * filas ? -1 : usadas++; CELDA.put(s, n); if (n < 0) return n; int X = n % porFila * lado, Y = n / porFila * lado; int[] f = dichas.get(s.contents().name().toString()); int w = s.contents().width(), h = s.contents().height();
        if (f == null) { // de otro mod: el quinto mas oscuro de sus pixeles es su costura
            float[] l = new float[lado * lado], q = new float[lado * lado]; int m = 0; for (int y = 0; y < lado; y++) for (int x = 0; x < lado; x++) { int c = s.getPixelRGBA(0, x * w / lado, y * h / lado); l[y * lado + x] = (c >>> 24) < 20 ? 9 : ((c & 255) * .3F + (c >> 8 & 255) * .59F + (c >> 16 & 255) * .11F) / 255; if (l[y * lado + x] < 9) q[m++] = l[y * lado + x]; }
            float u = 0; if (m > 0) { Arrays.sort(q, 0, m); u = q[m / 5]; if (q[m - 1] - q[0] < .04F) u = -1; } f = new int[lado]; for (int y = 0; y < lado; y++) for (int x = 0; x < lado; x++) if (l[y * lado + x] <= u) f[y] |= 1 << (lado - 1 - x); }
        for (int y = 0; y < lado; y++) for (int x = 0; x < lado; x++) lamina.setPixelRGBA(X + x, Y + y, (f[y] >>> (lado - 1 - x) & 1) != 0 ? -1 : 0xFF000000); tela.bind(); lamina.upload(0, X, Y, X, Y, lado, lado, false, false); return n;
    }
    /** Los lugares de la esfera, ordenados de adentro hacia afuera y separados por anillo de un bloque. Se calcula una vez. */
    @SuppressWarnings("unchecked") private static void ordena() { if (orden != null) return; orden = new List[RADIO + 1]; for (int i = 0; i <= RADIO; i++) orden[i] = new ArrayList<>(); for (int x = -RADIO; x <= RADIO; x++) for (int y = -8; y <= 10; y++) for (int z = -RADIO; z <= RADIO; z++) { int d = Mth.floor(Mth.sqrt(x * x + y * y + z * z)); if (d <= RADIO) orden[d].add(new int[]{x, y, z}); } }
    /** @param radio hasta donde corre, en bloques: lo decide cuanto le hizo al suelo */ public static void pulso(Vec3 o, int color, int radio) { if (!Gusto.VETA.si() || programa == null) return; for (Onda x : ONDAS) if (x.t < 4 && x.o.distanceToSqr(o) < 4 && x.radio >= radio) return; lee(); ordena(); while (ONDAS.size() >= com.codecinis.client.calidad.Topes.ondas()) suelta(ONDAS.remove(0)); Onda w = new Onda(); w.radio = Mth.clamp(radio, 2, RADIO); w.c = BlockPos.containing(o); w.o = new Vec3(Math.floor(o.x * 16) / 16, Math.floor(o.y * 16) / 16, Math.floor(o.z * 16) / 16); w.color = color; ONDAS.add(w); }
    private static void suelta(Onda w) { for (Anillo_ a : w.a) a.b.close(); w.a.clear(); if (w.p != null) { w.p.discard(); w.p = null; } }

    private static void junta(Onda w, long limite) {
        Minecraft mc = Minecraft.getInstance(); var l = mc.level; var B = mc.getBlockRenderer(); RandomSource r = RandomSource.create(); var m = new BlockPos.MutableBlockPos(); var v = new BlockPos.MutableBlockPos();
        while (!w.lista) {
            if (w.p == null) { w.p = new BufferBuilder(4096); w.p.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR); }
            List<int[]> q = orden[w.r];
            while (w.x < q.size()) {
                // el reloj manda, salvo que la onda ya venga llegando a este anillo
                if ((w.x & 7) == 7 && System.nanoTime() > limite && w.r > w.t * PASO + 1) return; int[] p = q.get(w.x++); m.set(w.c.getX() + p[0], w.c.getY() + p[1], w.c.getZ() + p[2]); var st = l.getBlockState(m); if (st.isAir() || !st.getFluidState().isEmpty()) continue; boolean hoja = st.is(BlockTags.LEAVES); var mo = B.getBlockModel(st);
                for (Direction d : Direction.values()) { v.setWithOffset(m, d); if (hoja && l.getBlockState(v).is(BlockTags.LEAVES)) continue; if (!Block.shouldRenderFace(st, l, m, d, v)) continue; r.setSeed(st.getSeed(m)); int capa = 0; for (BakedQuad b : mo.getQuads(st, d, r)) { if (capa++ > 0) break; int k = celda(b.getSprite()); if (k >= 0) cara(w, b, k, m, d); } }
            }
            var R = w.p.end(); w.p = null; if (R.drawState().vertexCount() > 0) { Anillo_ a = new Anillo_(); a.d0 = w.r - 1.8F; a.d1 = w.r + 2.8F; a.b = new VertexBuffer(VertexBuffer.Usage.STATIC); a.b.bind(); caras += R.drawState().vertexCount() / 4; a.b.upload(R); VertexBuffer.unbind(); w.a.add(a); } else R.release();
            w.x = 0; if (++w.r > w.radio) w.lista = true;
        }
    }
    private static void cara(Onda w, BakedQuad b, int k, BlockPos p, Direction d) {
        int[] a = b.getVertices(); int s = a.length / 4; var sp = b.getSprite(); float X = k % porFila, Y = k / porFila; int ex = d.getAxis() == Direction.Axis.X ? 255 : 0, ey = d.getAxis() == Direction.Axis.Y ? 255 : 0, ez = d.getAxis() == Direction.Axis.Z ? 255 : 0;
        for (int i = 0; i < 4; i++) { float x = Float.intBitsToFloat(a[i * s]) + p.getX() - (float) w.o.x + d.getStepX() * .004F, y = Float.intBitsToFloat(a[i * s + 1]) + p.getY() - (float) w.o.y + d.getStepY() * .004F, z = Float.intBitsToFloat(a[i * s + 2]) + p.getZ() - (float) w.o.z + d.getStepZ() * .004F; float U = Mth.clamp((float) sp.getUOffset(Float.intBitsToFloat(a[i * s + 4])) / 16, .002F, .998F), V = Mth.clamp((float) sp.getVOffset(Float.intBitsToFloat(a[i * s + 5])) / 16, .002F, .998F); w.p.vertex(x, y, z).uv((X + U) / porFila, (Y + V) / filas).color(ex, ey, ez, 255).endVertex(); }
    }
    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        // la lamina se llena de a poco al entrar al mundo, no en medio de una pelea
        if (porCalentar != null && tela != null) { var at = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS); for (int i = 0; i < 12 && porCalentar.hasNext(); i++) { TextureAtlasSprite q = at.getSprite(ResourceLocation.parse(porCalentar.next())); if (!q.contents().name().getPath().equals("missingno")) celda(q); } if (!porCalentar.hasNext()) porCalentar = null; }
        if (ONDAS.isEmpty()) return; if (Minecraft.getInstance().level == null) { ONDAS.forEach(Venas::suelta); ONDAS.clear(); return; }
        long t0 = System.nanoTime(); for (Onda w : ONDAS) { w.t++; if (!w.lista) junta(w, t0 + TOPE); } ONDAS.removeIf(w -> { if (w.t <= (w.radio + 9.8F) / PASO) return false; suelta(w); return true; }); long q = System.nanoTime() - t0; junta += q; peor = Math.max(peor, q); ticks++;
    }
    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ONDAS.isEmpty() || programa == null || tela == null) return; long t0 = System.nanoTime(); Vec3 c = e.getCamera().getPosition(); PoseStack s = e.getPoseStack();
        RenderSystem.enableDepthTest(); RenderSystem.depthMask(false); RenderSystem.enableBlend(); RenderSystem.disableCull(); RenderSystem.enablePolygonOffset(); RenderSystem.polygonOffset(-1, -10); RenderSystem.setShaderTexture(0, tela.getId()); RenderSystem.setShader(() -> programa); programa.safeGetUniform("Lado").set((float) lado);
        programa.setSampler("Sampler0", tela.getId()); programa.PROJECTION_MATRIX.set(e.getProjectionMatrix());
        for (Onda w : ONDAS) { float fr = (w.t + e.getPartialTick()) * PASO; s.pushPose(); s.translate(w.o.x - c.x, w.o.y - c.y, w.o.z - c.z); programa.MODEL_VIEW_MATRIX.set(s.last().pose()); programa.COLOR_MODULATOR.set((w.color >> 16 & 255) / 255F, (w.color >> 8 & 255) / 255F, (w.color & 255) / 255F, 1F); programa.safeGetUniform("Frente").set(fr); programa.safeGetUniform("Radio").set((float) w.radio); programa.apply();
            for (Anillo_ a : w.a) { if (fr < a.d0 || fr - 7.3F > a.d1) continue; a.b.bind(); a.b.draw(); trazos++; } programa.clear(); s.popPose(); }
        VertexBuffer.unbind(); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.polygonOffset(0, 0); RenderSystem.disablePolygonOffset(); RenderSystem.enableCull(); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend(); RenderSystem.depthMask(true); nanos += System.nanoTime() - t0; cuadros++;
    }
}
