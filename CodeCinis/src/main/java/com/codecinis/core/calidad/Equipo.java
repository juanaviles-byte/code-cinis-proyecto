package com.codecinis.core.calidad;

import java.util.Locale;
import java.util.regex.*;

/** Que calidad aguanta un equipo, por el nombre que da su tarjeta y su memoria. No conoce Minecraft. Ante la duda, la de siempre. */
public final class Equipo {
    public static final int LIGERO = 0, NORMAL = 1, ALTO = 2, MAXIMO = 3;
    private static final Pattern RTX = Pattern.compile("rtx (?:a?(\\d)000|(\\d{2})(\\d)\\d)"), GTX = Pattern.compile("gtx (\\d{1,2})(\\d)\\d"), RX = Pattern.compile("rx (\\d)(\\d)\\d\\d?");
    private Equipo() { }

    /** Dibuja el procesador, o Windows sin su controlador. */
    public static boolean sinTarjeta(String t) { String s = llano(t); return s.contains("llvmpipe") || s.contains("softpipe") || s.contains("swiftshader") || s.contains("microsoft basic") || s.contains("gdi generic"); }
    /** La que viene adentro del procesador. */
    public static boolean chica(String t) { String s = llano(t); return sinTarjeta(t) || s.contains("intel") && !s.contains("arc") || s.contains("radeon") && !s.contains("rx ") && !s.contains("pro w") || s.contains("adreno"); }

    /** @param tarjeta lo que responde GL_RENDERER; @param gb memoria del equipo, en GB; 0 si no se sabe */
    public static int sugiere(String tarjeta, double gb) {
        String s = llano(tarjeta); int n = NORMAL;
        if (sinTarjeta(s)) return LIGERO;
        if (chica(s)) return s.matches(".*\\bhd graphics\\b.*") && !s.contains("uhd") || gb > 0 && gb < 6 ? LIGERO : NORMAL;
        Matcher m = RTX.matcher(s);
        if (m.find()) { if (m.group(2) == null) n = ALTO; else { int serie = Integer.parseInt(m.group(2)), clase = m.group(3).charAt(0) - '0'; n = serie >= 40 && clase >= 6 || serie == 30 && clase >= 7 || serie == 20 && clase >= 8 ? MAXIMO : ALTO; } }
        else if ((m = GTX.matcher(s)).find()) { int serie = Integer.parseInt(m.group(1)), clase = m.group(2).charAt(0) - '0'; n = serie >= 16 || serie == 10 && clase >= 6 ? ALTO : NORMAL; }
        else if ((m = RX.matcher(s)).find()) { int serie = m.group(1).charAt(0) - '0', clase = m.group(2).charAt(0) - '0'; n = m.group().replaceAll("\\D", "").length() < 4 ? NORMAL : serie >= 6 && clase >= 7 || serie >= 7 && clase >= 6 ? MAXIMO : ALTO; }
        else if (s.contains("arc")) n = ALTO;
        // Con poca memoria, la tarjeta no alcanza a lucirse. Un equipo de 16 GB dice 15 y algo; uno de 12, 11 y algo.
        return gb <= 0 ? Math.min(n, ALTO) : gb < 9 ? Math.min(n, NORMAL) : gb < 14 ? Math.min(n, ALTO) : n;
    }
    /** El nombre corto, para decirlo en pantalla. */
    public static String nombre(String t) { String s = t.replaceAll("/PCIe.*", "").replaceAll("\\((R|TM|r|tm)\\)", "").replaceAll("(?i)nvidia |amd |laptop gpu|\\(.*", "").replaceAll("\\s+", " ").trim(); return s.length() > 32 ? s.substring(0, 32) : s; }
    private static String llano(String t) { return (t == null ? "" : t).toLowerCase(Locale.ROOT).replace("(r)", "").replace("(tm)", "").replaceAll("\\s+", " "); }
}
