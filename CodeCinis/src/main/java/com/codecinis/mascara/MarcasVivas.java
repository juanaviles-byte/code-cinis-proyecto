package com.codecinis.mascara;

import com.codecinis.core.*;
import com.codecinis.core.mascara.Marcas;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import com.codecinis.manos.Manos;
import com.codecinis.memoria.Memoria;
import com.codecinis.soberano.*;
import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;

/**
 * Las marcas puestas a trabajar. Una marca no copia el poder de su clase: usa lo que esa clase dejó. Reconocida, ayuda siempre y de a
 * poco. Superada, pega una vez por pelea. Todo pasa cuando algo ocurre, o una vez por segundo.
 */
public final class MarcasVivas {
    private static final String QUE = "marcas";
    private static final class E {
        Marcas m = new Marcas(); boolean pelea, sucio;
        /** Lo que dejó el último golpe recibido, y de quién. */
        MobEffect guardo; String elemento = ""; UUID quien; final Map<EntityType<?>, Integer> vistos = new HashMap<>(); int parado; long cubre, fia, avisa;
    }
    private static final Map<UUID, E> DE = new HashMap<>();
    private static boolean dentro;
    private MarcasVivas() { }

    static void conecta() { net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(MarcasVivas.class); Hilo.atiende(QUE, MarcasVivas::pide); }
    private static E de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> { E e = new E(); CompoundTag t = Hilo.lee(p, QUE); e.m = Marcas.lee(t.getLongArray("g"), t.getByteArray("v")); return e; }); }
    private static void guarda(ServerPlayer p, E e) { CompoundTag t = new CompoundTag(); t.putLongArray("g", e.m.guarda()); t.putByteArray("v", e.m.cuentas()); Hilo.guarda(p, QUE, t); e.sucio = false; }
    private static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    /** La lleva puesta y ya la estudia; o es su clase. */
    static boolean lleva(ServerPlayer p) { return clase(p) == ClaseDePrueba.NUMERO || clase(p) >= 0 && Mascara.paso(p) >= Mascara.ESTUDIA; }

    /** Lo que otra clase deja: se ganó su marca. Lo puede llamar cualquier sistema donde se encuentre a alguien de esa clase. Falso si ya la tenía o no la lleva. */
    public static boolean gana(ServerPlayer p, int clase) { if (!lleva(p)) return false; E e = de(p); if (!e.m.gana(clase)) return false; dice(p, e, clase); return true; }
    private static void dice(ServerPlayer p, E e, int c) { guarda(p, e); p.displayClientMessage(Component.translatable("codecinis.marca.ganada", Component.translatable("codecinis.marca." + c)), true); suena(p, SoundEvents.ANVIL_LAND, .35F, 1.7F); suena(p, SoundEvents.AMETHYST_BLOCK_CHIME, .8F, .6F); Memoria.confirma(p, "marca_ganada", null, "", List.of()); cuenta(p); }
    private static void suena(ServerPlayer p, SoundEvent s, float v, float t) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, v, t); }

    private static void pide(ServerPlayer p, CompoundTag t) {
        if (!lleva(p)) return; E e = de(p); int c = t.getInt("c"), antes = tamano(p);
        switch (t.getString("hace")) {
            case "reconoce", "supera" -> { boolean s = t.getString("hace").equals("supera"); if (e.m.elige(c, s)) { if (s && clase(p) == ClaseDePrueba.NUMERO) Soberano.agrieta(p, Marcas.POR_SUPERAR); suena(p, s ? SoundEvents.ANVIL_USE : SoundEvents.SMITHING_TABLE_USE, .6F, s ? .7F : 1.2F); if (tamano(p) > antes) suena(p, SoundEvents.GLASS_BREAK, .7F, .6F); } }
            case "pone" -> { if (!e.m.pone(c)) p.displayClientMessage(Component.translatable("codecinis.marca.llena"), true); else suena(p, SoundEvents.ARMOR_EQUIP_IRON, .7F, 1.4F); }
            case "saca" -> { if (e.m.saca(c)) suena(p, SoundEvents.ARMOR_EQUIP_IRON, .7F, .9F); }
            default -> { }
        }
        guarda(p, e); cuenta(p);
    }
    /** La grieta de quien la lleva. En la clase que ella trae manda la suya, que ya se guardaba. */
    static int tamano(ServerPlayer p) { int g = de(p).m.tamano(); return clase(p) == ClaseDePrueba.NUMERO ? Math.max(g, com.codecinis.core.soberano.Vinculo.tamano(Soberano.grieta(p))) : g; }
    static void hereda(ServerPlayer p) { int falta = de(p).m.grieta() - Soberano.grieta(p); if (falta > 0) Soberano.agrieta(p, falta); }

    static void cuenta(ServerPlayer p) {
        if (!lleva(p)) return; E e = de(p); CompoundTag t = new CompoundTag(); ListTag l = new ListTag();
        for (int c = 0; c < 44; c++) if (e.m.modo(c) != Marcas.Modo.NADA || e.m.van(c) > 0) { CompoundTag x = new CompoundTag(); x.putInt("c", c); x.putInt("m", e.m.modo(c).ordinal()); x.putBoolean("p", e.m.puesta(c)); x.putInt("v", e.m.van(c)); l.add(x); }
        t.put("son", l); t.putInt("grieta", tamano(p)); t.putBoolean("lleva", true); Hilo.a(p, QUE, t); Mascara.avisa(p);
    }
    /** Para que se vean: clase por clase, con signo si va cortada, y el tamaño de la grieta. */
    static void vista(ServerPlayer p, CompoundTag t) { if (!lleva(p)) return; E e = de(p); int[] q = e.m.puestas(), v = new int[4]; for (int i = 0; i < 4; i++) v[i] = q[i] < 0 ? 0 : e.m.modo(q[i]) == Marcas.Modo.SUPERA ? -1 - q[i] : 1 + q[i]; t.putIntArray("m", v); t.putInt("g", tamano(p)); }

    // ------------------------------------------------------------------ pelear

    private static boolean ayuda(ServerPlayer p, int c) { return lleva(p) && de(p).m.ayuda(c); }
    private static void brasa(ServerPlayer p, int n) { p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { long g = p.level().getGameTime(); d.setEmber(Math.min(100, d.emberAt(g) + n), g); }); }
    private static void repara(ItemStack s, int n) { if (s.isDamaged()) s.setDamageValue(Math.max(0, s.getDamageValue() - n)); }
    private static void placas(ServerPlayer p, int n) { ItemStack peor = ItemStack.EMPTY; for (ItemStack s : p.getArmorSlots()) if (s.isDamaged() && (peor.isEmpty() || s.getDamageValue() * peor.getMaxDamage() > peor.getDamageValue() * s.getMaxDamage())) peor = s; repara(peor, n); }
    private static void brilla(LivingEntity q, int ticks) { q.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false)); }
    private static void suelta(ServerPlayer p, LivingEntity q) { if (q instanceof Mob m && m.getTarget() == p) { m.setTarget(null); m.getNavigation().stop(); m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false)); } }
    /** Tiñe un golpe con lo último que le hicieron. */
    private static void tine(String el, LivingEntity q) { switch (el) { case "fuego" -> q.setSecondsOnFire(3); case "frio" -> { q.setTicksFrozen(q.getTicksRequiredToFreeze() + 60); q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false)); } case "agua" -> q.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false)); case "rayo" -> q.knockback(.6, q.getRandom().nextDouble() - .5, q.getRandom().nextDouble() - .5); default -> { } } }

    @SubscribeEvent(priority = EventPriority.LOW) public static void alHerir(LivingHurtEvent ev) {
        if (dentro || ev.isCanceled() || ev.getAmount() <= 0) return; LivingEntity q = ev.getEntity(); DamageSource f = ev.getSource(); Entity a = f.getEntity();
        if (q instanceof ServerPlayer p && a != p && lleva(p)) recibe(p, ev, a instanceof LivingEntity x ? x : null);
        if (!(a instanceof ServerPlayer p) || q == p || !(q instanceof Enemy) || !lleva(p)) return; E e = de(p); float d = ev.getAmount(); boolean lejos = p.distanceTo(q) >= 12, magia = f.getDirectEntity() != p && !(f.getDirectEntity() instanceof AbstractArrow);
        if (clase(p) != ClaseDePrueba.NUMERO && magia) d *= e.m.fuerza();
        if (e.m.ayuda(10) && p.level().isDay()) d *= 1.05F; if (e.m.ayuda(21) && lejos) d *= 1.06F; if (e.m.ayuda(23) && q.hasEffect(MobEffects.GLOWING)) d *= 1.06F; if (e.m.ayuda(43) && com.codecinis.mas.Herreria.lee(p.getMainHandItem()) >= 0) d *= 1.05F;
        if (e.parado > 0) { d *= 1 + .05F * e.parado; e.parado = 0; }
        if (e.m.ayuda(3) || e.m.ayuda(14) || e.m.ayuda(23) && q.getRandom().nextInt(3) == 0) brilla(q, 80); if (e.m.ayuda(2) && e.guardo != null) { q.addEffect(new MobEffectInstance(e.guardo, 80, 0)); e.guardo = null; } if (e.m.ayuda(4) && !e.elemento.isEmpty()) { tine(e.elemento, q); e.elemento = ""; }
        if (e.m.ayuda(1) && p.getRandom().nextInt(4) == 0) for (Mob x : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(9), x -> x != q && x instanceof Enemy && x.getTarget() == p)) { suelta(p, x); break; }
        // Una superada por golpe, y cada una pega una sola vez en la pelea.
        int s = e.m.golpe(); if (s >= 0) { d *= 1.5F; int c = COLOR.applyAsInt(s); p.serverLevel().sendParticles(new DustParticleOptions(new org.joml.Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.1F), q.getX(), q.getY(.6), q.getZ(), 22, .3, .4, .3, 0); suena(p, SoundEvents.ANVIL_LAND, .3F, 1.4F); suena(p, SoundEvents.PLAYER_ATTACK_CRIT, 1, .7F); tine(e.elemento, q); }
        e.pelea = true; ev.setAmount(d);
    }
    /** El color de cada clase vive en el dibujo; aquí basta uno por pilar. */
    private static final java.util.function.IntUnaryOperator COLOR = c -> { for (Pillar q : Pillar.values()) if (com.codecinis.armadura.Armaduras.suyo(c, q)) return switch (q) { case VIRTUD -> 0xFFD070; case VIGILIA -> 0xBFE4F4; case ALQUIMIA -> 0xE88A32; case OFICIO -> 0x8CC26E; case TEMPLE -> 0xB9C0C8; case SOMBRAS -> 0x5A6478; case CORRUPCION -> 0xC8323A; }; return 0xFFC060; };

    private static void recibe(ServerPlayer p, LivingHurtEvent ev, LivingEntity a) {
        E e = de(p); float d = ev.getAmount(); DamageSource f = ev.getSource(); long t = p.level().getGameTime(); if (clase(p) != ClaseDePrueba.NUMERO) d *= e.m.quiebre();
        e.elemento = f.is(DamageTypeTags.IS_FIRE) ? "fuego" : f.is(DamageTypeTags.IS_FREEZING) ? "frio" : f.is(DamageTypeTags.IS_LIGHTNING) ? "rayo" : f.is(DamageTypeTags.IS_DROWNING) ? "agua" : e.elemento; for (MobEffectInstance x : p.getActiveEffects()) if (x.getEffect().getCategory() == MobEffectCategory.HARMFUL && !x.getEffect().isInstantenous()) e.guardo = x.getEffect();
        if (a != null) { e.pelea = true; e.quien = a.getUUID(); int van = e.vistos.merge(a.getType(), 1, Integer::sum); if (e.m.ayuda(5) && van > 3) d *= .92F; if (e.m.ayuda(6) && a.distanceToSqr(p) > 64) brilla(a, 100); }
        if (e.m.ayuda(10) && !p.level().isDay()) d *= .95F;
        if (a != null && e.m.ayuda(15) && t >= e.cubre && p.getHealth() - d < p.getMaxHealth() * .4F && clase(p) != ClaseDePrueba.NUMERO && Prestado.llama(p, 0, .6F)) e.cubre = t + 1800;
        ev.setAmount(d);
    }
    @SubscribeEvent public static void alParar(ShieldBlockEvent ev) { if (ev.isCanceled() || !(ev.getEntity() instanceof ServerPlayer p) || !lleva(p)) return; E e = de(p); if (e.m.ayuda(9)) placas(p, 2); if (e.m.ayuda(13)) { e.parado = Math.min(3, e.parado + 1); brasa(p, 2); } }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alVencer(LivingDeathEvent ev) {
        if (ev.isCanceled() || !(ev.getSource().getEntity() instanceof ServerPlayer p) || !(ev.getEntity() instanceof Enemy) || !lleva(p)) return; E e = de(p); if (e.m.ayuda(20)) repara(p.getMainHandItem(), 2);
        if (e.m.ayuda(7)) for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), x -> x instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()))) x.heal(1);
        // La marca de otra clase se gana peleando con lo suyo.
        ItemStack k = p.getMainHandItem(); if (k.isEmpty()) return; for (int c = 0; c < 44; c++) if (Marcas.vale(c) && c != clase(p) && e.m.modo(c) == Marcas.Modo.NADA && Manos.suyo(c).is(k.getItem())) { e.sucio = true; if (e.m.pelea(c)) dice(p, e, c); break; }
    }
    @SubscribeEvent public static void alCurar(LivingHealEvent ev) { if (!ev.isCanceled() && ev.getEntity() instanceof ServerPlayer p && ev.getAmount() >= 1 && ayuda(p, 22) && p.getRandom().nextInt(3) == 0) placas(p, 1); }
    /** Solo la noche entera: levantarse antes no repara. */
    @SubscribeEvent public static void alDormir(PlayerWakeUpEvent ev) { if (ev.getEntity() instanceof ServerPlayer p && !ev.wakeImmediately() && !ev.updateLevel() && ayuda(p, 11)) { for (ItemStack s : p.getArmorSlots()) repara(s, Math.max(1, s.getMaxDamage() / 20)); p.heal(4); } }
    /** El yunque aguanta mejor a quien aprendió a trenzar metales. */
    @SubscribeEvent public static void alArreglar(AnvilRepairEvent ev) { if (ev.getEntity() instanceof ServerPlayer p && ayuda(p, 19)) ev.setBreakChance(0); }

    /** Salió un conjuro suyo. */
    public static void lanza(ServerPlayer p) {
        if (!lleva(p)) return; E e = de(p); long t = p.level().getGameTime();
        if (e.m.ayuda(8)) { int n = 0; for (Mob x : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14), x -> x instanceof Enemy && x.getTarget() == p && x.distanceToSqr(p) > 25)) { suelta(p, x); if (++n == 2) break; } }
        if (e.m.ayuda(16) && t >= e.fia) p.getCapability(PlayerDataEvents.DATA).ifPresent(d -> { if (d.emberAt(t) < 8 && Fights.owe(p, 1)) { d.setEmber(d.emberAt(t) + 12, t); e.fia = t + 600; } });
    }
    /** Cumplió un encargo. */
    public static void cumple(ServerPlayer p) { if (ayuda(p, 0)) { brasa(p, 20); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, 0, false, false)); suena(p, SoundEvents.BELL_BLOCK, .4F, 1.5F); } }

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p.tickCount % 20 != 17 || !p.isAlive() || !lleva(p)) return; E e = de(p); long t = p.level().getGameTime();
        if (e.pelea && !Fights.recent(p)) { e.pelea = false; e.m.terminaPelea(); e.vistos.clear(); if (e.sucio) guarda(p, e); }
        if (e.m.ayuda(12) || e.m.ayuda(18)) {
            LivingEntity de = null; for (Mob x : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), x -> x instanceof Enemy && x.isAlive())) { if (e.m.ayuda(12) && x.isInvisible()) { brilla(x, 50); if (t >= e.avisa) { e.avisa = t + 100; p.playNotifySound(SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, .5F, .6F); } } if (e.m.ayuda(18) && x.getTarget() == p && x.getEyePosition().subtract(p.getEyePosition()).dot(p.getLookAngle()) < 0) de = x; }
            if (de != null && t >= e.avisa) { e.avisa = t + 100; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SHIELD_BLOCK), SoundSource.HOSTILE, de.getX(), de.getY(), de.getZ(), .8F, .6F, p.getRandom().nextLong())); }
        }
        if (e.m.ayuda(14) && e.quien != null && p.serverLevel().getEntity(e.quien) instanceof LivingEntity x && x.isAlive() && x.distanceToSqr(p) > 64 && x.distanceToSqr(p) < 1024) p.serverLevel().sendParticles(p, net.minecraft.core.particles.ParticleTypes.ASH, true, x.getX(), x.getY() + .1, x.getZ(), 8, .3, .05, .3, 0);
        if (e.m.ayuda(17)) { if (p.isInWaterOrRain() && p.getHealth() < p.getMaxHealth() && t % 60 < 20) p.heal(1); if (p.level().getBlockStates(p.getBoundingBox().inflate(1)).anyMatch(b -> b.getFluidState().is(FluidTags.LAVA))) p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false)); }
        if (e.m.ayuda(24)) { p.removeEffect(MobEffects.BLINDNESS); p.removeEffect(MobEffects.DARKNESS); }
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { E x = DE.remove(p.getUUID()); if (x != null && x.sucio) guarda(p, x); } }
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { DE.clear(); }
    /** Para mirar en las pruebas. */
    public static Marcas mira(ServerPlayer p) { return de(p).m; }
}
