package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/**
 * Lo que hay de verdad en una aldea: agua, cultivos, camas, fuego, puertas, y para que sirve cada construccion. Se recorre de a pedazos,
 * con un tope de tiempo por tick, al llegar y una vez por dia. De aqui salen los lugares a donde va la gente y el estado de la aldea.
 */
final class Sitios {
    /** Lo que obra dice de cada plantilla. */ record Plano(String es, BlockPos punto, int camas) { } record Pieza(String plantilla, String es, BlockPos punto, BoundingBox caja) { }
    private static Map<String, Plano> planos; private static final Map<BlockState, Byte> CLASE = new IdentityHashMap<>();
    static final int AGUA = 1, CALDERO = 2, CULTIVO = 3, HONGO = 4, FRUTO = 5, CAMA = 6, FUEGO = 7, PUERTA = 8, COFRE = 9, TALLER = 10, LIBRO = 11, ASIENTO = 12, CAMPANA = 13, HENO = 14, VELA = 15, REMEDIO = 16, SONIDO = 17, FLOR = 18, TIERRA = 19, HOGUERA = 20;
    private static final int LADO = 64, TOPE = 96; private static final long GASTA = 220_000;

    /** Por clase de bloque, donde estan. */ final Map<Integer, List<BlockPos>> hay = new HashMap<>(); final List<Pieza> piezas = new ArrayList<>(); private final Set<Long> malos = new HashSet<>(); private final Set<Long> celdas = new HashSet<>();
    /** Se vio entera: si faltaban trozos por cargar, lo que no se vio no es que falte. */ boolean entera; private int sinCargar, veces; private long otraVez; boolean lista; int maduros, verdes, agua; private List<long[]> faltan; private int va; private Map<Integer, List<BlockPos>> nuevo; private int nMaduros, nVerdes; private final Map<String, List<BlockPos>> usos = new HashMap<>(); private long malosDesde;
    static void olvida() { planos = null; }

    private static byte clase(BlockState s) { Byte b = CLASE.get(s); if (b == null) { b = mira(s); CLASE.put(s, b); } return b; }
    private static byte mira(BlockState s) {
        Block b = s.getBlock(); if (s.isAir()) return 0; if (b == Blocks.WATER) return (byte) (s.getFluidState().isSource() ? AGUA : 0); if (b == Blocks.WATER_CAULDRON) return CALDERO; if (b instanceof CropBlock || b == Blocks.NETHER_WART) return CULTIVO; if (b instanceof MushroomBlock) return HONGO; if (b instanceof CocoaBlock || b == Blocks.MELON || b == Blocks.PUMPKIN || b instanceof SweetBerryBushBlock || b instanceof BeehiveBlock || b == Blocks.CAVE_VINES || b == Blocks.CAVE_VINES_PLANT) return FRUTO;
        if (b instanceof BedBlock) return (byte) (s.getValue(BedBlock.PART) == BedPart.HEAD ? CAMA : 0); if (b instanceof CampfireBlock) return HOGUERA; if (b instanceof AbstractFurnaceBlock) return FUEGO; if (b instanceof DoorBlock) return (byte) (s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && s.is(BlockTags.WOODEN_DOORS) ? PUERTA : 0); if (b instanceof BarrelBlock || b instanceof ChestBlock) return COFRE;
        if (b == Blocks.SMITHING_TABLE || b instanceof AnvilBlock || b == Blocks.STONECUTTER || b == Blocks.LOOM || b == Blocks.FLETCHING_TABLE || b == Blocks.GRINDSTONE || b == Blocks.CARTOGRAPHY_TABLE || b == Blocks.CRAFTING_TABLE) return TALLER; if (b == Blocks.LECTERN || b == Blocks.BOOKSHELF || b == Blocks.CHISELED_BOOKSHELF) return LIBRO; if (b instanceof BrewingStandBlock || b == Blocks.CAULDRON) return REMEDIO; if (b instanceof BellBlock) return CAMPANA; if (b == Blocks.HAY_BLOCK) return HENO; if (b instanceof CandleBlock) return VELA; if (b instanceof NoteBlock || b instanceof JukeboxBlock) return SONIDO; if (b instanceof FarmBlock) return TIERRA;
        if (b instanceof StairBlock) return (byte) (s.getValue(StairBlock.HALF) == Half.BOTTOM ? ASIENTO : 0); return (byte) (s.is(BlockTags.FLOWERS) ? FLOR : 0);
    }

