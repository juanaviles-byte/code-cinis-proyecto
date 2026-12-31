package com.codecinis.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Charla;
import com.codecinis.core.Confianza.Etapa;
import com.codecinis.core.FixedNumbers;
import com.codecinis.core.SaidLines;
import com.codecinis.core.data.Catalog;
import com.codecinis.core.data.LinesDef.Age;
import com.codecinis.core.data.LinesDef.Nature;
import com.codecinis.core.data.Report;
import com.codecinis.mind.Voz.Eleccion;
import com.codecinis.mind.Voz.Frase;
import com.codecinis.mind.Voz.Juicio;
import com.codecinis.mind.Voz.Paso;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Qué dice el libro y cuándo calla, con las frases que trae el mod. */
class VozTest {
    private static final Context NADA = new Context(Map.of(), Set.of());
    private static final Catalog CATALOG = new Catalog();
    private static List<Frase> frases;

    @BeforeAll
    static void leer() {
        Report report = CATALOG.load(folder -> ShippedJson.files(folder));
        assertEquals(List.of(), report.errors());
        frases = Voz.frases(CATALOG.lines.all());
    }

    private static Frase frase(String key) {
        return Voz.porNombre(frases, key).orElseThrow(() -> new AssertionError("Falta la frase " + key));
    }

    private static String key(Eleccion eleccion) {
        assertNotNull(eleccion.frase(), "Debía elegir una frase");
        return eleccion.frase().line().key().orElseThrow();
    }

    /** Las treinta de la desconfianza. Las de lugares también llevan etapa, pero piden además una marca del lugar. */
    private static boolean deRecelo(Frase frase) {
        return frase.line().stage().isPresent() && frase.line().key().orElse("").startsWith("recelo_");
    }

    @Test
    void estanLas301AprobadasYLasTreintaDeLaDesconfianza() {
        // 301 aprobadas, 30 de la desconfianza y 47 de lugares (biomas, aldeas y la carga), del 27-12-2026.
        assertEquals(378, frases.size());
        assertEquals(FixedNumbers.LINES.names().size(), frases.size(), "Cada número fijo tiene su frase");
        assertEquals(378, frases.stream().filter(frase -> !frase.vacia()).count(), "Ya no queda ninguna casilla vacía");
        assertEquals(46, frases.stream().filter(frase -> frase.line().talk()).count(),
                "Las 46 que la bitácora pasa a las conversaciones");
    }

    /** Los textos aprobados se copian literales: se comparan uno por uno con el documento de la persona. */
    @Test
    void losTextosSonLosDelDocumentoSinCambiarUnaLetra() throws IOException {
        Pattern row = Pattern.compile("^\\| `([a-z_0-9]+)` \\| [^|]+ \\| [^|]+ \\| ([^|]+) \\| «(.*)» \\|\\s*$");
        Map<String, String[]> approved = new HashMap<>();
        boolean section = false;
        for (String line : Files.readAllLines(Path.of("docs/code-cinis-historia-druidica.md"), StandardCharsets.UTF_8)) {
            if (line.startsWith("## ")) {
                section = line.startsWith("## 4.");
            }
            Matcher match = row.matcher(line);
            if (section && match.matches()) {
                approved.put(match.group(1), new String[] {match.group(2).trim(), match.group(3)});
            }
        }
        assertEquals(301, approved.size());
        Map<String, String> moments = new HashMap<>();
        ShippedJson.files("vocabulary").values().forEach(file -> {
            if (file.getAsJsonObject().has("moments")) {
                file.getAsJsonObject().getAsJsonObject("moments").entrySet()
                        .forEach(entry -> moments.put(entry.getKey(), entry.getValue().getAsString()));
            }
        });
        approved.forEach((key, row2) -> {
            Frase frase = frase(key);
            assertEquals(row2[1], frase.line().text().orElseThrow(), key);
            assertEquals(row2[0], moments.get(frase.line().moment().orElseThrow()), key + ": su momento");
            assertEquals(key.substring(0, key.indexOf('_')), frase.line().age().orElseThrow().getSerializedName());
        });
    }

    private static final Path PRIMERAS = Path.of("docs/code-cinis-primeras-frases.md");

    private static Map<String, String> momentos() {
        Map<String, String> moments = new HashMap<>();
        ShippedJson.files("vocabulary").values().forEach(file -> {
            if (file.getAsJsonObject().has("moments")) {
                file.getAsJsonObject().getAsJsonObject("moments").entrySet()
                        .forEach(entry -> moments.put(entry.getKey(), entry.getValue().getAsString()));
            }
        });
        return moments;
    }

