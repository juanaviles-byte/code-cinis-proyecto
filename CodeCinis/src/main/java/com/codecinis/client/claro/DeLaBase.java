package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.codecinis.client.viva.VistaViva;
import com.codecinis.viva.Boton;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Las clases vivas cuentan lo suyo con {@code VistaViva}: la ayuda lo lee de ahí. No llevan ficha aparte. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class DeLaBase {
    private DeLaBase() { }

    @SubscribeEvent
    static void alPreparar(FMLClientSetupEvent e) {
        Vivas.fuente = cual -> {
            VistaViva.Linea l = VistaViva.linea(Boton.valueOf(cual));
            return l == null || l.clave().isEmpty() ? null : new Vivas.Accion(l.clave(), l.puede().ordinal());
        };
    }
}
