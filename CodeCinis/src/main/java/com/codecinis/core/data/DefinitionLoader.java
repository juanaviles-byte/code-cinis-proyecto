package com.codecinis.core.data;

import com.codecinis.CodeCinis;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Una carpeta de JSON ya leída. Un archivo con errores se anota y se omite: nunca impide abrir el mundo. */
public final class DefinitionLoader<T> {
    private final String folder;
    private final Codec<T> codec;
    @Nullable
    private final Function<T, ResourceLocation> idOf;
    private final Map<ResourceLocation, T> loaded = new TreeMap<>();
    /** Sube cada vez que cambia lo leído: quien guarde algo calculado con estos datos sabe cuándo rehacerlo. */
    private int generation;

    /** @param idOf de dónde sale el {@code id} que debe coincidir con el nombre del archivo; nulo si no lleva */
    DefinitionLoader(String folder, Codec<T> codec, @Nullable Function<T, ResourceLocation> idOf) {
        this.folder = folder;
        this.codec = codec;
        this.idOf = idOf;
    }

    /** Traduce un JSON y comprueba que su {@code id} coincida con el nombre del archivo. */
    public DataResult<T> parse(ResourceLocation file, JsonElement json) {
        return codec.parse(JsonOps.INSTANCE, json).flatMap(def -> idOf == null || idOf.apply(def).equals(file)
                ? DataResult.success(def)
                : DataResult.error(() -> "el id " + idOf.apply(def) + " no coincide con el nombre del archivo"));
    }

    /** Reemplaza lo leído. Solo cuentan los archivos de Code Cinis, aunque otro mod use la misma carpeta. */
    void read(Map<ResourceLocation, JsonElement> files, Report report) {
        generation++;
        loaded.clear();
        new TreeMap<>(files).forEach((file, json) -> {
            if (!file.getNamespace().equals(CodeCinis.ID)) {
                return;
            }
            DataResult<T> result = parse(file, json);
            result.error().ifPresent(error -> report.error(name(file) + ": archivo rechazado. " + error.message()));
            result.result().ifPresent(def -> {
                loaded.put(file, def);
                unknownFields(json, def).forEach(field ->
                        report.warn(name(file) + ": campo desconocido «" + field + "». Se ignora; revisa si está mal escrito."));
            });
        });
    }

    /** Lo que está en el archivo y el mod no entiende: se halla comparando lo leído con lo que el mod escribiría. */
    private List<String> unknownFields(JsonElement json, T def) {
        List<String> found = new ArrayList<>();
        codec.encodeStart(JsonOps.INSTANCE, def).result().ifPresent(written -> compare(json, written, "", found));
        return found;
    }

    private static void compare(JsonElement read, JsonElement written, String path, List<String> found) {
        if (read.isJsonObject() && written.isJsonObject()) {
            read.getAsJsonObject().entrySet().forEach(entry -> {
                String here = path.isEmpty() ? entry.getKey() : path + "." + entry.getKey();
                JsonElement match = written.getAsJsonObject().get(entry.getKey());
                if (match == null) {
                    found.add(here);
                } else {
                    compare(entry.getValue(), match, here, found);
                }
            });
        } else if (read.isJsonArray() && written.isJsonArray()) {
            int size = Math.min(read.getAsJsonArray().size(), written.getAsJsonArray().size());
            for (int i = 0; i < size; i++) {
                compare(read.getAsJsonArray().get(i), written.getAsJsonArray().get(i), path + "[" + i + "]", found);
            }
        }
    }

    /** Reemplaza lo leído por lo que mandó el anfitrión, que ya lo revisó. */
    void recibe(Collection<T> defs) {
        generation++;
        loaded.clear();
        defs.forEach(def -> loaded.put(idOf.apply(def), def));
    }

    void reject(ResourceLocation id) {
        generation++;
        loaded.remove(id);
    }

    public int generation() {
        return generation;
    }

    /** Cómo se nombra un archivo en los mensajes: carpeta y nombre, como en el disco. */
    String name(ResourceLocation id) {
        return folder + "/" + id.getPath() + ".json";
    }

    public String folder() {
        return folder;
    }

    @Nullable
    public T get(ResourceLocation id) {
        return loaded.get(id);
    }

    public Set<ResourceLocation> ids() {
        return Collections.unmodifiableSet(loaded.keySet());
    }

    public Collection<T> all() {
        return Collections.unmodifiableCollection(loaded.values());
    }
}
