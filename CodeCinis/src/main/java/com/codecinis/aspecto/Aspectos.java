package com.codecinis.aspecto;

import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Con que aspecto se ve cada jugador. Lo dice el equipo de cada uno al entrar, y el servidor lo reparte: asi los dos se ven bien. */
public final class Aspectos {
    public static final String QUE = "aspecto"; /** 0 el de su cuenta; los demas, los que trae el mod. */ public static final int CUANTOS = 3;
    private static final Map<UUID, Integer> DE = new LinkedHashMap<>();
    private Aspectos() { }
    public static void conecta() {
        MinecraftForge.EVENT_BUS.register(Aspectos.class);
        Hilo.atiende(QUE, (p, t) -> { int n = t.getInt("n"); if (n < 0 || n >= CUANTOS) return; DE.put(p.getUUID(), n); for (ServerPlayer q : p.server.getPlayerList().getPlayers()) dice(q, p.getUUID(), n); DE.forEach((u, k) -> { if (!u.equals(p.getUUID())) dice(p, u, k); }); });
    }
    private static void dice(ServerPlayer a, UUID quien, int n) { CompoundTag t = new CompoundTag(); t.putUUID("quien", quien); t.putInt("n", n); Hilo.a(a, QUE, t); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { DE.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { DE.clear(); }
}
