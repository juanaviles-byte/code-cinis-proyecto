package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class SecretsTest {
    private static final String LIST = """
            {"secretos": [
              {"que": "objeto", "id": "prueba:llave", "hasta": {"pagina": "codecinis:candil"}},
              {"que": "bloque", "id": "prueba:altar", "hasta": {"clase": 7}},
              {"que": "criatura", "id": "prueba:sombra"},
              {"que": "no existe", "id": "prueba:roto"}
            ]}""";

    private static List<Secrets.Entry> list() {
        return Secrets.read(JsonParser.parseString(LIST).getAsJsonObject());
    }

    @Test
    void unaEntradaMalEscritaSeSaltaYLasDemasSiguenOcultas() {
        assertEquals(3, list().size());
        // La que se saltó queda a la vista: por eso se puede saber cuál es, y la lista del juego no puede traer ninguna.
        List<String> bad = Secrets.badEntries(JsonParser.parseString(LIST).getAsJsonObject());
        assertEquals(1, bad.size());
        assertTrue(bad.get(0).contains("prueba:roto"));
    }

    @Test
    void quienNoHaDescubiertoNadaNoVeNinguna() {
        assertEquals(3, Secrets.hiddenFor(list(), page -> false, -1).size());
    }

    @Test
    void cadaCosaSeRevelaSoloConLoSuyo() {
        ResourceLocation candil = ResourceLocation.fromNamespaceAndPath("codecinis", "candil");
        List<Secrets.Entry> conPagina = Secrets.hiddenFor(list(), candil::equals, -1);
        assertEquals(2, conPagina.size());
        assertTrue(conPagina.stream().noneMatch(entry -> entry.id().getPath().equals("llave")));
        List<Secrets.Entry> conClase = Secrets.hiddenFor(list(), page -> false, 7);
        assertTrue(conClase.stream().noneMatch(entry -> entry.id().getPath().equals("altar")));
        // Lo que no dice cómo se revela sigue oculto para todos.
        assertTrue(Secrets.hiddenFor(list(), page -> true, 7).stream().anyMatch(entry -> entry.id().getPath().equals("sombra")));
    }

    @Test
    void elSeptimoPilarSeLlamaOficioYElNombreAntiguoSeSigueLeyendo() {
        assertEquals("oficio", Pillar.key("naturaleza"));
        assertEquals("oficio", Pillar.key("oficio"));
        assertEquals("temple", Pillar.key("temple"));
        assertEquals("oficio", Pillar.OFICIO.getSerializedName());
    }

    @Test
    void laListaDelJuegoSeLeeYCadaClaseVeSoloLoSuyo() throws Exception {
        try (Reader reader = new InputStreamReader(SecretsTest.class.getResourceAsStream("/data/codecinis/secretos.json"), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals(List.of(), Secrets.badEntries(json), "La lista del juego trae una entrada mal escrita: esa cosa quedaría a la vista");
            List<Secrets.Entry> listed = Secrets.read(json);
            // Cada clase cerrada ve solo lo suyo. Las cuentas salen de la lista: agregar un secreto no obliga a tocar esta prueba.
            int[] cerradas = java.util.stream.IntStream.concat(java.util.stream.IntStream.rangeClosed(25, 39), java.util.stream.IntStream.of(41, 42, 44)).toArray();
            for (int clase : cerradas) {
                assertTrue(listed.stream().anyMatch(entry -> entry.archetype() == clase && entry.id().getPath().equals("mano_" + clase)), "Falta el objeto de mano de la clase " + clase);
                long suyas = listed.stream().filter(entry -> entry.archetype() == clase).count();
                assertEquals(listed.size() - suyas, Secrets.hiddenFor(listed, page -> false, clase).size(), "La clase " + clase + " ve algo que no es suyo");
            }
            // Desde la 13 hay cosas que se muestran al tener una página. Sin esa página, a quien no es de una clase cerrada le siguen
            // todas ocultas; con todas las páginas, solo se le muestran las que dicen página.
            long porPagina = listed.stream().filter(entry -> entry.page() != null).count();
            assertEquals(listed.size(), Secrets.hiddenFor(listed, page -> false, 2).size(), "A una clase que no es de las cerradas le siguen todas ocultas");
            assertEquals(listed.size() - porPagina, Secrets.hiddenFor(listed, page -> true, 2).size(), "Con todas las páginas, a una clase que no es de las cerradas solo se le muestra lo que dice página");
            assertTrue(listed.stream().noneMatch(entry -> entry.page() != null && entry.archetype() >= 0), "Algo de una clase cerrada se muestra también por página");
            assertEquals(listed.size(), Secrets.hiddenFor(listed, page -> false, -1).size(), "A quien no tiene clase le siguen todas ocultas");
            assertEquals(listed.size() - porPagina, Secrets.hiddenFor(listed, page -> true, -1).size(), "Con todas las páginas, a quien no tiene clase solo se le muestra lo que dice página");
            // Lo que no es de ninguna clase cerrada ni dice página no se le revela a nadie.
            for (Secrets.Entry entry : listed) {
                boolean deCerrada = java.util.Arrays.stream(cerradas).anyMatch(clase -> clase == entry.archetype());
                if (!deCerrada && entry.page() == null) {
                    for (int clase = -1; clase <= 44; clase++) {
                        assertTrue(Secrets.hiddenFor(listed, page -> true, clase).contains(entry), "Se le muestra a la clase " + clase + ": " + entry.id());
                    }
                }
            }
        }
    }
}
