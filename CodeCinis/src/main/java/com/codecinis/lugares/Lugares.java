package com.codecinis.lugares;

import com.codecinis.core.lugares.Zona;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.mas.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.*;

/**
 * Los lugares que recuerdan. Escucha lo que ya pasa en el juego, picar, plantar, volver, y lo anota en el cuadrado donde ocurrio. Al
 * llegar saca la cuenta de los dias que pasaron, y mientras alguien mira hace brotar de a poco lo que corresponde. Nunca quita nada:
 * solo pone en el aire, lejos de lo que alguien construyo.
 */
public final class Lugares extends SavedData {
    private static final String ARCHIVO = "codecinis_lugares", QUE = "lugares"; static final int CABEN = 64, OYE_A = 100;
    final Map<String, Zona> zonas = new LinkedHashMap<>();
    /** La caja de lo que alguien puso en cada zona, desde que esto existe: ahi no crece nada. */ private final Map<String, int[]> cajas = new HashMap<>(); private final Map<String, ListTag> pendientes = new HashMap<>(); boolean crecen = true;
    private static final Map<UUID, String> EN = new HashMap<>(); private static final Map<UUID, Long> OYO = new HashMap<>();

    // ------------------------------------------------------------------ guardar

    public static Lugares de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Lugares::lee, Lugares::new, ARCHIVO); }
    private static Lugares lee(CompoundTag t) {
        Lugares u = new Lugares(); u.crecen = !t.contains("crecen") || t.getBoolean("crecen"); u.crudo = t.getInt("crudo"); u.corre = t.getInt("corre"); for (Tag x : t.getList("z", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; u.zonas.put(q.getString("k"), Zona.lee(q.getIntArray("v"))); if (q.contains("o")) u.pendientes.put(q.getString("k"), q.getList("o", Tag.TAG_COMPOUND)); } CompoundTag c = t.getCompound("cajas"); for (String k : c.getAllKeys()) if (c.getIntArray(k).length == 6) u.cajas.put(k, c.getIntArray(k)); return u;
    }
    @Override public CompoundTag save(CompoundTag t) { ListTag l = new ListTag(); zonas.forEach((k, z) -> { CompoundTag q = new CompoundTag(); q.putString("k", k); q.putIntArray("v", z.guarda()); ListTag o = Obras.creciendo(k) ? Obras.falta(k) : pendientes.getOrDefault(k, new ListTag()); if (!o.isEmpty()) q.put("o", o); l.add(q); }); t.put("z", l); CompoundTag c = new CompoundTag(); cajas.forEach(c::putIntArray); t.put("cajas", c); t.putBoolean("crecen", crecen); t.putInt("crudo", crudo); t.putInt("corre", corre); return t; }

    static String mundo(Level l) { return l.dimension().location().toString(); }
    public static String clave(Level l, BlockPos b) { return mundo(l) + "|" + Math.floorDiv(b.getX(), Zona.LADO) + "|" + Math.floorDiv(b.getZ(), Zona.LADO); }
    /** El dia de los lugares. En los mundos de prueba pasa cada dos minutos, para poder verlo. */
    public static int dia(MinecraftServer s) {
        int r = (int) (DesdeCero.regala(s) ? s.overworld().getGameTime() / 2400 : com.codecinis.memoria.Memoria.dia(s)); Lugares u = de(s);
        // Si alguien devuelve la hora con una orden, los dias de los lugares siguen de largo.
        if (r != u.crudo) { if (r < u.crudo) u.corre += u.crudo - r; u.crudo = r; u.setDirty(); } return r + u.corre;
    }
    private int crudo, corre;
    /** Solo cambia el terreno donde nadie mas manda: ni en Twilight Forest ni en Aether. */ static boolean propio(Level l) { return l.dimension() == Level.OVERWORLD || l.dimension() == Level.NETHER; }
    @org.jetbrains.annotations.Nullable public Zona mira(String k) { return zonas.get(k); }
    public Zona zona(String k) {
        Zona z = zonas.get(k); if (z != null) return z; if (zonas.size() >= CABEN) { String sale = null; int peor = Integer.MAX_VALUE; for (var e : zonas.entrySet()) { Zona q = e.getValue(); int v = q.visto + (q.importa() ? 1000 : 0) + (q.obra != 0 || q.ajena ? 100000 : 0); if (v < peor) { peor = v; sale = e.getKey(); } } zonas.remove(sale); pendientes.remove(sale); }
        zonas.put(k, z = new Zona()); setDirty(); return z;
    }
    /** Una caja entera que alguien levanto de una vez: cuenta como puesta. La usa {@link Crecer}. */ void anota(Level l, BlockPos a, BlockPos b) { for (BlockPos q : BlockPos.betweenClosed(a.getX(), a.getY(), a.getZ(), b.getX(), a.getY(), b.getZ())) { int[] c = cajas.computeIfAbsent(clave(l, q), k -> new int[] {q.getX(), a.getY(), q.getZ(), q.getX(), b.getY(), q.getZ()}); c[0] = Math.min(c[0], q.getX()); c[1] = Math.min(c[1], a.getY()); c[2] = Math.min(c[2], q.getZ()); c[3] = Math.max(c[3], q.getX()); c[4] = Math.max(c[4], b.getY()); c[5] = Math.max(c[5], q.getZ()); } setDirty(); }
    /** Como esta ese lugar, en palabras de los textos: nada, herida, sana, seca o sola. */ public static String etapa(ServerLevel l, BlockPos b) { Zona z = de(l.getServer()).mira(clave(l, b)); return z == null ? "nada" : Zona.ETAPA[z.etapa]; }
    public boolean puesto(Level l, BlockPos b) {
        // La caja puede ser de la zona vecina: se miran las cuatro esquinas de alrededor.
        for (int i = 0; i < 4; i++) { int[] c = cajas.get(clave(l, b.offset((i & 1) == 0 ? -3 : 3, 0, i < 2 ? -3 : 3))); if (c != null && b.getX() >= c[0] - 3 && b.getX() <= c[3] + 3 && b.getY() >= c[1] - 4 && b.getY() <= c[4] + 4 && b.getZ() >= c[2] - 3 && b.getZ() <= c[5] + 3) return true; }
        return false;
    }

    // ------------------------------------------------------------------ lo que se percibe

    private static boolean vale(net.minecraft.world.entity.player.Player p) { return p instanceof ServerPlayer && !(p instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator(); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPicar(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !vale(e.getPlayer())) return; BlockState s = e.getState(); int v = s.is(BlockTags.LOGS) ? 5 : Suelo.terreno(s) ? 1 : 0; if (v == 0) return; ServerPlayer p = (ServerPlayer) e.getPlayer(); Lugares u = de(p.server); BlockPos b = e.getPos(); Zona z = u.zona(clave(p.level(), b));
        if (z.saca(dia(p.server), b.getX(), b.getY(), b.getZ(), v) && z.sacados == 1) { dice(p, "marcado"); cuenta(p); } u.setDirty();
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || !vale(p)) return; BlockState s = e.getPlacedBlock(); BlockPos b = e.getPos(); Lugares u = de(p.server); boolean flor = s.is(BlockTags.SAPLINGS) || s.is(BlockTags.FLOWERS) || s.getBlock() instanceof BushBlock || s.is(BlockTags.CROPS);
        if (flor) { cuida(p, b, s.is(BlockTags.SAPLINGS) ? 2 : 1); return; } Zona z = u.mira(clave(p.level(), b)); if (Suelo.terreno(s) && z != null && z.etapa != Zona.NADA && z.medio && Math.abs(b.getX() - z.x) < 24 && Math.abs(b.getZ() - z.z) < 24 && p.getRandom().nextInt(6) == 0) cuida(p, b, 1);
        String k = clave(p.level(), b); int[] c = u.cajas.get(k); if (c == null) u.cajas.put(k, new int[] {b.getX(), b.getY(), b.getZ(), b.getX(), b.getY(), b.getZ()}); else { c[0] = Math.min(c[0], b.getX()); c[1] = Math.min(c[1], b.getY()); c[2] = Math.min(c[2], b.getZ()); c[3] = Math.max(c[3], b.getX()); c[4] = Math.max(c[4], b.getY()); c[5] = Math.max(c[5], b.getZ()); } u.setDirty();
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAbonar(BonemealEvent e) { if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p && vale(p)) cuida(p, e.getPos(), 1); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alCriar(BabyEntitySpawnEvent e) { if (!e.isCanceled() && e.getCausedByPlayer() instanceof ServerPlayer p && vale(p)) cuida(p, e.getParentA().blockPosition(), 3); }
    private static void cuida(ServerPlayer p, BlockPos b, int v) { Lugares u = de(p.server); Zona z = u.zona(clave(p.level(), b)); if (z.cuida(dia(p.server), b.getX(), b.getY(), b.getZ(), v)) { if (z.cansada(dia(p.server))) com.codecinis.maestro.Red.devuelve(p, clave(p.level(), b)); dice(p, z.etapa == Zona.NADA ? "cuidado" : "cuidado." + Zona.ETAPA[z.etapa]); cuenta(p); com.codecinis.magic.Pago.acto(p, com.codecinis.magic.Pago.CUIDADO); } u.setDirty(); }
    static void dice(ServerPlayer p, String c) { avisa(p, "codecinis.lugares." + c); }
    /** Una linea propia, mas arriba que la del juego: con el libro en la mano, abajo hay otras cosas. */ public static void avisa(ServerPlayer p, String clave) { CompoundTag t = new CompoundTag(); t.putString("que", "dice"); t.putString("c", clave); Hilo.a(p, QUE, t); }

    // ------------------------------------------------------------------ volver

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 3 || !vale(p) || !p.isAlive()) return; Lugares u = de(p.server); String k = clave(p.level(), p.blockPosition()); int d = dia(p.server); Zona z = u.zonas.get(k); String antes = EN.put(p.getUUID(), k);
        if (z == null || !z.importa()) { if (!k.equals(antes)) cuenta(p); return; } int era = z.etapa; boolean cambio = z.alDia(d); if (cambio) { u.setDirty(); if (z.etapa != Zona.NADA && (era != z.etapa || !k.equals(antes))) { dice(p, "vuelve." + Zona.ETAPA[z.etapa]); com.codecinis.memoria.Cruces.lugar(p, z, k, false); } } if (cambio || !k.equals(antes)) cuenta(p);
        if (z.etapa >= Zona.SANA && u.crecen && propio(p.level()) && Math.abs(p.getX() - z.x) < 56 && Math.abs(p.getZ() - z.z) < 56) u.vive(p, k, z);
    }
    /** Mientras lo miran: de a un brote, con suerte, hasta lo que cabe en ese grado. */
    private void vive(ServerPlayer p, String k, Zona z) {
        ServerLevel l = p.serverLevel(); RandomSource r = l.random; if (pendientes.containsKey(k) && !Obras.creciendo(k)) { ListTag t = pendientes.remove(k); Obras.levanta(k, l, Obras.lee(l, t), z.ajena); }
        for (int i = 0; i < 2; i++) if (z.brotes < 26 + 16 * z.grado && r.nextInt(3) != 0) { if (brote(l, z, r)) { z.brotes++; setDirty(); } else if (r.nextInt(12) == 0) z.brotes++; }
        if (!z.animal && z.etapa != Zona.SECA && r.nextInt(25) == 0) { z.animal = true; setDirty(); nace(l, p, z, MobCategory.CREATURE, z.etapa == Zona.SOLA ? 1 : 2); }
        if (z.etapa == Zona.SECA && l.isNight() && r.nextInt(45) == 0 && l.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40, 16, 40), q -> q instanceof Enemy).size() < 6 + z.grado) nace(l, p, z, MobCategory.MONSTER, 1);
        if (z.obra == Zona.SIN_OBRA && z.grado >= 2 && z.etapa != Zona.SECA && r.nextInt(8) == 0) {
            int[] prueba = z.etapa == Zona.SANA ? r.nextInt(3) == 0 ? new int[] {Zona.JARDIN, Zona.PASO, Zona.REFUGIO} : new int[] {Zona.PASO, Zona.JARDIN, Zona.REFUGIO} : new int[] {Zona.REFUGIO, Zona.PASO}; z.obra = Zona.SENAL;
            for (int q : prueba) { List<Obras.Pieza> o = Obras.busca(l, z, q, this); if (o.isEmpty()) continue; z.obra = q; Obras.levanta(k, l, o, z.ajena); dice(p, "obra." + q); com.codecinis.memoria.Cruces.lugar(p, z, k, true); break; } if (z.obra == Zona.SENAL) dice(p, "obra.4"); setDirty(); cuenta(p);
        }
    }
    /** Lo que se pone es una planta o tierra seca: nada que valga juntar. */
    private boolean brote(ServerLevel l, Zona z, RandomSource r) {
        int x = z.x + r.nextInt(14) - r.nextInt(14), k = z.z + r.nextInt(14) - r.nextInt(14), h; if (!com.codecinis.mas.Cargado.esta(l, new BlockPos(x, z.y, k))) return false; int cielo = Suelo.alto(l, x, k); if (z.y > cielo - 7) h = cielo; else { h = z.y + 5; while (h > z.y - 7 && (!l.getBlockState(new BlockPos(x, h, k)).isAir() || l.getBlockState(new BlockPos(x, h - 1, k)).isAir())) h--; h--; if (h <= z.y - 8) { /* Un hoyo hondo y abierto: abajo no hay piso ahi, asi que brota arriba, alrededor. */ if (cielo - z.y > 24 || !l.canSeeSky(new BlockPos(z.x, Suelo.alto(l, z.x, z.z) + 1, z.z)) || Suelo.alto(l, z.x, z.z) > z.y + 7) return false; h = cielo; } }
        BlockPos b = new BlockPos(x, h + 1, k), s = b.below(); BlockState piso = l.getBlockState(s); if (!l.getBlockState(b).isAir() || !Suelo.terreno(piso) || puesto(l, b) || !Suelo.deNadie(l, b, 4, 3)) return false; boolean tierra = piso.is(BlockTags.DIRT), oscuro = l.getRawBrightness(b, 0) < 9; BlockState q;
        if (z.etapa == Zona.SECA) { if (piso.is(Blocks.GRASS_BLOCK) && r.nextInt(3) > 0) { l.setBlock(s, Blocks.COARSE_DIRT.defaultBlockState(), 3); brota(l, b, 3); return true; } q = Blocks.DEAD_BUSH.defaultBlockState(); }
        else if (!tierra) { if (z.etapa == Zona.SANA || z.ajena) q = (z.ajena && oscuro ? Blocks.BROWN_MUSHROOM : Blocks.MOSS_CARPET).defaultBlockState(); else return false; }
        else if (z.ajena && r.nextInt(3) == 0) q = (r.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState();
        else if (z.etapa == Zona.SANA) q = (new Block[] {Blocks.GRASS, Blocks.GRASS, Blocks.FERN, Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET})[r.nextInt(8)].defaultBlockState();
        else if (r.nextInt(5) == 0 && l.getBlockState(b.above()).isAir()) { DoublePlantBlock.placeAt(l, (r.nextBoolean() ? Blocks.TALL_GRASS : Blocks.LARGE_FERN).defaultBlockState(), b, 3); brota(l, b, 2); return true; } else q = (r.nextInt(3) == 0 ? Blocks.FERN : Blocks.GRASS).defaultBlockState();
        if (!q.canSurvive(l, b)) return false; l.setBlock(b, q, 3); brota(l, b, z.ajena ? 1 : z.etapa == Zona.SECA ? 3 : z.etapa == Zona.SOLA ? 2 : 0); return true;
    }
    public static void muestra(ServerLevel l, BlockPos b, int color) { brota(l, b, color); }
    /** Donde se puede echar raices. */ public static boolean vive(Level l) { return propio(l); }
    /** Pixeles donde algo acaba de crecer: 0 cuidado, 1 micelio, 2 solo, 3 seco. */
    static void brota(ServerLevel l, BlockPos b, int color) { CompoundTag t = new CompoundTag(); t.putString("que", "brota"); t.putLong("b", b.asLong()); t.putInt("c", color); for (ServerPlayer p : l.players()) if (p.blockPosition().closerThan(b, 40)) Hilo.a(p, QUE, t); }
    /** Nace alguien de los que ya viven en ese bioma, con las reglas del juego y dentro de sus topes. */
    private static void nace(ServerLevel l, ServerPlayer p, Zona z, MobCategory c, int n) {
        var lista = l.getBiome(new BlockPos(z.x, z.y, z.z)).value().getMobSettings().getMobs(c); if (lista.isEmpty()) return; var que = lista.getRandom(l.random).orElse(null); if (que == null) return;
        for (int i = 0; i < 24 && n > 0; i++) { int x = z.x + l.random.nextInt(41) - 20, k = z.z + l.random.nextInt(41) - 20; if (p.distanceToSqr(x, p.getY(), k) < 14 * 14 || !com.codecinis.mas.Cargado.esta(l, new BlockPos(x, z.y, k))) continue; BlockPos b = new BlockPos(x, Suelo.alto(l, x, k) + 1, k); if (!NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(que.type), l, b, que.type) || !SpawnPlacements.checkSpawnRules(que.type, l, MobSpawnType.NATURAL, b, l.random) || !l.noCollision(que.type.getAABB(x + .5, b.getY(), k + .5))) continue;
            if (que.type.spawn(l, b, MobSpawnType.NATURAL) != null) n--; }
    }

    // ------------------------------------------------------------------ escuchar

    public static void conecta() { Hilo.atiende(QUE, (p, t) -> { switch (t.getString("hace")) { case "oye" -> oye(p); case "crecen" -> { if (p.server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2)) { Lugares u = de(p.server); u.crecen = !u.crecen; u.setDirty(); if (!u.crecen) Obras.paraLosLugares(); } cuenta(p); } default -> cuenta(p); } }); }
    /** Agachado y quieto, con el libro en la mano. No cuesta ni da nada por repetirlo: ensena una vez y despues recuerda. */
    private static void oye(ServerPlayer p) {
        long t = p.level().getGameTime(); if (!p.isAlive() || p.isSpectator() || !p.isShiftKeyDown() || !p.onGround() || Fights.recent(p) || t - OYO.getOrDefault(p.getUUID(), -999L) < OYE_A) return; OYO.put(p.getUUID(), t); com.codecinis.aprende.Aprende.hizo(p, "oye");
        Lugares u = de(p.server); String k = clave(p.level(), p.blockPosition()); Zona z = u.zona(k); z.alDia(dia(p.server)); u.setDirty(); String suelo = Suelo.es(p.serverLevel(), p.blockPosition()); boolean nuevo = Cartas.aprende(p, suelo), primera = anota(p, k);
        CompoundTag q = new CompoundTag(); q.putString("que", "oye"); q.putInt("etapa", z.etapa); q.putInt("grado", z.grado); q.putBoolean("medio", z.medio && z.etapa != Zona.NADA); q.putInt("x", z.x); q.putInt("y", z.y); q.putInt("z", z.z); q.putString("suelo", nuevo ? suelo : ""); q.putBoolean("cansada", z.cansada(dia(p.server))); String otra = com.codecinis.maestro.Red.oye(p, u, k, z); if (!otra.isEmpty()) q.putString("otra", otra); Hilo.a(p, QUE, q); cuenta(p);
    }
    /** Las que cada uno conoce: hasta veinticuatro. */
    private static boolean anota(ServerPlayer p, String k) { CompoundTag t = Hilo.lee(p, QUE); ListTag l = t.getList("son", Tag.TAG_STRING); for (Tag x : l) if (x.getAsString().equals(k)) return false; if (l.size() >= 24) l.remove(0); l.add(StringTag.valueOf(k)); t.put("son", l); CompoundTag n = t.getCompound("nombres"); n.putString(k, bioma(p)); t.put("nombres", n); Hilo.guarda(p, QUE, t); return true; }
    private static String bioma(ServerPlayer p) { return p.level().getBiome(p.blockPosition()).unwrapKey().map(q -> q.location().toLanguageKey("biome")).orElse("codecinis.viajes.lugar"); }
    public static List<String> conoce(ServerPlayer p) { return Hilo.lee(p, QUE).getList("son", Tag.TAG_STRING).stream().map(Tag::getAsString).toList(); }

    public static void cuenta(ServerPlayer p) {
        Lugares u = de(p.server); int d = dia(p.server); CompoundTag t = new CompoundTag(), n = Hilo.lee(p, QUE).getCompound("nombres"); ListTag l = new ListTag(); String aqui = clave(p.level(), p.blockPosition()); List<String> son = new ArrayList<>(conoce(p)); if (!son.contains(aqui)) son.add(aqui);
        for (String k : son) { Zona z = u.zonas.get(k); CompoundTag q = new CompoundTag(); String[] s = k.split("\\|"); q.putString("k", k); q.putString("nombre", k.equals(aqui) && !n.contains(k) ? bioma(p) : n.getString(k)); q.putString("mundo", s[0]); q.putBoolean("aqui", k.equals(aqui)); q.putBoolean("oida", n.contains(k)); q.putInt("x", z != null && z.medio ? z.x : Integer.parseInt(s[1]) * Zona.LADO + 64); q.putInt("z", z != null && z.medio ? z.z : Integer.parseInt(s[2]) * Zona.LADO + 64); if (z != null) { q.putInt("etapa", z.etapa); q.putInt("grado", z.grado); q.putInt("obra", z.obra); q.putInt("sacados", z.sacados); q.putInt("cuidados", z.cuidados); q.putInt("peso", z.peso); q.putBoolean("medio", z.medio); q.putInt("y", z.y); q.putBoolean("ajena", z.ajena); q.putBoolean("cansada", z.cansada(d)); q.putInt("hace", Math.max(0, d - z.ultimo)); } l.add(q); }
        t.putString("que", "son"); t.put("son", l); t.putBoolean("crecen", u.crecen); t.putBoolean("corre", DesdeCero.regala(p.server)); t.putBoolean("manda", p.server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2)); Hilo.a(p, QUE, t);
    }

    @SubscribeEvent public static void alCorrer(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) { Lugares u = de(e.getServer()); if (Obras.pasa(e.getServer().getTickCount(), u)) u.setDirty(); } }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { EN.remove(e.getEntity().getUUID()); OYO.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { EN.clear(); OYO.clear(); Obras.para(); }
}
