package com.codecinis.magic;

import com.codecinis.CodeCinis;
import com.codecinis.core.data.PageDef.Margin;
import com.codecinis.magic.Spells.Force;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Llamado: convocar. Sale una llamada, y los animales tranquilos del lugar responden y se acercan. Una sola mirada alrededor
 * al lanzar y un camino por animal: no los sigue llamando ni cambia cómo se portan; caminan una vez hasta donde estabas y
 * siguen con lo suyo. Para que buscar tantos caminos no dé un tirón, en el instante del lanzamiento responden hasta
 * {@value #AT_ONCE}; si la página arrancada llamó a más, los que faltan responden un momento después, dentro de la
 * comprobación del jugador de cada segundo. Solo responden los de la lista de los datos ({@code tags/entity_types/llamado.json}): animales de
 * Minecraft. La bestia propia llega más adelante y no está aquí. Los números salen de {@code tools/equilibrio/conjuros.py}.
 */
public final class Call {
    public static final int WAIT = 200;
    public static final double RADIUS = 16;
    public static final int ANIMALS = 5;
    public static final TagKey<EntityType<?>> ANSWERS = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "llamado"));
    /** Quien ya está a esta distancia no necesita venir. */
    private static final double ALREADY_HERE = 3;
    private static final double PACE = 1.1;
    /** Cuántos caminos se buscan en el mismo instante, como máximo. */
    static final int AT_ONCE = ANIMALS;
    /** Una respuesta que se atrasó más que esto ya no vale. */
    private static final int TOO_LATE = 60;

    /** Los animales que ya se eligieron y todavía no responden. {@code coming} es cuántos responden en total, para el dibujo. */
    private record Late(Level level, List<PathfinderMob> animals, int coming, long since) {
    }

    /** Por jugador, los que faltan de su último Llamado: cinco como máximo. No se guarda. */
    private static final Map<UUID, Late> LATE = new HashMap<>();

    private Call() {
    }

    static boolean cast(ServerPlayer player, Optional<Margin> margin, Force force) {
        boolean weak = force == Force.WEAK;
        double radius = RADIUS * Spells.stretch(margin, force, Margin.LEJOS);
        int most = weak ? 1 : force == Force.FULL ? ANIMALS * 2 : ANIMALS;
        List<PathfinderMob> near = player.level().getEntitiesOfClass(PathfinderMob.class, player.getBoundingBox().inflate(radius, radius / 2, radius),
                animal -> animal.getType().is(ANSWERS) && free(animal, player) && animal.distanceToSqr(player) <= radius * radius)
                .stream().sorted(Comparator.comparingDouble((PathfinderMob animal) -> animal.distanceToSqr(player))).limit(most).toList();
        List<PathfinderMob> answered = new ArrayList<>();
        int asked = 0;
        // Los más cercanos responden ya. Si ninguno de ellos encuentra por dónde venir, se sigue con los demás: así el
        // conjuro nunca gasta sin que alguien responda.
        while (asked < near.size() && (asked < AT_ONCE || answered.isEmpty())) {
            PathfinderMob animal = near.get(asked++);
            if (answer(player, animal)) {
                answered.add(animal);
            }
        }
        List<PathfinderMob> late = new ArrayList<>(near.subList(asked, near.size()));
        int coming = answered.size() + late.size();
        for (PathfinderMob animal : answered) {
            show(player, animal, coming);
        }
        if (late.isEmpty()) {
            LATE.remove(player.getUUID());
        } else {
            LATE.put(player.getUUID(), new Late(player.level(), late, coming, player.level().getGameTime()));
        }
        // La llamada suena aunque nadie responda; pero entonces no gasta.
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.CALL, player.getX(), player.getY(), player.getZ(), (float) radius, coming, weak ? 1 : 0,
                Spells.usesOf(player, Spells.CALL)));
        return !answered.isEmpty();
    }

    /** Puede responder: está vivo y suelto, sin nadie a quien atacar, y no está ya al lado de quien llama. */
    private static boolean free(PathfinderMob animal, ServerPlayer player) {
        return animal.isAlive() && !animal.isNoAi() && !animal.isLeashed() && !animal.isPassenger() && !animal.isVehicle()
                && animal.getTarget() == null && !(animal instanceof TamableAnimal pet && pet.isOrderedToSit())
                && animal.distanceToSqr(player) > ALREADY_HERE * ALREADY_HERE;
    }

    /** Un camino hasta dos bloques de quien llamó. Si no hay por dónde, no responde. */
    private static boolean answer(ServerPlayer player, PathfinderMob animal) {
        Path path = animal.getNavigation().createPath(player, 2);
        if (path == null || !animal.getNavigation().moveTo(path, PACE)) {
            return false;
        }
        animal.getLookControl().setLookAt(player);
        // Los animales que deciden con «cerebro» (cabra, camello, rana, sniffer) necesitan además saber adónde van;
        // a los demás esto no les hace nada.
        animal.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(player.blockPosition(), (float) PACE, 2));
        return true;
    }

    /** Lo que se ve y se oye de un animal que responde: su onda, su nota y sus huellas hacia quien llamó. */
    private static void show(ServerPlayer player, PathfinderMob animal, int coming) {
        double dx = player.getX() - animal.getX();
        double dz = player.getZ() - animal.getZ();
        double far = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        BookNetwork.fx(player.level(), new BookFx(BookFx.Kind.CALL_ANSWER, animal.getX(), animal.getY(), animal.getZ(), (float) (dx / far),
                coming, (float) (dz / far)));
    }

    /**
     * Dentro de la comprobación del jugador de cada segundo: responden los animales que faltaban de su último Llamado, si
     * todavía pueden. Sin nadie pendiente no hace nada, y no mira alrededor: ya estaban elegidos.
     */
    public static void check(ServerPlayer player) {
        if (LATE.isEmpty()) {
            return;
        }
        Late late = LATE.remove(player.getUUID());
        if (late == null) {
            return;
        }
        long waited = player.level().getGameTime() - late.since;
        if (!player.isAlive() || player.level() != late.level || waited < 0 || waited > TOO_LATE) {
            return;
        }
        for (PathfinderMob animal : late.animals) {
            if (animal.level() == late.level && free(animal, player) && answer(player, animal)) {
                show(player, animal, late.coming);
            }
        }
    }

    /** Al salir del mundo, los que faltaban ya no responden. */
    static void forget(UUID player) {
        LATE.remove(player);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        LATE.clear();
    }
}
