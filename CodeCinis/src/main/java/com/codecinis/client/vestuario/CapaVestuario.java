package com.codecinis.client.vestuario;

import com.codecinis.CodeCinis;
import com.codecinis.client.calidad.Topes;
import com.codecinis.core.vestuario.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Viste a seres que ya existen, sin tocar su modelo ni su inteligencia: una capa más sobre su dibujo. Sirve para cualquiera;
 * qué lleva cada uno lo dice quien llama a {@link #viste}. Si otro mod cambió el modelo de un ser, a ese no se lo toca.
 */
public final class CapaVestuario<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private record Quien(String ser, Function<LivingEntity, Vestido> viste) { }
    private static final Map<EntityType<?>, Quien> SERES = new LinkedHashMap<>();
    /** Nanosegundos desde la última vez que se leyó, para medir: todo, y solo lo nuestro. La diferencia es Minecraft vaciando lo que tenía a medias. */
    public static long nanos, propios; public static int vestidos;

    /** Una línea por ser, antes de que se armen los dibujos. {@code viste} se llama seguido: que solo busque lo ya armado. */
    @SuppressWarnings("unchecked")
    public static <E extends LivingEntity> void viste(EntityType<E> tipo, String ser, Function<E, Vestido> viste) { SERES.put(tipo, new Quien(ser, (Function<LivingEntity, Vestido>) (Function<?, ?>) viste)); }

    // ---- la hoja de materiales: una sola imagen para todos ----
    private static RenderType tipo;
    private static RenderType tipo() {
        if (tipo == null) {
            int n = Vestuario.HOJA; int[] px = Hoja.pinta(Vestuario.comun()); NativeImage i = new NativeImage(n, n, false);
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int c = px[y * n + x]; i.setPixelRGBA(x, y, c & 0xff00ff00 | (c & 255) << 16 | c >> 16 & 255); }
            ResourceLocation r = new ResourceLocation(CodeCinis.ID, "vestuario"); Minecraft.getInstance().getTextureManager().register(r, new DynamicTexture(i)); tipo = RenderType.entityCutoutNoCull(r);
        }
        return tipo;
    }

    // ---- la capa ----
    private final Quien quien; private final ModelPart[][] camino; private final float[][] partes;

    private CapaVestuario(RenderLayerParent<T, M> r, Quien q, ModelPart[][] camino) { super(r); quien = q; this.camino = camino; partes = new float[camino.length][]; for (int i = 0; i < partes.length; i++) partes[i] = new float[12]; }

    private static final class Pinta implements Armado.Salida {
        VertexConsumer c; int luz, tinte; float tono = 1;
        @Override public void v(float x, float y, float z, int k, float u, float v, boolean propia, float nx, float ny, float nz) { float q = (propia ? 1 : tono) / 255; c.vertex(x, y, z, (k >> 16 & 255) * q, (k >> 8 & 255) * q, (k & 255) * q, 1, u, v, tinte, propia ? LightTexture.FULL_BRIGHT : luz, nx, ny, nz); }
    }
    private static final Pinta PINTA = new Pinta();
    private static final float[] PLANO = {0, 0, -1};

    @Override public void render(PoseStack pila, MultiBufferSource b, int luz, T e, float paso, float anda, float parcial, float edad, float giro, float mira) {
        if (e.isInvisible()) return; Vestido v = quien.viste.apply(e); if (v == null || !v.cabe) return;
        long desde = System.nanoTime(); float[][] p = new float[camino.length][];
        for (int i = 0; i < camino.length; i++) {
            boolean ve = true; for (ModelPart q : camino[i]) ve &= q.visible; if (!ve) continue;
            pila.pushPose(); for (ModelPart q : camino[i]) q.translateAndRotate(pila); Matrix4f m = pila.last().pose(); float k = 1 / 16F; float[] a = p[i] = partes[i];
            a[0] = m.m00() * k; a[1] = -m.m10() * k; a[2] = m.m20() * k; a[3] = m.m30(); a[4] = m.m01() * k; a[5] = -m.m11() * k; a[6] = m.m21() * k; a[7] = m.m31(); a[8] = m.m02() * k; a[9] = -m.m12() * k; a[10] = m.m22() * k; a[11] = m.m32(); pila.popPose();
        }
        Senales s = v.pon(parcial); s.t = e.level().getGameTime() % 14_400_000L + (double) parcial; s.paso = paso; s.anda = Math.min(1, anda); s.golpe = e instanceof IronGolem g ? g.getAttackAnimationTick() / 10F : e.getAttackAnim(parcial);
        long antes = System.nanoTime(); PINTA.c = b.getBuffer(tipo()); long pausa = System.nanoTime() - antes; PINTA.luz = luz; PINTA.tono = v.tono; PINTA.tinte = LivingEntityRenderer.getOverlayCoords(e, 0);
        boolean plano = RenderSystem.getProjectionMatrix().m33() == 1; // en una pantalla no hay perspectiva
        v.armado.pinta(p, s, !plano && a2(p) > Topes.detalle() * Topes.detalle(), plano ? PLANO : null, v.suelo, PINTA);
        long total = System.nanoTime() - desde; nanos += total; propios += total - pausa; vestidos++;
    }
    private static float a2(float[][] p) { for (float[] a : p) if (a != null) return a[3] * a[3] + a[7] * a[7] + a[11] * a[11]; return 0; }

    /** Las partes del modelo por su nombre. Nulo si este modelo no las tiene. */
    private static ModelPart[] camino(EntityModel<?> m, String ruta) {
        String[] r = ruta.split("/"); List<ModelPart> l = new ArrayList<>(); ModelPart q = null;
        if (m instanceof HierarchicalModel<?> h) { q = h.root(); l.add(q); }
        else if (m instanceof HumanoidModel<?> h) { q = switch (r[0]) { case "head" -> h.head; case "hat" -> h.hat; case "body" -> h.body; case "right_arm" -> h.rightArm; case "left_arm" -> h.leftArm; case "right_leg" -> h.rightLeg; case "left_leg" -> h.leftLeg; default -> null; }; if (q == null) return null; l.add(q); r = Arrays.copyOfRange(r, 1, r.length); }
        else return null;
        for (String n : r) { if (!q.hasChild(n)) return null; q = q.getChild(n); l.add(q); }
        return l.toArray(new ModelPart[0]);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void suma(EntityRenderersEvent.AddLayers e, EntityType<?> tipo, Quien q) {
        try {
            if (!(((EntityRenderer) e.getRenderer((EntityType) tipo)) instanceof LivingEntityRenderer r)) return;
            Vestuario.Ser s = Vestuario.comun().ser(q.ser); ModelPart[][] c = new ModelPart[s.partes().size()][];
            for (int i = 0; i < c.length; i++) if ((c[i] = camino(r.getModel(), s.partes().get(i).ruta())) == null) { LogUtils.getLogger().info("Code Cinis: el modelo de {} es de otro mod; se deja sin vestir", tipo); return; }
            r.addLayer(new CapaVestuario(r, q, c));
        } catch (RuntimeException x) { LogUtils.getLogger().warn("Code Cinis: no se pudo vestir a {}", tipo, x); }
    }

    /** Las capas se suman al armarse los dibujos, y otra vez si se recargan los recursos. */
    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AlArmar { @SubscribeEvent public static void capas(EntityRenderersEvent.AddLayers e) { SERES.forEach((t, q) -> suma(e, t, q)); } }

    // ---- quiénes caben y qué notan ----
    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
    public static final class Mirador {
        private record Uno(LivingEntity e, Vestido v, int turno, double d) { }
        private static List<Uno> son = List.of();

        @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent t) {
            Minecraft mc = Minecraft.getInstance(); if (t.phase != TickEvent.Phase.END || SERES.isEmpty()) return; if (mc.level == null || mc.player == null) { son = List.of(); return; } if (mc.isPaused()) return;
            if (mc.level.getGameTime() % 5 == 0) elige(mc); for (Uno u : son) if (!u.e.isRemoved()) nota(mc, u.e, u.v);
        }

        private static void elige(Minecraft mc) {
            List<Uno> l = new ArrayList<>(); var c = mc.gameRenderer.getMainCamera().getPosition();
            for (Entity e : mc.level.entitiesForRendering()) { Quien q = SERES.get(e.getType()); if (q == null || !(e instanceof LivingEntity x)) continue; double d = x.distanceToSqr(c); if (d > 64 * 64) continue; Vestido v = q.viste.apply(x); if (v == null) continue;
                v.cabe = false; Vestuario.Ser s = v.armado.ser; double hasta = s.lejos() * Topes.vestidosLejos(); if (d < hasta * hasta) l.add(new Uno(x, v, s.turno(), d)); }
            int caben = Topes.vestidos(); if (l.size() > caben) { l.sort(Comparator.comparingInt(Uno::turno).thenComparingDouble(Uno::d)); l = new ArrayList<>(l.subList(0, caben)); }
            for (Uno u : l) u.v.cabe = true; son = l;
        }

        private static void nota(Minecraft mc, LivingEntity e, Vestido v) {
            Level m = e.level(); float[] a = v.va; double dx = e.getX() - v.x, dz = e.getZ() - v.z; v.x = e.getX(); v.z = e.getZ(); v.parado = dx * dx + dz * dz > 1e-5 ? 0 : v.parado + 1; a[0] = v.parado > 60 ? 1 : 0;
            float h = m.getTimeOfDay(1), s = h < .5F ? h * 4 : (h - 1) * 4; a[11] = s > 1 ? 2 - s : s < -1 ? -2 - s : s; a[1] = Mth.clamp((Math.abs(s) - .95F) * 5, 0, 1); a[12] = e.hurtTime / 10F;
            float t = m.getGameTime() % 1_000_000 * .013F + (float) (e.getX() * .02); a[3] = Mth.clamp(.32F + .22F * Mth.sin(t) + .16F * Mth.sin(t * 2.7F + 1) + m.getRainLevel(1) * .3F + (e.getY() > 110 ? .2F : 0), 0, 1);
            boolean cerca = false; for (var p : m.players()) if (!p.isSpectator() && p.distanceToSqr(e) < 25) { cerca = true; break; } a[7] = cerca ? 1 : 0;
            if (++v.mirada < 60 && !v.nuevo) { v.avanza(); return; } v.mirada = 0; // lo de abajo, cada tres segundos
            BlockPos p = e.blockPosition(); BlockState abajo = m.getBlockState(e.getOnPos()); int c = abajo.getMapColor(m, e.getOnPos()).col; if (c != 0) v.suelo = 0xff000000 | c;
            a[2] = m.isRainingAt(p.above(2)) ? 1 : 0; a[4] = a[2] > 0 || e.isInWater() ? 1 : 0; a[5] = fuego(m, p) ? 1 : 0; int alto = Mth.ceil(e.getBbHeight()); boolean techo = false; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); for (int i = 0; i < 4 && !techo; i++) techo = !m.getBlockState(q.setWithOffset(p, 0, alto + i, 0)).isAir(); a[6] = techo ? 1 : 0;
            a[8] = a[9] = a[10] = 0; for (Entity o : m.getEntities(e, e.getBoundingBox().inflate(6, 3, 6))) { if (o.getType() == e.getType()) a[10] = 1; else if (o instanceof AbstractVillager w && w.isBaby()) a[8] = 1; else if (o instanceof Animal) a[9] = 1; }
            v.avanza();
        }
        private static boolean fuego(Level m, BlockPos p) {
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int y = -1; y < 3; y++) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) { BlockState s = m.getBlockState(q.setWithOffset(p, x, y, z)); if (s.isAir()) continue; if (s.is(BlockTags.FIRE) || s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.CAMPFIRES) && s.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) return true; }
            return false;
        }
    }
}
