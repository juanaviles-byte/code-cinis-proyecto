package com.codecinis.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * El número fijo con que se guarda cada misión, libro, gremio, deidad, encargo y frase. Están en {@code codecinis_numeros.json}.
 * Un número nunca cambia de dueño: si el contenido se quita, su línea se queda. Lo vigila {@code FixedNumbersTest}.
 * El archivo se lee del propio mod y no de los datos del mundo, para que ningún paquete de datos pueda cambiarlo.
 */
public final class FixedNumbers {
    private static final String FILE = "/codecinis_numeros.json";
    private static final JsonObject ALL = read();

    public static final FixedNumbers MISSIONS = new FixedNumbers("missions", 65_535);
    public static final FixedNumbers BOOKS = new FixedNumbers("books", 1_024);
    public static final FixedNumbers GUILDS = new FixedNumbers("guilds", CodeCinisColecciones.GUILDS);
    public static final FixedNumbers DEITIES = new FixedNumbers("deities", 64);
    public static final FixedNumbers LINES = new FixedNumbers("lines", SaidLines.MAX);
    public static final FixedNumbers GUILD_TASKS = new FixedNumbers("guild_tasks", CodeCinisColecciones.GUILD_TASKS);

    private final Map<String, Integer> byName = new HashMap<>();
    private final Map<Integer, String> byNumber = new HashMap<>();

    private FixedNumbers(String section, int max) {
        for (Map.Entry<String, JsonElement> entry : ALL.getAsJsonObject(section).entrySet()) {
            int number = entry.getValue().getAsInt();
            String owner = byNumber.put(number, entry.getKey());
            if (number < 1 || number > max || owner != null) {
                throw new IllegalStateException(FILE + ", " + section + ": número no válido o repetido en "
                        + entry.getKey() + " (" + number + ")");
            }
            byName.put(entry.getKey(), number);
        }
    }

    private static JsonObject read() {
        try (InputStream in = FixedNumbers.class.getResourceAsStream(FILE)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Desde 1. Vacío si nunca se le dio número. */
    public OptionalInt of(String name) {
        Integer number = byName.get(name);
        return number == null ? OptionalInt.empty() : OptionalInt.of(number);
    }

    /** Vacío si es un número que esta versión no conoce. */
    public Optional<String> name(int number) {
        return Optional.ofNullable(byNumber.get(number));
    }

    public Set<String> names() {
        return Set.copyOf(byName.keySet());
    }
}
