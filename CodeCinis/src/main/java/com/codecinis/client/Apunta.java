package com.codecinis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * La marca de dónde caería el conjuro. Arcane Controller avisa cuando el gatillo está a medio camino («apunta»); con el libro
 * activo se dibuja una marca simple en lo que se mira. En combate la vista queda limpia: no aparece si el jugador pegó o
 * recibió daño en los últimos seis segundos. Lanzar sigue igual, con marca o sin ella.
 */
public final class Apunta {
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Hasta dónde se busca, en bloques: lo que alcanza Chispa. Y los ticks de calma que hacen falta. */
    private static final double ALCANCE = 12;
    private static final int CALMA = 120;
    private static final float MEDIO = .22F, ANCHO = .03F;
    private static boolean quiere;
    private static int ticks, pelea = -CALMA;

    private Apunta() { }

    /** Llega del mando: verdadero mientras el gatillo está a medio camino. */
    public static void pon(boolean si) { quiere = si; }

    static boolean seVe() {
        Minecraft mc = Minecraft.getInstance();
        return quiere && mc.player != null && mc.screen == null && ClientBook.isActive() && !com.codecinis.client.pulso.VistaPulso.lleva() && ticks - pelea > CALMA;
    }

    @SubscribeEvent
    public static void alPasarApunta(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            quiere = false;
            pelea = ticks - CALMA - 1;
        } else if (p.hurtTime > 0) {
            pelea = ticks;
        }
    }

    @SubscribeEvent
    public static void alPegarApunta(AttackEntityEvent e) {
        if (e.getEntity() == Minecraft.getInstance().player) pelea = ticks;
    }

    @SubscribeEvent
    public static void alDibujarApunta(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !seVe()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        float parcial = e.getPartialTick();
        Vec3 ojo = p.getEyePosition(parcial), mira = p.getViewVector(parcial);
        HitResult bloque = p.pick(ALCANCE, parcial, false);
        double hasta = bloque.getType() == HitResult.Type.MISS ? ALCANCE : bloque.getLocation().distanceTo(ojo);
        EntityHitResult ser = ProjectileUtil.getEntityHitResult(p.level(), p, ojo, ojo.add(mira.scale(hasta)), p.getBoundingBox().expandTowards(mira.scale(hasta)).inflate(1),
                (Entity q) -> q instanceof LivingEntity && q.isAlive() && !q.isSpectator(), .3F);
        if (ser == null && bloque.getType() == HitResult.Type.MISS) return;
        Vec3 en = ser != null ? ser.getEntity().getBoundingBox().getCenter() : bloque.getLocation().subtract(mira.scale(.05));
        Vec3 camara = e.getCamera().getPosition();
        PoseStack pila = e.getPoseStack();
        pila.pushPose();
        pila.translate(en.x - camara.x, en.y - camara.y, en.z - camara.z);
        Matrix4f m = pila.last().pose();
        Matrix3f g = pila.last().normal();
        // De cara a quien mira: cuatro esquinas de un marco, del color de la Brasa.
        float rx = g.m00(), ry = g.m10(), rz = g.m20(), sx = g.m01(), sy = g.m11(), sz = g.m21();
        VertexConsumer out = mc.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucentEmissive(LISO));
        for (int i = 0; i < 4; i++) {
            float a = (i & 1) == 0 ? -1 : 1, b = (i & 2) == 0 ? -1 : 1;
            barra(out, m, rx, ry, rz, sx, sy, sz, a * MEDIO, b * MEDIO, a * (MEDIO - .1F), b * MEDIO);
            barra(out, m, rx, ry, rz, sx, sy, sz, a * MEDIO, b * MEDIO, a * MEDIO, b * (MEDIO - .1F));
        }
        pila.popPose();
    }

    /** Un tramo delgado entre dos puntos del marco. */
    private static void barra(VertexConsumer out, Matrix4f m, float rx, float ry, float rz, float sx, float sy, float sz, float a0, float b0, float a1, float b1) {
        float da = a1 == a0 ? ANCHO : 0, db = b1 == b0 ? ANCHO : 0;
        punto(out, m, rx, ry, rz, sx, sy, sz, a0 - da, b0 - db);
        punto(out, m, rx, ry, rz, sx, sy, sz, a1 - da, b1 - db);
        punto(out, m, rx, ry, rz, sx, sy, sz, a1 + da, b1 + db);
        punto(out, m, rx, ry, rz, sx, sy, sz, a0 + da, b0 + db);
    }

    private static void punto(VertexConsumer out, Matrix4f m, float rx, float ry, float rz, float sx, float sy, float sz, float a, float b) {
        out.vertex(m, rx * a + sx * b, ry * a + sy * b, rz * a + sz * b).color(1F, .6F, .2F, .9F).uv(.5F, .5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }
}
