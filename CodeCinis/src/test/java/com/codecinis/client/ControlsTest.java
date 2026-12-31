package com.codecinis.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ControlsTest {
    /** La rueda junta los puntos seguidos del mismo color de un renglón: cubren lo mismo, con menos rectángulos. */
    @Test
    void laRuedaJuntaLosPuntosSeguidosSinCambiarElDibujo() {
        int a = 0xFF102030;
        int b = 0xFF405060;
        int[] dots = {
                a, a, a, 0,
                0, b, a, a,
                a, a, a, a,
                0, 0, 0, b};
        assertEquals(3, DotRuns.length(dots, 0, 4));
        assertEquals(1, DotRuns.length(dots, 5, 4));
        assertEquals(2, DotRuns.length(dots, 6, 4), "No sigue en el renglón de abajo aunque el color sea el mismo");
        assertEquals(4, DotRuns.length(dots, 8, 4));
        assertEquals(1, DotRuns.length(dots, 15, 4), "El último punto no se sale del dibujo");
        // Pintado por tramos queda igual que pintado punto por punto.
        int[] painted = new int[dots.length];
        int rectangles = 0;
        for (int i = 0; i < dots.length; i++) {
            if (dots[i] != 0) {
                int run = DotRuns.length(dots, i, 4);
                for (int k = 0; k < run; k++) {
                    painted[i + k] = dots[i];
                }
                rectangles++;
                i += run - 1;
            }
        }
        assertTrue(java.util.Arrays.equals(dots, painted));
        assertEquals(5, rectangles, "Once puntos en cinco rectángulos");
    }

    @Test
    void mantenerExigeSegundoYMedioYSoltarCancela() {
        HoldAction hold = new HoldAction();
        assertFalse(hold.tick(), "Sin apretar no pasa nada");
        hold.press();
        for (int tick = 1; tick < HoldAction.TICKS; tick++) {
            assertFalse(hold.tick());
        }
        hold.release();
        assertFalse(hold.tick());
        assertEquals(0, hold.progress());

        hold.press();
        int completed = 0;
        for (int tick = 0; tick < HoldAction.TICKS * 4; tick++) {
            hold.press(); // el teclado repite la tecla mientras se mantiene
            completed += hold.tick() ? 1 : 0;
        }
        assertEquals(1, completed, "Seguir apretando no lo repite: arrancar no debe pasar a restaurar");
    }

    /** El mismo archivo está en Arcane Controller. */
    @Test
    void elLibroEntiendeElAcuerdoConArcaneController() throws IOException {
        Map<String, List<String>> contract;
        try (var in = ControlsTest.class.getResourceAsStream("/contrato-puente.txt")) {
            contract = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#")).map(line -> List.of(line.trim().split(" ")))
                    .collect(Collectors.toMap(words -> words.get(0), words -> words.subList(1, words.size())));
        }
        assertEquals(List.of(String.valueOf(ArcaneBridge.PROTOCOL)), contract.get("protocolo"));
        assertEquals(new HashSet<>(contract.get("saludo")), ArcaneBridge.greeting().keySet());
        Set<String> used = new HashSet<>();
        for (String screen : List.of("BookScreen", "BookmarkWheel")) {
            var roles = Pattern.compile("case ((?:\"\\w+\"(?:, )?)+) ->").matcher(
                    Files.readString(Path.of("src/main/java/com/codecinis/client/" + screen + ".java")));
            while (roles.find()) {
                for (String role : roles.group(1).split(", ")) {
                    used.add(role.replace("\"", ""));
                }
            }
        }
        assertTrue(contract.get("papeles").containsAll(used), "Papeles que Arcane Controller no conoce: " + used);
        assertTrue(used.containsAll(List.of("abrir", "volver", "aceptar", "principal", "cinta_anterior", "cinta_siguiente")));
    }
}
