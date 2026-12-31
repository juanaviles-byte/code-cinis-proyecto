package com.codecinis.pulso;

import com.codecinis.core.lugares.Zona;
import com.codecinis.core.pulso.*;
import com.codecinis.core.pulso.Taza.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.items.*;
import org.jetbrains.annotations.Nullable;

/**
 * Los Cuencos del mundo y los hilos que sostienen. Viven en un solo archivo y no en cada bloque: asi los corazones prestados se
 * saben aunque el lugar no este cargado. Obran una vez por segundo, y solo si hay alguien cerca.
 */
public final class Cuencos extends SavedData {
    private static final String ARCHIVO = "codecinis_cuencos"; private static final int CERCA = 40;
    record Sitio(String mundo, BlockPos b) { }
    static final class Uno { UUID dueno; final Taza t = new Taza(); long obro; }
    final Map<Sitio, Uno> todos = new LinkedHashMap<>();

    static Cuencos de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Cuencos::lee, Cuencos::new, ARCHIVO); }
    private static Cuencos lee(CompoundTag n) {
        Cuencos c = new Cuencos(); for (Tag x : n.getList("c", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; if (!q.hasUUID("de")) continue; Uno u = new Uno(); u.dueno = q.getUUID("de"); u.t.etapa = q.getInt("e"); u.t.amaneceres = q.getInt("a"); u.t.dia = q.getInt("d"); for (Tag y : q.getList("h", Tag.TAG_COMPOUND)) { CompoundTag h = (CompoundTag) y; Atadura a = new Atadura(Lazo.de(h.getInt("l")), h.getInt("x"), h.getInt("y"), h.getInt("z"), h.getBoolean("p")); a.prestado = h.getBoolean("c"); u.t.hilos.add(a); } c.todos.put(new Sitio(q.getString("m"), BlockPos.of(q.getLong("b"))), u); } return c;
    }
    @Override public CompoundTag save(CompoundTag n) {
        ListTag l = new ListTag(); todos.forEach((s, u) -> { CompoundTag q = new CompoundTag(); q.putString("m", s.mundo); q.putLong("b", s.b.asLong()); q.putUUID("de", u.dueno); q.putInt("e", u.t.etapa); q.putInt("a", u.t.amaneceres); q.putInt("d", u.t.dia); ListTag h = new ListTag(); for (Atadura a : u.t.hilos) { CompoundTag y = new CompoundTag(); y.putInt("l", a.lazo.ordinal()); y.putInt("x", a.x); y.putInt("y", a.y); y.putInt("z", a.z); y.putBoolean("p", a.prendido); y.putBoolean("c", a.prestado); h.add(y); } q.put("h", h); l.add(q); }); n.put("c", l); return n;
    }
    static String mundo(Level l) { return l.dimension().location().toString(); }
    @Nullable private static Uno en(Level l, BlockPos b) { return l.getServer() == null ? null : de(l.getServer()).todos.get(new Sitio(mundo(l), b)); }
    /** Medios corazones de ese jugador que esperan en algun Cuenco. */
    static int presta(ServerPlayer p) { int n = 0; for (Uno u : de(p.server).todos.values()) if (u.dueno.equals(p.getUUID())) n += u.t.presta() * Fondo.LAZO; return n; }
    static ListTag suyos(ServerPlayer p) { ListTag l = new ListTag(); de(p.server).todos.forEach((s, u) -> { if (u.dueno.equals(p.getUUID())) l.add(cuenta(s, u)); }); return l; }
    private static CompoundTag cuenta(Sitio s, Uno u) { CompoundTag q = new CompoundTag(); q.putString("m", s.mundo); q.putLong("b", s.b.asLong()); q.putInt("e", u.t.etapa); q.putInt("a", u.t.amaneceres); int[] h = new int[u.t.hilos.size() * 5]; int i = 0; for (Atadura a : u.t.hilos) { h[i++] = a.lazo.ordinal(); h[i++] = a.x; h[i++] = a.y; h[i++] = a.z; h[i++] = a.prendido ? 1 : 0; } q.putIntArray("h", h); return q; }

    // ------------------------------------------------------------------ poner, sacar, atar

    static void pone(ServerPlayer p, BlockPos b, BlockState s) { Cuencos c = de(p.server); Uno u = new Uno(); u.dueno = p.getUUID(); u.t.etapa = s.getValue(Cuenco.ETAPA); u.t.amaneceres = s.getValue(Cuenco.CUENTA); u.t.dia = Memoria.dia(p.server); c.todos.put(new Sitio(mundo(p.level()), b.immutable()), u); c.setDirty(); Pulso.cuenta(p); }
    /** Uno que estaba ahi desde antes pasa a ser de quien le tiende el primer hilo. */
    private static Uno toma(ServerPlayer p, BlockPos b) { Uno u = en(p.level(), b); if (u == null) { pone(p, b, p.level().getBlockState(b)); u = en(p.level(), b); } return u; }
    static void quita(Level l, BlockPos b) {
        Cuencos c = de(l.getServer()); Uno u = c.todos.remove(new Sitio(mundo(l), b)); Set<UUID> toca = new HashSet<>(); if (u != null) toca.add(u.dueno);
        // Las puertas que llegaban aqui se sueltan tambien, y sus corazones vuelven.
        c.todos.forEach((s, x) -> { if (s.mundo.equals(mundo(l)) && x.t.hilos.removeIf(a -> a.lazo == Lazo.PUERTA && a.x == b.getX() && a.y == b.getY() && a.z == b.getZ())) toca.add(x.dueno); }); c.setDirty();
        for (UUID q : toca) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(q); if (p != null) { Pulso.aplica(p); Pulso.cuenta(p); } }
    }
    /** Que lazo sale de ahi. Nulo si ese hilo no tiene de que tirar. */
    @Nullable static Lazo lazo(Level l, BlockPos b, BlockState s) {
        Block k = s.getBlock(); if (k instanceof Cuenco) return Lazo.PUERTA; if (k instanceof FarmBlock || k instanceof CropBlock || k instanceof NetherWartBlock || k instanceof SoulSandBlock) return Lazo.HUERTA; if (k instanceof FenceBlock || k instanceof FenceGateBlock || k instanceof HayBlock) return Lazo.CORRAL; if (k instanceof BedBlock) return Lazo.CAMA;
        BlockEntity e = l.getBlockEntity(b); if (e != null && e.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent() && !(k instanceof AbstractFurnaceBlock) && !(k instanceof CampfireBlock)) return Lazo.MANO; return s.getLightEmission(l, b) > 0 ? Lazo.VIGILIA : null;
    }
    /** Nulo si quedo atado; si no, por que no. */
    @Nullable static String ata(ServerPlayer p, BlockPos desde, BlockPos b, @Nullable Lazo z) {
        if (!(com.codecinis.mas.Cargado.esta(p.level(), desde) ? p.level().getBlockState(desde).getBlock() instanceof Cuenco : en(p.level(), desde) != null)) return "sincuenco"; if (z == null) return "nada"; Uno u = toma(p, desde); if (!u.dueno.equals(p.getUUID())) return "ajeno"; String no = u.t.falta(z, Math.sqrt(desde.distSqr(b))); if (no != null) return no; if (!Pulso.alcanza(p, Fondo.LAZO)) return "corazon";
        if (z == Lazo.CAMA) { BlockState s = p.level().getBlockState(b); if (s.getValue(BedBlock.PART) == BedPart.FOOT) b = b.relative(s.getValue(BedBlock.FACING)); } if (z == Lazo.PUERTA) toma(p, b);
        u.t.dia = Memoria.dia(p.server); u.t.ata(z, b.getX(), b.getY(), b.getZ()); de(p.server).setDirty(); Pulso.aplica(p); Pulso.cuenta(p); return null;
    }
    static void suelta(ServerPlayer p, long cuenco, int lazo) { for (var e : de(p.server).todos.entrySet()) if (e.getKey().b.asLong() == cuenco && e.getValue().dueno.equals(p.getUUID()) && e.getValue().t.hilos.removeIf(a -> a.lazo.ordinal() == lazo)) { de(p.server).setDirty(); Pulso.aplica(p); Pulso.suena(p, SoundEvents.WOOL_BREAK, .8F, 1.2F); return; } }
    /** El ultimo hilo que se tendio en ese Cuenco, ya suelto. */
    @Nullable static Atadura saca(ServerPlayer p, BlockPos b) { Uno u = en(p.level(), b); if (u == null || !u.dueno.equals(p.getUUID()) || u.t.hilos.isEmpty()) return null; Atadura a = u.t.hilos.remove(u.t.hilos.size() - 1); de(p.server).setDirty(); Pulso.aplica(p); Pulso.cuenta(p); return a; }
    /** El eco vuelve a encender uno que se apago. */
    @Nullable static String enciende(ServerPlayer p, BlockPos b) {
        Uno u = en(p.level(), b); if (u == null || !u.dueno.equals(p.getUUID())) return "ajeno"; for (Atadura a : u.t.hilos) if (!a.prendido) { if (!Pulso.alcanza(p, Fondo.LAZO + Fondo.HECHIZO)) return "corazon"; a.prendido = a.prestado = true; de(p.server).setDirty(); Pulso.aplica(p); Pulso.di(p, "lazo.vuelve"); return null; } return "encendido";
    }
    /** Salvo a alguien con el pulso: lo recuerda el Cuenco suyo que este mas cerca y ya responda. */
    static boolean recuerda(ServerPlayer p) {
        Uno m = null; Sitio en = null; double d = Double.MAX_VALUE; for (var e : de(p.server).todos.entrySet()) if (e.getValue().dueno.equals(p.getUUID()) && e.getValue().t.etapa == Taza.RESPONDE) { double q = e.getKey().mundo.equals(mundo(p.level())) ? e.getKey().b.distSqr(p.blockPosition()) : 1e12; if (q < d) { d = q; m = e.getValue(); en = e.getKey(); } }
        if (m == null || !m.t.recuerda()) return false; de(p.server).setDirty(); muestra(p.server, en, m); Pulso.di(p, "etapa.2"); Pulso.cuenta(p); return true;
    }
    /** Como esta: su etapa, cuantos hilos sostiene de los que caben, y si espera un amanecer mas. */
    static void dice(ServerPlayer p, BlockPos b, BlockState s) { Uno u = en(p.level(), b); if (u == null) { Pulso.di(p, "etapa." + s.getValue(Cuenco.ETAPA)); return; } if (!u.dueno.equals(p.getUUID())) { Pulso.di(p, "lazo.no.ajeno"); return; } Pulso.di(p, "cuenco." + u.t.etapa, u.t.hilos.size(), u.t.caben(), u.t.amaneceres); }
    /** Lo que se ve en el bloque sigue a lo anotado. Si no esta cargado, se pone al dia cuando alguien llegue. */
    private static void muestra(MinecraftServer s, Sitio q, Uno u) { for (ServerLevel l : s.getAllLevels()) if (mundo(l).equals(q.mundo) && com.codecinis.mas.Cargado.esta(l, q.b)) { BlockState b = l.getBlockState(q.b); if (b.getBlock() instanceof Cuenco && (b.getValue(Cuenco.ETAPA) != u.t.etapa || b.getValue(Cuenco.CUENTA) != Math.min(2, u.t.amaneceres))) l.setBlock(q.b, b.setValue(Cuenco.ETAPA, u.t.etapa).setValue(Cuenco.CUENTA, Math.min(2, u.t.amaneceres)), 3); } }

    // ------------------------------------------------------------------ amanecer

    /** Los corazones de ayer vuelven y cada lazo pide el de hoy. Si no alcanza, ese hilo se apaga y espera. */
    static void alDia(ServerPlayer p) {
        Cuencos c = de(p.server); int hoy = Memoria.dia(p.server); boolean algo = false; int apagados = 0;
        for (var e : c.todos.entrySet()) { Uno u = e.getValue(); if (!u.dueno.equals(p.getUUID()) || u.t.dia == hoy) continue; if (u.t.hilos.isEmpty()) { u.t.dia = hoy; u.t.amaneceres = 0; continue; }
            int antes = u.t.etapa, eran = 0; for (Atadura a : u.t.hilos) if (a.prendido) eran++; for (Atadura a : u.t.hilos) a.prestado = false; Pulso.aplica(p); int van = u.t.amanece(hoy, Fondo.libres(p.getMaxHealth()) / Fondo.LAZO); apagados += eran - van; Pulso.aplica(p); algo = true; muestra(p.server, e.getKey(), u); if (u.t.etapa > antes) Pulso.di(p, "etapa.1");
            // Un huerto o un corral que alguien sostiene cuenta como cuidar ese lugar.
            for (Atadura a : u.t.hilos) if (a.prendido && (a.lazo == Lazo.HUERTA || a.lazo == Lazo.CORRAL) && e.getKey().mundo.equals(mundo(p.server.overworld()))) { Lugares l = Lugares.de(p.server); Zona z = l.zona(Lugares.clave(p.server.overworld(), new BlockPos(a.x, a.y, a.z))); z.cuida(hoy, a.x, a.y, a.z, Zona.CUENTA); l.setDirty(); break; }
        }
        if (algo) { c.setDirty(); Pulso.cuenta(p); if (apagados > 0) Pulso.di(p, "lazo.apaga"); }
    }

    // ------------------------------------------------------------------ una vez por segundo, si hay alguien cerca

    static void pasa(ServerPlayer p) {
        Cuencos c = de(p.server); if (c.todos.isEmpty()) return; alDia(p); ServerLevel l = p.serverLevel(); String m = mundo(l); long h = l.getGameTime(); ListTag cerca = new ListTag(); int hash = 1; boolean conoce = Pulso.tiene(p);
        for (var e : c.todos.entrySet()) { Sitio s = e.getKey(); Uno u = e.getValue(); if (!s.mundo.equals(m) || s.b.distSqr(p.blockPosition()) > CERCA * CERCA || !com.codecinis.mas.Cargado.esta(l, s.b)) continue; if (conoce) { cerca.add(cuenta(s, u)); hash = hash * 31 + cerca.getCompound(cerca.size() - 1).hashCode(); } if (h - u.obro < 15 && h >= u.obro) continue; u.obro = h; muestra(p.server, s, u); for (Atadura a : u.t.hilos) if (a.prendido) obra(l, s.b, a); }
        Pulso.V v = Pulso.de(p); if (hash != v.hashTazas) { v.hashTazas = hash; CompoundTag t = new CompoundTag(); t.put("c", cerca); Hilo.a(p, "pulso_tazas", t); }
    }
    private static void obra(ServerLevel l, BlockPos cuenco, Atadura a) {
        BlockPos b = new BlockPos(a.x, a.y, a.z); if (!com.codecinis.mas.Cargado.esta(l, b)) return;
        switch (a.lazo) {
            // Prueba unos pocos lugares al azar en vez de mirarlos todos: un huerto entero se junta en cosa de un minuto.
            case HUERTA -> { for (int i = 0; i < 6; i++) { BlockPos q = b.offset(l.random.nextInt(Taza.HUERTA * 2 + 1) - Taza.HUERTA, l.random.nextInt(3) - 1, l.random.nextInt(Taza.HUERTA * 2 + 1) - Taza.HUERTA); BlockState s = com.codecinis.mas.Cargado.esta(l, q) ? l.getBlockState(q) : Blocks.AIR.defaultBlockState(); if (s.getBlock() instanceof CropBlock k && k.isMaxAge(s) || s.getBlock() instanceof NetherWartBlock && s.getValue(NetherWartBlock.AGE) == 3) cosecha(l, cuenco, q, s); } }
            case CORRAL -> { for (Animal q : l.getEntitiesOfClass(Animal.class, new AABB(b).inflate(Taza.CORRAL, 4, Taza.CORRAL), q -> q.isBaby() && q.isAlive())) q.setAge(Math.min(0, q.getAge() + 40)); }
            case MANO -> { BlockEntity e = l.getBlockEntity(b); IItemHandler c = e == null ? null : e.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null); if (c == null) return; int n = 0; for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(Taza.MANO, 4, Taza.MANO), i -> i.isAlive() && !i.hasPickUpDelay() && i.getAge() > 60)) { ItemStack s = i.getItem(), queda = ItemHandlerHelper.insertItemStacked(c, s.copy(), false); if (queda.getCount() == s.getCount()) continue; if (queda.isEmpty()) i.discard(); else i.setItem(queda); if (++n >= 8) break; } if (n > 0) l.playSound(null, b, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, .4F, 1.3F); }
            default -> { }
        }
    }
    /** Corta lo maduro, guarda una semilla para volver a plantar y deja el resto junto al Cuenco. */
    private static void cosecha(ServerLevel l, BlockPos cuenco, BlockPos q, BlockState s) {
        List<ItemStack> sale = new ArrayList<>(Block.getDrops(s, l, q, null)); ItemStack semilla = s.getBlock().getCloneItemStack(l, q, s); boolean pago = false; for (ItemStack i : sale) if (!pago && i.is(semilla.getItem())) { i.shrink(1); pago = true; }
        l.setBlock(q, s.getBlock() instanceof CropBlock k ? k.getStateForAge(0) : s.setValue(NetherWartBlock.AGE, 0), 2); for (ItemStack i : sale) if (!i.isEmpty()) Block.popResource(l, cuenco.above(), i); l.playSound(null, q, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, .5F, 1);
    }
    /** De un lado al otro. Primero se comprueba que el otro siga ahi. */
    static boolean viaja(ServerPlayer p, BlockPos b) {
        BlockPos va = null; for (var e : de(p.server).todos.entrySet()) if (e.getKey().mundo.equals(mundo(p.level())) && e.getValue().dueno.equals(p.getUUID())) for (Atadura a : e.getValue().t.hilos) if (a.lazo == Lazo.PUERTA && a.prendido) { BlockPos o = new BlockPos(a.x, a.y, a.z); if (e.getKey().b.equals(b)) va = o; else if (o.equals(b) && va == null) va = e.getKey().b; } if (va == null) return false;
        if (p.getCooldowns().isOnCooldown(Cosas.CUENCO_ITEM.get())) return true; ServerLevel l = p.serverLevel(); l.getChunk(va); if (!(l.getBlockState(va).getBlock() instanceof Cuenco)) { quita(l, va); return true; }
        for (int r = 1; r <= 2; r++) for (BlockPos q : BlockPos.betweenClosed(va.offset(-r, -1, -r), va.offset(r, 1, r))) { Vec3 c = Vec3.atBottomCenterOf(q); AABB caja = p.getDimensions(Pose.STANDING).makeBoundingBox(c); if (!l.noCollision(p, caja) || l.noCollision(p, caja.move(0, -.6, 0)) || !l.getFluidState(q).isEmpty()) continue; p.getCooldowns().addCooldown(Cosas.CUENCO_ITEM.get(), 40); Gestos.hebra(p, p, null, Vec3.atCenterOf(b), "sale", 10); p.stopRiding(); p.connection.teleport(c.x, c.y, c.z, p.getYRot(), p.getXRot()); p.fallDistance = 0; l.playSound(null, b, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1, 1.2F); l.playSound(null, va, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1, 1.2F); return true; }
        Pulso.di(p, "no.nocabe"); return true;
    }

    /** Vigilia: ahi cerca no aparece ningun monstruo por su cuenta. Los que ya andaban no se tocan. */
    @SubscribeEvent public static void alNacer(MobSpawnEvent.PositionCheck e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL || !(e.getEntity() instanceof Enemy)) return; ServerLevel l = e.getLevel().getLevel(); Cuencos c = de(l.getServer()); if (c.todos.isEmpty()) return; String m = mundo(l);
        for (var x : c.todos.entrySet()) if (x.getKey().mundo.equals(m)) for (Atadura a : x.getValue().t.hilos) if (a.lazo == Lazo.VIGILIA && a.prendido && cerca(a, e.getX(), e.getY(), e.getZ(), Taza.VIGILIA)) { e.setResult(Event.Result.DENY); return; }
    }
    private static boolean cerca(Atadura a, double x, double y, double z, int r) { double i = a.x + .5 - x, j = a.y + .5 - y, k = a.z + .5 - z; return i * i + j * j + k * k <= r * r; }
    /** Cama: despierta sin los efectos daninos comunes, los que trae Minecraft. */
    @SubscribeEvent public static void alDespertar(PlayerWakeUpEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.updateLevel() || p.level().getDayTime() % 24000 > 12500) return; BlockPos b = p.getSleepingPos().orElse(null); if (b == null) return; String m = mundo(p.level());
        for (var x : de(p.server).todos.entrySet()) if (x.getKey().mundo.equals(m)) for (Atadura a : x.getValue().t.hilos) if (a.lazo == Lazo.CAMA && a.prendido && a.x == b.getX() && a.y == b.getY() && a.z == b.getZ()) { List<MobEffect> malos = new ArrayList<>(); for (MobEffectInstance i : p.getActiveEffects()) if (i.getEffect().getCategory() == MobEffectCategory.HARMFUL && net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(i.getEffect()).getNamespace().equals("minecraft")) malos.add(i.getEffect()); malos.forEach(p::removeEffect); if (!malos.isEmpty()) Pulso.di(p, "cama"); return; }
    }
}
