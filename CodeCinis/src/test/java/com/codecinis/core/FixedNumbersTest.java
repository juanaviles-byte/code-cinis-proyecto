package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Un número publicado nunca cambia de dueño ni se reutiliza. {@code numeros_publicados.json} es la copia de lo ya
 * entregado: solo se le agregan líneas al final de cada sección, jamás se cambian ni se borran.
 */
class FixedNumbersTest {
    private static JsonObject file(String name) {
        return JsonParser.parseReader(new InputStreamReader(
                FixedNumbersTest.class.getResourceAsStream(name), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void losNumerosPublicadosNoCambian() {
        JsonObject now = file("/codecinis_numeros.json");
        JsonObject published = file("/numeros_publicados.json");
        assertEquals(published.keySet(), now.keySet());
        for (String section : published.keySet()) {
            JsonObject before = published.getAsJsonObject(section);
            JsonObject after = now.getAsJsonObject(section);
            before.entrySet().forEach(entry -> assertEquals(entry.getValue(), after.get(entry.getKey()), section + ": «"
                    + entry.getKey() + "» cambió o se borró. Aunque se quite el contenido, su línea se queda."));
            assertEquals(before.keySet(), after.keySet(), section + ": lo nuevo también va en numeros_publicados.json");
            Set<Integer> numbers = new HashSet<>();
            after.entrySet().forEach(entry -> assertTrue(numbers.add(entry.getValue().getAsInt()),
                    section + ": número repetido en " + entry.getKey()));
        }
    }

    @Test
    void cadaSeccionSeLeeEnLosDosSentidos() {
        for (FixedNumbers section : List.of(FixedNumbers.MISSIONS, FixedNumbers.BOOKS, FixedNumbers.GUILDS,
                FixedNumbers.DEITIES, FixedNumbers.GUILD_TASKS, FixedNumbers.LINES)) {
            section.names().forEach(name -> assertEquals(name, section.name(section.of(name).getAsInt()).orElseThrow()));
        }
        assertEquals(OptionalInt.empty(), FixedNumbers.BOOKS.of("no_existe"));
        assertTrue(FixedNumbers.BOOKS.name(999).isEmpty(), "Un número desconocido no es un error");
        assertEquals(List.of(6, 24, 5, 9, 35, 378), List.of(FixedNumbers.MISSIONS.names().size(),
                FixedNumbers.BOOKS.names().size(), FixedNumbers.GUILDS.names().size(),
                FixedNumbers.DEITIES.names().size(), FixedNumbers.GUILD_TASKS.names().size(),
                FixedNumbers.LINES.names().size()));
    }

    @Test
    void lasManchasTienenElNumeroPublicado() {
        JsonObject marks = file("/codecinis_numeros.json").getAsJsonObject("page_marks");
        assertEquals(marks.size(), PageMark.values().length);
        for (PageMark mark : PageMark.values()) {
            assertEquals(marks.get(mark.getSerializedName()).getAsInt(), mark.number());
            assertTrue(mark.number() >= 1 && mark.number() <= PageMark.MAX);
        }
    }
}