    /**
     * Las treinta frases de la desconfianza, aprobadas el 26-12-2026: cada una se compara, letra por letra, con el documento
     * de la persona; y con ella su etapa, su camino si es un final, y su momento.
     */
    @Test
    void lasTreintaDeLaDesconfianzaSonLasDelDocumentoConSuEtapaYSuMomento() throws IOException {
        Pattern row = Pattern.compile("^\\| `(recelo_[a-z_0-9]+)` \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\| «(.*)» \\|\\s*$");
        Map<String, Etapa> etapas = Map.of("Cerrado", Etapa.CERRADO, "Atento", Etapa.ATENTO, "A regañadientes", Etapa.A_REGANADIENTES,
                "Te acepta", Etapa.ACEPTA);
        Map<String, Confianza.Final> finales = Map.of("Cuidado", Confianza.Final.CUIDADO, "Valor", Confianza.Final.VALOR,
                "Palabra", Confianza.Final.PALABRA, "Tardanza", Confianza.Final.TARDO);
        Map<String, String> moments = momentos();
        Map<Etapa, Integer> count = new HashMap<>();
        for (String line : Files.readAllLines(PRIMERAS, StandardCharsets.UTF_8)) {
            Matcher match = row.matcher(line);
            if (!match.matches()) {
                continue;
            }
            String key = match.group(1);
            Frase frase = frase(key);
            Etapa etapa = etapas.get(match.group(2).trim());
            count.merge(etapa, 1, Integer::sum);
            assertEquals(match.group(5), frase.line().text().orElseThrow(), key);
            assertEquals(etapa, frase.line().stage().orElseThrow(), key + ": su etapa");
            assertEquals(match.group(4).trim(), moments.get(frase.line().moment().orElseThrow()), key + ": su momento");
            if (etapa == Etapa.ACEPTA) {
                assertEquals(finales.get(match.group(3).trim()), frase.line().path().orElseThrow(), key + ": su final");
                assertEquals(frase, Voz.alAceptar(frases, frase.line().path().orElseThrow()).orElseThrow());
            } else {
                assertTrue(frase.line().path().isEmpty(), key);
                assertEquals(Integer.parseInt(key.substring(key.lastIndexOf('_') + 1)), frase.line().order(), key + ": su orden");
            }
        }
        assertEquals(Map.of(Etapa.CERRADO, 7, Etapa.ATENTO, 9, Etapa.A_REGANADIENTES, 10, Etapa.ACEPTA, 4), count);
        assertEquals(30, frases.stream().filter(VozTest::deRecelo).count());
        assertEquals("Pasa. La tapa está gastada, pero adentro hay espacio.", frase("mentor_guia_01").line().text().orElseThrow());
    }

    /** Las siete preguntas de Atento, con sus tres respuestas y sus tres reacciones, tal como están en el documento. */
    @Test
    void lasSietePreguntasTraenSusRespuestasYReaccionesLiterales() throws IOException {
        Pattern head = Pattern.compile("^\\*\\*`(recelo_[a-z_0-9]+)`\\*\\* «(.*)»\\s*$");
        Pattern row = Pattern.compile("^\\| «(.*)» \\| «(.*)» \\|\\s*$");
        Map<String, List<String[]>> approved = new java.util.LinkedHashMap<>();
        String current = null;
        for (String line : Files.readAllLines(PRIMERAS, StandardCharsets.UTF_8)) {
            Matcher match = head.matcher(line);
            if (match.matches()) {
                current = match.group(1);
                approved.put(current, new ArrayList<>());
                assertEquals(match.group(2), frase(current).line().text().orElseThrow(), current);
            } else if (line.startsWith("#")) {
                current = null;
            } else if (current != null && (match = row.matcher(line)).matches()) {
                approved.get(current).add(new String[] {match.group(1), match.group(2)});
            }
        }
        assertEquals(7, approved.size());
        approved.forEach((key, answers) -> {
            Frase frase = frase(key);
            assertTrue(frase.line().asks(), key + " es una pregunta");
            assertEquals(Etapa.ATENTO, frase.line().stage().orElseThrow());
            assertEquals(3, answers.size(), key);
            for (int i = 0; i < 3; i++) {
                assertEquals(answers.get(i)[0], frase.line().answers().get(i).text(), key + ", respuesta " + (i + 1));
                assertEquals(answers.get(i)[1], frase.line().answers().get(i).reaction(), key + ", reacción " + (i + 1));
            }
            assertEquals(frase, Voz.pregunta(frases, frase.line().order()).orElseThrow(), "Se encuentra por su order");
        });
        assertEquals(approved.keySet(), frases.stream().filter(frase -> frase.line().asks())
                .map(frase -> frase.line().key().orElseThrow()).collect(java.util.stream.Collectors.toSet()),
                "No hay más preguntas que esas siete");
        assertEquals(Set.of(1, 2, 3, 4, 5, 6, 7), frases.stream().filter(frase -> frase.line().asks())
                .map(frase -> frase.line().order()).collect(java.util.stream.Collectors.toSet()), "Un bit distinto por pregunta");
    }

