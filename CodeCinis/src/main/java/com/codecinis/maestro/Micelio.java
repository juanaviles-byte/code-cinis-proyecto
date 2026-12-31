package com.codecinis.maestro;

import com.codecinis.core.*;
import com.codecinis.core.micelio.Ramas;
import com.codecinis.aprende.Aprende;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Darles de comer, los tres poderes de esporas y lo que el libro cuenta de cada uno. Las flechas propias nunca los tocan. */
public final class Micelio {
    private static final int[] CUESTA = {15, 20, 15}, ESPERA = {200, 400, 240}; private static final Map<UUID, long[]> LISTO = new HashMap<>();
    private Micelio() { }
    public static void conecta() { Hilo.atiende("micelio", (p, t) -> { if (!lleva(p)) return; if (t.contains("poder")) poder(p, t.getInt("poder")); else if (t.contains("ser") && p.level().getEntity(t.getInt("ser")) instanceof Esbirro c) come(p, c); cuenta(p); }); }
    /** Un poder pedido desde el telefono: cuesta y espera lo mismo. */ public static void desdeLejos(ServerPlayer p, int n) { if (lleva(p)) { poder(p, n); cuenta(p); } }
    static void descansa(ServerPlayer p) { LISTO.remove(p.getUUID()); }
    private static boolean lleva(ServerPlayer p) { return Maestro.lleva(p); }
    private static void di(ServerPlayer p, String c, Object... q) { p.displayClientMessage(Component.translatable("codecinis.micelio." + c, q), true); }
    private static void polvo(ServerLevel l, Vec3 v, float r, float g, float b, int n, double w, double h) { l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(r, g, b), 1), v.x, v.y, v.z, n, w, h, w, 0); }

    /** Lo que el libro cuenta: etapa, vida, cuanto le falta y si esta en su puesto. */
    static void cuenta(ServerPlayer p) { CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); for (Ficha f : Maestro.fichas(p)) { CompoundTag q = new CompoundTag(); q.putInt("id", f.id); q.putInt("porte", f.porte); q.putInt("etapa", f.etapa); q.putInt("rama", f.rama); q.putInt("hongo", f.hongo); q.putFloat("vida", f.vida); q.putFloat("entera", f.vidaEntera()); q.putInt("lecciones", f.lecciones); q.putInt("faltan", f.etapa < Ramas.LECCIONES.length ? Ramas.LECCIONES[f.etapa] : 0); q.putInt("orden", f.orden); q.putBoolean("caido", f.caido()); l.add(q); } t.put("son", l); Hilo.a(p, "micelio", t); }

    /** Comida en la mano y boton sobre el: se cura, y cada familia de comida le deja algo por un rato. */
    static boolean come(ServerPlayer p, Esbirro c) {
        ItemStack s = p.getMainHandItem(); Ficha f = Maestro.ficha(c); if (f == null || c.amo() != p || c.estado() != Esbirro.DE_PIE) return false; var com = s.getFoodProperties(c); boolean abono = s.is(Items.BONE_MEAL) || s.is(Items.BROWN_MUSHROOM) || s.is(Items.RED_MUSHROOM); if (com == null && !abono) return false;
        boolean lleno = c.getHealth() >= c.getMaxHealth() - .5F; MobEffect e; String que; if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) { e = MobEffects.ABSORPTION; que = "dorada"; } else if (abono) { e = MobEffects.REGENERATION; que = "abono"; } else if (com.isMeat()) { e = MobEffects.DAMAGE_BOOST; que = "carne"; } else if (s.is(net.minecraft.tags.ItemTags.FISHES)) { e = MobEffects.WATER_BREATHING; que = "pescado"; } else if (s.is(Items.HONEY_BOTTLE) || s.is(Items.COOKIE) || s.is(Items.SWEET_BERRIES) || s.is(Items.SUGAR)) { e = MobEffects.MOVEMENT_SPEED; que = "dulce"; } else { e = MobEffects.DAMAGE_RESISTANCE; que = "verdura"; }
        if (lleno && c.hasEffect(e)) { di(p, "lleno"); return true; } c.heal(com == null ? 4 : 2 + com.getNutrition()); c.addEffect(new MobEffectInstance(e, 3600, 0, false, false)); f.vida = c.getHealth(); Maestro.anotaTodo(p); Aprende.hizo(p, "come"); if (!p.getAbilities().instabuild) { s.shrink(1); if (s.is(Items.HONEY_BOTTLE)) p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)); }
        ServerLevel l = p.serverLevel(); l.playSound(null, c.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1, 1.5F); l.playSound(null, c.blockPosition(), SoundEvents.FUNGUS_PLACE, SoundSource.NEUTRAL, .7F, 1.6F); polvo(l, c.position().add(0, c.getBbHeight(), 0), .55F, .85F, .4F, 12, .25, .2); di(p, "come." + que); return true;
    }
    /** 0 nube de esporas, 1 anillo que cura, 2 red de micelio. */
    private static void poder(ServerPlayer p, int n) {
        if (n < 0 || n > 2) return; long t = p.level().getGameTime(); long[] x = LISTO.computeIfAbsent(p.getUUID(), u -> new long[3]); if (t < x[n]) { di(p, "espera", (x[n] - t) / 20 + 1); return; } CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null) return; if (!p.getAbilities().instabuild) { if (d.emberAt(t) < CUESTA[n]) { di(p, "brasa", CUESTA[n]); return; } d.spendEmber(CUESTA[n], t); com.codecinis.book.BookSync.send(p); } x[n] = t + ESPERA[n]; ServerLevel l = p.serverLevel(); Vec3 v = p.position();
        if (n == 0) { Vec3 m = v.add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4)); polvo(l, m.add(0, 1, 0), .94F, .82F, .5F, 140, 1.8, .7); polvo(l, m.add(0, .6, 0), .7F, .5F, .28F, 70, 1.6, .4); for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, new AABB(m, m).inflate(4, 2.5, 4), q -> Maestro.enemigo(q, p))) { Maestro.llena(p, q, 4); q.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0)); q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100)); } l.playSound(null, p.blockPosition(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.PLAYERS, 1, .7F); }
        else if (n == 1) { for (int i = 0; i < 48; i++) { double a = i * Math.PI / 24; polvo(l, v.add(Math.cos(a) * 5, .15, Math.sin(a) * 5), .6F, .9F, .45F, 2, .05, .1); } for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), q -> q == p || q instanceof Esbirro || q instanceof net.minecraft.world.entity.player.Player || q instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()))) { q.heal(6); q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)); } l.playSound(null, p.blockPosition(), SoundEvents.FUNGUS_PLACE, SoundSource.PLAYERS, 1, .6F); l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .8F); }
        else { int k = 0; for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8, 3, 8), q -> Maestro.enemigo(q, p))) { if (k++ >= 6) break; q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 5)); q.hurt(p.damageSources().indirectMagic(p, p), 3); Maestro.llena(p, q, 1); for (int i = 0; i <= 14; i++) polvo(l, v.lerp(q.position(), i / 14.0).add(0, .1, 0), .93F, .9F, .82F, 2, .04, .03); } l.playSound(null, p.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1, .6F); if (k == 0) di(p, "nadie"); }
        p.swing(InteractionHand.MAIN_HAND, true); Aprende.hizo(p, "poder" + n);
    }
    /** Lo que dispara su jugador, o cualquier jugador, pasa de largo por los hongos y por los cuerpos levantados. */
    @SubscribeEvent public static void alTocar(ProjectileImpactEvent e) { if (e.getRayTraceResult() instanceof EntityHitResult h && (h.getEntity() instanceof Esbirro || h.getEntity() instanceof com.codecinis.mas.Levantado) && (e.getProjectile().getOwner() instanceof net.minecraft.world.entity.player.Player || e.getProjectile().getOwner() instanceof Esbirro)) e.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY); }
}
