package com.codecinis.core.hogar;

import com.google.gson.*;
import java.util.*;
import java.util.regex.Pattern;

/** Como se vive en un tipo de aldea: sus maderas, sus telas, de que se hace cada cosa, lo que puede haber y lo que jamas habria. */
public final class Tipo {
    public final String id; public final List<String> maderas = new ArrayList<>(), colores = new ArrayList<>();
    private final Map<String, List<String>> cosas = new HashMap<>(); private final List<Pattern> puede = new ArrayList<>(), jamas = new ArrayList<>(); private final Map<String, String> cambia = new HashMap<>();

    /** Lo comun primero; lo propio de cada tipo lo pisa. */
    Tipo(String id, JsonObject comun, JsonObject propio) { this.id = id; for (JsonObject o : List.of(comun, propio)) {
        if (o.has("maderas")) { maderas.clear(); o.getAsJsonArray("maderas").forEach(e -> maderas.add(e.getAsString())); } if (o.has("colores")) { colores.clear(); o.getAsJsonArray("colores").forEach(e -> colores.add(e.getAsString())); }
        if (o.has("cosas")) for (var e : o.getAsJsonObject("cosas").entrySet()) { List<String> l = new ArrayList<>(); e.getValue().getAsJsonArray().forEach(x -> { String s = x.getAsString(); int n = 1, k = s.lastIndexOf(" ~"); if (k > 0) { n = Integer.parseInt(s.substring(k + 2)); s = s.substring(0, k); } for (int i = 0; i < n; i++) l.add(s); }); cosas.put(e.getKey(), l); }
        if (o.has("puede")) o.getAsJsonArray("puede").forEach(e -> puede.add(patron(e.getAsString()))); if (o.has("jamas")) o.getAsJsonArray("jamas").forEach(e -> jamas.add(patron(e.getAsString())));
        if (o.has("cambia")) for (var e : o.getAsJsonObject("cambia").entrySet()) cambia.put(e.getKey(), e.getValue().getAsString());
    } }
    private static Pattern patron(String s) { return Pattern.compile(s.replace("*", "[a-z0-9_/]*")); }
    /** De que se puede hacer una cosa aqui. */ public List<String> cosa(String k) { return cosas.getOrDefault(k, List.of()); }
    public Set<String> nombres() { return cosas.keySet(); }
    /** Jamas gana: si esta en las dos listas, no va. */
    public boolean permite(String bloque) { String n = Bloque.corto(bloque); if (n.equals(Bloque.MARCO)) return true; return !prohibe(n) && puede.stream().anyMatch(p -> p.matcher(n).matches()); }
    public boolean prohibe(String bloque) { String n = Bloque.corto(bloque); return jamas.stream().anyMatch(p -> p.matcher(n).matches()); }
    /** Por que se cambia algo que aqui jamas habria. Nada: se saca. */ public String cambio(String bloque) { String n = Bloque.corto(bloque); for (var e : cambia.entrySet()) if (patron(e.getKey()).matcher(n).matches()) return e.getValue(); return null; }
}