    /** Las ocho frases de los gestos de los animales: literales, sin número, y se dicen cada vez. */
    @Test
    void losOchoGestosDeLosAnimalesSonLosDelDocumento() throws IOException {
        Pattern row = Pattern.compile("^\\| `(gesto_[a-z_]+)` \\| [^|]+ \\| [^|]+ \\| ([^|]+) \\| «(.*)» \\|\\s*$");
        int count = 0;
        for (String line : Files.readAllLines(PRIMERAS, StandardCharsets.UTF_8)) {
            Matcher match = row.matcher(line);
            if (match.matches()) {
                count++;
                String key = match.group(1);
                assertEquals(match.group(3), Voz.nota(CATALOG.lines.all(), key).orElseThrow(() -> new AssertionError("Falta " + key)), key);
                assertTrue(key.endsWith(match.group(2).trim().equals("Seca") ? "_seco" : "_confianza"), key + ": su versión");
                assertTrue(FixedNumbers.LINES.of(key).isEmpty(), key + " no gasta un número fijo");
            }
        }
        assertEquals(8, count);
        assertTrue(Voz.nota(CATALOG.lines.all(), "recelo_cerrado_01").isEmpty(), "Una frase con número no es una nota");
    }

    /** Las 26 frases de portada son para otros programas: ninguna va dentro del mod. */
    @Test
    void lasFrasesDePortadaNoVanEnElMod() throws IOException {
        Pattern row = Pattern.compile("^\\| ([^|`]+) \\| ([^|«]+) \\|\\s*$");
        boolean section = false;
        int count = 0;
        Set<String> texts = new java.util.HashSet<>();
        CATALOG.lines.all().forEach(file -> file.lines().forEach(line -> {
            line.text().ifPresent(texts::add);
            line.answers().forEach(answer -> {
                texts.add(answer.text());
                texts.add(answer.reaction());
            });
        }));
        for (String line : Files.readAllLines(PRIMERAS, StandardCharsets.UTF_8)) {
            if (line.startsWith("## ")) {
                section = line.startsWith("## 3.");
            }
            Matcher match = row.matcher(line);
            if (section && match.matches() && !match.group(1).trim().equals("Libro") && !match.group(1).startsWith(" ---")
                    && !match.group(1).trim().startsWith("---")) {
                count++;
                assertFalse(texts.contains(match.group(2).trim()), "Una frase de portada entró al mod: " + match.group(2));
            }
        }
        assertEquals(26, count);
    }

