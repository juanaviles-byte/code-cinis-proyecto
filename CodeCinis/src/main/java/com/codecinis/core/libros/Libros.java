package com.codecinis.core.libros;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Los libros del mundo: cuales son, donde los dejo su autor y con que otros se juntan. Aqui no hay texto: esta en los idiomas, con el
 * nombre de cada uno. Los numeros son fijos, porque con ellos se guarda lo leido.
 */
public final class Libros {
    /** @param lugares uno por parte; un libro entero tiene una sola  @param mina los de Khorvuld, que no van en la edicion de una sola clase */
    public record Libro(int num, String id, String clase, List<List<String>> lugares, boolean poca, List<Integer> junta, List<Integer> choca, boolean saber, boolean mina) {
        public int partes() { return lugares.size(); }
        public String clave() { return "codecinis.libro." + id; }
        public String texto(int parte) { return clave() + (partes() > 1 ? ".texto." + (parte + 1) : ".texto"); }
        public String autor(int parte) { return clave() + (partes() > 1 ? ".autor." + (parte + 1) : ".autor"); }
    }
    /** Un libro, o una parte de el. */
    public record Ejemplar(Libro libro, int parte) { public int bit() { return libro.num * 3 + parte; } }

    public static final List<String> CLASES = List.of("cuaderno", "carta", "tratado", "tomo");
    public static final int CABEN = 128;
    private static final Map<Integer, Libro> NUM = new TreeMap<>(); private static final Map<String, Libro> ID = new HashMap<>(); private static final Map<String, List<Ejemplar>> EN = new HashMap<>();
    static {
        try (InputStream e = Libros.class.getResourceAsStream("/data/codecinis/libros.json")) {
            for (JsonElement x : JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(e), StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonObject o = x.getAsJsonObject(); JsonArray a = o.getAsJsonArray("lugares"); List<List<String>> l = new ArrayList<>(); if (a.get(0).isJsonArray()) a.forEach(p -> l.add(textos(p.getAsJsonArray()))); else l.add(textos(a));
                Libro b = new Libro(o.get("num").getAsInt(), o.get("id").getAsString(), o.get("clase").getAsString(), List.copyOf(l), o.has("poca"), numeros(o, "junta"), numeros(o, "choca"), o.has("saber"), o.has("mina"));
                if (b.num < 1 || b.num >= CABEN || NUM.put(b.num, b) != null || ID.put(b.id, b) != null) throw new IllegalStateException("libro repetido: " + b.id);
                for (int i = 0; i < l.size(); i++) for (String s : l.get(i)) EN.computeIfAbsent(s, k -> new ArrayList<>()).add(new Ejemplar(b, i));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private Libros() { }
    private static List<String> textos(JsonArray a) { List<String> l = new ArrayList<>(); a.forEach(x -> l.add(x.getAsString())); return List.copyOf(l); }
    private static List<Integer> numeros(JsonObject o, String k) { List<Integer> l = new ArrayList<>(); if (o.has(k)) o.getAsJsonArray(k).forEach(x -> l.add(x.getAsInt())); return List.copyOf(l); }

    public static Collection<Libro> todos() { return NUM.values(); }
    public static Libro de(int num) { return NUM.get(num); }
    public static Libro de(String id) { return ID.get(id); }
    public static Set<String> lugares() { return EN.keySet(); }
    /** Los que su autor dejo ahi. {@code aldea:*} vale en cualquier aldea. */
    public static List<Ejemplar> en(String lugar) { List<Ejemplar> l = new ArrayList<>(EN.getOrDefault(lugar, List.of())); int i = lugar.indexOf(':'); if (i > 0) l.addAll(EN.getOrDefault(lugar.substring(0, i) + ":*", List.of())); return l; }

    /**
     * Cual aparece. Primero los que ese mundo todavia no mostro ahi; cuando se acaban, los menos repetidos. Los escasos salen tres veces menos.
     * @param veces cuantas veces ha salido ese bit en el mundo  @param azar de 0 a 1
     */
    public static Ejemplar elige(List<Ejemplar> hay, java.util.function.IntUnaryOperator veces, double azar) {
        if (hay.isEmpty()) return null; int min = Integer.MAX_VALUE; for (Ejemplar e : hay) min = Math.min(min, veces.applyAsInt(e.bit())); double suma = 0; for (Ejemplar e : hay) if (veces.applyAsInt(e.bit()) == min) suma += e.libro.poca ? 1 : 3;
        double va = azar * suma; Ejemplar u = null; for (Ejemplar e : hay) if (veces.applyAsInt(e.bit()) == min) { u = e; va -= e.libro.poca ? 1 : 3; if (va < 0) break; } return u;
    }

    /** Lo leido por alguien: tres lugares por libro, uno por parte. */
    public static final class Leidos {
        private final BitSet b;
        public Leidos(byte[] v) { b = BitSet.valueOf(v); }
        public byte[] guarda() { return b.toByteArray(); }
        /** Verdadero si era nuevo. */ public boolean lee(Libro l, int parte) { int k = l.num * 3 + parte; if (b.get(k)) return false; b.set(k); return true; }
        public boolean parte(Libro l, int parte) { return b.get(l.num * 3 + parte); }
        public boolean algo(Libro l) { for (int i = 0; i < l.partes(); i++) if (parte(l, i)) return true; return false; }
        public boolean entero(Libro l) { for (int i = 0; i < l.partes(); i++) if (!parte(l, i)) return false; return true; }
        public int cuantos() { int n = 0; for (Libro l : todos()) if (algo(l)) n++; return n; }
    }
}
