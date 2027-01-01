package com.codecinis.aldeas.hogar;

import com.codecinis.CodeCinis;
import com.codecinis.aldeas.*;
import com.codecinis.core.hogar.*;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El interior de cada casa. Cuando alguien se acerca a una aldea por primera vez, amuebla sus casas antes de que se vean por dentro, de a
 * poco y una sola vez. Lo que puso queda anotado: lo que un jugador cambio deja de ser suyo y no se vuelve a tocar.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Hogares {
    /** Por tick, para todo: 0,45 milesimas, y lo que tarde el ultimo bloque. A que distancia se empieza, y cuantas casas a la vez. */
    private static final long GASTA = 450_000; private static final int LEJOS = 96, A_LA_VEZ = 4;
    private static final Map<Long, List<Casita>> ALDEAS = new HashMap<>(); private static final Map<Long, Casita> DE = new HashMap<>(); private static final List<Faena> VAN = new ArrayList<>(); private static ServerLevel mundo;
    /** Para probar: quien vive en cada casa, y la cuenta de casas hechas, casas ajenas, bloques puestos, peor tick en nanos. */
    public static Function<BlockPos, Quien> prueba; public static final long[] CUENTA = new long[6]; public static final Map<String, Integer> CAIDAS = new TreeMap<>();
    private Hogares() { }

    static { Persona.AL_CAMBIAR.add(Cambia::oye); Pueblo.AL_CAMBIAR.add(Cambia::oye); }

    @SubscribeEvent public static void alPasar(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD || Datos.libro == null) return; mundo = l; long t0 = System.nanoTime(), k = l.getGameTime(); List<ServerPlayer> ps = l.players(); if (ps.isEmpty() && VAN.isEmpty()) return;
        if (k % 40 == 11) for (ServerPlayer p : ps) busca(l, p); else if (k % 10 == 3) cola(l, ps); else if (k % 100 == 57) Cambia.revisa(l);
        if (!VAN.isEmpty()) { long hasta = t0 + GASTA; for (int i = 0; i < VAN.size() && System.nanoTime() < hasta; i++) { Faena f = VAN.get(i); boolean fin; try { fin = f.sigue(hasta); } catch (RuntimeException x) { LogUtils.getLogger().error("Hogar: fallo una casa {}", f.c.plantilla(), x); f.h.estado = Hogar.AJENA; f.g.setDirty(); fin = true; } if (fin) VAN.remove(i--); } long d = System.nanoTime() - t0; CUENTA[3] = Math.max(CUENTA[3], d); CUENTA[4] += d; CUENTA[5]++; }
    }
    @SubscribeEvent public static void alParar(ServerStoppingEvent e) { for (Faena f : List.copyOf(VAN)) try { f.acaba(); } catch (RuntimeException x) { LogUtils.getLogger().error("Hogar: no se pudo terminar una casa", x); } VAN.clear(); ALDEAS.clear(); DE.clear(); mundo = null; }

    // ------------------------------------------------------------------ que aldeas hay cerca

    /** Mira trece puntos alrededor: una aldea mide mas que el espacio entre ellos. */
    private static void busca(ServerLevel l, ServerPlayer p) { int cx = p.chunkPosition().x, cz = p.chunkPosition().z; for (int r = 0; r <= 6; r += 3) for (int i = 0; i < (r == 0 ? 1 : r == 3 ? 4 : 8); i++) { double a = Math.PI * 2 * i / (r == 3 ? 4 : 8); mira(l, cx + (int) Math.round(Math.cos(a) * r), cz + (int) Math.round(Math.sin(a) * r)); } }
    private static void mira(ServerLevel l, int x, int z) {
        ChunkAccess c = l.getChunkSource().getChunkNow(x, z); if (c == null || !c.hasAnyStructureReferences()) return; Registry<Structure> r = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var e : c.getAllReferences().entrySet()) { ResourceLocation id = r.getKey(e.getKey()); if (id == null) continue; String t = tipo(id); if (t == null) continue; for (long n : e.getValue()) if (!ALDEAS.containsKey(n)) { /* si el pedazo donde empieza no llego, se espera: pedirlo aqui detendria el juego */ ChunkAccess de = l.getChunkSource().getChunkNow(ChunkPos.getX(n), ChunkPos.getZ(n)); if (de == null) continue; StructureStart s = l.structureManager().getStartForStructure(SectionPos.of(new ChunkPos(n), 0), e.getKey(), de); if (s != null && s.isValid()) anota(n, t, s.getPieces()); } }
    }
    /** De que tipo es esa aldea, o nada si no es una. */
    static String tipo(ResourceLocation id) { String n = id.getPath(); if (n.startsWith("aldea_")) return n.substring(6); return !n.startsWith("village_") ? null : switch (n) { case "village_desert" -> "desierto"; case "village_savanna" -> "sabana"; case "village_taiga" -> "taiga"; case "village_snowy" -> "nieve"; default -> "llanura"; }; }
    /** Las casas de Minecraft en los mundos ya empezados: para que sirven, por como se llaman. Sus cuartos se buscan mirando. */
    private static Datos.Plano deMinecraft(String id) { if (!id.startsWith("minecraft:village/") || !id.contains("/houses/") || id.contains("zombie")) return null; String n = id.substring(id.lastIndexOf('/') + 1); if (n.contains("house") && (n.contains("small") || n.contains("medium") || n.contains("big"))) return new Datos.Plano("casa", "", true, 0, null, List.of(), List.of()); return null; }
    static void anota(long aldea, String tipo, List<StructurePiece> ps) {
        List<Casita> l = new ArrayList<>(); for (StructurePiece q : ps) if (q instanceof PoolElementStructurePiece p) { String s = p.getElement().toString(); int i = s.indexOf("Left["); if (i < 0) continue; String id = s.substring(i + 5, s.indexOf(']', i)); Datos.Plano d = Datos.planos.get(id); if (d == null) d = deMinecraft(id); if (d == null) continue; String es = d.es(); if (!es.equals("casa") && !Datos.libro.lugares.containsKey(es)) continue; Casita c = Casita.de(p, d, new ResourceLocation(id), aldea, d.aldea().isEmpty() ? tipo : d.aldea()); if (c != null) { l.add(c); DE.put(c.clave(), c); } } ALDEAS.put(aldea, l);
    }

    // ------------------------------------------------------------------ que casa sigue

    private static void cola(ServerLevel l, List<ServerPlayer> ps) {
        if (ALDEAS.isEmpty() || VAN.stream().filter(f -> cargada(l, f.c)).count() >= A_LA_VEZ) return; Guarda g = Guarda.de(l); Casita m = null; double cerca = LEJOS * LEJOS;
        for (List<Casita> cs : ALDEAS.values()) for (Casita c : cs) { Hogar h = g.casas.get(c.clave()); if (h != null && h.estado != Hogar.NADA || va(c)) continue; for (ServerPlayer p : ps) { double d = p.distanceToSqr(Vec3.atCenterOf(c.medio())); if (d < cerca && cargada(l, c)) { cerca = d; m = c; } } }
        if (m == null) return; Hogar h = g.casas.computeIfAbsent(m.clave(), k -> nuevo(k)); VAN.add(new Faena(l, g, m, h, m.plano().vieja() ? Faena.Que.VIEJA : Faena.Que.NUEVA, "", null)); g.setDirty();
        if (VAN.size() < A_LA_VEZ) cola(l, ps);
    }
    private static Hogar nuevo(long k) { Casita c = DE.get(k); return new Hogar(k, c.aldea(), c.plantilla().toString(), c.tipo(), c.min()); }
    static boolean va(Casita c) { for (Faena f : VAN) if (f.c == c) return true; return false; } static void empieza(Faena f) { VAN.add(f); } static int van() { return VAN.size(); }
    static boolean cargada(ServerLevel l, Casita c) { BoundingBox b = c.bb(); return com.codecinis.mas.Cargado.esta(l, b.minX() - 1, b.minZ() - 1, b.maxX() + 1, b.maxZ() + 1); }
    static boolean cerca(ServerLevel l, Casita c, double r) { AABB b = AABB.of(c.bb()).inflate(r); for (ServerPlayer p : l.players()) if (b.contains(p.position())) return true; return false; }
    /** Hay alguien en cama ahi dentro. */ static boolean duermen(ServerLevel l, Casita c) { return !l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, AABB.of(c.bb()), net.minecraft.world.entity.LivingEntity::isSleeping).isEmpty(); }
    static Casita casita(long k) { return DE.get(k); } static Collection<Casita> casitas() { return DE.values(); }

    // ------------------------------------------------------------------ ayudas

    static String bloque(String n) { int i = n.indexOf('|'); return i < 0 ? n : n.substring(0, i); } static String extra(String n) { int i = n.indexOf('|'); return i < 0 ? null : n.substring(i + 1); }
    private static final Map<String, String> TRABAJA = Map.ofEntries(Map.entry("alcaldia", "alcalde"), Map.entry("agua", "aguador"), Map.entry("comida", "cocina"), Map.entry("taller", "taller"), Map.entry("taberna", "taberna"), Map.entry("copias", "escribe"), Map.entry("guardia", "guardia"), Map.entry("curar", "cura"), Map.entry("bodega", "siembra"), Map.entry("estar", "musica"));
    /** Quien trabaja en ese edificio, si esta cerca. */
    static Persona deRol(ServerLevel l, Hogar h, String es) { String r = TRABAJA.get(es); if (r == null) return null; for (Villager v : l.getEntitiesOfClass(Villager.class, new AABB(h.o).inflate(80, 40, 80))) if (Pueblo.rol(v).equals(r)) { Persona p = Persona.de(v); if (!p.como().isEmpty()) return p; } return null; }
    /** Alguien que podria vivir ahi, mientras nadie estrena la cama. Siempre el mismo para la misma casa. */
    static Quien cualquiera(long clave, String tipo, int camas) {
        Random r = new Random(clave * 0x9E3779B97F4A7C15L); r.nextLong(); List<String> g = new ArrayList<>(), o = new ArrayList<>(), p = new ArrayList<>(), t = new ArrayList<>(Datos.libro.tipos.keySet()); for (String k : Datos.libro.grupos.keySet()) { if (k.startsWith("rasgo_")) g.add(k.substring(6)); if (k.startsWith("oficio_") && !k.endsWith("chico") && !k.endsWith("nino")) o.add(k.substring(7)); } Collections.shuffle(g, r); for (Conjunto c : Datos.libro.grupo("cuenta")) p.addAll(c.pasados()); /* lo que tiene que ver con un jugador solo pasa de verdad */ p.removeIf(k -> k.endsWith("_jugador")); Collections.sort(p); String x = p.get(r.nextInt(p.size())); if (x.equals("vino_de")) { t.remove(tipo); x += ":" + t.get(r.nextInt(t.size())); }
        int ad = camas > 1 && r.nextInt(3) > 0 ? 2 : 1, ni = camas > ad && r.nextBoolean() ? camas - ad : 0; return new Quien(o.get(r.nextInt(o.size())), List.of(g.get(0), g.get(1)), ad, ni, 0, List.of(x), 0, r.nextLong(), List.of());
    }
    /** Un bloque de los que se usan aqui para esa cosa. */
    static String uno(Tipo t, String v, long s) { if (v.startsWith("$")) { List<String> l = t.cosa(v.substring(1)); if (l.isEmpty()) return ""; v = l.get((int) Math.floorMod(s, l.size())); } v = v.replace("{m}", t.maderas.get((int) Math.floorMod(s >> 3, t.maderas.size()))).replace("{c}", t.colores.get(0).split(" ")[0]); int i = v.indexOf('|'); if (i >= 0) v = v.substring(0, i); return v.startsWith("$") || !Datos.existe(Bloque.corto(v)) ? "" : v; }
    static void cae(String b, Plan p, BlockPos en) { String de = "?"; for (Plan.Puesto x : p.puestos) if (x.x() == en.getX() && x.y() == en.getY() && x.z() == en.getZ()) de = p.conjuntos.get(x.de()); CAIDAS.merge(de + " " + bloque(b), 1, Integer::sum); }

    /** Lo que un jugador pone o saca ahi dentro pasa a ser suyo. */
    private static void suyo(LevelAccessor w, BlockPos b) { if (w != mundo || mundo == null) return; for (Casita c : DE.values()) if (c.bb().isInside(b)) { Guarda g = Guarda.de(mundo); Hogar h = g.casas.get(c.clave()); if (h == null) return; BlockPos d = b.subtract(h.o); if (h.suelta(Hogar.junta(d.getX(), d.getY(), d.getZ()))) g.setDirty(); return; } }
    @SubscribeEvent public static void alPoner(BlockEvent.EntityPlaceEvent e) { if (e.getEntity() instanceof ServerPlayer) suyo(e.getLevel(), e.getPos()); }
    @SubscribeEvent public static void alSacar(BlockEvent.BreakEvent e) { suyo(e.getLevel(), e.getPos()); }

    // ------------------------------------------------------------------ para probar

    /** Anota una casa hecha a mano, como si obra la hubiera construido. {@code cuartos}: x1, y1, z1, x2, y2, z2 desde la esquina. */
    public static void muestra(BlockPos min, int ancho, int alto, int fondo, String tipo, String es, List<int[]> cuartos, List<String> usos, int camas, long aldea) { Datos.Plano d = new Datos.Plano(es, tipo, false, camas, null, cuartos, usos); int[] t = {999, 999, 999, -999, -999, -999}; for (int[] v : cuartos) for (int i = 0; i < 3; i++) { t[i] = Math.min(t[i], v[i]); t[i + 3] = Math.max(t[i + 3], v[i + 3]); } Casita c = new Casita(new ResourceLocation(CodeCinis.ID, "muestra"), d, min, Rotation.NONE, min, new BoundingBox(min.getX(), min.getY(), min.getZ(), min.getX() + ancho - 1, min.getY() + alto - 1, min.getZ() + fondo - 1), cuartos, t, aldea, tipo, false); ALDEAS.computeIfAbsent(aldea, k -> new ArrayList<>()).add(c); DE.put(c.clave(), c); }
    public static String costo() { StringBuilder b = new StringBuilder("peor por paso (us)"); for (int i = 0; i < 6; i++) b.append(' ').append(Faena.PEOR[i] / 1000).append('/').append(Faena.PASADOS[i]); b.append("; caros"); Faena.CARO.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue()[0], x.getValue()[0])).limit(12).forEach(x -> b.append(' ').append(x.getKey()).append(' ').append(x.getValue()[0] / 1000 / x.getValue()[1]).append('x').append(x.getValue()[1]).append('/').append(x.getValue()[2] / 1000)); return b.toString(); } public static void borraCosto() { Faena.mide = true; Faena.CARO.clear(); Arrays.fill(Faena.PEOR, 0); Arrays.fill(Faena.PASADOS, 0); CUENTA[3] = CUENTA[4] = CUENTA[5] = 0; }
    /** Cuantas casas quedan por hacer cerca de alguien, contando las que van. */
    public static int faltan() { if (mundo == null) return -1; Guarda g = Guarda.de(mundo); int n = VAN.size(); for (List<Casita> cs : ALDEAS.values()) for (Casita c : cs) { Hogar h = g.casas.get(c.clave()); if ((h == null || h.estado == Hogar.NADA) && !va(c) && cargada(mundo, c) && cerca(mundo, c, LEJOS)) n++; } return n; }
    /** Que quedo en una casa, en una linea. */
    public static String que(BlockPos min) { Hogar h = mundo == null ? null : Guarda.de(mundo).casas.get(min.asLong()); return h == null ? "nada" : h.pieza + " " + h.tipo + " estado " + h.estado + (h.deMuestra ? " (nadie aun)" : "") + " " + h.rol + " cuenta " + h.cuenta + " bloques " + h.donde.length + " espera " + h.espera + " " + h.vistos; }
    /** Las amuebla todas sin que haya nadie: para un servidor de prueba. */ public static int hazlas(ServerLevel l) { mundo = l; Guarda g = Guarda.de(l); int n = 0; for (Casita c : List.copyOf(DE.values())) { Hogar h = g.casas.computeIfAbsent(c.clave(), Hogares::nuevo); if (h.estado != Hogar.NADA || va(c) || !cargada(l, c)) continue; VAN.add(new Faena(l, g, c, h, c.plano().vieja() ? Faena.Que.VIEJA : Faena.Que.NUEVA, "", null)); n++; } return n; }
    /** Anota las aldeas que tocan esos pedazos, sin que haya nadie. */ public static int anota(ServerLevel l, BlockPos b, int r) { mundo = l; for (int x = -r; x <= r; x += 2) for (int z = -r; z <= r; z += 2) mira(l, (b.getX() >> 4) + x, (b.getZ() >> 4) + z); return DE.size(); }
    /** Para probar una casa suelta: la anota como si fuera de una aldea. */ public static void suelta(ServerLevel l, net.minecraft.resources.ResourceLocation id, BlockPos b, Rotation g) { mundo = l; var t = l.getStructureManager().getOrCreate(id); BoundingBox bb = t.getBoundingBox(new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(g), b); Datos.Plano d = Datos.planos.get(id.toString()); BlockPos min = new BlockPos(bb.minX(), bb.minY(), bb.minZ()); List<int[]> cs = new ArrayList<>(); int[] c = {999, 999, 999, -999, -999, -999}; for (int[] v : d.cajas()) { BlockPos x = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(v[0], v[1], v[2]), net.minecraft.world.level.block.Mirror.NONE, g, BlockPos.ZERO).offset(b).subtract(min), y = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(v[3], v[4], v[5]), net.minecraft.world.level.block.Mirror.NONE, g, BlockPos.ZERO).offset(b).subtract(min); int[] n = {Math.min(x.getX(), y.getX()), Math.min(x.getY(), y.getY()), Math.min(x.getZ(), y.getZ()), Math.max(x.getX(), y.getX()), Math.max(x.getY(), y.getY()), Math.max(x.getZ(), y.getZ())}; cs.add(n); for (int i = 0; i < 3; i++) { c[i] = Math.min(c[i], n[i]); c[i + 3] = Math.max(c[i + 3], n[i + 3]); } } Casita k = new Casita(id, d, b, g, min, bb, cs, cs.isEmpty() ? new int[] {1, 1, 1, bb.getXSpan() - 2, bb.getYSpan() - 2, bb.getZSpan() - 2} : c, min.asLong(), d.aldea(), cs.isEmpty()); ALDEAS.computeIfAbsent(min.asLong(), q -> new ArrayList<>()).add(k); DE.put(k.clave(), k); }
    /** Para probar: como si no hubiera estado. */ public static void olvidala(BlockPos min) { DE.remove(min.asLong()); ALDEAS.remove(min.asLong()); if (mundo != null) Guarda.de(mundo).casas.remove(min.asLong()); }
    /** Para probar: la deja como antes de ensancharla, y mira o hace el arreglo. */ public static int angosta(ServerLevel l, BlockPos min) { return Ensancha.deshace(l, DE.get(min.asLong())); } public static boolean faltaAncho(ServerLevel l, BlockPos min) { return Ensancha.falta(l, DE.get(min.asLong())); } public static int ensancha(ServerLevel l, BlockPos min) { return Ensancha.hace(l, DE.get(min.asLong())); } public static Set<String> conEnsanche() { return Ensancha.todas(); }
    public static BoundingBox caja(BlockPos min) { Casita c = DE.get(min.asLong()); return c == null ? null : c.bb(); } public static String de(BlockPos min) { Casita c = DE.get(min.asLong()); return c == null ? "" : c.plantilla() + "\t" + c.tipo() + "\t" + c.plano().es() + "\t" + c.busca(); }
    /** Sus cuartos, en el mundo. */ public static List<int[]> cuartos(BlockPos min) { Casita c = DE.get(min.asLong()); List<int[]> l = new ArrayList<>(); if (c != null) for (int[] v : c.cajas()) l.add(new int[]{min.getX() + v[0], min.getY() + v[1], min.getZ() + v[2], min.getX() + v[3], min.getY() + v[4], min.getZ() + v[5]}); return l; }
    public static List<BlockPos> todas() { return new ArrayList<>(DE.values().stream().map(Casita::min).toList()); }
    /** Le pasa algo a quien vive ahi, sin esperar a que nadie mire. */ public static void pasa(ServerLevel l, BlockPos min, String que) { Guarda g = Guarda.de(l); Hogar h = g.casas.get(min.asLong()); Casita c = DE.get(min.asLong()); if (h == null || c == null) return; if (que.equals("casa")) { empieza(new Faena(l, g, c, h, Faena.Que.OTRA_VEZ, "", null)); return; } String[] q = que.split(":"); for (Libro.Cambio x : Datos.libro.cambios) if (x.que().equals(q[0]) && (x.si().isEmpty() || q.length > 1 && x.si().equals(q[1]))) empieza(new Faena(l, g, c, h, Faena.Que.SUMA, x.grupo(), x.hace())); }
}
