package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.memoria.Memoria;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.jetbrains.annotations.Nullable;

/**
 * Quien es alguien de una aldea: de donde vino, como es, a quien quiere, que le paso y como esta. La llena el puesto «gente»; «hogar» la
 * lee para amoblar su casa. Sale de una semilla propia, asi que contesta lo mismo aunque la persona no este cargada.
 */
public final class Persona {
    /** Algo cambio en su vida: {@code que} es «animo», «familia», «perdida», «nace», «ayuda», «golpe», «rol» o «casa». */ @FunctionalInterface public interface Oye { void cambia(ServerLevel l, Persona p, String que); }
    public static final List<Oye> AL_CAMBIAR = new CopyOnWriteArrayList<>();
    public final UUID id; public final long semilla; final Alguien a; /** Nulo si no vive en ninguna aldea conocida. */ @Nullable final Pueblo de;
    Persona(Alguien a, @Nullable Pueblo de) { this.a = a; this.de = de; id = a.id; semilla = a.semilla; }

    public static Persona de(Villager v) { Persona p = v.getServer() == null ? null : de(v.getServer(), v.getUUID()); if (p != null) return p; Alguien a = new Alguien(v.getUUID()); a.nombre = v.getName().getString(); if (v.isBaby()) { a.edad = 5 + a.suyo(3, 8); a.rol = Rol.NINO; } return new Persona(a, null); }
    /** Quien es, aunque este lejos o sin cargar; nada si ninguna aldea la conoce. */ @Nullable public static Persona de(net.minecraft.server.MinecraftServer s, UUID u) { Pueblo p = Aldeas.vive(s, u); Alguien a = p == null ? null : p.c.de(u); return a == null ? null : new Persona(a, p); }
    /** Quien duerme en esa cama, o nadie. Sirve cualquiera de sus dos mitades. */
    @Nullable public static Persona deCama(ServerLevel l, BlockPos cama) { Pueblo p = Aldeas.alcanza(l, cama, false); if (p == null) return null; long b = cabecera(l, cama).asLong(); for (Alguien a : p.c.gente.values()) if (a.cama == b) return new Persona(a, p); return null; }
    static BlockPos cabecera(ServerLevel l, BlockPos b) { if (!com.codecinis.mas.Cargado.esta(l, b)) return b; BlockState s = l.getBlockState(b); return s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.FOOT ? b.relative(s.getValue(BedBlock.FACING)) : b; }
    /** Todos los que viven ahi. */ public static List<Persona> todas(Pueblo p) { List<Persona> l = new ArrayList<>(); for (Alguien a : p.c.gente.values()) l.add(new Persona(a, p)); return l; }
    public String nombre() { return a.nombre; } public int edad() { return a.edad; } @Nullable public Pueblo pueblo() { return de; }
    /** El mismo que dice {@link Pueblo#rol}. Vacio si no vive en una aldea. */ public String rol() { return a.rol == null ? "" : a.rol.clave; }
    /** Dos rasgos: ordenada, coleccionista, austera, sonadora, golosa, miedosa, orgullosa, bromista, callada, curiosa, terca, tierna. */ public List<String> como() { return List.of(a.uno.clave, a.otro.clave); }
    /** Con quien vive: primero su pareja. */ public List<UUID> familia() { List<UUID> l = new ArrayList<>(a.familia); if (a.pareja != null) { l.remove(a.pareja); l.add(0, a.pareja); } return List.copyOf(l); }
    /** Lo que le ha pasado, lo mas pesado primero, en claves: «perdio_hijo», «vino_de:taiga», «sobrevivio_incendio», «lo_ayudo_jugador»… */ public List<String> pasado() { return a.porPeso().stream().map(Suceso::corto).toList(); }
    /** De -100 (pena honda) a 100 (alegria). */ public int animo() { return a.animo; }
    /** Esta enferma y se queda en casa. */ public boolean enferma() { return a.enferma > 0; }
    /** Lo que siente por ese jugador, de -100 a 100: lo suyo, y la mitad de la confianza que ya anota la memoria. */ public int hacia(ServerPlayer p) { return Math.max(-100, Math.min(100, a.siente(p.getUUID()) + Memoria.lazo(id, p, Memoria.Faceta.CONFIANZA) / 2)); }
    @Nullable public BlockPos cama() { return a.cama == Long.MIN_VALUE ? null : BlockPos.of(a.cama); }
    static void avisa(ServerLevel l, Persona p, String que) { for (Oye o : AL_CAMBIAR) try { o.cambia(l, p, que); } catch (RuntimeException e) { LogUtils.getLogger().error("Persona: alguien fallo al oir", e); } }
}
