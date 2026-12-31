package com.codecinis.ritual;

import com.codecinis.core.data.RitualDef;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Vec3i;
import org.jetbrains.annotations.Nullable;

/**
 * Compara lo construido alrededor del Pedestal con el plano de un ritual. Son solo cuentas: no conoce el mundo, así se
 * prueba sin abrir el juego. El plano vale en sus cuatro giros (el jugador no tiene que saber dónde está el este); se
 * queda con el giro al que le falta menos. Se llama al usar el Pedestal o el Sintonizador, nunca por tick.
 */
public final class RitualMatch {
    /** Qué hay en un lugar del plano. */
    public enum Spot {
        /** Uno de los bloques que valen. */
        RIGHT,
        /** Nada, o algo que se reemplaza al construir (aire, pasto). */
        EMPTY,
        /** Otro bloque. */
        WRONG
    }

    /** El mundo visto desde el Pedestal, que está en 0,0,0. */
    @FunctionalInterface
    public interface World {
        Spot at(Vec3i offset, RitualDef.Part part);
    }

    /**
     * Un lugar del plano que no está bien.
     *
     * @param at dónde, contado desde el Pedestal y ya girado
     * @param wrong hay otro bloque puesto; si es falso, no hay nada
     */
    public record Missing(Vec3i at, RitualDef.Part part, boolean wrong) {
    }

    /**
     * @param turns cuartos de vuelta del plano, de 0 a 3
     * @param missing lo que falta o está mal puesto
     * @param offering lo que hay sobre el Pedestal es lo que el ritual pide
     */
    public record Result(RitualDef ritual, int turns, List<Missing> missing, boolean offering) {
        public boolean built() {
            return missing.isEmpty();
        }

        public boolean complete() {
            return missing.isEmpty() && offering;
        }
    }

    private RitualMatch() {
    }

    /** Gira un lugar del plano esos cuartos de vuelta alrededor del Pedestal. La altura no cambia. */
    public static Vec3i turn(Vec3i at, int turns) {
        int x = at.getX();
        int z = at.getZ();
        for (int i = 0; i < (turns & 3); i++) {
            int before = x;
            x = -z;
            z = before;
        }
        return new Vec3i(x, at.getY(), z);
    }

    /** El giro del plano al que le falta menos. Si empatan, el primero: el plano tal como está escrito. */
    public static Result check(RitualDef ritual, World world, boolean offering) {
        Result best = null;
        for (int turns = 0; turns < 4; turns++) {
            List<Missing> missing = new ArrayList<>();
            for (RitualDef.Part part : ritual.pattern()) {
                Vec3i at = turn(part.at(), turns);
                Spot spot = world.at(at, part);
                if (spot != Spot.RIGHT) {
                    missing.add(new Missing(at, part, spot == Spot.WRONG));
                }
            }
            if (best == null || missing.size() < best.missing.size()) {
                best = new Result(ritual, turns, List.copyOf(missing), offering);
            }
            if (missing.isEmpty()) {
                break;
            }
        }
        return best;
    }

    /**
     * El ritual que está más cerca de completarse: el que tiene menos bloques por corregir y, si empatan, el que ya tiene
     * su ofrenda. Nulo si no hay ninguno.
     */
    @Nullable
    public static Result closest(Collection<RitualDef> rituals, World world, Predicate<RitualDef> offering) {
        Result best = null;
        for (RitualDef ritual : rituals) {
            Result result = check(ritual, world, offering.test(ritual));
            if (best == null || result.missing.size() < best.missing.size()
                    || result.missing.size() == best.missing.size() && result.offering && !best.offering) {
                best = result;
            }
        }
        return best;
    }

    /** El primer ritual completo, con su ofrenda. Nulo si a todos les falta algo. */
    @Nullable
    public static Result complete(Collection<RitualDef> rituals, World world, Predicate<RitualDef> offering) {
        for (RitualDef ritual : rituals) {
            if (offering.test(ritual)) {
                Result result = check(ritual, world, true);
                if (result.complete()) {
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * Cómo se reparten los dibujos del Sintonizador: cuántos lugares se marcan y con cuántos dibujos cada uno, sin pasar
     * nunca del tope.
     *
     * @return dos números: lugares que se marcan y dibujos por lugar
     */
    public static int[] share(int places, int budget, int most) {
        if (places <= 0 || budget <= 0) {
            return new int[] {0, 0};
        }
        int shown = Math.min(places, budget);
        return new int[] {shown, Math.max(1, Math.min(most, budget / shown))};
    }
}
