package com.codecinis.maestro;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.core.lugares.Rumbo;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.*;
import java.io.*;
import java.util.*;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Hongos grandes: levantar una casa, una torre o un edificio con los moldes del hongal, y companeros que se ven mas grandes. No hay
 * bloque, objeto ni ser nuevo. Aqui se decide si cabe, se cobra y se arma la lista; quien pone los bloques es el mismo motor de los
 * lugares, por {@link Crecer}: de a uno, solo en el aire y con alguien cerca. Lo unico que se guarda es que se esta levantando y
 * donde; lo que falta se vuelve a contar mirando el mundo, asi que salir y volver no pierde nada.
 */
public final class HongosGrandes {
    private static final String QUE = "grandes", ARCHIVO = "codecinis_hongos_grandes";
    /** Casa, casa grande, torre y edificio: sus moldes, lo que cuestan y cuantos bloques crecen cada seis pasos. */
    public static final String[][] MOLDE = {{"chica"}, {"grande", "taller", "taberna"}, {"alta", "mirador"}, {"edificio"}};
    public static final int[] CUESTA = {8, 16, 24, 48}, DE_A = {1, 2, 3, 4};
    /** Cuanto mas grande se ve un companero: normal, grande y enorme. El cuerpo que choca crece solo hasta pasar por una puerta. */
    public static final float[] CRECE = {1, 1.6F, 2.4F};
    public static final float ANCHO = .9F, ALTO = 1.9F;
    /** Hasta donde llega el Abuelo, cuanto vale una huella vista y a cuantos bloques de algo construido no se levanta. */
    private static final int LEJOS = 96, VALE = 1200, APARTE = 5;
    private static final BlockState TALLO = Blocks.MUSHROOM_STEM.defaultBlockState();
    private HongosGrandes() { }

    // ------------------------------------------------------------------ los moldes

