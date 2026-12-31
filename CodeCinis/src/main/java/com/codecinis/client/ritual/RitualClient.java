package com.codecinis.client.ritual;

import com.codecinis.CodeCinis;
import com.codecinis.ritual.PedestalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lo que el Pedestal de Resonancia muestra en el juego de cada uno: el objeto que guarda, quieto sobre el cuenco. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RitualClient {
    private RitualClient() {
    }

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CodeCinis.PEDESTAL_ENTITY.get(), PedestalRenderer::new);
    }

    /** Dibuja el objeto de pie y sin moverse: no hace cuentas por cuadro. Si el Pedestal está vacío, no dibuja nada. */
    private static final class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity> {
        private final ItemRenderer items;

        PedestalRenderer(BlockEntityRendererProvider.Context context) {
            items = context.getItemRenderer();
        }

        @Override
        public void render(PedestalBlockEntity pedestal, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            ItemStack item = pedestal.item();
            if (item.isEmpty()) {
                return;
            }
            // Queda encima del bloque: toma la luz de ahí y no la de dentro de la piedra.
            int above = pedestal.getLevel() == null ? light
                    : LevelRenderer.getLightColor(pedestal.getLevel(), pedestal.getBlockPos().above());
            pose.pushPose();
            pose.translate(0.5, 1.1, 0.5);
            pose.scale(0.5F, 0.5F, 0.5F);
            items.renderStatic(item, ItemDisplayContext.FIXED, above, overlay, pose, buffers, pedestal.getLevel(), 0);
            pose.popPose();
        }
    }
}
