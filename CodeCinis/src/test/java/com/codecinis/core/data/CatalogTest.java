package com.codecinis.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Lee los JSON del mod igual que el juego, los estropea a propósito y comprueba qué se rechaza y qué se avisa. */
class CatalogTest {
    private final Catalog catalog = new Catalog();

    /** Carga lo que trae el mod después de aplicarle un cambio. */
    private Report load(Consumer<Map<String, Map<ResourceLocation, JsonElement>>> change) {
        Map<String, Map<ResourceLocation, JsonElement>> folders = new HashMap<>();
        for (String folder : List.of("vocabulary", "pages", "missions", "mind/meanings", "mind/lines", "archetypes",
                "rituals", "dialogue")) {
            Map<ResourceLocation, JsonElement> copies = new TreeMap<>();
            ShippedJson.files(folder).forEach((id, json) -> copies.put(id, json.deepCopy()));
            folders.put(folder, copies);
        }
        change.accept(folders);
        return catalog.load(folders::get);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("codecinis", path);
    }

    private static JsonObject file(Map<String, Map<ResourceLocation, JsonElement>> folders, String folder,
            String name) {
        return folders.get(folder).get(id(name)).getAsJsonObject();
    }

    private static void copy(Map<String, Map<ResourceLocation, JsonElement>> folders, String folder, String from,
            String to, Consumer<JsonObject> change) {
        JsonObject json = file(folders, folder, from).deepCopy();
        json.addProperty("id", "codecinis:" + to);
        change.accept(json);
        folders.get(folder).put(id(to), json);
    }

    private static String only(List<String> messages) {
        assertEquals(1, messages.size(), messages.toString());
        return messages.get(0);
    }

    @Test
    void loQueTraeElModNoTieneErroresNiAvisos() {
        Report report = load(folders -> { });
        assertEquals(List.of(), report.errors());
        assertEquals(List.of(), report.warnings());
        catalog.content.forEach(loader -> assertFalse(loader.all().isEmpty(), loader.folder()));
    }

    // Punto 1
    @Test
    void dosPaginasConElMismoIndexSeRechazanNombrandoAmbosArchivos() {
        Report report = load(folders -> {
            copy(folders, "pages", "chispa", "candil", json -> { });
            copy(folders, "pages", "chispa", "rocio", json -> json.addProperty("index", 1000));
            file(folders, "missions", "la_maleza_que_respira").getAsJsonArray("outcomes").get(1).getAsJsonObject()
                    .addProperty("reward_page", "codecinis:chispa");
        });
        String error = only(report.errors().stream().filter(e -> e.contains("index")).toList());
        assertTrue(error.contains("pages/candil.json") && error.contains("pages/chispa.json"), error);
        assertNull(catalog.pages.get(id("chispa")));
        assertNull(catalog.pages.get(id("candil")));
        assertNotNull(catalog.pages.get(id("rocio")), "Las demás páginas siguen cargadas");
        assertNull(catalog.missions.get(id("la_maleza_que_respira")), "La misión que premiaba con esa página sale");
    }

    @Test
    void lasPaginasDeLosBordesSonValidas() {
        for (int index : new int[] {0, 254, 255, 256, 1023}) {
            Report report = load(folders -> file(folders, "pages", "chispa").addProperty("index", index));
            assertEquals(List.of(), report.errors(), "index " + index);
            assertEquals(index, catalog.pages.get(id("chispa")).index());
        }
    }

    // Punto 2
    @Test
    void unCampoDesconocidoSeAvisaConArchivoYNombre() {
        Report report = load(folders -> {
            file(folders, "pages", "chispa").addProperty("pilar", "virtud");
            file(folders, "pages", "chispa").getAsJsonArray("sources").get(0).getAsJsonObject()
                    .addProperty("marca", "barro");
        });
        assertEquals(List.of(), report.errors());
        assertEquals(2, report.warnings().size(), report.warnings().toString());
        String all = String.join("\n", report.warnings());
        assertTrue(report.warnings().stream().allMatch(w -> w.startsWith("pages/chispa.json: campo desconocido")), all);
        assertTrue(all.contains("«pilar»") && all.contains("«sources[0].marca»"), all);
        assertNotNull(catalog.pages.get(id("chispa")), "Un campo de más no rechaza el archivo");
    }

    @Test
    void unCampoOpcionalConSuValorPorDefectoNoEsDesconocido() {
        Report report = load(folders -> file(folders, "pages", "chispa").addProperty("fragments", 1));
        assertEquals(List.of(), report.warnings());
    }

