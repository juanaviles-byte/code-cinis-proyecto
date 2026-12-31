package com.codecinis.client.pulso;

import com.codecinis.core.pulso.Latido;
import com.codecinis.pulso.Cosas;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** La rueda del molino. Gira con el pulso de quien esta cerca: mas rapido mientras menos vida le queda, y quieta si no hay nadie. */
public final class DibujoRueda implements BlockEntityRenderer<Cosas.RuedaDatos> {
    private static final BlockState PALO = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), PALA = Blocks.DARK_OAK_PLANKS.defaultBlockState(), CENTRO = Blocks.SMOOTH_STONE.defaultBlockState();
    public DibujoRueda(BlockEntityRendererProvider.Context c) { }
    @Override public void render(Cosas.RuedaDatos r, float t, PoseStack p, MultiBufferSource b, int luz, int o) {
        Minecraft m = Minecraft.getInstance(); if (r.getLevel() == null) return; long h = r.getLevel().getGameTime(); if (h != r.hora) { Player q = r.getLevel().getNearestPlayer(r.getBlockPos().getX() + .5, r.getBlockPos().getY(), r.getBlockPos().getZ() + .5, 14, false); r.hora = h; r.antes = r.giro; if (q != null && !m.isPaused()) { int per = Latido.periodo(q.getHealth(), q.getMaxHealth()); r.giro += 14F / per * (1.2F + 2.4F * Latido.fuerza(h, per)); } }
        float g = r.antes + (r.giro - r.antes) * t; luz = LevelRenderer.getLightColor(r.getLevel(), r.getBlockPos().relative(r.getBlockState().getValue(HorizontalDirectionalBlock.FACING))); p.pushPose(); p.translate(.5, .5, .5); p.mulPose(Axis.YP.rotationDegrees(-r.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot())); p.mulPose(Axis.ZP.rotationDegrees(g * 6));
        caja(m, p, b, CENTRO, -.45F, -.45F, -.4F, .9F, .9F, .8F, luz); for (int i = 0; i < 8; i++) { p.pushPose(); p.mulPose(Axis.ZP.rotationDegrees(i * 45)); caja(m, p, b, PALO, -.09F, .4F, -.1F, .18F, 1.75F, .2F, luz); caja(m, p, b, PALA, -.42F, 1.95F, -.38F, .84F, .16F, .76F, luz); p.popPose(); } p.popPose();
    }
    private static void caja(Minecraft m, PoseStack p, MultiBufferSource b, BlockState s, float x, float y, float z, float w, float h, float d, int luz) { p.pushPose(); p.translate(x, y, z); p.scale(w, h, d); m.getBlockRenderer().renderSingleBlock(s, p, b, luz, OverlayTexture.NO_OVERLAY, net.minecraftforge.client.model.data.ModelData.EMPTY, RenderType.solid()); p.popPose(); }
    @Override public boolean shouldRenderOffScreen(Cosas.RuedaDatos r) { return true; }
    @Override public int getViewDistance() { return 64; }
}
