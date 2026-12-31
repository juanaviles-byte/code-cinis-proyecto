package com.codecinis.client.mas;

import com.codecinis.core.partes.Partes;
import com.codecinis.mas.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

/** Como se ven en el mundo un cuerpo levantado y uno vencido. */
final class Dibujos {
    private Dibujos() { }
    static final class DeLevantado extends EntityRenderer<Levantado> {
        DeLevantado(EntityRendererProvider.Context c) { super(c); shadowRadius = .5F; }
        @Override public ResourceLocation getTextureLocation(Levantado e) { return TextureAtlas.LOCATION_BLOCKS; }
        @Override public void render(Levantado e, float giro, float t, PoseStack s, MultiBufferSource b, int luz) {
            Quimera.Pose p = new Quimera.Pose(); p.edad = e.tickCount + t; p.anda = e.walkAnimation.position(t); p.paso = e.walkAnimation.speed(t); float cuerpo = Mth.rotLerp(t, e.yBodyRotO, e.yBodyRot); p.mira = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(t, e.yHeadRotO, e.yHeadRot) - cuerpo), -60, 60); p.inclina = Mth.lerp(t, e.xRotO, e.getXRot()); float g = e.getAttackAnim(t); if (e.swingingArm == InteractionHand.OFF_HAND) p.golpeI = g; else p.golpeD = g; p.cierra = e.cerrado(); float a = e.nacio < 0 ? 0 : e.tickCount + t - e.nacio; p.armado = a < 56 ? a : -1;
            s.pushPose(); s.scale(e.escala(), e.escala(), e.escala()); s.mulPose(Axis.YP.rotationDegrees(180 - cuerpo)); if (e.deathTime > 0) p.tendido = Math.min(1, (e.deathTime + t) / 14); boolean avisa = e.apunta() != 0 && e.tickCount % 6 < 3; int tapa = OverlayTexture.pack(OverlayTexture.u(avisa ? .5F : 0), OverlayTexture.v(e.hurtTime > 0 || e.deathTime > 0)); Quimera.dibuja(s, b, e.receta(), e.hecho(), e.bloque(), p, luz, tapa); s.popPose(); super.render(e, giro, t, s, b, luz);
        }
    }
    static final class DeCadaver extends EntityRenderer<Cadaver> {
        DeCadaver(EntityRendererProvider.Context c) { super(c); }
        @Override public ResourceLocation getTextureLocation(Cadaver e) { return TextureAtlas.LOCATION_BLOCKS; }
        @Override public void render(Cadaver e, float giro, float t, PoseStack s, MultiBufferSource b, int luz) { Quimera.Pose p = new Quimera.Pose(); p.tendido = 1; p.edad = 0; p.inclina = 20; s.pushPose(); s.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot())); Quimera.dibuja(s, b, e.receta(), Partes.Hecho.CARNE, "", p, luz, OverlayTexture.NO_OVERLAY); s.popPose(); }
    }
}
