package com.codecinis;

import com.codecinis.core.data.DefinitionLoader;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/** Lee los JSON que van dentro del mod, sin abrir el juego. */
public final class ShippedJson {
    private static final Path DATA = Path.of("src/main/resources/data/codecinis");

    private ShippedJson() {
    }

    public static Map<ResourceLocation, JsonElement> files(String folder) {
        Path root = DATA.resolve(folder);
        try (Stream<Path> paths = Files.walk(root)) {
            Map<ResourceLocation, JsonElement> result = new TreeMap<>();
            for (Path path : paths.filter(p -> p.toString().endsWith(".json")).toList()) {
                String name = root.relativize(path).toString().replace('\\', '/').replace(".json", "");
                try (Reader reader = Files.newBufferedReader(path)) {
                    result.put(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, name),
                            JsonParser.parseReader(reader));
                }
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static <T> List<T> read(DefinitionLoader<T> loader) {
        return files(loader.folder()).entrySet().stream().map(entry -> {
            DataResult<T> result = loader.parse(entry.getKey(), entry.getValue());
            return result.getOrThrow(false, error -> {
                throw new AssertionError(loader.folder() + "/" + entry.getKey() + ": " + error);
            });
        }).toList();
    }
}
