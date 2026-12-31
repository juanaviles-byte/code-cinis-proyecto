package com.codecinis.core.duelo;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Las cartas, leidas de los mismos archivos que usa la app. Sin Minecraft. */
public final class Naipes {
    public enum Tipo { CRIATURA, SUELO, CONJURO, PACTO, COSA }
    /** @param mundo es una criatura del juego, que se captura; no esta en ningun mazo de clase */
    public record Naipe(String id, Tipo tipo, String nombre, int cuesta, int golpe, int aguante, String tinta, String texto, String reves, String gesto, boolean libre, boolean mundo) { }
    public record Tinta(String id, String nombre, String texto, String sello) { }
    public record Mazo(String id, String nombre, String a, String b, List<String> cartas) { }

    public static final Map<String, Naipe> TODAS = new LinkedHashMap<>();
    public static final Map<String, Tinta> TINTAS = new LinkedHashMap<>();
    public static final Map<String, Mazo> MAZOS = new LinkedHashMap<>();
    /** El mazo de cada clase, por su numero. */
    private static final String[] DE_CLASE = {"heraldo", "monarca", "gran_alquimista", "arquitecto", "senor", "campeon", "vigia", "invocador", "sombra", "baluarte", "juez", "botanico", "inquisidor", "filo", "cazador", "alba", "caballero_deuda", "errante", "guardia", "crisol", "nigromante", "artillero", "boticario", "segador", "destilador"};

    private Naipes() { }

    static {
        for (String[] p : lee("cartas.txt", 7)) {
            boolean m = p[0].startsWith("+");
            String id = m ? p[0].substring(1) : p[0];
            TODAS.put((m ? "m_" : "") + id, new Naipe((m ? "m_" : "") + id, Tipo.CRIATURA, p[1], n(p[2]), n(p[3]), n(p[4]), p[5], p[6], "", "", false, m));
        }
        for (String[] p : lee("cartas-otras.txt", 8)) TODAS.put(p[0], new Naipe(p[0], Tipo.valueOf(p[1].toUpperCase(Locale.ROOT)), p[2], n(p[3]), 0, 0, "", p[4], p[5], p[6], p[7].equals("1"), false));
        for (String[] p : lee("tintas.txt", 4)) TINTAS.put(p[0], new Tinta(p[0], p[1], p[2], p[3]));
        for (String[] p : lee("mazos.txt", 5)) MAZOS.put(p[0], new Mazo(p[0], p[1], p[2], p[3], List.of(p[4].split(","))));
    }

    private static int n(String s) { return Integer.parseInt(s.trim()); }

    /** Los renglones de un archivo de los dos libros, ya separados. */
    public static List<String[]> lee(String archivo, int columnas) {
        List<String[]> r = new ArrayList<>();
        InputStream en = Naipes.class.getResourceAsStream("/assets/codecinis/dos_libros/" + archivo);
        if (en == null) return r;
        try (BufferedReader b = new BufferedReader(new InputStreamReader(en, StandardCharsets.UTF_8))) {
            for (String l; (l = b.readLine()) != null; ) {
                if (l.isBlank() || l.startsWith("#")) continue;
                String[] p = l.split("\\|", -1);
                if (p.length >= columnas) r.add(p);
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return r;
    }

    /** El mazo que le toca a esa clase. Quien no tiene uno propio juega con Raiz. */
    public static String deClase(int numero) { return numero >= 0 && numero < DE_CLASE.length ? DE_CLASE[numero] : numero == 45 ? DE_CLASE[24] : numero == 43 || numero == 44 ? "ingeniero" : "raiz"; }
}
