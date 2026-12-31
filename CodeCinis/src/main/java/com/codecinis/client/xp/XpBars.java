package com.codecinis.client.xp;

import com.codecinis.CodeCinis;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

/**
 * Los dibujos de la barra de experiencia: uno por clase, y el de quien no tiene. La lista viene de
 * {@code assets/codecinis/experiencia.json}. De cada uno se leen su texto y su imagen recién cuando se usa, y solo quedan
 * el de ahora y el anterior: en la memoria nunca están los veintiséis.
 */
public final class XpBars implements ResourceManagerReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String NONE = "sin_clase";
    /** Cuántos quedan cargados a la vez: el de ahora y el anterior, mientras uno reemplaza al otro. */
    private static final int KEPT = 2;
    /** Cuántas muestras del dibujo lleno trae cada imagen, y a qué ritmo pasan mientras la barra se mueve. */
    public static int samples = 12;
    public static int perSecond = 8;

    /** Una barra: su imagen y lo que dice su texto. */
    public record Bar(String id, ResourceLocation texture, XpDrawing drawing) {
    }

    /** Por clase, el nombre de su imagen y el de su texto. */
    private static final Map<String, String[]> LISTED = new HashMap<>();
    private static final Map<String, Bar> READ = new HashMap<>();
    private static final ArrayDeque<String> LOADED = new ArrayDeque<>();
    private static final Set<String> BROKEN = new HashSet<>();

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        forget();
        LISTED.clear();
        BROKEN.clear();
        try (Reader reader = manager.openAsReader(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "experiencia.json"))) {
            read(GsonHelper.parse(reader));
        } catch (IOException | RuntimeException e) {
            // Sin lista no hay barra propia: se sigue viendo la de Minecraft.
            LOGGER.error("Code Cinis: no se pudo leer la lista de barras de experiencia", e);
        }
    }

    private static void read(JsonObject json) {
        samples = Math.max(1, GsonHelper.getAsInt(json, "muestras", 12));
        perSecond = GsonHelper.getAsInt(json, "muestras_por_segundo", 8);
        if (json.has(NONE)) {
            list(NONE, json.getAsJsonObject(NONE));
        }
        if (json.has("clases")) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("clases").entrySet()) {
                list(entry.getKey(), entry.getValue().getAsJsonObject());
            }
        }
    }

    private static void list(String id, JsonObject json) {
        // «clase_anterior», «deidad» y «mala_senda» tienen su lugar en el archivo, vacío: el mod todavía no guarda esos datos.
        LISTED.put(id, new String[] {GsonHelper.getAsString(json, "dibujo", id), GsonHelper.getAsString(json, "datos", id)});
    }

    /**
     * La barra de un libro o de una clase, por su nombre interno; la de quien no tiene clase si no hay otra. Nula si no hay
     * ninguna o si su texto está mal escrito: entonces se ve la barra de Minecraft.
     */
    @Nullable
    public static Bar of(@Nullable String id) {
        String key = id != null && LISTED.containsKey(id) ? id : NONE;
        if (key.equals(LOADED.peekLast())) {
            return READ.get(key);
        }
        String[] files = LISTED.get(key);
        if (files == null || BROKEN.contains(key)) {
            return null;
        }
        Bar bar = READ.get(key);
        if (bar == null) {
            ResourceLocation text = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "experiencia/" + files[1] + ".txt");
            try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(text)) {
                StringBuilder all = new StringBuilder();
                char[] part = new char[512];
                for (int n = reader.read(part); n > 0; n = reader.read(part)) {
                    all.append(part, 0, n);
                }
                bar = new Bar(key, ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/gui/experiencia/" + files[0] + ".png"),
                        XpDrawing.read(all.toString()));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Code Cinis: no se pudo leer la barra de experiencia {}", text, e);
                BROKEN.add(key);
                return null;
            }
            READ.put(key, bar);
        }
        LOADED.remove(key);
        LOADED.addLast(key);
        while (LOADED.size() > KEPT) {
            Bar old = READ.remove(LOADED.removeFirst());
            if (old != null) {
                Minecraft.getInstance().getTextureManager().release(old.texture());
            }
        }
        return bar;
    }

    /** Cuántos dibujos hay cargados ahora: las pruebas comprueban que no se cargan todos. */
    public static int loaded() {
        return LOADED.size();
    }

    /** Cuántas clases trae la lista. */
    public static int listed() {
        return LISTED.size();
    }

    public static void forget() {
        for (Bar old : READ.values()) {
            Minecraft.getInstance().getTextureManager().release(old.texture());
        }
        READ.clear();
        LOADED.clear();
    }
}
