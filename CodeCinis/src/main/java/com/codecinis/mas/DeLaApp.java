package com.codecinis.mas;

import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.nexo.Pedidos;
import com.codecinis.hilo.Hilo;
import java.nio.charset.StandardCharsets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Lo que la app puede pedir ademas de forjar. Pasa por las mismas puertas que el mando y contesta lo mismo de siempre. */
public final class DeLaApp {
    private DeLaApp() { }
    public static byte atiende(ServerPlayer p, String que, byte[] b) {
        if (p.isSpectator() || !p.isAlive()) return Pedidos.LUGAR;
        byte r = switch (que) {
            case "viajar" -> b.length == 1 ? codigo(Viajes.viaja(p, b[0] & 255)) : Pedidos.MALA;
            case "marcar" -> b.length > 96 ? Pedidos.MALA : codigo(Viajes.marca(p, new String(b, StandardCharsets.UTF_8)));
            case "olvidar" -> b.length == 1 ? codigo(Viajes.olvida(p, b[0] & 255)) : Pedidos.MALA;
            case "arcano" -> Arcanos.saca(p) == 0 ? Pedidos.ACEPTADO : Pedidos.LUGAR;
            case "dorso" -> { String id = new String(b, StandardCharsets.UTF_8); if (!Naipes.MAZOS.containsKey(id)) yield Pedidos.MALA; CompoundTag t = Hilo.lee(p, "cartas"); t.putString("dorso", id); Hilo.guarda(p, "cartas", t); yield Pedidos.ACEPTADO; }
            // Una carta del almacen: llamarla, o serla si la clase puede. El metal lleva lo suyo por su propio camino.
            case "carta" -> { String[] q = new String(b, StandardCharsets.UTF_8).split(" "); if (b.length > 96 || q.length != 2 || !(q[0].equals("llama") || q[0].equals("ser"))) yield Pedidos.MALA; if (!com.codecinis.metal.cartas.Mazo.tiene(p, q[1])) yield Pedidos.MATERIALES; if (com.codecinis.metal.Colada.es(p)) yield com.codecinis.metal.vivo.Enjambre.pide(p, (q[0].equals("ser") ? "cuerpo " : "traje ") + q[1]) == com.codecinis.metal.vivo.Enjambre.R.SI ? Pedidos.ACEPTADO : Pedidos.LUGAR; yield com.codecinis.metal.cartas.Baraja.elige(p, q[0].equals("ser") ? "cuerpo" : "invoca", q[1]) ? Pedidos.ACEPTADO : Pedidos.LUGAR; }
            // La terminal: «orden 0 1 2», «receta a,b,c,d,e,f», «parte patas arana».
            case "metal" -> { String q = new String(b, StandardCharsets.UTF_8); if (b.length > 96 || !(q.startsWith("orden ") || q.startsWith("receta ") || q.startsWith("parte "))) yield Pedidos.MALA; if (!com.codecinis.metal.Colada.es(p)) yield Pedidos.LUGAR; var w = com.codecinis.metal.vivo.Enjambre.pide(p, q); yield w == com.codecinis.metal.vivo.Enjambre.R.SI ? Pedidos.ACEPTADO : w == com.codecinis.metal.vivo.Enjambre.R.SIN_CARTA || w == com.codecinis.metal.vivo.Enjambre.R.NO_SABE ? Pedidos.MATERIALES : w == com.codecinis.metal.vivo.Enjambre.R.NO_VALE ? Pedidos.MALA : Pedidos.LUGAR; }
            // La colonia, desde el telefono: las mismas ordenes de la rueda y los tres poderes.
            case "hongo" -> { String q = new String(b, StandardCharsets.UTF_8); if (!com.codecinis.maestro.Maestro.lleva(p)) yield Pedidos.LUGAR; switch (q) { case "sigueme" -> com.codecinis.maestro.Maestro.pide(p, com.codecinis.maestro.Maestro.Accion.SIGUEME); case "cuida" -> com.codecinis.maestro.Maestro.pide(p, com.codecinis.maestro.Maestro.Accion.CUIDA); case "busca" -> com.codecinis.maestro.Maestro.pide(p, com.codecinis.maestro.Maestro.Accion.BUSCA); case "vuelve" -> com.codecinis.maestro.Maestro.pide(p, com.codecinis.maestro.Maestro.Accion.VUELVE); case "nube", "anillo", "red" -> com.codecinis.maestro.Micelio.desdeLejos(p, q.equals("nube") ? 0 : q.equals("anillo") ? 1 : 2); default -> { yield Pedidos.MALA; } } yield Pedidos.ACEPTADO; }
            default -> Pedidos.LUGAR;
        };
        Viajes.cuenta(p); Arcanos.cuenta(p); Cartas.cuenta(p); return r;
    }
    private static byte codigo(int n) { return n == 0 ? Pedidos.ACEPTADO : n == 1 ? Pedidos.MATERIALES : Pedidos.LUGAR; }
}