    /**
     * Las casillas se llaman por su etapa. Lo que se guarda de cada jugador es el número fijo de la casilla (302 a 331),
     * que va unido a su nombre en {@code codecinis_numeros.json}: no depende del lugar que ocupe en el archivo de frases.
     */
    @Test
    void lasCasillasSeLlamanReceloYSuNumeroEsFijo() {
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            names.add(String.format("recelo_cerrado_%02d", i));
        }
        for (int i = 1; i <= 9; i++) {
            names.add(String.format("recelo_atento_%02d", i));
        }
        for (int i = 1; i <= 10; i++) {
            names.add(String.format("recelo_ayuda_%02d", i));
        }
        names.addAll(List.of("recelo_acepta_cuidado", "recelo_acepta_valor", "recelo_acepta_palabra", "recelo_acepta_tardanza"));
        for (int i = 0; i < names.size(); i++) {
            assertEquals(302 + i, FixedNumbers.LINES.of(names.get(i)).orElseThrow(), names.get(i));
            assertEquals(302 + i, frase(names.get(i)).numero(), names.get(i));
        }
        assertEquals(Set.copyOf(names), frases.stream().filter(VozTest::deRecelo)
                .map(frase -> frase.line().key().orElseThrow()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(Etapa.A_REGANADIENTES, frase("recelo_ayuda_01").line().stage().orElseThrow());
        assertEquals(Confianza.Final.TARDO, frase("recelo_acepta_tardanza").line().path().orElseThrow());
        assertTrue(FixedNumbers.LINES.names().stream().noneMatch(name -> name.startsWith("confianza_")),
                "No queda ninguna casilla con el nombre anterior");
    }

    private static final java.util.function.Predicate<Frase> SIEMPRE = frase -> true;

    @Test
    void mientrasDesconfiaCadaFraseSaleSoloEnSuMomento() {
        SaidLines said = new SaidLines();
        // Sin un momento no dice ninguna: ya no salen en orden.
        Eleccion nothing = Voz.deEtapa(frases, Etapa.CERRADO, List.of(), NADA, said, 1, SIEMPRE);
        assertNull(nothing.frase());
        assertFalse(nothing.repetida());
        // Cada una de las 26 que no son finales sale con su momento y en su etapa, y con ningún otro.
        Set<String> moments = frases.stream().filter(VozTest::deRecelo)
                .map(frase -> frase.line().moment().orElseThrow()).collect(java.util.stream.Collectors.toSet());
        for (Frase frase : frases) {
            if (!deRecelo(frase) || frase.line().path().isPresent()) {
                continue;
            }
            String key = frase.line().key().orElseThrow();
            Etapa etapa = frase.line().stage().orElseThrow();
            String own = frase.line().moment().orElseThrow();
            assertEquals(key, key(Voz.deEtapa(frases, etapa, List.of(own), NADA, new SaidLines(), 1, SIEMPRE)));
            for (String other : moments) {
                if (!other.equals(own)) {
                    Eleccion wrong = Voz.deEtapa(frases, etapa, List.of(other), NADA, new SaidLines(), 1, SIEMPRE);
                    assertTrue(wrong.frase() == null || !wrong.frase().equals(frase), key + " salió con el momento " + other);
                }
            }
            for (Etapa otra : Etapa.values()) {
                if (otra != etapa) {
                    Eleccion wrong = Voz.deEtapa(frases, otra, List.of(own), NADA, new SaidLines(), 1, SIEMPRE);
                    assertTrue(wrong.frase() == null || !wrong.frase().equals(frase), key + " salió en la etapa " + otra);
                }
            }
        }
        // Un mismo momento tiene frases distintas según la etapa.
        List<String> cofre = List.of("trata_de_guardar_el_libro_en_un_cofre_y_este");
        assertEquals("recelo_cerrado_05", key(Voz.deEtapa(frases, Etapa.CERRADO, cofre, NADA, said, 1, SIEMPRE)));
        assertEquals("recelo_ayuda_10", key(Voz.deEtapa(frases, Etapa.A_REGANADIENTES, cofre, NADA, said, 1, SIEMPRE)));
        assertNull(Voz.deEtapa(frases, Etapa.ATENTO, cofre, NADA, said, 1, SIEMPRE).frase(), "Atento no tiene frase para eso");
        // Los finales no salen por su momento: los elige el camino, al aceptar.
        assertNull(Voz.deEtapa(frases, Etapa.ACEPTA, List.of("restaura_una_pagina"), NADA, said, 1, SIEMPRE).frase());
        // Del más preciso al más general.
        assertEquals("recelo_ayuda_01", key(Voz.deEtapa(frases, Etapa.A_REGANADIENTES, List.of("esta_a_oscuras", "entra_bajo_tierra"),
                NADA, said, 1, SIEMPRE)));
        said.say(frase("recelo_ayuda_01").numero(), 1);
        assertEquals("recelo_ayuda_08", key(Voz.deEtapa(frases, Etapa.A_REGANADIENTES, List.of("esta_a_oscuras", "entra_bajo_tierra"),
                NADA, said, 1, SIEMPRE)), "Dicha la primera, queda la otra");
    }

    @Test
    void mientrasDesconfiaNoRepiteYLoQuePasaUnaVezNoVuelve() {
        SaidLines said = new SaidLines();
        List<String> cofre = List.of("trata_de_guardar_el_libro_en_un_cofre_y_este");
        said.say(frase("recelo_cerrado_05").numero(), 1);
        Eleccion again = Voz.deEtapa(frases, Etapa.CERRADO, cofre, NADA, said, 3, SIEMPRE);
        assertNull(again.frase(), "No repite antes de siete días");
        assertTrue(again.repetida(), "En vez de repetir, hace un gesto: se arrima");
        assertEquals("recelo_cerrado_05", key(Voz.deEtapa(frases, Etapa.CERRADO, cofre, NADA, said, 8, SIEMPRE)), "A los siete días puede volver");
        // «Abre el libro por primera vez» pasa una sola vez: dicha, no vuelve ni deja un gesto en su lugar.
        List<String> abre = List.of("abre_el_libro_por_primera_vez");
        said.say(frase("recelo_cerrado_01").numero(), 1);
        for (int day : new int[] {1, 8, 30}) {
            Eleccion never = Voz.deEtapa(frases, Etapa.CERRADO, abre, NADA, said, day, SIEMPRE);
            assertNull(never.frase());
            assertFalse(never.repetida());
        }
        // Una pregunta se hace una sola vez.
        said.say(frase("recelo_atento_03").numero(), 1);
        assertNull(Voz.deEtapa(frases, Etapa.ATENTO, List.of("vence_a_un_enemigo"), NADA, said, 20, SIEMPRE).frase());
        for (String once : List.of("recelo_cerrado_01", "recelo_cerrado_02", "recelo_cerrado_04", "recelo_atento_09")) {
            assertTrue(Voz.unaSolaVez(frase(once)), once);
        }
        assertFalse(Voz.unaSolaVez(frase("recelo_atento_08")));
        // Si no le toca hablar, la frase no se gasta: queda para la próxima vez que ocurra su momento.
        Eleccion waits = Voz.deEtapa(frases, Etapa.CERRADO, List.of("lanza_el_primer_hechizo"), NADA, said, 1, frase -> false);
        assertNull(waits.frase());
        assertFalse(waits.repetida(), "Y espera sin gesto");
    }

    /** La decisión completa mientras desconfía: quién habla, quién avisa y cuándo se arrima. */
    @Test
    void mientrasDesconfiaLosAvisosSiguenLaReglaDeUnoPorPelea() {
        long mucho = 1_000_000;
        int[] axes = new int[6];
        Confianza trust = new Confianza();
        trust.empezar(0);
        SaidLines said = new SaidLines();
        List<String> pocaVida = List.of("queda_con_poca_vida");
        List<String> noche = List.of("cae_la_primera_noche");
        // Las frases de poca vida y de rayo son avisos, y solo esas tres.
        assertEquals(Set.of("recelo_cerrado_06", "recelo_ayuda_03", "recelo_ayuda_04"), frases.stream()
                .filter(frase -> frase.line().warning()).map(frase -> frase.line().key().orElseThrow())
                .collect(java.util.stream.Collectors.toSet()));
        // En plena pelea avisa una vez…
        Voz.Turno first = Voz.turno(frases, trust, axes, said, 0, true, true, false, 0, mucho, NADA, pocaVida);
        assertEquals("recelo_cerrado_06", first.frase().line().key().orElseThrow());
        assertEquals(Voz.Gesto.SACUDIRSE, first.gesto(), "Un aviso se da sacudiéndose");
        // …y no dos en la misma pelea.
        assertTrue(Voz.turno(frases, trust, axes, said, 0, true, true, true, 0, mucho, NADA, pocaVida).nada());
        // Lo que no es aviso calla en pelea.
        assertTrue(Voz.turno(frases, trust, axes, said, 0, false, true, false, mucho, mucho, NADA, noche).nada());
        // Callado: los avisos salen igual; lo demás, no.
        trust.setCharla(Confianza.Charla.CALLADO.ordinal());
        assertEquals("recelo_cerrado_06", Voz.turno(frases, trust, axes, said, 0, true, false, false, mucho, mucho, NADA, pocaVida)
                .frase().line().key().orElseThrow());
        assertTrue(Voz.turno(frases, trust, axes, said, 0, false, false, false, mucho, mucho, NADA, noche).nada(),
                "Callado y con una frase todavía sin decir: espera, sin gesto");
        trust.setCharla(Confianza.Charla.NORMAL.ordinal());
        // Cerrado habla una vez cada diez minutos: si no le toca, la frase espera a la próxima vez.
        assertTrue(Voz.turno(frases, trust, axes, said, 0, false, false, false, Voz.CERRADO - 1, mucho, NADA, noche).nada());
        assertEquals("recelo_cerrado_04", Voz.turno(frases, trust, axes, said, 0, false, false, false, Voz.CERRADO, mucho, NADA, noche)
                .frase().line().key().orElseThrow());
        // Un peligro sin frase para su etapa: avisa igual, sacudiéndose.
        Voz.Turno storm = Voz.turno(frases, trust, axes, said, 0, true, false, false, mucho, mucho, NADA, List.of("se_acerca_una_tormenta"));
        assertNull(storm.frase());
        assertEquals(Voz.Gesto.SACUDIRSE, storm.gesto());
        // Un acto que notó, sin momento: se arrima.
        Voz.Turno act = Voz.turno(frases, trust, axes, said, 0, false, false, false, mucho, mucho, NADA, List.of());
        assertNull(act.frase());
        assertEquals(Voz.Gesto.ARRIMARSE, act.gesto());
        // En vez de repetir una frase, se arrima.
        said.say(frase("recelo_cerrado_05").numero(), 0);
        Voz.Turno repeat = Voz.turno(frases, trust, axes, said, 0, false, false, false, mucho, mucho, NADA,
                List.of("trata_de_guardar_el_libro_en_un_cofre_y_este"));
        assertNull(repeat.frase());
        assertEquals(Voz.Gesto.ARRIMARSE, repeat.gesto());
        // Un hecho peligroso con una frase que no es aviso: la frase sigue el ritmo de la charla, y va sin sacudirse.
        Confianza grudging = aReganadientes();
        List<String> dark = List.of("esta_a_oscuras", "entra_bajo_tierra");
        Voz.Turno spoken = Voz.turno(frases, grudging, axes, new SaidLines(), 2, true, false, false, mucho, mucho, NADA, dark);
        assertEquals("recelo_ayuda_01", spoken.frase().line().key().orElseThrow());
        assertEquals(Voz.Gesto.NINGUNO, spoken.gesto());
        Voz.Turno shaken = Voz.turno(frases, grudging, axes, new SaidLines(), 2, true, false, false, Voz.NORMAL - 1, mucho, NADA, dark);
        assertNull(shaken.frase(), "Si no le toca hablar, del peligro avisa igual");
        assertEquals(Voz.Gesto.SACUDIRSE, shaken.gesto());
    }

    /**
     * Contestar en la cinta Hoy está apagado ({@link Voz#CONTESTAR_EN_HOY}): el libro no hace ninguna de las siete
     * preguntas, aunque ocurra su momento y le toque hablar. Las frases siguen en los datos, listas para encenderse.
     */
    @Test
    void conContestarApagadoElLibroNoPregunta() {
        long mucho = 1_000_000;
        Confianza trust = new Confianza();
        trust.acto(Confianza.Acto.RESTAURAR_UNA_PAGINA, 0);
        trust.acto(Confianza.Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, 0);
        trust.acto(Confianza.Acto.SALIR_VIVO_DE_UNA_CUEVA, 0);
        assertTrue(trust.avanzar(1));
        assertEquals(Etapa.ATENTO, trust.etapa());
        int questions = 0;
        for (Frase frase : frases) {
            if (!frase.line().asks()) {
                continue;
            }
            questions++;
            List<String> moment = List.of(frase.line().moment().orElseThrow());
            assertEquals(frase, Voz.deEtapa(frases, Etapa.ATENTO, moment, NADA, new SaidLines(), 1, SIEMPRE).frase());
            Voz.Turno turno = Voz.turno(frases, trust, new int[6], new SaidLines(), 1, false, false, false, mucho, mucho, NADA, moment);
            assertEquals(Voz.CONTESTAR_EN_HOY, turno.frase() != null, frase.line().key().orElseThrow());
            assertEquals(Voz.CONTESTAR_EN_HOY, !turno.nada(), "Apagado, ni frase ni gesto");
        }
        assertEquals(7, questions);
    }

    /** Un libro que ya llegó a la etapa A regañadientes, por el camino corto. */
    private static Confianza aReganadientes() {
        Confianza trust = new Confianza();
        for (int day = 0; day < 2; day++) {
            trust.acto(Confianza.Acto.RESTAURAR_UNA_PAGINA, day);
            trust.acto(Confianza.Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, day);
            trust.acto(Confianza.Acto.SALIR_VIVO_DE_UNA_CUEVA, day);
            assertTrue(trust.avanzar(day + 1));
        }
        assertEquals(Etapa.A_REGANADIENTES, trust.etapa());
        return trust;
    }

    @Test
    void desdeMentorEligePorEdadIndoleYMomentoSinRepetir() {
        SaidLines said = new SaidLines();
        List<String> vaca = List.of("mata_una_vaca_con_hambre_y_usa_la_carne");
        assertEquals("mentor_guia_03", key(Voz.paraMomento(frases, Age.MENTOR, Nature.GUIA, Nature.SALVAJE, vaca, NADA, said, 1)));
        said.say(frase("mentor_guia_03").numero(), 1);
        assertEquals("mentor_salvaje_04", key(Voz.paraMomento(frases, Age.MENTOR, Nature.GUIA, Nature.SALVAJE, vaca, NADA, said, 1)),
                "Dicha la de la índole dominante, queda la de la que asoma");
        said.say(frase("mentor_salvaje_04").numero(), 2);
        Eleccion again = Voz.paraMomento(frases, Age.MENTOR, Nature.GUIA, Nature.SALVAJE, vaca, NADA, said, 5);
        assertNull(again.frase(), "No repite antes de siete días");
        assertTrue(again.repetida(), "Había frase, pero ya se dijo: toca un gesto");
        assertEquals("mentor_guia_03", key(Voz.paraMomento(frases, Age.MENTOR, Nature.GUIA, Nature.SALVAJE, vaca, NADA, said, 8)),
                "Vuelve cuando ya no hay otra nueva y pasaron siete días");
        Eleccion other = Voz.paraMomento(frases, Age.MENTOR, Nature.ERUDITO, null, vaca, NADA, said, 1);
        assertNull(other.frase(), "Un libro Erudito no tiene nada que decir de eso");
        assertFalse(other.repetida(), "Y entonces calla, sin gesto");
        assertNull(Voz.paraMomento(frases, Age.COMPANERO, Nature.GUIA, null, vaca, NADA, new SaidLines(), 1).frase(),
                "La edad también cuenta");
        assertEquals("confidente_salvaje_05", key(Voz.paraMomento(frases, Age.CONFIDENTE, Nature.SALVAJE, null, vaca, NADA,
                new SaidLines(), 1)));
    }

    @Test
    void unaNuevaVaAntesQueUnaQueVuelve() {
        SaidLines said = new SaidLines();
        List<String> moments = List.of("mata_una_vaca_sin_hambre_y_deja_todo_en_el_suelo", "mata_un_animal_sin_hambre_y_deja_todo_en_el");
        said.say(frase("mentor_guia_04").numero(), 1);
        assertEquals("mentor_severo_03", key(Voz.paraMomento(frases, Age.MENTOR, Nature.GUIA, Nature.SEVERO, moments, NADA, said, 20)),
                "mentor_guia_04 ya podría volver, pero hay otra nueva para ese momento");
    }

    @Test
    void lasQueQuedaronParaLasConversacionesNoSeDicenSolas() {
        Frase talk = frase("mentor_severo_05");
        assertTrue(talk.line().talk());
        assertNull(Voz.paraMomento(frases, Age.MENTOR, Nature.SEVERO, null, List.of(talk.line().moment().orElseThrow()), NADA,
                new SaidLines(), 1).frase());
    }

    @Test
    void cuandoCallaYCuandoHabla() {
        long mucho = 1_000_000;
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, false, false, false, Voz.NORMAL, mucho, false));
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, false, false, false, Voz.NORMAL - 1, mucho, false),
                "Normal: máximo una frase cada cinco minutos");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ACEPTA, Charla.CONVERSADOR, false, false, false, Voz.CONVERSADOR, mucho, false));
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ACEPTA, Charla.CONVERSADOR, false, false, false, Voz.CONVERSADOR - 1, mucho, false));
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.CERRADO, Charla.CONVERSADOR, false, false, false, Voz.NORMAL, mucho, false),
                "Cerrado: una frase cada diez minutos como máximo, aunque se le pida conversar");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.CERRADO, Charla.NORMAL, false, false, false, Voz.CERRADO, mucho, false));
        assertEquals(8 * 60 * 20, Voz.ATENTO, "Atento habla poco: una frase cada ocho minutos como máximo");
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ATENTO, Charla.NORMAL, false, false, false, Voz.ATENTO - 1, mucho, false));
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ATENTO, Charla.NORMAL, false, false, false, Voz.ATENTO, mucho, false));
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ATENTO, Charla.CONVERSADOR, false, false, false, Voz.NORMAL, mucho, false),
                "Atento: ocho minutos, aunque se le pida conversar");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ATENTO, Charla.NORMAL, true, false, false, Voz.ENTRE_AVISOS, 0, false),
                "Atento también avisa de un peligro real");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.A_REGANADIENTES, Charla.NORMAL, false, false, false, Voz.NORMAL, mucho, false),
                "A regañadientes habla al ritmo normal");
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ACEPTA, Charla.CALLADO, false, false, false, mucho, mucho, false),
                "Callado: solo gestos");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ACEPTA, Charla.CALLADO, true, false, false, mucho, mucho, false),
                "Callado: gestos y advertencias");
        assertEquals(Paso.NADA, Voz.ritmo(Etapa.ACEPTA, Charla.CONVERSADOR, false, true, false, mucho, mucho, false),
                "En combate calla");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, true, true, false, 0, 0, false),
                "Salvo una advertencia por pelea");
        assertEquals(Paso.NADA, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, true, true, true, mucho, mucho, false));
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.CERRADO, Charla.NORMAL, true, false, false, Voz.ENTRE_AVISOS, 0, false),
                "Avisa de un peligro real desde el primer día");
        assertEquals(Paso.GESTO, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, false, false, false, mucho, mucho, true),
                "Si hoy lo trataron mal, no conversa");
        assertEquals(Paso.HABLAR, Voz.ritmo(Etapa.ACEPTA, Charla.NORMAL, true, false, false, mucho, mucho, true),
                "Pero sigue avisando");
        assertEquals(Paso.NADA, Voz.ritmo(Etapa.ACEPTA, Charla.CALLADO, false, false, false, mucho, Voz.ENTRE_GESTOS - 1, false),
                "Los gestos tampoco se amontonan");
    }

    /** Decisión del 26-12-2026: pelear y recibir golpes no cuenta como ignorar un aviso. */
    @Test
    void pelearYRecibirGolpesNoEsIgnorarUnAviso() {
        assertEquals(Juicio.ESCUCHADO, Voz.juicioDelAviso(false, false, 20, 20), "Fuera de la pelea y sin más heridas: lo escuchó");
        assertEquals(Juicio.ESCUCHADO, Voz.juicioDelAviso(false, false, 20, 19.5F), "Medio punto de vida no es una herida");
        assertEquals(Juicio.SIN_JUZGAR, Voz.juicioDelAviso(false, true, 20, 20), "Sigue peleando: ni lo escuchó ni lo ignoró");
        assertEquals(Juicio.SIN_JUZGAR, Voz.juicioDelAviso(false, false, 20, 6), "Recibió golpes: tampoco cuenta como ignorarlo");
        assertEquals(Juicio.SIN_JUZGAR, Voz.juicioDelAviso(false, true, 20, 1), "Ni peleando malherido");
        assertEquals(Juicio.IGNORADO, Voz.juicioDelAviso(true, true, 20, 0), "Morir no es hacer caso");
        assertEquals(Juicio.IGNORADO, Voz.juicioDelAviso(true, false, 20, 0));
        // Con solo peleas y golpes, la cuenta de avisos ignorados nunca sube: no hay agravio por ser valiente.
        Confianza trust = new Confianza();
        for (int vez = 0; vez < 50; vez++) {
            if (Voz.juicioDelAviso(false, vez % 2 == 0, 20, vez % 3) == Juicio.IGNORADO) {
                trust.agravio(Confianza.Agravio.IGNORAR_TRES_AVISOS, 1);
            }
        }
        assertFalse(trust.distante(1), "Cincuenta avisos en plena pelea no alejan al libro");
    }

    @Test
    void loQueAnotaDeUnaMisionEsperaLaPeleaYLaFraseAnterior() {
        assertTrue(Voz.puedeAnotar(false, Voz.ENTRE_NOTAS));
        assertFalse(Voz.puedeAnotar(true, 1_000_000), "En combate calla: la anotación espera, no se pierde");
        assertFalse(Voz.puedeAnotar(false, Voz.ENTRE_NOTAS - 1), "No tapa la frase que todavía está a la vista");
        assertTrue(Voz.ENTRE_NOTAS < Voz.CONVERSADOR, "Las anotaciones no esperan el ritmo de la charla");
    }

    /** El orden de los gestos viaja por la red: arrimarse ocupa el lugar que tenía entibiarse, y nada más cambia. */
    @Test
    void arrimarseOcupaElLugarDeEntibiarse() {
        assertEquals(List.of("NINGUNO", "ARRIMARSE", "SACUDIRSE", "NEGARSE", "ABRIRSE", "CERRARSE"),
                java.util.Arrays.stream(Voz.Gesto.values()).map(Enum::name).toList());
    }

    @Test
    void laIndoleCambiaDespacioYConMotivo() {
        int[] axes = new int[6];
        assertEquals(Nature.GUIA, Indole.dominante(axes, Nature.GUIA, 5, -1), "Nace con buen corazón");
        axes[1] = 14;
        assertEquals(Nature.GUIA, Indole.dominante(axes, Nature.GUIA, 5, -1), "Catorce puntos de ventaja no bastan");
        axes[1] = 15;
        assertEquals(Nature.GUIA, Indole.dominante(axes, Nature.GUIA, 5, 5), "Ni cambia dos veces el mismo día");
        assertEquals(Nature.BUFON, Indole.dominante(axes, Nature.GUIA, 6, 5));
        assertNull(Indole.queAsoma(new int[6], Nature.GUIA), "Sin historia, ninguna otra asoma");
        assertEquals(Nature.BUFON, Indole.queAsoma(axes, Nature.GUIA));
        int[] cruel = {-40, 0, -30, 0, 0, 0};
        assertEquals(Nature.TEMEROSO, Indole.dominante(cruel, Nature.GUIA, 9, 2), "La crueldad y la traición lo asustan");
        assertEquals(Age.MENTOR, Indole.edad(0));
        assertEquals(Age.IGUAL, Indole.edad(4));
    }

    @Test
    void todoLoQueElJuegoPercibeEstaEnElVocabulario() {
        Percepcion.MOMENTOS.forEach(moment -> assertTrue(CATALOG.words().knowsMoment(moment), "Momento desconocido: " + moment));
        Percepcion.HECHOS.forEach(fact -> assertTrue(CATALOG.words().knowsFact(fact), "Hecho desconocido: " + fact));
        assertEquals(284, CATALOG.words().moments().size(), "Los 257 de las 301 frases, los 23 nuevos de las treinta y los 4 de lugares");
        Set<String> used = new java.util.HashSet<>();
        frases.forEach(frase -> frase.line().moment().ifPresent(used::add));
        assertEquals(CATALOG.words().moments(), used, "Cada momento del vocabulario tiene al menos una frase, y al revés");
    }
}
