package com.codecinis.memoria;

import com.codecinis.aldeas.*;
import com.codecinis.core.memoria.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * La gente que recuerda. Hablar es agachado y con el boton de usar, como con un herrero. Y la prueba de la puerta: tres vecinos que ya
 * existian, un aprendiz, un guardia y una viajera. Solo llevan una sena; no cambian de oficio, y fuera de su rato hacen su vida.
 */
final class Vecinos {
    /** La prueba del aprendiz, el guardia y la viajera. En falso, la gente recuerda y conversa igual, pero no se le puede ensenar nada. */ static final boolean PUERTA = true;
    static final String SENA = "codecinis_memoria"; private static final int LEJOS = 96, PELIGRO = 14, DE = 11000, HASTA = 1000, SALE = 11300, ENTRA = 13800;
    /** Lo que uno de los tres hace ahora: ir a un punto, o ir por ese enemigo. */
    private static final class Va { Vec3 a; Mob m; double prisa = .5; Vec3 mira; long hasta; Escena e; int golpes, sin, espera; }
    private static final Map<UUID, Va> VAN = new HashMap<>(); private static final Map<Escena, Vec3[]> LUGAR = new WeakHashMap<>(); private static final Map<Escena, Long> VEZ = new WeakHashMap<>(); private static final Map<String, Integer> CHARLA = new HashMap<>();
    private Vecinos() { }
    static void olvida() { VAN.clear(); LUGAR.clear(); VEZ.clear(); CHARLA.clear(); }

    // ------------------------------------------------------------------ hablar

    private static Villager cerca(ServerPlayer p, int ser) { return p.serverLevel().getEntity(ser) instanceof Villager v && v.isAlive() && v.distanceToSqr(p) < 36 ? v : null; }
    private static void dice(ServerPlayer p, String clave, String... con) { CompoundTag t = new CompoundTag(); t.putString("que", "dice"); t.putString("c", clave); if (con.length > 0) { ListTag l = new ListTag(); for (String s : con) l.add(StringTag.valueOf(s)); t.put("a", l); } Hilo.a(p, "memoria", t); }
    private static void dice(ServerPlayer p, Cronica c, Pagina.Nota n) { CompoundTag t = Vista.nota(c, n); t.putString("que", "dice"); Hilo.a(p, "memoria", t); }
    /** Lo dice esa persona, con su nombre. */ private static void dice(ServerPlayer p, Villager v, String clave) { habla(p, v, List.of(new Voz.Frase("codecinis.vecino." + clave, List.of()))); }
    private static void habla(ServerPlayer p, Villager v, List<Voz.Frase> son) { Tratos.dicen(p, v, son.stream().map(x -> { CompoundTag t = new CompoundTag(); t.putString("c", x.clave()); if (!x.con().isEmpty()) { ListTag l = new ListTag(); for (String s : x.con()) l.add(StringTag.valueOf(s)); t.put("a", l); } return t; }).toList()); }
    static Voz.Boca boca(Villager v) { Persona x = Persona.de(v); return new Voz.Boca(x.rol(), x.como(), x.pasado()); }
    /** Un hecho, contado por quien lo vio o lo supo. El libro lo anota a su manera; aqui habla la persona. */
    private static void cuenta(ServerPlayer p, Villager v, Cronica c, Hecho h, int hoy) {
        UUID u = v.getUUID(), yo = p.getUUID(); Saber s = c.sabe(u, h.n); List<String> con = List.of(h.dato, h.sujetos.isEmpty() ? "" : c.nombre(h.sujetos.get(0)), c.nombre(h.quien)); String k = Memoria.clave(h, "o"), de = s == null || s.visto || s.fuente == null || s.fuente.equals(u) ? "" : c.nombre(s.fuente); boolean tuyo = h.sujetos.contains(yo);
        List<Voz.Frase> l = Voz.cuenta(boca(v), k.substring("codecinis.cronica.o.".length()), s != null && s.visto, h.sujetos.contains(u), tuyo, de, con, (int) (h.n + hoy)); if (l.isEmpty()) dice(p, c, new Pagina.Nota(hoy, Memoria.clave(h, tuyo ? "s" : "o"), con, u)); else habla(p, v, l);
    }
    private static void suena(Villager v, SoundEvent s) { v.level().playSound(null, v.blockPosition(), s, SoundSource.NEUTRAL, .9F, v.getVoicePitch()); }
    private static Escena cercana(ServerLevel l, Cronica c, BlockPos b) { for (Escena e : c.escenas) if (e.mundo.equals(l.dimension().location().toString()) && BlockPos.of(e.puerta).closerThan(b, LEJOS)) return e; return null; }

