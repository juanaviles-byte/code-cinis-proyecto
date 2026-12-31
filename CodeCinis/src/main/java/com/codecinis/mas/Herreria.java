package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.core.herreria.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.maestro.Maestro;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * El trato: lo que cada clase le hace a un mineral antes de ponerlo en un arma. El mineral dice que hace, el trato dice cuando y a
 * que precio. Aqui solo se cuenta lo que pasa y se cumple lo que el {@link Motor} pide; las reglas estan alla, sin Minecraft.
 */
public final class Herreria {
    private static final String QUE = "herreria"; public static final String TRATO = "trato"; private static final int CUESTA = 4;
    private static final Map<Item, Integer> DE = new LinkedHashMap<>(); private static final Set<Integer> RAROS = Set.of(3, 4, 38, 20, 28);
    private record Pendiente(long cuando, Runnable haz) { }
    /** Lo que el juego recuerda de cada jugador entre un suceso y otro. */
    private static final class E { final Contexto c = new Contexto(); final Obra[] sale = {new Obra(), new Obra()}; final Map<Integer, Motor.Pieza> pieza = new HashMap<>(); final List<Pendiente> luego = new ArrayList<>(); long golpe = -999, partio = -999, avisa; Vec3 antes = Vec3.ZERO, desde = Vec3.ZERO; boolean agacha, arde; int brasa = -1, dano = -1; UUID seguido; CompoundTag ultimo; int dicho = -1; float guardado; long protege; }
    private static final Map<UUID, E> QUIEN = new HashMap<>(); private static boolean dentro;
    private Herreria() { }

    /** Los objetos de los que sale ese mineral. */
    public static List<Item> objetosDe(String mineral) { List<Item> l = new ArrayList<>(); DE.forEach((i, m) -> { if (Mineral.clave(m).equals(mineral)) l.add(i); }); return l; }
    static void conecta() { Hilo.atiende(QUE, (p, t) -> { if (t.getString("hace").equals("trata")) trata(p, t.getInt("n")); cuenta(p); }); }
    private static E de(Player p) { return QUIEN.computeIfAbsent(p.getUUID(), u -> new E()); }
    private static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    /** El trato de esa clase. Las que todavia no tienen uno usan el de su pilar. */
    public static int tratoDe(int clase) { int t = Trato.de(clase); return t != Trato.NINGUNO || clase < 25 ? t : Trato.IMBUIDO; }