    /** Un poco por tick. Verdadero cuando termino de mirar todo. */
    boolean mide(ServerLevel l, Pueblo p) {
        if (l.getGameTime() < otraVez && otraVez - l.getGameTime() < 200) return false; if (faltan == null) { sinCargar = 0; faltan = new ArrayList<>(); BlockPos o = p.campana; int cx = o.getX() >> 4, cz = o.getZ() >> 4; for (int r = 0; r <= LADO / 16; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (Math.max(Math.abs(x), Math.abs(z)) == r && x * x + z * z <= 20) for (int y = (o.getY() - 28) >> 4; y <= (o.getY() + 30) >> 4; y++) faltan.add(new long[] {cx + x, y, cz + z}); va = 0; nuevo = new HashMap<>(); celdas.clear(); nMaduros = nVerdes = 0; if (piezas.isEmpty()) piezas(l, p); }
        long hasta = System.nanoTime() + GASTA; while (va < faltan.size() && System.nanoTime() < hasta) { long[] q = faltan.get(va++); LevelChunk k = l.getChunkSource().getChunkNow((int) q[0], (int) q[2]); if (k == null) { sinCargar++; continue; } int i = k.getSectionIndexFromSectionY((int) q[1]); if (i < 0 || i >= k.getSectionsCount()) continue; LevelChunkSection s = k.getSection(i); if (s.hasOnlyAir() || !s.maybeHas(e -> clase(e) != 0)) continue; seccion(s, (int) q[0] << 4, (int) q[1] << 4, (int) q[2] << 4, p.campana.getY()); }
        if (va < faltan.size()) return false; entera = sinCargar * 8 <= faltan.size(); faltan = null; if (!entera) { otraVez = l.getGameTime() + 100; if (lista && ++veces < 60 || ++veces < 6) return false; if (lista) { veces = 0; return true; } } veces = 0; hay.clear(); hay.putAll(nuevo); nuevo = null; maduros = nMaduros; verdes = nVerdes; agua = celdas.size(); usos.clear(); lista = true; if (l.getGameTime() - malosDesde > 24000) { malos.clear(); malosDesde = l.getGameTime(); } return true;
    }
    private void seccion(LevelChunkSection s, int X, int Y, int Z, int medio) {
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            BlockState e = s.getBlockState(x, y, z); int c = clase(e); if (c == 0) continue; if (c == AGUA) { if (y < 15 && !s.getBlockState(x, y + 1, z).isAir()) continue; if (!celdas.add(BlockPos.asLong(X + x >> 2, Y + y >> 1, Z + z >> 2))) continue; }
            if (c == CULTIVO || c == HONGO || c == FRUTO) { if (e.getBlock() instanceof CropBlock q ? q.isMaxAge(e) : c != CULTIVO) nMaduros++; else nVerdes++; } List<BlockPos> l = nuevo.computeIfAbsent(c, k -> new ArrayList<>()); BlockPos b = new BlockPos(X + x, Y + y, Z + z); if (l.size() < TOPE) l.add(b); else if ((b.hashCode() & 7) == 0) l.set((b.hashCode() >>> 3) % TOPE, b);
        }
    }

    // ------------------------------------------------------------------ para que es cada construccion

