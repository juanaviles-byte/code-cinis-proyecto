package com.codecinis.client.luces;

import com.google.gson.*;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que alumbra con color propio: la forja, el altar, la piedra de redstone, lo corrupto. La lista esta en {@code luces.json}. Se repasa
 * un cubo de 16 por tick, y solo si su paleta dice que hay algo: preguntarle a la paleta no cuesta nada.
 */
final class Focos {
    enum Tipo { ARCANO, TECNICO, CORRUPTO, FUEGO, VIVO }
    record Regla(Tipo tipo, float r, float g, float b, float fuerza, float radio, float peso, boolean prendido, boolean noche) { }
    static final class Foco { final long id; final Regla q; double x, y, z; /** Su color: el de la regla, o el del hongo que alumbra. */ float r, g, b; int n; float va; boolean sigue; Foco(long id, Regla q) { this.id = id; this.q = q; r = q.r; g = q.g; b = q.b; } float fuerza() { return q.fuerza * Math.min(1.7F, .8F + .2F * n) * (q.noche ? com.codecinis.client.vivo.Vivo.deNoche() : 1); } }
    private static final Map<Block, Regla> REGLAS = new IdentityHashMap<>(); private static JsonArray dichas = new JsonArray(); private static boolean armadas;
    private static final Map<Long, List<Foco>> CUBOS = new HashMap<>(); private static final List<Foco> PUESTOS = new ArrayList<>(); private static final List<int[]> ORDEN = new ArrayList<>(); private static int turno, cuenta; private static ClientLevel mundo;
    /** Cuanto hay cerca de cada cosa, de 0 a 1: el lugar entero toma su aire. */ static final float[] PRESENCIA = new float[Tipo.values().length]; private static final float[] META = new float[PRESENCIA.length];
    static { for (int x = -2; x <= 2; x++) for (int y = -1; y <= 1; y++) for (int z = -2; z <= 2; z++) ORDEN.add(new int[] {x, y, z}); ORDEN.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1] + a[2] * a[2])); }
    private Focos() { }
    static void reglas(JsonArray a) { dichas = a; armadas = false; suelta(); }
    static void suelta() { CUBOS.clear(); PUESTOS.clear(); Arrays.fill(PRESENCIA, 0); mundo = null; }
    static List<Foco> puestos() { return PUESTOS; }
    /** Lo que ya alumbra por su regla no se cuenta dos veces. */ static boolean conoce(BlockState s) { Regla q = regla(s); return q != null && q.fuerza > 0 && !q.noche; }

    /** Las etiquetas recien valen dentro de un mundo; por eso se arma al entrar. */
    private static void arma() {
        armadas = true; REGLAS.clear();
        for (JsonElement e : dichas) { JsonObject o = e.getAsJsonObject(); int c = Integer.parseInt(o.get("color").getAsString().substring(1), 16); float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F; Regla q = new Regla(Tipo.valueOf(o.get("tipo").getAsString().toUpperCase(Locale.ROOT)), r * r, g * g, b * b, o.get("fuerza").getAsFloat(), o.get("radio").getAsFloat(), o.get("peso").getAsFloat(), o.has("prendido") && o.get("prendido").getAsBoolean(), o.has("noche") && o.get("noche").getAsBoolean());
            for (JsonElement x : o.getAsJsonArray("bloques")) { String s = x.getAsString(); if (s.startsWith("#")) BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, ResourceLocation.parse(s.substring(1)))).ifPresent(t -> t.forEach(h -> REGLAS.putIfAbsent(h.value(), q))); else BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(s)).ifPresent(k -> REGLAS.put(k, q)); } }
    }
    private static Regla regla(BlockState s) { Regla q = REGLAS.get(s.getBlock()); if (q == null || !q.prendido) return q; if (s.hasProperty(BlockStateProperties.LIT)) return s.getValue(BlockStateProperties.LIT) ? q : null; if (s.hasProperty(BlockStateProperties.POWER)) return s.getValue(BlockStateProperties.POWER) > 0 ? q : null; if (s.hasProperty(BlockStateProperties.POWERED)) return s.getValue(BlockStateProperties.POWERED) ? q : null; return q; }

    static void pasa(ClientLevel l, BlockPos b, int caben) {
        if (l != mundo) { suelta(); mundo = l; armadas = false; } if (!armadas) arma(); int cx = b.getX() >> 4, cy = b.getY() >> 4, cz = b.getZ() >> 4;
        // Uno de cada dos turnos es para los de al lado: lo que se enciende junto a uno se nota antes de un segundo y medio.
        int[] o = ORDEN.get((turno & 1) == 0 ? turno / 2 % 27 : turno / 2 % ORDEN.size()); turno++; cubo(l, cx + o[0], cy + o[1], cz + o[2]); if (turno % 5 == 0) elige(b, cx, cy, cz, caben);
        for (Iterator<Foco> i = PUESTOS.iterator(); i.hasNext(); ) { Foco f = i.next(); f.va = net.minecraft.util.Mth.clamp(f.va + (f.sigue ? .08F : -.08F), 0, 1); if (f.va <= 0 && !f.sigue) i.remove(); } for (int i = 0; i < META.length; i++) PRESENCIA[i] += (META[i] - PRESENCIA[i]) * .05F;
    }
    private static void cubo(ClientLevel l, int x, int y, int z) {
        long k = SectionPos.asLong(x, y, z); int i = l.getSectionIndexFromSectionY(y); LevelChunk c = i < 0 || i >= l.getSectionsCount() ? null : l.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false); LevelChunkSection s = c == null ? null : c.getSection(i); if (s == null || s.hasOnlyAir() || !s.maybeHas(q -> REGLAS.containsKey(q.getBlock()))) { CUBOS.remove(k); return; }
        Map<Long, Foco> son = new HashMap<>(); for (int a = 0; a < 4096; a++) { int u = a & 15, w = a >> 4 & 15, v = a >> 8; BlockState q = s.getBlockState(u, v, w); if (q.isAir()) continue; Regla r = regla(q); if (r == null) continue; long id = k * 31 + (u >> 2) * 97 + (v >> 2) * 389 + (w >> 2) * 1553 + r.tipo.ordinal() * 6151L + r.hashCode(); Foco f = son.computeIfAbsent(id, z2 -> new Foco(id, r)); if (r.noche && f.n == 0) { int c0 = com.codecinis.client.vivo.Vivo.luzDe(q, (x << 4) + u, (z << 4) + w); if (c0 != -1) { f.r = (c0 >> 16 & 255) / 255F; f.g = (c0 >> 8 & 255) / 255F; f.b = (c0 & 255) / 255F; f.r *= f.r; f.g *= f.g; f.b *= f.b; } } f.x += (x << 4) + u + .5; f.y += (y << 4) + v + .6; f.z += (z << 4) + w + .5; f.n++; }
        for (Foco f : son.values()) { f.x /= f.n; f.y /= f.n; f.z /= f.n; } if (son.isEmpty()) CUBOS.remove(k); else CUBOS.put(k, new ArrayList<>(son.values()));
    }
    private static float vale(Foco f, BlockPos b) { double d = b.distToCenterSqr(f.x, f.y, f.z); return f.fuerza() * f.q.radio * f.q.radio / (float) (d + 16); }
    private static void elige(BlockPos b, int cx, int cy, int cz, int caben) {
        CUBOS.keySet().removeIf(k -> Math.abs(SectionPos.x(k) - cx) > 3 || Math.abs(SectionPos.y(k) - cy) > 2 || Math.abs(SectionPos.z(k) - cz) > 3); List<Foco> t = new ArrayList<>(); Arrays.fill(META, 0);
        for (List<Foco> l : CUBOS.values()) for (Foco f : l) { if (f.q.fuerza > 0) t.add(f); META[f.q.tipo.ordinal()] += f.q.peso * Math.min(3, f.n) * 30 / (float) (b.distToCenterSqr(f.x, f.y, f.z) + 30); } for (int i = 0; i < META.length; i++) META[i] = Math.min(1, META[i]);
        t.sort((p, q) -> Float.compare(vale(q, b), vale(p, b))); for (Foco f : PUESTOS) f.sigue = false; int n = 0; for (Foco f : t) { if (n++ >= caben) break; Foco ya = null; for (Foco q : PUESTOS) if (q.id == f.id) ya = q; if (ya == null) { PUESTOS.add(f); f.sigue = true; } else { ya.sigue = true; ya.x = f.x; ya.y = f.y; ya.z = f.z; ya.r = f.r; ya.g = f.g; ya.b = f.b; ya.n = f.n; } }
    }
    static String dice() { return REGLAS.size() + " bloques con regla, " + CUBOS.size() + " cubos, " + PUESTOS.size() + " puestos, presencia " + Arrays.toString(PRESENCIA); }
}
