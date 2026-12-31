package com.codecinis.metal.cartas;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** La mascara dobla a una criatura herida, y despues se la traga. Lo que se traga queda en una carta. */
public final class Corrompe {
    public enum R { SI, NADIE, ENTERA, NO_SE_DEJA, YA, LEJOS }
    public static final int VENTANA = 200;
    static final class E { LivingEntity presa; int van, hacen, ciega, doblada; }
    private static final Map<UUID, E> DE = new HashMap<>();
    /** Quien lleva la mascara puesta. El proyecto pone aqui la suya. */
    public static java.util.function.Predicate<ServerPlayer> PUERTA = p -> true;
    private Corrompe() { }
    static int hacen(LivingEntity q) { return Math.min(120, 30 + Math.round(q.getMaxHealth() * .6F)); }
    private static LivingEntity mira(ServerPlayer p, double r) { Vec3 o = p.getEyePosition(), m = p.getLookAngle(); return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), q -> q != p && q.isAlive() && q.distanceTo(p) <= r && q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .90 && p.hasLineOfSight(q)).stream().max(Comparator.comparingDouble(q -> q.getBoundingBox().getCenter().subtract(o).normalize().dot(m))).orElse(null); }

    /** El mismo gesto hace las dos cosas: sobre una criatura entera la corrompe; sobre una ya doblada, la integra. */
    public static R pide(ServerPlayer p) {
        if (!PUERTA.test(p)) return R.NADIE; E e = DE.get(p.getUUID()); if (e != null && e.doblada > 0) return integra(p, e); if (e != null) return R.YA; LivingEntity q = mira(p, 8); if (q == null) return R.NADIE;
        if (!(q instanceof Mob) || q instanceof TamableAnimal t && t.isTame() || q instanceof net.minecraft.world.entity.npc.AbstractVillager || q instanceof com.codecinis.metal.vivo.Doble || !q.canChangeDimensions() || q.hasCustomName() || com.codecinis.metal.core.Especie.abre(Mazo.especie(q)).isEmpty()) return R.NO_SE_DEJA;
        var c = Mazo.de(p).get(Mazo.especie(q)); if (c != null && c.nivel >= 3) return R.YA; if (q.getMaxHealth() > 10 && q.getHealth() > q.getMaxHealth() / 2) return R.ENTERA; for (E o : DE.values()) if (o.presa == q) return R.YA;
        com.codecinis.aprende.Aprende.hizo(p, "dobla"); e = new E(); e.presa = q; e.hacen = hacen(q); DE.put(p.getUUID(), e); suena(p, SoundEvents.SCULK_CLICKING, .8F); RedCartas.hace(p, 0, q.getId(), e.hacen); return R.SI;
    }
    private static R integra(ServerPlayer p, E e) { LivingEntity q = e.presa; if (!q.isAlive() || q.isRemoved()) { DE.remove(p.getUUID()); return R.NADIE; } if (q.distanceTo(p) > 4) return R.LEJOS; DE.remove(p.getUUID()); int n = Mazo.guarda(p, Mazo.especie(q), Mazo.Via.CORROMPIDA); com.codecinis.aprende.Aprende.hizo(p, "carta"); com.codecinis.mas.Cartas.retrata(p, Mazo.especie(q)); RedCartas.hace(p, 2, q.getId(), n); q.discard(); suena(p, SoundEvents.BOOK_PAGE_TURN, .7F); suena(p, SoundEvents.SCULK_CATALYST_BLOOM, .8F); return R.SI; }
    private static void suena(ServerPlayer p, SoundEvent s, float t) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 1, t); }
    private static void corta(ServerPlayer p, E e) { DE.remove(p.getUUID()); RedCartas.hace(p, 3, e.presa.getId(), 0); }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent x) {
        if (x.phase != TickEvent.Phase.END || !(x.player instanceof ServerPlayer p)) return; E e = DE.get(p.getUUID()); if (e == null) return; LivingEntity q = e.presa;
        if (!q.isAlive() || q.isRemoved() || q.level() != p.level() || q.distanceTo(p) > (e.doblada > 0 ? 24 : 10)) { corta(p, e); return; }
        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, e.doblada > 0 ? 9 : 2, true, false)); q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5, e.doblada > 0 ? 9 : 0, true, false));
        if (e.doblada > 0) { if (q instanceof Mob m) { m.setTarget(null); m.getNavigation().stop(); } if (--e.doblada == 0) corta(p, e); return; }
        e.ciega = p.hasLineOfSight(q) ? 0 : e.ciega + 1; if (e.ciega > 20) { corta(p, e); return; }
        // Doblar a otro duele, pero nunca mata.
        if (++e.van % 20 == 0 && p.getHealth() > 3) p.setHealth(p.getHealth() - 1);
        if (e.van >= e.hacen) { e.doblada = VENTANA; suena(p, SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.5F); RedCartas.hace(p, 1, q.getId(), VENTANA); }
    }
    /** Si le pegan mientras corrompe, pierde un segundo de avance. */
    @SubscribeEvent public static void alHerir(LivingHurtEvent x) { if (x.getEntity() instanceof ServerPlayer p) { E e = DE.get(p.getUUID()); if (e != null && e.doblada == 0) e.van = Math.max(0, e.van - 20); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent x) { DE.remove(x.getEntity().getUUID()); }
    static boolean doblada(ServerPlayer p) { E e = DE.get(p.getUUID()); return e != null && e.doblada > 0; }
}
