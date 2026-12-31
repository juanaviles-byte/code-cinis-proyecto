package com.codecinis.client.soberano;

import com.codecinis.client.ClientBook;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** Lo de la clase nueva que solo existe en el juego de quien juega: dibujo y botones. Se llama una vez, al armar el mod. */
public final class ConectaSoberano {
    private ConectaSoberano() {
    }

    public static void conecta(IEventBus modBus) {
        modBus.addListener(CapaSoberano::capas);
        modBus.addListener(DibujoCorrupto::dibujos);
        MinecraftForge.EVENT_BUS.register(VistaSoberano.class);
        MinecraftForge.EVENT_BUS.register(EntradaSoberano.class);
        MinecraftForge.EVENT_BUS.register(MateriaViva.class);
        MinecraftForge.EVENT_BUS.register(MascaraViva.class);
        RuedaDelSoberano.conecta();
        MinecraftForge.EVENT_BUS.addListener(CapaSoberano::alDibujarMano);
        MinecraftForge.EVENT_BUS.addListener(CapaSoberano::alDibujarJugador);
        MinecraftForge.EVENT_BUS.addListener(CapaSoberano::alTerminarJugador);
        EntradaSoberano.libroActivo = ClientBook::isActive;
        // La marca de dónde caería el conjuro, que pide Arcane Controller con el gatillo a medio camino.
        MinecraftForge.EVENT_BUS.register(com.codecinis.client.Apunta.class);
        // El Ingeniero, en su primera prueba: la piel sobre el jugador y sus botones.
        modBus.addListener(com.codecinis.client.piel.PielLayer::formas);
        modBus.addListener(com.codecinis.client.piel.PielLayer::capas);
        MinecraftForge.EVENT_BUS.addListener(com.codecinis.client.piel.PielLayer::alDibujarBrazo);
        MinecraftForge.EVENT_BUS.register(com.codecinis.client.ingeniero.VistaIngeniero.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.client.ingeniero.VistaTraje.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.client.ingeniero.EntradaIngeniero.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.client.ingeniero.GestosIngeniero.class);
        modBus.addListener(com.codecinis.client.ingeniero.DibujoVirote::dibujos);
        com.codecinis.ingeniero.Taladro.enCliente = com.codecinis.client.ingeniero.VistaIngeniero::conTaladro;
        com.codecinis.client.ingeniero.EntradaIngeniero.libroActivo = ClientBook::isActive;
        com.codecinis.client.piel.VistaPiel.DE = com.codecinis.client.ingeniero.VistaIngeniero::piel;
    }

    /** El jugador de este juego lleva la clase. */
    public static boolean mia() { return com.codecinis.client.story.ClientStory.archetype() == com.codecinis.soberano.ClaseDePrueba.NUMERO; }
}
