package com.codecinis.mas;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que pasa un momento despues, mientras ese jugador siga en pie. Se pierde al cerrar, a proposito. */
public final class Turnos {
    private record T(long cuando, UUID de, Runnable haz) { }
    private static final List<T> SON = new ArrayList<>();
    private Turnos() { }
    public static void en(ServerPlayer p, int ticks, Runnable r) { if (SON.size() < 256) SON.add(new T(p.server.getTickCount() + ticks, p.getUUID(), r)); }
    @SubscribeEvent public static void pasa(TickEvent.ServerTickEvent e) { if (e.phase != TickEvent.Phase.END || SON.isEmpty()) return; long t = e.getServer().getTickCount(); for (T x : List.copyOf(SON)) if (x.cuando <= t) { SON.remove(x); ServerPlayer p = e.getServer().getPlayerList().getPlayer(x.de); if (p != null && p.isAlive()) x.haz.run(); } }
    @SubscribeEvent public static void cierra(ServerStoppedEvent e) { SON.clear(); }
}
