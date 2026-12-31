package com.codecinis.client.grimorios;

import com.codecinis.client.armadura.*;
import com.codecinis.client.libros.OtrosLibros;
import com.codecinis.client.viva.DibujoVivo;
import com.codecinis.grimorios.Portador;
import com.codecinis.viva.Lista;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Una persona con el traje de su clase, su objeto en una mano y su libro en la otra. El cuerpo es uno de seis; la ropa toma el color de la clase. */
public final class DibujoPortador extends LivingEntityRenderer<Portador, PlayerModel<Portador>> {
    private static final int CUERPOS = 6; private static final ResourceLocation[] PIEL = new ResourceLocation[CUERPOS]; private static final ResourceLocation ROPA = r("ropa"), ORILLA = r("orilla");
    static { for (int i = 0; i < CUERPOS; i++) PIEL[i] = r("persona_" + i); }
    private static ResourceLocation r(String n) { return ResourceLocation.fromNamespaceAndPath("codecinis", "textures/entity/portador/" + n + ".png"); }
    static String libro(int clase) { Lista l = Lista.de(clase); return l == null ? "ingeniero_de_lo_arcano" : l.name().toLowerCase(Locale.ROOT); }

    /** El cuerpo del juego, con las posturas de quien lleva un libro. */
    private static final class Cuerpo extends PlayerModel<Portador> {
        Cuerpo(ModelPart p) { super(p, false); }
        @Override public void setupAnim(Portador p, float paso, float cuanto, float edad, float lado, float alza) {
            super.setupAnim(p, paso, cuanto, edad, lado, alza); float k = Mth.clamp((p.tickCount - p.desde + edad - (int) edad) / 6F, 0, 1); k = k * k * (3 - 2 * k); leftArm.xRot = Mth.lerp(.8F, leftArm.xRot, -.95F); leftArm.yRot = .35F; leftArm.zRot = 0; body.y = 0; body.z = 0; head.y = 0; head.z = 0; leftLeg.y = rightLeg.y = 12; leftLeg.z = rightLeg.z = 0; leftArm.y = rightArm.y = 2; leftArm.z = rightArm.z = 0;
            switch (p.hace()) {
                case Portador.CONJURA -> { float t = Mth.sin(edad * .35F) * .08F; rightArm.xRot = Mth.lerp(k, rightArm.xRot, -2.5F + t); rightArm.yRot = Mth.lerp(k, rightArm.yRot, -.35F); rightArm.zRot = Mth.lerp(k, rightArm.zRot, .25F); leftArm.xRot = Mth.lerp(k, leftArm.xRot, -1.35F); }
                case Portador.GUARDA -> { rightArm.xRot = Mth.lerp(k, rightArm.xRot, -1.35F); rightArm.yRot = Mth.lerp(k, rightArm.yRot, -.7F); leftArm.xRot = Mth.lerp(k, leftArm.xRot, -1.3F); leftArm.yRot = .6F; rightLeg.zRot = .12F * k; leftLeg.zRot = -.12F * k; }
                case Portador.RODILLAS -> { float b = 5.5F * k; body.xRot = .35F * k; body.y = b; head.y = b; head.xRot = .5F * k; rightArm.y = leftArm.y = 2 + b; rightArm.xRot = -.75F * k; rightArm.zRot = 0; leftArm.xRot = -.6F * k; leftArm.yRot = 0; rightLeg.y = leftLeg.y = 12 + b; leftLeg.z = rightLeg.z = 3.6F * k; rightLeg.xRot = -1.45F * k; leftLeg.xRot = 1.25F * k; rightLeg.y -= 1.2F * k; leftLeg.yRot = rightLeg.yRot = 0; }
                case Portador.SALUDA -> { rightArm.xRot = Mth.lerp(k, rightArm.xRot, -.6F); rightArm.zRot = Mth.lerp(k, rightArm.zRot, .15F); head.xRot += .3F * k * Mth.sin(Math.min(1, (p.tickCount - p.desde) / 30F) * Mth.PI); }
                default -> { }
            }
            hat.copyFrom(head); jacket.copyFrom(body); leftSleeve.copyFrom(leftArm); rightSleeve.copyFrom(rightArm); leftPants.copyFrom(leftLeg); rightPants.copyFrom(rightLeg);
        }
    }
    private static final class Vestido extends RenderLayer<Portador, PlayerModel<Portador>> {
        Vestido(RenderLayerParent<Portador, PlayerModel<Portador>> p) { super(p); }
        @Override public void render(PoseStack s, MultiBufferSource b, int luz, Portador p, float paso, float cuanto, float parcial, float edad, float lado, float alza) {
            if (p.isInvisible()) return; int c = p.clase(), a = Vetas.color(c, false), o = Vetas.color(c, true), t = LivingEntityRenderer.getOverlayCoords(p, 0); PlayerModel<Portador> m = getParentModel();
            m.renderToBuffer(s, b.getBuffer(RenderType.entityCutoutNoCull(ROPA)), luz, t, tono(a >> 16), tono(a >> 8), tono(a), 1); m.renderToBuffer(s, b.getBuffer(RenderType.entityCutoutNoCull(ORILLA)), luz, t, (o >> 16 & 255) / 255F, (o >> 8 & 255) / 255F, (o & 255) / 255F, 1);
            Placas.viste(s, m, c, b, luz); DibujoVivo.viste(s, m, c, b, luz, edad);
            // Cada libro cuesta casi una decima de milesima, tambien el que no se alcanza a ver. En una pantalla se dibuja siempre.
            var q = s.last().pose(); double hasta = com.codecinis.client.calidad.Topes.libro(); if (com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m23() != 0 && q.m30() * q.m30() + q.m31() * q.m31() + q.m32() * q.m32() > hasta * hasta) return;
            s.pushPose(); m.translateToHand(HumanoidArm.LEFT, s); s.translate(.02F, .66F, -.12F); s.mulPose(Axis.XP.rotationDegrees(-90)); s.mulPose(Axis.YP.rotationDegrees(180)); s.scale(.5F, .5F, .5F); int h = p.hace(); OtrosLibros.dibuja(libro(c), 1 + p.nivel(), h == Portador.RODILLAS ? 0 : h == Portador.CONJURA ? 1 : .55F, edad / 20, s, b, luz); s.popPose();
        }
        /** Los colores mas oscuros se aclaran un poco: de noche tambien hay que poder verlo. */ private static float tono(int c) { return .16F + .84F * (c & 255) / 255F; }
    }
    public DibujoPortador(EntityRendererProvider.Context c) { super(c, new Cuerpo(c.bakeLayer(ModelLayers.PLAYER)), .5F); addLayer(new Vestido(this)); addLayer(new ItemInHandLayer<>(this, c.getItemInHandRenderer())); }
    @Override public ResourceLocation getTextureLocation(Portador p) { return PIEL[Math.floorMod(p.clase() * 5 + p.clase() / 6, CUERPOS)]; }
    @Override protected void scale(Portador p, PoseStack s, float parcial) { s.scale(.9375F, .9375F, .9375F); }
    @Override protected boolean shouldShowName(Portador p) { return false; }
}