    /** Lo mira, y dice que se puede hacer con el. La rueda la dibuja el juego de quien pregunta. */
    static void habla(ServerPlayer p, int ser) { Villager v = cerca(p, ser); if (v != null && !v.isSleeping() && !v.isBaby() && com.codecinis.canciller.Posta.habla(p, v)) return; conversa(p, ser); }
    static void conversa(ServerPlayer p, int ser) {
        Villager v = cerca(p, ser); if (v == null) return; com.codecinis.aprende.Aprende.hizo(p, "habla"); Cronica c = Memoria.de(p.server); UUID u = v.getUUID(), yo = p.getUUID(); Memoria.llama(c, v); if (v.isSleeping()) { dice(p, v, "duerme"); return; } v.getLookControl().setLookAt(p); Escena e = c.escena(u), aqui = e != null ? e : cercana(p.serverLevel(), c, v.blockPosition()); int fe = c.lazo(u, yo, Lazo.CONFIANZA);
        ListTag l = new ListTag(); List<String> suyas = Tratos.suma(p, v); for (String s : suyas) l.add(StringTag.valueOf(s)); if (v.isBaby()) { if (l.isEmpty()) return; } else { if (!Tratos.aparta(p, v)) l.add(StringTag.valueOf("pregunta")); l.add(StringTag.valueOf("trato")); if (PUERTA && suyas.size() < 5 && !Tratos.aparta(p, v) && (aqui == null || e == null && aqui.sinAprendiz)) l.add(StringTag.valueOf("ensena")); if (e != null && u.equals(e.aprendiz) && e.puedePedir(c, yo)) { if (e.orden != Escena.PUERTA) l.add(StringTag.valueOf("puerta")); if (e.orden != Escena.GENTE) l.add(StringTag.valueOf("gente")); } if (e != null && u.equals(e.guardia) && e.ocurrio() && c.sabe(yo, e.salva) != null && c.sabe(u, e.salva) == null) l.add(StringTag.valueOf("cuenta")); for (String s : com.codecinis.canciller.Posta.suma(p, v)) l.add(StringTag.valueOf(s)); if (l.size() < 8) l.add(StringTag.valueOf("cronica")); } int siente = suyas.isEmpty() ? fe : Tratos.siente(p, v);
        CompoundTag t = new CompoundTag(); t.putString("que", "rueda"); t.putInt("ser", ser); t.putString("nombre", c.nombre(u)); t.putString("rol", e == null ? Tratos.rol(v) : e.rol(u)); t.putString("cara", siente <= -25 ? "mal" : siente < 0 ? "lejos" : siente >= 20 ? "bien" : "nada"); t.put("hay", l); Hilo.a(p, "memoria", t); suena(v, siente < 0 ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_AMBIENT);
    }

