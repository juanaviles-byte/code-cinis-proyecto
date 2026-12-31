package com.codecinis.client.maestro;

import com.codecinis.CodeCinis;
import com.codecinis.maestro.HongoItem;
import com.codecinis.maestro.RegistroMaestro;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Lo de la clase que solo existe en el juego de quien juega: dibujo y botones. Se llama una vez, al armar el mod. */
public final class ConectaMaestro {
    private ConectaMaestro() { }

    public static void conecta(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> e.registerLayerDefinition(DibujoEsbirro.CAPA, DibujoEsbirro::cajas));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(RegistroMaestro.ESBIRRO.get(), DibujoEsbirro::new));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            ResourceLocation hongo = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "hongo");
            ItemProperties.register(RegistroMaestro.ESPORA.get(), hongo, (s, l, x, n) -> HongoItem.hongo(s));
            ItemProperties.register(RegistroMaestro.SOMBRERO.get(), hongo, (s, l, x, n) -> HongoItem.hongo(s));
        }));
        MinecraftForge.EVENT_BUS.register(VistaMaestro.class);
        MinecraftForge.EVENT_BUS.register(EntradaMaestro.class);
        MinecraftForge.EVENT_BUS.register(DibujoEsbirro.class);
        VistaHongosGrandes.conecta();
    }
}
