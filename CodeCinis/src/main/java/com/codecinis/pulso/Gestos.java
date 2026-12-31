package com.codecinis.pulso;

import com.codecinis.core.pulso.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/** Los cinco gestos. Ninguno pega: sujetan, unen, cambian de lugar o devuelven. Todo se decide aqui, en el servidor. */
public final class Gestos {
    /** Lo que ese jugador tiene unido ahora. Dura segundos y no se guarda. */
    static final class Une {
        @Nullable LivingEntity a, b; long hasta; float siente;
        /** Lo ultimo que toco su hilo: un ser o un lugar. Es con lo que se cambia. */
        @Nullable Entity unido; @Nullable Vec3 punto, vuelve; long unidoHasta;
        @Nullable Entity guia; long guiaHasta;
        final List<LivingEntity> coro = new ArrayList<>(); final Map<LivingEntity, Float> peligro = new HashMap<>(); int latidos; float cura; @Nullable FallingBlockEntity piedra; long piedraHasta; @Nullable Gesto anterior;
        void suelta() { a = b = null; unido = guia = null; punto = vuelve = null; coro.clear(); peligro.clear(); latidos = 0; if (piedra != null) cae(piedra); piedra = null; }
        void ata(Entity q, long h) { unido = q; punto = null; unidoHasta = h; }
    }
    static final Map<LivingEntity, Long> SUJETOS = new WeakHashMap<>();
    /** Mientras el dolor pasa de uno a otro no vuelve a pasar. */
    private static boolean pasando;
    private Gestos() { }

    static void olvida(ServerPlayer p) { Pulso.de(p).une.suelta(); }

    /** @param hora la que vio quien aprieta. Solo se le cree si llego enseguida */
    static void lanza(ServerPlayer p, Pulso.V v, Gesto g, long hora) {
        long h = p.level().getGameTime(); if (h - v.ultimo < Gesto.ENTRE || !com.codecinis.book.CodeCinisItem.isCarriedBy(p) || p.isSpectator()) return; if (Math.abs(h - hora) > Latido.TARDA) hora = h;
        boolean bien = Latido.acierta(hora, p.getHealth(), p.getMaxHealth(), v.oye);
        if (practica(p, v, hora, bien)) { v.ultimo = h; return; }
        int cuesta = Fondo.cuesta(bien);
        if (!Pulso.alcanza(p, cuesta)) { v.ultimo = h; niega(p); if (h - v.limite > 200 || h < v.limite) { v.limite = h; CompoundTag t = new CompoundTag(); t.putString("c", "codecinis.pulso.dice.preocupado.4"); Hilo.a(p, "pulso_dice", t); } else Pulso.di(p, bien || !Pulso.alcanza(p, 1) ? "limite" : "limite.latido"); return; }
        String no = hazlo(p, v, g, 1, h); if (no != null) { v.ultimo = h - Gesto.ENTRE + 4; niega(p); Pulso.di(p, "no." + no); return; }
        // Primero se guarda lo prestado; el sonido y la luz ya salieron con el gesto.
        v.ultimo = h; v.gesto = g.ordinal(); v.usos++; if (g != Gesto.ECO) v.une.anterior = g; Pulso.aparta(p, cuesta); Fights.recent(p); v.seguidos = bien ? v.seguidos + 1 : 0;
        Pulso.suena(p, SoundEvents.WARDEN_HEARTBEAT, bien ? 1 : .6F, bien ? 1.25F : .9F); CompoundTag t = new CompoundTag(); t.putBoolean("bien", bien); t.putInt("gesto", g.ordinal()); Hilo.a(p, "pulso_sale", t); Pulso.cuenta(p); if (v.seguidos == 3) Pulso.dice(p, "contento.3");
    }
    private static void niega(ServerPlayer p) { Pulso.suena(p, SoundEvents.WOOL_HIT, .7F, .6F); }

