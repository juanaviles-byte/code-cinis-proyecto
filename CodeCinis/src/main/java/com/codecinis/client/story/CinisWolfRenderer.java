package com.codecinis.client.story;

import com.codecinis.CodeCinis;
import com.codecinis.beast.CinisWolf;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja al Lobo de Cinis y, encima, la brasa del lomo y de los ojos, que no necesita luz. Mojado, la brasa se apaga. */
public final class CinisWolfRenderer extends MobRenderer<CinisWolf, CinisWolfModel> {
    private static final ResourceLocation FUR = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/entity/lobo_de_cinis.png");
    private static final ResourceLocation EMBER = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/entity/lobo_de_cinis_brasa.png");

    public CinisWolfRenderer(EntityRendererProvider.Context context) {
        super(context, new CinisWolfModel(context.bakeLayer(CinisWolfModel.LAYER)), 0.5F);
        addLayer(new Ember(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CinisWolf wolf) {
        return FUR;
    }

    private static final class Ember extends RenderLayer<CinisWolf, CinisWolfModel> {
        private static final RenderType GLOW = RenderType.eyes(EMBER);

        Ember(RenderLayerParent<CinisWolf, CinisWolfModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CinisWolf wolf, float limbSwing, float limbSwingAmount,
                float partial, float age, float headYaw, float headPitch) {
            float glow = wolf.glow(partial) * (0.75F + 0.25F * net.minecraft.util.Mth.sin(age * 0.09F));
            if (glow > 0.02F && !wolf.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), 15728640, OverlayTexture.NO_OVERLAY, glow, glow, glow, 1);
            }
        }
    }
}
