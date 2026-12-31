package com.codecinis.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.codecinis.core.data.Definitions;
import com.codecinis.core.data.MeaningDef;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** El mismo acto significa cosas distintas según el contexto (sección 0-B del manifiesto). Usa los JSON del mod. */
class InterpreterTest {
    private static final List<MeaningDef> RULES = ShippedJson.read(Definitions.MEANINGS);

    private static String meaning(String fact, Map<String, Integer> numbers, String... marks) {
        return Interpreter.interpret(fact, new Context(numbers, Set.of(marks)), RULES)
                .map(MeaningDef::meaning).orElse("sin juicio");
    }

    @Test
    void matarUnaVacaConHambreYUsarLaCarneEsNecesidad() {
        assertEquals("necesidad", meaning("mata_animal_manso", Map.of("hambre", 6), "despues.recoge_carne"));
    }

    @Test
    void matarUnaVacaConComidaYDejarTodoEnElSueloEsCrueldad() {
        assertEquals("crueldad", meaning("mata_animal_manso", Map.of("hambre", 18), "lleva_comida"));
    }

    @Test
    void huirConPocaVidaEsPrudencia() {
        assertEquals("prudencia", meaning("huye_de_combate", Map.of("vida", 20)));
    }

    @Test
    void huirDejandoAtrasALaBestiaEsAbandonoAunqueQuedePocaVida() {
        assertEquals("abandono", meaning("huye_de_combate", Map.of("vida", 20), "bestia_en_peligro"));
    }

    @Test
    void volverPorLaBestiaYaNoEsAbandono() {
        assertEquals("prudencia",
                meaning("huye_de_combate", Map.of("vida", 20), "bestia_en_peligro", "despues.vuelve_por_bestia"));
    }

    @Test
    void siNadaEncajaNoJuzga() {
        assertEquals("sin juicio", meaning("mata_animal_manso", Map.of("hambre", 18), "despues.recoge_carne"));
        assertEquals("sin juicio", meaning("hecho_desconocido", Map.of()));
    }

    // Punto 4
    private static MeaningDef rule(String name, int priority, String when) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("codecinis", name);
        return Definitions.MEANINGS.parse(id, JsonParser.parseString("""
                {"id": "codecinis:%s", "fact": "huye_de_combate", "priority": %d, "when": %s,
                 "meaning": "%s", "axes": {}, "weight": 1}
                """.formatted(name, priority, when, name))).result().orElseThrow();
    }

    private static String winner(List<String> ties, MeaningDef... rules) {
        Context context = new Context(Map.of("vida", 20), Set.of("de_noche", "llueve"));
        return Interpreter.interpret("huye_de_combate", context, List.of(rules), ties::add).orElseThrow().meaning();
    }

    @Test
    void laPrioridadMandaSobreElNumeroDeCondiciones() {
        List<String> ties = new ArrayList<>();
        MeaningDef simple = rule("simple", 5, "{\"has\": [\"de_noche\"]}");
        MeaningDef detailed = rule("detallada", 0, "{\"has\": [\"de_noche\", \"llueve\"]}");
        assertEquals("simple", winner(ties, simple, detailed));
        assertEquals("simple", winner(ties, detailed, simple));
        assertEquals(List.of(), ties, "Con prioridades distintas no hay empate");
    }

    @Test
    void aIgualPrioridadGanaLaQueExigeMas() {
        List<String> ties = new ArrayList<>();
        assertEquals("detallada", winner(ties, rule("simple", 0, "{\"has\": [\"de_noche\"]}"),
                rule("detallada", 0, "{\"has\": [\"de_noche\", \"llueve\"]}")));
        assertEquals(List.of(), ties);
    }

    @Test
    void elEmpateSeResuelveSiempreIgualYAvisa() {
        MeaningDef a = rule("a_primero", 0, "{\"has\": [\"de_noche\"]}");
        MeaningDef b = rule("b_segundo", 0, "{\"has\": [\"llueve\"]}");
        MeaningDef weak = rule("c_debil", -1, "{\"has\": [\"llueve\"]}");
        for (MeaningDef[] order : new MeaningDef[][] {{a, b, weak}, {b, a, weak}, {weak, b, a}}) {
            List<String> ties = new ArrayList<>();
            assertEquals("a_primero", winner(ties, order), "El orden de los archivos no cambia el resultado");
            assertEquals(1, ties.size());
            assertTrue(ties.get(0).contains("codecinis:a_primero") && ties.get(0).contains("codecinis:b_segundo")
                    && ties.get(0).contains("priority"), ties.get(0));
        }
    }
}
