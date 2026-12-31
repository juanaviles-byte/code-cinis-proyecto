package com.codecinis.core.viva;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Cuánto cuesta llegar a cada clase y lo que eso cambia en la pelea: su daño, su aguante y los hechos distintos que pide cada
 * rango. Sin Minecraft. Los números vienen de {@code data/codecinis/niveles.json}, tal como los entrega el director; el
 * interruptor y las claves de sus criaturas, de {@code niveles_ajustes.json}.
 *
 * <p>Una clase que no está en los datos, como las ocultas, queda en 1. Con el interruptor apagado, todas.
 */
public final class Niveles {
    /** Por mucho que aguante, nunca recibe menos que esta parte del daño. */
    public static final float RECIBE_MINIMO = .45F;

    private record Uno(String camino, float dano, float aguante, int hechos) { }

    private static final Map<String, Uno> CLASES = new HashMap<>();
    /** Las claves de {@code vivas_numeros.json} que son daño de una criatura o una sombra suya. */
    private static final Map<String, Set<String>> PROPIAS = new HashMap<>();
    private static float porRango;
    /** El interruptor general: apagado, todas pelean y crecen como antes de los niveles. */
    private static volatile boolean encendido;

    static {
        JsonObject n = lee("niveles.json"), a = lee("niveles_ajustes.json");
        try {
            porRango = n.has("por_rango") ? n.get("por_rango").getAsFloat() : 0;
            if (n.has("clases")) for (Map.Entry<String, JsonElement> e : n.getAsJsonObject("clases").entrySet()) {
                JsonObject c = e.getValue().getAsJsonObject();
                CLASES.put(e.getKey(), new Uno(c.get("camino").getAsString(), c.get("dano").getAsFloat(), c.get("aguante").getAsFloat(), c.get("hechos").getAsInt()));
            }
            if (a.has("propias")) for (Map.Entry<String, JsonElement> e : a.getAsJsonObject("propias").entrySet()) {
                Set<String> s = new HashSet<>();
                for (JsonElement k : e.getValue().getAsJsonArray()) s.add(k.getAsString());
                PROPIAS.put(e.getKey(), s);
            }
            encendido = !CLASES.isEmpty() && (!a.has("encendido") || a.get("encendido").getAsBoolean());
        } catch (RuntimeException x) {
            CLASES.clear();
            encendido = false;
            falla("niveles.json", x);
        }
    }

    private Niveles() { }

    private static JsonObject lee(String cual) {
        try (InputStream en = Niveles.class.getResourceAsStream("/data/codecinis/" + cual)) {
            if (en != null) return JsonParser.parseReader(new InputStreamReader(en, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException x) {
            falla(cual, x);
        }
        return new JsonObject();
    }

    private static void falla(String cual, Exception x) { org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: {} no se pudo leer; las clases quedan sin nivel", cual, x); }

    public static boolean encendido() { return encendido; }
    /** Para las pruebas. En el juego lo dice {@code niveles_ajustes.json}. */
    public static void enciende(boolean si) { encendido = si && !CLASES.isEmpty(); }

    /** Las que tienen nivel. */
    public static Set<String> clases() { return java.util.Collections.unmodifiableSet(CLASES.keySet()); }

    /** Cada rango suma a la fuerza; la mitad va al daño y la otra al aguante, así que a cada lado le toca la raíz. */
    private static float crece(int rango) { return (float) Math.sqrt(1 + porRango * Math.max(0, Math.min(4, rango))); }

    /** Por cuánto se multiplica lo que hiere. */
    public static float dano(String clase, int rango) {
        Uno u = encendido ? CLASES.get(clase) : null;
        return u == null ? 1 : u.dano * crece(rango);
    }

    /** Qué parte recibe de un golpe. Nunca menos de {@link #RECIBE_MINIMO}. */
    public static float recibe(String clase, int rango) {
        Uno u = encendido ? CLASES.get(clase) : null;
        return u == null ? 1 : Math.max(RECIBE_MINIMO, 1 / (u.aguante * crece(rango)));
    }

    /** Si ese número de la clase es daño que cambia con su nivel: su golpe, su especial y lo que hiere una criatura suya. */
    public static boolean esDano(String clase, String clave) {
        return clave.equals("golpe") || clave.equals("especial") || PROPIAS.getOrDefault(clase, Set.of()).contains(clave);
    }

    /** Cuántos hechos distintos pide cada rango; 0 si no pide variedad. */
    public static int hechos(String clase) {
        Uno u = encendido ? CLASES.get(clase) : null;
        return u == null ? 0 : u.hechos;
    }

    /** Lo único que ve el jugador: Abierto, Cercano, Medio, Empinado, Arduo o Extremo. Vacío si la clase no tiene nivel. */
    public static String camino(String clase) {
        Uno u = encendido ? CLASES.get(clase) : null;
        return u == null || u.camino.isEmpty() ? "" : Character.toUpperCase(u.camino.charAt(0)) + u.camino.substring(1);
    }
}
