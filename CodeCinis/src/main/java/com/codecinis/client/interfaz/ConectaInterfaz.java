package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Conecta la interfaz con el juego: sus datos y su capa de partículas. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ConectaInterfaz {
    private ConectaInterfaz() { }

    @SubscribeEvent
    public static void alLeer(RegisterClientReloadListenersEvent e) {
        if (Gustos.ENCENDIDA) e.registerReloadListener((ResourceManagerReloadListener) r -> { Hoja.recarga(r); Vida.recarga(); Puntero.recarga(); });
    }

    @SubscribeEvent
    public static void alPonerCapas(RegisterGuiOverlaysEvent e) {
        if (Gustos.ENCENDIDA) e.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "chispas_de_clase", Chispas::dibuja);
    }
}