    // Punto 3
    @Test
    void unHechoFueraDeLaListaSeRechaza() {
        Report report = load(folders ->
                file(folders, "mind/meanings", "retirada_a_tiempo").addProperty("fact", "huye_del_combate"));
        String error = only(report.errors());
        assertTrue(error.contains("mind/meanings/retirada_a_tiempo.json") && error.contains("«huye_del_combate»"),
                error);
        assertNull(catalog.meanings.get(id("retirada_a_tiempo")));
        String warning = only(report.warnings());
        assertTrue(warning.contains("mind/lines/primeros_dias.json") && warning.contains("«prudencia»"), warning);
        assertNotNull(catalog.lines.get(id("primeros_dias")), "Una frase huérfana no tira el archivo de frases");
    }

    @Test
    void unaMarcaMalEscritaSeRechazaAunqueSuFamiliaExista() {
        // «lacks» con una marca que nunca existirá se cumpliría siempre: sería un juicio de crueldad injusto.
        Report report = load(folders -> file(folders, "mind/meanings", "matanza_sin_motivo")
                .getAsJsonObject("when").add("lacks", JsonParser.parseString("[\"despues.recoge_carn\"]")));
        assertTrue(report.errors().stream().anyMatch(e -> e.contains("matanza_sin_motivo.json")
                && e.contains("«despues.recoge_carn»")), report.errors().toString());
    }

    @Test
    void unaFamiliaAbiertaAceptaNombresNuevosYUnNumeroDesconocidoNo() {
        Report report = load(folders -> {
            JsonObject reply = file(folders, "dialogue", "lobo").getAsJsonArray("replies").get(1).getAsJsonObject();
            reply.getAsJsonObject("when").add("has", JsonParser.parseString("[\"amenaza.devoraluces\"]"));
            file(folders, "mind/meanings", "caza_por_hambre").getAsJsonObject("when")
                    .add("range", JsonParser.parseString("{\"ambre\": {\"max\": 12}}"));
        });
        assertTrue(only(report.errors()).contains("«ambre»"), report.errors().toString());
        assertNotNull(catalog.dialogues.get(id("lobo")));
    }

    @Test
    void ampliarElVocabularioEsAgregarUnArchivo() {
        Report report = load(folders -> {
            folders.get("vocabulary").put(id("etapa_2"),
                    JsonParser.parseString("{\"facts\": {\"cose_pagina\": \"Cosió una página\"}}"));
            file(folders, "mind/meanings", "retirada_a_tiempo").addProperty("fact", "cose_pagina");
        });
        assertEquals(List.of(), report.errors());
    }

    @Test
    void lasReferenciasAOtrosArchivosDebenExistir() {
        Report report = load(folders -> {
            file(folders, "rituals", "alambique_de_campo").addProperty("archetype", "codecinis:gran_alkimista");
            file(folders, "missions", "la_maleza_que_respira").getAsJsonArray("outcomes").get(0).getAsJsonObject()
                    .addProperty("meaning", "codecinis:no_existe");
            file(folders, "mind/lines", "primeros_dias").getAsJsonArray("lines").get(1).getAsJsonObject()
                    .addProperty("meaning", "crueldat");
            file(folders, "archetypes", "gran_alquimista").getAsJsonObject("originEcho").add("from",
                    JsonParser.parseString("{\"codecinis:vigia\": " + file(folders, "archetypes", "gran_alquimista")
                            .getAsJsonObject("originEcho").get("any") + "}"));
        });
        String all = String.join("\n", report.errors());
        assertTrue(all.contains("archetypes/gran_alquimista.json") && all.contains("«codecinis:vigia»"), all);
        assertTrue(all.contains("rituals/alambique_de_campo.json"), all);
        assertTrue(all.contains("missions/la_maleza_que_respira.json") && all.contains("«codecinis:no_existe»"), all);
        assertEquals(3, report.errors().size(), all);
        String warning = only(report.warnings());
        assertTrue(warning.contains("mind/lines/primeros_dias.json") && warning.contains("«crueldat»"), warning);
    }

    @Test
    void unEcoPuedeCitarAUnaClaseQueExiste() {
        Report report = load(folders -> {
            copy(folders, "archetypes", "gran_alquimista", "arquitecto_del_sello", json -> {
                json.addProperty("number", 3);
                json.getAsJsonObject("essence").addProperty("verb", "escribir_una_ley");
                json.getAsJsonObject("originEcho").add("from", JsonParser.parseString(
                        "{\"codecinis:gran_alquimista\": " + json.getAsJsonObject("originEcho").get("any") + "}"));
            });
        });
        assertEquals(List.of(), report.errors());
        assertEquals(1, catalog.archetypes.get(id("arquitecto_del_sello")).originEcho().from().size());
    }

