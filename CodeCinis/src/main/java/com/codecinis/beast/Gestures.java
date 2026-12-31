package com.codecinis.beast;

import com.codecinis.CodeCinis;
import com.codecinis.beast.GestureRules.Kind;
import com.codecinis.story.Missions;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

/**
 * Los gestos de los animales. Hasta que el jugador sea Botánico, los animales no hablan: cuando él se lo pide al animal
 * que mira (cruceta derecha), el animal gruñe, da un rodeo, se queda quieto o se va, y el libro lo interpreta.
 * Ocurre solo cuando el jugador lo pide. A los animales de Minecraft no se les cambia nada: solo se les dice, esa vez,
 * adónde caminar o adónde mirar. Responden los de la lista {@code codecinis:hace_gestos}, que se amplía con datos.
 */
public final class Gestures {
    public static final TagKey<EntityType<?>> ANIMALS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "hace_gestos"));
    /**
     * Cómo interpreta el libro cada gesto: el nombre de su frase en {@code mind/lines/gestos.json}. La versión (seca hasta
     * que el libro acepta al jugador; después, en confianza) la elige {@code Mente.gestoDeAnimal}.
     */
    private static final Map<Kind, String> BOOK_READS = Map.of(Kind.GRUNE, "gesto_grune", Kind.RODEA, "gesto_rodeo",
            Kind.QUIETO, "gesto_quieto", Kind.SE_VA, "gesto_se_va");
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();

    private Gestures() {
    }

    /** Solo para pruebas: el jugador puede pedir otro gesto de inmediato. */
    public static void forgetRest(ServerPlayer player) {
        LAST.remove(player);
    }

    /** El jugador pide un gesto a ese animal. Vacío si no es un animal que responda, está lejos o pidió hace muy poco. */
    public static Optional<Kind> ask(ServerPlayer player, Entity target) {
        long now = player.level().getGameTime();
        Long last = LAST.get(player);
        if (!(target instanceof PathfinderMob animal) || !animal.isAlive() || !animal.getType().is(ANIMALS)
                || animal.level() != player.level() || animal.distanceTo(player) > GestureRules.ASK_RANGE + 2
                || last != null && now >= last && now - last < GestureRules.REST_TICKS) {
            return Optional.empty();
        }
        LAST.put(player, now);
        ServerLevel level = player.serverLevel();
        List<WanderingBramble> brambles = level.getEntitiesOfClass(WanderingBramble.class,
                animal.getBoundingBox().inflate(GestureRules.BRAMBLE_RANGE, 6, GestureRules.BRAMBLE_RANGE), Entity::isAlive);
        List<Monster> threats = brambles.isEmpty() ? level.getEntitiesOfClass(Monster.class,
                animal.getBoundingBox().inflate(GestureRules.THREAT_RANGE, 6, GestureRules.THREAT_RANGE), Entity::isAlive) : List.of();
        boolean needs = GestureRules.isHurt(animal.getHealth(), animal.getMaxHealth()) || animal instanceof CinisWolf wolf && wolf.isHungry();
        Kind kind = GestureRules.choose(!brambles.isEmpty(), !threats.isEmpty(), needs);
        // Echado no se va, solo aparta la cabeza: entonces el libro no dice que se fue.
        boolean turnsHead = kind == Kind.SE_VA && animal instanceof CinisWolf lying && lying.isLying();
        switch (kind) {
            case RODEA -> circle(animal, brambles.get(0));
            case GRUNE -> growl(animal, threats.get(0));
            case QUIETO -> stay(animal, player);
            case SE_VA -> leave(animal, player);
        }
        Missions.note(player, turnsHead ? "" : com.codecinis.mind.Mente.gestoDeAnimal(player, BOOK_READS.get(kind)));
        Missions.onGesture(player, animal, kind, brambles.isEmpty() ? null : brambles.get(0));
        return Optional.of(kind);
    }

    /** Da un rodeo: camina por un círculo alrededor de la Zarza, sin dejar de mirarla. */
    private static void circle(PathfinderMob animal, WanderingBramble bramble) {
        double angle = Math.atan2(animal.getZ() - bramble.getZ(), animal.getX() - bramble.getX()) + 1.2;
        double radius = Math.max(8, animal.distanceTo(bramble));
        animal.getNavigation().moveTo(bramble.getX() + Math.cos(angle) * radius, bramble.getY(), bramble.getZ() + Math.sin(angle) * radius, 1);
        animal.getLookControl().setLookAt(bramble);
    }

    private static void growl(PathfinderMob animal, Entity threat) {
        animal.getNavigation().stop();
        animal.getLookControl().setLookAt(threat, 30, 30);
        if (animal instanceof CinisWolf wolf) {
            wolf.gesture(CinisWolf.GROWL, 60);
        } else if (animal instanceof Wolf) {
            animal.playSound(SoundEvents.WOLF_GROWL, 1, 1);
        } else {
            animal.playAmbientSound();
        }
    }

    private static void stay(PathfinderMob animal, ServerPlayer player) {
        animal.getNavigation().stop();
        animal.getLookControl().setLookAt(player, 30, 30);
        if (animal instanceof CinisWolf wolf) {
            wolf.gesture(CinisWolf.STILL, 60);
        }
    }

    private static void leave(PathfinderMob animal, ServerPlayer player) {
        if (animal instanceof CinisWolf wolf && wolf.isLying()) {
            // Echado no se va: aparta la cabeza.
            wolf.gesture(CinisWolf.STILL, 40);
            return;
        }
        Vec3 away = DefaultRandomPos.getPosAway(animal, 12, 5, player.position());
        if (away != null) {
            animal.getNavigation().moveTo(away.x, away.y, away.z, 1);
        }
    }
}