    static void di(ServerPlayer p, int ser, String cual) {
        Villager v = cerca(p, ser); if (v == null || v.isSleeping()) return; com.codecinis.aprende.Aprende.hizo(p, "pregunta"); Cronica c = Memoria.de(p.server); UUID u = v.getUUID(), yo = p.getUUID(); int hoy = Memoria.dia(p.server), fe = c.lazo(u, yo, Lazo.CONFIANZA); Memoria.llama(c, p); Memoria.llama(c, v); Escena e = c.escena(u); v.getLookControl().setLookAt(p);
        switch (cual) {
            case "pregunta" -> { if (fe <= -30) { no(p, v, "nohabla"); return; } pregunta(p, v, c, hoy); }
            case "trato" -> trato(p, v, c);
            case "reten", "repara", "pacto" -> { com.codecinis.canciller.Posta.pide(p, v, cual); return; }
            case "ensena" -> { if (!PUERTA) return; if (fe <= -30) { no(p, v, "nohabla"); return; } ensena(p, v, c, hoy); }
            case "puerta", "gente" -> { if (e == null || !u.equals(e.aprendiz)) return; if (e.pide(c, yo, cual.equals("puerta") ? Escena.PUERTA : Escena.GENTE, hoy)) { dice(p, v, "pedido." + cual); suena(v, SoundEvents.VILLAGER_YES); } }
            case "cuenta" -> { if (e == null || !u.equals(e.guardia) || c.sabe(yo, e.salva) == null || c.sabe(u, e.salva) != null) return; if (c.cuenta(yo, u, e.salva, hoy)) { c.siente(u, yo, Lazo.RESPETO, 8, e.salva, hoy); dice(p, v, "contado"); suena(v, SoundEvents.VILLAGER_YES); } else no(p, v, "nocree"); }
            // Lo demas es de la vida de cada quien: su oficio, su historia y su aldea.
            default -> { Tratos.di(p, v, cual); return; }
        }
        Vista.manda(p);
    }
    private static void no(ServerPlayer p, Villager v, String c) { dice(p, v, c); suena(v, SoundEvents.VILLAGER_NO); }
    /** Una cosa por vez: primero lo de la puerta, despues lo mas nuevo que quien pregunta no sepa. */
    private static void pregunta(ServerPlayer p, Villager v, Cronica c, int hoy) {
        UUID u = v.getUUID(), yo = p.getUUID(); for (Escena e : c.escenas) { long n = e.cuenta(c, u, yo); if (n == 0) { if (e.calla(c, u, yo)) { dice(p, v, "losotros"); suena(v, SoundEvents.VILLAGER_AMBIENT); return; } continue; } String k = e.oye(c, u, yo, n, hoy); if (k.isEmpty()) continue; habla(p, v, List.of(Voz.puerta(k, c.escena(u) == null ? "" : e.rol(u)))); suena(v, SoundEvents.VILLAGER_YES); return; }
        for (Hecho h : c.sabidos(u)) { if (c.sabe(yo, h.n) != null || deEscena(c, h) || !Memoria.cuenta(v, p, h.n)) continue; cuenta(p, v, c, h, hoy); suena(v, SoundEvents.VILLAGER_YES); return; }
        dice(p, v, "nada"); suena(v, SoundEvents.VILLAGER_AMBIENT);
    }
    /** El hecho de mas peso que ocurrio por aqui y que ese jugador no sabe. Quien es mayor lo sabe aunque nadie se lo haya contado a el. */
    static boolean relata(ServerPlayer p, Villager v) {
        Cronica c = Memoria.de(p.server); int hoy = Memoria.dia(p.server); String z = Lugares.clave(v.level(), v.blockPosition()); Hecho m = null; int gana = -1; for (Hecho h : c.hechos()) if (h.zona.equals(z) && !h.es(Hecho.INTIMO) && !deEscena(c, h) && c.sabe(p.getUUID(), h.n) == null) { int k = (h.es(Hecho.HITO) ? 100000 : 0) + h.dia; if (k > gana) { gana = k; m = h; } }
        if (m == null) return false; c.oye(v.getUUID(), m.n, hoy); if (!Memoria.cuenta(v, p, m.n)) return false; cuenta(p, v, c, m, hoy); Vista.manda(p); return true;
    }
    private static boolean deEscena(Cronica c, Hecho h) { return Set.of("ensena_puerta", "deja_puesto", "salva_viajera", "avisa_y_sale", "se_queda", "ordena_puerta", "ordena_gente").contains(h.tipo); }
    /** Lo que mas pesa entre los dos, y por que. */
    private static void trato(ServerPlayer p, Villager v, Cronica c) {
        Lazo l = c.lazo(v.getUUID(), p.getUUID()); int f = -1; if (l != null) for (int i = 0; i < Lazo.FACETAS; i++) if (l.valor[i] != 0 && (f < 0 || Math.abs(l.valor[i]) > Math.abs(l.valor[f]))) f = i; Voz.Boca b = boca(v); if (f < 0) { habla(p, v, List.of(Voz.siente(b, "", true))); return; } List<Voz.Frase> q = new ArrayList<>(List.of(Voz.siente(b, Memoria.Faceta.values()[f].name().toLowerCase(Locale.ROOT), l.valor[f] > 0))); if (!l.porque[f].isEmpty()) q.add(new Voz.Frase("codecinis.vecino.porque." + l.porque[f], List.of())); habla(p, v, q); suena(v, l.valor[f] > 0 == (f != Lazo.TEMOR) ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO);
    }
    /** Charlaron entre ellos: uno le cuenta al otro lo ultimo que el otro no sabe. Una vez al dia por pareja. */
    static void charlan(Villager a, Villager b) {
        var s = a.getServer(); if (s == null) return; Cronica c = Memoria.de(s); int hoy = Memoria.dia(s); String k = a.getUUID().compareTo(b.getUUID()) < 0 ? a.getUUID() + "|" + b.getUUID() : b.getUUID() + "|" + a.getUUID(); Integer ya = CHARLA.get(k); if (ya != null && ya == hoy) return; if (CHARLA.size() > 256) CHARLA.clear(); CHARLA.put(k, hoy);
        for (int i = 0; i < 2; i++) { Villager x = i == 0 ? a : b, y = i == 0 ? b : a; for (Hecho h : c.sabidos(x.getUUID())) if (!deEscena(c, h) && c.sabe(y.getUUID(), h.n) == null && Memoria.cuenta(x, y, h.n)) { Tratos.supo(y, h); return; } }
    }

