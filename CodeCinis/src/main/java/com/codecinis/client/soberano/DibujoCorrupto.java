package com.codecinis.client.soberano;

import com.codecinis.core.soberano.Especie;
import com.codecinis.soberano.Corrupto;
import com.codecinis.soberano.Dardo;
import com.codecinis.soberano.Formas;
import com.codecinis.soberano.Marea;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Los corruptos, los pernos y la marea. */
public final class DibujoCorrupto extends MobRenderer<Corrupto, DibujoCorrupto.Modelo> {
    private static final ResourceLocation[] PIEL = new ResourceLocation[Especie.cuantas()];

    static { for (Especie e : Especie.values()) PIEL[e.ordinal()] = Cajas.dibujo(e.id()); }

    static final class Modelo extends EntityModel<Corrupto> {
        Cajas c = Cajas.de("zombi");

        /** Cada especie se mueve a su manera: el zombi arrastra el brazo, el esqueleto abre el pecho y la araña corta en cruz. */
        @Override public void setupAnim(Corrupto e, float paso, float fuerza, float edad, float cabeza, float mira) {
            c = Cajas.de(e.especie().id());
            float g = Mth.lerp(edad - e.tickCount, e.pegaAntes, e.pega), k = Mth.sin(paso * .66F) * fuerza, r = Mth.DEG_TO_RAD;
            c.gira("cabeza", mira * r, cabeza * r, e.especie() == Especie.ZOMBI ? Mth.sin(edad * .07F) * .06F : 0);
            switch (e.especie()) {
                case ZOMBI -> {
                    c.gira("pierna_d", k * 1.1F, 0, 0);
                    c.gira("pierna_i", -k * .8F, 0, 0);
                    c.gira("brazo_d", -1 + Mth.cos(edad * .09F) * .06F - g * .5F, 0, .06F);
                    // Pesa: apenas se levanta al caminar y barre de lado al pegar.
                    c.gira("brazo_i", -g * 1.5F + Math.abs(k) * .12F, g * .9F, -.04F - g * .3F);
                    c.gira("cuerpo", 0, g * .18F, 0);
                }
                case ESQUELETO -> {
                    c.gira("pierna_d", k * 1.2F, 0, 0);
                    c.gira("pierna_i", -k * 1.2F, 0, 0);
                    c.gira("brazo_d", -k * .5F, 0, .12F + g * .5F);
                    c.gira("brazo_i", k * .5F, 0, -.12F - g * .5F);
                    float abre = .08F * Mth.sin(edad * .12F) + g * .75F;
                    c.gira("costilla_d", 0, abre, 0);
                    c.gira("costilla_i", 0, -abre, 0);
                }
                case ARANA -> {
                    for (int i = 0; i < 3; i++) {
                        float a = Mth.sin(paso * 1.1F + i * 2.1F) * fuerza;
                        c.gira("pata_d" + i, 0, a * .5F, Math.max(0, a) * .35F);
                        c.gira("pata_i" + i, 0, a * .5F, -Math.max(0, -a) * .35F);
                    }
                    float s = Mth.sin(g * Mth.PI) * .6F + g * .5F, q = Mth.sin(edad * .1F) * .05F;
                    c.gira("filo_d", -s + q, -g * .7F, 0);
                    c.gira("filo_i", -s - q, g * .7F, 0);
                }
            }
        }

        @Override public void renderToBuffer(PoseStack pila, VertexConsumer v, int luz, int tinte, float r, float g, float b, float a) { c.todo.render(pila, v, luz, tinte, r, g, b, a); }
    }