    @Test
    void dosClasesNoPuedenCompartirEsenciaNiNumero() {
        Report sameVerb = load(folders ->
                copy(folders, "archetypes", "gran_alquimista", "otra", json -> json.addProperty("number", 3)));
        String error = only(sameVerb.errors());
        assertTrue(error.contains("essence.verb") && error.contains("archetypes/otra.json")
                && error.contains("archetypes/gran_alquimista.json"), error);

        Report sameNumber = load(folders -> copy(folders, "archetypes", "gran_alquimista", "otra",
                json -> json.getAsJsonObject("essence").addProperty("verb", "otra_cosa")));
        assertTrue(sameNumber.errors().get(0).contains("number repetido"), sameNumber.errors().toString());
        assertNull(catalog.archetypes.get(id("gran_alquimista")));
    }

    @Test
    void elTipoDeUnaClaseNoDependeDeSuNumero() {
        Report report = load(folders -> {
            file(folders, "archetypes", "gran_alquimista").addProperty("number", 40);
            copy(folders, "archetypes", "gran_alquimista", "otra", json -> {
                json.addProperty("number", 127);
                json.addProperty("kind", "oculta");
                json.getAsJsonObject("essence").addProperty("verb", "otra_cosa");
            });
        });
        assertEquals(List.of(), report.errors());
        assertEquals(40, catalog.archetypes.get(id("gran_alquimista")).number());
        assertEquals(127, catalog.archetypes.get(id("otra")).number());
    }

    @Test
    void dosRitualesConLaMismaCombinacionSeRechazan() {
        String shape = "{\"id\": \"codecinis:%s\", \"archetype\": \"codecinis:gran_alquimista\","
                + " \"reactants\": [%s], \"offering\": \"%s\"}";
        Report report = load(folders -> {
            Map<ResourceLocation, JsonElement> rituals = folders.get("rituals");
            rituals.put(id("uno"), JsonParser.parseString(shape.formatted("uno", "\"alquimia\", \"oficio\"", "minecraft:gunpowder")));
            rituals.put(id("dos"), JsonParser.parseString(shape.formatted("dos", "\"oficio\", \"alquimia\"", "minecraft:gunpowder")));
            rituals.put(id("tres"), JsonParser.parseString(shape.formatted("tres", "\"alquimia\", \"oficio\"", "minecraft:copper_ingot")));
        });
        String error = only(report.errors());
        assertTrue(error.contains("rituals/dos.json") && error.contains("rituals/uno.json"), error);
        assertNotNull(catalog.rituals.get(id("tres")), "Una ofrenda distinta los separa");
    }

    // Punto 4, al cargar
    @Test
    void dosReglasQuePuedenEmpatarSeAvisanAlCargar() {
        Report report = load(folders -> copy(folders, "mind/meanings", "retirada_a_tiempo", "retirada_de_noche",
                json -> json.add("when", JsonParser.parseString("{\"has\": [\"de_noche\"]}"))));
        String warning = only(report.warnings());
        assertTrue(warning.contains("retirada_a_tiempo.json") && warning.contains("retirada_de_noche.json")
                && warning.contains("priority"), warning);

        Report fixed = load(folders -> copy(folders, "mind/meanings", "retirada_a_tiempo", "retirada_de_noche", json -> {
            json.add("when", JsonParser.parseString("{\"has\": [\"de_noche\"]}"));
            json.addProperty("priority", 5);
        }));
        assertEquals(List.of(), fixed.warnings());
    }

