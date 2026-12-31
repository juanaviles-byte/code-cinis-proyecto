package com.codecinis.core;

import com.codecinis.CodeCinis;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

/**
 * Lo que no se muestra antes de tiempo. Hay una sola lista, {@code data/codecinis/secretos.json}: lo que esté ahí no
 * aparece en JEI ni en Jade hasta que el jugador lo descubre. El servidor decide qué sigue oculto para cada jugador y se
 * lo dice a su juego; el juego de cada uno solo obedece.
 */
public final class Secrets implements ResourceManagerReloadListener {
    public static final Secrets LISTENER = new Secrets();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "secretos.json");

    public enum Kind {
        OBJETO, BLOQUE, CRIATURA
    }

    /** Una cosa secreta: se revela al tener esa página o al ser de esa clase. Sin ninguna de las dos, sigue oculta. */
    public record Entry(Kind kind, ResourceLocation id, @Nullable ResourceLocation page, int archetype) {
    }

    private static List<Entry> entries = List.of();

    private Secrets() {
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        try (Reader reader = manager.openAsReader(FILE)) {
            entries = read(GsonHelper.parse(reader));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Code Cinis: no se pudo leer la lista de secretos", e);
            entries = List.of();
        }
    }

    /**
     * Lee la lista. Una entrada mal escrita se salta con un aviso, para que no arrastre a las demás; pero esa cosa queda a
     * la vista. Por eso la lista del juego no puede traer ninguna: {@link #badEntries} las cuenta y una prueba falla si hay.
     */
    public static List<Entry> read(JsonObject json) {
        List<Entry> out = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "secretos")) {
            try {
                out.add(entry(element));
            } catch (RuntimeException e) {
                LOGGER.error("Code Cinis: entrada de secretos mal escrita, se salta: {}", element, e);
            }
        }
        return List.copyOf(out);
    }

    /** Las entradas de la lista que no se pueden leer, tal como están escritas. Vacía si todas están bien. */
    public static List<String> badEntries(JsonObject json) {
        List<String> bad = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "secretos")) {
            try {
                entry(element);
            } catch (RuntimeException e) {
                bad.add(element.toString());
            }
        }
        return bad;
    }

    private static Entry entry(JsonElement element) {
        JsonObject one = element.getAsJsonObject();
        Kind kind = Kind.valueOf(GsonHelper.getAsString(one, "que").toUpperCase(Locale.ROOT));
        ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(one, "id"));
        JsonObject until = one.has("hasta") ? one.getAsJsonObject("hasta") : new JsonObject();
        return new Entry(kind, id, until.has("pagina") ? ResourceLocation.parse(GsonHelper.getAsString(until, "pagina")) : null,
                GsonHelper.getAsInt(until, "clase", -1));
    }

    public static List<Entry> all() {
        return entries;
    }

    /** Lo que sigue oculto para alguien que tiene esas páginas y es de esa clase. */
    public static List<Entry> hiddenFor(List<Entry> from, Predicate<ResourceLocation> hasPage, int archetype) {
        return from.stream().filter(entry -> !(entry.page() != null && hasPage.test(entry.page()))
                && !(entry.archetype() >= 0 && entry.archetype() == archetype)).toList();
    }
}
