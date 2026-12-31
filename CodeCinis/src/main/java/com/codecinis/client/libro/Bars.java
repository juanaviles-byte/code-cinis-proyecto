package com.codecinis.client.libro;

import com.codecinis.CodeCinis;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/**
 * Los dibujos de la Brasa: uno por clase, y el de quien no tiene. Es el mismo dibujo en la barra de la pantalla y en el
 * lomo del libro. La lista viene de {@code assets/codecinis/barras.json}; cada dibujo se carga recién cuando se usa, y solo
 * se guardan los últimos: así en la memoria está el de la clase que se lleva y no los veintiséis.
 */
public final class Bars {
    /** Medidas de un cuadro, y cuántos trae cada dibujo. */
    public static final int WIDTH = 96;
    public static final int HEIGHT = 22;
    public static final int SHEET_WIDTH = WIDTH * 2;
    public static int frames = 24;
    public static int perSecond = 9;
    /** Lo que va encima de cualquier barra: la ceniza de la Deuda, la línea clara, la punta caliente y los granos. */
    public static final ResourceLocation OVER = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/barra/_encima.png");
    public static final String NONE = "sin_clase";
    /**
     * Cuántos dibujos quedan cargados a la vez. En el juego bastan dos (el de ahora y el anterior, mientras uno se transforma
     * en el otro) y el del libro de otro jugador; el margen es para el muestrario, que puede mostrar otro más. Con menos, cuatro
     * a la vista se soltaban y se volvían a cargar en cada cuadro.
     */
    private static final int KEPT = 4;

    /**
     * Una barra. {@code stack} dice cómo va en el lomo: verdadero si se corta en tramos que siguen derechos, porque tiene
     * arriba y abajo (llamas, velas, gotas); falso si basta con ponerla de pie. {@code grain} es el color de sus granos al
     * aparecer o transformarse, y {@code bad} el color con que se tiñe en la mala senda. Rango, adorno y desgaste todavía no
     * tienen dibujo: su lugar está en el archivo, vacío.
     */
    public record Bar(String id, ResourceLocation texture, boolean stack, boolean hotTip, int grain, int bad) {
    }

    private static final Map<String, Bar> ALL = new HashMap<>();
    private static final ArrayDeque<String> LOADED = new ArrayDeque<>();

    private Bars() {
    }

    static void read(@Nullable JsonObject json) {
        ALL.clear();
        Costura.olvida();
        if (json == null) {
            return;
        }
        frames = GsonHelper.getAsInt(json, "cuadros", 24);
        perSecond = GsonHelper.getAsInt(json, "cuadros_por_segundo", 9);
        if (json.has(NONE)) {
            ALL.put(NONE, bar(NONE, json.getAsJsonObject(NONE)));
        }
        if (json.has("clases")) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("clases").entrySet()) {
                ALL.put(entry.getKey(), bar(entry.getKey(), entry.getValue().getAsJsonObject()));
            }
        }
    }

    private static Bar bar(String id, JsonObject json) {
        String pillar = json.has("pilares") && json.getAsJsonArray("pilares").size() > 0 ? json.getAsJsonArray("pilares").get(0).getAsString() : "";
        java.util.List<String> pillars = new java.util.ArrayList<>();
        if (json.has("pilares")) {
            json.getAsJsonArray("pilares").forEach(one -> pillars.add(one.getAsString()));
        }
        Costura.pilares(id, pillars);
        JsonObject palette = Library.EMBERS.get(com.codecinis.core.Pillar.key(pillar));
        return new Bar(id, ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/barra/" + GsonHelper.getAsString(json, "dibujo", id) + ".png"),
                GsonHelper.getAsString(json, "lomo", "girar").equals("apilar"), json.has("punta"), color(palette, "viva", 0xFFFF8A1E),
                color(palette, "mala", 0xFF6A6460));
    }

    private static int color(@Nullable JsonObject palette, String key, int otherwise) {
        if (palette == null || !palette.has(key)) {
            return otherwise;
        }
        JsonElement value = palette.get(key);
        String text = value.isJsonArray() ? value.getAsJsonArray().get(0).getAsString() : value.getAsString();
        return 0xFF000000 | Integer.parseInt(text.substring(1), 16);
    }

    /** La barra de un libro o de una clase, por su nombre interno; la de quien no tiene clase si no hay otra. Nula si no hay ninguna. */
    @Nullable
    public static Bar of(@Nullable String id) {
        Bar bar = id == null ? null : ALL.get(id);
        return bar != null ? bar : ALL.get(NONE);
    }

    /** La barra pura de un pilar, para comparar formas en el muestrario: la primera clase que solo tiene ese pilar. */
    public static boolean has(String id) {
        return ALL.containsKey(id);
    }

    /** Avisa que ese dibujo está en uso. Los que hace rato no se usan se sueltan de la memoria. */
    public static void touch(Bar bar) {
        if (bar.id().equals(LOADED.peekLast())) {
            return;
        }
        LOADED.remove(bar.id());
        LOADED.addLast(bar.id());
        while (LOADED.size() > KEPT) {
            Bar old = ALL.get(LOADED.removeFirst());
            if (old != null) {
                Minecraft.getInstance().getTextureManager().release(old.texture());
            }
        }
    }

    /** Cuántos dibujos de barra hay cargados ahora: las pruebas comprueban que no se cargan todos. */
    public static int loaded() {
        return LOADED.size();
    }

    static void forget() {
        for (String id : LOADED) {
            Bar old = ALL.get(id);
            if (old != null) {
                Minecraft.getInstance().getTextureManager().release(old.texture());
            }
        }
        LOADED.clear();
    }

    /** El cuadro de ahora: avanza unos nueve por segundo. */
    public static int frame(float seconds) {
        return Math.floorMod((int) (seconds * perSecond), Math.max(1, frames));
    }
}
