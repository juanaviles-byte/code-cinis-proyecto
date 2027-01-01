package com.codecinis.client.animales;

import com.codecinis.animales.Animales;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Slime;

/** La baba de afuera, transparente como siempre y del color de su tierra. Si su piel no esta lista, va la de siempre. */
final class CapaBaba extends RenderLayer<Slime, SlimeModel<Slime>> {
    private static final ResourceLocation DE = new ResourceLocation("textures/entity/slime/slime.png"); private final SlimeModel<Slime> fuera;
    CapaBaba(RenderLayerParent<Slime, SlimeModel<Slime>> p, EntityModelSet m) { super(p); fuera = new SlimeModel<>(m.bakeLayer(ModelLayers.SLIME_OUTER)); }
    @Override public void render(PoseStack s, MultiBufferSource b, int luz, Slime e, float an, float fu, float pa, float edad, float giro, float cabeza) {
        boolean contorno = net.minecraft.client.Minecraft.getInstance().shouldEntityAppearGlowing(e) && e.isInvisible(); if (e.isInvisible() && !contorno) return; VistaAnimales.Uno u = VistaAnimales.va() ? VistaAnimales.de(e) : null; Pinturas.Hecha h = u == null || u.tierra == null || contorno ? null : Pinturas.pide(fuera, DE, u.tierra, u.manera, u.mal, Animales.fuerza(e.getType())); ResourceLocation r = h == null || h.piel == null ? DE : h.piel;
        getParentModel().copyPropertiesTo(fuera); fuera.prepareMobModel(e, an, fu, pa); fuera.setupAnim(e, an, fu, edad, giro, cabeza); fuera.renderToBuffer(s, b.getBuffer(contorno ? RenderType.outline(DE) : RenderType.entityTranslucent(r)), luz, LivingEntityRenderer.getOverlayCoords(e, 0), 1, 1, 1, 1);
    }
}
