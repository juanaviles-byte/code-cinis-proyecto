package com.codecinis.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.codecinis.core.data.Catalog;
import com.codecinis.core.data.MissionDef;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Los textos de las misiones 1 y 2 son los de la historia, letra por letra, y sus desenlaces llevan sus identificadores. */
class MissionTextsTest {
    private static String story;
    private static final Catalog CATALOG = new Catalog();

    @BeforeAll
    static void read() throws IOException {
        story = Files.readString(Path.of("docs/code-cinis-historia-druidica.md"), StandardCharsets.UTF_8);
        CATALOG.load(ShippedJson::files);
    }

    private static MissionDef mission(String name) {
        MissionDef def = CATALOG.missions.get(ResourceLocation.fromNamespaceAndPath("codecinis", name));
        assertNotNull(def, "Falta la misión " + name);
        return def;
    }

    private static void literal(MissionDef def) {
        List<String> texts = new ArrayList<>(List.of(def.start().text()));
        def.trail().forEach(step -> texts.add(step.text()));
        def.outcomes().forEach(outcome -> texts.add(outcome.text()));
        for (String text : texts) {
            assertTrue(story.contains(text), "Este texto no está tal cual en la historia: " + text);
        }
        def.outcomes().forEach(outcome -> assertTrue(story.contains("`" + outcome.key() + "`"),
                "El desenlace " + outcome.key() + " no lleva el identificador de la historia"));
    }

    @Test
    void laManoQueEstalloEsLiteral() {
        MissionDef def = mission("la_mano_que_estallo");
        literal(def);
        assertEquals(MissionDef.Type.HUELLA, def.type());
        assertEquals(4, def.trail().size());
        assertEquals(List.of("la_mano_que_estallo_quedarse", "la_mano_que_estallo_alejarse", "la_mano_que_estallo_recoger"),
                def.outcomes().stream().map(MissionDef.Outcome::key).toList(), "El orden decide el número con que se guarda");
        // Lo que el libro anota va entre comillas en la historia.
        assertTrue(story.contains("«" + def.start().text() + "»"));
        assertTrue(story.contains("«" + def.trail().get(3).text() + "»"));
        def.outcomes().forEach(outcome -> assertTrue(story.contains("«" + outcome.text() + "»")));
    }

    @Test
    void laMalezaQueRespiraEsLiteral() {
        MissionDef def = mission("la_maleza_que_respira");
        literal(def);
        assertEquals(MissionDef.Type.RUMOR, def.type());
        assertEquals(4, def.trail().size());
        assertEquals(List.of("la_maleza_que_respira_quemar", "la_maleza_que_respira_sanar", "la_maleza_que_respira_sembrar"),
                def.outcomes().stream().map(MissionDef.Outcome::key).toList(), "El orden decide el número con que se guarda");
        assertTrue(story.contains("«" + def.start().text() + "»"));
        def.outcomes().forEach(outcome -> assertTrue(story.contains("«" + outcome.text() + "»")));
        assertTrue(def.trail().get(3).silent(), "El último paso describe la trampa en tercera persona: el libro no lo dice");
        assertFalse(def.trail().get(0).silent());
    }

    @Test
    void ningunaMisionPremiaTodaviaConUnaPaginaQueNoExiste() {
        for (String name : List.of("la_mano_que_estallo", "la_maleza_que_respira")) {
            mission(name).outcomes().forEach(outcome -> assertTrue(outcome.rewardPage().isEmpty(),
                    "Rocío y Raíz viven en otra rama: la misión las busca por su nombre al terminar"));
        }
        assertEquals("rocio", Missions.FIRST_PAGE.getPath());
        assertEquals("raiz", Missions.SECOND_PAGE.getPath());
    }
}
