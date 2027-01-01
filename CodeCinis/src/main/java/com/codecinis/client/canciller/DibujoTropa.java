package com.codecinis.client.canciller;

import com.codecinis.canciller.Tropa;
import com.codecinis.client.calidad.Calidad;
import com.codecinis.core.guerra.Batalla.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Un grupo de gente, dibujado de una vez: son tantos como fuerza le queda a la pieza. Para el juego es uno solo, y por eso una batalla
 * entera pesa como un corral. En un equipo chico se ve uno por grupo. Adelante va quien lleva la seña de la pieza.
 */
final class DibujoTropa extends LivingEntityRenderer<Tropa, PlayerModel<Tropa>> {
    private static final Cual[] ES = Cual.values(); private static final ResourceLocation[] PIEL = new ResourceLocation[6]; private static final ResourceLocation[][] ROPA = new ResourceLocation[2][ES.length]; private static final ResourceLocation CABALLO = new ResourceLocation("textures/entity/horse/horse_brown.png");
    static { for (int i = 0; i < 6; i++) PIEL[i] = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/portador/persona_" + i + ".png"); for (Cual e : ES) { ROPA[0][e.ordinal()] = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/tropa/mia_" + e.clave() + ".png"); ROPA[1][e.ordinal()] = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/tropa/suya_" + e.clave() + ".png"); } }
    private static final double[][] DE_A = {{0, .55}, {-.62, -.4}, {.62, -.4}}, MONTADOS = {{-.55, .3}, {.7, -.5}, {0, 0}};
    private final ModelPart caballo; private int cual;

    private static final class Cuerpo extends PlayerModel<Tropa> {
        Cuerpo(ModelPart p) { super(p, false); }
        @Override public void setupAnim(Tropa q, float paso, float cuanto, float edad, float lado, float alza) {
            riding = ES[q.es()] == Cual.CABALLO; super.setupAnim(q, paso, cuanto, edad, lado, alza); Postura w = Postura.values()[Math.min(2, q.postura())]; if (cuanto < .15F && w == Postura.SOSTIENE && !riding) { rightLeg.zRot = .1F; leftLeg.zRot = -.1F; body.xRot = .12F; leftArm.xRot = -1.1F; leftArm.yRot = .5F; } else if (cuanto < .15F && w == Postura.ATACA) { rightArm.xRot -= .35F; body.xRot = .05F; }
            hat.copyFrom(head); jacket.copyFrom(body); leftSleeve.copyFrom(leftArm); rightSleeve.copyFrom(rightArm); leftPants.copyFrom(leftLeg); rightPants.copyFrom(rightLeg);
        }
    }
    private final class Viste extends RenderLayer<Tropa, PlayerModel<Tropa>> {
        Viste() { super(DibujoTropa.this); }
        @Override public void render(PoseStack s, MultiBufferSource b, int luz, Tropa q, float paso, float cuanto, float pa, float edad, float lado, float alza) { getParentModel().renderToBuffer(s, b.getBuffer(RenderType.entityCutoutNoCull(ROPA[q.lado() & 1][Math.min(5, q.es())])), luz, LivingEntityRenderer.getOverlayCoords(q, 0), 1, 1, 1, 1); }
    }
    DibujoTropa(EntityRendererProvider.Context c) {
        super(c, new Cuerpo(c.bakeLayer(ModelLayers.PLAYER)), .5F); addLayer(new Viste()); addLayer(new ItemInHandLayer<>(this, c.getItemInHandRenderer())); caballo = c.bakeLayer(ModelLayers.HORSE); ModelPart cu = caballo.getChild("body"), ca = caballo.getChild("head_parts"); for (String n : new String[] {"left_saddle_mouth", "right_saddle_mouth", "left_saddle_line", "right_saddle_line", "head_saddle", "mouth_saddle_wrap"}) if (ca.hasChild(n)) ca.getChild(n).visible = false; if (cu.hasChild("saddle")) cu.getChild("saddle").visible = false; for (String n : new String[] {"left_hind_baby_leg", "right_hind_baby_leg", "left_front_baby_leg", "right_front_baby_leg"}) if (caballo.hasChild(n)) caballo.getChild(n).visible = false;
    }
    @Override public ResourceLocation getTextureLocation(Tropa q) { return PIEL[Math.floorMod(q.getId() * 3 + cual * 2 + q.lado(), 6)]; }
    @Override protected boolean shouldShowName(Tropa q) { return false; }
    @Override protected float getAttackAnim(Tropa q, float pa) { float t = q.tickCount + pa - q.pego - cual * 3; return t < 0 || t > 9 ? 0 : t / 9; }
    @Override protected void scale(Tropa q, PoseStack s, float pa) { s.scale(.92F, .92F, .92F); }

