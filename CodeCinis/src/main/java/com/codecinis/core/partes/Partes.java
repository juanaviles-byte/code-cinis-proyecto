package com.codecinis.core.partes;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Un solo sistema de cuerpos por partes para todas las clases. Seis lugares; cualquier parte calza con cualquier torso. Sin nada del juego. */
public final class Partes {
    public static final int TORSO = 0, CABEZA = 1, BRAZO_D = 2, BRAZO_I = 3, PATAS = 4, ESPALDA = 5, LUGARES = 6;
    /** Los puntos que caben en un cuerpo. Sale de la simulacion: con esto, los mejores rinden 1,7 veces lo que uno comun. */
    public static final int TOPE = 18;
    /** De que queda hecho. Cada clase trabaja con uno. */
    public enum Hecho { CARNE, BLOQUE, SOMBRA, LUZ, METAL, HONGO }
    /** @param valor vida, daño o velocidad, segun el lugar; {@code rasgo} lo unico que hace esa parte */
    public record Parte(String id, String nombre, String criatura, String lugar, String aporta, int puntos, float valor, String rasgo) { }

    private static final Map<String, Parte> TODAS = new LinkedHashMap<>();
    private static final String[] NOMBRE = {"torso", "cabeza", "brazo", "brazo", "patas", "espalda"};
    /** Las que se forjan y no se cortan. */
    public static final Set<String> METAL = new LinkedHashSet<>(List.of("iron_golem", "horno", "yunque", "cobre", "rodador", "torre"));
    static {
for (String f : new String[] {"partes.txt"})
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Partes.class.getResourceAsStream("/assets/codecinis/dos_libros/" + f), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) { if (l.isBlank() || l.startsWith("#")) continue; String[] p = l.split("\\|", -1); TODAS.put(p[0], new Parte(p[0], p[1], p[2], p[3], p[4], Integer.parseInt(p[5]), Float.parseFloat(p[6]), p[7])); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private Partes() { }

    public static Collection<Parte> todas() { return TODAS.values(); }
    public static Parte de(String id) { return TODAS.get(id); }
    public static String lugar(int i) { return NOMBRE[i]; }
    public static boolean calza(String id, int lugar) { Parte p = TODAS.get(id); return p != null && p.lugar.equals(NOMBRE[lugar]); }
    /** Los lugares que tiene esa criatura, ya con sus dos brazos. */
    public static String[] entera(String criatura) { String[] r = new String[LUGARES]; for (int i = 0; i < LUGARES; i++) { String id = criatura + "_" + NOMBRE[i]; r[i] = TODAS.containsKey(id) ? id : ""; } return r; }
    public static boolean hay(String criatura) { for (String s : entera(criatura)) if (!s.isEmpty()) return true; return false; }

    public static int puntos(String[] r) { int n = 0; for (String s : r) if (TODAS.containsKey(s)) n += TODAS.get(s).puntos; return n; }
    /** Nulo si se puede levantar; si no, por que no. */
    public static String falta(String[] r) {
        for (int i = 0; i < LUGARES; i++) if (!r[i].isEmpty() && !calza(r[i], i)) return "calza";
        if (r[TORSO].isEmpty()) return "torso"; if (r[CABEZA].isEmpty()) return "cabeza"; if (r[PATAS].isEmpty() && !vuela(r)) return "patas";
        return puntos(r) > TOPE ? "tope" : null;
    }
    public static boolean vuela(String[] r) { return rasgo(r, ESPALDA).equals("vuela"); }
    public static String rasgo(String[] r, int i) { Parte p = TODAS.get(r[i]); return p == null ? "" : p.rasgo; }
    public static boolean rasgo(String[] r, String cual) { for (int i = 0; i < LUGARES; i++) if (rasgo(r, i).equals(cual)) return true; return false; }
    private static float valor(String[] r, int i, float si) { Parte p = TODAS.get(r[i]); return p == null || p.valor == 0 ? si : p.valor; }
    public static float vida(String[] r) { return valor(r, TORSO, 16); }
    public static float dano(String[] r) { float a = valor(r, BRAZO_D, 0), b = valor(r, BRAZO_I, 0); return a + b == 0 ? 2 : a == 0 || b == 0 ? (a + b) * .8F : (a + b) / 2; }
    public static float velocidad(String[] r) { return valor(r, PATAS, .24F); }
    /** Cuantos corazones presta quien lo levanta. */
    public static int corazones(String[] r) { return vida(r) >= 30 ? 3 : 2; }

    public static String junta(String[] r) { return String.join(",", r); }
    public static String[] separa(String s) { String[] p = s.split(",", -1), r = new String[LUGARES]; for (int i = 0; i < LUGARES; i++) r[i] = i < p.length ? p[i] : ""; return r; }
    /** Con que trabaja cada clase. Nulo si no trabaja con cuerpos. */
    public static Hecho trabaja(int clase) { return switch (clase) { case 20, 37 -> Hecho.CARNE; case 7, 38 -> Hecho.BLOQUE; case 1, 42 -> Hecho.SOMBRA; case 14, 36 -> Hecho.LUZ; case 43, 44 -> Hecho.METAL; case 41 -> Hecho.HONGO; default -> null; }; }
    /** Las que se cosen con tijeras; a las demas les basta con vencer. */
    public static boolean corta(int clase) { Hecho h = trabaja(clase); return h == Hecho.CARNE || h == Hecho.HONGO || h == null; }
}