    /** Frente al agua del pozo no se lanza nada: se aprende a escuchar. */
    private static boolean practica(ServerPlayer p, Pulso.V v, long hora, boolean bien) {
        BlockHitResult r = p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(7)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p)); if (r.getType() == HitResult.Type.MISS || !Cosas.esAgua(p.level().getFluidState(r.getBlockPos()))) return false;
        if (!bien) { v.practica = 0; Pulso.di(p, Latido.lejos(hora, Latido.periodo(p.getHealth(), p.getMaxHealth())) < 0 ? "pozo.antes" : "pozo.despues"); return true; }
        Pulso.suena(p, SoundEvents.WARDEN_HEARTBEAT, 1, 1 + v.practica * .06F); if (v.oye) { Pulso.di(p, "pozo.sabe"); return true; } if (++v.practica >= 5) { v.oye = true; Pulso.guarda(p); Pulso.cuenta(p); Pulso.di(p, "pozo.aprende"); Memoria.confirma(p, "aprende_a_escuchar", null, ""); } else Pulso.di(p, "pozo.va", v.practica); return true;
    }

    /** Nulo si salio; si no, por que no. */
    @Nullable private static String hazlo(ServerPlayer p, Pulso.V v, Gesto g, float vale, long h) {
        return switch (g) { case HILO -> hilo(p, v.une, vale, h); case NUDO -> nudo(p, v.une, vale, h); case CORO -> coro(p, v.une, vale, h); case TRUEQUE -> trueque(p, v.une, vale, h); case ECO -> eco(p, v, h); };
    }

    // ------------------------------------------------------------------ Hilo

    @Nullable private static String hilo(ServerPlayer p, Une u, float vale, long h) {
        final LivingEntity mira = Pulso.apunta(p, LivingEntity.class, Gesto.LEJOS, q -> Pulso.enemigo(q, p) || Pulso.suyo(q, p)); LivingEntity a = mira; int dura = (int) (Gesto.DURA * vale);
        if (a != null && Pulso.enemigo(a, p)) {
            if (Pulso.jefe(a)) return "jefe"; LivingEntity b = null; double d = Gesto.SEPARA * Gesto.SEPARA; for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, a.getBoundingBox().inflate(Gesto.SEPARA), q -> q != mira && Pulso.enemigo(q, p) && !Pulso.jefe(q))) { double e = q.distanceToSqr(a) + (Pulso.ve(a, q) ? 0 : 30); if (e < d) { d = e; b = q; } }
            u.ata(a, h + dura); sujeta(a, (int) (Gesto.SUJETA * vale)); hebra(p, p, a, null, "sale", 14); Fights.touch(p);
            if (b == null) { hebra(p, p, a, null, "une", dura); Pulso.di(p, "hilo.uno"); return null; }
            u.a = a; u.b = b; u.hasta = h + dura; u.siente = Gesto.SIENTE * vale; sujeta(b, (int) (Gesto.SUJETA * vale)); hebra(p, a, b, null, "une", dura); return null;
        }
        if (a == null && p.isShiftKeyDown()) {
            BlockHitResult r = p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(Gesto.PIEDRA)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); if (r.getType() == HitResult.Type.MISS) return "piedra";
            Vec3 q = parado(p, r); if (q == null) return "nocabe"; u.unido = null; u.punto = q; u.unidoHasta = h + Gesto.GUIA_DURA; hebra(p, p, null, r.getLocation(), "une", Gesto.GUIA_DURA); return null;
        }
        if (a == null) { double d = Gesto.GUIA * Gesto.GUIA; for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(Gesto.GUIA, 40, Gesto.GUIA), q -> Pulso.suyo(q, p) && !(q instanceof com.codecinis.mas.Levantado))) { double e = q.distanceToSqr(p); if (e < d) { d = e; a = q; } } if (a == null) return "animal"; Pulso.di(p, "hilo.guia", a.getDisplayName(), (int) Math.sqrt(d)); }
        u.ata(a, h + Gesto.GUIA_DURA); u.guia = a; u.guiaHasta = h + (int) (Gesto.GUIA_DURA * vale); hebra(p, p, a, a.position().add(0, a.getBbHeight() / 2, 0), "guia", (int) (Gesto.GUIA_DURA * vale)); return null;
    }
    /** Donde quedaria de pie quien cruce hasta esa piedra. */
    @Nullable private static Vec3 parado(ServerPlayer p, BlockHitResult r) {
        BlockPos b = r.getBlockPos(); for (BlockPos q : new BlockPos[] {b.above(), b.above(2), b.relative(r.getDirection()), b.relative(r.getDirection()).below()}) { Vec3 c = Vec3.atBottomCenterOf(q); AABB caja = p.getDimensions(Pose.STANDING).makeBoundingBox(c); if (p.level().noCollision(p, caja) && !p.level().noCollision(p, caja.move(0, -.6, 0)) && p.level().getFluidState(q.below()).isEmpty()) return c; } return null;
    }

    // ------------------------------------------------------------------ Nudo

    static void sujeta(LivingEntity q, int dura) { long h = q.level().getGameTime() + dura; SUJETOS.merge(q, h, Math::max); q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dura, 9, true, false, false)); q.setDeltaMovement(0, Math.min(0, q.getDeltaMovement().y), 0); q.hurtMarked = true; if (q instanceof Mob m) m.getNavigation().stop(); }
    private static boolean sujeto(@Nullable Entity q) { Long h = q instanceof LivingEntity ? SUJETOS.get(q) : null; return h != null && h > q.level().getGameTime(); }
    @Nullable private static String nudo(ServerPlayer p, Une u, float vale, long h) {
        LivingEntity a = Pulso.apunta(p, LivingEntity.class, Gesto.LEJOS, q -> Pulso.enemigo(q, p));
        if (a != null) {
            if (Pulso.jefe(a)) return "jefe"; int n = (int) (Gesto.SUJETA * vale); sujeta(a, n); u.ata(a, h + Gesto.DURA); hebra(p, p, a, null, "sale", 12); hebra(p, a, a, null, "nudo", n); Fights.touch(p);
            // El hilo que ya los unia aprieta tambien al otro.
            if (h < u.hasta && u.a != null && u.b != null && (a == u.a || a == u.b)) { LivingEntity o = a == u.a ? u.b : u.a; if (o.isAlive()) { sujeta(o, n); hebra(p, o, o, null, "nudo", n); } } return null;
        }
        FallingBlockEntity c = Pulso.apunta(p, FallingBlockEntity.class, Gesto.LEJOS, q -> true); if (c == null) { List<FallingBlockEntity> l = p.level().getEntitiesOfClass(FallingBlockEntity.class, p.getBoundingBox().expandTowards(0, 12, 0).inflate(1)); if (!l.isEmpty()) c = l.get(0); } if (c == null) return "nadie";
        if (u.piedra != null) cae(u.piedra); c.setNoGravity(true); c.setDeltaMovement(Vec3.ZERO); c.hurtMarked = true; c.getPersistentData().putBoolean("cc_nudo", true); u.piedra = c; u.piedraHasta = h + (int) (Gesto.SOSTIENE * vale); hebra(p, c, c, null, "nudo", (int) (Gesto.SOSTIENE * vale)); return null;
    }
    private static void cae(FallingBlockEntity c) { c.setNoGravity(false); c.getPersistentData().remove("cc_nudo"); }
    /** Si el mundo se cerro con una piedra sostenida, al volver cae. */
    @SubscribeEvent public static void alLlegar(EntityJoinLevelEvent e) { if (!e.getLevel().isClientSide && e.getEntity() instanceof FallingBlockEntity c && c.getPersistentData().getBoolean("cc_nudo")) cae(c); }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alAtacar(LivingAttackEvent e) { if (!e.getEntity().level().isClientSide && !SUJETOS.isEmpty() && sujeto(e.getSource().getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void alSaltar(LivingEvent.LivingJumpEvent e) { if (!SUJETOS.isEmpty() && sujeto(e.getEntity())) e.getEntity().setDeltaMovement(0, 0, 0); }
    /** Lo que recibe uno, lo siente el otro en parte. */
    @SubscribeEvent(priority = EventPriority.LOW) public static void alDoler(LivingDamageEvent e) {
        LivingEntity q = e.getEntity(); if (pasando || q.level().isClientSide || e.getAmount() <= 0 || !(q.level() instanceof ServerLevel l)) return; long h = l.getGameTime();
        for (ServerPlayer p : l.players()) { Une u = Pulso.de(p).une; if (u.a == null || h >= u.hasta || q != u.a && q != u.b) continue; LivingEntity o = q == u.a ? u.b : u.a; if (o == null || !o.isAlive() || o.level() != l) continue; pasando = true; try { o.invulnerableTime = 0; o.hurt(l.damageSources().indirectMagic(p, p), e.getAmount() * u.siente); } finally { pasando = false; } CompoundTag t = new CompoundTag(); t.putInt("a", q.getId()); t.putInt("b", o.getId()); Hilo.aTodos(p, "pulso_tira", t); }
    }

    // ------------------------------------------------------------------ Coro

    /** Quien esta en peligro de verdad: con poca vida, y por culpa de un enemigo. */
    private static boolean peligra(LivingEntity q) { return q.getHealth() <= q.getMaxHealth() * .4F && q.getLastHurtByMob() instanceof Enemy && q.tickCount - q.getLastHurtByMobTimestamp() < 200; }
    @Nullable private static String coro(ServerPlayer p, Une u, float vale, long h) {
        u.coro.clear(); u.peligro.clear(); List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(Gesto.CERCA), q -> q != p && q.isAlive() && !q.isSpectator() && (q instanceof ServerPlayer || Pulso.suyo(q, p) || q instanceof AbstractVillager || q instanceof AbstractGolem && !(q instanceof Enemy)) && !(q instanceof OwnableEntity o && o.getOwnerUUID() != null && !Pulso.suyo(q, p)));
        l.sort(Comparator.comparingDouble(q -> q.getHealth() / q.getMaxHealth())); for (LivingEntity q : l) if (u.coro.size() < 6) { u.coro.add(q); if (peligra(q)) u.peligro.put(q, q.getHealth()); }
        int calma = 0; if (!Fights.recent(p)) for (Animal q : p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(Gesto.CALMA), q -> q.getLastHurtByMob() != null || q.getNavigation().isInProgress() && q.getSpeed() > q.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) * 1.2)) { q.setLastHurtByMob(null); q.getNavigation().stop(); q.setTarget(null); q.clearFire(); hebra(p, p, q, null, "coro", 30); if (++calma >= 8) break; }
        if (u.coro.isEmpty() && calma == 0) return "coro"; u.latidos = (int) (Gesto.LATIDOS * vale); u.cura = Gesto.CURA; for (LivingEntity q : u.coro) hebra(p, p, q, null, "coro", u.latidos * 20); return null;
    }

    // ------------------------------------------------------------------ Trueque

    @Nullable private static String trueque(ServerPlayer p, Une u, float vale, long h) {
        if (h >= u.unidoHasta || u.unido == null && u.punto == null) return "unido"; ServerLevel l = p.serverLevel(); Vec3 a = p.position();
        if (u.punto != null) { if (u.punto.distanceToSqr(a) > 4 * Gesto.CAMBIA * Gesto.CAMBIA) return "lejos"; if (!l.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(u.punto))) return "nocabe"; hebra(p, p, null, u.punto.add(0, 1, 0), "sale", 12); va(p, u.punto); u.vuelve = a; u.punto = a; u.unidoHasta = h + Gesto.GUIA_DURA; return null; }
        Entity q = u.unido; if (!q.isAlive() || q.level() != l || q.isPassenger() || q.isVehicle()) return "unido"; if (q.distanceToSqr(p) > Gesto.CAMBIA * Gesto.CAMBIA) return "lejos"; Vec3 b = q.position();
        if (!l.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(b)) || !l.noCollision(q, q.getBoundingBox().move(a.subtract(b)).deflate(.05))) return "nocabe";
        boolean salva = q instanceof LivingEntity x && Pulso.suyo(q, p) && peligra(x); hebra(p, p, q, q.getBoundingBox().getCenter(), "sale", 12); q.teleportTo(a.x, a.y, a.z); q.fallDistance = 0; if (q instanceof Mob m) m.getNavigation().stop(); va(p, b); if (salva) u.peligro.put((LivingEntity) q, ((LivingEntity) q).getHealth()); if (salva && u.latidos == 0) u.latidos = 3; return null;
    }
    private static void va(ServerPlayer p, Vec3 b) { p.stopRiding(); p.connection.teleport(b.x, b.y, b.z, p.getYRot(), p.getXRot()); p.fallDistance = 0; p.setDeltaMovement(Vec3.ZERO); Pulso.suena(p, SoundEvents.WOOL_BREAK, 1, .7F); }

    // ------------------------------------------------------------------ Eco

    @Nullable private static String eco(ServerPlayer p, Pulso.V v, long h) {
        BlockHitResult r = p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(6)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)); if (r.getType() != HitResult.Type.MISS && p.level().getBlockState(r.getBlockPos()).getBlock() instanceof Cuenco) return Cuencos.enciende(p, r.getBlockPos());
        return v.une.anterior == null ? "eco" : hazlo(p, v, v.une.anterior, Gesto.ECO_VALE, h);
    }

    // ------------------------------------------------------------------ una vez por segundo

    static void pasa(ServerPlayer p, Pulso.V v, long h) {
        Une u = v.une; if (u.piedra != null && (h >= u.piedraHasta || !u.piedra.isAlive())) { cae(u.piedra); u.piedra = null; }
        if (u.guia != null) { if (h >= u.guiaHasta || !u.guia.isAlive() || u.guia.level() != p.level()) u.guia = null; else hebra(p, p, u.guia, u.guia.position().add(0, u.guia.getBbHeight() / 2, 0), "guia", 24); }
        if (u.latidos > 0) {
            u.latidos--; boolean alguien = false; for (LivingEntity q : u.coro) if (q.isAlive() && q.level() == p.level() && q.distanceToSqr(p) < 400) { q.heal(u.cura); alguien = true; } if (alguien) p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, .35F, 1.3F);
            if (u.latidos == 0) { for (LivingEntity q : u.peligro.keySet()) if (q.isAlive()) { salvo(p, q); break; } u.peligro.clear(); u.coro.clear(); }
        }
    }
    /** Alguien siguio vivo porque el pulso llego a tiempo. El Cuenco lo recuerda, y el mundo tambien. */
    private static void salvo(ServerPlayer p, LivingEntity q) { long id = Memoria.confirma(p, "salvado_con_el_pulso", q, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(q.getType()).getPath()); if (q instanceof AbstractVillager || q instanceof TamableAnimal) Memoria.cambia(q, p, Memoria.Faceta.CONFIANZA, 10, id); if (!Cuencos.recuerda(p)) Pulso.di(p, "salvo", q.getDisplayName()); }

    /** Un hilo de luz, para que lo dibujen los que lo ven. El dibujo no decide nada. */
    static void hebra(ServerPlayer p, @Nullable Entity a, @Nullable Entity b, @Nullable Vec3 punto, String tipo, int dura) {
        CompoundTag t = new CompoundTag(); t.putString("t", tipo); t.putInt("d", dura); if (a != null) t.putInt("a", a.getId()); if (b != null) t.putInt("b", b.getId()); if (punto != null) { t.putDouble("x", punto.x); t.putDouble("y", punto.y); t.putDouble("z", punto.z); } Hilo.aTodos(p, "pulso_hebra", t);
    }
}
