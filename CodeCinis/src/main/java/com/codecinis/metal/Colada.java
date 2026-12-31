package com.codecinis.metal;

import com.codecinis.core.*;
import com.codecinis.metal.cartas.*;
import com.codecinis.metal.vivo.*;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** Donde el metal vivo se engancha con el resto: la clase, los colores, los metales que enseñan y lo que bebe. */
public final class Colada {
    public static final int NUMERO = 44;
    private Colada() { }
    private static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    public static boolean es(ServerPlayer p) { return clase(p) == NUMERO; }
    public static boolean puesto(ServerPlayer p) { return es(p) && Enjambre.de(p).listo(); }

    public static void conecta(IEventBus bus) {
        Red7.registra(); RedCartas.arranca(); Terminal.registra(bus); MinecraftForge.EVENT_BUS.register(Enjambre.class); MinecraftForge.EVENT_BUS.register(Baraja.class); Baraja.conecta();
        Enjambre.PUERTA = p -> clase(p) == NUMERO; Corrompe.PUERTA = p -> clase(p) == 42; Mazo.EXIGE = true; Enjambre.COLOR = Colada::color;
        // Las piezas de metal especial se leen de la herreria; las cosas del juego base siguen sirviendo.
        String[] m = {"", "fulgurio", "resonita", "gravita", "verdacero", "nubarita", "vacuita", "rencorio"}; for (int i = 1; i < m.length; i++) for (var o : com.codecinis.mas.Herreria.objetosDe(m[i])) Enjambre.ENSENA.putIfAbsent(o, i);
    }
    /** El tinte: la clase del jugador mas cercano, o la que trato el arma que lleva en la mano. Sin nadie, blanco. */
    private static final int[] PILAR = {0xBEE8FF, 0xFFC850, 0xC85A32, 0x78DC64, 0xFF9632, 0xA078FF, 0xE05070};
    private static int color(Player p) {
        Player o = p.level().getNearestPlayer(p.getX(), p.getY(), p.getZ(), 12, q -> q != p); int c = o == null ? -1 : clase(o); if (c < 0) { int t = com.codecinis.mas.Herreria.lee(p.getMainHandItem()); if (t >= 0) c = com.codecinis.core.herreria.Trato.clase(t % 100); } if (c < 0 || c == NUMERO) return 0xE8E4DA;
        int b = com.codecinis.viva.Vivas.pilares(c); return PILAR[b == 0 ? c % 7 : Math.floorMod(Integer.numberOfTrailingZeros(b), 7)];
    }
    /** El costo de lo que bebe lo paga el metal. */
    public static boolean paga(ServerPlayer p, int n) { return puesto(p) && Enjambre.paga(p, n); }
    public static void entra(ServerPlayer p) { Enjambre.E e = Enjambre.de(p); if (com.codecinis.mas.DesdeCero.regala(p.server)) e.tiene = true; Enjambre.manda(p); dorso(p); }
    public static void deja(ServerPlayer p) { if (Enjambre.de(p).puesto) Enjambre.quita(p); }
    /** El dorso de su mazo se reescribe solo: cada dia es otro. */
    private static void dorso(ServerPlayer p) { var c = com.codecinis.hilo.Hilo.lee(p, "cartas"); List<String> l = new ArrayList<>(com.codecinis.core.duelo.Naipes.MAZOS.keySet()); c.putString("dorso", l.get(Math.floorMod(com.codecinis.memoria.Memoria.dia(p.server) * 7 + p.getUUID().hashCode(), l.size()))); com.codecinis.hilo.Hilo.guarda(p, "cartas", c); }
}
