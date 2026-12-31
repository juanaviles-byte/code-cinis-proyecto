package com.codecinis.ritual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.core.data.RitualDef;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import org.junit.jupiter.api.Test;

/** El plano del Alambique de Campo contra lo construido: completo, girado, con algo que falta y con algo mal puesto. */
class RitualMatchTest {
    private static ExtraCodecs.TagOrElementLocation block(String name) {
        return new ExtraCodecs.TagOrElementLocation(ResourceLocation.fromNamespaceAndPath("minecraft", name), false);
    }

    private static final RitualDef ALAMBIQUE = new RitualDef(ResourceLocation.fromNamespaceAndPath("codecinis", "alambique_de_campo"),
            ResourceLocation.fromNamespaceAndPath("codecinis", "gran_alquimista"),
            List.of(new RitualDef.Part(new Vec3i(2, 0, 0), List.of(block("cauldron"))),
                    new RitualDef.Part(new Vec3i(2, -1, 0), List.of(block("fire"), block("lava"))),
                    new RitualDef.Part(new Vec3i(-2, 0, 0), List.of(block("lightning_rod")))),
            List.of(), Optional.of(block("glass_bottle")));

    /** Un mundo de mentira: en cada lugar hay un nombre de bloque, o nada. */
    private static RitualMatch.World world(Map<Vec3i, String> built) {
        return (at, part) -> {
            String there = built.get(at);
            if (there == null) {
                return RitualMatch.Spot.EMPTY;
            }
            return part.block().stream().anyMatch(b -> b.id().getPath().equals(there)) ? RitualMatch.Spot.RIGHT : RitualMatch.Spot.WRONG;
        };
    }

    private static Map<Vec3i, String> built(int turns) {
        Map<Vec3i, String> built = new HashMap<>();
        built.put(RitualMatch.turn(new Vec3i(2, 0, 0), turns), "cauldron");
        built.put(RitualMatch.turn(new Vec3i(2, -1, 0), turns), "lava");
        built.put(RitualMatch.turn(new Vec3i(-2, 0, 0), turns), "lightning_rod");
        return built;
    }

    @Test
    void completoEnSusCuatroGiros() {
        for (int turns = 0; turns < 4; turns++) {
            RitualMatch.Result result = RitualMatch.complete(List.of(ALAMBIQUE), world(built(turns)), ritual -> true);
            assertNotNull(result, "No lo reconoce girado " + turns + " cuartos");
            assertTrue(result.complete());
        }
    }

    @Test
    void sinOfrendaNoSeCumpleYNoFaltaNingunBloque() {
        assertNull(RitualMatch.complete(List.of(ALAMBIQUE), world(built(0)), ritual -> false));
        RitualMatch.Result result = RitualMatch.closest(List.of(ALAMBIQUE), world(built(0)), ritual -> false);
        assertTrue(result.built());
        assertFalse(result.complete());
    }

    @Test
    void diceQueFaltaYQueEstaMalPuesto() {
        Map<Vec3i, String> built = built(1);
        built.remove(RitualMatch.turn(new Vec3i(-2, 0, 0), 1));
        built.put(RitualMatch.turn(new Vec3i(2, -1, 0), 1), "dirt");
        assertNull(RitualMatch.complete(List.of(ALAMBIQUE), world(built), ritual -> true));
        RitualMatch.Result result = RitualMatch.closest(List.of(ALAMBIQUE), world(built), ritual -> true);
        assertEquals(1, result.turns(), "Debía quedarse con el giro al que le falta menos");
        assertEquals(2, result.missing().size());
        assertEquals(1, result.missing().stream().filter(RitualMatch.Missing::wrong).count());
        assertEquals(1, result.missing().stream().filter(missing -> !missing.wrong()).count());
    }

    @Test
    void elSintonizadorNuncaPasaDeSuTope() {
        assertEquals(0, RitualMatch.share(0, 40, 8)[0]);
        for (int places = 1; places <= 125; places++) {
            int[] share = RitualMatch.share(places, 40, 8);
            assertTrue(share[0] * share[1] <= 40, "Con " + places + " lugares dibuja " + share[0] * share[1]);
            assertTrue(share[1] >= 1 && share[1] <= 8);
        }
    }
}
