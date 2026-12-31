package com.codecinis.mas;

import com.codecinis.core.PlayerDataEvents;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;

/** El arcano del dia: una ventaja y un costo hasta la mañana siguiente. Al derecho cobra la mitad; al reves da la mitad. */
public final class Arcanos {
    private static final String QUE = "arcano"; public static final int CUANTOS = 22;
    private static final UUID[] ID = new UUID[5]; private static final Attribute[] DE = {Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.LUCK};
    static { for (int i = 0; i < 5; i++) ID[i] = new UUID(0x6c0d4e1f2a3b4c5dL, 0x9e8f7a6b5c4d3e20L + i); }
    /** Quien lo lleva ahora: numero, y si salio al derecho. */
    private static final Map<UUID, int[]> LLEVA = new HashMap<>();
    private Arcanos() { }

    static void conecta() { Hilo.atiende(QUE, (p, t) -> { if (t.getBoolean("saca")) saca(p); cuenta(p); }); }
    private static long dia(ServerPlayer p) { return com.codecinis.memoria.Memoria.dia(p.server); }
    static void cuenta(ServerPlayer p) { CompoundTag t = Hilo.lee(p, QUE); boolean hoy = t.contains("n") && t.getLong("dia") == dia(p); CompoundTag q = new CompoundTag(); q.putInt("n", hoy ? t.getInt("n") : -1); q.putBoolean("derecho", t.getBoolean("derecho")); q.putInt("falta", (int) (24000 - p.server.overworld().getDayTime() % 24000)); q.putIntArray("vistos", t.getIntArray("vistos")); Hilo.a(p, QUE, q); }

