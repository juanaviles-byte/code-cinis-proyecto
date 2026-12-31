package com.codecinis.objetos;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.Activas;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import org.junit.jupiter.api.Test;

/** Que cada mineral y cada objeto tenga de donde salir, para que servir y como verse. Solo mira archivos. */
class MinasTest {
    private static final Path R = Path.of("src/main/resources"), D = R.resolve("data/codecinis"), A = R.resolve("assets/codecinis");
    private static final List<String> MINERALES = List.of("cinisita", "vigilita", "umbrio", "ambar_de_raiz", "glosita", "lunaria"), OTROS = List.of("barra_templada", "vidrio_de_vigilia", "pano_umbrio", "resina_cocida", "peon_de_glosita", "tinta_de_luna", "cordel_de_fibra", "fieltro", "chapa_de_retazo", "mesa_de_viaje");
    private static String lee(Path p) { try { return Files.readString(p); } catch (java.io.IOException e) { throw new AssertionError(p + "", e); } }
    private static List<String> todos(Path p) throws java.io.IOException { try (Stream<Path> s = Files.walk(p)) { return s.filter(x -> x.toString().endsWith(".json")).map(MinasTest::lee).toList(); } }

    @Test void cadaMineralEstaEnElMundoYSirve() throws Exception {
        String recetas = String.join("", todos(D.resolve("recipes"))) + String.join("", todos(D.resolve("tags/items")));
        for (String n : MINERALES) {
            String v = "veta_de_" + n; for (Path p : List.of(D.resolve("loot_tables/blocks/" + v + ".json"), D.resolve("worldgen/configured_feature/" + v + ".json"), D.resolve("worldgen/placed_feature/" + v + ".json"), D.resolve("forge/biome_modifier/" + v + ".json"), A.resolve("blockstates/" + v + ".json"), A.resolve("textures/block/" + v + ".png"), A.resolve("textures/item/" + n + ".png"))) assertTrue(Files.exists(p), p + "");
            assertTrue(recetas.contains("\"codecinis:" + n + "\""), n + " no sirve para nada"); assertTrue(Arrays.asList(com.codecinis.core.herreria.Aleacion.MATERIAL).contains(n), n + " no esta en la herreria");
        }
    }
    @Test void cadaObjetoSeFabricaSeUsaYSeVe() throws Exception {
        List<String> r = todos(D.resolve("recipes")); String usos = String.join("", r) + String.join("", todos(D.resolve("tags/items"))), es = lee(A.resolve("lang/es_es.json")), en = lee(A.resolve("lang/en_us.json"));
        for (String n : OTROS) {
            assertTrue(r.stream().anyMatch(x -> { JsonObject o = JsonParser.parseString(x).getAsJsonObject(); return o.has("result") && o.get("result").isJsonObject() && o.getAsJsonObject("result").get("item").getAsString().equals("codecinis:" + n); }), n + " no se fabrica");
            assertTrue(Files.exists(A.resolve("models/item/" + n + ".json")) && Files.exists(A.resolve("textures/item/" + n + ".png")), n); if (!n.equals("mesa_de_viaje")) assertTrue(usos.split("codecinis:" + n + "\"", -1).length > 2, n + " no se usa en nada");
            for (String l : List.of(es, en)) assertTrue(l.contains("\"item.codecinis." + n + "\"") && l.contains("\"codecinis.jei." + n + "\""), n);
        }
    }
    @Test void lasEtiquetasDeLasRecetasExisten() throws Exception {
        for (String x : todos(D.resolve("recipes"))) { var m = java.util.regex.Pattern.compile("\"tag\": ?\"codecinis:([a-z_/]+)\"").matcher(x); while (m.find()) assertTrue(Files.exists(D.resolve("tags/items/" + m.group(1) + ".json")), m.group(1)); }
    }
    @Test void lasClasesEnJuegoTienenSuAspecto() {
        assertTrue(Activas.SON.size() >= 3, "el libro ofrece tres");
        for (int n : Activas.SON) for (String d : List.of("vida", "mira", "atrapa", "interfaz")) assertTrue(Files.exists(A.resolve(String.format("textures/gui/%s/n%02d.png", d, n))), d + " " + n);
    }
}
