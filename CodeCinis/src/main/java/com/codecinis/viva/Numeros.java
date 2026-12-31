package com.codecinis.viva;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Los números de pelea, en un solo archivo: {@code data/codecinis/vivas_numeros.json}. Los pone el director. */
final class Numeros {
    private static final Map<String, Float> TODOS = new HashMap<>();

    static {
        try (InputStream en = Numeros.class.getResourceAsStream("/data/codecinis/vivas_numeros.json")) {
            if (en != null) {
                JsonObject o = JsonParser.parseReader(new InputStreamReader(en, StandardCharsets.UTF_8)).getAsJsonObject();
                for (String clase : o.keySet()) {
                    if (!o.get(clase).isJsonObject()) continue;
                    JsonObject c = o.getAsJsonObject(clase);
                    for (String k : c.keySet()) TODOS.put(clase + "." + k, c.get(k).getAsFloat());
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            LogUtils.getLogger().error("Code Cinis: vivas_numeros.json no se pudo leer", e);
        }
    }

    private Numeros() { }

    static float de(String clase, String clave, float deFabrica) { return TODOS.isEmpty() ? deFabrica : TODOS.getOrDefault(clase + "." + clave, deFabrica); }
}