    private static Map<String, Plano> planos(ServerLevel l) {
        if (planos != null) return planos; planos = new HashMap<>(); var r = l.getServer().getResourceManager().getResource(new ResourceLocation("codecinis", "aldeas/piezas.json"));
        if (r.isPresent()) try (Reader e = new InputStreamReader(r.get().open(), StandardCharsets.UTF_8)) { for (var x : JsonParser.parseReader(e).getAsJsonObject().entrySet()) { if (!x.getValue().isJsonObject()) continue; JsonObject o = x.getValue().getAsJsonObject(); JsonArray p = o.has("punto") ? o.getAsJsonArray("punto") : null; planos.put(x.getKey(), new Plano(o.has("es") ? o.get("es").getAsString() : "", p == null || p.size() < 3 ? null : new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()), o.has("camas") ? o.get("camas").getAsInt() : 0)); } } catch (IOException | RuntimeException x) { LogUtils.getLogger().error("piezas.json no se pudo leer", x); } return planos;
    }
    private void piezas(ServerLevel l, Pueblo p) {
        Map<String, Plano> m = planos(l); for (Structure e : l.structureManager().getAllStructuresAt(p.campana).keySet()) { StructureStart s = l.structureManager().getStructureAt(p.campana, e); if (s == null || !s.isValid()) continue; for (StructurePiece q : s.getPieces()) if (q instanceof PoolElementStructurePiece z) { String t = z.getElement().toString(); int i = t.indexOf("Left["); if (i < 0) continue; t = t.substring(i + 5, t.indexOf(']', i)); Plano d = m.get(t); String es = d != null && !d.es.isEmpty() ? d.es : deNombre(t); if (es.isEmpty()) continue; BlockPos b = d == null || d.punto == null ? null : StructureTemplate.transform(d.punto, Mirror.NONE, z.getRotation(), BlockPos.ZERO).offset(z.getPosition()); piezas.add(new Pieza(t, es, b, z.getBoundingBox())); } if (!piezas.isEmpty()) return; }
    }
    /** Sin plano, por como se llama: las nuestras de antes y las de Minecraft. */
    private static String deNombre(String t) { String n = t.substring(t.lastIndexOf('/') + 1); for (String[] s : new String[][] {{"taberna", "taberna"}, {"taller", "taller"}, {"copias", "copias"}, {"library", "copias"}, {"mirador", "guardia"}, {"lavadero", "agua"}, {"pozo", "agua"}, {"escuela", "estar"}, {"small_house", "casa"}, {"medium_house", "casa"}, {"big_house", "casa"}, {"chica", "casa"}, {"grande", "casa"}, {"alta", "casa"}, {"cerrada", "casa"}, {"smith", "taller"}, {"mason", "taller"}, {"fletcher", "taller"}, {"tannery", "taller"}, {"butcher", "comida"}, {"farm", "huerto"}, {"animal_pen", "corral"}, {"stable", "corral"}, {"shepherd", "corral"}, {"temple", "curar"}, {"fisher", "comida"}, {"cartographer", "bodega"}, {"meeting", "plaza"}, {"fountain", "plaza"}}) if (n.contains(s[0])) return s[1]; return ""; }
    /** La construccion donde cae ese lugar, si es de las nuestras o de Minecraft. */ Pieza pieza(BlockPos b) { for (Pieza q : piezas) if (q.caja.isInside(b)) return q; return null; }
    boolean deLaAldea(BlockPos b) { return pieza(b) != null; }

    // ------------------------------------------------------------------ a donde ir

    private static final Map<String, int[]> SIRVE = Map.ofEntries(Map.entry("agua", new int[] {AGUA, CALDERO}), Map.entry("comida", new int[] {HOGUERA, FUEGO}), Map.entry("taller", new int[] {TALLER}), Map.entry("taberna", new int[] {SONIDO, HOGUERA, COFRE}), Map.entry("copias", new int[] {LIBRO}), Map.entry("bodega", new int[] {COFRE}), Map.entry("huerto", new int[] {CULTIVO, FRUTO, HONGO, TIERRA}), Map.entry("corral", new int[] {HENO}), Map.entry("curar", new int[] {REMEDIO, FLOR, HONGO}), Map.entry("estar", new int[] {FLOR, ASIENTO, AGUA}), Map.entry("plaza", new int[] {CAMPANA}), Map.entry("alcaldia", new int[] {CAMPANA}), Map.entry("casa", new int[] {CAMA}));
    void malo(BlockPos b) { malos.add(b.asLong()); }
    /** Los lugares para eso: primero lo que obra dijo, despues lo que se encontro mirando los bloques. Siempre hay alguno: en el peor caso, la plaza. */
    List<BlockPos> de(ServerLevel l, Pueblo p, String uso) {
        List<BlockPos> r = usos.get(uso); if (r != null) return r; r = new ArrayList<>(); for (Pieza q : piezas) if (q.es.equals(uso)) { if (q.punto != null && com.codecinis.mas.Cargado.esta(l, q.punto)) { BlockPos b = pisa(l, q.punto); if (b != null) { r.add(b); continue; } } int[] c = SIRVE.get(uso); if (c != null) busca: for (int k : c) for (BlockPos b : hay.getOrDefault(k, List.of())) if (q.caja.isInside(b)) { BlockPos a = lado(l, b); if (a != null) { r.add(a); break busca; } } }
        if (r.isEmpty()) { int[] c = SIRVE.get(uso); if (c != null) for (int k : c) { List<BlockPos> x = new ArrayList<>(hay.getOrDefault(k, List.of())); x.sort(Comparator.comparingDouble(b -> b.distSqr(p.campana))); for (BlockPos b : x) { if (r.size() >= 12) break; if (!com.codecinis.mas.Cargado.esta(l, b)) continue; BlockPos a = lado(l, b); if (a != null && r.stream().noneMatch(y -> y.distSqr(a) < 4)) r.add(a); } if (r.size() >= 2) break; } }
        if (uso.equals("guardia") || uso.equals("estar") && r.size() < 2) for (int i = 0; i < 10; i++) { double x = i * Math.PI / 5; for (int d = uso.equals("guardia") ? 34 : 14; d >= 10; d -= 8) { BlockPos b = afuera(l, p, p.campana.getX() + (int) (Math.cos(x) * d), p.campana.getZ() + (int) (Math.sin(x) * d)); if (b != null) { r.add(b); break; } } }
        if (r.isEmpty()) { BlockPos b = lado(l, p.campana); if (b == null) b = pisa(l, p.campana); r.add(b == null ? p.campana : b); } usos.put(uso, r); return r;
    }
    /** Uno de esos lugares, siempre el mismo para el mismo numero, saltando a los que nadie pudo llegar. */
    BlockPos uno(ServerLevel l, Pueblo p, String uso, int cual) { List<BlockPos> r = de(l, p, uso); for (int i = 0; i < r.size(); i++) { BlockPos b = r.get(Math.floorMod(cual + i, r.size())); if (!malos.contains(b.asLong())) return b; } return r.get(Math.floorMod(cual, r.size())); }
    /** El que queda mas a mano de ahi. {@code vuelta}: cero el mas cercano, uno el que sigue; asi no van siempre al mismo. */
    BlockPos cerca(ServerLevel l, Pueblo p, String uso, BlockPos de, int vuelta) { List<BlockPos> r = new ArrayList<>(de(l, p, uso)); r.removeIf(b -> malos.contains(b.asLong())); if (r.isEmpty()) return uno(l, p, uso, vuelta); r.sort(Comparator.comparingDouble(b -> b.distSqr(de))); return r.get(Math.floorMod(vuelta, Math.min(3, r.size()))); }
    /** Donde pisar bajo el cielo; bajo tierra, cerca de la altura de la campana. */
    static BlockPos afuera(ServerLevel l, Pueblo p, int x, int z) { if (!com.codecinis.mas.Cargado.pedazo(l, x >> 4, z >> 4)) return null; if (p.t().hondo()) return pisa(l, new BlockPos(x, p.campana.getY(), z)); int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); if (Math.abs(y - p.campana.getY()) > 18) return null; return pisa(l, new BlockPos(x, y, z)); }
    static boolean libre(ServerLevel l, BlockPos q) { return l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getFluidState(q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty(); }
    static boolean piso(ServerLevel l, BlockPos q) { BlockPos b = q.below(); BlockState s = l.getBlockState(b); return s.isFaceSturdy(l, b, Direction.UP) || s.getBlock() instanceof DirtPathBlock || s.getBlock() instanceof FarmBlock || s.getBlock() instanceof SlabBlock; }
    static BlockPos pisa(ServerLevel l, BlockPos b) { for (int y : new int[] {0, 1, -1, 2, -2, 3, -3}) { BlockPos q = b.above(y); if (com.codecinis.mas.Cargado.esta(l, q) && libre(l, q) && piso(l, q)) return q; } return null; }
    /** Un lugar donde pararse al lado. */ static BlockPos lado(ServerLevel l, BlockPos b) { for (int y = 0; y != 3; y = y == 0 ? 1 : y == 1 ? -1 : 3) for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos q = b.relative(d).above(y); if (libre(l, q) && piso(l, q)) return q; } return null; }
    /** Al lado o casi: junto a una cama en un rincon con muebles alrededor. */ static BlockPos junto(ServerLevel l, BlockPos b) { BlockPos q = lado(l, b); if (q != null) return q; double d = 99; for (BlockPos x : BlockPos.betweenClosed(b.offset(-3, -1, -3), b.offset(3, 1, 3))) { double k = x.distSqr(b); if (k < d && k > 0 && libre(l, x) && piso(l, x)) { d = k; q = x.immutable(); } } return q; }
    /** Una escalera donde sentarse, cerca de ahi y con suelo delante. */
    BlockPos asiento(ServerLevel l, BlockPos b, Predicate<BlockPos> ocupado) { BlockPos m = null; double d = 49; for (BlockPos q : hay.getOrDefault(ASIENTO, List.of())) { double k = q.distSqr(b); if (k >= d || Math.abs(q.getY() - b.getY()) > 2 || ocupado.test(q)) continue; BlockState s = l.getBlockState(q); if (!(s.getBlock() instanceof StairBlock) || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()) continue; BlockPos f = q.relative(s.getValue(StairBlock.FACING).getOpposite()); if (libre(l, f) && piso(l, f)) { d = k; m = q; } } return m; }

    // ------------------------------------------------------------------ como esta

    /** Lo medido, de 0 a 100, para agua, comida, abrigo y seguridad. El animo sale de la gente. */
    void cuenta(ServerLevel l, Pueblo p) {
        int g = Math.max(4, p.c.gente.size()); int[] m = p.c.meta; int calderos = hay.getOrDefault(CALDERO, List.of()).size(), camas = hay.getOrDefault(CAMA, List.of()).size(), fuegos = hay.getOrDefault(FUEGO, List.of()).size() + hay.getOrDefault(HOGUERA, List.of()).size(); AABB caja = new AABB(p.campana).inflate(56, 28, 56); int ganado = 0; for (Animal a : l.getEntitiesOfClass(Animal.class, caja)) if (!(a instanceof Wolf) && !(a instanceof Cat)) ganado++;
        m[0] = sube(18, (agua + calderos * 2) / (g / 3.5)); m[1] = sube(14, (maduros + verdes * .4 + ganado * 4 + (p.t().delAgua() ? Math.min(agua, 12) * 3 : 0)) / (g * 5.5)); m[2] = Math.min(92, sube(14, camas / (double) g) * 8 / 10 + Math.min(18, fuegos * 5));
        int luz = 0, puntos = 0; var r = l.random; List<BlockPos> sit = new ArrayList<>(); for (var x : hay.values()) for (int i = 0; i < Math.min(3, x.size()); i++) sit.add(x.get(r.nextInt(x.size()))); for (int i = 0; i < 56; i++) { BlockPos b = p.t().hondo() ? sit.isEmpty() ? p.campana : sit.get(r.nextInt(sit.size())).offset(r.nextInt(9) - 4, 1, r.nextInt(9) - 4) : afuera(l, p, p.campana.getX() + r.nextInt(61) - 30, p.campana.getZ() + r.nextInt(61) - 30); if (b == null || !com.codecinis.mas.Cargado.esta(l, b)) continue; puntos++; if (l.getBrightness(LightLayer.BLOCK, b) >= 4) luz++; }
        int golem = Math.min(2, l.getEntitiesOfClass(IronGolem.class, caja).size()), malos = l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, caja, q -> q instanceof Enemy && q.isAlive()).size(); m[3] = Math.max(8, Math.min(92, 22 + (puntos == 0 ? 20 : 46 * luz / puntos) + golem * 9 + p.c.conRol(Rol.GUARDIA).size() * 6 - Math.min(24, malos * 4)));
    }
    private static int sube(int desde, double k) { return (int) Math.round(desde + (92 - desde) * Math.min(1, k)); }
}
