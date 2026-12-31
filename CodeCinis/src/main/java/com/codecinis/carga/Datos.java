package com.codecinis.carga;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Cómo carga cada clase: sale de carga.json y lo leen igual el servidor y la pantalla. */
public final class Datos {
    /** Lo que hay que hacer: cualquiera de esos hechos, con esas señales, tantas veces; si se pide, cada vez con otro. */
    public record Pide(Set<String> hechos, Set<String> marcas, int veces, boolean distinto) {
        static Pide de(String s) { String[] q = s.split(";"); return new Pide(Set.of(q[0].split(",")), q[1].isEmpty() ? Set.of() : Set.of(q[1].split(",")), Integer.parseInt(q[2]), q.length > 3); }
        boolean vale(String hecho, Set<String> m) { return hechos.contains(hecho) && m.containsAll(marcas); }
    }
    /** Una caja sobre el torso: x, y, z, ancho, alto, fondo, color y si tiene luz. */
    public record Caja(float[] c, int color, boolean brilla) { }
    public record Una(int[] modos, String costo, String ventaja, Pide gana, Pide reabre, String suena, List<Caja> cajas) { }
    private static final Map<Integer, Una> TODAS = new HashMap<>();
    /** La de cualquiera, antes de que tome la forma de su clase. */
    public static final Una BOLSA = new Una(new int[] {0}, "", "", null, null, "cuero", List.of(caja(-3, 3, 2.2, 6, 5.6, 2.8, 0x7A5632), caja(-3.2, 2.4, 2.1, 6.4, 1.8, 3.2, 0x5C4024), caja(-.6, 4, 5.2, 1.2, 1.2, .4, 0xC8A878)));

    static {
        try (InputStream i = Datos.class.getResourceAsStream("/data/codecinis/carga.json")) {
            JsonParser.parseReader(new InputStreamReader(i, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> { JsonObject o = e.getValue().getAsJsonObject(); JsonArray m = o.getAsJsonArray("modos"); int[] q = new int[m.size()]; for (int k = 0; k < q.length; k++) q[k] = m.get(k).getAsInt(); List<Caja> l = new ArrayList<>();
                for (JsonElement x : o.getAsJsonArray("cajas")) { JsonArray a = x.getAsJsonArray(); float[] c = new float[6]; for (int k = 0; k < 6; k++) c[k] = a.get(k).getAsFloat(); l.add(new Caja(c, Integer.parseInt(a.get(6).getAsString(), 16), a.size() > 7)); }
                TODAS.put(Integer.parseInt(e.getKey()), new Una(q, o.get("costo").getAsString(), o.get("ventaja").getAsString(), Pide.de(o.get("gana").getAsString()), Pide.de(o.get("reabre").getAsString()), o.get("suena").getAsString(), l)); });
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private static Caja caja(double x, double y, double z, double w, double h, double d, int c) { return new Caja(new float[] {(float) x, (float) y, (float) z, (float) w, (float) h, (float) d}, c, false); }
    private Datos() { }
    /** Con −1, la bolsa. */
    public static Una de(int clase) { return TODAS.getOrDefault(clase, BOLSA); }
    public static boolean hay(int clase) { return TODAS.containsKey(clase); }
}