    @Override public void render(Tropa q, float giro, float pa, PoseStack s, MultiBufferSource b, int luz) {
        boolean monta = ES[Math.min(5, q.es())] == Cual.CABALLO, rey = ES[Math.min(5, q.es())] == Cual.REY; int n = !Calidad.desde(Calidad.NORMAL) || rey ? 1 : Math.min(monta || !Calidad.desde(Calidad.ALTO) ? 2 : 3, q.vida()); if (q.distanceToSqr(entityRenderDispatcher.camera.getPosition()) > 56 * 56) n = 1; float g = Mth.rotLerp(pa, q.yBodyRotO, q.yBodyRot) * Mth.DEG_TO_RAD, si = Mth.sin(g), co = Mth.cos(g);
        for (int i = 0; i < n; i++) { cual = i; double[] d = n == 1 ? new double[] {0, 0} : monta ? MONTADOS[i] : DE_A[i]; s.pushPose(); s.translate(d[0] * co - d[1] * si, 0, d[0] * si + d[1] * co); if (monta) { montura(q, pa, s, b, luz, g); s.translate(0, .72F, 0); } super.render(q, giro, pa, s, b, luz); s.popPose(); } cual = 0; sena(q, s, b, luz, g, monta);
    }
    private void montura(Tropa q, float pa, PoseStack s, MultiBufferSource b, int luz, float g) {
        float paso = q.walkAnimation.position(pa) * .7F, cu = Math.min(1, q.walkAnimation.speed(pa)); String[] pata = {"left_hind_leg", "right_hind_leg", "left_front_leg", "right_front_leg"}; for (int i = 0; i < 4; i++) caballo.getChild(pata[i]).xRot = Mth.cos(paso + (i == 0 || i == 3 ? 0 : Mth.PI)) * .7F * cu; caballo.getChild("head_parts").xRot = .45F + Mth.sin(paso * 2) * .08F * cu; s.pushPose(); s.mulPose(Axis.YP.rotation(Mth.PI - g)); s.scale(-1, -1, 1); s.translate(0, -1.501F, 0); caballo.render(s, b.getBuffer(RenderType.entityCutoutNoCull(CABALLO)), luz, LivingEntityRenderer.getOverlayCoords(q, 0)); s.popPose();
    }
    /** El estandarte: un palo y la seña, a la espalda del primero. De lejos es lo que dice quien es quien. */
    private void sena(Tropa q, PoseStack s, MultiBufferSource b, int luz, float g, boolean monta) {
        float al = monta ? 2.5F : 1.9F, u0 = q.es() * 16 / 128F, v0 = q.lado() * 16 / 64F, u1 = u0 + 16 / 128F, v1 = v0 + 16 / 64F; s.pushPose(); s.translate(Mth.sin(g) * .3F, 0, -Mth.cos(g) * .3F); s.mulPose(Axis.YP.rotationDegrees(-entityRenderDispatcher.camera.getYRot())); var m = s.last(); VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(MesaMando.HOJA)); caja(v, m, -.035F, .9F, .035F, al + .1F, .01F, 1.5F / 128, 44 / 64F, 1.6F / 128, 45 / 64F, luz); caja(v, m, -.34F, al, .34F, al + .68F, 0, u0, v0, u1, v1, luz); s.popPose();
    }
    private static void caja(VertexConsumer v, PoseStack.Pose m, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int luz) { p(v, m, x0, y0, z, u1, v1, luz); p(v, m, x1, y0, z, u0, v1, luz); p(v, m, x1, y1, z, u0, v0, luz); p(v, m, x0, y1, z, u1, v0, luz); }
    private static void p(VertexConsumer v, PoseStack.Pose m, float x, float y, float z, float u, float w, int luz) { v.vertex(m.pose(), x, y, z).color(255, 255, 255, 255).uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luz).normal(m.normal(), 0, 1, 0).endVertex(); }
}
