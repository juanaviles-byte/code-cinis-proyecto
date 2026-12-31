package com.codecinis.core.hogar;

import com.google.gson.*;
import java.util.*;

/** Todo lo que dicen los datos: los tipos de aldea, los conjuntos, los edificios de todos y los cambios. */
public final class Libro {
    /** Lo que necesita un edificio de todos: grupos en orden, con cuanto se llena. */
    public record Lugar(List<String> necesita, String chico, double llena, double tope) { }
    /** Lo que cambia cuando pasa algo: un grupo que se suma, y arreglos chicos sobre lo que ya habia. */
    public record Cambio(String que, String si, String grupo, List<String> hace) { }
    public final Map<String, Tipo> tipos = new TreeMap<>(); public final Map<String, List<Conjunto>> grupos = new TreeMap<>(); public final Map<String, Conjunto> todos = new TreeMap<>(); public final Map<String, Lugar> lugares = new TreeMap<>(); public final List<Cambio> cambios = new ArrayList<>();

    /** Clave: la ruta del archivo sin extension, como «tipos/hongal» o «conjuntos/camas». */
    public Libro(Map<String, JsonObject> datos) {
        JsonObject comun = datos.get("comun"); Map<Character, String> signos = new HashMap<>(); for (var e : comun.getAsJsonObject("signos").entrySet()) signos.put(e.getKey().charAt(0), e.getValue().getAsString());
        for (var e : new TreeMap<>(datos).entrySet()) {
            String k = e.getKey(); JsonObject o = e.getValue(); if (k.startsWith("tipos/")) { String t = k.substring(6); tipos.put(t, new Tipo(t, comun, o)); }
            if (k.startsWith("conjuntos/")) for (var g : o.entrySet()) for (JsonElement x : g.getValue().getAsJsonArray()) { Conjunto c = new Conjunto(x.getAsJsonObject(), g.getKey(), signos); if (todos.put(c.id, c) != null) throw new IllegalArgumentException("dos conjuntos se llaman " + c.id); grupos.computeIfAbsent(c.grupo, z -> new ArrayList<>()).add(c); }
        }
        for (var e : datos.get("lugares").entrySet()) { JsonObject o = e.getValue().getAsJsonObject(); List<String> n = new ArrayList<>(); o.getAsJsonArray("necesita").forEach(x -> n.add(x.getAsString())); lugares.put(e.getKey(), new Lugar(n, o.get("chico").getAsString(), o.get("llena").getAsDouble(), o.get("tope").getAsDouble())); }
        for (JsonElement x : datos.get("cambios").getAsJsonArray("cambios")) { JsonObject o = x.getAsJsonObject(); List<String> h = new ArrayList<>(); if (o.has("hace")) o.getAsJsonArray("hace").forEach(y -> h.add(y.getAsString())); cambios.add(new Cambio(o.get("que").getAsString(), o.has("si") ? o.get("si").getAsString() : "", o.has("grupo") ? o.get("grupo").getAsString() : "", h)); }
    }
    public List<Conjunto> grupo(String g) { return grupos.getOrDefault(g, List.of()); }
    public Tipo tipo(String t) { Tipo x = tipos.get(t); return x == null ? tipos.get("llanura") : x; }
}
