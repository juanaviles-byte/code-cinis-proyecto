package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.duelo.Naipes;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Marcas y cruces. Todas las clases usan lo mismo: cambia que dejan, como cruzan y como se ve. */
public final class Viajes {
    private static final String QUE = "viajes"; static final int CUESTA = 20, QUIETO = 60, MAXIMO = 6, CRECE = 24000, PELEA = 160;
    private record Cruce(int marca, long parte, Vec3 donde, int base) { }
    private static final Map<UUID, Cruce> VA = new HashMap<>(); private static final Map<UUID, Long> GOLPE = new HashMap<>();
    /** Numero de clase, y su renglon. */
    public static final Map<Integer, String[]> DE = new HashMap<>(); public static final List<String> BASES = List.of("puerta", "brote", "rastro", "salto", "llamado");
    static { for (String[] p : Naipes.lee("viajes.txt", 5)) DE.put(Integer.parseInt(p[0]), p); for (String[] p : Naipes.lee("autor/viajes.txt", 5)) DE.put(Integer.parseInt(p[0]), p); }
    private Viajes() { }

    static void conecta() { Hilo.atiende(QUE, (p, t) -> { switch (t.getString("hace")) { case "viaja" -> viaja(p, t.getInt("n")); case "marca" -> marca(p, t.getString("nombre")); case "olvida" -> olvida(p, t.getInt("n")); default -> { } } cuenta(p); }); }
    private static CodeCinisPlayerData d(ServerPlayer p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }
    private static int base(ServerPlayer p) { CodeCinisPlayerData d = d(p); String[] q = d == null ? null : DE.get(d.archetype()); return q == null ? -1 : BASES.indexOf(q[1]); }
    private static int caben(ServerPlayer p) { return Math.min(MAXIMO, 2 + (d(p) == null ? 0 : d(p).tier())); }
    private static ListTag lista(ServerPlayer p) { return Hilo.lee(p, QUE).getList("son", Tag.TAG_COMPOUND); }
    private static void guarda(ServerPlayer p, ListTag l, int sigue) { CompoundTag t = Hilo.lee(p, QUE); t.put("son", l); if (sigue > 0) t.putInt("sigue", sigue); Hilo.guarda(p, QUE, t); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.viajes." + c, con), true); }
    static int mundo(String s) { return s.equals("minecraft:overworld") ? 0 : s.equals("minecraft:the_nether") ? 1 : s.equals("minecraft:the_end") ? 2 : 3; }
    static String aqui(Level l) { return l.dimension().location().toString(); }

    static void cuenta(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE); ListTag l = t.getList("son", Tag.TAG_COMPOUND); long ahora = p.server.overworld().getGameTime();
        for (int i = 0; i < l.size(); i++) { CompoundTag m = l.getCompound(i); m.putString("estado", estado(p, m, ahora)); } t.put("son", l); t.putInt("caben", caben(p)); t.putInt("base", base(p)); t.putInt("clase", d(p) == null ? -1 : d(p).archetype()); Hilo.a(p, QUE, t);
    }
    private static String estado(ServerPlayer p, CompoundTag m, long ahora) { return m.getInt("base") == 1 && ahora < m.getLong("lista") ? "crece" : !m.getString("mundo").equals(aqui(p.level())) && (d(p) == null || d(p).tier() < 3) ? "lejos" : "lista"; }

