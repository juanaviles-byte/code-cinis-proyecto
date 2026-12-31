package com.codecinis.grimorios;

import com.codecinis.core.*;
import com.codecinis.core.data.*;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.core.grimorios.*;
import com.codecinis.grimorios.Combate.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import com.codecinis.mas.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cuando y donde aparece un portador, que se le puede decir y que queda despues. Se mira una vez cada cinco segundos por jugador y casi
 * siempre basta con comparar dos numeros: uno cada dos dias, a pie, y nunca en lo que alguien construyo.
 */
public final class Encuentros {
    static final String GUARDA = "portadores"; private static final int CADA = 100, DIAS = 2, DE_DOS = 2, CERCA = 10;
    /** Se encienden cuando estan probados. Apagados, la rueda los muestra como que falta. */ public static final boolean DE_A_DOS = true, PERSONAS = true, /* dos personas juntas contra portadores: falta probarlo */ PAREJA = false;
    /** En las pruebas: esa clase aparece ya, sin mirar el dia ni el lugar. */ public static int prueba = -1;
    private record Pide(UUID de, int ser, int hasta) { } private static final Map<UUID, Pide> ACOMPANA = new HashMap<>();
    private Encuentros() { }
    static void conecta() { Hilo.atiende(Combate.QUE, Encuentros::haz); Asuntos.conecta(); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.portador." + c, con), true); }
    static CompoundTag lee(ServerPlayer p) { return Hilo.lee(p, GUARDA); }
    public static int vencidos(ServerPlayer p) { return lee(p).getInt("v"); }
    static void pixeles(ServerLevel l, Vec3 v, int n, int clase) { String m = Magia.primera(Portador.magias(clase)).name(); int[] c = switch (m) { case "ALQUIMIA" -> new int[] {0xB5532A, 0xFFB23E}; case "VIGILIA" -> new int[] {0x3E6FA8, 0xD9F0FF}; case "SOMBRAS" -> new int[] {0x20262D, 0xA7B4BE}; case "CORRUPCION" -> new int[] {0x4A1018, 0xB3262E}; case "VIRTUD" -> new int[] {0xC9A24A, 0xFFF0B0}; case "OFICIO" -> new int[] {0x5A4632, 0x9BE08A}; default -> new int[] {0x6B737A, 0xFFB070}; }; pixeles(l, v, n, c); }
    static void pixeles(ServerLevel l, Vec3 v, int n, int... c) { CompoundTag t = new CompoundTag(); t.putDouble("x", v.x); t.putDouble("y", v.y); t.putDouble("z", v.z); t.putInt("n", n); t.putFloat("w", .45F); t.putFloat("f", .09F); t.putIntArray("c", c); for (ServerPlayer p : l.players()) if (p.position().distanceToSqr(v) < 48 * 48) Hilo.a(p, "pixeles", t); }

    // ------------------------------------------------------------------ aparecer

    @SubscribeEvent public static void pasa(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || (p.tickCount + p.getId() * 7) % CADA != 0) return; if (prueba < 0 && (p.tickCount < 2400 || p.getRandom().nextInt(4) != 0)) return; intenta(p);
    }
    private static void intenta(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); if (l.dimension() != Level.OVERWORLD || p.isSpectator() || Combate.jugando(p.getUUID())) return; CompoundTag t = lee(p); int dia = Memoria.dia(p.server); if (prueba < 0 && t.contains("ultimo") && dia - t.getInt("ultimo") < DIAS || prueba < 0 && !t.contains("ultimo") && dia < 1) return;
        // La medianoche no es hora de llegar a la puerta de nadie: si duerme o pelea, otro dia.
        if (p.isSleeping() || Combate.falta(p) != null) return; int v = t.getInt("v"), r = Combate.rango(p), c = prueba >= 0 ? prueba : cual(p, l, Fuerza.techo(r, v)); if (c < 0 || hay(p.server, c)) return; boolean yaSea = prueba >= 0; if (!trae(p, l, c, yaSea, dia + 1)) return; prueba = -1; t.putInt("ultimo", dia); Hilo.guarda(p, GUARDA, t);
    }
    /** Llega caminando desde fuera de la vista. Falso si no hay por donde. */
    static boolean trae(ServerPlayer p, ServerLevel l, int c, boolean yaSea, int hasta) {
        int v = vencidos(p), r = Combate.rango(p); Vec3 en = donde(p, l, yaSea); if (en == null) return false; int desde = Portadores.TODOS.get(c).desde(); Portador q = Portador.de(l, c, Fuerza.nivel(r, v, Math.max(0, desde - 1), p.getRandom().nextFloat())); q.moveTo(en.x, en.y, en.z, p.getRandom().nextFloat() * 360, 0); q.setOnGround(true);
        var camino = q.getNavigation().createPath(p.blockPosition(), 2); if (camino == null || !camino.canReach()) return false; q.busca = p.getUUID(); q.seVa = hasta; if (!l.addFreshEntity(q)) return false; l.playSound(null, en.x, en.y, en.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1.6F, .8F); return true;
    }
    static boolean hay(MinecraftServer s, int clase) { return esta(s, clase) != null; } @Nullable static Portador esta(MinecraftServer s, int clase) { UUID u = Portador.numero(clase); for (ServerLevel l : s.getAllLevels()) if (l.getEntity(u) instanceof Portador q) return q; return null; }

    /** Las clases que calzan con este lugar y esta hora, y una al azar. −1 si ninguna. */
    private static int cual(ServerPlayer p, ServerLevel l, int techo) {
        Set<String> aqui = aqui(l, p.blockPosition()); int n = 0, r = -1; for (Portadores.Ficha f : Portadores.TODOS.values()) { if (f.desde() > techo || !com.codecinis.core.Activas.es(f.clase())) continue; int peso = 0; for (List<String> x : f.lugares()) if (aqui.containsAll(x)) peso = Math.max(peso, x.contains("donde_sea") ? 1 : 4); if (peso == 0) continue; if (!lee(p).getCompound("c").contains("" + f.clase())) peso *= 2; n += peso; if (p.getRandom().nextInt(n) < peso) r = f.clase(); } return r;
    }
    private static TagKey<Biome> forge(String s) { return TagKey.create(Registries.BIOME, new ResourceLocation("forge", s)); }
    /** Las palabras de este lugar, las mismas que usa portadores.txt. */
    public static Set<String> aqui(ServerLevel l, BlockPos b) {
        Set<String> s = new HashSet<>(); s.add("donde_sea"); var m = l.getBiome(b); long h = l.getDayTime() % 24000; boolean cielo = l.canSeeSky(b);
        if (h < 12500 || h > 23500) s.add("dia"); if (h > 13000 && h < 23000) s.add("noche"); if (h > 11200 && h < 13800) s.add("ocaso"); if (h > 22300 || h < 1400) s.add("alba"); if (l.isRainingAt(b.above(2))) s.add("lluvia"); if (b.getY() > 105 && cielo) s.add("alto"); if (!cielo && b.getY() < 50) { s.add("cueva"); if (b.getY() < 10) s.add("hondo"); return s; }
        if (m.is(BiomeTags.IS_FOREST)) s.add("bosque"); if (m.unwrapKey().map(k -> k.location().getPath().equals("dark_forest")).orElse(false)) s.add("bosque_oscuro"); if (m.is(BiomeTags.IS_TAIGA)) s.add("taiga"); if (m.is(Tags.Biomes.IS_PLAINS)) s.add("llano"); if (m.is(BiomeTags.IS_SAVANNA)) s.add("sabana"); if (m.is(BiomeTags.IS_BADLANDS)) s.add("badlands"); if (m.is(Tags.Biomes.IS_DESERT)) s.add("desierto"); if (m.is(Tags.Biomes.IS_SWAMP)) s.add("pantano"); if (m.is(BiomeTags.IS_MOUNTAIN)) s.add("montana"); if (m.is(BiomeTags.IS_HILL)) s.add("loma"); if (m.is(BiomeTags.IS_BEACH)) s.add("playa"); if (m.is(Tags.Biomes.IS_SNOWY)) s.add("nieve");
        if (l.isVillage(b)) s.add("aldea"); else if (l.structureManager().hasAnyStructureAt(b)) s.add("ruina"); return s;
    }
    static boolean cabe(Level l, double x, double y, double z) { BlockPos b = BlockPos.containing(x, y - .2, z); return com.codecinis.mas.Cargado.esta(l, b) && !l.getBlockState(b).getCollisionShape(l, b).isEmpty() && l.noCollision(new AABB(x - .3, y + .02, z - .3, x + .3, y + 1.85, z + .3)); }
    private static boolean suelo(BlockState s) { return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Tags.Blocks.GRAVEL) || s.is(BlockTags.TERRACOTTA) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SANDSTONE) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.CLAY) || s.is(Blocks.CALCITE); }
    /** Un lugar de la tierra, lejos de lo construido y fuera de la vista: de ahi viene caminando. */
    @Nullable private static Vec3 donde(ServerPlayer p, ServerLevel l, boolean yaSea) {
        boolean cueva = !l.canSeeSky(p.blockPosition()) && p.getY() < 50; for (int i = 0; i < 14; i++) { double a = p.getRandom().nextDouble() * Math.PI * 2, d = yaSea ? 9 + p.getRandom().nextInt(5) : cueva ? 12 + p.getRandom().nextInt(8) : 20 + p.getRandom().nextInt(12); int x = Mth(p.getX() + Math.cos(a) * d), z = Mth(p.getZ() + Math.sin(a) * d), y; if (!com.codecinis.mas.Cargado.esta(l, new BlockPos(x, p.getBlockY(), z))) continue;
            if (cueva) { y = p.getBlockY() + 5; while (y > p.getBlockY() - 6 && !(l.getBlockState(new BlockPos(x, y, z)).isAir() && l.getBlockState(new BlockPos(x, y - 1, z)).isSolidRender(l, new BlockPos(x, y - 1, z)))) y--; } else y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); BlockPos b = new BlockPos(x, y, z);
            if (Math.abs(y - p.getY()) > 14 || !yaSea && !suelo(l.getBlockState(b.below())) || !cabe(l, x + .5, y, z + .5) || Lugares.de(p.server).puesto(l, b)) continue; Vec3 v = new Vec3(x + .5, y, z + .5), o = v.add(0, 1.5, 0); if (!yaSea && p.getViewVector(1).dot(o.subtract(p.getEyePosition()).normalize()) > .45 && l.clip(new ClipContext(p.getEyePosition(), o, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) continue; return v; }
        return null;
    }
    private static int Mth(double d) { return net.minecraft.util.Mth.floor(d); }

    // ------------------------------------------------------------------ tratarse

    /** −1 rival, 0 neutral, 1 amigo. Primero las magias; despues, lo que recuerda. */
    static int trato(ServerPlayer p, Portador q) {
        int n = Portadores.trato(Combate.magias(p), Portador.magias(q.clase())) * 25, r = Memoria.lazo(q, p, Memoria.Faceta.CONFIANZA) + Memoria.lazo(q, p, Memoria.Faceta.RESPETO) / 2 - Memoria.lazo(q, p, Memoria.Faceta.TEMOR) / 2; n += r + (int) (com.codecinis.mundo.Mundo.de(p.server).c.afin(q.clase()) / 2); return n >= 25 ? 1 : n <= -25 ? -1 : 0;
    }
    /** Llego hasta quien venia a ver. */
    static void llega(Portador q, ServerPlayer p) {
        int c = trato(p, q); CompoundTag t = lee(p), cs = t.getCompound("c"), u = cs.getCompound("" + q.clase()); u.putInt("veces", Math.min(99, u.getInt("veces") + 1)); u.putInt("trato", c); u.putInt("nivel", q.nivel()); cs.put("" + q.clase(), u); t.put("c", cs); Hilo.guarda(p, GUARDA, t); if (u.getInt("veces") == 1) Memoria.confirma(p, "portador_conocido", q, "" + q.clase()); boolean trae = Asuntos.tiene(p.server, q.clase()); q.reta = c < 0 && !trae; di(p, trae ? "llega.asunto" : c < 0 ? "llega.rival" : c > 0 ? "llega.amigo" : "llega.neutral", q.getName()); p.playNotifySound(c < 0 ? SoundEvents.BELL_BLOCK : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, .8F, c < 0 ? .7F : 1.1F);
    }
    @Nullable private static Portador companero(ServerPlayer p) { for (Portador q : p.serverLevel().getEntitiesOfClass(Portador.class, p.getBoundingBox().inflate(24), x -> p.getUUID().equals(x.sigue) && x.isAlive())) return q; return null; }
    @Nullable private static ServerPlayer otraPersona(ServerPlayer p) { if (PAREJA) for (ServerPlayer o : p.serverLevel().players()) if (o != p && o.distanceToSqr(p) < 16 * 16 && Combate.falta(o) == null) return o; return null; }
    private static boolean sirveDeDos(ServerPlayer p) { return DE_A_DOS && (vencidos(p) >= DE_DOS || Combate.rango(p) > 0); }

    private static void haz(ServerPlayer p, CompoundTag q) {
        String h = q.getString("hace"); if (h.equals("ve")) { cuenta(p); return; } if (h.equals("acompana")) { acepta(p); return; } if (!(p.level().getEntity(q.getInt("ser")) instanceof Portador s) || !s.isAlive() || Combate.jugando(s.getUUID()) || Combate.jugando(p.getUUID())) return; if (s.distanceToSqr(p) > CERCA * CERCA) { di(p, "no.lejos", s.getName()); return; } int c = trato(p, s);
        switch (h) {
            case "habla" -> { if (s.hace() == Portador.RODILLAS) return; s.espera(400); s.getLookControl().setLookAt(p, 60, 60); CompoundTag t = new CompoundTag(); t.putString("que", "rueda"); t.putInt("ser", s.getId()); t.putInt("clase", s.clase()); t.putInt("nivel", s.nivel()); t.putInt("trato", c); t.putBoolean("asunto", Asuntos.tiene(p.server, s.clase())); t.putBoolean("reta", s.reta); t.putBoolean("dos", sirveDeDos(p)); t.putBoolean("con", companero(p) != null && companero(p) != s || otraPersona(p) != null); t.putBoolean("mio", p.getUUID().equals(s.sigue)); t.putBoolean("otro", companero(p) != null); Hilo.a(p, Combate.QUE, t); }
            case "sigue" -> { if (c > 0 && companero(p) == null) { s.sigue = p.getUUID(); s.busca = null; if (!s.tratado) { s.tratado = true; s.seVa = Memoria.dia(p.server) + 2; } di(p, "sigue", s.getName()); s.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1.2F); } }
            case "deja" -> { if (p.getUUID().equals(s.sigue)) { s.sigue = null; di(p, "deja", s.getName()); } }
            case "asunto" -> Asuntos.habla(p, s); case "a.da", "a.oye", "a.reparte", "a.lado" -> Asuntos.haz(p, s, h.substring(2));
            case "uno", "dos", "pareja" -> { if (s.hace() == Portador.RODILLAS) return; String f = Combate.falta(p); if (f != null) { di(p, "no." + f); return; } reta(p, s, h); }
            default -> { }
        }
    }
    private static void reta(ServerPlayer p, Portador s, String modo) {
        ServerLevel l = p.serverLevel(); if (modo.equals("uno")) { Combate.empieza(l, List.of(p), List.of(s)); return; } if (!sirveDeDos(p)) return; Portador con = companero(p);
        if (modo.equals("pareja") && (con == null || con == s)) { ServerPlayer o = otraPersona(p); if (o == null) { di(p, "no.solo"); return; } ACOMPANA.put(o.getUUID(), new Pide(p.getUUID(), s.getId(), p.server.getTickCount() + 600)); CompoundTag t = new CompoundTag(); t.putString("que", "acompana"); t.putString("nombre", p.getGameProfile().getName()); t.putInt("dura", 600); Hilo.a(o, Combate.QUE, t); di(p, "pedido", o.getGameProfile().getName()); return; }
        Portador otro = llama(p, s); if (otro == null) { di(p, "no.lugar"); return; } Combate.empieza(l, modo.equals("pareja") ? List.of(p, con) : List.of(p), List.of(s, otro));
    }
    private static void acepta(ServerPlayer o) {
        Pide q = ACOMPANA.remove(o.getUUID()); if (q == null || o.server.getTickCount() > q.hasta) return; ServerPlayer p = o.server.getPlayerList().getPlayer(q.de); if (p == null || p.level() != o.level() || p.distanceToSqr(o) > 24 * 24 || !(p.level().getEntity(q.ser) instanceof Portador s) || !s.isAlive() || s.distanceToSqr(p) > 24 * 24) { di(o, "no.lugar"); return; }
        for (ServerPlayer x : new ServerPlayer[] {p, o}) { String f = Combate.falta(x); if (f != null) { di(p, "no." + f); di(o, "no." + f); return; } } Portador otro = llama(p, s); if (otro == null) { di(p, "no.lugar"); return; } Combate.empieza(p.serverLevel(), List.of(p, o), List.of(s, otro));
    }
    /** El rival llama a alguien que se lleve bien con el, de una clase que ya pueda salir. Llega para el duelo y despues se va. */
    @Nullable private static Portador llama(ServerPlayer p, Portador s) {
        ServerLevel l = p.serverLevel(); int techo = Math.max(1, Fuerza.techo(Combate.rango(p), vencidos(p))), n = 0, c = -1; for (Portadores.Ficha f : Portadores.TODOS.values()) { if (f.desde() > techo || !com.codecinis.core.Activas.es(f.clase()) || f.clase() == s.clase() || hay(p.server, f.clase())) continue; int w = 2 + Portadores.trato(Portador.magias(f.clase()), Portador.magias(s.clase())); if (w <= 1) continue; n += w; if (p.getRandom().nextInt(n) < w) c = f.clase(); } return c < 0 ? null : alLado(p, s, c);
    }
    /** Esa clase aparece junto a el. */
    @Nullable static Portador alLado(ServerPlayer p, Portador s, int c) {
        ServerLevel l = p.serverLevel();
        Vec3 v = s.position().subtract(p.position()).multiply(1, 0, 1).normalize(); for (int i = 0; i < 16; i++) { double a = Math.PI / 2 * (i % 2 == 0 ? 1 : -1) + (i / 2) * .25, d = 3 + i % 4; double x = s.getX() + (v.x * Math.cos(a) - v.z * Math.sin(a)) * d, z = s.getZ() + (v.x * Math.sin(a) + v.z * Math.cos(a)) * d; for (int y = 2; y >= -2; y--) if (cabe(l, x, s.getBlockY() + y, z)) { Portador q = Portador.de(l, c, s.nivel()); q.moveTo(x, s.getBlockY() + y, z, s.getYRot(), 0); q.seVa = Memoria.dia(p.server); if (!l.addFreshEntity(q)) return null; pixeles(l, q.position().add(0, 1, 0), 40, c); CompoundTag t = lee(p), cs = t.getCompound("c"), u = cs.getCompound("" + c); u.putInt("veces", Math.min(99, u.getInt("veces") + 1)); u.putInt("trato", trato(p, q)); u.putInt("nivel", q.nivel()); cs.put("" + c, u); t.put("c", cs); Hilo.guarda(p, GUARDA, t); return q; } } return null;
    }

    // ------------------------------------------------------------------ despues

    static void termina(Duelo d) {
        List<Portador> portan = new ArrayList<>(); Combate.cada(d, q -> { if (q.ser instanceof Portador p) portan.add(p); }); int hoy = Memoria.dia(d.l.getServer());
        for (Portador s : portan) { s.reta = false; s.tratado = true; if (s.seVa > hoy) s.seVa = Math.max(s.seVa, hoy + 1); s.descansa(70); }
        Asuntos.termina(d); if (d.gana == -2) return; Combate.cada(d, q -> {
            if (!(q.ser instanceof ServerPlayer p) || p.isRemoved()) return; boolean gano = q.lado == d.gana, igual = d.gana == -1; CompoundTag t = lee(p), cs = t.getCompound("c"); List<Integer> vencio = new ArrayList<>();
            Combate.cada(d, o -> { if (!(o.ser instanceof Portador s)) return; if (o.lado == q.lado) { Memoria.cambia(s, p, Memoria.Faceta.CONFIANZA, gano ? 6 : 3, 0); return; } CompoundTag u = cs.getCompound("" + s.clase()); String c = igual ? "e" : gano ? "g" : "p"; u.putInt(c, Math.min(999, u.getInt(c) + 1)); u.putString("fin", c); u.putInt("nivel", s.nivel()); cs.put("" + s.clase(), u); long h = Memoria.confirma(p, igual ? "duelo_empatado" : gano ? "duelo_ganado" : "duelo_perdido", s, "" + s.clase()); Memoria.cambia(s, p, Memoria.Faceta.RESPETO, gano ? 10 : 5, h); Memoria.cambia(s, p, Memoria.Faceta.CONFIANZA, 3, h); if (gano) vencio.add(s.clase()); });
            t.put("c", cs); if (!vencio.isEmpty()) t.putInt("v", Math.min(9999, t.getInt("v") + 1)); boolean premio = !vencio.isEmpty() && t.getInt("premio") != hoy + 1; if (premio) t.putInt("premio", hoy + 1); Hilo.guarda(p, GUARDA, t); if (premio) premia(p, vencio.get(p.getRandom().nextInt(vencio.size()))); cuenta(p);
        });
    }
    /** Algo chico de la magia vencida: una pagina comun que falte o, si ya estan, el retrato de una criatura de esa magia. */
    private static void premia(ServerPlayer p, int clase) {
        int m = Portador.magias(clase); CodeCinisColecciones todo = CodeCinisColecciones.get(p.server); CodeCinisColecciones.Entry libro = todo.of(p.getUUID()); Set<String> comunes = Set.of("rocio", "raiz", "vaho", "brote", "llamado");
        for (PageDef x : Definitions.PAGES.all()) { if (!comunes.contains(x.id().getPath()) || x.pillar().isEmpty() || (m & x.pillar().get().bit()) == 0 || libro.hasPage(x.index()) || !libro.sew(x.index())) continue; CodeCinisPlayerData d = Combate.datos(p); if (d != null) for (int i = 0; i < CodeCinisPlayerData.BOOKMARK_PAIRS; i++) if (d.bookmark(i, false) == CodeCinisPlayerData.NO_PAGE && d.bookmark(i, true) == CodeCinisPlayerData.NO_PAGE) { d.setBookmark(i, false, x.index()); break; } todo.setDirty(); com.codecinis.book.BookSync.send(p); avisa(p, "premio.pagina", "codecinis.page." + x.id().getPath()); return; }
        String tinta = Magia.primera(m).clave(); List<String> l = new ArrayList<>(); for (Naipes.Naipe n : Naipes.TODAS.values()) if (n.mundo() && (n.tinta().equals(tinta) || tinta.equals("oficio") && n.tinta().equals("naturaleza"))) l.add(n.id()); if (l.isEmpty()) return; String id = l.get(p.getRandom().nextInt(l.size())); Cartas.retrata(p, "minecraft:" + id.substring(2)); avisa(p, "premio.carta", Naipes.TODAS.get(id).nombre());
    }
    private static void avisa(ServerPlayer p, String c, String con) { CompoundTag t = new CompoundTag(); t.putString("que", "premio"); t.putString("c", c); t.putString("con", con); Hilo.a(p, Combate.QUE, t); }

    /** Lo que su Cuaderno muestra. Solo a quienes conocio. */
    static void cuenta(ServerPlayer p) { CompoundTag t = lee(p); t.putString("que", "visto"); CompoundTag cs = t.getCompound("c"); for (String k : cs.getAllKeys()) if (p.serverLevel().getEntity(Portador.numero(Integer.parseInt(k))) instanceof Portador s) { cs.getCompound(k).putInt("trato", trato(p, s)); cs.getCompound(k).putBoolean("cerca", true); } Hilo.a(p, Combate.QUE, t); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    /** Persona contra persona: la invitacion de L2 ya la aceptaron los dos. */
    public static void personas(ServerPlayer a, ServerPlayer b) { if (!PERSONAS) return; for (ServerPlayer x : new ServerPlayer[] {a, b}) { String f = Combate.falta(x); if (f != null) { di(a, "no." + f); di(b, "no." + f); return; } } Combate.empieza(a.serverLevel(), List.of(a), List.of(b)); }
    public static List<LivingEntity> cerca(ServerPlayer p) { return new ArrayList<>(p.serverLevel().getEntitiesOfClass(Portador.class, p.getBoundingBox().inflate(40))); }
}
