package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.village.poi.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;

/** Las aldeas de un mundo, en un archivo aparte. Una sola vez por aldea: la clave es el mundo y la campana, la misma de la Cancilleria. */
final class Aldeas extends SavedData {
    private static final String ARCHIVO = "codecinis_aldeas"; private static final int VERSION = 1, CABEN = 48; /** Hasta donde alcanza una aldea desde su campana. */ static final int ALCANZA = 80;
    /** La que se uso ultimo, al final. */ final Map<String, Pueblo> son = new LinkedHashMap<>(); private CompoundTag nuevo; private final Map<String, CompoundTag> ajenas = new HashMap<>();
    /** Donde ya se busco una campana y no habia: no se vuelve a preguntar por un rato. */ private static final Map<Long, Long> NO = new HashMap<>(); private static final Map<UUID, Pueblo> VIVE = new HashMap<>();
    static void olvida() { NO.clear(); VIVE.clear(); }

    static Aldeas de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Aldeas::lee, Aldeas::new, ARCHIVO); }
    private static Aldeas lee(CompoundTag t) {
        Aldeas a = new Aldeas(); if (t.getByte("v") > VERSION) { a.nuevo = t.copy(); return a; } for (Tag x : t.getList("son", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; String k = q.getString("k"); Comunidad c = Comunidad.lee(k, q.getString("t"), q.getByteArray("b")); BlockPos b = BlockPos.of(q.getLong("c")); if (c == null) { a.ajenas.put(k, q.copy()); continue; } a.son.put(k, new Pueblo(k, c.tipo, b, c)); } VIVE.clear(); for (Pueblo p : a.son.values()) for (UUID u : p.c.gente.keySet()) VIVE.put(u, p); return a;
    }
    @Override public CompoundTag save(CompoundTag t) { if (nuevo != null) return t.merge(nuevo); t.putByte("v", (byte) VERSION); ListTag l = new ListTag(); for (Pueblo p : son.values()) { CompoundTag q = new CompoundTag(); q.putString("k", p.clave); q.putString("t", p.tipo); q.putLong("c", p.campana.asLong()); q.putByteArray("b", p.c.guarda()); l.add(q); } l.addAll(ajenas.values()); t.put("son", l); return t; }
    @Override public boolean isDirty() { boolean s = false; for (Pueblo p : son.values()) s |= p.c.toma(); if (s && nuevo == null) setDirty(); return super.isDirty(); }

    /** Donde vive esa persona, este cargada o no. */ static Pueblo vive(MinecraftServer s, UUID u) { de(s); return VIVE.get(u); }
    static void vive(UUID u, Pueblo p) { if (p == null) VIVE.remove(u); else VIVE.put(u, p); }

    /** La aldea que alcanza ese lugar. Si nadie la conocia y hay campana, empieza a existir ahora. */
    static Pueblo alcanza(ServerLevel l, BlockPos b, boolean busca) {
        Aldeas a = de(l.getServer()); String m = l.dimension().location() + "|"; Pueblo g = null; double cerca = ALCANZA * ALCANZA; for (Pueblo p : a.son.values()) if (p.clave.startsWith(m)) { double d = lejos(p.campana, b); if (d <= cerca && Math.abs(p.campana.getY() - b.getY()) < 64) { cerca = d; g = p; } }
        if (g != null || !busca || a.nuevo != null) return g; long k = b.asLong() >> 4 ^ (long) m.hashCode() << 32, ya = l.getGameTime(); k = BlockPos.asLong(b.getX() >> 3, b.getY() >> 3, b.getZ() >> 3) ^ (long) m.hashCode() << 40; Long antes = NO.get(k); if (antes != null && ya - antes < 60 && ya >= antes) return null; if (NO.size() > 1024) NO.clear(); NO.put(k, ya);
        BlockPos c = l.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), b, 64, PoiManager.Occupancy.ANY).orElse(null); if (c == null || !com.codecinis.mas.Cargado.esta(l, c) || l.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(c).inflate(48, 32, 48), v -> v.isAlive()).size() < 2) return null; String clave = m + c.getX() + "|" + c.getY() + "|" + c.getZ(); if (a.ajenas.containsKey(clave)) return null;
        if (a.son.size() >= CABEN) { Pueblo sale = null; int peor = Integer.MAX_VALUE; for (Pueblo p : a.son.values()) { int v = p.c.dia; for (UUID u : p.c.conocen()) v += Math.abs(p.c.aprecio(u)); if (v < peor && !p.viva) { peor = v; sale = p; } } if (sale == null) return null; a.son.remove(sale.clave); for (UUID u : sale.c.gente.keySet()) VIVE.remove(u); }
        String t = tipo(l, c); g = new Pueblo(clave, t, c.immutable(), new Comunidad(clave, t)); a.son.put(clave, g); g.c.cambio(); NO.clear(); return g;
    }
    static double lejos(BlockPos a, BlockPos b) { double x = a.getX() - b.getX(), z = a.getZ() - b.getZ(); return x * x + z * z; }

    /** Por lo que la hizo nacer; si no se sabe, por el clima. */
    static String tipo(ServerLevel l, BlockPos b) {
        Registry<Structure> r = l.registryAccess().registryOrThrow(Registries.STRUCTURE); String a = ""; for (Structure e : l.structureManager().getAllStructuresAt(b).keySet()) { ResourceLocation k = r.getKey(e); if (k == null) continue; String n = k.getPath(); if (n.startsWith("aldea_") && Tipo.hay(n.substring(6))) return n.substring(6); if (n.startsWith("village_")) a = n.contains("desert") ? "desierto" : n.contains("savanna") ? "sabana" : n.contains("taiga") ? "taiga" : n.contains("snowy") ? "nieve" : "llanura"; }
        if (a.isEmpty()) { float t = l.getBiome(b).value().getBaseTemperature(); a = t < .15F ? "nieve" : t < .5F ? "taiga" : t > 1.5F ? "desierto" : t > 1 ? "sabana" : "llanura"; } return a;
    }
}
