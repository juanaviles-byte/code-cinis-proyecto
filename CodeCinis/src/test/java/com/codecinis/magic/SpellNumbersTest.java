package com.codecinis.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.codecinis.core.data.PageDef;
import com.codecinis.core.data.PageDef.Margin;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Los números de los conjuros salen de la simulación, no de una corazonada: lo que usa el mod debe ser lo mismo que está
 * escrito en {@code tools/equilibrio/conjuros.json}, que es lo que se simuló.
 */
class SpellNumbersTest {
    private static JsonObject simulated(String spell) throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of("tools/equilibrio/conjuros.json"))) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject(spell);
        }
    }

    /** Lo que gasta esa página, como está escrito en el mod. */
    private static int cost(String page) {
        return ShippedJson.files("pages").get(ResourceLocation.fromNamespaceAndPath("codecinis", page)).getAsJsonObject().get("cost").getAsInt();
    }

    private static double number(JsonObject json, String name) {
        return json.get(name).getAsDouble();
    }

    @Test
    void alientoDeBrasaUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("aliento_de_brasa");
        assertEquals(number(json, "costo"), cost("aliento_de_brasa"));
        assertEquals(number(json, "espera"), EmberBreath.WAIT);
        assertEquals(number(json, "alcance"), EmberBreath.RANGE);
        assertEquals(number(json, "abanico_grados"), EmberBreath.ARC);
        assertEquals(number(json, "dano"), EmberBreath.DAMAGE);
        assertEquals(number(json, "arde_segundos"), EmberBreath.BURN_SECONDS);
        assertEquals(number(json, "blancos"), EmberBreath.TARGETS);
    }

    @Test
    void rocioUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("rocio");
        assertEquals(number(json, "costo"), cost("rocio"));
        assertEquals(number(json, "dura"), Dew.DURATION);
        assertEquals(number(json, "cada"), Dew.EVERY);
        assertEquals(number(json, "vida"), Dew.HEAL);
    }

    @Test
    void raizUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("raiz");
        assertEquals(number(json, "costo"), cost("raiz"));
        assertEquals(number(json, "espera"), Root.WAIT);
        assertEquals(number(json, "largo"), Root.LENGTH);
        assertEquals(number(json, "ancho"), Root.WIDTH);
        assertEquals(number(json, "emerge"), Root.EMERGE);
        assertEquals(number(json, "sujeta"), Root.HOLD);
        assertEquals(number(json, "descanso"), Root.REST);
        assertEquals(number(json, "blancos"), Root.TARGETS);
    }

    @Test
    void vahoUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("vaho");
        assertEquals(number(json, "costo"), cost("vaho"));
        assertEquals(number(json, "dura"), Mist.DURATION);
        assertEquals(number(json, "radio"), Mist.RADIUS);
        assertEquals(number(json, "vista"), Mist.SIGHT);
    }

    @Test
    void broteUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("brote");
        assertEquals(number(json, "costo"), cost("brote"));
        assertEquals(number(json, "espera"), Sprout.WAIT);
        assertEquals(number(json, "alcance"), Sprout.RANGE);
        assertEquals(number(json, "radio"), Sprout.RADIUS);
        assertEquals(number(json, "pasos_por_dia"), Sprout.STEPS_PER_DAY);
    }

    @Test
    void llamadoUsaLosNumerosSimulados() throws IOException {
        JsonObject json = simulated("llamado");
        assertEquals(number(json, "costo"), cost("llamado"));
        assertEquals(number(json, "espera"), Call.WAIT);
        assertEquals(number(json, "radio"), Call.RADIUS);
        assertEquals(number(json, "animales"), Call.ANIMALS);
    }

    /** El abanico de Aliento de Brasa: delante y cerca sí; detrás, lejos o demasiado al costado, no. */
    @Test
    void elAbanicoAlcanzaSoloDelanteYCerca() {
        double range = EmberBreath.RANGE;
        float arc = EmberBreath.ARC;
        assertTrue(EmberBreath.inFan(0, 3, 0, 1, range, arc, 0.6), "Justo delante, a tres bloques");
        assertFalse(EmberBreath.inFan(0, -3, 0, 1, range, arc, 0.6), "Detrás");
        assertFalse(EmberBreath.inFan(0, 7, 0, 1, range, arc, 0.6), "A siete bloques");
        assertTrue(EmberBreath.inFan(0, 4.7, 0, 1, range, arc, 0.6), "Basta con que le toque el borde del cuerpo");
        assertFalse(EmberBreath.inFan(0, 4.9, 0, 1, range, arc, 0.6), "Un poco más allá ya no");
        double inside = Math.toRadians(48);
        double outside = Math.toRadians(52);
        assertTrue(EmberBreath.inFan(Math.sin(inside) * 3, Math.cos(inside) * 3, 0, 1, range, arc, 0.6), "A 48 grados del frente");
        assertFalse(EmberBreath.inFan(Math.sin(outside) * 3, Math.cos(outside) * 3, 0, 1, range, arc, 0.6), "A 52 grados del frente");
        assertTrue(EmberBreath.inFan(Math.sin(outside) * 3, Math.cos(outside) * 3, 0, 1, range, arc * 1.5F, 0.6), "Con «ancho» enfrente sí");
        assertTrue(EmberBreath.inFan(0.2, -0.3, 0, 1, range, arc, 0.6), "Pegado a los pies, aunque esté detrás");
    }

    /** La nube de Vaho se hincha despacio: empieza chica y llega a su radio en un segundo y medio. */
    @Test
    void laNubeSeHinchaDespacio() {
        assertEquals(1, Mist.swollen(Mist.RADIUS, 0));
        assertEquals(2.5, Mist.swollen(Mist.RADIUS, 15));
        assertEquals(Mist.RADIUS, Mist.swollen(Mist.RADIUS, 30));
        assertEquals(Mist.RADIUS, Mist.swollen(Mist.RADIUS, 200));
    }

    /** Lo que cambia la página de enfrente: estira el alcance, o le rebaja el costo si su margen no le sirve a ese conjuro. */
    @Test
    void elMargenDeEnfrenteEstiraORebaja() {
        assertEquals(1.5, Spells.stretch(Optional.of(Margin.LEJOS), Spells.Force.NORMAL, Margin.LEJOS));
        assertEquals(1, Spells.stretch(Optional.of(Margin.ANCHO), Spells.Force.NORMAL, Margin.LEJOS));
        assertEquals(1, Spells.stretch(Optional.empty(), Spells.Force.NORMAL, Margin.LEJOS));
        assertEquals(2, Spells.stretch(Optional.of(Margin.LEJOS), Spells.Force.FULL, Margin.LEJOS));
        assertEquals(0.5, Spells.stretch(Optional.of(Margin.LEJOS), Spells.Force.WEAK, Margin.LEJOS));
        PageDef breath = page("aliento_de_brasa");
        PageDef spark = page("chispa");
        assertEquals(12, Spells.cost(breath, Optional.empty()));
        assertEquals(12, Spells.cost(breath, Optional.of(Margin.LEJOS)), "«Lejos» le sirve: llega más lejos");
        // La rebaja por un margen que no sirve está apagada (USELESS_MARGIN_PERCENT en 100): nadie gasta menos todavía.
        assertEquals(12 * Spells.USELESS_MARGIN_PERCENT / 100, Spells.cost(breath, Optional.of(Margin.ECO)), "«Eco» no le sirve");
        assertEquals(5, Spells.cost(spark, Optional.of(Margin.DOBLE)), "Chispa con Candil enfrente gasta lo de siempre");
        assertEquals(5, Spells.cost(spark, Optional.of(Margin.ANCHO)), "Chispa gasta 5 con cualquier página enfrente: es lo aprobado");
    }

    private static PageDef page(String name) {
        return PageDef.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,
                ShippedJson.files("pages").get(ResourceLocation.fromNamespaceAndPath("codecinis", name))).getOrThrow(false, error -> { });
    }

    /** Las seis páginas de la historia druídica tienen el margen que les da el manifiesto y números de página seguidos. */
    @Test
    void lasPaginasTienenSuMargenYSuNumero() {
        String[][] pages = {{"aliento_de_brasa", "ancho"}, {"rocio", "para_otro"}, {"raiz", "doble"}, {"vaho", "ancho"}, {"brote", "ancho"},
                {"llamado", "para_otro"}};
        for (int i = 0; i < pages.length; i++) {
            JsonObject page = ShippedJson.files("pages").get(ResourceLocation.fromNamespaceAndPath("codecinis", pages[i][0])).getAsJsonObject();
            assertEquals(pages[i][1], page.get("margin").getAsString(), pages[i][0]);
            assertEquals(i + 2, page.get("index").getAsInt(), pages[i][0]);
            assertEquals("codecinis:" + pages[i][0], page.get("effect").getAsString());
        }
    }

    /** La clase que se prueba desde el Muestrario guarda siempre 12 de Brasa frente a los conjuros básicos, y nadie más. */
    @org.junit.jupiter.api.Test
    void losConjurosBasicosDejanBrasaParaLlamarEnLaClaseNueva() {
        int clase = com.codecinis.soberano.ClaseDePrueba.NUMERO;
        org.junit.jupiter.api.Assertions.assertEquals(12, Spells.reserve(clase, Spells.SPARK));
        org.junit.jupiter.api.Assertions.assertEquals(12, Spells.reserve(clase, Spells.CANDLE));
        org.junit.jupiter.api.Assertions.assertEquals(12, Spells.reserve(clase, Spells.EMBER_BREATH));
        org.junit.jupiter.api.Assertions.assertEquals(0, Spells.reserve(2, Spells.SPARK));
        org.junit.jupiter.api.Assertions.assertEquals(0, Spells.reserve(clase, null));
        org.junit.jupiter.api.Assertions.assertEquals(88, Spells.usable(100, 12));
        org.junit.jupiter.api.Assertions.assertEquals(0, Spells.usable(9, 12));
    }
}
