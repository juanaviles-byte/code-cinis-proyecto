package com.codecinis.core.hogar;

import com.google.gson.*;
import java.util.*;

/**
 * Varias cosas que van juntas porque alguien las usa juntas: la mesa con sus sillas, el telar con la lana al lado. Se escribe mirando la
 * pared de fondo: la primera fila es la que toca la pared, la primera capa es la del suelo. «.» es un lugar donde alguien se para para
 * usarlo; «_» es aire que hace falta; un espacio da lo mismo.
 */
public final class Conjunto {
    public enum Donde { MURO, RINCON, CENTRO, VENTANA, PARED, TECHO, SUELO }
    public final String id, grupo; public final Donde donde; public final int ancho, fondo, alto; public final double peso;
    /** Lo que va en cada celda, sin resolver: «$mesa», «barrel[facing=up]»… Nulo si da lo mismo. */ private final String[] celda;
    /** Condiciones que se tienen que cumplir, por clase; y lo que lo hace mas o menos probable. */ private final Map<String, Set<String>> solo = new HashMap<>(), no = new HashMap<>(); private final Map<String, Double> mas = new LinkedHashMap<>();
    public final boolean cama; public final int uno;
    static final String PARA = ".", VACIO = "_";

    Conjunto(JsonObject o, String grupo, Map<Character, String> signos) {
        id = o.get("id").getAsString(); this.grupo = o.has("grupo") ? o.get("grupo").getAsString() : grupo; donde = Donde.valueOf(o.has("donde") ? o.get("donde").getAsString().toUpperCase(Locale.ROOT) : "MURO"); peso = o.has("peso") ? o.get("peso").getAsDouble() : 10; uno = o.has("tope") ? o.get("tope").getAsInt() : 1;
        Map<Character, String> s = new HashMap<>(signos); if (o.has("es")) for (var e : o.getAsJsonObject("es").entrySet()) s.put(e.getKey().charAt(0), e.getValue().getAsString());
        JsonArray p = o.getAsJsonArray("plano"); alto = p.size(); int f = 0, a = 0; for (JsonElement q : p) { f = Math.max(f, q.getAsJsonArray().size()); for (JsonElement r : q.getAsJsonArray()) a = Math.max(a, r.getAsString().length()); } fondo = f; ancho = a; celda = new String[alto * fondo * ancho]; boolean cm = false;
        for (int y = 0; y < alto; y++) { JsonArray q = p.get(y).getAsJsonArray(); for (int r = 0; r < q.size(); r++) { String x = q.get(r).getAsString(); for (int c = 0; c < x.length(); c++) { char k = x.charAt(c); if (k == ' ') continue; String v = k == '.' ? PARA : k == '_' ? VACIO : s.get(k); if (v == null) throw new IllegalArgumentException(id + ": no se sabe que es «" + k + "»"); if (k == 'C') cm = true; celda[(y * fondo + r) * ancho + c] = v; } } }
        cama = cm; lee(o, "solo", solo); lee(o, "no", no); if (o.has("mas")) for (var e : o.getAsJsonObject("mas").entrySet()) mas.put(e.getKey(), e.getValue().getAsDouble());
    }
    private static void lee(JsonObject o, String k, Map<String, Set<String>> m) { if (o.has(k)) for (JsonElement e : o.getAsJsonArray(k)) { String[] q = e.getAsString().split(":", 2); m.computeIfAbsent(q[0], z -> new HashSet<>()).add(q[1]); } }
    public String en(int y, int r, int c) { return celda[(y * fondo + r) * ancho + c]; }
    /** Todo lo que nombra, para revisar que exista. */ public Collection<String> nombra() { Set<String> s = new TreeSet<>(); for (String x : celda) if (x != null) s.add(x); return s; }
    /** Si pide algo de su pasado, cual. */ public Set<String> pasados() { return solo.getOrDefault("pasado", Set.of()); }

    private static boolean vale(String clase, String v, String tipo, Quien q) {
        return switch (clase) { case "tipo" -> v.equals(tipo); case "oficio" -> v.equals(q.oficio()); case "rasgo" -> q.es(v); case "familia" -> q.familia(v); case "pasado" -> q.pasado().stream().anyMatch(x -> x.equals(v) || x.startsWith(v + ":")); case "animo" -> v.equals("mal") ? q.animo() <= -40 : v.equals("bien") ? q.animo() >= 50 : q.animo() > -40 && q.animo() < 50; default -> false; };
    }
    /** Cuanto calza con esta casa. Cero es nunca. */
    public double calza(String tipo, Quien q) {
        for (var e : solo.entrySet()) if (!e.getKey().equals("pasado") && e.getValue().stream().noneMatch(v -> vale(e.getKey(), v, tipo, q))) return 0; for (var e : no.entrySet()) if (e.getValue().stream().anyMatch(v -> vale(e.getKey(), v, tipo, q))) return 0;
        double p = peso; for (var e : mas.entrySet()) { String[] k = e.getKey().split(":", 2); if (vale(k[0], k[1], tipo, q)) p *= e.getValue(); } return p;
    }
}