    /** Que mineral es ese objeto, o -1. */
    public static int mineral(ItemStack s) {
        if (DE.isEmpty()) { String[] n = {"iron_ingot", "copper_ingot", "gold_ingot", "netherite_scrap", "diamond", "quartz", "amethyst_shard", "bone", "", "leather", "blaze_powder", "glowstone_dust", "sculk", "codecinis:ambar", "redstone", "lapis_lazuli", "obsidian", "slime_ball", "emerald", "phantom_membrane", "ender_pearl", "magma_cream", "glass", "packed_ice", "prismarine_crystals", "honeycomb", "moss_block", "clay_ball", "ghast_tear", "bell", "sandstone", "pointed_dripstone", "", "book", "candle", "nether_wart", "string", "coal", "echo_shard", "deepslate", "spider_eye", "chorus_fruit", "flint", "gold_nugget", "brick", "sunflower", "nautilus_shell", "fermented_spider_eye", "cactus", "feather"};
            for (int i = 0; i < n.length; i++) if (!n[i].isEmpty()) DE.put(BuiltInRegistries.ITEM.get(new ResourceLocation(n[i])), i); DE.put(BuiltInRegistries.ITEM.get(new ResourceLocation("codecinis:brasa_viva")), 10); DE.put(BuiltInRegistries.ITEM.get(new ResourceLocation("codecinis:costra_fraguada")), 39);
            // Los nuestros, con su propio nombre.
            for (String x : com.codecinis.objetos.Minas.MINERALES) for (int i = 0; i < Mineral.CUANTOS; i++) if (Mineral.clave(i).equals(x)) DE.put(BuiltInRegistries.ITEM.get(new ResourceLocation("codecinis:" + x)), i); }
        if (s.isEmpty()) return -1; if (s.is(ItemTags.PLANKS)) return 8; if (s.is(ItemTags.WOOL)) return 32; return DE.getOrDefault(s.getItem(), -1);
    }
    public static int cuesta(int mineral) { return RAROS.contains(mineral) ? 1 : CUESTA; }
    public static boolean arma(ItemStack s) { return !s.isEmpty() && (s.getItem() instanceof ProjectileWeaponItem || s.getItem() instanceof TridentItem || !s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).isEmpty()); }
    /** Mineral por cien mas el trato, o -1. */
    public static int lee(ItemStack s) { if (s.isEmpty() || !s.hasTag() || !s.getTag().contains(TRATO, 10)) return -1; CompoundTag t = s.getTag().getCompound(TRATO); int m = t.getInt("m"), q = t.getInt("t"); return m < 0 || m >= Mineral.CUANTOS || q < 0 || q >= Trato.CUANTOS ? -1 : m * 100 + q; }
    static void pone(ItemStack s, int mineral, int trato) { CompoundTag t = new CompoundTag(); t.putInt("m", mineral); t.putInt("t", trato); s.getOrCreateTag().put(TRATO, t); }
    /** Lo que sale del Fogon ya lleva el trato de quien lo forjo, con el metal de su punta. */
    public static void deClase(ServerPlayer p, ItemStack arma, int metal) { int t = tratoDe(clase(p)); if (t != Trato.NINGUNO) pone(arma, metal, t); }

    static void cuenta(ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putInt("trato", tratoDe(clase(p))); t.putBoolean("cerca", cerca(p)); Hilo.a(p, QUE, t); }
    private static boolean cerca(ServerPlayer p) { return Mueble.cerca(p, Blocks.ANVIL) || Mueble.cerca(p, Blocks.CHIPPED_ANVIL) || Mueble.cerca(p, Blocks.DAMAGED_ANVIL); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.trata." + c, con), true); }
    private static void trata(ServerPlayer p, int m) {
        int q = tratoDe(clase(p)); ItemStack s = p.getMainHandItem(); if (q == Trato.NINGUNO) { di(p, "clase"); return; } if (!cerca(p)) { di(p, "yunque"); return; } if (!arma(s)) { di(p, "arma"); return; } if (m < 0 || m >= Mineral.CUANTOS) return; int c = cuesta(m), hay = 0; for (ItemStack x : p.getInventory().items) if (mineral(x) == m) hay += x.getCount();
        if (!p.getAbilities().instabuild) { if (hay < c) { di(p, "falta", c); return; } for (ItemStack x : p.getInventory().items) if (c > 0 && mineral(x) == m) { int k = Math.min(c, x.getCount()); x.shrink(k); c -= k; } }
        pone(s, m, q); com.codecinis.aprende.Aprende.hizo(p, "trata"); com.codecinis.camino.Sucesos.metal(p, Mineral.clave(m)); ServerLevel l = p.serverLevel(); l.playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, .8F, 1.2F); l.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, .4F, 1.4F); granos(p, p, m, q); di(p, "listo", Component.translatable("codecinis.trato." + Trato.CLAVE[q]), Component.translatable("codecinis.metal." + Mineral.clave(m)));
    }
    /** Los pixeles del arma se sueltan con el movimiento de su trato. */
    static void granos(ServerPlayer p, Entity donde, int m, int t) { CompoundTag g = new CompoundTag(); g.putInt("ser", donde.getId()); g.putInt("de", p.getId()); g.putInt("m", m); g.putInt("t", t); Hilo.aTodos(p, "trato", g); }

    // ------------------------------------------------------------------ que arma vale

    /** La de la mano. Transformado o cubierto por la piel, la ultima que empuño: el cuerpo nuevo la lleva puesta. */
    static int lleva(ServerPlayer p) {
        E e = de(p); int n = lee(p.getMainHandItem()); if (n >= 0) { if (e.ultimo == null || e.ultimo.getInt("n") != n) { e.ultimo = new CompoundTag(); e.ultimo.putInt("n", n); Hilo.guarda(p, QUE, e.ultimo); } return n; } if (!sinManos(p)) return -1; if (e.ultimo == null) e.ultimo = Hilo.lee(p, QUE); return e.ultimo.contains("n") ? e.ultimo.getInt("n") : -1;
    }
    static boolean sinManos(ServerPlayer p) { return com.codecinis.cuerpos.Cuerpos.ocupado(p) || clase(p) == com.codecinis.soberano.ClaseDePrueba.INGENIERO && com.codecinis.ingeniero.Ingeniero.cubierto(p) || com.codecinis.metal.Colada.puesto(p) && p.getMainHandItem().isEmpty(); }

    // ------------------------------------------------------------------ lo que pasa

    private static Contexto mira(ServerPlayer p, E e, int suceso, @Nullable LivingEntity q) {
        Contexto c = e.c; ServerLevel l = p.serverLevel(); BlockPos b = p.blockPosition(); long t = l.getGameTime(); c.suceso = suceso; c.ahora = (int) (t & 0x3FFFFFFF); c.noche = l.isNight(); c.hora = (int) (l.getDayTime() % 24000); c.luna = l.getMoonPhase(); c.mojado = p.isInWaterRainOrBubble(); c.oscuro = l.getMaxLocalRawBrightness(b) < 7; c.sol = l.canSeeSky(b); BlockState s = l.getBlockState(b.below()); c.suelo = p.isInWater() ? Contexto.AGUA : s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.BASE_STONE_NETHER) || p.isOnFire() ? Contexto.BRASA : !p.onGround() ? Contexto.AIRE : Contexto.TIERRA;
        float temp = l.getBiome(b).value().getBaseTemperature(); c.clima = l.isThundering() ? Contexto.TORMENTA : temp < .16F ? Contexto.NIEVE : l.isRaining() ? Contexto.LLUVIA : temp > 1.5F ? Contexto.SECO : Contexto.DESPEJADO; c.agachado = p.isShiftKeyDown(); c.vida = p.getHealth() / p.getMaxHealth(); c.sinPelea = (int) Math.min(9999, t - e.golpe); if (c.sinPelea > 160) { c.pelea++; e.partio = t; c.racha = 0; } c.enPelea = (int) (t - e.partio); c.nivel = Math.min(3, p.getMainHandItem().getEnchantmentTags().size()); c.deuda = p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::debt).orElse(0); ItemStack m = p.getMainHandItem(); c.desgaste = m.isDamageableItem() ? m.getDamageValue() / (float) m.getMaxDamage() : 0;
        c.cerca = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), x -> Maestro.enemigo(x, p)).size(); LivingEntity amigo = amigo(p, 10); c.amigo = amigo != null; c.amigoASalvo = amigo != null && amigo.getHealth() > amigo.getMaxHealth() * .6F; c.proyectil = false; c.cargado = p.isSprinting() || p.fallDistance > 0;
        if (q != null) { c.tipo = Math.floorMod(BuiltInRegistries.ENTITY_TYPE.getId(q.getType()), 997); c.forma = q.getMobType() == MobType.UNDEAD ? 0 : q.getMobType() == MobType.ARTHROPOD ? 1 : q.fireImmune() ? 3 : q.getBbHeight() > 2.2F ? 4 : 2; c.notado = q instanceof Mob k && k.getTarget() == p; Vec3 v = q.getViewVector(1), h = p.position().subtract(q.position()).normalize(); c.espalda = v.x * h.x + v.z * h.z < -.2; }
        return c;
    }
    @Nullable private static LivingEntity amigo(ServerPlayer p, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), x -> x != p && x.isAlive() && (x instanceof Player || x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) || x instanceof com.codecinis.maestro.Esbirro)).stream().min(Comparator.comparingDouble(x -> x.getHealth() / x.getMaxHealth())).orElse(null); }

    private static void pasa(ServerPlayer p, int suceso, @Nullable LivingEntity q, boolean tiro, float dano) {
        if (dentro) return; int n = lleva(p); if (n < 0) return; E e = de(p); Contexto c = mira(p, e, suceso, q); c.proyectil = tiro; if (suceso == Mineral.GOLPE && q != null) { c.tramo = (float) e.desde.distanceTo(p.position()); e.desde = p.position(); c.racha = e.seguido != null && e.seguido.equals(q.getUUID()) ? c.racha + 1 : 1; e.seguido = q.getUUID(); c.ritmo = c.ahora - e.golpe >= 9 && c.ahora - e.golpe <= 26; }
        int m = n / 100, t = n % 100; Motor.Pieza z = e.pieza.computeIfAbsent(n, k -> { Aleacion a = new Aleacion(m, m, 4); return new Motor.Pieza(a, t, a, t, m); }); z.sintonia[0] = Sintonia.de(clase(p), m); int k = Motor.pasa(z, c, e.sale); c.anduvo = c.corrio = 0; if (suceso == Mineral.GOLPE || suceso == Mineral.RECIBE) e.golpe = p.level().getGameTime(); if (k == 0) return;
        Obra o = e.sale[0]; granos(p, q == null ? p : q, m, t); suena(p, t); Verbo v = o.verbo, w = o.otroVerbo; float vale = o.vale, otra = o.otraFuerza; int quien = o.quien; float dura = o.dura, lejos = o.lejos, pasa = o.pasa; if (o.deuda > 0) p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> d.addDebt(1));
        for (int i = 0; i < Math.max(1, o.veces); i++) { float f = Math.max(.2F, 1 - (o.baja < 1 ? o.baja * i : 0)); int espera = o.espera + i * o.cada; Runnable r = () -> { obra(p, v, vale * f, dura, quien, lejos, q, dano); if (w != null) obra(p, w, normal(w) * otra * f, dura, quien, lejos, q, dano); if (pasa > 0 && q != null) for (LivingEntity x : cerca(p, q, 2.5)) { obra(p, v, vale * pasa, dura, Obra.NATURAL, 0, x, dano); break; } }; if (espera <= 0) r.run(); else if (e.luego.size() < 24) e.luego.add(new Pendiente(p.level().getGameTime() + espera, r)); }
    }
    private static float normal(Verbo v) { return switch (v) { case HIERE, QUEMA, PERFORA, CURA, ASTILLA, REPARA, SALTA -> 2; case FRENA, EMBARRA, REVELA, IMPULSA, AFIRMA -> 3; default -> 1; }; }
    private static void suena(ServerPlayer p, int t) { E e = de(p); long a = p.level().getGameTime(); if (a - e.avisa < 12) return; e.avisa = a; SoundEvent[] s = {SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.CHAIN_HIT, SoundEvents.COPPER_HIT, SoundEvents.SOUL_ESCAPE, SoundEvents.AMETHYST_CLUSTER_HIT}; p.level().playSound(null, p.blockPosition(), s[t % s.length], SoundSource.PLAYERS, .6F, .7F + (t % 8) * .1F); }
    private static List<LivingEntity> cerca(ServerPlayer p, LivingEntity q, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, q.getBoundingBox().inflate(r), x -> x != q && Maestro.enemigo(x, p)); }
    private static void hiere(ServerPlayer p, LivingEntity q, float n, boolean coraza) { if (n <= 0 || !q.isAlive()) return; dentro = true; try { q.invulnerableTime = 0; DamageSource s = coraza ? p.damageSources().indirectMagic(p, p) : p.damageSources().playerAttack(p); q.hurt(s, Math.min(6, n)); } finally { dentro = false; } }
    private static void ef(LivingEntity q, MobEffect e, float segundos, int nivel) { q.addEffect(new MobEffectInstance(e, Math.max(10, (int) (segundos * 20)), nivel)); }

    /** Cada verbo, una sola vez, sin saber de minerales ni de tratos. */
    private static void obra(ServerPlayer p, Verbo v, float n, float dura, int quien, float lejos, @Nullable LivingEntity q, float dano) {
        if (!p.isAlive()) return; ServerLevel l = p.serverLevel(); LivingEntity yo = p; if (quien == Obra.AMIGO) { LivingEntity a = amigo(p, 10); if (a != null) yo = a; } List<LivingEntity> son = q == null ? List.of() : quien == Obra.ZONA || lejos > 0 ? new ArrayList<>(cerca(p, q, Math.max(2.5, lejos))) : new ArrayList<>(); if (q != null) son.add(0, q); if (son.size() > 5) son = son.subList(0, 5);
        for (LivingEntity x : son) { if (!x.isAlive() || x == p) continue; float f = x == q ? 1 : .6F; Vec3 h = x.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            switch (v) {
                case HIERE, AFINA, MUDA, REPITE -> hiere(p, x, n * f, false); case PERFORA -> hiere(p, x, n * f, true); case QUEMA, TIZNA -> x.setSecondsOnFire(Math.max(1, Math.round(n * dura * f))); case FRENA, EMBARRA -> ef(x, MobEffects.MOVEMENT_SLOWDOWN, n * dura * f, v == Verbo.EMBARRA ? 2 : 1); case EMPUJA -> x.knockback(.5 * n * f, -h.x, -h.z); case ATRAE -> x.knockback(.35 * Math.min(3, n) * f, h.x, h.z);
                case LEVANTA -> { x.setDeltaMovement(x.getDeltaMovement().add(0, Math.min(.9, .55 * n), 0)); x.hurtMarked = true; } case CORRE, VUELTA -> { double g = p.getRandom().nextBoolean() ? 1 : -1; x.knockback(.45 * Math.min(2, n), h.z * g, -h.x * g); if (v == Verbo.VUELTA) { x.setYRot(x.getYRot() + 180); x.yHeadRot = x.getYRot(); if (x instanceof Mob m) m.getNavigation().stop(); } } case REVELA -> ef(x, MobEffects.GLOWING, n * dura, 0); case ASTILLA -> { ef(x, MobEffects.WITHER, Math.min(5, n * dura), 0); } case TRASPASA -> { for (MobEffectInstance i : List.copyOf(p.getActiveEffects())) if (!i.getEffect().isBeneficial()) { x.addEffect(new MobEffectInstance(i.getEffect(), 100, i.getAmplifier())); p.removeEffect(i.getEffect()); break; } }
                case INTERRUMPE -> { if (x instanceof Mob m) { m.getNavigation().stop(); m.setTarget(null); } ef(x, MobEffects.WEAKNESS, n * dura * 2, 0); if (x instanceof net.minecraft.world.entity.monster.Creeper c) c.setSwellDir(-1); } case ALCANZA, SALTA, COMPARTE -> { if (x == q) for (LivingEntity y : cerca(p, q, 4)) { hiere(p, y, n, false); granos(p, y, v == Verbo.SALTA ? 14 : 36, 0); break; } } case PINCHA, DEVUELVE -> hiere(p, x, n, false); default -> { }
            } }
        switch (v) {
            case SABIDURIA -> p.giveExperiencePoints(Math.round(n)); case CURA -> yo.heal(n); case ANIMA -> { LivingEntity a = amigo(p, 12); if (a != null) a.heal(n * 1.5F); else p.heal(n * .3F); } case REPARA -> { ItemStack s = p.getMainHandItem(); if (s.isDamaged()) s.setDamageValue(Math.max(0, s.getDamageValue() - Math.round(n))); } case IMPULSA -> ef(yo, MobEffects.MOVEMENT_SPEED, n * dura, 0); case SUELTA -> { yo.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); yo.removeEffect(MobEffects.DIG_SLOWDOWN); yo.removeEffect(MobEffects.WEAKNESS); ef(yo, MobEffects.MOVEMENT_SPEED, Math.max(1, n * .5F), 0); } case FLOTA -> { ef(yo, MobEffects.SLOW_FALLING, n * dura, 0); ef(yo, MobEffects.JUMP, n * dura, 1); }
            case AFIRMA, ABSORBE -> de(p).guardado = Math.min(4, de(p).guardado + n); case PROTEGE -> { LivingEntity a = amigo(p, 10); ef(a == null ? yo : a, MobEffects.DAMAGE_RESISTANCE, Math.max(2, n * 2 * dura), 0); } case GUARDA -> { if (q != null) hiere(p, q, n, false); } case ESQUIVA -> ef(yo, MobEffects.DAMAGE_RESISTANCE, Math.max(1, n), 1); case AVISA -> { for (LivingEntity x : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(Math.min(14, n)), x -> Maestro.enemigo(x, p))) ef(x, MobEffects.GLOWING, 3, 0); } case SILENCIA -> { for (Mob m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), m -> m.getTarget() == p && m.distanceToSqr(p) > 36 && p.isShiftKeyDown())) m.setTarget(null); }
            case ALARGA -> { if (q != null) for (MobEffectInstance i : List.copyOf(q.getActiveEffects())) if (!i.getEffect().isBeneficial()) q.addEffect(new MobEffectInstance(i.getEffect(), i.getDuration() + 40, i.getAmplifier())); if (q != null && q.isOnFire()) q.setSecondsOnFire(4); } case VUELVE -> { if (p.getHealth() < p.getMaxHealth() * .35F) p.heal(n * 2); } case BOTIN -> { if (q != null && !(q instanceof Player) && p.getRandom().nextFloat() < Math.min(.6F, n * .2F)) q.spawnAtLocation(new ItemStack(q.getMobType() == MobType.UNDEAD ? Items.BONE : Items.GOLD_NUGGET, 1 + p.getRandom().nextInt(2))); } default -> { }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW) public static void alHerir(LivingHurtEvent e) {
        if (e.getEntity().level().isClientSide || dentro) return;
        if (e.getEntity() instanceof ServerPlayer p) { E x = de(p); if (x.guardado > 0) { float q = Math.min(x.guardado, e.getAmount() * .5F); e.setAmount(e.getAmount() - q); x.guardado = 0; } Entity a = e.getSource().getEntity(); if (a instanceof LivingEntity m && a != p) { pasa(p, Mineral.RECIBE, m, e.getSource().getDirectEntity() instanceof Projectile, e.getAmount()); x.c.efecto = e.getSource().is(DamageTypeTags.IS_FIRE) || m.isOnFire() ? Verbo.QUEMA.ordinal() : e.getSource().getDirectEntity() instanceof Projectile ? Verbo.PINCHA.ordinal() : Verbo.EMPUJA.ordinal(); } }
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p && e.getAmount() > .5F && (e.getSource().getDirectEntity() == p || e.getSource().getDirectEntity() instanceof Projectile)) pasa(p, Mineral.GOLPE, e.getEntity(), e.getSource().getDirectEntity() != p, e.getAmount());
    }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p && !dentro) pasa(p, Mineral.VENCE, e.getEntity(), false, 0); }
    @SubscribeEvent public static void alSaltar(LivingEvent.LivingJumpEvent e) { if (e.getEntity() instanceof ServerPlayer p) pasa(p, Mineral.SALTO, null, false, 0); }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p)) return; E e = QUIEN.get(p.getUUID()); if (e == null) { if (p.tickCount % 20 != 0 || lee(p.getMainHandItem()) < 0 && !sinManos(p)) return; e = de(p); e.antes = e.desde = p.position(); }
        if (p.tickCount % 20 == 3) { int n = sinManos(p) ? lleva(p) : -1, m = n < 0 ? -1 : n / 100; if (m != e.dicho || m >= 0 && p.tickCount % 200 == 3) { e.dicho = m; CompoundTag q = new CompoundTag(); q.putInt("ser", p.getId()); q.putInt("m", m); Hilo.aTodos(p, "lleva", q); } }
        long t = p.level().getGameTime(); if (!e.luego.isEmpty()) for (Pendiente x : List.copyOf(e.luego)) if (x.cuando <= t) { e.luego.remove(x); x.haz.run(); } if (p.tickCount % 5 != 0) return;
        double d = p.position().distanceTo(e.antes); e.antes = p.position(); if (d < 8) { if (p.isSprinting()) e.c.corrio += d; e.c.anduvo += d; } if (p.isShiftKeyDown() && !e.agacha) pasa(p, Contexto.AGACHA, null, false, 0); e.agacha = p.isShiftKeyDown(); if (p.isOnFire() && !e.arde) pasa(p, Contexto.FUEGO, null, false, 0); e.arde = p.isOnFire(); int b = p.getCapability(PlayerDataEvents.DATA).map(x -> x.emberAt(t)).orElse(0); if (e.brasa >= 0 && b < e.brasa - 1) pasa(p, Contexto.CONJURO, null, false, 0); e.brasa = b; int g = p.getMainHandItem().getDamageValue(); if (e.dano >= 0 && g < e.dano - 8) pasa(p, Contexto.REPARADA, null, false, 0); e.dano = g; if (p.tickCount % 20 == 0 && d > .4) pasa(p, Mineral.PASO, null, false, 0);
    }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { QUIEN.remove(e.getEntity().getUUID()); }
}
