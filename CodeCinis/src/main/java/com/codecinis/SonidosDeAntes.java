package com.codecinis;

import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;

/** Un mundo anota los sonidos que había al guardarlo. Si uno nuestro cambió de nombre, no se pierde nada: que abra sin preguntar. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class SonidosDeAntes {
    private SonidosDeAntes() { }

    @SubscribeEvent
    public static void falta(MissingMappingsEvent e) {
        e.getMappings(Registries.SOUND_EVENT, CodeCinis.ID).forEach(MissingMappingsEvent.Mapping::ignore);
    }
}
