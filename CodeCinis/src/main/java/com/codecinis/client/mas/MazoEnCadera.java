package com.codecinis.client.mas;

import com.codecinis.mas.Registro;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.*;

/** El mazo en su lugar se ve colgado en la cadera izquierda. Solo se toca si esta el mod que da los lugares. */
final class MazoEnCadera implements ICurioRenderer {
    static void conecta() { CuriosRendererRegistry.register(Registro.MAZO.get(), MazoEnCadera::new); }
    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack s, SlotContext c, PoseStack pila, RenderLayerParent<T, M> padre, MultiBufferSource b, int luz, float paso, float cuanto, float parcial, float edad, float lado, float alza) {
        if (!(padre.getModel() instanceof HumanoidModel<?> m) || c.entity().isInvisible()) return; pila.pushPose(); m.body.translateAndRotate(pila); pila.translate(.17, .80, .165); pila.mulPose(Axis.ZP.rotationDegrees(188 + 8 * (float) Math.sin(paso * .66F) * cuanto)); pila.scale(.40F, .40F, 1.6F);
        Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, luz, OverlayTexture.NO_OVERLAY, pila, b, c.entity().level(), 0); pila.popPose();
    }
}
