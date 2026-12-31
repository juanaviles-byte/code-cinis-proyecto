package com.codecinis;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Forge nombra cada aviso por carpeta, nombre corto de la clase, método y evento. Dos avisos con esos cuatro iguales (por
 * ejemplo, dos clases internas «Registration» en la misma carpeta) se pisan dentro del JAR y uno deja de llamarse, sin
 * ningún error. Pasó el 26-12-2026: los libros no se cargaban. Esta prueba lee el código y no deja que se repita.
 */
class HandlerNamesTest {
    private static final Pattern TYPE = Pattern.compile("^(\\s*)(?:(?:public|private|protected|static|final|abstract)\\s+)*(?:class|interface|enum|record)\\s+(\\w+)");
    private static final Pattern METHOD = Pattern.compile("\\bvoid\\s+(\\w+)\\(([\\w.$]+)(?:<[^>]*>)?\\s+\\w+\\)");
    private static final Pattern PACKAGE = Pattern.compile("^package\\s+([\\w.]+);");

    @Test
    void ningunAvisoDeForgeSeLlamaIgualQueOtro() throws IOException {
        Map<String, List<String>> seen = new HashMap<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("src/main/java"))) {
            files = walk.filter(path -> path.toString().endsWith(".java")).toList();
        }
        for (Path file : files) {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            String pkg = "";
            Deque<Object[]> open = new ArrayDeque<>();
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                Matcher named = PACKAGE.matcher(line);
                if (named.find()) {
                    pkg = named.group(1);
                }
                Matcher type = TYPE.matcher(line);
                if (type.find()) {
                    int indent = type.group(1).length();
                    while (!open.isEmpty() && (int) open.peek()[0] >= indent) {
                        open.pop();
                    }
                    open.push(new Object[] {indent, type.group(2)});
                }
                if (!line.contains("@SubscribeEvent")) {
                    continue;
                }
                for (int j = i + 1; j < Math.min(i + 4, lines.size()); j++) {
                    Matcher method = METHOD.matcher(lines.get(j));
                    if (method.find()) {
                        int indent = lines.get(j).length() - lines.get(j).stripLeading().length();
                        String owner = "?";
                        for (Object[] one : open) {
                            if ((int) one[0] < indent) {
                                owner = (String) one[1];
                                break;
                            }
                        }
                        String event = method.group(2).substring(method.group(2).lastIndexOf('.') + 1);
                        seen.computeIfAbsent(pkg + " " + owner + " " + method.group(1) + " " + event, key -> new ArrayList<>())
                                .add(file + ":" + (j + 1));
                        break;
                    }
                }
            }
        }
        assertTrue(seen.size() > 40, "No encontré los avisos de Forge: " + seen.size());
        List<String> clashes = seen.entrySet().stream().filter(entry -> entry.getValue().size() > 1)
                .map(entry -> entry.getKey() + " -> " + entry.getValue()).toList();
        assertTrue(clashes.isEmpty(), "Avisos de Forge con el mismo nombre: " + clashes);
    }
}
