package com.codecinis.compat;

import com.codecinis.core.Pillar;
import com.codecinis.core.tumba.FichaTumba;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Lee del JAR la lista de tumbas y a qué número de clase corresponde cada una. No nombra a Gravestone.
 * Si un archivo falta o está mal, la lista queda vacía y se ve la lápida de siempre.
 */
public final class TumbasLista {
    private static final String[] ARCHIVOS = {"tumbas.json", "tumbas_reservadas.json"};

    private TumbasLista() {
    }

    public static Map<String, FichaTumba> fichas() {
        Map<String, FichaTumba> lista = new LinkedHashMap<>();
        try {
            for (String archivo : ARCHIVOS) {
                JsonObject todas = lee(archivo);
                if (todas == null) continue;
                JsonObject o = todas.getAsJsonObject("tumbas");
                for (String id : o.keySet()) {
                    JsonObject f = o.getAsJsonObject(id), p = f.getAsJsonObject("placa");
                    JsonArray a = f.has("pilares") ? f.getAsJsonArray("pilares") : new JsonArray();
                    int[] pilares = new int[a.size()];
                    for (int i = 0; i < pilares.length; i++) pilares[i] = pilar(a.get(i).getAsString());
                    lista.put(id, new FichaTumba(id, f.get("modelo").getAsString(), pilares, f.has("necro"),
                            f.has("gema") ? Integer.parseInt(f.get("gema").getAsString().substring(1), 16) : -1,
                            f.has("cubierta_para_otros"),
                            p.get("x").getAsFloat(), p.get("y").getAsFloat(), p.get("z").getAsFloat(), p.get("ancho").getAsFloat()));
                }
            }
        } catch (RuntimeException e) {
            LogUtils.getLogger().warn("No se pudo leer la lista de tumbas; se verá la lápida de siempre", e);
            return Map.of();
        }
        return lista;
    }

    /** De número de clase a nombre de tumba. Una clase que no esté en la tabla usa la sencilla. */
    public static IntFunction<String> nombres() {
        Map<Integer, String> tabla = new HashMap<>();
        try {
            JsonObject o = lee("tumbas_numeros.json");
            if (o != null) {
                for (Map.Entry<String, JsonElement> e : o.entrySet()) tabla.put(Integer.parseInt(e.getKey()), e.getValue().getAsString());
            }
        } catch (RuntimeException e) {
            LogUtils.getLogger().warn("No se pudo leer qué tumba lleva cada clase; se usará la sencilla", e);
        }
        return tabla::get;
    }

    private static int pilar(String nombre) {
        String clave = Pillar.key(nombre);
        for (Pillar p : Pillar.values()) if (p.getSerializedName().equals(clave)) return p.ordinal();
        return -1;
    }

    private static JsonObject lee(String archivo) {
        try (InputStream entra = TumbasLista.class.getResourceAsStream("/assets/codecinis/" + archivo)) {
            if (entra == null) return null;
            return JsonParser.parseReader(new InputStreamReader(entra, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
