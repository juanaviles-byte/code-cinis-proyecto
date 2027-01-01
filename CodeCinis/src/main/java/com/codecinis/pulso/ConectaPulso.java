package com.codecinis.pulso;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** La magia del pulso: lo que se conecta al empezar, en los dos lados. */
public final class ConectaPulso {
    private ConectaPulso() { }
    public static void conecta(IEventBus bus) {
        Cosas.DATOS.register(bus); Cosas.conecta(bus); Pulso.conecta(); if (!com.codecinis.core.Edicion.hay()) for (Class<?> c : new Class<?>[] {Pulso.class, Gestos.class, Cuencos.class, Peto.class, Sitios.class}) MinecraftForge.EVENT_BUS.register(c);
    }
}
