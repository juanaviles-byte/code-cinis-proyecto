package com.codecinis.client.story;

import com.codecinis.CodeCinis;
import com.codecinis.beast.WanderingBramble;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja la Zarza Errante. Sin sombra en el suelo: quieta tiene que parecer maleza. */
public final class WanderingBrambleRenderer extends MobRenderer<WanderingBramble, WanderingBrambleModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/entity/zarza_errante.png");

    public WanderingBrambleRenderer(EntityRendererProvider.Context context) {
        super(context, new WanderingBrambleModel(context.bakeLayer(WanderingBrambleModel.LAYER)), 0);
    }

    @Override
    public ResourceLocation getTextureLocation(WanderingBramble bramble) {
        return TEXTURE;
    }
}