    // ------------------------------------------------------------------ ensenar

    private static void ensena(ServerPlayer p, Villager v, Cronica c, int hoy) {
        ServerLevel l = p.serverLevel(); c.escenas.removeIf(e -> e.sinAprendiz && e.mundo.equals(l.dimension().location().toString()) && BlockPos.of(e.puerta).closerThan(v.blockPosition(), LEJOS)); if (c.escena(v.getUUID()) != null || cercana(l, c, v.blockPosition()) != null) { no(p, v, "yahay"); return; } BlockPos o = v.blockPosition(), b = null; double cerca = 1e9;
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-20, -5, -20), o.offset(20, 5, 20))) { if (!com.codecinis.mas.Cargado.esta(l, q)) continue; BlockState s = l.getBlockState(q); if (!s.is(BlockTags.WOODEN_DOORS) || !s.hasProperty(DoorBlock.HALF) || s.getValue(DoorBlock.HALF) != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) continue; double d = q.distSqr(o); if (d < cerca && afuera(l, q) != null) { cerca = d; b = q.immutable(); } } if (b == null) { no(p, v, "sinpuerta"); return; }
        final BlockPos puerta = b; List<Villager> otros = new ArrayList<>(l.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(48, 24, 48), q -> q != v && q.isAlive() && !q.isBaby())); if (otros.size() < 2) { no(p, v, "pocos"); return; }
        // El guardia es el que ya anda cerca de la puerta; la viajera, la que anda mas lejos.
        otros.sort(Comparator.comparingDouble((Villager q) -> q.distanceToSqr(Vec3.atCenterOf(puerta)) - (es(q, true) ? 100 : 0))); Villager g = otros.remove(0); otros.sort(Comparator.comparingDouble((Villager q) -> -q.distanceToSqr(Vec3.atCenterOf(puerta)) - (es(q, false) ? 1600 : 0) - (q.getVillagerData().getProfession() == VillagerProfession.NONE ? 100 : 0))); Villager w = otros.get(0);
        Escena e = Escena.ensena(c, new Escena(Lugares.clave(l, b), l.dimension().location().toString(), b.asLong(), v.getUUID(), g.getUUID(), w.getUUID(), p.getUUID(), hoy), hoy); if (e == null) return;
        for (Villager q : List.of(v, g, w)) { Memoria.llama(c, q); CompoundTag t = new CompoundTag(); t.putString("rol", e.rol(q.getUUID())); t.putLong("puerta", e.puerta); q.getPersistentData().put(SENA, t); }
        Va va = new Va(); va.e = e; va.a = lugares(l, e)[0]; va.mira = Vec3.atCenterOf(b); va.hasta = l.getGameTime() + 240; manda(v, va); dice(p, v, "ensenado"); suena(v, SoundEvents.VILLAGER_YES);
    }
    /** Hay gente de otro mod con cuerpo de hombre o de mujer. Si se sabe, el guardia y la viajera calzan con su nombre. */
    private static boolean es(Villager v, boolean guardia) { String k = EntityType.getKey(v.getType()).getPath(); return k.contains("female") ? !guardia : k.contains("male") && guardia; }
    /** Hacia que lado de la puerta queda la calle: el que ve el cielo. */
    private static Direction afuera(ServerLevel l, BlockPos b) { Direction d = l.getBlockState(b).getValue(DoorBlock.FACING); for (Direction q : new Direction[] {d.getOpposite(), d}) for (int i = 1; i <= 2; i++) if (l.canSeeSky(b.relative(q, i).above()) && pisa(l, b.relative(q, i)) != null) return q; return null; }
    private static BlockPos pisa(ServerLevel l, BlockPos b) { for (int y : new int[] {0, 1, -1, 2, -2, 3, -3}) { BlockPos q = b.above(y); if (com.codecinis.mas.Cargado.esta(l, q) && l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getFluidState(q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP)) return q; } return null; }
    /** El puesto, el del guardia y por donde pasea la viajera: al otro lado de la casa, donde desde la puerta no se ve. */
    private static Vec3[] lugares(ServerLevel l, Escena e) {
        Vec3[] r = LUGAR.get(e); if (r != null) return r; BlockPos b = BlockPos.of(e.puerta); if (!com.codecinis.mas.Cargado.esta(l, b)) return new Vec3[3]; Direction d = l.getBlockState(b).getBlock() instanceof DoorBlock ? afuera(l, b) : null; if (d == null) d = Direction.NORTH; r = new Vec3[3]; BlockPos a = pisa(l, b.relative(d, 1)), g = null, w = null; if (a == null) a = b; for (int i = 4; i > 1 && g == null; i--) for (int k : new int[] {0, 1, -1}) if (g == null) g = pisa(l, b.relative(d, i).relative(d.getClockWise(), k)); if (g == null) g = a;
        Vec3 ojos = Vec3.atBottomCenterOf(g).add(0, 1.6, 0); for (int i = 0; i < 64 && w == null; i++) { double x = i * 2.399, k = 11 + i % 8; BlockPos q = pisa(l, BlockPos.containing(b.getX() + .5 + Math.cos(x) * k, b.getY(), b.getZ() + .5 + Math.sin(x) * k)); if (q == null || !l.canSeeSky(q)) continue; boolean tapa = l.clip(new net.minecraft.world.level.ClipContext(ojos, Vec3.atBottomCenterOf(q).add(0, 1.6, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, null)).getType() == net.minecraft.world.phys.HitResult.Type.BLOCK; if (tapa || i > 44) w = q; }
        r[0] = Vec3.atBottomCenterOf(a); r[1] = Vec3.atBottomCenterOf(g); r[2] = Vec3.atBottomCenterOf(w == null ? g : w); LUGAR.put(e, r); return r;
    }

    // ------------------------------------------------------------------ una vez por segundo, si alguien esta cerca

    static void alPasar(ServerPlayer p, Cronica c) { if (!PUERTA || c.escenas.isEmpty()) return; long t = p.level().getGameTime(); for (Escena e : List.copyOf(c.escenas)) { if (!e.mundo.equals(p.level().dimension().location().toString()) || !BlockPos.of(e.puerta).closerThan(p.blockPosition(), LEJOS) || t - VEZ.getOrDefault(e, -99L) < 15) continue; VEZ.put(e, t); pasa(p.serverLevel(), c, e, t); } }
    private static Villager vive(ServerLevel l, UUID u) { return l.getEntity(u) instanceof Villager v && v.isAlive() ? v : null; }
    private static void pasa(ServerLevel l, Cronica c, Escena e, long t) {
        Villager a = vive(l, e.aprendiz), g = vive(l, e.guardia), w = vive(l, e.viajera); if (a == null) return; int hoy = Memoria.dia(l.getServer()), h = (int) (l.getDayTime() % 24000); Va va = VAN.get(e.aprendiz); if (va != null && va.m != null) { if (va.m.isAlive() && t < va.hasta) return; VAN.remove(e.aprendiz); va = null; } Vec3[] s = lugares(l, e); if (s[0] == null) return; boolean turno = h >= DE || h < HASTA, espera = turno && hoy > e.dia;
        if (espera && w != null && (e.sale(hoy) || e.aguanta(hoy))) { Mob m = peligro(l, w); if (m != null) { if (e.aguanta(hoy)) { e.queda(c, hoy); aguanta(w); w.getLookControl().setLookAt(m); avisa(l, e, "quedo"); } else { va = new Va(); va.e = e; va.m = m; va.prisa = .95; va.hasta = t + 400; a.stopSleeping(); w.stopSleeping(); aguanta(w); manda(a, va); suena(a, SoundEvents.VILLAGER_NO); return; } } }
        if (espera) { manda(a, ir(e, s[0], l, t, .5)); if (g != null && !e.ocurrio()) manda(g, ir(e, s[1], l, t, .5)); }
        // Al atardecer, la viajera da una vuelta por afuera. Solo hasta que pase lo que tiene que pasar.
        if (w != null && !e.ocurrio() && hoy > e.dia && h >= SALE && h < ENTRA) manda(w, ir(e, s[2], l, t, .5));
    }
    /** Mientras dura el peligro aguanta mas: esto cuenta algo, no cobra una vida. */ private static void aguanta(Villager w) { w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false)); }
    private static Va ir(Escena e, Vec3 a, ServerLevel l, long t, double prisa) { Va v = new Va(); v.e = e; v.a = a; v.prisa = prisa; v.hasta = t + 40; v.mira = a.add(a.subtract(Vec3.atBottomCenterOf(BlockPos.of(e.puerta))).normalize().scale(6)).add(0, 1.4, 0); return v; }
    private static void manda(Villager v, Va va) { Va q = VAN.get(v.getUUID()); if (q != null && q.m == null && va.m == null && q.a != null && q.a.equals(va.a)) { q.hasta = Math.max(q.hasta, va.hasta); } else VAN.put(v.getUUID(), va); if (v.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Puesto)) v.goalSelector.addGoal(0, new Puesto(v)); if (v.isSleeping()) v.stopSleeping(); }
    /** Un enemigo comun que va por ella o la tiene a la vista. Ni jefes, ni los que revientan, ni criaturas de otros mods. */
    private static Mob peligro(ServerLevel l, Villager w) { Mob m = null; double d = 1e9; for (Mob q : l.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(PELIGRO, 6, PELIGRO), x -> x instanceof Enemy && x.isAlive() && !(x instanceof Creeper) && !(x instanceof NeutralMob n && !n.isAngry()) && x.getMaxHealth() <= 40 && EntityType.getKey(x.getType()).getNamespace().equals("minecraft"))) if ((q.getTarget() == w || q.hasLineOfSight(w)) && q.distanceToSqr(w) < d) { d = q.distanceToSqr(w); m = q; } return m; }
    private static void avisa(ServerLevel l, Escena e, String que) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(e.maestro); if (p != null && p.level() == l && BlockPos.of(e.puerta).closerThan(p.blockPosition(), LEJOS)) dice(p, "codecinis.cronica.n." + que); }

    /** Llego hasta el enemigo y le pego: recien ahi paso. Se mira quien lo vio en este instante. */
    private static void llego(Villager a, Va va) {
        ServerLevel l = (ServerLevel) a.level(); Cronica c = Memoria.de(l.getServer()); Escena e = va.e; int hoy = Memoria.dia(l.getServer()); if (e.ultimo == hoy) return; Villager g = vive(l, e.guardia), w = vive(l, e.viajera); boolean primera = !e.ocurrio(), ve = g != null && !g.isSleeping() && g.distanceToSqr(Vec3.atCenterOf(BlockPos.of(e.puerta))) < 24 * 24; if (primera) e.alaVista = g != null && w != null && g.hasLineOfSight(w);
        Set<UUID> t = new LinkedHashSet<>(); for (Entity q : Memoria.testigos(w == null ? a : w, a)) { t.add(q.getUUID()); Memoria.llama(c, q); } for (ServerPlayer p : l.players()) if (!p.isSpectator() && p.distanceToSqr(a) < 32 * 32 && p.hasLineOfSight(a)) t.add(p.getUUID()); e.rescata(c, hoy, ve, t);
        if (!primera) avisa(l, e, "aviso"); else for (ServerPlayer p : l.players()) if (t.contains(p.getUUID())) { dice(p, "codecinis.cronica.n." + (e.alaVista ? "viste.v" : "viste")); Vista.manda(p); }
    }

    /** El cuerpo de lo anterior. Mientras tiene algo que hacer manda sobre sus costumbres; si no, no esta. */
    private static final class Puesto extends Goal {
        private final Villager v; Puesto(Villager v) { this.v = v; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }
        private Va va() { Va q = VAN.get(v.getUUID()); if (q != null && v.level().getGameTime() > q.hasta) { VAN.remove(v.getUUID()); return null; } return q; }
        @Override public boolean canUse() { return !v.isTrading() && !v.isPassenger() && va() != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { v.getNavigation().stop(); }
        @Override public void tick() {
            Va q = va(); if (q == null) return; var b = v.getBrain(); b.eraseMemory(MemoryModuleType.WALK_TARGET); if (q.m != null) { b.eraseMemory(MemoryModuleType.NEAREST_HOSTILE); b.eraseMemory(MemoryModuleType.HURT_BY); b.eraseMemory(MemoryModuleType.HURT_BY_ENTITY); if (b.isActive(Activity.PANIC)) b.setActiveActivityIfPossible(Activity.IDLE); }
            if (q.m == null) { if (q.a == null) return; double d = v.distanceToSqr(q.a); if (d > 1.7) { if (--q.sin <= 0 || v.getNavigation().isDone() && q.sin < 8) { q.sin = 12; v.getNavigation().moveTo(q.a.x, q.a.y, q.a.z, q.prisa); } } else { v.getNavigation().stop(); if (q.mira != null) v.getLookControl().setLookAt(q.mira); } return; }
            Mob m = q.m; if (!m.isAlive()) { VAN.remove(v.getUUID()); return; } v.getLookControl().setLookAt(m, 30, 30); if (--q.sin <= 0) { q.sin = 6; v.getNavigation().moveTo(m, q.prisa); } if (q.espera > 0) q.espera--; if (v.distanceToSqr(m) > 5.5 || q.espera > 0) return;
            q.espera = 14; v.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); if (q.golpes++ == 0) { v.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 260, 2, false, false)); llego(v, q); } DamageSource s = v.damageSources().mobAttack(v); m.hurt(s, 5); m.knockback(.7, v.getX() - m.getX(), v.getZ() - m.getZ()); m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false)); v.level().playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.NEUTRAL, .8F, 1);
            if (q.golpes >= 6) { m.setTarget(null); VAN.remove(v.getUUID()); }
        }
    }

    // ------------------------------------------------------------------ cuando falta alguien, y lo que se ve en el libro

    /** Antes de que pase, sin uno de los tres no hay prueba y se puede ensenar a otro. Despues, lo que sabia lo cuentan los demas. */
    static void falta(Villager v) {
        if (!(v.level() instanceof ServerLevel l)) return; Cronica c = Memoria.de(l.getServer()); Escena e = c.escena(v.getUUID()); if (e == null) return; VAN.remove(v.getUUID()); if (e.ocurrio() && (!v.getUUID().equals(e.aprendiz) || e.sabe(c, e.maestro) != Escena.TODO)) { if (v.getUUID().equals(e.aprendiz)) { e.sinAprendiz = true; Hecho q = c.hecho(e.ensena); if (q != null) q.marcas &= ~Hecho.PENDIENTE; } else e.falta = true; c.cambio(); return; }
        int hoy = Memoria.dia(l.getServer()); Hecho h = c.hecho(e.ensena); if (h != null) h.marcas &= ~Hecho.PENDIENTE; if (!e.ocurrio()) { c.nota(e.maestro, e.asunto(), e.lugar, new Pagina.Nota(hoy, "codecinis.cronica.n.sinuno", List.of(), null)).abierta = false; } c.escenas.remove(e); c.cambio();
    }
    /** Donde anda cada uno de los tres, si se esta en esa aldea. */
    static void cuenta(ServerPlayer p, Cronica c, CompoundTag t) {
        Escena e = cercana(p.serverLevel(), c, p.blockPosition()); if (e == null) return; ListTag l = new ListTag(); for (UUID u : new UUID[] {e.aprendiz, e.guardia, e.viajera}) { CompoundTag q = new CompoundTag(); q.putString("rol", e.rol(u)); q.putString("nombre", c.nombre(u)); Villager v = vive(p.serverLevel(), u); q.putBoolean("esta", v != null); if (v != null) { q.putInt("x", v.getBlockX()); q.putInt("z", v.getBlockZ()); } l.add(q); } t.put("gente", l); t.putInt("orden", e.orden); t.putBoolean("mia", e.maestro.equals(p.getUUID())); t.putInt("va", e.ocurrio() ? e.sabe(c, p.getUUID()) : -1);
    }
    /** Para probar: como va la puerta mas cercana, en una linea. */
    static String estado(ServerPlayer p) { Cronica c = Memoria.de(p.server); Escena e = cercana(p.serverLevel(), c, p.blockPosition()); if (e == null) return "sin escena"; ServerLevel l = p.serverLevel(); StringBuilder b = new StringBuilder("puerta " + BlockPos.of(e.puerta).toShortString() + " dia " + e.dia + " hoy " + Memoria.dia(p.server) + " orden " + e.orden + " ultimo " + e.ultimo + " ocurrio " + e.ocurrio() + " sabe " + e.sabe(c, p.getUUID()) + " alaVista " + e.alaVista); for (UUID u : new UUID[] {e.aprendiz, e.guardia, e.viajera}) { Villager v = vive(l, u); b.append(" | ").append(e.rol(u)).append(' ').append(c.nombre(u)).append(v == null ? " no esta" : " a " + (int) Math.sqrt(v.distanceToSqr(Vec3.atCenterOf(BlockPos.of(e.puerta)))) + " de la puerta, vida " + v.getHealth() + (VAN.containsKey(u) ? VAN.get(u).m != null ? " pelea" : " va" : "")); } return b.toString(); }
    static UUID quien(ServerPlayer p, String rol) { Escena e = cercana(p.serverLevel(), Memoria.de(p.server), p.blockPosition()); return e == null ? null : rol.equals("aprendiz") ? e.aprendiz : rol.equals("guardia") ? e.guardia : e.viajera; }
}
