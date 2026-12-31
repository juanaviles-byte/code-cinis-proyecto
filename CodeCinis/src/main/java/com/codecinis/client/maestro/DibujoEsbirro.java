package com.codecinis.client.maestro;

import com.codecinis.CodeCinis;
import com.codecinis.client.soberano.Reloj;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.maestro.Esbirro;
import com.codecinis.maestro.Hongo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El esbirro: ocho cajas y una sola textura por hongo. Y las esporas que lleva encima un enemigo, hasta seis cubos chicos. */
public final class DibujoEsbirro extends MobRenderer<Esbirro, DibujoEsbirro.Modelo> {
    static final ModelLayerLocation CAPA = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "esbirro"), "main");
    private static final ResourceLocation[] PIEL = new ResourceLocation[Hongo.CUANTOS];
    /** Las cajas miden 10,5 puntos de alto: con esto cada etapa queda del porte que piden las reglas. */
    private static final float ALTO = 10.5F / 16;
    private static ModelPart espora;

    /** El sombrero mezclado como pigmento, con las motas del que acompaña. */
    private static final ResourceLocation[] MEZCLA = new ResourceLocation[Hongo.CUANTOS * Hongo.CUANTOS];
    static { for (int i = 0; i < Hongo.CUANTOS; i++) for (int o = 0; o < Hongo.CUANTOS; o++) if (i != o) MEZCLA[i * Hongo.CUANTOS + o] = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/entity/esbirro/" + Hongo.CLAVE[i] + "_" + Hongo.CLAVE[o] + ".png"); }
    static { for (int i = 0; i < PIEL.length; i++) PIEL[i] = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/entity/esbirro/" + Hongo.CLAVE[i] + ".png"); }

    static LayerDefinition cajas() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 11).addBox(-2.5F, -6, -2, 5, 6, 4), PartPose.offset(0, 23, 0));
        r.addOrReplaceChild("brazo_d", CubeListBuilder.create().texOffs(18, 11).addBox(-1, 0, -1, 1, 4, 2), PartPose.offset(-2.5F, 18.6F, 0));
        r.addOrReplaceChild("brazo_i", CubeListBuilder.create().texOffs(18, 11).mirror().addBox(0, 0, -1, 1, 4, 2), PartPose.offset(2.5F, 18.6F, 0));
        r.addOrReplaceChild("pie_d", CubeListBuilder.create().texOffs(24, 11).addBox(-1, 0, -1, 2, 1, 2), PartPose.offset(-1.4F, 23, 0));
        r.addOrReplaceChild("pie_i", CubeListBuilder.create().texOffs(24, 11).addBox(-1, 0, -1, 2, 1, 2), PartPose.offset(1.4F, 23, 0));
        r.addOrReplaceChild("sombrero", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -1, -4.5F, 9, 2, 9)
                .texOffs(36, 0).addBox(-3, -3, -3, 6, 2, 6).texOffs(36, 8).addBox(-1.5F, -4, -1.5F, 3, 1, 3), PartPose.offset(0, 17.5F, 0));
        r.addOrReplaceChild("espora", CubeListBuilder.create().texOffs(36, 12).addBox(-1, -1, -1, 2, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(m, 64, 32);
    }

    static final class Modelo extends EntityModel<Esbirro> {
        private final ModelPart todo, cuerpo, brazoD, brazoI, pieD, pieI, sombrero;

        Modelo(ModelPart t) {
            todo = t;
            cuerpo = t.getChild("cuerpo");
            brazoD = t.getChild("brazo_d");
            brazoI = t.getChild("brazo_i");
            pieD = t.getChild("pie_d");
            pieI = t.getChild("pie_i");
            sombrero = t.getChild("sombrero");
            t.getChild("espora").visible = false;
        }

        @Override public void setupAnim(Esbirro e, float paso, float fuerza, float edad, float cabeza, float mira) {
            float k = Mth.sin(paso * 1.4F) * Math.min(1, fuerza * 2), g = Mth.sin(attackTime * Mth.PI), quieto = Mth.sin(edad * .09F + e.getId());
            boolean caido = e.estado() == Esbirro.CAIDO, joven = e.etapa() >= Ramas.JOVEN;
            // El Brote todavía no tiene brazos.
            brazoD.visible = brazoI.visible = joven;
            pieD.xRot = k * .9F;
            pieI.xRot = -k * .9F;
            brazoD.xRot = -k * .8F - g * 1.6F;
            brazoI.xRot = k * .8F - g * 1.6F;
            brazoD.zRot = .18F;
            brazoI.zRot = -.18F;
            cuerpo.xRot = g * .5F;
            sombrero.y = 17.5F + (caido ? 0 : quieto * .15F - Math.abs(k) * .3F);
            sombrero.z = -g * 2;
            sombrero.xRot = caido ? .35F : g * .6F + mira * Mth.DEG_TO_RAD * .25F;
            sombrero.yRot = caido ? 0 : Mth.clamp(cabeza, -40, 40) * Mth.DEG_TO_RAD;
            sombrero.zRot = caido ? .3F : k * .07F;
        }

        @Override public void renderToBuffer(PoseStack pila, VertexConsumer v, int luz, int tinte, float r, float g, float b, float a) { todo.render(pila, v, luz, tinte, r, g, b, a); }
    }

    DibujoEsbirro(EntityRendererProvider.Context x) {
        super(x, new Modelo(x.bakeLayer(CAPA)), .22F);
        espora = x.bakeLayer(CAPA).getChild("espora");
    }

    @Override public ResourceLocation getTextureLocation(Esbirro e) { int o = Hongo.otro(e.mezcla()); return o < 0 ? PIEL[Mth.clamp(e.hongo(), 0, PIEL.length - 1)] : MEZCLA[e.hongo() * Hongo.CUANTOS + o]; }

    @Override protected void scale(Esbirro e, PoseStack pila, float parcial) {
        float s = Ramas.ALTO[Mth.clamp(e.etapa(), 0, Ramas.ADULTO)] / ALTO * VistaHongosGrandes.porte(e);
        pila.scale(s, s, s);
        shadowRadius = .3F * s;
    }

    /** Escondido, solo asoma el sombrero. Caído, queda de lado. */
    @Override protected void setupRotations(Esbirro e, PoseStack pila, float edad, float giro, float parcial) {
        super.setupRotations(e, pila, edad, giro, parcial);
        float alto = Ramas.ALTO[Mth.clamp(e.etapa(), 0, Ramas.ADULTO)] * VistaHongosGrandes.porte(e);
        if (e.estado() == Esbirro.ESCONDIDO) {
            pila.translate(0, -alto * .56F, 0);
        } else if (e.estado() == Esbirro.CAIDO) {
            pila.translate(0, alto * .22F, 0);
            pila.mulPose(Axis.ZP.rotationDegrees(82));
            pila.translate(0, -alto * .4F, 0);
        }
    }

    @Override protected float getFlipDegrees(Esbirro e) { return 0; }

    @Override public void render(Esbirro e, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
        long desde = Reloj.empieza();
        super.render(e, giro, parcial, pila, b, luz);
        Reloj.termina(desde);
    }

    /** Las esporas se pegan al cuerpo del enemigo, en una espiral corta, y giran con él. */
    @SubscribeEvent
    public static void alDibujar(RenderLivingEvent.Post<?, ?> ev) {
        if (!VistaMaestro.hayEsporas() || espora == null) return;
        LivingEntity q = ev.getEntity();
        VistaMaestro.Esporas s = VistaMaestro.sobre(q.getId());
        if (s == null || !q.isAlive()) return;
        long desde = Reloj.empieza();
        int color = s.color <= 0 || s.color > Hongo.CUANTOS ? Hongo.TURQUESA : Hongo.COLOR[s.color - 1];
        float r = (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, az = (color & 255) / 255F;
        PoseStack pila = ev.getPoseStack();
        VertexConsumer v = ev.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(PIEL[0]));
        pila.pushPose();
        pila.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(ev.getPartialTick(), q.yBodyRotO, q.yBodyRot)));
        float ancho = q.getBbWidth() * .5F, alto = q.getBbHeight();
        for (int i = 0; i < s.cuantas; i++) {
            float a = i * 2.4F + .5F;
            pila.pushPose();
            pila.translate(Mth.cos(a) * ancho, alto * (.3F + .1F * i), Mth.sin(a) * ancho);
            pila.mulPose(Axis.YP.rotation(-a));
            pila.scale(1.4F, 1.4F, 1.4F);
            espora.render(pila, v, ev.getPackedLight(), OverlayTexture.NO_OVERLAY, r, g, az, 1);
            pila.popPose();
        }
        pila.popPose();
        Reloj.termina(desde);
    }
}
