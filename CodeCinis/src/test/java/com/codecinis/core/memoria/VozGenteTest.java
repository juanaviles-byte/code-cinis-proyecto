package com.codecinis.core.memoria;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.aldeas.Rasgo;
import com.codecinis.core.memoria.Voz.*;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** La gente habla en primera persona, y todo lo que puede decir esta escrito en los dos idiomas. */
class VozGenteTest {
    private static JsonObject idioma(String s) throws Exception { return JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/codecinis/lang/" + s + ".json"))).getAsJsonObject(); }
    @Test void todoLoQueDiceEstaEscrito() throws Exception {
        Set<String> s = new TreeSet<>(); for (Rasgo r : Rasgo.values()) for (String rol : List.of("guardia", "abuelo")) for (String que : Voz.sabe()) for (List<String> vida : List.of(List.<String>of(), List.of("perdio_pareja:Ana", "sobrevivio_ataque"), List.of("paso_hambre", "fue_guardia", "perdio_hijo"), List.of("fue_viajera", "estuvo_enfermo", "espera_a_alguien", "pelea_familia", "golpe_jugador", "lo_ayudo_jugador", "vino_de:taiga"))) for (int k = 0; k < 16; k++)
            { List<Frase> l = Voz.cuenta(new Boca(rol, List.of(r.clave, "tierna"), vida), que, (k & 1) > 0, (k & 2) > 0, (k & 4) > 0, (k & 8) > 0 ? "Ana" : "", List.of("a", "b", "c"), k); assertTrue(l.size() >= 2 && l.size() <= 3, que + l); l.forEach(f -> s.add(f.clave())); }
        for (Rasgo r : Rasgo.values()) for (String f : List.of("", "confianza", "temor", "respeto", "deuda", "autonomia")) for (boolean m : new boolean[] {true, false}) s.add(Voz.siente(new Boca("", List.of(r.clave), List.of()), f, m).clave());
        for (String rol : List.of("guardia", "viajera")) for (String q : List.of("vacio", "rescate")) for (String d : List.of("", ".despues", ".despues.v")) s.add(Voz.puerta("codecinis.cronica.n." + q + d, rol).clave()); for (String q : List.of("vacio", "rescate")) { s.add(Voz.puerta("codecinis.cronica.n.propio." + q, "aprendiz").clave()); s.add(Voz.puerta("codecinis.cronica.n.otro." + q, "").clave()); }
        for (String i : List.of("es_es", "en_us")) { JsonObject d = idioma(i); List<String> no = s.stream().filter(k -> !d.has(k)).toList(); assertEquals(List.of(), no, i); } assertTrue(s.size() > 120, "" + s.size());
    }
    @Test void nadieHablaComoNarrador() throws Exception {
        for (var e : idioma("es_es").entrySet()) if (e.getKey().startsWith("codecinis.voz.") || e.getKey().startsWith("codecinis.vecino.porque.")) assertFalse(e.getValue().getAsString().matches("^(Recuerda|Confía en ti|No confía|Te tiene|Te respeta|Siente que|Duda de|Hace solo|Todavía no tiene).*"), e.getKey());
    }
    @Test void suVidaSaleCuandoLeToca() {
        Boca b = new Boca("guardia", List.of("austera"), List.of("sobrevivio_ataque")); assertEquals("codecinis.voz.vida.sobrevivio_ataque", Voz.cuenta(b, "paso_abierto", true, false, false, "", List.of("", "", ""), 0).get(2).clave()); assertEquals("codecinis.voz.queda.bien.austera", Voz.cuenta(b, "mundo_trato", true, false, false, "", List.of("", "", ""), 0).get(2).clave());
        assertEquals("codecinis.voz.h.aldeano_golpeado.mi", Voz.cuenta(b, "aldeano_golpeado", true, true, false, "", List.of("", "", ""), 0).get(0).clave());
    }
}
