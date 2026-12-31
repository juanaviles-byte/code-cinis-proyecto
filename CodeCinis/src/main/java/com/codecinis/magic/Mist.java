package com.codecinis.magic;

import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Vaho: tapar. Una nube baja que se hincha donde estás; mientras sigas dentro, los enemigos te pierden de vista. No hace
 * que nadie te olvide: quien te perseguía queda anotado en una lista corta y, al salir tú, al acabarse la nube o si golpeas
 * desde dentro, vuelve a buscarte si sigue vivo y cerca. No hay nada en el mundo ni nada por tick: la nube es un lugar y una
 * hora, Minecraft pregunta cuánto se ve a un jugador cada vez que una criatura lo busca, y la salida se nota en la
 * comprobación del jugador de cada segundo. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class Mist {
    public static final int DURATION = 240;
    public static final double RADIUS = 4;
    /** Dentro, se te ve a esta parte de la distancia normal. Minecraft nunca baja de dos bloques. */
    public static final double SIGHT = 0.05;
    /** Nube baja: tapa desde un bloque bajo su centro hasta dos y medio sobre él. */
    private static final double BELOW = 1;
    private static final double ABOVE = 2.5;
    /** Quien ya te tiene a esta distancia no te pierde. */
    private static final double NEAR = 2.5;
    /** Al lanzar, hasta dónde se busca a quien ya te perseguía. Más lejos que esto tampoco vuelve nadie. */
    static final double LOOK = 24;
    /** Se hincha despacio: empieza con un cuarto de su radio y llega al total en un segundo y medio. */
    private static final int SWELL = 30;
    /** A cuántos perseguidores se recuerda a la vez, entre todas las nubes. Los demás solo lo pierden de vista. */
    static final int REMEMBERED = 32;

    private record Cloud(ResourceKey<Level> dimension, Vec3 center, double radius, long start, long end, Set<UUID> revealed) {
        boolean covers(Entity entity, long now) {
            if (now >= end || now < start || entity.level().dimension() != dimension) {
                return false;
            }
            double reach = swollen(radius, now - start);
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            double dy = entity.getY() - center.y;
            return dx * dx + dz * dz <= reach * reach && dy >= -BELOW && dy <= ABOVE;
        }
    }

    /** Hasta dónde tapa una nube de ese radio a esa edad, en ticks: se hincha de un cuarto al total en un segundo y medio. */
    static double swollen(double radius, long age) {
        return radius * Math.min(1, 0.25 + 0.75 * age / SWELL);
    }

    /**
     * Quiénes perseguían a alguien cuando la nube lo tapó, y a quién. Una lista corta y con tope: si se llena, los que
     * lleguen después no se anotan. No se guarda con el mundo.
     */
    static final class Chasers<M> {
        private final int most;
        private final Map<M, UUID> prey = new LinkedHashMap<>();

        Chasers(int most) {
            this.most = most;
        }

        /** Anota que ese perseguía a ese jugador. Falso si ya no cabe. */
        boolean remember(M chaser, UUID player) {
            if (!prey.containsKey(chaser) && prey.size() >= most) {
                return false;
            }
            prey.put(chaser, player);
            return true;
        }

        /** Saca de la lista a quienes perseguían a ese jugador, en el orden en que se anotaron. */
        List<M> take(UUID player) {
            List<M> out = new ArrayList<>();
            for (Iterator<Map.Entry<M, UUID>> all = prey.entrySet().iterator(); all.hasNext(); ) {
                Map.Entry<M, UUID> next = all.next();
                if (next.getValue().equals(player)) {
                    out.add(next.getKey());
                    all.remove();
                }
            }
            return out;
        }

        boolean isEmpty() {
            return prey.isEmpty();
        }

        int size() {
            return prey.size();
        }

        void clear() {
            prey.clear();
        }
    }

    /** Una nube por jugador. No se guarda: son doce segundos. */
    private static final Map<UUID, Cloud> CLOUDS = new HashMap<>();
    private static final Chasers<Mob> LOST = new Chasers<>(REMEMBERED);

    private Mist() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        long now = player.level().getGameTime();
        CLOUDS.values().removeIf(cloud -> cloud.end <= now || cloud.start > now);
        if (CLOUDS.containsKey(player.getUUID())) {
            return false;
        }
        boolean weak = force == Force.WEAK;
        double radius = RADIUS * (weak ? 0.5 : force == Force.FULL ? 2 : margin.filter(Margin.ANCHO::equals).isPresent() ? 1.5 : 1);
        int duration = weak ? 100 : force == Force.FULL ? DURATION * 2 : DURATION;
        CLOUDS.put(player.getUUID(), new Cloud(player.level().dimension(), player.position(), radius, now, now + duration, new HashSet<>()));
        // Una sola mirada: quien ya venía por alguien que quedó dentro lo pierde de vista, y queda anotado para volver.
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LOOK),
                chaser -> chaser.getTarget() instanceof ServerPlayer seen && hides(seen, chaser))) {
            ServerPlayer seen = (ServerPlayer) mob.getTarget();
            LOST.remember(mob, seen.getUUID());
            mob.setTarget(null);
            // Las criaturas que deciden con «cerebro» guardan ahí a quién atacan.
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.MIST, player.getX(), player.getY(), player.getZ(), (float) radius, duration,
                weak ? 1 : 0, Spells.usesOf(player, Spells.MIST)));
        return true;
    }

    /** Ese jugador está dentro de una nube que todavía lo tapa. */
    public static boolean isHidden(ServerPlayer player) {
        if (CLOUDS.isEmpty()) {
            return false;
        }
        long now = player.level().getGameTime();
        for (Cloud cloud : CLOUDS.values()) {
            if (!cloud.revealed.contains(player.getUUID()) && cloud.covers(player, now)) {
                return true;
            }
        }
        return false;
    }

    /** La nube le tapa ese jugador a esa criatura: no a un jefe, ni a quien ya lo tiene encima. */
    private static boolean hides(ServerPlayer player, Entity looking) {
        return isHidden(player) && !looking.getType().is(Tags.EntityTypes.BOSSES) && looking.distanceToSqr(player) > NEAR * NEAR;
    }

    /** Minecraft pregunta cuánto se ve a alguien cada vez que una criatura busca a quién atacar. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (!CLOUDS.isEmpty() && event.getEntity() instanceof ServerPlayer player
                && (event.getLookingEntity() == null || !event.getLookingEntity().getType().is(Tags.EntityTypes.BOSSES)) && isHidden(player)) {
            event.modifyVisibility(SIGHT);
        }
    }

    /**
     * Tampoco lo encuentra quien fue avisado por otro, sin haberlo visto. Y quien ya lo perseguía cuando él entró (o volvió
     * a entrar) en la nube lo pierde ahí mismo y queda anotado: Minecraft le renueva el objetivo en cada paso, y ese es el
     * hecho que se aprovecha. Va antes que los demás, para que la mente del libro no avise de una elección que no ocurrió.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (CLOUDS.isEmpty() || !(event.getNewTarget() instanceof ServerPlayer player) || !hides(player, event.getEntity())) {
            return;
        }
        if (event.getEntity() instanceof Mob mob && mob.getTarget() == player
                && event.getTargetType() == LivingChangeTargetEvent.LivingTargetType.MOB_TARGET) {
            LOST.remember(mob, player.getUUID());
            event.setNewTarget(null);
        } else {
            event.setCanceled(true);
        }
    }

    /** Golpear desde dentro delata: las nubes que lo tapaban dejan de taparlo, y quien lo perseguía vuelve a buscarlo. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!CLOUDS.isEmpty() && event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            long now = player.level().getGameTime();
            for (Cloud cloud : CLOUDS.values()) {
                if (cloud.covers(player, now)) {
                    cloud.revealed.add(player.getUUID());
                }
            }
            check(player);
        }
    }

    /**
     * Dentro de la comprobación del jugador de cada segundo: si ya no lo tapa ninguna nube, porque salió o porque se acabó,
     * quienes lo perseguían vuelven a buscarlo. Sin nadie anotado no hace nada, y nunca mira alrededor.
     */
    public static void check(ServerPlayer player) {
        if (LOST.isEmpty() || isHidden(player)) {
            return;
        }
        for (Mob mob : LOST.take(player.getUUID())) {
            AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (comesBack(mob.isAlive(), mob.level() == player.level(), mob.getTarget() == null, mob.distanceToSqr(player),
                    follow == null ? 16 : follow.getValue()) && mob.canAttack(player)) {
                mob.setTarget(player);
                if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                    mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
                }
            }
        }
    }

    /**
     * Vuelve a buscarlo solo si sigue vivo, en el mismo mundo, sin haber elegido a otro, y cerca: dentro de lo que esa
     * criatura sigue a alguien, y nunca más lejos que la mirada del conjuro.
     */
    static boolean comesBack(boolean alive, boolean sameWorld, boolean free, double distanceSqr, double follow) {
        double far = Math.min(follow, LOOK);
        return alive && sameWorld && free && distanceSqr <= far * far;
    }

    /** Al salir del mundo, su nube se va con él, y nadie queda anotado para buscarlo. */
    static void forget(UUID player) {
        CLOUDS.remove(player);
        LOST.take(player);
    }

    /** Al cerrar el mundo no queda nada: ni nubes ni criaturas anotadas. */
    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        CLOUDS.clear();
        LOST.clear();
    }
}