    public DibujoCorrupto(EntityRendererProvider.Context x) {
        super(x, new Modelo(), .5F);
        addLayer(new RenderLayer<>(this) {
            @Override public void render(PoseStack pila, MultiBufferSource b, int luz, Corrupto e, float p, float f, float parcial, float edad, float c, float m) {
                Cajas q = getParentModel().c;
                q.brillo.render(pila, b.getBuffer(q.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                if (com.codecinis.core.soberano.Silueta.es(e.pieza())) {
                    // La pieza prestada: delante y a un lado, y se inclina al pegar.
                    boolean baja = e.especie() == Especie.ARANA;
                    pila.pushPose();
                    pila.translate(baja ? -.35 : -.42, baja ? 1.0 : .75, baja ? -.55 : -.45);
                    pila.mulPose(Axis.XP.rotationDegrees(25 + Mth.lerp(parcial, e.pegaAntes, e.pega) * 65));
                    MateriaViva.empunada(pila, b, e.pieza());
                    pila.popPose();
                }
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(Corrupto e) { return PIEL[e.especie().ordinal()]; }

    /** Sale del suelo, y al final se hunde. */
    @Override protected void setupRotations(Corrupto e, PoseStack pila, float edad, float giro, float parcial) {
        super.setupRotations(e, pila, edad, giro, parcial);
        if (com.codecinis.client.granos.Granos.para(e)) {
            // Nace de la capa: los granos llegan primero y el cuerpo se arma sobre ellos. Al final se deshace igual.
            float n = Mth.clamp((edad - 7) / 9, 0, 1), d = Mth.clamp((edad - e.especie().dura() - e.extra() + 10) / 10, 0, 1), k = n * (2 - n) * (1 - d * d);
            pila.scale(.35F + .65F * k, Math.max(.02F, k), .35F + .65F * k);
            return;
        }
        float t = Math.min(1, edad / Corrupto.SALE), f = Mth.clamp((edad - e.especie().dura() - e.extra() + 10) / 10, 0, 1), s = (1 - t) * (1 - t) + f * f;
        if (s > 0) pila.translate(0, -s * e.getBbHeight() * 1.15F, 0);
        if (e.getPose() == net.minecraft.world.entity.Pose.CROUCHING) {
            pila.translate(0, -.16F * e.getBbHeight(), 0);
            pila.mulPose(com.mojang.math.Axis.XP.rotationDegrees(14));
        }
    }

    @Override protected float getFlipDegrees(Corrupto e) { return 0; }

    @Override public void render(Corrupto e, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
        if (e.tickCount < 7 && com.codecinis.client.granos.Granos.para(e)) return;
        long desde = Reloj.empieza();
        super.render(e, giro, parcial, pila, b, luz);
        Reloj.termina(desde);
    }

    /** El perno en vuelo y clavado, y la costilla. */
    static final class Vuela extends EntityRenderer<Dardo> {
        Vuela(EntityRendererProvider.Context x) { super(x); }
        @Override public ResourceLocation getTextureLocation(Dardo d) { return Cajas.dibujo("perno"); }
        @Override public void render(Dardo d, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
            long desde = Reloj.empieza();
            pinta(d, giro, parcial, pila, b, luz);
            Reloj.termina(desde);
        }

        private void pinta(Dardo d, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
            pila.pushPose();
            if (d.clavado()) {
                pila.mulPose(Axis.YP.rotationDegrees(d.getId() * 47));
                pila.mulPose(Axis.ZP.rotationDegrees(180 + 13));
                pila.translate(0, -1.32, 0);
            } else {
                pila.mulPose(Axis.YP.rotationDegrees(Mth.lerp(parcial, d.yRotO, d.getYRot())));
                pila.mulPose(Axis.XP.rotationDegrees(-90 - Mth.lerp(parcial, d.xRotO, d.getXRot())));
                pila.translate(0, 1.0, 0);
                pila.mulPose(Axis.XP.rotationDegrees(180));
                pila.translate(0, .5, 0);
            }
            CapaSoberano.dibuja(Cajas.de(d.costilla() ? "costilla" : "perno"), pila, b, luz);
            pila.popPose();
        }
    }

    /** Ocho hileras: cada una sale cuando la ola llega a ella y se hunde después. */
    static final class Ola extends EntityRenderer<Marea> {
        Ola(EntityRendererProvider.Context x) { super(x); }
        @Override public ResourceLocation getTextureLocation(Marea m) { return Cajas.dibujo("marea"); }
        @Override public boolean shouldRender(Marea m, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }
        @Override public void render(Marea m, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
            long desde = Reloj.empieza();
            pinta(m, giro, parcial, pila, b, luz);
            Reloj.termina(desde);
        }

        private void pinta(Marea m, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
            Cajas c = Cajas.de("marea");
            float t = m.tickCount + parcial;
            for (int i = 0; i < 8; i++) {
                float s = t - i * Marea.CORRE / 8F, alto = Mth.clamp(s / 5, 0, 1) * Mth.clamp((Marea.DURA - 8 - s * .6F) / 8, 0, 1);
                c.muestra("fila" + i, Marea.seDibuja(i) && alto > .02F);
                c.sube("fila" + i, (1 - alto) * 26);
                c.gira("fila" + i, -Mth.sin(s * .5F + i) * .09F * alto, 0, Mth.sin(s * .37F + i * 2) * .05F);
            }
            pila.pushPose();
            pila.mulPose(Axis.YP.rotationDegrees(-m.getYRot()));
            pila.mulPose(Axis.XP.rotationDegrees(180));
            pila.translate(0, -1.5, 0);
            CapaSoberano.dibuja(c, pila, b, luz);
            pila.popPose();
        }
    }

    /** Evento del mod. */
    public static void dibujos(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Formas.CORRUPTO.get(), DibujoCorrupto::new);
        e.registerEntityRenderer(Formas.DARDO.get(), Vuela::new);
        e.registerEntityRenderer(Formas.MAREA.get(), Ola::new);
    }
}
