package com.codecinis.memoria;

import com.codecinis.core.memoria.*;
import com.codecinis.hilo.Hilo;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** La memoria del mundo: lo que se conecta al empezar, en los dos lados. */
public final class ConectaMemoria {
    private ConectaMemoria() { }
    public static void conecta(IEventBus bus) {
        MinecraftForge.EVENT_BUS.register(Cruces.class);
        Hilo.atiende("memoria", (p, t) -> { Cronica c = Memoria.de(p.server); switch (t.getString("hace")) { case "habla" -> { Vecinos.habla(p, t.getInt("ser")); return; } case "di" -> { Vecinos.di(p, t.getInt("ser"), t.getString("cual")); return; } case "fija" -> c.fija(p.getUUID(), t.getInt("n")); case "calla" -> { Cronica.Lector l = c.lector(p.getUUID()); l.calla = !l.calla; c.cambio(); } case "leyo" -> { c.leyo(p.getUUID()); return; } default -> { } } Vista.manda(p); });
    }
}
