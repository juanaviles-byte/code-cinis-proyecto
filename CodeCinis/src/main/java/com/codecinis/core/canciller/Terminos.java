package com.codecinis.core.canciller;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Lo que se puede pedir, dar y reparar, y con que clase de parte. Se lee de {@code data/codecinis/canciller/acuerdos.json}. Un trato
 * guarda solo nombres: si manana un nombre ya no esta, ese trato se suelta sin culpa de nadie.
 */
public final class Terminos {
    /** @param pide y {@code da} en el orden de la rueda */
    public record Parte(List<String> pide, List<String> da, String repara) { }
    /** @param hace lo que el juego sabe hacer con eso @param choca lo que no se puede dar a cambio */
    /** @param cosa de que se ocupa la aldea, o -1 */ public record Pide(String hace, int pesa, int plazo, List<String> choca, int cosa) { boolean choca(String d) { return choca != null && choca.contains(d); } }
    /** @param cuantos cuantas veces, o cuantas cosas */ public record Da(String hace, int vale, String objeto, int cuantos, int segundos) { }
    public record Repara(String objeto, int cuantos) { }

    private static final class Hoja { Map<String, Map<String, Object>> partes; Map<String, Map<String, Object>> pide, da, repara; Map<String, Integer> numeros; List<Map<String, Integer>> trae; }
    public static final Map<String, Parte> PARTES = new LinkedHashMap<>(); private static final Map<String, Pide> PIDE = new LinkedHashMap<>(); private static final Map<String, Da> DA = new LinkedHashMap<>(); private static final Map<String, Repara> REPARA = new LinkedHashMap<>(); private static final Map<String, Integer> N = new HashMap<>();
    /** Que sirve para cada cosa de la aldea, y cuanto. Un nombre con # es una etiqueta; #comida es lo que se come, por lo que llena. {@code meta} es cuanto hay que juntar. */ public static final List<Map<String, Integer>> TRAE = new ArrayList<>();
    private Terminos() { }
    static { try (InputStream i = Terminos.class.getResourceAsStream("/data/codecinis/canciller/acuerdos.json")) { lee(new InputStreamReader(i, StandardCharsets.UTF_8)); } catch (IOException e) { throw new UncheckedIOException(e); } }

    @SuppressWarnings("unchecked") private static List<String> l(Object o) { return o == null ? List.of() : List.copyOf((List<String>) o); }
    private static int n(Map<String, Object> m, String k) { return m.get(k) instanceof Number q ? q.intValue() : 0; } private static String s(Map<String, Object> m, String k) { return m.get(k) == null ? "" : m.get(k).toString(); }
    static void lee(Reader r) {
        Hoja h = new Gson().fromJson(r, Hoja.class); h.pide.forEach((k, m) -> PIDE.put(k, new Pide(s(m, "hace"), n(m, "pesa"), n(m, "plazo"), l(m.get("choca")), m.containsKey("cosa") ? n(m, "cosa") : -1))); h.da.forEach((k, m) -> DA.put(k, new Da(s(m, "hace"), n(m, "vale"), s(m, "objeto"), n(m, "cuantos"), n(m, "segundos")))); h.repara.forEach((k, m) -> REPARA.put(k, new Repara(s(m, "objeto"), n(m, "cuantos")))); h.partes.forEach((k, m) -> PARTES.put(k, new Parte(l(m.get("pide")), l(m.get("da")), s(m, "repara")))); N.putAll(h.numeros); for (var m : h.trae) TRAE.add(new LinkedHashMap<>(m));
        PARTES.forEach((k, p) -> { if (!PIDE.keySet().containsAll(p.pide) || !DA.keySet().containsAll(p.da) || !REPARA.containsKey(p.repara)) throw new IllegalStateException("acuerdos.json: a la parte " + k + " le falta un termino"); });
    }
    public static Pide pide(String k) { return PIDE.get(k); }
    public static Da da(String k) { return DA.get(k); }
    public static Repara repara(String parte) { return REPARA.get(PARTES.getOrDefault(parte, PARTES.get("vecino")).repara); }
    public static int numero(String k) { return N.getOrDefault(k, 0); }
    /** Si esa parte puede pedir y dar eso. */
    public static boolean cabe(String parte, String p, String d) { Parte q = PARTES.get(parte); return q != null && q.pide.contains(p) && q.da.contains(d); }
}