    public static int marca(ServerPlayer p, String nombre) {
        int b = base(p); if (b < 0) { di(p, "sinclase"); return 2; } ListTag l = lista(p); if (l.size() >= caben(p)) { di(p, "llena", caben(p)); return 2; } if (!p.onGround()) { di(p, "suelo"); return 2; }
        for (int i = 0; i < l.size(); i++) { CompoundTag m = l.getCompound(i); if (m.getString("mundo").equals(aqui(p.level())) && p.blockPosition().closerThan(new BlockPos(m.getInt("x"), m.getInt("y"), m.getInt("z")), 16)) { di(p, "cerca"); return 2; } }
        int n = Hilo.lee(p, QUE).getInt("sigue") + 1; CompoundTag m = new CompoundTag(); m.putInt("n", n); String s = nombre.replaceAll("[;|=\\n]", " ").strip(); m.putString("nombre", s.isEmpty() ? nombre(p, n) : s.substring(0, Math.min(24, s.length()))); m.putInt("x", p.getBlockX()); m.putInt("y", p.getBlockY()); m.putInt("z", p.getBlockZ()); m.putString("mundo", aqui(p.level())); m.putInt("base", b);
        // Lo plantado tarda en crecer.
        m.putLong("lista", DesdeCero.regala(p.server) || com.codecinis.aprende.Aprende.es(p.server) ? 0 : p.server.overworld().getGameTime() + (b == 1 ? DesdeCero.en(p.server) != null ? 200 : CRECE / 4 : 0)); l.add(m); guarda(p, l, n); muestra(p, "deja", b, p.position()); p.level().playSound(null, p.blockPosition(), switch (b) { case 0 -> SoundEvents.LODESTONE_COMPASS_LOCK; case 1 -> SoundEvents.ROOTED_DIRT_PLACE; case 2 -> SoundEvents.CHAIN_PLACE; case 3 -> SoundEvents.COPPER_PLACE; default -> SoundEvents.BELL_BLOCK; }, SoundSource.PLAYERS, 1, .9F); di(p, "dejada", m.getString("nombre")); return 0;
    }
    private static String nombre(ServerPlayer p, int n) { return Component.translatable(p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toLanguageKey("biome")).orElse("codecinis.viajes.lugar")).getString().replaceAll("[;|=]", " ") + " " + n; }
    public static int olvida(ServerPlayer p, int n) { ListTag l = lista(p); for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getInt("n") == n) { di(p, "olvidada", l.getCompound(i).getString("nombre")); l.remove(i); guarda(p, l, 0); return 0; } return 2; }

    /** 0 parte, 1 falta Brasa, 2 no se puede. */
    public static int viaja(ServerPlayer p, int n) {
        CodeCinisPlayerData d = d(p); if (d == null || VA.containsKey(p.getUUID())) return 2; if (base(p) < 0) { di(p, "sinclase"); return 2; } CompoundTag m = null; ListTag l = lista(p); for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getInt("n") == n) m = l.getCompound(i); if (m == null) return 2; long ahora = p.level().getGameTime();
        String e = estado(p, m, p.server.overworld().getGameTime()); if (!e.equals("lista")) { di(p, e); return 2; } if (ahora - GOLPE.getOrDefault(p.getUUID(), -999L) < PELEA) { di(p, "pelea"); return 2; }
        if (!p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(64), q -> q.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)).isEmpty()) { di(p, "jefe"); return 2; }
        if (d.emberAt(ahora) < CUESTA && !p.getAbilities().instabuild) { di(p, "brasa", CUESTA); return 1; } if (!p.getAbilities().instabuild) d.spendEmber(CUESTA, ahora); com.codecinis.book.BookSync.send(p);
        VA.put(p.getUUID(), new Cruce(n, ahora, p.position(), base(p))); muestra(p, "parte", base(p), p.position()); p.level().playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, .35F, 1.5F); di(p, "quieto"); return 0;
    }
    private static void corta(ServerPlayer p, String dice) { if (VA.remove(p.getUUID()) == null) return; CodeCinisPlayerData d = d(p); long a = p.level().getGameTime(); if (d != null && !p.getAbilities().instabuild) { d.setEmber(d.emberAt(a) + CUESTA / 2, a); com.codecinis.book.BookSync.send(p); } muestra(p, "corta", 0, p.position()); p.level().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, .6F, .8F); di(p, dice); }
    /** Lo que se ve, para quien esta cerca. */
    private static void muestra(ServerPlayer p, String que, int base, Vec3 v) { CompoundTag t = new CompoundTag(); t.putString("que", que); t.putInt("base", base); t.putInt("ser", p.getId()); t.putInt("clase", d(p) == null ? -1 : d(p).archetype()); t.putDouble("x", v.x); t.putDouble("y", v.y); t.putDouble("z", v.z); Hilo.aTodos(p, "cruce", t); }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return; Cruce c = VA.get(p.getUUID()); if (c == null) return;
        if (!p.isAlive() || p.position().distanceToSqr(c.donde) > .6) { corta(p, "moviste"); return; } if (p.level().getGameTime() - c.parte < QUIETO) return; VA.remove(p.getUUID());
        CompoundTag m = null; ListTag l = lista(p); for (int i = 0; i < l.size(); i++) if (l.getCompound(i).getInt("n") == c.marca) m = l.getCompound(i); ServerLevel w = null; if (m != null) for (ServerLevel x : p.server.getAllLevels()) if (aqui(x).equals(m.getString("mundo"))) w = x;
        BlockPos b = w == null ? null : libre(w, new BlockPos(m.getInt("x"), m.getInt("y"), m.getInt("z")));
        if (b == null) { CodeCinisPlayerData d = d(p); long a = p.level().getGameTime(); if (!p.getAbilities().instabuild) d.setEmber(d.emberAt(a) + CUESTA, a); com.codecinis.book.BookSync.send(p); di(p, "tapada"); return; }
        // Lo suyo que esta cerca cruza con el.
        List<Entity> suyos = p.serverLevel().getEntities(p, p.getBoundingBox().inflate(8), q -> q instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) && !(q instanceof TamableAnimal t && t.isOrderedToSit()) && !(q instanceof Levantado v && v.quieto())); p.stopRiding(); p.teleportTo(w, b.getX() + .5, b.getY(), b.getZ() + .5, p.getYRot(), p.getXRot()); p.resetFallDistance();
        for (Entity q : suyos) if (q.level() == w) q.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5); muestra(p, "llega", c.base, p.position()); w.playSound(null, b, switch (c.base) { case 0 -> SoundEvents.ENDERMAN_TELEPORT; case 1 -> SoundEvents.ROOTED_DIRT_BREAK; case 2 -> SoundEvents.SOUL_ESCAPE; case 3 -> SoundEvents.TRIDENT_RIPTIDE_1; default -> SoundEvents.BELL_RESONATE; }, SoundSource.PLAYERS, 1, 1); di(p, "llegas", m.getString("nombre")); com.codecinis.aprende.Aprende.hizo(p, "viaja"); cuenta(p);
    }
    /** Piso firme con dos de aire, sin lava ni agua, cerca de la marca. */
    private static BlockPos libre(ServerLevel l, BlockPos m) { l.getChunk(m); for (int r = 0; r <= 3; r++) for (BlockPos b : BlockPos.withinManhattan(m, r, 3, r)) { if (b.getY() <= l.getMinBuildHeight() || b.getY() >= l.getMaxBuildHeight() - 2) continue; BlockState s = l.getBlockState(b.below()); if (!s.getCollisionShape(l, b.below()).isEmpty() && s.getFluidState().isEmpty() && !s.is(net.minecraft.tags.BlockTags.CAMPFIRES) && !s.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) && pasa(l, b) && pasa(l, b.above())) return b.immutable(); } return null; }
    private static boolean pasa(ServerLevel l, BlockPos b) { BlockState s = l.getBlockState(b); return s.getCollisionShape(l, b).isEmpty() && s.getFluidState().isEmpty() && !s.is(net.minecraft.tags.BlockTags.FIRE); }

    @SubscribeEvent public static void alHerir(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { GOLPE.put(p.getUUID(), p.level().getGameTime()); if (VA.containsKey(p.getUUID())) corta(p, "golpe"); } if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) GOLPE.put(p.getUUID(), p.level().getGameTime());
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alCambiar(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { VA.remove(e.getEntity().getUUID()); GOLPE.remove(e.getEntity().getUUID()); }
}
