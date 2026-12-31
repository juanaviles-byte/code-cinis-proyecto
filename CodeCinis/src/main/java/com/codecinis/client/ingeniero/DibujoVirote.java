package com.codecinis.client.ingeniero;

import com.codecinis.client.soberano.Reloj;
import com.codecinis.ingeniero.FormasIngeniero;
import com.codecinis.ingeniero.Virote;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * El virote: dos láminas cruzadas del mismo metal que la piel, la punta en el rojo de atacar y una estela corta que se apaga
 * hacia atrás. Va muy rápido: sin la estela no se alcanza a ver. Veinticuatro puntos en total.
 */
public final class DibujoVirote extends EntityRenderer<Virote> {
    private static final ResourceLocation METAL = ResourceLocation.fromNamespaceAndPath("codecinis", "textures/piel/arma.png");
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final float LARGO = .5F, ANCHO = .08F, ESTELA = 1.8F;
    /** Ticks que tarda en pasar de la mano, de donde se lo ve salir, a la línea en que vuela de verdad. */
    private static final float SALE = 5;

    private DibujoVirote(EntityRendererProvider.Context c) { super(c); }

    /** Evento del mod: {@code modBus.addListener}. */
    public static void dibujos(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(FormasIngeniero.VIROTE.get(), DibujoVirote::new); }

    @Override
    public void render(Virote v, float giro, float parcial, PoseStack pila, MultiBufferSource b, int luz) {
        // Recién salido taparía la vista de quien dispara.
        if (v.tickCount < 1) return;
        long desde = Reloj.empieza();
        pila.pushPose();
        pila.translate(0, v.getBbHeight() / 2, 0);
        // El dibujo apunta hacia +Z, que es el frente con giro cero.
        pila.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(parcial, v.yRotO, v.getYRot())));
        // Vuela desde los ojos, pero se ve salir de la ballesta: abajo y a la derecha.
        float mano = Math.max(0, 1 - (v.tickCount + parcial) / SALE);
        pila.translate(-.4F * mano, -.35F * mano, 0);
        pila.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(parcial, v.xRotO, v.getXRot())));
        VertexConsumer o = b.getBuffer(RenderType.entityCutoutNoCull(METAL));
        PoseStack.Pose p = pila.last();
        lamina(o, p, -LARGO, LARGO * .5F, 0xFFFFFF, 1, 1, luz, 0, .25F, 24 / 32F, 1);
        VertexConsumer punta = b.getBuffer(RenderType.entityTranslucentEmissive(LISO));
        lamina(punta, p, LARGO * .5F, LARGO, GestosIngeniero.ATACA, 1, 1, LightTexture.FULL_BRIGHT, .5F, .5F, .5F, .5F);
        lamina(punta, p, -LARGO - Math.min(ESTELA, (v.tickCount + parcial) * .8F), -LARGO, GestosIngeniero.ATACA, 0, .7F, LightTexture.FULL_BRIGHT, .5F, .5F, .5F, .5F);
        pila.popPose();
        Reloj.termina(desde);
    }

    /** Dos láminas en cruz, de un punto a otro del largo; {@code desde} y {@code hasta}: cuánto se ven en cada punta. */
    private static void lamina(VertexConsumer o, PoseStack.Pose p, float a, float z, int color, float desde, float hasta, int luz, float u0, float u1, float v0, float v1) {
        for (int k = 0; k < 2; k++) {
            float x = k == 0 ? ANCHO : 0, y = k == 0 ? 0 : ANCHO;
            GestosIngeniero.punto(o, p, -x, -y, a, color, desde, u0, v0, luz, 0, 1, 0);
            GestosIngeniero.punto(o, p, x, y, a, color, desde, u0, v1, luz, 0, 1, 0);
            GestosIngeniero.punto(o, p, x, y, z, color, hasta, u1, v1, luz, 0, 1, 0);
            GestosIngeniero.punto(o, p, -x, -y, z, color, hasta, u1, v0, luz, 0, 1, 0);
        }
    }

    @Override public ResourceLocation getTextureLocation(Virote v) { return METAL; }
}
