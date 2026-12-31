package com.codecinis.client.viva;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** Lo de la base que solo existe en el juego de quien juega. Se llama una vez. */
public final class ConectaViva {
    private ConectaViva() { }

    public static void conecta(IEventBus modBus) {
        modBus.addListener(DibujoVivo::capas);
        MinecraftForge.EVENT_BUS.register(VistaViva.class);
        MinecraftForge.EVENT_BUS.register(EntradaViva.class);
        MinecraftForge.EVENT_BUS.addListener(DibujoVivo::alDibujarMano);
        MinecraftForge.EVENT_BUS.addListener(DibujoVivo::alDibujarMundo);
    }
}