    private static final class Molde { int sx, sy, sz; Direction frente = Direction.SOUTH; final List<BlockPos> donde = new ArrayList<>(); final List<BlockState> que = new ArrayList<>(); }
    private static final Map<String, Molde> MOLDES = new HashMap<>();
    /** Lee el molde tal como esta en el mod. Los bloques de union se cambian por lo que dice su dato final; los cofres salen vacios. */
    @Nullable private static Molde molde(ServerLevel l, String n) {
        if (MOLDES.containsKey(n)) return MOLDES.get(n); Molde m = new Molde();
        try (InputStream in = l.getServer().getResourceManager().open(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "structures/aldea/hongal/" + n + ".nbt"))) {
            CompoundTag t = NbtIo.readCompressed(in); ListTag s = t.getList("size", Tag.TAG_INT), pal = t.getList("palette", Tag.TAG_COMPOUND); HolderLookup<Block> libro = l.holderLookup(Registries.BLOCK); BlockState[] p = new BlockState[pal.size()]; for (int i = 0; i < p.length; i++) p[i] = NbtUtils.readBlockState(libro, pal.getCompound(i));
            m.sx = s.getInt(0); m.sy = s.getInt(1); m.sz = s.getInt(2); BlockPos puerta = null;
            for (Tag x : t.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag q = (CompoundTag) x; ListTag d = q.getList("pos", Tag.TAG_INT); BlockPos b = new BlockPos(d.getInt(0), d.getInt(1), d.getInt(2)); BlockState e = p[q.getInt("state")]; if (e.is(Blocks.STRUCTURE_VOID)) continue;
                if (e.is(Blocks.JIGSAW)) { try { e = BlockStateParser.parseForBlock(libro, q.getCompound("nbt").getString("final_state"), true).blockState(); } catch (Exception ex) { e = Blocks.AIR.defaultBlockState(); } if (e.is(Blocks.STRUCTURE_VOID) || e.is(Blocks.JIGSAW)) continue; }
                if (e.getBlock() instanceof DoorBlock && e.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && (puerta == null || b.getY() < puerta.getY())) puerta = b; m.donde.add(b); m.que.add(e);
            }
            if (puerta != null) {
                int[] a = {puerta.getZ(), m.sz - 1 - puerta.getZ(), puerta.getX(), m.sx - 1 - puerta.getX()}; Direction[] c = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}; int k = 0; for (int i = 1; i < 4; i++) if (a[i] < a[k]) k = i; m.frente = c[k];
                // Un escalon para entrar, si el molde no lo trae.
                BlockPos e = puerta.below().relative(m.frente); int i = m.donde.indexOf(e); BlockState sube = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, m.frente.getOpposite());
                if (e.getY() >= 0 && e.getX() >= 0 && e.getZ() >= 0 && e.getX() < m.sx && e.getZ() < m.sz) { if (i < 0) { m.donde.add(e); m.que.add(sube); } else if (m.que.get(i).isAir()) m.que.set(i, sube); }
            }
        } catch (IOException | RuntimeException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo leer el molde {}", n, e); m = null; }
        MOLDES.put(n, m); return m;
    }
    private static Rotation giro(Direction frente, Direction mira) { for (Rotation r : Rotation.values()) if (r.rotate(frente) == mira.getOpposite()) return r; return Rotation.NONE; }
    private static int ancho(Molde m, Rotation r) { return r == Rotation.NONE || r == Rotation.CLOCKWISE_180 ? m.sx : m.sz; }
    private static int fondo(Molde m, Rotation r) { return r == Rotation.NONE || r == Rotation.CLOCKWISE_180 ? m.sz : m.sx; }
    /** Donde cae en el mundo un bloque del molde, ya girado. */
    private static BlockPos lleva(Molde m, Rotation r, BlockPos o, BlockPos b) {
        return switch (r) { case CLOCKWISE_90 -> o.offset(m.sz - 1 - b.getZ(), b.getY(), b.getX()); case CLOCKWISE_180 -> o.offset(m.sx - 1 - b.getX(), b.getY(), m.sz - 1 - b.getZ()); case COUNTERCLOCKWISE_90 -> o.offset(b.getZ(), b.getY(), m.sx - 1 - b.getX()); default -> o.offset(b); };
    }
    /** El sombrero sigue al hongo que lo levanta: rojo o pardo. */
    private static BlockState color(BlockState s, boolean rojo) { if (!s.is(rojo ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK)) return s; BlockState n = (rojo ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState(); for (Property<?> q : s.getProperties()) n = copia(n, s, q); return n; }
    private static <T extends Comparable<T>> BlockState copia(BlockState a, BlockState de, Property<T> q) { return a.hasProperty(q) ? a.setValue(q, de.getValue(q)) : a; }

    // ------------------------------------------------------------------ si cabe

    /**
     * Por que no cabe, o vacio. Deja en {@code sale} la altura donde parte. Cabe si el suelo del mundo bajo la base esta casi parejo,
     * si hay aire donde va cada bloque y sobre toda la base, y si no hay nada construido a cinco bloques.
     */
    private static String mide(ServerLevel l, Molde m, Rotation r, int x0, int z0, int[] sale) {
        int x1 = x0 + ancho(m, r) - 1, z1 = z0 + fondo(m, r) - 1; if (!com.codecinis.mas.Cargado.esta(l, x0 - APARTE - 1, z0 - APARTE - 1, x1 + APARTE + 1, z1 + APARTE + 1)) return "sincargar"; BlockPos o = new BlockPos(x0, 0, z0); int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE; Set<Long> base = new HashSet<>();
        for (int i = 0; i < m.donde.size(); i++) { BlockPos b = m.donde.get(i); if (b.getY() != 0 || m.que.get(i).isAir()) continue; BlockPos w = lleva(m, r, o, b); if (!base.add(BlockPos.asLong(w.getX(), 0, w.getZ()))) continue; int g = Crecer.alto(l, w.getX(), w.getZ()); BlockPos s = new BlockPos(w.getX(), g, w.getZ()); if (!Crecer.terreno(l.getBlockState(s)) || !l.getFluidState(s.above()).isEmpty()) return "suelo"; min = Math.min(min, g); max = Math.max(max, g); }
        if (base.isEmpty()) return "suelo"; if (max - min > 2) return "desnivel"; int y = max + 1; sale[0] = y; if (y + m.sy >= l.getMaxBuildHeight()) return "ocupado"; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (BlockPos b : m.donde) { BlockPos w = lleva(m, r, o, b); if (!Crecer.libre(l, q.set(w.getX(), y + b.getY(), w.getZ()))) return "ocupado"; }
        for (long k : base) for (int h = 0; h < m.sy; h++) if (!Crecer.libre(l, q.set(BlockPos.getX(k), y + h, BlockPos.getZ(k)))) return "ocupado";
        for (int x = x0 - APARTE; x <= x1 + APARTE; x++) for (int z = z0 - APARTE; z <= z1 + APARTE; z++) for (int h = min - 2; h <= y + m.sy + 1; h++) { BlockState k = l.getBlockState(q.set(x, h, z)); /* El Abuelo no estorba: es suyo. */ if (!Crecer.natural(k) && !(k.getBlock() instanceof AbueloBlock)) return "construido"; }
        // Lo que alguien puso ya trae tres de margen: con dos mas son los cinco.
        for (int x = x0 - 2; x <= x1 + 3; x += 2) for (int z = z0 - 2; z <= z1 + 3; z += 2) for (int h = y - 2; h <= y + m.sy + 5; h += 4) if (Crecer.puesto(l, q.set(x, h, z))) return "construido";
        return "";
    }
    /** Lo que hay que poner, de abajo hacia arriba y dando la vuelta. Bajo la base, el tallo baja a buscar el suelo. */
    private static void piezas(ServerLevel l, Molde m, Obra o, List<BlockPos> donde, List<BlockState> que) {
        record P(BlockPos b, BlockState s, int orden, double vuelta) { } List<P> p = new ArrayList<>(); BlockPos e = new BlockPos(o.x, o.y, o.z); double cx = o.x + ancho(m, o.r) / 2.0, cz = o.z + fondo(m, o.r) / 2.0; Set<Long> base = new HashSet<>();
        for (int i = 0; i < m.donde.size(); i++) {
            BlockState s = m.que.get(i); if (s.isAir()) continue; BlockPos b = m.donde.get(i), w = lleva(m, o.r, e, b); s = color(s.rotate(o.r), o.rojo); boolean lleno = Block.isShapeFullBlock(s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)); p.add(new P(w, s, b.getY() * 2 + (lleno ? 0 : 1), Math.atan2(w.getZ() + .5 - cz, w.getX() + .5 - cx)));
            if (b.getY() == 0 && base.add(BlockPos.asLong(w.getX(), 0, w.getZ()))) for (int h = 1; h <= 3; h++) { BlockPos d = w.below(h); if (!Crecer.libre(l, d)) break; p.add(new P(d, TALLO, -h, 0)); }
        }
        p.sort(Comparator.comparingInt(P::orden).thenComparingDouble(P::vuelta)); for (P x : p) { donde.add(x.b); que.add(x.s); }
    }

    // ------------------------------------------------------------------ lo que se guarda

    /** Uno que se esta levantando. */
    static final class Obra { UUID de; String en = "", molde = ""; Rotation r = Rotation.NONE; int x, y, z, n = 1, tam, total; boolean rojo; /** Cuantos faltaban la vez anterior: si no baja, no se insiste. */ int antes = Integer.MAX_VALUE; }
    static final class Guardado extends SavedData {
        final Map<UUID, Obra> son = new LinkedHashMap<>();
        static Guardado de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Guardado::lee, Guardado::new, ARCHIVO); }
        static Guardado lee(CompoundTag t) { Guardado g = new Guardado(); for (Tag x : t.getList("son", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; if (!q.hasUUID("de")) continue; Obra o = new Obra(); o.de = q.getUUID("de"); o.en = q.getString("en"); o.molde = q.getString("molde"); o.r = Rotation.values()[Mth.clamp(q.getInt("r"), 0, 3)]; o.x = q.getInt("x"); o.y = q.getInt("y"); o.z = q.getInt("z"); o.n = Mth.clamp(q.getInt("n"), 1, 4); o.tam = Mth.clamp(q.getInt("tam"), 0, 3); o.total = q.getInt("total"); o.rojo = q.getBoolean("rojo"); g.son.put(o.de, o); } return g; }
        @Override public CompoundTag save(CompoundTag t) { ListTag l = new ListTag(); for (Obra o : son.values()) { CompoundTag q = new CompoundTag(); q.putUUID("de", o.de); q.putString("en", o.en); q.putString("molde", o.molde); q.putInt("r", o.r.ordinal()); q.putInt("x", o.x); q.putInt("y", o.y); q.putInt("z", o.z); q.putInt("n", o.n); q.putInt("tam", o.tam); q.putInt("total", o.total); q.putBoolean("rojo", o.rojo); l.add(q); } t.put("son", l); return t; }
    }
    private static String clave(Obra o, int i) { return "hongo|" + o.de + "|" + i; }
    private static boolean creciendo(Obra o) { for (int i = 0; i < o.n; i++) if (Crecer.creciendo(clave(o, i))) return true; return false; }
    private static int quedan(Obra o) { int q = 0; for (int i = 0; i < o.n; i++) q += Crecer.quedan(clave(o, i)); return q; }

    // ------------------------------------------------------------------ crecer, seguir y terminar

    /** Una vez por segundo: lo que quedo a medias sigue apenas su lugar esta cargado, y lo que ya no tiene que poner, termina. */
    @SubscribeEvent public static void alCorrer(TickEvent.ServerTickEvent e) { if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 20 != 7) return; Guardado g = Guardado.de(e.getServer()); if (!g.son.isEmpty()) for (Obra o : List.copyOf(g.son.values())) sigue(e.getServer(), o); }
    private static void sigue(MinecraftServer s, Obra o) {
        if (creciendo(o)) return; Guardado g = Guardado.de(s); ServerLevel l = s.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(o.en))); Molde m = l == null ? null : molde(l, o.molde); if (m == null) { g.son.remove(o.de); g.setDirty(); return; }
        if (!com.codecinis.mas.Cargado.esta(l, o.x - 1, o.z - 1, o.x + ancho(m, o.r), o.z + fondo(m, o.r))) return; List<BlockPos> donde = new ArrayList<>(); List<BlockState> que = new ArrayList<>(); piezas(l, m, o, donde, que);
        List<List<BlockPos>> d = new ArrayList<>(); List<List<BlockState>> q = new ArrayList<>(); for (int i = 0; i < o.n; i++) { d.add(new ArrayList<>()); q.add(new ArrayList<>()); } int puestos = 0, k = 0;
        for (int i = 0; i < donde.size(); i++) { BlockPos b = donde.get(i); if (l.getBlockState(b).is(que.get(i).getBlock())) { puestos++; continue; } if (!Crecer.libre(l, b)) continue; d.get(k % o.n).add(b); q.get(k % o.n).add(que.get(i)); k++; }
        o.total = donde.size(); g.setDirty(); if (k == 0 || k >= o.antes) { termina(s, l, m, o, puestos >= donde.size() ? "listo" : "huecos"); return; } o.antes = k;
        for (int i = 0; i < o.n; i++) if (!d.get(i).isEmpty()) Crecer.levanta(clave(o, i), l, d.get(i), q.get(i));
    }
    /** Ya es de su jugador: queda anotado como puesto por alguien, para que nada crezca encima ni pegado. */
    private static void termina(MinecraftServer s, ServerLevel l, Molde m, Obra o, String como) {
        for (int i = 0; i < o.n; i++) Crecer.deja(clave(o, i)); Guardado g = Guardado.de(s); g.son.remove(o.de); g.setDirty(); BlockPos a = new BlockPos(o.x, o.y - 3, o.z), b = new BlockPos(o.x + ancho(m, o.r) - 1, o.y + m.sy - 1, o.z + fondo(m, o.r) - 1); Crecer.anota(l, a, b);
        ServerPlayer p = s.getPlayerList().getPlayer(o.de); if (p == null) return; dice(p, como); if (!como.equals("detenido")) { p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .6F); p.level().playSound(null, p.blockPosition(), SoundEvents.FUNGUS_PLACE, SoundSource.PLAYERS, 1, .5F); } cuenta(p);
    }

    // ------------------------------------------------------------------ lo que pide el jugador

    public static void conecta() { Hilo.atiende(QUE, (p, t) -> { if (!Maestro.es(p)) return; switch (t.getString("hace")) { case "mira" -> mira(p, t.getInt("tam"), t.getInt("molde")); case "levanta" -> levanta(p); case "cancela" -> cancela(p); case "tamano" -> tamano(p, t.getInt("id"), t.getInt("n")); default -> { } } cuenta(p); }); }
    private static void dice(ServerPlayer p, String c) { Lugares.avisa(p, "codecinis.grandes." + c); }
    private static int rango(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::tier).orElse(0); }
    /** Uno de los suyos, ya Joven, de pie y a su lado. */
    @Nullable private static Esbirro joven(ServerPlayer p) { for (Ficha f : Maestro.fichas(p)) { if (f.etapa < Ramas.JOVEN) continue; Esbirro c = Maestro.cuerpo(p, f.id); if (c != null && c.estado() == Esbirro.DE_PIE && c.distanceToSqr(p) < 144) return c; } return null; }
    /** Que le falta para ese tamano, o vacio. */
    private static String falta(ServerPlayer p, int tam) {
        CompoundTag red = Hilo.lee(p, "red"); if (tam == 0) return joven(p) == null ? "sinjoven" : ""; if (tam == 3) return red.getInt("paso") != Rumbo.UNIDO ? "sinunir" : rango(p) < 3 ? "sincorona" : "";
        if (!red.contains("abuelo")) return "sinabuelo"; if (tam == 2 && rango(p) < 2) return "sinfragua"; return p.level().dimension().location().toString().equals(red.getString("abuelo_en")) && p.blockPosition().closerThan(BlockPos.of(red.getLong("abuelo")), LEJOS) ? "" : "abuelolejos";
    }
    /** El hongo que lo levanta: el Joven de al lado en la casa, y el Abuelo en lo demas. */
    private static boolean rojo(ServerPlayer p, int tam) {
        if (tam == 0) { Esbirro c = joven(p); return c != null && c.hongo() % 2 != 0; } CompoundTag red = Hilo.lee(p, "red"); BlockPos b = BlockPos.of(red.getLong("abuelo"));
        if (red.contains("abuelo") && p.level().dimension().location().toString().equals(red.getString("abuelo_en")) && com.codecinis.mas.Cargado.esta(p.level(), b) && p.level().getBlockEntity(b) instanceof AbueloEntidad a) return a.hongo() % 2 != 0; for (Ficha f : Maestro.fichas(p)) return Hongo.manda(f.hongo) % 2 != 0; return false;
    }
    private static boolean abono(ItemStack s) { return s.is(Items.BROWN_MUSHROOM) || s.is(Items.RED_MUSHROOM) || s.is(Items.BONE_MEAL); }
    private static int cosas(ServerPlayer p) { int n = 0; for (ItemStack s : p.getInventory().items) if (abono(s)) n += s.getCount(); return n; }
    private static void cobra(ServerPlayer p, int n) { for (ItemStack s : p.getInventory().items) { if (n <= 0) break; if (abono(s)) { int k = Math.min(n, s.getCount()); s.shrink(k); n -= k; } } }
    private static boolean yaHoy(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE); return t.contains("dia") && t.getInt("dia") == Lugares.dia(p.server); }

    /** La huella que se vio, y hasta cuando vale. */
    private record Sitio(String molde, int tam, Rotation r, BlockPos o, ResourceKey<Level> en, long hasta, boolean cabe) { }
    private static final Map<UUID, Sitio> VISTA = new HashMap<>(); private static final Map<UUID, Long> MIRO = new HashMap<>();
    /** Primer boton: muestra la huella delante del jugador, con la puerta hacia el, y dice si cabe. No gasta nada. */
    private static void mira(ServerPlayer p, int tam, int cual) {
        long t = p.level().getGameTime(); UUID u = p.getUUID(); if (tam < 0 || tam > 3 || cual < 0 || cual >= MOLDE[tam].length || !p.isAlive() || p.isSpectator() || Math.abs(t - MIRO.getOrDefault(u, -99L)) < 10) return; MIRO.put(u, t); VISTA.remove(u); ServerLevel l = p.serverLevel();
        String no = !Lugares.vive(l) ? "mundo" : Guardado.de(p.server).son.containsKey(u) ? "ocupada" : falta(p, tam); if (!no.isEmpty()) { dice(p, "no." + no); return; } Molde m = molde(l, MOLDE[tam][cual]); if (m == null) return;
        Direction d = p.getDirection(); Rotation r = giro(m.frente, d); int ax = ancho(m, r), az = fondo(m, r); BlockPos c = p.blockPosition().relative(d, (d.getAxis() == Direction.Axis.X ? ax : az) / 2 + 3); int x0 = c.getX() - ax / 2, z0 = c.getZ() - az / 2; int[] y = {p.getBlockY()}; no = mide(l, m, r, x0, z0, y);
        VISTA.put(u, new Sitio(MOLDE[tam][cual], tam, r, new BlockPos(x0, y[0], z0), l.dimension(), t + VALE, no.isEmpty()));
        CompoundTag q = new CompoundTag(); q.putString("que", "huella"); q.putInt("x0", x0); q.putInt("z0", z0); q.putInt("x1", x0 + ax - 1); q.putInt("z1", z0 + az - 1); q.putInt("y", y[0]); q.putBoolean("cabe", no.isEmpty()); q.putInt("lado", d.getOpposite().get2DDataValue()); Hilo.a(p, QUE, q);
        dice(p, no.isEmpty() ? "cabe" : "no." + no); l.playSound(null, p.blockPosition(), no.isEmpty() ? SoundEvents.FUNGUS_PLACE : SoundEvents.FUNGUS_BREAK, SoundSource.PLAYERS, 1, no.isEmpty() ? 1.2F : .6F);
    }
    /** Segundo boton: vuelve a revisar todo, cobra una vez y empieza. Uno a la vez y uno por dia. */
    private static void levanta(ServerPlayer p) {
        UUID u = p.getUUID(); Sitio v = VISTA.get(u); ServerLevel l = p.serverLevel(); long t = l.getGameTime(); Guardado g = Guardado.de(p.server); if (g.son.containsKey(u)) { dice(p, "no.ocupada"); return; } if (v == null || !v.cabe || t > v.hasta || v.en != l.dimension() || !p.isAlive()) { dice(p, "no.sinvista"); return; }
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); int c = CUESTA[v.tam]; boolean gratis = p.getAbilities().instabuild; String no = falta(p, v.tam); if (no.isEmpty() && yaHoy(p)) no = "manana"; if (no.isEmpty() && !gratis && (d == null || d.emberAt(t) < c)) no = "brasa"; if (no.isEmpty() && !gratis && cosas(p) < c) no = "sincosas";
        Molde m = molde(l, v.molde); if (m == null) return; int[] y = {v.o.getY()}; if (no.isEmpty()) no = mide(l, m, v.r, v.o.getX(), v.o.getZ(), y); if (!no.isEmpty()) { dice(p, "no." + no); return; }
        if (!gratis) { d.spendEmber(c, t); cobra(p, c); com.codecinis.book.BookSync.send(p); } CompoundTag h = Hilo.lee(p, QUE); h.putInt("dia", Lugares.dia(p.server)); Hilo.guarda(p, QUE, h); VISTA.remove(u);
        Obra o = new Obra(); o.de = u; o.en = l.dimension().location().toString(); o.molde = v.molde; o.r = v.r; o.x = v.o.getX(); o.y = y[0]; o.z = v.o.getZ(); o.n = DE_A[v.tam]; o.tam = v.tam; o.rojo = rojo(p, v.tam); g.son.put(u, o); g.setDirty();
        dice(p, "empieza"); l.playSound(null, p.blockPosition(), SoundEvents.ROOTED_DIRT_PLACE, SoundSource.PLAYERS, 1, .6F); l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .9F); sigue(p.server, o);
    }
    /** Deja de crecer. Lo ya puesto se queda y es suyo; no devuelve nada. */
    private static void cancela(ServerPlayer p) { Obra o = Guardado.de(p.server).son.get(p.getUUID()); if (o == null) return; ServerLevel l = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(o.en))); Molde m = l == null ? null : molde(l, o.molde); if (m == null) { Guardado.de(p.server).son.remove(o.de); Guardado.de(p.server).setDirty(); return; } termina(p.server, l, m, o, "detenido"); }

    // ------------------------------------------------------------------ companeros mas grandes

    /** El cuerpo que choca. Crece solo hasta 0,9 de ancho y 1,9 de alto, para que siga pasando por las puertas. */
    public static EntityDimensions cuerpo(int etapa, int porte) { float a = Ramas.ALTO[Mth.clamp(etapa, 0, Ramas.ALTO.length - 1)], k = CRECE[Mth.clamp(porte, 0, 2)]; return EntityDimensions.scalable(Math.max(a * .8F, Math.min(ANCHO, a * .8F * k)), Math.max(a, Math.min(ALTO, a * k))); }
    /** Es presencia, no fuerza: no pega mas ni aguanta mas. Solo cambia cuanto se ve y cuanto ocupa. */
    private static void tamano(ServerPlayer p, int id, int n) {
        if (n < 0 || n > 2) return; for (Ficha f : Maestro.fichas(p)) { if (f.id != id || f.etapa < Ramas.JOVEN || f.porte == n) continue; f.porte = n; Maestro.anotaTodo(p); Esbirro c = Maestro.cuerpo(p, id);
            if (c != null) { c.crece(f); if (!c.level().noCollision(c)) Maestro.alLado(p, c); c.playSound(SoundEvents.FUNGUS_PLACE, 1, n == 0 ? 1.4F : n == 1 ? 1 : .6F); Lugares.muestra((ServerLevel) c.level(), c.blockPosition(), 1); } Micelio.cuenta(p); }
    }

    // ------------------------------------------------------------------ lo que el libro cuenta

    static void cuenta(ServerPlayer p) {
        if (!Maestro.es(p)) return; CompoundTag t = new CompoundTag(); t.putString("que", "son"); for (int i = 0; i < 4; i++) t.putString("no" + i, falta(p, i)); t.putInt("cosas", cosas(p)); t.putBoolean("hoy", yaHoy(p)); t.putBoolean("gratis", p.getAbilities().instabuild);
        Obra o = Guardado.de(p.server).son.get(p.getUUID()); if (o != null) { t.putBoolean("activa", true); t.putInt("tam", o.tam); t.putInt("de", o.total); t.putInt("van", Math.max(0, o.total - quedan(o))); t.putBoolean("espera", !creciendo(o)); }
        Sitio v = VISTA.get(p.getUUID()); if (v != null && v.cabe && p.level().getGameTime() <= v.hasta && v.en == p.level().dimension()) { t.putInt("vtam", v.tam); t.putString("vmolde", v.molde); } Hilo.a(p, QUE, t);
    }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { VISTA.remove(e.getEntity().getUUID()); MIRO.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { VISTA.clear(); MIRO.clear(); MOLDES.clear(); }
}
