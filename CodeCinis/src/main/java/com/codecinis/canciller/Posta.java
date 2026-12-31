package com.codecinis.canciller;

import com.codecinis.core.canciller.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;

/** El puente y la posta, para el resto del mod: cuando alguien lo termina, y lo que la rueda de conversar de cada dia tiene que sumar. */
public final class Posta {
    /** Quien quiera saberlo se suma a {@link #AL_TERMINAR}. Siempre en el servidor. */
    @FunctionalInterface public interface Oye { void termina(ServerPlayer p, String manera, String entrega, String paso); }
    public static final List<Oye> AL_TERMINAR = new java.util.concurrent.CopyOnWriteArrayList<>();
    private Posta() { }

    /**
     * Unico lugar por donde pasa el final. Una vez por persona y por aldea, aunque se cierre el juego en medio o la persona no
     * estuviera cuando ocurrio: entonces llega al volver.
     * @param manera {@code escolta}, {@code releva} o {@code retira}: lo que prometio, cumplido. {@code avisa}: dijo a tiempo que no
     *     seguia. {@code deja}: se fue sin decirlo. Y aparte, otro dia quiza, {@code recupera}: devolvio los remedios que se perdieron
     * @param entrega {@code llego}, {@code tarde}, {@code perdida} o {@code recuperada} @param paso {@code tenido}, {@code pasaron} o {@code nadie}
     */
    static void termina(ServerPlayer p, String manera, String entrega, String paso) { for (Oye o : AL_TERMINAR) try { o.termina(p, manera, entrega, paso); } catch (RuntimeException e) { com.mojang.logging.LogUtils.getLogger().error("Posta: alguien fallo al oir el final", e); } }

    /** Es alguien del episodio y hay de que hablar: se abre su rueda en vez de la de siempre, y desde ella se llega a la otra. */
    public static boolean habla(ServerPlayer p, Villager v) { Cuentas c = Cancilleria.de(p); if (c == null) return false; ListTag l = new ListTag(); PuenteYPosta.opciones(p, c, v, l); return !l.isEmpty() && !PuenteYPosta.rol(p, v.getUUID()).isEmpty() && Cancilleria.habla(p, v); }
    /** Lo que alguien que no es del episodio puede hacer por el: mirar el otro lado, o recibir lo que se debe. */
    public static List<String> suma(ServerPlayer p, Villager v) { Cuentas c = Cancilleria.de(p); if (c == null) return List.of(); List<String> r = new ArrayList<>(); ListTag l = new ListTag(); PuenteYPosta.opciones(p, c, v, l); for (Tag t : l) if (t.getAsString().equals("reten")) r.add("reten"); if (Cancilleria.debe(p, c, v)) r.add("repara"); if (Cancilleria.suya(p) && Aldea.alcalde(p, v)) r.add("pacto"); return r; }
    public static void pide(ServerPlayer p, Villager v, String que) { CompoundTag t = new CompoundTag(); t.putInt("ser", v.getId()); t.putString("hace", que); Cancilleria.pide(p, t); }
}
