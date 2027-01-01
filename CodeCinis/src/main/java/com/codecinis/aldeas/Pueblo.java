package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.memoria.Memoria;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.npc.Villager;
import org.jetbrains.annotations.Nullable;

/**
 * El contrato de una aldea con el resto del mod. Lo llena el puesto «gente»; los demas solo preguntan. Contesta tambien si la aldea no
 * esta cargada: lo ultimo que se supo de ella.
 */
public final class Pueblo {
    /** Cambio el estado, el alcalde o lo que alguien aporto. Siempre en el servidor. */
    @FunctionalInterface public interface Oye { void cambia(ServerLevel l, Pueblo a); }
    public static final List<Oye> AL_CAMBIAR = new CopyOnWriteArrayList<>();

    /** La misma clave que usa la Cancilleria: el mundo y la campana. */ public final String clave;
    /** llanura, desierto, sabana, nieve, taiga, copas, islas, hongal, herreros, palafitos, caleta, cerro, socavon o cascada. */ public final String tipo;
    public final BlockPos campana;
    /** Quien es quien y como estan. */ final Comunidad c; /** Hay alguien cerca y su dia corre. */ boolean viva; /** Lo que se ve desde aqui: solo mientras alguien la mira. */ Sitios sitios; List<Villager> estan = List.of();
    long desde, censo = -999; int medida = -1, repartos;
    Pueblo(String clave, String tipo, BlockPos campana, Comunidad c) { this.clave = clave; this.tipo = tipo; this.campana = campana; this.c = c; }

    /** De que tipo es la aldea de ese lugar; si no hay, la que iria por el clima. */ public static String tipo(ServerLevel l, BlockPos b) { return Aldeas.tipo(l, b); }
    /** La aldea que alcanza ese lugar, o nada. */ @Nullable public static Pueblo de(ServerLevel l, BlockPos b) { return Aldeas.alcanza(l, b, true); }
    /** La que tiene esa clave, este donde este. */ @Nullable public static Pueblo de(net.minecraft.server.MinecraftServer s, String clave) { return Aldeas.de(s).son.get(clave); }
    /** Quien decide hoy. Nada si todavia no hay o no esta cargado. */ @Nullable public Villager alcalde(ServerLevel l) { return c.alcalde != null && l.getEntity(c.alcalde) instanceof Villager v && v.isAlive() ? v : null; }
    /** Como se llama, aunque no este cargado; vacio si no hay. */ public String nombreDelAlcalde() { return c.nombre(c.alcalde); }
    /** El rol de una persona, en minusculas: alcalde, aguador, cocina, siembra, cria, pesca, taller, construye, guardia, cura, escribe, taberna, viaja, musica, abuelo, nino. */
    public static String rol(Villager v) { return Persona.de(v).rol(); }
    /** De 0 a 3. */ public int nivel(Cosa q) { return c.nivel[q.ordinal()]; }
    /** Lo que mas falta hoy, o nada si esta bien. */ @Nullable public Cosa falta() { int f = c.falta(); return f < 0 ? null : Cosa.values()[f]; }
    /** Lo que le sobra y lo que le falta por su lugar, como objetos. Queda guardado para el comercio que vendra. */
    public List<String> sobran() { List<String> l = new ArrayList<>(c.nivel[4] == 0 && c.nivel[2] == 0 ? List.of() : Tipo.de(tipo).sobra); if (c.nivel[1] == 3) l.add(Tipo.de(tipo).delAgua() ? "minecraft:cod" : "minecraft:bread"); return List.copyOf(new LinkedHashSet<>(l)); }
    public List<String> faltan() { List<String> l = new ArrayList<>(); if (c.nivel[0] == 0) l.add("minecraft:water_bucket"); if (c.nivel[1] <= 1) l.add("minecraft:bread"); l.addAll(Tipo.de(tipo).falta); if (c.nivel[2] <= 1) l.add("minecraft:white_wool"); if (c.nivel[3] <= 1) l.add("minecraft:torch"); l.removeAll(c.nivel[1] == 3 ? Set.of("minecraft:bread") : Set.of()); return List.copyOf(new LinkedHashSet<>(l)); }
    /** Alguien hizo algo por la aldea: sube la cuenta de esa cosa. {@code cuanto} de 1 (un gesto) a 10 (algo grande). */
    public void aporta(@Nullable ServerPlayer p, Cosa q, int cuanto) { if (cuanto <= 0) return; var s = p != null ? p.server : net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer(); if (s == null) return; c.aporta(p == null ? null : p.getUUID(), q.ordinal(), Math.min(10, cuanto), Memoria.dia(s)); avisa(s); }
    /** Cuanto la quiere esta aldea, de -100 a 100. */ public int aprecio(ServerPlayer p) { return c.aprecio(p.getUUID()); }

    // ------------------------------------------------------------------ hacia adentro

    @Nullable ServerLevel mundo(net.minecraft.server.MinecraftServer s) { for (ServerLevel l : s.getAllLevels()) if (clave.startsWith(l.dimension().location() + "|")) return l; return null; }
    void avisa(net.minecraft.server.MinecraftServer s) { ServerLevel l = mundo(s); if (l != null) for (Oye o : AL_CAMBIAR) try { o.cambia(l, this); } catch (RuntimeException e) { LogUtils.getLogger().error("Pueblo: alguien fallo al oir", e); } }
    void avisa(ServerLevel l, List<Comunidad.Cambio> son) { Set<String> ya = new HashSet<>(); for (Comunidad.Cambio q : son) { Alguien a = c.de(q.quien()); if (a != null && ya.add(q.quien() + q.que())) Persona.avisa(l, new Persona(a, this), q.que()); } if (!son.isEmpty()) Vida.rolNuevo(this, son); }
    Tipo t() { return Tipo.de(tipo); }
    /** Por donde anda cada quien; nulo si no vive aqui. */ @Nullable Alguien de(Villager v) { return c.de(v.getUUID()); }
}
