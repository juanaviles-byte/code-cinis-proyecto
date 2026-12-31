package com.codecinis.monstruos;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

/** Un momento de la fama de un monstruo. Aquí no hay frases: quien quiera anotarlo, escucha esto en {@code MinecraftForge.EVENT_BUS}. */
public final class FamaEvent extends Event {
    /** Te ganó por primera vez o se te arrancó; volvió otra noche; te ganó de nuevo; lo venciste; te olvidó. */
    public enum Momento { NACE, VUELVE, OTRA_VEZ, VENCIDO, OLVIDA }
    private final ServerPlayer jugador; private final Momento momento; private final Apodo apodo; private final String ser; private final int historia, veces;

    FamaEvent(ServerPlayer jugador, Momento momento, Apodo apodo, String ser, int historia, int veces) { this.jugador = jugador; this.momento = momento; this.apodo = apodo; this.ser = ser; this.historia = historia; this.veces = veces; }

    public ServerPlayer jugador() { return jugador; }
    public Momento momento() { return momento; }
    public Apodo apodo() { return apodo; }
    /** {@code zombi}, {@code arana}… y cuál de sus historias. */
    public String ser() { return ser; }
    public int historia() { return historia; }
    /** Cuántas veces le ha ganado a este jugador. */
    public int veces() { return veces; }
}
