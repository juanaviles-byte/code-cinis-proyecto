package com.codecinis.client.story;

import com.codecinis.CodeCinis;
import com.codecinis.alchemy.Pressure;
import com.codecinis.beast.GestureRules;
import com.codecinis.story.StoryNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Lo que «El lobo y la maleza» agrega al juego de quien juega: dibujos, y el matraz que se enrojece. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class StoryClient {
    /**
     * Cruceta derecha: pide un gesto al animal que se mira. Arcane Controller la asigna por este nombre: no cambiarlo. Más
     * adelante, sin animal delante, abrirá la rueda de bestias.
     */
    public static final KeyMapping BEASTS = new KeyMapping("key.codecinis.beast_wheel", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_COMMA, "key.categories.codecinis");

    private StoryClient() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.player == null) {
            return;
        }
        boolean pressed = false;
        while (BEASTS.consumeClick()) {
            pressed = true;
        }
        if (pressed && minecraft.screen == null && !com.codecinis.client.maestro.EntradaMaestro.rueda()
                && !com.codecinis.client.viva.EntradaViva.ordena()) {
            Entity animal = lookedAt(minecraft.player, GestureRules.ASK_RANGE);
            if (animal != null) {
                StoryNetwork.askGesture(animal.getId());
            }
        }
    }

    /** El ser vivo que está en la mira, hasta esa distancia y sin un bloque por delante. */
    @Nullable
    public static Entity lookedAt(Entity viewer, double range) {
        Vec3 from = viewer.getEyePosition();
        Vec3 look = viewer.getViewVector(1);
        HitResult block = viewer.pick(range, 1, false);
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(from);
        Vec3 to = from.add(look.scale(reach));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, from, to, viewer.getBoundingBox().expandTowards(look.scale(reach)).inflate(1),
                entity -> entity instanceof LivingEntity && entity.isPickable() && !entity.isSpectator(), reach * reach);
        return hit == null ? null : hit.getEntity();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientStory.forget();
    }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Registration {
        private Registration() {
        }

        /** El matraz elige su dibujo por la presión de quien lo está cargando: de 0 (frío) a 1 (rojo vivo). */
        @SubscribeEvent
        static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ItemProperties.register(CodeCinis.FLASK.get(),
                    ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "presion"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack
                            ? Pressure.heat(Pressure.charged(entity.getUseItemRemainingTicks())) : 0));
        }

        @SubscribeEvent
        static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(BEASTS);
        }

        @SubscribeEvent
        static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(CodeCinis.FLASK_THROWN.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(CodeCinis.WOLF.get(), CinisWolfRenderer::new);
            event.registerEntityRenderer(CodeCinis.BRAMBLE.get(), WanderingBrambleRenderer::new);
            // La marca de rastro no tiene cuerpo: solo suelta polvo.
            event.registerEntityRenderer(CodeCinis.TRAIL_MARK.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        }

        @SubscribeEvent
        static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(CinisWolfModel.LAYER, CinisWolfModel::createLayer);
            event.registerLayerDefinition(WanderingBrambleModel.LAYER, WanderingBrambleModel::createLayer);
        }
    }
}
