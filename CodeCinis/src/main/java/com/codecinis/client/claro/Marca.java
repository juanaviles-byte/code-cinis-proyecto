package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.client.LiveBook;
import com.codecinis.client.libro.Library;
import com.codecinis.core.soberano.Brote;
import com.codecinis.net.BookFx;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Se nota que funcionó: sobre lo que un conjuro propio alcanzó se cierra un marco del color de la acción, con el dibujo del
 * conjuro encima. Si el efecto dura, bajo el dibujo hay una raya que se acorta. Son rectángulos: no gasta partículas.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Marca {
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final int TOPE = 6, CIERRA = 5, SE_VA = 5;
    /** Nunca menos de medio segundo a la vista. */
    private static final int MINIMO = 12;

    private static final class Una {
        String dibujo;
        int ser, color, desde, dura;
        double x, y, z;
        float ancho, alto;
        boolean raya;
    }

    private static final List<Una> TODAS = new ArrayList<>();
    /** Aliento de Brasa no dice a quién alcanzó: se mira un instante después quién quedó herido. */
    private static double alientoX, alientoY, alientoZ, alientoLejos;
    private static int aliento = -1;

    private Marca() { }

    static void olvida() { TODAS.clear(); aliento = -1; }

    // ---------------------------------------------------------------- de dónde llegan

    /** Un conjuro de la clase 42 tocó algo. */
    public static void brote(Brote b, int ser, double x, double y, double z, int dato) {
        switch (b) {
            case MANO -> pon("mano_de_abajo", ser, x, y, z, dato, 0);
            case COSTRA -> pon("costra", ser, x, y, z, dato, 0);
            case BLINDA -> pon("costra", ser, x, y, z, dato, 0xFFC93C);
            case PLACA -> pon("costra", -1, x, y + .5, z, 0, 0xFFC93C);
            case PLOMADA -> pon("plomada", cerca(x, y, z, 1.5), x, y, z, dato, 0);
            // Donde quedó el corrupto: ahí se ve que cambiaron de lugar.
            case PUERTA -> { if ((dato & 16) == 0) pon("puerta", -1, x, y, z, 24, 0); }
            default -> { }
        }
    }

    /** Un conjuro básico tocó algo. */
    public static void efecto(BookFx f) {
        switch (f.kind()) {
            case SPARK_HIT, SPARK_HIT_SMALL -> { if (f.a() == 0 && f.b() == 0 && f.c() == 0) pon("chispa", cerca(f.x(), f.y(), f.z(), 1.5), f.x(), f.y() - .5, f.z(), 0, 0); }
            case CANDLE_LIT -> pon("candil", -1, f.x(), f.y() - .4, f.z(), 0, 0);
            case EMBER_BREATH -> {
                aliento = Claro.ticks + 3;
                alientoX = f.x();
                alientoY = f.y();
                alientoZ = f.z();
                alientoLejos = Math.abs(f.b());
            }
            case DEW -> pon("rocio", f.entity(), f.x(), f.y(), f.z(), 0, 0);
            case ROOT_HOLD -> pon("raiz", cerca(f.x(), f.y(), f.z(), 1), f.x(), f.y(), f.z(), (int) f.b(), 0);
            case SPROUT -> pon("brote", -1, f.x(), f.y(), f.z(), 0, 0);
            case CALL_ANSWER -> pon("llamado", cerca(f.x(), f.y(), f.z(), 1.5), f.x(), f.y(), f.z(), 30, 0);
            default -> { }
        }
    }

    private static int cerca(double x, double y, double z, double r) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return -1;
        LivingEntity mejor = null;
        for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, new AABB(x, y, z, x, y, z).inflate(r), q -> q != Minecraft.getInstance().player && q.isAlive()))
            if (mejor == null || q.distanceToSqr(x, y, z) < mejor.distanceToSqr(x, y, z)) mejor = q;
        return mejor == null ? -1 : mejor.getId();
    }

    /** @param dura cuánto dura el efecto, en ticks; cero si es de un instante */
    private static void pon(String conjuro, int ser, double x, double y, double z, int dura, int color) {
        ClientLevel l = Minecraft.getInstance().level;
        // Solo lo de quien juega. Sobre uno mismo no: en primera persona no se vería.
        if (l == null || !Ajustes.marca() || !Claro.esMio() || ser >= 0 && ser == Minecraft.getInstance().player.getId()) return;
        Fichas.Conjuro c = Fichas.conjuro(conjuro);
        Una u = new Una();
        u.dibujo = "codecinis:" + conjuro;
        u.ser = ser;
        u.x = x;
        u.y = y;
        u.z = z;
        u.color = color != 0 ? color : c == null ? 0xFFFFFF : c.color();
        u.desde = Claro.ticks;
        u.raya = dura > 20;
        u.dura = Math.max(MINIMO, dura > 0 ? dura : c == null ? 16 : c.marca());
        Entity q = ser < 0 ? null : l.getEntity(ser);
        u.ancho = q == null ? .8F : q.getBbWidth();
        u.alto = q == null ? .8F : q.getBbHeight();
        TODAS.removeIf(o -> o.ser == ser && ser >= 0 && o.dibujo.equals(u.dibujo));
        if (TODAS.size() >= TOPE) TODAS.remove(0);
        TODAS.add(u);
    }

    @SubscribeEvent
    public static void alPasarMarca(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TODAS.isEmpty() && aliento < 0) return;
        TODAS.removeIf(u -> Claro.ticks - u.desde > u.dura);
        ClientLevel l = Minecraft.getInstance().level;
        if (aliento >= 0 && Claro.ticks >= aliento && l != null) {
            aliento = -1;
            int n = 0;
            for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, new AABB(alientoX, alientoY, alientoZ, alientoX, alientoY, alientoZ).inflate(alientoLejos + 1, 3, alientoLejos + 1), q -> q.hurtTime > 0))
                if (n++ < 4) pon("aliento_de_brasa", q.getId(), q.getX(), q.getY(), q.getZ(), 0, 0);
        }
    }

    // ---------------------------------------------------------------- el dibujo

    @SubscribeEvent
    public static void alDibujarMarca(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || TODAS.isEmpty()) return;
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        if (p == null || m.level == null || m.options.hideGui) return;
        long de = Linea.empieza();
        VertexConsumer v = m.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucentEmissive(LISO));
        Vec3 camara = e.getCamera().getPosition();
        for (Una u : TODAS) una(m, v, e.getPoseStack(), e.getCamera().rotation(), camara, u, e.getPartialTick());
        Linea.suma(de);
    }

    private static void una(Minecraft m, VertexConsumer v, PoseStack pila, org.joml.Quaternionf gira, Vec3 camara, Una u, float parcial) {
        Entity q = u.ser < 0 ? null : m.level.getEntity(u.ser);
        if (q != null) {
            // Sigue al blanco; si muere, la marca termina donde cayó.
            u.x = Mth.lerp(parcial, q.xo, q.getX());
            u.y = Mth.lerp(parcial, q.yo, q.getY());
            u.z = Mth.lerp(parcial, q.zo, q.getZ());
        }
        float edad = Claro.ticks - u.desde + parcial;
        float cierra = Mth.clamp(edad / CIERRA, 0, 1), queda = Mth.clamp((u.dura - edad) / SE_VA, 0, 1);
        cierra = 1 - (1 - cierra) * (1 - cierra);
        // El marco, entero al principio; si el efecto dura, después queda más tenue para no tapar la pelea.
        float fuerza = queda * (u.raya && edad > 16 ? .55F : 1), abre = 1 + (1 - cierra) * .7F;
        double cy = u.y + u.alto / 2;
        double lejos = camara.distanceTo(new Vec3(u.x, cy, u.z));
        pila.pushPose();
        pila.translate(u.x - camara.x, cy - camara.y, u.z - camara.z);
        pila.mulPose(gira);
        pila.scale(-1, 1, 1);
        // Un paso hacia quien mira, para que el cuerpo del blanco no lo tape.
        pila.translate(0, 0, -Math.min(u.ancho * .8F + .1F, lejos * .5F));
        Matrix4f t = pila.last().pose();
        float w = (u.ancho / 2 + .22F) * abre, h = (u.alto / 2 + .12F) * abre, g = (float) Mth.clamp(lejos * .006, .03, .12), l = Math.min(w, h) * .55F;
        int c = u.color;
        for (int i = 0; i < 4; i++) {
            float a = (i & 1) == 0 ? -1 : 1, b = (i & 2) == 0 ? -1 : 1;
            // Primero un borde oscuro: se ve igual sobre la nieve, el pasto o la noche.
            esquina(v, t, a, b, w, h, l, g * 1.9F, .002F, 0x100E14, fuerza * .7F);
            esquina(v, t, a, b, w, h, l, g, 0, c, fuerza);
        }
        // El dibujo del conjuro sobre la cabeza. Lejos, crece un poco para que se siga leyendo.
        float punto = (float) Mth.clamp(lejos * .0052, .026, .085) * (.6F + .4F * cierra), lado = punto * 12, x = -lado / 2, y = u.alto / 2 + .2F + punto * 3;
        String libro = LiveBook.book();
        cuadro(v, t, x - punto, y - punto, x + lado + punto, y + lado + punto, .002F, c, queda);
        cuadro(v, t, x, y, x + lado, y + lado, .001F, Library.paper(libro), queda);
        int[] d = Library.flat(libro, u.dibujo, 0, Linea.figura(libro, u.dibujo));
        if (d != null) for (int i = 0; i < d.length; i++) {
            if (d[i] == 0) continue;
            int n = 1;
            while ((i + n) % 12 != 0 && d[i + n] == d[i]) n++;
            float px = x + i % 12 * punto, py = y + lado - i / 12 * punto;
            cuadro(v, t, px, py - punto, px + n * punto, py, 0, d[i], queda);
            i += n - 1;
        }
        if (u.raya) {
            float k = Mth.clamp(1 - edad / u.dura, 0, 1);
            cuadro(v, t, x - punto, y - punto * 3.5F, x + lado + punto, y - punto * 1.5F, .002F, 0x100E14, queda * .8F);
            cuadro(v, t, x - punto, y - punto * 3.5F, x - punto + (lado + punto * 2) * k, y - punto * 1.5F, .001F, c, queda);
        }
        pila.popPose();
    }

    private static void esquina(VertexConsumer v, Matrix4f t, float a, float b, float w, float h, float l, float g, float z, int c, float f) {
        cuadro(v, t, Math.min(a * w, a * (w - l)), b * h - g / 2, Math.max(a * w, a * (w - l)), b * h + g / 2, z, c, f);
        cuadro(v, t, a * w - g / 2, Math.min(b * h, b * (h - l)), a * w + g / 2, Math.max(b * h, b * (h - l)), z, c, f);
    }

    /** Un rectángulo de cara a quien mira. {@code z} mayor queda más atrás. */
    private static void cuadro(VertexConsumer v, Matrix4f t, float x0, float y0, float x1, float y1, float z, int c, float f) {
        punto(v, t, x0, y0, z, c, f);
        punto(v, t, x1, y0, z, c, f);
        punto(v, t, x1, y1, z, c, f);
        punto(v, t, x0, y1, z, c, f);
    }

    private static void punto(VertexConsumer v, Matrix4f t, float x, float y, float z, int c, float f) {
        v.vertex(t, x, y, z).color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, f).uv(.5F, .5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }
}
