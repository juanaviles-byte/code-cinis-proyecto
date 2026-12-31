package com.codecinis.armadura;

import com.codecinis.core.*;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * Toda armadura responde a la clase de quien la lleva. La clase dice qué hace; el material, cómo; la pieza, cuándo.
 * No pega más, no cambia el objeto y vale para las armaduras de cualquier mod.
 */
public final class Reaccion {
    private static final Map<Integer, String[]> HACE = new HashMap<>();
    private static final Map<Integer, Integer> COLOR = new HashMap<>();
    private static final Map<UUID, long[]> VUELVE = new HashMap<>();
    /** Ticks hasta que cada pieza responde otra vez: casco, peto, pantalones, botas. */
    private static final int[] DESCANSO = {400, 240, 300, 200};
    /** Para probar: la última que respondió. */
    public static String ultima = "";
    private Reaccion() { }

    public static void conecta() {
        lee("/data/codecinis/armadura.json").entrySet().forEach(e -> HACE.put(Integer.parseInt(e.getKey()), e.getValue().getAsString().split(" ")));
        lee("/assets/codecinis/armadura/vetas.json").entrySet().forEach(e -> COLOR.put(Integer.parseInt(e.getKey()), Integer.parseInt(e.getValue().getAsJsonObject().get("b").getAsString(), 16)));
        MinecraftForge.EVENT_BUS.register(Reaccion.class);
    }
    private static JsonObject lee(String f) { try (InputStream i = Reaccion.class.getResourceAsStream(f)) { return JsonParser.parseReader(new InputStreamReader(i, StandardCharsets.UTF_8)).getAsJsonObject(); } catch (IOException e) { throw new UncheckedIOException(e); } }

    // ------------------------------------------------------------------ cuándo

