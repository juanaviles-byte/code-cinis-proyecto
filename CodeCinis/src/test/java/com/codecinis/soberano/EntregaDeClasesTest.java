package com.codecinis.soberano;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * La versión final se arma sin el Muestrario. En la 15.0 esa condición quedó puesta en la función por la que pasan todas las
 * clases, y un JAR de armar.sh no entregaba ninguna de esas. Aquí se cuida que solo cierre la puerta de pruebas.
 */
class EntregaDeClasesTest {
    private static final Path CODIGO = Path.of("src/main/java/com/codecinis");

    @Test
    void elMuestrarioSoloCierraLaPuertaDePruebas() throws Exception {
        List<String> usos = Files.readAllLines(CODIGO.resolve("soberano/ClaseDePrueba.java")).stream()
                .filter(l -> l.contains("CON_MUESTRARIO") && !l.contains("static final boolean")).map(String::trim).toList();
        assertEquals(List.of("return CON_MUESTRARIO && cambia(jugador, numero);"), usos,
                "Las clases de verdad no pueden depender de que el Muestrario venga en el JAR");
    }

    @Test
    void loQuePideLaRedPasaPorLaPuertaDePruebas() throws Exception {
        String red = Files.readString(CODIGO.resolve("net/BookNetwork.java"));
        assertTrue(red.contains("case TRY_CLASS -> com.codecinis.soberano.ClaseDePrueba.prueba("),
                "Sin el Muestrario, nadie puede pedirse una clase por la red");
    }
}
