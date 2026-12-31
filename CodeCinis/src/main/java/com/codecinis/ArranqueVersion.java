package com.codecinis;

import com.mojang.logging.LogUtils;
import java.util.Map;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Al abrir un mundo: si esta versión guarda distinto, antes de tocar nada se copia lo nuestro de ese mundo. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class ArranqueVersion {
    private ArranqueVersion() { }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void antesDelMundo(ServerAboutToStartEvent e) {
        String datos = PuenteCargador.pide("estado").getOrDefault("datos", "0");
        if (datos.equals("0")) return;
        Map<String, String> r = PuenteCargador.pide("copia", "mundo", e.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString(), "datos", datos);
        if (r.containsKey("error")) LogUtils.getLogger().error("Code Cinis: no se pudo copiar lo guardado de este mundo: {}", r.get("error"));
        else if (!r.getOrDefault("copia", "").isEmpty()) LogUtils.getLogger().info("Code Cinis: copia de lo guardado en {}", r.get("copia"));
    }

    /** Un servidor sin pantalla no llega a ningún menú: partir ya cuenta como abrir bien. */
    @SubscribeEvent
    public static void partio(ServerStartedEvent e) {
        if (e.getServer().isDedicatedServer()) PuenteCargador.pide("menu");
    }
}
