package com.codecinis.client.objetos;

import com.codecinis.CodeCinis;
import com.codecinis.objetos.Cosas;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Le dice al modelo qué aspecto mostrar. No dibuja nada por su cuenta. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VistaObjetos {
    private VistaObjetos() { }

    @SubscribeEvent
    public static void alPartir(FMLClientSetupEvent e) {
        e.enqueueWork(() -> { for (Item i : Cosas.todos()) ItemProperties.register(i, Cosas.id("aspecto"), (s, l, q, n) -> Cosas.aspecto(s) / 2F); });
    }
}
