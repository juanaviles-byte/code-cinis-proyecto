package com.codecinis.compat.gravestone;

import com.codecinis.core.tumba.EleccionTumba;
import com.codecinis.core.tumba.EleccionTumba.Vista;
import com.codecinis.core.tumba.FichaTumba;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.maxhenkel.gravestone.Main;
import de.maxhenkel.gravestone.tileentity.GraveStoneTileEntity;
import de.maxhenkel.gravestone.tileentity.render.GravestoneRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Escribe el nombre en la placa de cada tumba. Sin marca, dibuja el de Gravestone. */
final class DibujoTumba implements BlockEntityRenderer<GraveStoneTileEntity> {
    private final GravestoneRenderer original;
    private final Font letra;

    DibujoTumba(BlockEntityRendererProvider.Context c) {
        original = new GravestoneRenderer(c);
        letra = c.getFont();
    }

    @Override
    public void render(GraveStoneTileEntity tumba, float parte, PoseStack pose, MultiBufferSource capas, int luz, int encima) {
        long desde = com.codecinis.client.soberano.Reloj.empieza();
        try {
            dibuja(tumba, parte, pose, capas, luz, encima);
        } finally {
            com.codecinis.client.soberano.Reloj.termina(desde);
        }
    }

    private void dibuja(GraveStoneTileEntity tumba, float parte, PoseStack pose, MultiBufferSource capas, int luz, int encima) {
        BlockPos pos = tumba.getBlockPos();
        long marca = TumbasCliente.marca(tumba);
        Long hecha = TumbasCliente.DIBUJADA.get(pos);
        if (hecha != null && hecha != marca) {
            // Los datos llegaron después de dibujar ese trozo de mundo: se rehace una vez.
            TumbasCliente.DIBUJADA.put(pos.immutable(), marca);
            Minecraft.getInstance().levelRenderer.setBlocksDirty(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
        }
        Vista v = TumbasCliente.vista(tumba);
        if (v.original()) {
            original.render(tumba, parte, pose, capas, luz, encima);
            return;
        }
        Component nombre = tumba.getGraveName();
        if (nombre == null) return;
        String texto = nombre.getString();
        FichaTumba f = v.ficha();
        int ancho = letra.width(texto);
        float e = EleccionTumba.escala(ancho, f.ancho());
        int cuartos = (tumba.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue() + 2) & 3;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-90F * cuartos));
        pose.translate(f.placaX() / 16F - 0.5F, f.placaY() / 16F, f.placaZ() / 16F - 0.5F + 0.006F);
        pose.scale(e, -e, e);
        letra.drawInBatch(texto, -ancho / 2F, -4F, Main.CLIENT_CONFIG.graveTextColor, false, pose.last().pose(), capas, Font.DisplayMode.NORMAL, 0, luz);
        pose.popPose();
    }
}
