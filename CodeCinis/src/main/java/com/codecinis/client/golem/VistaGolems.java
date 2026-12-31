package com.codecinis.client.golem;

import com.codecinis.CodeCinis;
import com.codecinis.client.vestuario.*;
import com.codecinis.core.golem.Traje;
import com.codecinis.core.vestuario.Vestuario;
import java.util.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lo que este juego sabe de los gólems que ve. Se cose una vez y se vuelve a coser si algo cambia. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class VistaGolems {
    private static final class Uno { final Traje traje; Vestido vestido; int edad; Uno(Traje t) { traje = t; } }
    private static final Map<Integer, Uno> SON = new HashMap<>();

    private VistaGolems() { }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AlArmar { @SubscribeEvent public static void listo(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) { if (com.codecinis.golem.Golems.ENCENDIDO) CapaVestuario.viste(EntityType.IRON_GOLEM, "golem", VistaGolems::de); } }

    public static void llega(int golem, byte[] b) { Traje t = Traje.lee(b); if (t == null) SON.remove(golem); else SON.put(golem, new Uno(t)); }

    static Vestido de(IronGolem g) {
        Uno u = SON.get(g.getId()); if (u == null) return null; long hoy = g.level().getGameTime() / 24000 & 0xffff; int edad = u.traje.edad(hoy);
        if (u.vestido == null || u.edad != edad) { u.edad = edad; u.vestido = new Vestido(u.traje.armado(Vestuario.comun(), hoy), (int) u.traje.semilla()); }
        return u.vestido;
    }

    @SubscribeEvent public static void alIrse(EntityLeaveLevelEvent e) { if (e.getLevel().isClientSide() && e.getEntity() instanceof IronGolem) SON.remove(e.getEntity().getId()); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { SON.clear(); }
}
