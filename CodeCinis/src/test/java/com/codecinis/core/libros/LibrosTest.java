package com.codecinis.core.libros;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.libros.Libros.*;
import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class LibrosTest {
    private static JsonObject idioma(String n) throws Exception { return JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/codecinis/lang/" + n + ".json"), StandardCharsets.UTF_8)).getAsJsonObject(); }

    @Test void cadaUnoTieneSuTextoEnLosDosIdiomas() throws Exception {
        assertEquals(89, Libros.todos().size());
        for (String n : List.of("es_es", "en_us")) { JsonObject d = idioma(n); for (Libro l : Libros.todos()) { List<String> k = new ArrayList<>(List.of(l.clave() + ".titulo", l.clave() + ".autor", l.clave() + ".margen")); if (l.saber()) k.add(l.clave() + ".saber"); for (int i = 0; i < l.partes(); i++) { k.add(l.texto(i)); k.add(l.autor(i)); if (l.partes() > 1) k.add(l.clave() + ".parte." + (i + 1)); } for (String s : k) assertTrue(d.has(s) && !d.get(s).getAsString().isBlank(), n + " " + s); assertTrue(d.has("codecinis.cuaderno.libros." + l.clase())); } }
    }
    @Test void ningunTextoTraeUnSignoQueElJuegoLeaComoDato() throws Exception { for (String n : List.of("es_es", "en_us")) for (var e : idioma(n).entrySet()) if (Libros.todos().stream().anyMatch(l -> e.getKey().startsWith(l.clave() + "."))) assertFalse(e.getValue().getAsString().contains("%") || e.getValue().getAsString().contains("*"), e.getKey()); }
    @Test void seNombranEnLosDosSentidos() { for (Libro l : Libros.todos()) { for (int n : l.junta()) assertTrue(Libros.de(n).junta().contains(l.num()), l.id()); for (int n : l.choca()) assertTrue(Libros.de(n).choca().contains(l.num()), l.id()); } }
    @Test void losNumerosReservadosNoCambian() throws Exception { JsonObject d = JsonParser.parseString(Files.readString(Path.of("src/main/resources/codecinis_numeros.json"), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("books"); for (var e : d.entrySet()) { Libro l = Libros.de(e.getKey()); if (l != null) assertEquals(e.getValue().getAsInt(), l.num()); } }
    @Test void todosLosPueblosTienenAlgo() { for (String t : List.of("llanura", "desierto", "sabana", "nieve", "taiga", "palafitos", "caleta", "cerro", "socavon", "cascada", "herreros", "copas", "hongal", "islas")) { assertTrue(Libros.en("aldea:" + t).size() >= 4, t); assertTrue(Libros.en("taberna:" + t).size() >= 3, t); } }
    @Test void noSeRepiteHastaQueSeAcaban() {
        Random r = new Random(5); for (String k : Libros.lugares()) { if (k.endsWith("*")) continue; List<Ejemplar> hay = Libros.en(k); Map<Integer, Integer> n = new HashMap<>(); for (int i = 0; i < hay.size() * 2; i++) { Ejemplar e = Libros.elige(hay, b -> n.getOrDefault(b, 0), r.nextDouble()); n.merge(e.bit(), 1, Integer::sum); if (i == hay.size() - 1) assertEquals(hay.size(), n.size(), k); } assertTrue(n.values().stream().allMatch(v -> v == 2), k); }
        assertNull(Libros.elige(List.of(), b -> 0, .5));
    }
    @Test void loLeidoSeGuardaPorPartes() {
        Leidos l = new Leidos(new byte[0]); Libro t = Libros.de("la_boda_que_no_arreglamos"); if (t == null) t = Libros.de(44); assertEquals(3, t.partes()); assertTrue(l.lee(t, 1)); assertFalse(l.lee(t, 1)); l = new Leidos(l.guarda()); assertTrue(l.algo(t)); assertFalse(l.entero(t)); l.lee(t, 0); l.lee(t, 2); assertTrue(l.entero(t)); assertEquals(1, l.cuantos());
        for (Libro x : Libros.todos()) for (int i = 0; i < x.partes(); i++) l.lee(x, i); assertEquals(89, l.cuantos()); assertTrue(l.guarda().length <= 48);
    }
}
