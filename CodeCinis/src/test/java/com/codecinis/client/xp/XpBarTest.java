package com.codecinis.client.xp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import nexo.materia.Materiales;
import org.junit.jupiter.api.Test;

/** La barra de experiencia, sin abrir el juego: sus cuentas, sus granos, sus textos y sus veintiséis dibujos. */
class XpBarTest {
    private static final Path DELIVERED = Path.of("docs/experiencia");
    private static final Path ASSETS = Path.of("src/main/resources/assets/codecinis");
    private static final Path SOURCES = Path.of("src/main/java");
    private static final String DUST = "material experiencia polvo color=55555b,7e7e86,a9a9b1,d4d4da";

    /** Los textos que entregó la persona, por nombre interno (sin el número). */
    private static Map<String, String> delivered() throws IOException {
        Map<String, String> texts = new TreeMap<>();
        try (Stream<Path> files = Files.list(DELIVERED)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".txt")).toList()) {
                String name = file.getFileName().toString();
                texts.put(name.substring(name.indexOf('_') + 1, name.length() - 4), Files.readString(file));
            }
        }
        return texts;
    }

    private static Set<String> names(Path folder, String ending) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(ending)).map(n -> n.substring(0, n.length() - ending.length()))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static String unix(String text) {
        return text.replace("\r", "");
    }

    @Test
    void seDestapaSegunLaExperienciaQueHay() {
        assertEquals(0, XpMath.columns(0));
        assertEquals(0, XpMath.columns(-1));
        assertEquals(0, XpMath.columns(Float.NaN));
        assertEquals(90, XpMath.columns(0.5F));
        assertEquals(179, XpMath.columns(0.99F), "Casi llena no es llena");
        assertEquals(XpMath.COLUMNS, XpMath.columns(1));
        assertEquals(XpMath.COLUMNS, XpMath.columns(7));
        int before = 0;
        for (int i = 0; i <= 1000; i++) {
            int now = XpMath.columns(i / 1000F);
            assertTrue(now >= before && now - before <= 1, "Crece de a una columna, sin saltos ni vueltas atrás");
            before = now;
        }
    }

    @Test
    void sobreSesentaCadaGranoValePorVarios() {
        assertEquals(1, XpMath.grainValue(1));
        assertEquals(1, XpMath.grainValue(XpMath.MAX_GRAINS));
        assertEquals(2, XpMath.grainValue(XpMath.MAX_GRAINS + 1));
        assertEquals(18, XpMath.grainValue(XpMath.COLUMNS * XpMath.ROWS));
        for (int cells = 1; cells <= XpMath.COLUMNS * XpMath.ROWS; cells++) {
            assertTrue(XpMath.grainValue(cells) * XpMath.MAX_GRAINS >= cells, "Con sesenta granos alcanza para " + cells + " celdas");
        }
    }

    @Test
    void laPrimeraVezMuestraLaVerdadSinMoverse() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(5, 0.2F);
        assertTrue(state.resting());
        assertEquals(XpMath.columns(0.2F), state.shown());
        assertEquals(0, state.grains().alive());
    }

    @Test
    void alosTresSegundosQuedaQuietaYYaNoTrabaja() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(5, 0.2F);
        state.tick(5, 0.6F);
        assertFalse(state.resting(), "Al ganar experiencia se mueve");
        for (int tick = 1; tick < XpMath.REST_TICKS; tick++) {
            for (int step = 0; step < 3; step++) {
                state.step();
            }
            state.tick(5, 0.6F);
            assertFalse(state.resting(), "Sigue moviéndose en el tick " + tick);
            assertTrue(state.grains().alive() <= XpMath.MAX_GRAINS);
        }
        state.tick(5, 0.6F);
        assertTrue(state.resting(), "A los tres segundos está quieta");
        assertEquals(XpMath.columns(0.6F), state.shown(), "Quieta dice la verdad");
        assertFalse(state.grains().moving());
        assertEquals(0, state.grains().alive());

        int steps = state.grains().steps();
        int age = state.age();
        for (int tick = 0; tick < 200; tick++) {
            state.step();
            state.tick(5, 0.6F);
        }
        assertEquals(steps, state.grains().steps(), "Quieta no da ni un paso");
        assertEquals(age, state.age(), "Quieta, su dibujo tampoco avanza");
        assertTrue(state.resting());
    }

    @Test
    void aunSinDibujarseTerminaEnLaVerdad() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(2, 0.9F);
        state.tick(2, 0.1F);
        for (int tick = 0; tick < XpMath.REST_TICKS; tick++) {
            state.tick(2, 0.1F);
        }
        assertTrue(state.resting());
        assertEquals(XpMath.columns(0.1F), state.shown(), "Nadie dio los pasos de los granos, y aun así dice la verdad");
    }

    @Test
    void alSubirDeNivelHaceSuGestoYParteDeNuevo() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(3, 0.9F);
        state.tick(4, 0.25F);
        for (int tick = 1; tick < XpMath.GESTURE_TICKS; tick++) {
            assertEquals(tick, state.gesture());
            assertEquals(XpMath.COLUMNS, state.shown(), "El gesto se hace con la barra llena");
            assertFalse(state.resting());
            state.step();
            state.tick(4, 0.25F);
        }
        assertEquals(-1, state.gesture(), "El gesto dura un segundo y medio");
        assertEquals(0, state.shown(), "Después parte de nuevo");
        for (int tick = 0; tick < XpMath.REST_TICKS; tick++) {
            for (int step = 0; step < 3; step++) {
                state.step();
            }
            state.tick(4, 0.25F);
        }
        assertTrue(state.resting());
        assertEquals(XpMath.columns(0.25F), state.shown());
    }

    @Test
    void alPerderNivelNoHayGestoYTerminaEnLaVerdad() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(30, 0.5F);
        state.tick(27, 0.2F);
        assertEquals(-1, state.gesture());
        for (int tick = 0; tick < XpMath.REST_TICKS; tick++) {
            state.step();
            state.tick(27, 0.2F);
        }
        assertEquals(XpMath.columns(0.2F), state.shown());
    }

    @Test
    void alPagarNivelesSinCambiarElAvanceSeVanUnosGranos() {
        XpState state = new XpState();
        state.material(DUST);
        state.tick(30, 0.5F);
        state.tick(27, 0.5F);
        assertEquals(-1, state.gesture());
        assertTrue(state.grains().alive() > 0 && state.grains().alive() <= XpMath.ROWS, "Unos pocos granos se sueltan");
        for (int tick = 0; tick < XpMath.REST_TICKS; tick++) {
            for (int step = 0; step < 3; step++) {
                state.step();
                assertEquals(XpMath.columns(0.5F), state.shown(), "Lo destapado no cambia");
                assertEquals(state.grains().counted(), state.grains().alive());
            }
            state.tick(27, 0.5F);
        }
        assertTrue(state.resting());
        assertEquals(0, state.grains().alive(), "Y se fueron por la derecha");
        assertEquals(XpMath.columns(0.5F), state.shown());
    }

    /** Lleva los granos hasta que terminan y comprueba el tope en cada paso. */
    private static void run(String id, XpGrains grains, int goal) {
        grains.aim(goal);
        int from = grains.steps();
        while (grains.moving()) {
            grains.step();
            assertTrue(grains.alive() <= XpMath.MAX_GRAINS, id + ": más de sesenta granos a la vez");
            assertEquals(grains.counted(), grains.alive(), id + ": la cuenta de granos no calza con la materia");
            assertTrue(grains.steps() - from <= 3 * grains.stepsPerSecond(), id + ": tarda más de tres segundos en llegar a " + goal);
        }
        assertEquals(goal, grains.front(), id);
        assertEquals(0, grains.alive(), id);
    }

    @Test
    void nuncaHayMasDeSesentaGranosALaVezConNingunaMateria() throws IOException {
        for (Map.Entry<String, String> entry : delivered().entrySet()) {
            XpGrains grains = new XpGrains(XpDrawing.read(entry.getValue()).material(), 0);
            run(entry.getKey(), grains, XpMath.COLUMNS);
            run(entry.getKey(), grains, 0);
            run(entry.getKey(), grains, 7);
            run(entry.getKey(), grains, 8);
            run(entry.getKey(), grains, 95);
            run(entry.getKey(), grains, 60);
            assertTrue(grains.most() <= XpMath.MAX_GRAINS, entry.getKey());
            assertTrue(grains.most() > 0, entry.getKey() + ": no cayó ningún grano");
            // Cambia de idea en el aire: gana, gana más y pierde antes de que lleguen.
            grains.aim(100);
            for (int step = 0; step < 12; step++) {
                grains.step();
            }
            grains.aim(170);
            for (int step = 0; step < 12; step++) {
                grains.step();
                assertTrue(grains.alive() <= XpMath.MAX_GRAINS);
            }
            run(entry.getKey(), grains, 20);
        }
    }

    @Test
    void losGranosSePintanSoloSiAlgoCambio() {
        XpGrains grains = new XpGrains(DUST, 10);
        int[] pixels = new int[XpMath.COLUMNS * XpMath.ROWS];
        grains.paint(pixels);
        assertFalse(grains.paint(pixels), "Sin cambios no se vuelve a pintar");
        grains.aim(30);
        for (int step = 0; step < 6; step++) {
            grains.step();
        }
        assertTrue(grains.paint(pixels));
        int painted = 0;
        for (int pixel : pixels) {
            painted += pixel != 0 ? 1 : 0;
        }
        assertEquals(grains.alive(), painted, "Solo se pintan los granos: lo que ya llegó es el dibujo");
    }

    @Test
    void losTextosDeLosDibujosSeLeen() throws IOException {
        Map<String, String> texts = delivered();
        Set<XpDrawing.Gesture> gestures = new TreeSet<>();
        for (Map.Entry<String, String> entry : texts.entrySet()) {
            XpDrawing drawing = XpDrawing.read(entry.getValue());
            assertEquals(entry.getKey(), drawing.id(), "Cada texto dice el nombre de su archivo");
            assertTrue(new Materiales(drawing.material()).hay(XpDrawing.MATERIAL), entry.getKey() + ": la materia de Nexo no entiende su renglón");
            assertTrue(drawing.colors().length >= 2, entry.getKey());
            assertTrue(drawing.number() > 0 && drawing.number() <= 0xFFFFFF, entry.getKey());
            assertTrue(XpMath.contrast(drawing.number(), 0) >= 4.5, entry.getKey() + ": el número no se lee sobre su borde negro");
            gestures.add(drawing.gesture());
        }
        assertEquals(Set.of(XpDrawing.Gesture.values()), gestures, "Los seis gestos se usan");
        XpDrawing none = XpDrawing.read(texts.get(XpBars.NONE));
        assertEquals("polvo", none.family());
        assertArrayEquals(new int[] {0x55555B, 0x7E7E86, 0xA9A9B1, 0xD4D4DA}, none.colors());
        assertEquals(XpDrawing.Gesture.QUEMA, none.gesture());
        assertEquals(0xFDBA4D, none.number());
        assertTrue(none.dark(), "La ceniza oscura se pierde contra el fondo: su frente se aclara");
    }

    @Test
    void unTextoMalEscritoNoPasa() {
        String good = "# nota\nid prueba\n" + DUST + "\ngesto onda\nnumero ffffff\n";
        assertEquals("prueba", XpDrawing.read(good).id());
        assertEquals("prueba", XpDrawing.read(good.replace("\n", "\r\n")).id());
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good.replace("gesto onda", "gesto baila")));
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good.replace("numero ffffff", "numero blanco")));
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good.replace("material experiencia", "material arena")));
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good.replace("polvo", "fuego")));
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good.replace("gesto onda\n", "")));
        assertThrows(IllegalArgumentException.class, () -> XpDrawing.read(good + "rango 5\n"));
    }

    @Test
    void sonLasVeintiseisDeLaBrasaYNingunaMas() throws IOException {
        Set<String> delivered = delivered().keySet();
        assertEquals(26, delivered.size());
        assertEquals(delivered, names(DELIVERED, ".png").stream().map(n -> n.substring(n.indexOf('_') + 1)).collect(Collectors.toSet()));

        JsonObject list = JsonParser.parseString(Files.readString(ASSETS.resolve("experiencia.json"))).getAsJsonObject();
        Set<String> listed = new TreeSet<>(list.getAsJsonObject("clases").keySet());
        assertEquals(26, listed.size()); // las 25 visibles y la clase nueva que se prueba desde el Muestrario
        assertTrue(list.has(XpBars.NONE));
        listed.add(XpBars.NONE);
        // La clase nueva que se prueba desde el Muestrario llegó aparte de esa entrega: es la única de más.
        Set<String> apart = new TreeSet<>(listed);
        apart.removeAll(delivered);
        assertEquals(1, apart.size(), "Solo una clase llegó aparte: " + apart);
        Set<String> fromDelivery = new TreeSet<>(listed);
        fromDelivery.removeAll(apart);
        assertEquals(delivered, fromDelivery, "La lista trae las que se entregaron, y solo esas");

        JsonObject ember = JsonParser.parseString(Files.readString(ASSETS.resolve("barras.json"))).getAsJsonObject();
        Set<String> known = new TreeSet<>(ember.getAsJsonObject("clases").keySet());
        known.add(XpBars.NONE);
        assertEquals(known, listed, "Son las mismas clases de la barra de Brasa: ninguna fuera de las veintiséis");

        assertEquals(listed, names(ASSETS.resolve("textures/gui/experiencia"), ".png"), "Ni un dibujo de más en el mod");
        assertEquals(listed, names(ASSETS.resolve("experiencia"), ".txt"), "Ni un texto de más en el mod");
        try (Stream<Path> files = Files.list(ASSETS.resolve("textures/gui/experiencia"))) {
            assertEquals(27, files.count()); // veintiséis y la clase nueva
        }
        try (Stream<Path> files = Files.list(ASSETS.resolve("experiencia"))) {
            assertEquals(27, files.count());
        }
        // Lo que cambia con la historia de cada quien tiene su lugar, vacío: el mod todavía no guarda esos datos.
        for (String id : listed) {
            JsonObject entry = id.equals(XpBars.NONE) ? list.getAsJsonObject(id) : list.getAsJsonObject("clases").getAsJsonObject(id);
            for (String place : new String[] {"clase_anterior", "deidad", "mala_senda"}) {
                assertTrue(entry.has(place) && entry.get(place).isJsonNull(), id + ": " + place);
            }
            assertEquals(id, entry.get("dibujo").getAsString());
            assertEquals(id, entry.get("datos").getAsString());
        }
    }

    @Test
    void losDibujosDelModSonLosEntregadosSinCambios() throws IOException {
        try (Stream<Path> files = Files.list(DELIVERED)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".png") || f.toString().endsWith(".txt")).toList()) {
                String name = file.getFileName().toString();
                String inner = name.substring(name.indexOf('_') + 1);
                if (name.endsWith(".png")) {
                    byte[] image = Files.readAllBytes(file);
                    assertArrayEquals(image, Files.readAllBytes(ASSETS.resolve("textures/gui/experiencia").resolve(inner)), name);
                    ByteBuffer header = ByteBuffer.wrap(image, 16, 8);
                    assertEquals(194, header.getInt(), name + ": ancho");
                    assertEquals(87, header.getInt(), name + ": alto");
                } else {
                    assertEquals(unix(Files.readString(file)), unix(Files.readString(ASSETS.resolve("experiencia").resolve(inner))), name);
                }
            }
        }
    }

    /**
     * La materia es la de Nexo ({@code C:\dev\NexoArcano\comun\src\nexo\materia}, commit 9e59fe0), copiada sin cambiar una
     * línea. Si esta prueba falla, alguien la editó aquí: se cambia allá y se vuelve a copiar.
     */
    @Test
    void laMateriaEsLaDeNexoSinCambiarUnaLinea() throws IOException, NoSuchAlgorithmException {
        Map<String, String> copied = Map.of(
                "Cuerpo", "72263722f2aa3bbfe863f0b85e34c8e3bc1122e560ab1f107ea75c842d7d3938",
                "Materia", "adf69c6f0446747ada24bd8139272565430d880a18c057cad48204ef17aba7f9",
                "Materiales", "4c4f5a742408cb0cfc8e7c8a5fec7a1beacfc3feac1d28151cc1a9c6efebbe5c");
        try (Stream<Path> files = Files.list(SOURCES.resolve("nexo/materia"))) {
            assertEquals(copied.size(), files.count(), "Solo sus tres archivos");
        }
        for (Map.Entry<String, String> entry : copied.entrySet()) {
            // Sin contar los fines de línea, que git empareja.
            String text = unix(Files.readString(SOURCES.resolve("nexo/materia").resolve(entry.getKey() + ".java")));
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            assertEquals(entry.getValue(), HexFormat.of().formatHex(hash), entry.getKey() + ".java cambió");
        }
        try (Stream<Path> files = Files.walk(SOURCES.resolve("nexo"))) {
            assertEquals(3, files.filter(Files::isRegularFile).count(), "No hay otra simulación junto a la de Nexo");
        }
    }

    /** La barra solo mira la experiencia: en su código no hay nada que la dé, la quite o la escriba. */
    @Test
    void laBarraNoCambiaLaExperiencia() throws IOException {
        StringBuilder code = new StringBuilder(Files.readString(SOURCES.resolve("com/codecinis/client/ExperienceBar.java")));
        try (Stream<Path> files = Files.list(SOURCES.resolve("com/codecinis/client/xp"))) {
            for (Path file : files.toList()) {
                code.append(Files.readString(file));
            }
        }
        String all = code.toString();
        for (String word : new String[] {"giveExperience", "setExperience", "totalExperience", "experienceLevel =", "experienceProgress =",
                "experienceLevel +", "experienceLevel -", "ServerPlayer", "EnchantmentMenu"}) {
            assertFalse(all.contains(word), "La barra no debe tocar la experiencia: " + word);
        }
        assertTrue(all.contains("player.experienceLevel") && all.contains("player.experienceProgress"), "La lee del jugador");
    }

    @Test
    void elAjusteDeLaContratapaTieneSusTextos() throws IOException {
        for (String language : new String[] {"es_es", "en_us"}) {
            JsonObject lang = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/" + language + ".json"))).getAsJsonObject();
            for (String key : new String[] {"codecinis.back.xp", "codecinis.back.xp.class", "codecinis.back.xp.normal"}) {
                assertTrue(lang.has(key), language + ": " + key);
            }
        }
        JsonObject spanish = JsonParser.parseString(Files.readString(ASSETS.resolve("lang/es_es.json"))).getAsJsonObject();
        assertEquals("Experiencia", spanish.get("codecinis.back.xp").getAsString());
        assertEquals("De mi clase", spanish.get("codecinis.back.xp.class").getAsString());
        assertEquals("Normal", spanish.get("codecinis.back.xp.normal").getAsString());
    }
}
