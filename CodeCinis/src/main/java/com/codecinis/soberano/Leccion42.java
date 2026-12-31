package com.codecinis.soberano;

import com.codecinis.core.cuerpos.Cuerpo;
import com.codecinis.cuerpos.Cuerpos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** Lo que las lecciones de esta clase miran y muestran. */
public final class Leccion42 {
    private Leccion42() { }
    /** Para repetir sin esperas: solo en las lecciones. */
    public static void descansa(ServerPlayer p) { Soberano.de(p).corte.descansa(); Cuerpos.de(p).descansa(); }
    public static void vuelve(ServerPlayer p) { if (Cuerpos.ocupado(p)) Cuerpos.vuelve(p); }
    public static void carta(ServerPlayer p, String especie) { if (!com.codecinis.metal.cartas.Mazo.tiene(p, especie)) com.codecinis.metal.cartas.Mazo.guarda(p, especie, com.codecinis.metal.cartas.Mazo.Via.CORROMPIDA); }
    public static boolean tope(ServerPlayer p, String especie) { var c = com.codecinis.metal.cartas.Mazo.de(p).get(especie); return c != null && c.nivel >= 3; }
    public static void pega(ServerPlayer p) { Soberano.pide(p, Soberano.Accion.ATACA); p.swing(InteractionHand.MAIN_HAND, true); }
    public static void llama(ServerPlayer p) { Soberano.pide(p, Soberano.Accion.LLAMA); p.swing(InteractionHand.MAIN_HAND, true); }
    public static void manda(ServerPlayer p) { Soberano.pide(p, Soberano.Accion.ATACA_FUERTE); }
    public static void marea(ServerPlayer p) { Soberano.pide(p, Soberano.Accion.MAREA); }
    public static void recoge(ServerPlayer p) { Soberano.pide(p, Soberano.Accion.RECOGE); }
    public static int corte(ServerPlayer p) { return Soberano.de(p).corte.cuantos(); }
    public static boolean dentro(ServerPlayer p) { return Cuerpos.de(p).dentro(); }
    public static boolean suyo(ServerPlayer p) { return !Cuerpos.ocupado(p); }
    public static boolean ser(ServerPlayer p, Cuerpo c) { return Cuerpos.entra(p, c) == Cuerpos.Respuesta.SI; }
}
