package com.codecinis.magic;

import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Raíz: atar. Un surco avanza bajo tierra desde los pies y emerge: sujeta a quien lo está pisando. No cambia ningún bloque:
 * el surco y las raíces son dibujos. Nada corre por tick: la raíz sujeta en el instante en que sale el conjuro, a quien
 * pisa por donde va el surco, y el dibujo conserva su crecimiento (el surco avanza y las raíces suben cuando llega). Así
 * lo cuenta también la simulación: sujeto desde el lanzamiento hasta que pasan «emerge» más «sujeta». El surco mira una
 * segunda vez, por si alguien entró, dentro de la comprobación del jugador de cada segundo. Quien se suelta descansa de la
 * raíz unos segundos, para que no se pueda encadenar. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class Root {
    public static final int WAIT = 40;
    public static final double LENGTH = 8;
    public static final double WIDTH = 1.5;
    /** Lo que tarda el surco en llegar: un bloque por tick. Es lo que tarda el dibujo; la raíz ya sujeta desde que sale. */
    public static final int EMERGE = 8;
    /** La segunda mirada ocurre en la primera comprobación del jugador después de estos ticks: entre uno y dos segundos. */
    static final int SECOND_LOOK = EMERGE + 10;
    /** Una segunda mirada que se atrasó más que esto ya no vale: las raíces se secaron. */
    private static final int TOO_LATE = 60;
    public static final int HOLD = 60;
    /** Al soltarse, la raíz no lo vuelve a agarrar en este tiempo. */
    public static final int REST = 100;
    public static final int TARGETS = 4;
    /** Lentitud de Minecraft al nivel en que nadie camina: 15 % menos por nivel. */
    private static final int HOLD_STRENGTH = 6;
    /** Sumado a las raíces del aviso {@code ROOT_HOLD}: esas raíces se dibujan cuando el surco llega, no antes. */
    public static final int WAITS_FOR_FURROW = 10;
    /** Con «doble» enfrente: dos surcos, abiertos este ángulo a cada lado. */
    private static final float FORK = 18;

    /** Hasta cuándo descansa de la raíz cada criatura. No se guarda. */
    private static final Map<LivingEntity, Long> RESTING = new WeakHashMap<>();

    /** Un surco que todavía debe mirar por segunda vez quién lo pisa. {@code left} es a cuántos más puede sujetar el conjuro. */
    private record Furrow(Level level, List<Vec3> points, double width, int hold, int grip, int[] left, long due) {
    }

    /** Por jugador, los surcos de su último lanzamiento que esperan la segunda mirada: dos como máximo. No se guarda. */
    private static final Map<UUID, List<Furrow>> AGAIN = new HashMap<>();

    private Root() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        boolean weak = force == Force.WEAK;
        int hold = weak ? HOLD / 3 : force == Force.FULL ? HOLD * 2 : HOLD;
        double width = width(margin);
        int[] left = {force == Force.FULL ? TARGETS * 2 : TARGETS};
        boolean any = false;
        float[] ways = ways(player, margin, weak);
        // Para que el conjuro entero no pase de 40 dibujos: cuantos más surcos o más criaturas, menos raíces por criatura.
        int grip = force == Force.FULL ? 1 : ways.length > 1 ? 2 : 3;
        long now = player.level().getGameTime();
        List<Furrow> again = new ArrayList<>();
        for (float yaw : ways) {
            List<Vec3> furrow = furrow(player, yaw, LENGTH * Spells.stretch(margin, force, Margin.LEJOS));
            if (furrow.isEmpty()) {
                continue;
            }
            any = true;
            BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.ROOT, player.getX(), player.getY(), player.getZ(), yaw * Mth.DEG_TO_RAD,
                    weak ? -furrow.size() : furrow.size(), hold + (width > WIDTH ? 1000 : 0) + (ways.length > 1 ? 2000 : 0),
                    Spells.usesOf(player, Spells.ROOT)));
            // Sujeta ya a quien pisa por donde va el surco: queda quieto mientras el surco llega y las raíces suben, y se
            // suelta a la misma hora que si la raíz hubiera esperado a emerger.
            for (LivingEntity caught : standing(player, furrow, width, left[0], Set.of())) {
                hold(caught, hold + EMERGE, grip, true);
                left[0]--;
            }
            again.add(new Furrow(player.level(), furrow, width, hold, grip, left, now + SECOND_LOOK));
        }
        if (any) {
            AGAIN.put(player.getUUID(), again);
        }
        // Sin suelo por delante no hay surco: no sale ni gasta.
        return any;
    }

    /**
     * Sin Brasa y en una pelea, sale entera solo si va a sujetar a un enemigo. Como la raíz sujeta en el mismo instante, esto
     * es lo que de verdad va a pasar: las mismas miradas, con el mismo tope de criaturas, que hace {@link #cast}. Así la
     * Deuda nace solo cuando la raíz sujeta a un enemigo.
     */
    static boolean reaches(ServerPlayer player, Optional<Margin> margin) {
        int left = TARGETS;
        Set<LivingEntity> held = new HashSet<>();
        for (float yaw : ways(player, margin, false)) {
            List<Vec3> furrow = furrow(player, yaw, LENGTH * Spells.stretch(margin, Force.NORMAL, Margin.LEJOS));
            List<LivingEntity> on = standing(player, furrow, width(margin), left, held);
            if (on.stream().anyMatch(target -> Fights.isEnemy(target, player))) {
                return true;
            }
            held.addAll(on);
            left -= on.size();
        }
        return false;
    }

    /**
     * Dentro de la comprobación del jugador de cada segundo: la segunda mirada de sus surcos, por si alguien entró. Sin
     * surcos pendientes no hace nada.
     */
    public static void check(ServerPlayer player) {
        if (AGAIN.isEmpty()) {
            return;
        }
        List<Furrow> furrows = AGAIN.get(player.getUUID());
        if (furrows == null) {
            return;
        }
        long now = player.level().getGameTime();
        long due = furrows.get(0).due;
        // Si el reloj del mundo retrocedió, tampoco se espera más.
        if (now < due && due - now <= SECOND_LOOK) {
            return;
        }
        AGAIN.remove(player.getUUID());
        if (now - due <= TOO_LATE && now >= due) {
            lookAgain(player, furrows);
        }
    }

    private static void lookAgain(ServerPlayer player, List<Furrow> furrows) {
        for (Furrow furrow : furrows) {
            if (player.isAlive() && player.level() == furrow.level) {
                for (LivingEntity caught : standing(player, furrow.points, furrow.width, furrow.left[0], Set.of())) {
                    hold(caught, furrow.hold, furrow.grip, false);
                    furrow.left[0]--;
                }
            }
        }
    }

    /** Solo para las pruebas: hace ya la segunda mirada de los surcos de ese jugador. */
    public static void hurry(ServerPlayer player) {
        List<Furrow> furrows = AGAIN.remove(player.getUUID());
        if (furrows != null) {
            lookAgain(player, furrows);
        }
    }

    /** Al salir del mundo, sus surcos pendientes se olvidan. */
    static void forget(UUID player) {
        AGAIN.remove(player);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        AGAIN.clear();
    }

    private static double width(Optional<Margin> margin) {
        return WIDTH * (margin.filter(Margin.ANCHO::equals).isPresent() ? 1.5 : 1);
    }

    private static float[] ways(ServerPlayer player, Optional<Margin> margin, boolean weak) {
        float yaw = player.getYRot();
        return !weak && margin.filter(Margin.DOBLE::equals).isPresent() ? new float[] {yaw - FORK, yaw + FORK} : new float[] {yaw};
    }

    /** Por dónde va el surco: un punto por bloque, pegado al suelo. Sube o baja de a un escalón; se detiene ante una pared, un hueco o el agua. */
    static List<Vec3> furrow(ServerPlayer player, float yaw, double length) {
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        List<Vec3> points = new ArrayList<>();
        double y = player.getY();
        for (int step = 1; step <= Math.round(length); step++) {
            double x = player.getX() + way.x * step;
            double z = player.getZ() + way.z * step;
            y = ground(player.level(), x, y, z);
            if (Double.isNaN(y)) {
                break;
            }
            points.add(new Vec3(x, y, z));
        }
        return points;
    }

    /** La altura del suelo en ese punto, cerca de {@code y}: un bloque más arriba o hasta dos más abajo. Sin suelo, o con agua, no hay. */
    static double ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y + 0.5), Mth.floor(z));
        if (!level.isLoaded(pos)) {
            return Double.NaN;
        }
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            pos.move(Direction.UP);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return Double.NaN;
            }
        }
        for (int down = 0; down < 3; down++) {
            if (!level.getFluidState(pos).isEmpty()) {
                return Double.NaN;
            }
            pos.move(Direction.DOWN);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return pos.getY() + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /**
     * Una mirada: quién pisa el surco ahora. No jugadores, animales con dueño, jefes, ni quien descansa de la raíz, ni los
     * de {@code skip} (los que otro surco del mismo conjuro ya tomó).
     */
    static List<LivingEntity> standing(ServerPlayer player, List<Vec3> furrow, double width, int most, Set<LivingEntity> skip) {
        if (furrow.isEmpty() || most <= 0) {
            return List.of();
        }
        AABB box = new AABB(furrow.get(0), furrow.get(0));
        for (Vec3 point : furrow) {
            box = box.minmax(new AABB(point, point));
        }
        long now = player.level().getGameTime();
        RESTING.values().removeIf(until -> until <= now);
        return player.level().getEntitiesOfClass(LivingEntity.class, box.inflate(width / 2 + 1, 1, width / 2 + 1), target -> {
            if (Spells.spares(player, target) || target.getType().is(Tags.EntityTypes.BOSSES) || RESTING.containsKey(target)
                    || skip.contains(target)) {
                return false;
            }
            double reach = width / 2 + target.getBbWidth() / 2;
            for (Vec3 point : furrow) {
                double dx = target.getX() - point.x;
                double dz = target.getZ() - point.z;
                // Pisa el suelo del surco: no lo agarra en el aire.
                if (dx * dx + dz * dz <= reach * reach + 0.25 && Math.abs(target.getY() - point.y) <= 0.6) {
                    return true;
                }
            }
            return false;
        }).stream().limit(most).toList();
    }

    /**
     * Lo deja quieto esos ticks. {@code atCast}: lo sujetó al salir el conjuro, así que sus raíces se dibujan cuando el surco
     * llega, {@link #EMERGE} ticks después, y duran lo que falta.
     */
    private static void hold(LivingEntity target, int ticks, int grip, boolean atCast) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, HOLD_STRENGTH, false, false, false));
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        RESTING.put(target, target.level().getGameTime() + ticks + REST);
        BookNetwork.fx(target.level(), new BookFx(BookFx.Kind.ROOT_HOLD, target.getX(), target.getY(), target.getZ(), target.getBbWidth(),
                atCast ? ticks - EMERGE : ticks, grip + (atCast ? WAITS_FOR_FURROW : 0)));
    }

    /** La raíz lo tiene sujeto, o acaba de soltarlo y todavía descansa de ella. */
    public static boolean isResting(LivingEntity entity) {
        Long until = RESTING.get(entity);
        return until != null && until > entity.level().getGameTime();
    }
}
