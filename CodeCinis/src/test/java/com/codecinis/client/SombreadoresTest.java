package com.codecinis.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Los textos de los sombreadores van a la tarjeta por GlStateManager. LWJGL a secas no les pone el cero final, y el controlador de AMD lee
 * de largo y cierra el juego (MC-223021).
 */
class SombreadoresTest {
    private static final Pattern A_SECAS = Pattern.compile("(?<!GlStateManager\\.)\\bn?glShaderSource\\s*\\(");

    @Test void ningunSombreadorVaSinSuCeroFinal() throws IOException {
        List<String> malos = new ArrayList<>(); Path raiz = Path.of("src/main/java");
        try (Stream<Path> s = Files.walk(raiz)) { for (Path p : s.filter(q -> q.toString().endsWith(".java")).toList()) if (A_SECAS.matcher(Files.readString(p)).find()) malos.add(raiz.relativize(p).toString().replace('\\', '/')); }
        Collections.sort(malos); assertEquals(List.of(), malos, "Usar GlStateManager.glShaderSource(id, List.of(texto))");
    }
}