    /** Quien está fijando al jugador justo ahora, y si la respuesta lo soltó. */
    private static Entity fija; private static boolean solto;
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alFijar(LivingChangeTargetEvent e) { if (!e.isCanceled() && e.getNewTarget() instanceof ServerPlayer p && e.getEntity() instanceof Enemy && e.getEntity().distanceToSqr(p) < 24 * 24) { fija = e.getEntity(); solto = false; try { responde(p, EquipmentSlot.HEAD, e.getEntity()); } finally { fija = null; } if (solto) e.setCanceled(true); } }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alDoler(LivingDamageEvent e) { if (!e.isCanceled() && e.getAmount() > 0 && e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() instanceof LivingEntity q && q != p) responde(p, EquipmentSlot.CHEST, q); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alCaer(LivingFallEvent e) { if (!e.isCanceled() && e.getDistance() >= 3 && e.getEntity() instanceof ServerPlayer p && !p.getAbilities().flying) responde(p, EquipmentSlot.FEET, cercano(p, 8)); }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) { if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 10 == 0 && p.isSprinting() && listo(p, 2)) { LivingEntity q = cercano(p, 10); if (q instanceof Mob m && m.getTarget() == p) responde(p, EquipmentSlot.LEGS, q); } }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { VUELVE.clear(); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { VUELVE.remove(e.getEntity().getUUID()); }

    private static int lugar(EquipmentSlot s) { return switch (s) { case HEAD -> 0; case CHEST -> 1; case LEGS -> 2; default -> 3; }; }
    private static boolean listo(ServerPlayer p, int k) { long[] v = VUELVE.get(p.getUUID()); return v == null || p.level().getGameTime() >= v[k] || v[k] - p.level().getGameTime() > 2000; }
    private static LivingEntity cercano(ServerPlayer p, double d) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(d), x -> x instanceof Enemy && x.isAlive()).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null); }

    // ------------------------------------------------------------------ cómo

    private record Modo(float dura, float descansa, int fuerza, boolean todos, int gasta) { }
    private static Modo modo(ServerPlayer p, ArmorItem a, Pillar q) {
        if (q != null) { boolean suyo = p.getCapability(PlayerDataEvents.DATA).map(d -> Armaduras.suyo(d.archetype(), q)).orElse(false); return new Modo(suyo ? 1.5F : 1, suyo ? .75F : 1, 0, suyo && Armaduras.completa(p, q), 0); }
        return switch (a.getMaterial().getName()) {
            case "leather" -> new Modo(.7F, .6F, 0, false, 0); case "chainmail" -> new Modo(1, 1, 0, true, 0); case "iron" -> new Modo(1, 1, 0, false, 0); case "gold" -> new Modo(1, 1, 1, false, 3); case "diamond" -> new Modo(1.5F, 1, 0, false, 0); case "netherite" -> new Modo(1.5F, .75F, 0, false, 0);
            case "turtle" -> new Modo(p.isInWater() ? 2 : 1, 1, 0, false, 0); default -> new Modo(1 + Math.min(4, a.getToughness()) * .15F, 1, 0, false, 0); };
    }

    // ------------------------------------------------------------------ qué

    /** Lo que suma la armadura de cada pilar, en el orden de los pilares. */
    private static final String[] PILAR = {"limpia", "otro:glowing:0:6", "olvida", "otro:weakness:0:4", "suyos:regeneration:0:3", "repara:3", "yo:resistance:0:3"};
    private static final String[] NADA = {};

    private static void responde(ServerPlayer p, EquipmentSlot s, LivingEntity otro) {
        int k = lugar(s), clase = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); String[] h = HACE.getOrDefault(clase, NADA); ItemStack i = p.getItemBySlot(s); Pillar q = Armaduras.pilar(i); if (h.length == 0 && q == null || p.isSpectator() || !(i.getItem() instanceof ArmorItem a) || !listo(p, k)) return;
        Modo m = modo(p, a, q); boolean hizo = false; for (String o : h) if (hizo || !o.startsWith("hambre")) hizo |= hace(p, i, otro, m, o); if (q != null) hizo |= hace(p, i, otro, m, PILAR[q.ordinal()]); if (!hizo) { VUELVE.computeIfAbsent(p.getUUID(), u -> new long[4])[k] = p.level().getGameTime() + 10; return; } ultima = clase + " " + s.getName() + " " + a.getMaterial().getName();
        VUELVE.computeIfAbsent(p.getUUID(), u -> new long[4])[k] = p.level().getGameTime() + (long) (DESCANSO[k] * m.descansa); if (m.gasta > 0) i.hurtAndBreak(m.gasta, p, x -> x.broadcastBreakEvent(s));
        int c = COLOR.getOrDefault(clase, 0xFFFFFF); double y = switch (k) { case 0 -> 1.7; case 1 -> 1.2; case 2 -> .7; default -> .15; }; p.serverLevel().sendParticles(new DustParticleOptions(new org.joml.Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), .9F), p.getX(), p.getY() + y, p.getZ(), 14, .35, .12, .35, 0);
        p.level().playSound(null, p.blockPosition(), a.getMaterial().getEquipSound(), SoundSource.PLAYERS, .7F, 1.35F);
    }
    private static boolean hace(ServerPlayer p, ItemStack i, LivingEntity otro, Modo m, String o) {
        ServerLevel l = p.serverLevel(); int b = o.indexOf('|'); if (b > 0) { if (o.startsWith("dia") != l.isDay()) return false; o = o.substring(b + 1); } String[] q = o.split(":"); float n = q.length == 2 && !q[1].equals("limpia") ? Float.parseFloat(q[1]) : 0;
        switch (q[0]) {
            case "yo" -> { return pone(p, p, q, m); }
            case "otro" -> { if (otro == null || !otro.isAlive()) return false; boolean r = pone(p, otro, q, m); if (m.todos) for (LivingEntity x : malos(p, 4)) if (x != otro) pone(p, x, q, m); return r; }
            case "cerca" -> { return a(p, malos(p, m.todos ? 7 : 5), q, m); }
            case "lejos" -> { return a(p, malos(p, 24), q, m); }
            case "suyos" -> { return a(p, suyos(p, m.todos ? 10 : 7), q, m); }
            case "bestias" -> { return a(p, l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), x -> x instanceof OwnableEntity w && p.getUUID().equals(w.getOwnerUUID())), q, m); }
            case "limpia" -> { return limpia(p); }
            case "sana" -> { if (p.getHealth() >= p.getMaxHealth()) return false; p.heal(n + m.fuerza); return true; }
            case "hambre" -> { p.causeFoodExhaustion(n); return false; }
            case "repara" -> { return repara(i, (int) n * (1 + m.fuerza)); }
            case "repara_todo" -> { boolean r = false; for (ItemStack x : p.getArmorSlots()) r |= repara(x, (int) n * (1 + m.fuerza)); return r; }
            case "empuja" -> { List<LivingEntity> v = malos(p, m.todos ? 5 : 3.5); for (LivingEntity x : v) { x.knockback(n + m.fuerza * .4, p.getX() - x.getX(), p.getZ() - x.getZ()); x.hurtMarked = true; } return !v.isEmpty(); }
            case "olvida" -> { boolean r = false; for (LivingEntity x : malos(p, m.todos ? 12 : 8)) if (x instanceof Mob w && (w.getTarget() == p || w == fija) && !(x.getMaxHealth() > 100)) { w.setTarget(null); w.getNavigation().stop(); r = true; if (w == fija) solto = true; } return r; }
            case "calma" -> { if (!(otro instanceof Mob w) || w.getMaxHealth() > 100) return false; if (w == fija) solto = true; w.setTarget(null); w.getNavigation().stop(); pone(p, w, new String[] {"", "weakness", "0", "4"}, m); return true; }
            case "revela" -> { boolean r = false; for (LivingEntity x : malos(p, 16)) if (x.isInvisible() || !p.hasLineOfSight(x)) r |= pone(p, x, new String[] {"", "glowing", "0", "8"}, m); return r; }
            case "salto" -> { if (otro == null) return false; Vec3 v = p.position().subtract(otro.position()).multiply(1, 0, 1).normalize().scale(n + m.fuerza * .2); p.push(v.x, .32, v.z); p.hurtMarked = true; l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .4, p.getZ(), 10, .2, .1, .2, .03); return true; }
            case "elemento" -> { String f = p.isOnFire() || p.isInLava() || l.dimension() == net.minecraft.world.level.Level.NETHER ? "fire_resistance" : p.isInWater() ? "water_breathing" : p.fallDistance > 2 ? "slow_falling" : "resistance"; if (p.getTicksFrozen() > 0) p.setTicksFrozen(0); return pone(p, p, new String[] {"", f, "0", "6"}, m); }
            case "lugar" -> { float t = l.getBiome(p.blockPosition()).value().getBaseTemperature(); if (p.isInWater()) return pone(p, p, new String[] {"", "water_breathing", "0", "10"}, m); if (t < .3F) return a(p, malos(p, 5), new String[] {"", "slowness", "1", "5"}, m); return pone(p, p, new String[] {"", t > 1 ? "fire_resistance" : "regeneration", "0", t > 1 ? "8" : "4"}, m); }
            case "brasa" -> { var d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null) return false; long g = l.getGameTime(); d.setEmber(Math.min(100, d.emberAt(g) + (int) n * (1 + m.fuerza)), g); return true; }
            case "enjambre" -> { return com.codecinis.metal.vivo.Enjambre.bebe(p, (int) n * (1 + m.fuerza)); }
            case "esporas" -> { l.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, p.getX(), p.getY() + 1, p.getZ(), 24, 1.2, .5, 1.2, 0); return false; }
            case "arena" -> { l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), p.getX(), p.getY() + 1, p.getZ(), 18, .4, .5, .4, .02); return false; }
            default -> { return false; }
        }
    }
    private static boolean a(ServerPlayer p, List<LivingEntity> v, String[] q, Modo m) { boolean r = false; for (LivingEntity x : v) r |= q[1].equals("limpia") ? limpia(x) : pone(p, x, q, m); return r; }
    private static boolean pone(ServerPlayer p, LivingEntity x, String[] q, Modo m) { MobEffect f = BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation(q[1])); return f != null && x.addEffect(new MobEffectInstance(f, Math.max(10, (int) (Integer.parseInt(q[3]) * 20 * m.dura)), Integer.parseInt(q[2]) + m.fuerza, false, false, true), p); }
    private static boolean limpia(LivingEntity x) { for (MobEffectInstance f : new ArrayList<>(x.getActiveEffects())) if (f.getEffect().getCategory() == MobEffectCategory.HARMFUL) { x.removeEffect(f.getEffect()); return true; } return false; }
    private static boolean repara(ItemStack i, int n) { if (!i.isDamaged()) return false; i.setDamageValue(Math.max(0, i.getDamageValue() - n)); return true; }
    private static List<LivingEntity> malos(ServerPlayer p, double d) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(d), x -> x instanceof Enemy && x.isAlive() && !(x instanceof OwnableEntity w && p.getUUID().equals(w.getOwnerUUID()))); }
    private static List<LivingEntity> suyos(ServerPlayer p, double d) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(d), x -> x != p && x.isAlive() && (x instanceof Player || x instanceof AbstractVillager || x instanceof OwnableEntity w && p.getUUID().equals(w.getOwnerUUID()))); }
}
