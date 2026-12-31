package com.codecinis.magic;

import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Aliento de Brasa: barrer. Un abanico a ras de suelo que quema a varios si están cerca. Todo ocurre al lanzar, con una
 * sola mirada alrededor: no queda nada vivo en el mundo. El fuego es de criaturas: no enciende ningún bloque, y una
 * criatura que arde tampoco prende lo que toca. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class EmberBreath {
    public static final int WAIT = 30;
    public static final double RANGE = 4.5;
    /** El abanico entero, en grados. Con «ancho» enfrente, una vez y media. */
    public static final float ARC = 100;
    public static final float DAMAGE = 3;
    /** Arde cuatro segundos: tres puntos más, porque el primero cae en el medio segundo de gracia del golpe. */
    public static final int BURN_SECONDS = 4;
    public static final int TARGETS = 4;
    /** Débil: sin Brasa y sin pelea. No deja ardiendo. */
    public static final float WEAK_DAMAGE = 1;
    /** A ras de suelo: no alcanza a quien está más de esto por encima o por debajo de los pies. */
    private static final double LEVEL = 1.5;

    private EmberBreath() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        double range = RANGE * Spells.stretch(margin, force, Margin.LEJOS);
        float arc = arc(margin);
        boolean weak = force == Force.WEAK;
        float damage = weak ? WEAK_DAMAGE : force == Force.FULL ? DAMAGE * 2 : DAMAGE;
        DamageSource fire = new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.IN_FIRE), player);
        for (LivingEntity target : targets(player, range, arc, force == Force.FULL ? TARGETS * 2 : TARGETS)) {
            // Igual que Chispa: si acierta, daña, aunque la criatura venga de recibir otro golpe.
            target.invulnerableTime = 0;
            if (target.hurt(fire, damage) && !weak) {
                target.setSecondsOnFire(BURN_SECONDS);
            }
        }
        // Cada cliente dibuja y hace sonar el abanico: desde los pies, hacia donde mira, con ese largo y ese ancho.
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.EMBER_BREATH, player.getX(), player.getY(), player.getZ(),
                player.getYRot() * Mth.DEG_TO_RAD, weak ? -(float) range : (float) range, arc / 2, Spells.usesOf(player, Spells.EMBER_BREATH)));
        return true;
    }

    /** Sin Brasa y en una pelea, sale entero solo si en el abanico hay un enemigo. */
    static boolean reaches(ServerPlayer player, Optional<Margin> margin) {
        return targets(player, RANGE * Spells.stretch(margin, Force.NORMAL, Margin.LEJOS), arc(margin), TARGETS).stream()
                .anyMatch(target -> Fights.isEnemy(target, player));
    }

    private static float arc(Optional<Margin> margin) {
        return ARC * (margin.filter(Margin.ANCHO::equals).isPresent() ? 1.5F : 1);
    }

    /**
     * Ese punto, visto desde los pies de quien sopla, cae dentro del abanico. Lo ancho del cuerpo cuenta: basta con que el
     * abanico le toque el borde. Quien está pegado a los pies siempre cae dentro.
     */
    static boolean inFan(double dx, double dz, double wayX, double wayZ, double range, float arc, double bodyWidth) {
        double far = Math.sqrt(dx * dx + dz * dz);
        return far - bodyWidth / 2 <= range && (far < 0.6 || (dx * wayX + dz * wayZ) / far >= Math.cos(Math.toRadians(arc / 2)));
    }

    /** Una sola mirada: las criaturas dentro del abanico, a la vista y a la altura de los pies; primero las más cercanas. */
    static List<LivingEntity> targets(ServerPlayer player, double range, float arc, int most) {
        Vec3 from = player.position();
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range, LEVEL, range), target -> {
            if (Spells.spares(player, target) || Math.abs(target.getY() - from.y) > LEVEL) {
                return false;
            }
            return inFan(target.getX() - from.x, target.getZ() - from.z, way.x, way.z, range, arc, target.getBbWidth())
                    && player.hasLineOfSight(target);
        }).stream().sorted(Comparator.comparingDouble((LivingEntity target) -> player.distanceToSqr(target))).limit(most).toList();
    }
}
