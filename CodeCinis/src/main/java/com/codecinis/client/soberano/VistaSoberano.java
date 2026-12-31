package com.codecinis.client.soberano;

import com.codecinis.core.soberano.*;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que este juego sabe de cada Soberano a la vista, y cómo se mueve el libro junto a la máscara. */
public final class VistaSoberano {
    private static final Map<Integer, Vista> DE = new HashMap<>();
    /** Se mueven solos cada tick; el dibujo mezcla los dos últimos. */
    private static float giro, giroAntes, adelanta, adelantaAntes, cierra, cierraAntes, acorde, acordeAntes;

    private VistaSoberano() { }

    public static void recibe(int jugador, int n) {
        Vista v = Vista.separa(n), antes = de(jugador);
        if (v.es()) DE.put(jugador, v); else DE.remove(jugador);
        LocalPlayer yo = Minecraft.getInstance().player;
        if (yo != null && yo.getId() == jugador && antes.es() && v.es()) {
            if (v.especie() != antes.especie()) yo.displayClientMessage(Component.translatable("codecinis.soberano.especie." + v.especie().id()), true);
        }
    }

    public static Vista de(int jugador) { return DE.getOrDefault(jugador, Vista.NADA); }
    public static Vista de(Entity e) { return de(e.getId()); }
    public static Vista mia() { return Minecraft.getInstance().player == null ? Vista.NADA : de(Minecraft.getInstance().player); }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        LocalPlayer yo = Minecraft.getInstance().player;
        if (e.phase != TickEvent.Phase.END || yo == null || Minecraft.getInstance().isPaused()) return;
        Vista v = mia();
        giroAntes = giro;
        adelantaAntes = adelanta;
        cierraAntes = cierra;
        acordeAntes = acorde;
        boolean avisa = v.momento() == Vinculo.Momento.AVISO;
        float quiere = avisa ? Mth.clamp(Mth.wrapDegrees(v.rumbo() * 22.5F - yo.getYRot()), -70, 70) : 0;
        giro += (quiere - giro) * .3F;
        adelanta += ((avisa ? 1 : 0) - adelanta) * .3F;
        cierra += ((v.momento() == Vinculo.Momento.DESOYE ? 1 : 0) - cierra) * .35F;
        acorde += ((v.acorde() ? 1 : 0) - acorde) * .15F;
    }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
        DE.clear();
        com.codecinis.soberano.Hundidas.mias = null;
    }

    // --- Para el libro flotante. Los cuatro valen 0 si quien juega no es Soberano.
    /** Grados que gira hacia el peligro. Positivo, hacia la derecha. */
    public static float giroDelLibro(float parcial) { return Mth.lerp(parcial, giroAntes, giro); }
    /** De 0 a 1: se adelanta para avisar. */
    public static float adelanta(float parcial) { return Mth.lerp(parcial, adelantaAntes, adelanta); }
    /** De 0 a 1: se cierra y se da vuelta. */
    public static float cierra(float parcial) { return Mth.lerp(parcial, cierraAntes, cierra); }
    /** De 0 a 1: la costura del lomo se enciende junto con la grieta. */
    public static float acorde(float parcial) { return Mth.lerp(parcial, acordeAntes, acorde); }
}
