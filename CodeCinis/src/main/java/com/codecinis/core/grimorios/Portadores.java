package com.codecinis.core.grimorios;

import com.codecinis.core.duelo.Naipes;
import java.util.*;

/** Quiénes son los portadores: de qué lugar, desde cuándo, a qué distancia pelean y qué lanzan. Todo sale de los archivos de los dos libros. */
public final class Portadores {
    /** @param cerca a cuántos bloques le gusta quedar  @param lugares alternativas; de cada una deben cumplirse todas sus palabras  @param peso cuánto pega, para que ninguna clase salga mucho más fácil que otra */
    public record Ficha(int clase, int desde, float cerca, List<List<String>> lugares, Golpe gesto, float peso) { }
    /** Cómo se lleva una magia con otra: 1 amiga, −1 opuesta, 0 nada. */
    private static final Map<Integer, Integer> TRATO = new HashMap<>();
    public static final Map<Integer, Ficha> TODOS = new LinkedHashMap<>();
    private static final Map<Magia, List<Golpe>> DE_MAGIA = new EnumMap<>(Magia.class);
    /** materia|materia: qué sale y qué se ve. */
    private static final Map<String, String[]> CRUCES = new HashMap<>();
    private static final Map<String, Golpe> GOLPES = new HashMap<>();
    static {
        for (String[] p : Naipes.lee("portadores.txt", 6)) { int c = Integer.parseInt(p[0]); Golpe g = Golpe.lee("clase." + c, p[5]); List<List<String>> l = new ArrayList<>(); for (String x : p[3].split("/")) l.add(List.of(x.trim().split(","))); TODOS.put(c, new Ficha(c, Integer.parseInt(p[1]), Float.parseFloat(p[2]), l, g, Float.parseFloat(p[4]))); GOLPES.put(g.clave(), g); }
        for (String[] p : Naipes.lee("portadores-golpes.txt", 3)) { Magia m = Magia.valueOf(p[0].toUpperCase(Locale.ROOT)); Golpe g = Golpe.lee(p[0] + "." + p[1], p[2]); DE_MAGIA.computeIfAbsent(m, k -> new ArrayList<>()).add(g); GOLPES.put(g.clave(), g); }
        for (String[] p : Naipes.lee("portadores-trato.txt", 3)) { int a = Magia.valueOf(p[0].toUpperCase(Locale.ROOT)).ordinal(), b = Magia.valueOf(p[1].toUpperCase(Locale.ROOT)).ordinal(), n = Integer.parseInt(p[2]); TRATO.put(a * 8 + b, n); TRATO.put(b * 8 + a, n); }
        for (String[] p : Naipes.lee("choques.txt", 4)) { CRUCES.put(p[0] + "|" + p[1], new String[] {p[2], p[3]}); CRUCES.putIfAbsent(p[1] + "|" + p[0], new String[] {p[2], p[3]}); }
    }
    private Portadores() { }
    public static Golpe golpe(String clave) { return GOLPES.get(clave); }

    /** Los conjuros de sus magias: tres de la primera y, si tiene otra, uno de la segunda. Y al final, el gesto de su clase. */
    public static List<Golpe> golpes(int clase, int magias) {
        List<Golpe> l = new ArrayList<>(); Magia a = Magia.primera(magias); l.addAll(DE_MAGIA.get(a)); int resto = magias & ~a.bit(); if (resto != 0) { List<Golpe> o = DE_MAGIA.get(Magia.primera(resto)); l.add(o.get(clase % 2)); }
        Ficha f = TODOS.get(clase); if (f != null) l.add(f.gesto); return l;
    }
    /** De −2 a 2 antes de contar lo que recuerda: suma lo de cada magia de uno con cada una del otro. Quien no tiene clase cae neutral. */
    public static int trato(int magiasA, int magiasB) {
        if (magiasA == 0 || magiasB == 0) return 0; int n = 0; if ((magiasA & magiasB) != 0) n++; for (Magia a : Magia.values()) for (Magia b : Magia.values()) if ((magiasA & a.bit()) != 0 && (magiasB & b.bit()) != 0 && a != b) n += TRATO.getOrDefault(a.ordinal() * 8 + b.ordinal(), 0); return Math.max(-2, Math.min(2, n));
    }
    /** La cuenta de «lo estás mirando»: la pista de con qué botón se le habla sale cuando pasa por {@link #AVISA}. Sube mientras se le mira y baja si no. Con una pantalla abierta no baja, y si ya lo miraba queda pasada del aviso: al cerrar la conversación la pista no vuelve a salir, que taparía lo que el portador acaba de responder. */
    public static final int AVISA = 8;
    public static int mirada(int cuenta, boolean mirando, boolean pantalla) { if (pantalla) return cuenta > 0 ? Math.max(cuenta, AVISA + 1) : 0; return mirando ? cuenta + 1 : Math.max(0, cuenta - 1); }
    /** Qué sale cuando esas dos materias se encuentran, y cómo se ve; nulo si no pasa nada. */
    public static String[] cruce(String a, String b) { return CRUCES.get(a + "|" + b); }
    /** Cuánto deja pasar del golpe un cruce, y qué le hace a quien lo lanzó. */
    public static float pasa(String sale) { return switch (sale) { case "costra" -> .15F; case "ambar", "vaho", "barro" -> .35F; case "rescoldo", "destello", "fuego" -> .5F; default -> .6F; }; }
}
