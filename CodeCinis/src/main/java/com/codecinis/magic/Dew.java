package com.codecinis.magic;

import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Rocío: sanar. Una llovizna que cura de a poco mientras nada te hiera: el primer golpe la corta. La cura la lleva la
 * regeneración de Minecraft, así que no hay nada propio corriendo por tick; aquí solo se recuerda quién la tiene, para
 * cortarla cuando lo hieren. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class Dew {
    public static final int DURATION = 300;
    /** La regeneración de Minecraft cura un punto cada 50 ticks: seis puntos en lo que dura. */
    public static final int EVERY = 50;
    public static final int HEAL = DURATION / EVERY;
    /** Con «para otro» enfrente: hasta dónde se puede mirar a quien se quiere sanar. */
    public static final double OTHER_RANGE = 8;

    /**
     * Una llovizna: hasta cuándo cae, con qué fuerza cura, y la regeneración que esa criatura ya tenía de antes (de una
     * poción o una manzana dorada), para devolvérsela si un golpe corta el Rocío.
     */
    private record Rain(long end, int amplifier, MobEffectInstance before, long since) {
    }

    /** Quién está bajo el Rocío. No se guarda: al salir del mundo queda la regeneración, sin el corte. */
    private static final Map<LivingEntity, Rain> ACTIVE = new WeakHashMap<>();

    private Dew() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        LivingEntity target = margin.filter(Margin.PARA_OTRO::equals).isPresent() && force != Force.FULL ? other(player) : player;
        long now = player.level().getGameTime();
        ACTIVE.values().removeIf(rain -> rain.end <= now);
        // Con la vida llena, o si ya llueve sobre él, no sale ni gasta.
        if (target == null || target.getHealth() >= target.getMaxHealth() || ACTIVE.containsKey(target)) {
            return false;
        }
        boolean weak = force == Force.WEAK;
        int duration = weak ? DURATION / 2 : DURATION;
        // Arrancada cura el doble de rápido. Sin remolinos de poción: lo que se ve es la llovizna.
        int amplifier = force == Force.FULL ? 1 : 0;
        MobEffectInstance had = target.getEffect(MobEffects.REGENERATION);
        MobEffectInstance before = had == null ? null : new MobEffectInstance(had);
        if (!target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration, amplifier, false, false, true), player)) {
            return false;
        }
        ACTIVE.put(target, new Rain(now + duration, amplifier, before, now));
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.DEW, target.getX(), target.getY(), target.getZ(), BookFx.entity(target.getId()),
                target.getBbHeight(), weak ? 1 : 0, Spells.usesOf(player, Spells.DEW)));
        return true;
    }

    /** A quien mira: un animal o un aliado a la vista. Nunca un monstruo ni un jefe. */
    private static LivingEntity other(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(OTHER_RANGE));
        end = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, new AABB(eye, end).inflate(1),
                entity -> entity instanceof LivingEntity living && living.isAlive() && !entity.isSpectator() && !(entity instanceof Enemy)
                        && !entity.getType().is(Tags.EntityTypes.BOSSES));
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    /** Sigue lloviendo sobre esa criatura. */
    public static boolean isOn(LivingEntity entity) {
        Rain rain = ACTIVE.get(entity);
        return rain != null && rain.end > entity.level().getGameTime();
    }

    /**
     * La regeneración que tiene ahora es la del Rocío y no otra que llegó después: la misma fuerza, y no le queda más de lo
     * que le quedaba a la llovizna.
     */
    static boolean isOurs(int amplifier, int duration, int ownAmplifier, long ownLeft) {
        return amplifier == ownAmplifier && duration >= 0 && duration <= ownLeft + 1;
    }

    /** Cuánto le queda a la regeneración que tenía de antes, pasados esos ticks. Cero o menos: ya se le habría acabado. */
    static int leftOf(int durationBefore, long elapsed) {
        return (int) Math.max(0, durationBefore - Math.max(0, elapsed));
    }

    /**
     * El primer golpe la corta: la regeneración del Rocío se va y las gotas se sueltan. La que tenía de antes, o una que
     * tomó después, no se toca: no era del conjuro.
     */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (ACTIVE.isEmpty() || event.getAmount() <= 0) {
            return;
        }
        LivingEntity hurt = event.getEntity();
        Rain rain = ACTIVE.remove(hurt);
        long now = hurt.level().getGameTime();
        if (rain != null && rain.end > now) {
            MobEffectInstance on = hurt.getEffect(MobEffects.REGENERATION);
            if (on != null && isOurs(on.getAmplifier(), on.getDuration(), rain.amplifier, rain.end - now)) {
                hurt.removeEffect(MobEffects.REGENERATION);
                MobEffectInstance before = rain.before;
                if (before != null && before.isInfiniteDuration()) {
                    hurt.addEffect(new MobEffectInstance(before));
                } else if (before != null && leftOf(before.getDuration(), now - rain.since) > 0) {
                    hurt.addEffect(new MobEffectInstance(MobEffects.REGENERATION, leftOf(before.getDuration(), now - rain.since),
                            before.getAmplifier(), before.isAmbient(), before.isVisible(), before.showIcon()));
                }
            }
            BookNetwork.fx(hurt.level(), new BookFx(BookFx.Kind.DEW_BROKEN, hurt.getX(), hurt.getY() + hurt.getBbHeight() * 0.6, hurt.getZ(), 0, 0, 0));
        }
    }
}