    /** 0 salio, 1 ya saco hoy, 2 lejos del altar. */
    public static int saca(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE); if (!Mueble.cerca(p, Registro.ALTAR.get())) { p.displayClientMessage(Component.translatable("codecinis.arcano.lejos"), true); return 2; }
        if (t.contains("n") && t.getLong("dia") == dia(p)) { p.displayClientMessage(Component.translatable("codecinis.arcano.ya"), true); return 1; }
        int antes = t.contains("n") ? t.getInt("n") : -1, n; do n = p.getRandom().nextInt(CUANTOS); while (n == antes); boolean d = p.getRandom().nextInt(3) > 0; Set<Integer> v = new TreeSet<>(); for (int x : t.getIntArray("vistos")) v.add(x); v.add(n);
        t.putInt("n", n); t.putBoolean("derecho", d); t.putLong("dia", dia(p)); t.putBoolean("campana", false); t.putIntArray("vistos", new ArrayList<>(v)); Hilo.guarda(p, QUE, t); pone(p); ServerLevel l = p.serverLevel();
        l.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .6F); l.playSound(null, p.blockPosition(), d ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1, d ? 1.1F : .8F); l.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1, d ? .75F : .4F, .3F), 1), p.getX(), p.getY() + 1.1, p.getZ(), 40, .4, .6, .4, 0);
        p.displayClientMessage(Component.translatable(d ? "codecinis.arcano.derecho" : "codecinis.arcano.reves", com.codecinis.core.duelo.Naipes.lee("arcanos.txt", 5).get(n)[2]), true); return 0;
    }
    private static void quita(ServerPlayer p) { for (int i = 0; i < 5; i++) { AttributeInstance a = p.getAttribute(DE[i]); if (a != null) a.removeModifier(ID[i]); } if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth()); }
    private static void suma(ServerPlayer p, int cual, double n, boolean parte) { AttributeInstance a = p.getAttribute(DE[cual]); if (a != null && n != 0) a.addTransientModifier(new AttributeModifier(ID[cual], "codecinis arcano", n, parte ? AttributeModifier.Operation.MULTIPLY_BASE : AttributeModifier.Operation.ADDITION)); }
    /** Deja puesto lo del dia, o lo quita si ya paso. */
    static void pone(ServerPlayer p) {
        CompoundTag t = Hilo.lee(p, QUE); boolean hoy = t.contains("n") && t.getLong("dia") == dia(p); int[] ya = LLEVA.get(p.getUUID());
        if (!hoy) { if (ya != null) { LLEVA.remove(p.getUUID()); quita(p); cuenta(p); p.displayClientMessage(Component.translatable("codecinis.arcano.termina"), true); } return; }
        int n = t.getInt("n"); boolean d = t.getBoolean("derecho"); if (ya != null && ya[0] == n && ya[1] == (d ? 1 : 0) && p.getAttribute(DE[0]).getModifier(ID[4]) == null && ya[2] == p.getId()) return;
        LLEVA.put(p.getUUID(), new int[] {n, d ? 1 : 0, p.getId()}); quita(p); double v = d ? 1 : .5, c = d ? .5 : 1, vida = 0, vel = 0, dano = 0, arm = 0, suerte = 0;
        switch (n) { case 0 -> { vel = .15 * v; vida = -2 * c; } case 1 -> dano = 1.5 * v; case 2 -> vel = -.1 * c; case 3 -> dano = -c; case 4 -> { arm = 4 * v; vel = -.1 * c; } case 5 -> arm = -2 * c; case 6 -> dano = -c; case 7 -> vel = .2 * v; case 9, 13, 17 -> vida = -2 * c; case 10 -> suerte = 2 * v; case 15 -> { dano = 2 * v; vida = -4 * c; } case 16 -> { vida = 6 * v; vel = -.15 * c; } case 21 -> { vida = 4 * v; dano = v; } default -> { } }
        // Los corazones van enteros.
        vida = Math.signum(vida) * Math.ceil(Math.abs(vida)); suma(p, 0, vida, false); suma(p, 1, vel, true); suma(p, 2, dano, false); suma(p, 3, arm, false); suma(p, 4, suerte, false); if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth()); cuenta(p);
    }
    private static double v(int[] a) { return a[1] == 1 ? 1 : .5; } private static double c(int[] a) { return a[1] == 1 ? .5 : 1; }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.tickCount % 20 != 7 || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return; pone(p); int[] a = LLEVA.get(p.getUUID()); if (a == null) return; int s = p.tickCount / 20; boolean noche = p.level().isNight();
        switch (a[0]) {
            case 1, 10 -> p.causeFoodExhaustion((float) (.06 * c(a))); case 21 -> p.causeFoodExhaustion((float) (.12 * c(a)));
            case 3 -> { if (s % (int) (6 / v(a)) == 0) p.heal(1); } case 19 -> { if (!noche && s % (int) (6 / v(a)) == 0) p.heal(1); }
            case 6 -> { for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), q -> q instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()))) q.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, a[1] == 1 ? 1 : 0, true, false)); }
            case 9 -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false)); case 14 -> p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false));
            case 17 -> p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.warm((int) (20 * v(a)), p.level().getGameTime())); default -> { }
        }
    }
    @SubscribeEvent public static void alHerir(LivingHurtEvent e) {
        float n = e.getAmount(); if (e.getEntity() instanceof ServerPlayer p) { int[] a = LLEVA.get(p.getUUID()); if (a != null) { double k = switch (a[0]) { case 2 -> 1 - .15 * v(a); case 8 -> 1 + .15 * c(a); case 11 -> 1 - .10 * v(a); case 12 -> 1 + .10 * c(a); case 14 -> e.getSource().is(DamageTypeTags.IS_FIRE) ? 1 + c(a) : 1; default -> 1; }; n *= k; } }
        if (e.getSource().getEntity() instanceof ServerPlayer p) { int[] a = LLEVA.get(p.getUUID()); if (a != null) { boolean noche = p.level().isNight(); double k = switch (a[0]) { case 8 -> 1 + .25 * v(a); case 11, 20 -> 1 - .10 * c(a); case 18 -> noche ? 1 + .25 * v(a) : 1 - .10 * c(a); case 19 -> noche ? 1 - .10 * c(a) : 1; default -> 1; }; n *= k; } }
        e.setAmount(n);
    }
    @SubscribeEvent public static void alCaer(LivingFallEvent e) { if (e.getEntity() instanceof ServerPlayer p) { int[] a = LLEVA.get(p.getUUID()); if (a != null) { if (a[0] == 12) e.setDamageMultiplier(a[1] == 1 ? 0 : e.getDamageMultiplier() * .5F); if (a[0] == 7) e.setDamageMultiplier((float) (e.getDamageMultiplier() * (1 + c(a)))); } } }
    @SubscribeEvent public static void alGanar(PlayerXpEvent.XpChange e) { if (e.getEntity() instanceof ServerPlayer p) { int[] a = LLEVA.get(p.getUUID()); if (a != null && a[0] == 5 && e.getAmount() > 0) e.setAmount(e.getAmount() + (int) Math.ceil(e.getAmount() * .5 * v(a))); } }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void alMorir(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p) { int[] a = LLEVA.get(p.getUUID()); if (a != null && a[0] == 13) p.heal((float) (2 * v(a))); }
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { int[] a = LLEVA.get(p.getUUID()); CompoundTag t = Hilo.lee(p, QUE); if (a != null && a[0] == 20 && !t.getBoolean("campana")) { t.putBoolean("campana", true); Hilo.guarda(p, QUE, t); e.setCanceled(true); p.setHealth((float) (4 * v(a))); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 3)); p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, .7F); p.displayClientMessage(Component.translatable("codecinis.arcano.campana"), true); } }
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) { LLEVA.remove(p.getUUID()); pone(p); cuenta(p); } }
}
