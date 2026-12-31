package com.codecinis.cuerpos;

import com.codecinis.CodeCinis;
import com.codecinis.core.cuerpos.Cambio;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.codecinis.core.cuerpos.Cuerpo;
import java.util.*;
import java.util.function.IntFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Tomar otro cuerpo, en el servidor. El jugador nunca deja de ser jugador: cambian su dibujo, su caja, sus ojos y sus
 * números. No se crea ningún ser aparte. El cliente solo pide y dibuja.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Cuerpos {
    public enum Respuesta { SI, NO_PUEDE, YA_CAMBIA, CANSADO, SIN_ARENA, SIN_BRASA, NO_CABE, ESPERA, SIN_CARTA }

    private static final UUID U = UUID.fromString("5f0a7c1e-2b43-4d6e-9a31-c0dec1215000");
    private static final String GUARDA = "codecinis_cuerpos", DENTRO = "dentro";
    /** Hasta dónde y a cuántos alcanza L2, según el cuerpo. */
    private static final int VARIOS = 4, LLAMARADA = 6, LLAMARADA_VARIOS = 3, PISOTON = 4, PISOTON_VARIOS = 4, OLFATO = 20;
    private static final float LLAMARADA_DANO = 5, PISOTON_DANO = 6;

    private static final class Estado {
        final Cambio cambio = new Cambio();
        long golpe, especial;
        /** Los corazones dorados que ya tenía: se le devuelven al volver. */
        float tenia;
        /** De dónde salió la arena que tiene puesta. */
        @Nullable Fuente fuente;
    }

    private static final Map<UUID, Estado> DE = new HashMap<>();
    private static final List<Fuente> FUENTES = new ArrayList<>();
    /** Lo pone el cliente: el cuerpo cuyo tamaño ya rige para ese jugador, y si está cambiando o cambiado. */
    public static IntFunction<Cuerpo> tamanoEnCliente = i -> null;
    public static IntFunction<Boolean> ocupadoEnCliente = i -> false;

    private Cuerpos() { }

    public static void suma(Fuente f) { FUENTES.add(f); }

    @Nullable
    private static Fuente fuente(ServerPlayer p) {
        for (Fuente f : FUENTES) if (f.puede(p)) return f;
        return null;
    }

    private static Estado estado(ServerPlayer p) {
        return DE.computeIfAbsent(p.getUUID(), u -> {
            Estado e = new Estado();
            CompoundTag n = guardado(p);
            for (Cuerpo c : Cuerpo.values()) e.cambio.usos(c, n.getInt(c.id()));
            return e;
        });
    }

    public static Cambio de(ServerPlayer p) { return estado(p).cambio; }

    /** Está cambiando o ya cambió. */
    public static boolean ocupado(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        return e != null && e.cambio.fase() != Fase.NADA;
    }

    // ---------------------------------------------------------------- lo que se pide

    public static Respuesta entra(ServerPlayer p, Cuerpo c) {
        Fuente f = fuente(p);
        if (f == null || c == null || !p.isAlive() || p.isSpectator() || p.isSleeping()) return Respuesta.NO_PUEDE;
        Cambio q = de(p);
        if (q.fase() != Fase.NADA) return Respuesta.YA_CAMBIA;
        if (q.cansado() > 0) return Respuesta.CANSADO;
        if (com.codecinis.metal.cartas.Baraja.falta(p, c)) return Respuesta.SIN_CARTA;
        if (f.libres(p) < c.punados) return Respuesta.SIN_ARENA;
        if (f.brasa(p) < c.brasa) return Respuesta.SIN_BRASA;
        if (!cabe(p, c) && !acomoda(p, c)) return Respuesta.NO_CABE;
        if (!q.entra(c, f.libres(p))) return Respuesta.SIN_ARENA;
        f.gastaBrasa(p, c.brasa);
        estado(p).fuente = f;
        f.ocupa(p, q.tomados());
        com.codecinis.metal.cartas.Baraja.toma(p, c);
        p.stopRiding();
        p.stopUsingItem();
        p.stopFallFlying();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, q.dura(), 3, false, false));
        suena(p, SoundEvents.WARDEN_HEARTBEAT, 1, .7F);
        RedCuerpos.avisa(p, q);
        return Respuesta.SI;
    }

    public static Respuesta vuelve(ServerPlayer p) {
        Cambio q = de(p);
        if (!q.sale()) return Respuesta.YA_CAMBIA;
        suena(p, SoundEvents.SAND_BREAK, 1, .6F);
        RedCuerpos.avisa(p, q);
        return Respuesta.SI;
    }

    /** Se mira el lugar con el tamaño nuevo antes de empezar y otra vez al terminar. */
    public static boolean cabe(Player p, Cuerpo c) {
        return p.level().noCollision(p, EntityDimensions.fixed(c.ancho, c.alto).makeBoundingBox(p.position()).deflate(.02));
    }

    /** Si donde esta no entra, se corre al lugar mas cercano donde si: hasta dos bloques, sin atravesar una pared. */
    private static boolean acomoda(ServerPlayer p, Cuerpo c) {
        net.minecraft.world.phys.Vec3 mejor = null; double lejos = 99, y0 = p.getY(); EntityDimensions d = EntityDimensions.fixed(c.ancho, c.alto);
        for (int dy = 0; dy < 3; dy++) for (int i = -5; i <= 5; i++) for (int k = -5; k <= 5; k++) {
            net.minecraft.world.phys.Vec3 v = new net.minecraft.world.phys.Vec3(p.getX() + i * .4, y0 + dy * .5, p.getZ() + k * .4); double q = v.distanceToSqr(p.position()); if (q >= lejos || q > 4.5 || !p.level().noCollision(p, d.makeBoundingBox(v).deflate(.02))) continue;
            if (p.level().clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), v.add(0, .9, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue; mejor = v; lejos = q;
        }
        if (mejor == null) return false; p.teleportTo(mejor.x, mejor.y, mejor.z); return true;
    }

    /** L2. */
    public static Respuesta especial(ServerPlayer p) {
        Estado e = estado(p);
        Fuente f = e.fuente;
        if (f == null || e.cambio.fase() != Fase.DENTRO) return Respuesta.NO_PUEDE;
        long t = p.level().getGameTime();
        if (t < e.especial) return Respuesta.ESPERA;
        Cuerpo c = e.cambio.cuerpo();
        e.especial = t + c.descansa;
        Vec3 m = p.getLookAngle(), o = p.getEyePosition();
        switch (c) {
            case HORNO -> {
                int n = 0;
                for (LivingEntity q : cerca(p, f, LLAMARADA)) {
                    if (n >= LLAMARADA_VARIOS || q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) < .8 || !p.hasLineOfSight(q)) continue;
                    n++;
                    q.hurt(p.damageSources().playerAttack(p), LLAMARADA_DANO);
                    q.setSecondsOnFire(4);
                }
                suena(p, SoundEvents.BLAZE_SHOOT, 1, .7F);
            }
            case YUNQUE, TORRE -> {
                int n = 0;
                for (LivingEntity q : cerca(p, f, PISOTON)) {
                    if (n++ >= PISOTON_VARIOS) break;
                    q.hurt(p.damageSources().playerAttack(p), PISOTON_DANO);
                    Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                    q.push(v.x * .7, .55, v.z * .7);
                    q.hurtMarked = true;
                }
                suena(p, SoundEvents.ANVIL_LAND, .7F, .6F);
            }
            case ESCRIBA, RASTRO -> {
                for (LivingEntity q : cerca(p, f, OLFATO)) q.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                suena(p, SoundEvents.SCULK_CLICKING, 1, 1.4F);
            }
            case GEODA -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 2, false, false));
                for (LivingEntity q : cerca(p, f, 2.5)) aparta(p, q, .9, .2);
                suena(p, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, .6F);
            }
            case COBRE -> {
                int n = 0;
                for (LivingEntity q : cerca(p, f, 7)) {
                    if (n++ >= VARIOS) break;
                    q.hurt(p.damageSources().playerAttack(p), 4);
                    q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                }
                suena(p, SoundEvents.TRIDENT_THUNDER, .35F, 1.8F);
            }
            case RODADOR -> {
                // Se hace un disco y gira: cuatro vueltas, avanzando de a poco y pegando a todo lo que tiene alrededor.
                for (int v = 0; v < 4; v++) {
                    final int vuelta = v;
                    com.codecinis.mas.Turnos.en(p, 1 + v * 6, () -> {
                        if (de(p).cuerpo() != Cuerpo.RODADOR) return;
                        Vec3 h = p.getViewVector(1).multiply(1, 0, 1).normalize();
                        p.push(h.x * .42, vuelta == 0 ? .12 : 0, h.z * .42);
                        p.hurtMarked = true;
                        int n = 0;
                        for (LivingEntity q : cerca(p, f, 2.6)) {
                            if (n++ >= VARIOS) break;
                            q.invulnerableTime = 0;
                            q.hurt(p.damageSources().playerAttack(p), 2.5F);
                            aparta(p, q, .7, .18);
                        }
                        suena(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .7F + vuelta * .12F);
                        suena(p, SoundEvents.RAVAGER_STEP, .7F, 1);
                    });
                }
            }
            case ENJAMBRE -> {
                for (LivingEntity q : cerca(p, f, 5)) {
                    q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80));
                    q.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                }
                suena(p, SoundEvents.PHANTOM_FLAP, 1, 1.3F);
            }
            case VAINA -> {
                Vec3 k = p.pick(9, 1, false).getLocation();
                for (LivingEntity q : cerca(p, f, 9)) if (q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .95 && p.hasLineOfSight(q)) {
                    k = q.position();
                    break;
                }
                int n = 0;
                for (LivingEntity q : cerca(p, f, 12)) {
                    if (n >= VARIOS || q.distanceToSqr(k) > 7.8) continue;
                    n++;
                    q.hurt(p.damageSources().playerAttack(p), 6);
                    aparta(p, q, .6, .4);
                }
                suena(p, SoundEvents.GENERIC_EXPLODE, .5F, 1.5F);
                com.codecinis.terreno.Impacto.golpea(p.serverLevel(), k, 3, p, 0xFF5A2C);
            }
            case MAREA -> {
                p.clearFire();
                for (LivingEntity q : cerca(p, f, 7)) {
                    if (q.getBoundingBox().getCenter().subtract(o).normalize().dot(m) < .75) continue;
                    q.hurt(p.damageSources().playerAttack(p), 3);
                    q.clearFire();
                    aparta(p, q, 1.5, .25);
                }
                suena(p, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, .8F, 1);
            }
            case VELO -> {
                LivingEntity q = null;
                for (LivingEntity w : cerca(p, f, 12)) if (w.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .95 && p.hasLineOfSight(w)) {
                    q = w;
                    break;
                }
                Vec3 a = q == null ? null : q.position().subtract(q.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4));
                if (a == null || !p.level().noCollision(p, p.getBoundingBox().move(a.subtract(p.position())).deflate(.02))) {
                    e.especial = t + 10;
                    return Respuesta.ESPERA;
                }
                RedCuerpos.hace(p);
                p.connection.teleport(a.x, a.y, a.z, q.getYRot(), 0);
                suena(p, SoundEvents.ENDERMAN_TELEPORT, .8F, .7F);
                return Respuesta.SI;
            }
        }
        RedCuerpos.hace(p);
        return Respuesta.SI;
    }

    private static void aparta(ServerPlayer p, LivingEntity q, double k, double y) {
        Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        q.push(v.x * k, y, v.z * k);
        q.hurtMarked = true;
    }

    private static List<LivingEntity> cerca(ServerPlayer p, Fuente f, double r) {
        List<LivingEntity> l = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), q -> q.distanceTo(p) <= r + 1 && f.enemigo(p, q));
        l.sort(Comparator.comparingDouble(q -> q.distanceToSqr(p)));
        return l;
    }

    // ---------------------------------------------------------------- lo que pasa solo

    @SubscribeEvent
    public static void alPasar(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p)) return;
        Estado e = DE.get(p.getUUID());
        if (e == null || e.cambio.fase() == Fase.NADA && e.cambio.cansado() == 0 || !p.isAlive()) return;
        Cambio q = e.cambio;
        Fase antes = q.fase();
        Cuerpo c = q.cuerpo();
        Fuente f = antes == Fase.NADA ? null : e.fuente;
        if (antes != Fase.NADA && (f == null || !f.sigue(p) || p.isSpectator())) {
            corta(p);
            return;
        }
        Cambio.Paso x = q.pasa(f == null ? 0 : f.libres(p));
        if (antes == Fase.NADA) return;
        if (x.zona() >= 0) {
            suena(p, SoundEvents.BONE_BLOCK_BREAK, .9F, .55F + x.zona() * .06F);
            suena(p, SoundEvents.PLAYER_HURT, .8F, .75F - x.zona() * .05F);
        }
        if (x.dano() > 0) duele(p, x.dano());
        if (x.sinArena()) f.rompe(p);
        if (x.termina() && antes == Fase.ENTRA) {
            if (cabe(p, c)) {
                pone(p, e, c);
                suena(p, SoundEvents.RAVAGER_ROAR, .8F, c.grande() ? .7F : c.chico() ? 1.9F : 1.1F);
                guarda(p, q);
            } else {
                q.corta();
                suena(p, SoundEvents.SOUL_ESCAPE, 1, .5F);
            }
        } else if (x.termina()) {
            quita(p, e);
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0, false, false));
        }
        if (q.fase() == Fase.DENTRO && q.t() > 5 && p.getAbsorptionAmount() <= 0) {
            f.rompe(p);
            vuelve(p);
        }
        // Lo que cada cuerpo trae siempre puesto.
        if (q.fase() == Fase.DENTRO && p.tickCount % 10 == 0) switch (c) {
            case ENJAMBRE -> { siempre(p, MobEffects.SLOW_FALLING, 0); siempre(p, MobEffects.JUMP, 3); }
            case MAREA -> { siempre(p, MobEffects.WATER_BREATHING, 0); siempre(p, MobEffects.DOLPHINS_GRACE, 0); }
            case VELO -> siempre(p, MobEffects.SLOW_FALLING, 0);
            case RASTRO -> siempre(p, MobEffects.NIGHT_VISION, 0);
            default -> { }
        }
        // El fuego no aguanta el agua.
        if (q.fase() == Fase.DENTRO && c == Cuerpo.HORNO && p.tickCount % 20 == 0 && p.isInWaterRainOrBubble()) p.hurt(p.damageSources().drown(), 1);
        if (x.termina() || x.come()) f.ocupa(p, q.tomados());
        if (q.fase() != antes || x.termina() || x.come()) RedCuerpos.avisa(p, q);
    }

    private static void siempre(ServerPlayer p, net.minecraft.world.effect.MobEffect e, int n) { p.addEffect(new MobEffectInstance(e, e == MobEffects.NIGHT_VISION ? 230 : 25, n, false, false, false)); }

    /** El dolor cuesta vida de verdad, pero nunca baja de un corazón: el cambio no mata. */
    private static void duele(ServerPlayer p, int medios) {
        if (!p.getAbilities().invulnerable) p.setHealth(Math.max(Math.min(p.getHealth(), 2), p.getHealth() - medios));
    }

    private static final Attribute[] TOCADOS = {Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE};

    private static void pone(ServerPlayer p, Estado e, Cuerpo c) {
        p.setForcedPose(Pose.STANDING);
        p.refreshDimensions();
        e.tenia = p.getAbsorptionAmount();
        p.setAbsorptionAmount(c.costra);
        mod(p, Attributes.MOVEMENT_SPEED, c.velocidad, AttributeModifier.Operation.MULTIPLY_TOTAL);
        mod(p, ForgeMod.STEP_HEIGHT_ADDITION.get(), c.paso, AttributeModifier.Operation.ADDITION);
        if (c.grande()) {
            mod(p, Attributes.KNOCKBACK_RESISTANCE, .6, AttributeModifier.Operation.ADDITION);
            mod(p, ForgeMod.ENTITY_REACH.get(), 1, AttributeModifier.Operation.ADDITION);
        }
        if (c.chico()) mod(p, ForgeMod.ENTITY_REACH.get(), -1, AttributeModifier.Operation.ADDITION);
    }

    private static void quita(ServerPlayer p, Estado e) {
        p.setForcedPose(null);
        p.setAbsorptionAmount(e.tenia);
        e.tenia = 0;
        for (Attribute a : TOCADOS) saca(p, a);
        saca(p, ForgeMod.STEP_HEIGHT_ADDITION.get());
        saca(p, ForgeMod.ENTITY_REACH.get());
        p.refreshDimensions();
        guarda(p, e.cambio);
    }

    private static void saca(Player p, Attribute a) {
        AttributeInstance i = p.getAttribute(a);
        if (i != null) i.removeModifier(U);
    }

    private static void mod(Player p, Attribute a, double n, AttributeModifier.Operation o) {
        AttributeInstance i = p.getAttribute(a);
        if (i == null || n == 0) return;
        i.removeModifier(U);
        i.addTransientModifier(new AttributeModifier(U, "codecinis cuerpo", n, o));
    }

    @SubscribeEvent
    public static void tamano(EntityEvent.Size ev) {
        if (!(ev.getEntity() instanceof Player p) || p.level() == null || p.getGameProfile() == null) return;
        Cuerpo c = null;
        if (p.level().isClientSide) {
            c = tamanoEnCliente.apply(p.getId());
        } else {
            Estado e = DE.get(p.getUUID());
            if (e != null && e.cambio.dentro()) c = e.cambio.cuerpo();
        }
        if (c == null) return;
        ev.setNewSize(EntityDimensions.scalable(c.ancho, c.alto), false);
        ev.setNewEyeHeight(c.ojos);
    }

    // ---------------------------------------------------------------- pelear y tocar

    @SubscribeEvent
    public static void alPegar(AttackEntityEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !ocupado(p)) return;
        Estado e = estado(p);
        ev.setCanceled(true);
        if (e.cambio.fase() != Fase.DENTRO || !(ev.getTarget() instanceof LivingEntity q)) return;
        long t = p.level().getGameTime();
        if (t < e.golpe) return;
        Cuerpo c = e.cambio.cuerpo();
        e.golpe = t + c.cada;
        if (q.hurt(p.damageSources().playerAttack(p), c.dano) && c == Cuerpo.HORNO) q.setSecondsOnFire(2);
    }

    /** Con otro cuerpo no se usan armas, bloques ni comida. Las puertas y los cofres, sí. */
    @SubscribeEvent
    public static void alUsar(PlayerInteractEvent.RightClickItem ev) { if (ocupado(ev.getEntity())) ev.setCanceled(true); }
    @SubscribeEvent
    public static void alPoner(PlayerInteractEvent.RightClickBlock ev) { if (ocupado(ev.getEntity())) ev.setUseItem(Event.Result.DENY); }
    @SubscribeEvent
    public static void alPicar(PlayerInteractEvent.LeftClickBlock ev) { if (ev.getEntity() instanceof ServerPlayer p && ocupado(p) && de(p).fase() == Fase.ENTRA) ev.setCanceled(true); }

    private static boolean ocupado(Player p) { return p instanceof ServerPlayer s ? ocupado(s) : p.level().isClientSide && ocupadoEnCliente.apply(p.getId()); }

    /** Mientras cambia, los golpes llegan a la mitad. */
    @SubscribeEvent
    public static void alHerir(LivingHurtEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p && ocupado(p) && de(p).fase() == Fase.ENTRA) ev.setAmount(ev.getAmount() * .5F);
    }

    @SubscribeEvent
    public static void alAtacar(LivingAttackEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer p && ocupado(p) && de(p).dentro() && de(p).cuerpo() == Cuerpo.HORNO && ev.getSource().is(DamageTypeTags.IS_FIRE)) ev.setCanceled(true);
    }

    // ---------------------------------------------------------------- que nunca quede a medias

    /** Al final: si algo le salvó la vida, conserva el cuerpo. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alMorir(LivingDeathEvent ev) { if (ev.getEntity() instanceof ServerPlayer p) corta(p); }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        corta(p);
        DE.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        DE.remove(p.getUUID());
        // El juego se cerró de golpe con otro cuerpo puesto: la costra quedó guardada como corazones dorados.
        CompoundTag n = guardado(p);
        if (n.getBoolean(DENTRO)) {
            p.setAbsorptionAmount(0);
            guarda(p, de(p));
        }
        RedCuerpos.conoce(p, de(p));
    }

    @SubscribeEvent
    public static void alRenacer(PlayerEvent.PlayerRespawnEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !ocupado(p)) return;
        if (ev.isEndConquered()) {
            // Volver del End hace un jugador nuevo: sin sus números ni su costra. Vuelve a ser él.
            estado(p).tenia = 0;
        }
        corta(p);
    }

    @SubscribeEvent
    public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !ocupado(p)) return;
        p.refreshDimensions();
        RedCuerpos.avisa(p, de(p));
    }

    @SubscribeEvent
    public static void alVer(PlayerEvent.StartTracking ev) {
        if (ev.getTarget() instanceof ServerPlayer p && ev.getEntity() instanceof ServerPlayer ve && ocupado(p)) RedCuerpos.avisaA(ve, p, de(p));
    }

    /** Vuelve de golpe y sin cobrar. */
    public static void corta(ServerPlayer p) {
        Estado e = DE.get(p.getUUID());
        if (e == null || e.cambio.fase() == Fase.NADA) return;
        boolean dentro = e.cambio.dentro();
        e.cambio.corta();
        if (dentro) quita(p, e);
        if (e.fuente != null) e.fuente.ocupa(p, 0);
        RedCuerpos.avisa(p, e.cambio);
    }

    private static CompoundTag guardado(ServerPlayer p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(GUARDA); }

    /** Cuántas veces tomó cada cuerpo, y si lo tiene puesto ahora. */
    private static void guarda(ServerPlayer p, Cambio q) {
        CompoundTag r = p.getPersistentData(), todo = r.getCompound(Player.PERSISTED_NBT_TAG), n = new CompoundTag();
        for (Cuerpo c : Cuerpo.values()) if (q.usos(c) > 0) n.putInt(c.id(), q.usos(c));
        if (q.dentro()) n.putBoolean(DENTRO, true);
        todo.put(GUARDA, n);
        r.put(Player.PERSISTED_NBT_TAG, todo);
    }

    private static void suena(ServerPlayer p, SoundEvent s, float v, float t) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, v, t); }
}
