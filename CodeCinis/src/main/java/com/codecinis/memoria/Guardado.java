package com.codecinis.memoria;

import com.codecinis.core.memoria.Cronica;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Donde vive la memoria: un archivo aparte por mundo. Lo que no reconoce lo devuelve igual, y si viene de una version mas nueva no lo toca. */
final class Guardado extends SavedData {
    static final String ARCHIVO = "codecinis_memoria"; private static final int VERSION = 1; private static final Set<String> TROZOS = Set.of("h", "c", "l", "p", "e", "z", "x", "g", "s");
    Cronica c = new Cronica(); private CompoundTag resto = new CompoundTag(), otros = new CompoundTag(), nuevo;
    static Guardado de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Guardado::lee, Guardado::new, ARCHIVO); }
    static Guardado lee(CompoundTag t) {
        Guardado g = new Guardado(); if (t.getByte("v") > VERSION) { g.nuevo = t.copy(); g.c.apagada = true; return g; } CompoundTag m = t.getCompound("m"); Map<String, byte[]> b = new HashMap<>(); for (String k : m.getAllKeys()) if (TROZOS.contains(k)) b.put(k, m.getByteArray(k)); else g.otros.put(k, m.get(k).copy()); g.c = Cronica.lee(b); g.c.apagada = t.getBoolean("apagada"); for (String k : t.getAllKeys()) if (!Set.of("v", "m", "apagada").contains(k)) g.resto.put(k, t.get(k).copy()); return g;
    }
    @Override public CompoundTag save(CompoundTag t) { if (nuevo != null) return t.merge(nuevo); t.merge(resto); t.putByte("v", (byte) VERSION); if (c.apagada) t.putBoolean("apagada", true); CompoundTag m = otros.copy(); c.guarda().forEach(m::putByteArray); t.put("m", m); return t; }
    /** Solo se escribe si algo cambio desde la ultima vez. */
    @Override public boolean isDirty() { if (c.toma() && nuevo == null) setDirty(); return super.isDirty(); }
}
