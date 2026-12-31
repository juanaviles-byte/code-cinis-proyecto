package com.codecinis.client.claro;

import com.codecinis.CodeCinis;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que el jugador necesita saber de cada clase, escrito una sola vez: {@code assets/codecinis/claro/<clase>.json}. De ahí
 * salen la línea del conjuro, las pistas, la rueda, la página «Qué puedo hacer» y el color de la marca. {@code _comun.json}
 * trae lo de todos.
 */
public final class Fichas implements ResourceManagerReloadListener {
    /** Un botón y lo que hace. {@code hoja}: sale en «Qué puedo hacer». {@code pista}: se enseña al jugar. {@code nombre} es R2, L2, L1, R1, izquierda, derecha, abajo, arriba o panel. */
    public record Boton(String id, String nombre, boolean mantiene, boolean agachado, String hace, String cuando, boolean hoja, boolean pista) { }

    /** @param marca cuántos ticks queda la marca sobre el blanco, si el conjuro no dice otra cosa */
    public record Conjuro(String hace, String pide, double alcance, int color, int marca) { }

    /** Qué decir cuando algo falta: tres palabras y, si hay cómo conseguirlo, una frase con sus botones entre llaves. */
    public record Falta(String dice, String como) { }

    public static final class Clase {
        public final List<Boton> cerrado = new ArrayList<>(), abierto = new ArrayList<>();
        /** Con qué en la mano responde. Va al pie de su lista. */
        public String nota = "", notaAbierto = "";
    }

    /** Colores de acción: rojo ataca, verde cura, dorado protege, celeste sujeta, blanco revela, ámbar forja. */
    private static final Map<String, Integer> COLORES = Map.of("rojo", 0xFF4A38, "verde", 0x6BE070, "dorado", 0xFFC93C, "celeste", 0x5CD6FF,
            "blanco", 0xFFFFFF, "ambar", 0xFF9A2E);
    private static final Map<Integer, Clase> CLASES = new HashMap<>();
    private static final Map<String, Conjuro> CONJUROS = new HashMap<>();
    private static final Map<String, Falta> FALTAS = new HashMap<>();
    private static Clase comun = new Clase();
    /** Cambia al recargar los datos: quien guarda algo de aquí lo busca de nuevo. */
    static int vuelta;

    /** Los de esa clase o, si no tiene ficha, los de quien todavía no tiene clase. */
    public static Clase clase(int numero) { return CLASES.getOrDefault(numero, comun); }
    public static Clase comun() { return comun; }
    @Nullable public static Conjuro conjuro(String nombre) { return CONJUROS.get(nombre); }
    @Nullable public static Falta falta(String condicion) { return FALTAS.get(condicion); }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        CLASES.clear();
        CONJUROS.clear();
        FALTAS.clear();
        comun = new Clase();
        vuelta++;
        for (Map.Entry<ResourceLocation, Resource> e : manager.listResources("claro", n -> n.getNamespace().equals(CodeCinis.ID) && n.getPath().endsWith(".json")).entrySet()) {
            try (Reader r = e.getValue().openAsReader()) {
                lee(GsonHelper.parse(r), e.getKey().getPath().endsWith("/_comun.json"));
            } catch (java.io.IOException | RuntimeException x) {
                // Una ficha mal escrita no apaga las demás.
                LogUtils.getLogger().error("Code Cinis: no se pudo leer la ficha {}", e.getKey(), x);
            }
        }
    }

    private static void lee(JsonObject j, boolean deTodos) {
        int numero = GsonHelper.getAsInt(j, "clase", -1);
        Clase c = deTodos ? comun : new Clase();
        c.nota = GsonHelper.getAsString(j, "nota", "");
        c.notaAbierto = GsonHelper.getAsString(j, "nota_abierto", "");
        botones(j, "cerrado", numero, c.cerrado);
        botones(j, "abierto", numero, c.abierto);
        if (!deTodos) CLASES.put(numero, c);
        if (j.has("conjuros")) for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("conjuros").entrySet()) {
            JsonObject k = e.getValue().getAsJsonObject();
            CONJUROS.put(e.getKey(), new Conjuro(GsonHelper.getAsString(k, "hace"), GsonHelper.getAsString(k, "pide", ""), GsonHelper.getAsDouble(k, "alcance", 16),
                    COLORES.getOrDefault(GsonHelper.getAsString(k, "color", "blanco"), 0xFFFFFF), GsonHelper.getAsInt(k, "marca", 16)));
        }
        if (j.has("faltas")) for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("faltas").entrySet()) {
            JsonObject k = e.getValue().getAsJsonObject();
            FALTAS.put(e.getKey(), new Falta(GsonHelper.getAsString(k, "dice"), GsonHelper.getAsString(k, "como", "")));
        }
    }

    private static void botones(JsonObject j, String cual, int numero, List<Boton> a) {
        if (!j.has(cual)) return;
        for (JsonElement e : j.getAsJsonArray(cual)) {
            JsonObject k = e.getAsJsonObject();
            String b = GsonHelper.getAsString(k, "boton"), nombre = b;
            boolean mantiene = nombre.endsWith("+"), agachado = nombre.startsWith("agachado ");
            if (mantiene) nombre = nombre.substring(0, nombre.length() - 1);
            if (agachado) nombre = nombre.substring(9);
            String cuando = GsonHelper.getAsString(k, "cuando", "");
            a.add(new Boton(numero + "." + b.replace(' ', '_') + (cuando.isEmpty() ? "" : "." + cuando), nombre, mantiene, agachado, GsonHelper.getAsString(k, "hace"), cuando, GsonHelper.getAsBoolean(k, "hoja", true), GsonHelper.getAsBoolean(k, "pista", true)));
        }
    }
}