    @Test
    void lasFrasesConNombreSeRevisan() {
        Report unknown = load(folders -> file(folders, "mind/lines", "mentor").getAsJsonArray("lines").get(0).getAsJsonObject()
                .addProperty("moment", "el_libro_se_abre_solo"));
        String error = only(unknown.errors());
        assertTrue(error.contains("mind/lines/mentor.json") && error.contains("«el_libro_se_abre_solo»"), error);
        assertNull(catalog.lines.get(id("mentor")));

        Report unnumbered = load(folders -> file(folders, "mind/lines", "mentor").getAsJsonArray("lines").get(0).getAsJsonObject()
                .addProperty("key", "mentor_guia_99"));
        error = only(unnumbered.errors());
        assertTrue(error.contains("«mentor_guia_99»") && error.contains("codecinis_numeros.json"), error);

        Report twice = load(folders -> file(folders, "mind/lines", "desconfianza").getAsJsonArray("lines").get(0).getAsJsonObject()
                .addProperty("key", "mentor_guia_01"));
        error = only(twice.errors());
        assertTrue(error.contains("mind/lines/desconfianza.json") && error.contains("mind/lines/mentor.json")
                && error.contains("«mentor_guia_01»"), error);

        rejected("Una frase sin texto solo vale como casilla de la desconfianza", "mind/lines", "mentor",
                json -> json.getAsJsonArray("lines").get(0).getAsJsonObject().remove("text"));
        rejected("Una casilla necesita su nombre", "mind/lines", "desconfianza",
                json -> json.getAsJsonArray("lines").get(0).getAsJsonObject().remove("key"));
        Report filled = load(folders -> file(folders, "mind/lines", "desconfianza").getAsJsonArray("lines").get(0).getAsJsonObject()
                .addProperty("text", "Texto de prueba, solo para comprobar que la casilla acepta un texto."));
        assertEquals(List.of(), filled.errors(), "Para llenar una casilla basta pegar su texto");
        assertEquals(List.of(), filled.warnings());

        // Las preguntas y lo que el libro dice cada vez (los gestos de los animales).
        rejected("Una pregunta trae tres respuestas, ni más ni menos", "mind/lines", "desconfianza",
                json -> json.getAsJsonArray("lines").get(7).getAsJsonObject().getAsJsonArray("answers").remove(0));
        rejected("Una pregunta es de una etapa", "mind/lines", "mentor", json -> json.getAsJsonArray("lines").get(0).getAsJsonObject()
                .add("answers", ShippedJson.files("mind/lines").get(id("desconfianza")).getAsJsonObject().getAsJsonArray("lines").get(7)
                        .getAsJsonObject().get("answers").deepCopy()));
        rejected("Lo que se dice cada vez no es de una etapa", "mind/lines", "gestos",
                json -> json.getAsJsonArray("lines").get(0).getAsJsonObject().addProperty("stage", "cerrado"));
        Report sameOrder = load(folders -> file(folders, "mind/lines", "desconfianza").getAsJsonArray("lines").get(8).getAsJsonObject()
                .addProperty("order", 1));
        error = only(sameOrder.errors());
        assertTrue(error.contains("dos preguntas con order 1"), error);
        Report noNumber = load(folders -> file(folders, "mind/lines", "gestos").getAsJsonArray("lines").get(0).getAsJsonObject()
                .remove("note"));
        error = only(noNumber.errors());
        assertTrue(error.contains("«gesto_grune_seco»") && error.contains("codecinis_numeros.json"),
                "Sin note, una frase con nombre necesita número: " + error);
    }

    @Test
    void losErroresDeFormaSeDetectan() {
        rejected("Un campo opcional mal escrito no pasa en silencio",
                "pages", "chispa", json -> json.addProperty("cost", "ocho"));
        rejected("Un conjuro sin margen", "pages", "chispa", json -> json.remove("margin"));
        rejected("No hay páginas después de la 1.023", "pages", "chispa", json -> json.addProperty("index", 1024));
        rejected("Ni antes de la 0", "pages", "chispa", json -> json.addProperty("index", -1));
        rejected("El id debe coincidir con el archivo", "pages", "chispa", json -> json.addProperty("id", "codecinis:chipsa"));
        rejected("Una clase pura no puede tener dos pilares", "archetypes", "gran_alquimista",
                json -> json.add("pillars", JsonParser.parseString("[\"alquimia\", \"oficio\"]")));
        rejected("No hay clases después de la 127", "archetypes", "gran_alquimista",
                json -> json.addProperty("number", 128));
        rejected("Mirar el después exige esperar", "mind/meanings", "caza_por_hambre", json -> json.remove("wait"));
        rejected("Una frase de más de 140 caracteres", "mind/lines", "primeros_dias",
                json -> json.getAsJsonArray("lines").get(0).getAsJsonObject().addProperty("text", "a".repeat(141)));
        rejected("Una variable que no existe", "mind/lines", "primeros_dias",
                json -> json.getAsJsonArray("lines").get(0).getAsJsonObject().addProperty("text", "Hola, {jugador}."));
        rejected("Un bloque demasiado lejos del Pedestal", "rituals", "alambique_de_campo",
                json -> json.getAsJsonArray("pattern").get(0).getAsJsonObject()
                        .add("at", JsonParser.parseString("[9, 0, 0]")));
    }

    private void rejected(String why, String folder, String name, Consumer<JsonObject> damage) {
        Report report = load(folders -> damage.accept(file(folders, folder, name)));
        assertTrue(report.errors().stream().anyMatch(e -> e.startsWith(folder + "/" + name + ".json: archivo rechazado")),
                why + ": " + report.errors());
    }
}
