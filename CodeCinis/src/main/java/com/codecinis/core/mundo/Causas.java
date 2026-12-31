package com.codecinis.core.mundo;

import com.codecinis.core.Activas;
import com.codecinis.core.duelo.Naipes;
import java.util.*;
import java.util.function.IntUnaryOperator;

/**
 * El mundo entre las clases en juego. Nada pasa por calendario: los actos mueven cinco cosas, cada fuerza lo siente segun lo que cuida,
 * y de la tension entre dos sale, una vez al dia, la probabilidad de que algo pase. Sin nada de Minecraft: se prueba solo.
 */
public final class Causas {
    /** Lo que los actos mueven. El orden se guarda: lo nuevo va al final. */
    public enum Eje { TIERRA, GENTE, LEY, SECRETO, FRAGUA; public String clave() { return name().toLowerCase(Locale.ROOT); } }
    /** Algo que se pide: cualquiera de las cosas, con su cantidad. */ public record Cosa(String id, int n) { }
    public record Fuerza(int clase, double[] cuida, List<Cosa> pide, String deja) { }
    public static final Map<Integer, Fuerza> TODAS = new LinkedHashMap<>();
    static {
        for (String[] p : Naipes.lee("fuerzas.txt", 8)) { double[] c = new double[5]; for (int i = 0; i < 5; i++) c[i] = Double.parseDouble(p[i + 1]); List<Cosa> l = new ArrayList<>(); for (String x : p[6].split("/")) l.add(new Cosa(x.substring(0, x.indexOf('*')), Integer.parseInt(x.substring(x.indexOf('*') + 1)))); int n = Integer.parseInt(p[0]); TODAS.put(n, new Fuerza(n, c, List.copyOf(l), p[7])); }
    }
    /** Pedido, disputa, crisis: nunca una sin la anterior. */
    public static final int PEDIDO = 0, DISPUTA = 1, CRISIS = 2; private static final int[] DURA = {2, 4, 7};
    private static final double POR_DIA = 6, TOPE = 60, ENFRIA = .93; private static final int AIRE = 2, DESCANSA = 12, PACIENCIA = 5;

    /** Lo que esta pasando ahora. {@code a} viene primero. {@code causa}: que lo provoco, para poder decirlo. */
    public static final class Asunto { public final int a, b, grado, desde; public int hasta; public final String causa; Asunto(int a, int b, int grado, int desde, int hasta, String causa) { this.a = a; this.b = b; this.grado = grado; this.desde = desde; this.hasta = hasta; this.causa = causa; } public boolean es(int c) { return c == a || c == b; } public int otro(int c) { return c == a ? b : a; } }
    /** Como termino. {@code gana} −1: hubo trato. {@code solo}: nadie se metio y se arreglo sin los jugadores. */
    public record Fin(Asunto de, int gana, boolean solo) { }
    /** Una tension, para quien sabe leerla: que tan probable es que hoy pase algo entre esos dos, de 0 a 1. */
    public record Lee(int a, int b, double fuerza, double probable, int seria) { }

    private final IntUnaryOperator magias; private final double[] hoy = new double[5], cerca = new double[5]; private final TreeMap<Integer, Double> afin = new TreeMap<>(); private final TreeMap<Integer, double[]> par = new TreeMap<>(); private final TreeMap<Integer, String> eco = new TreeMap<>();
    private int dia = -1, ultimo = -9; public Asunto abierto; /** De quien es el dia despues de una crisis, y hasta cuando. */ public int huella = -1, huellaHasta;
    /** @param magias las magias de una clase, en bits */
    public Causas(IntUnaryOperator magias) { this.magias = magias; }

    private static int k(int a, int b) { return Math.min(a, b) * 1000 + Math.max(a, b); }
    /** tension, grado al que ya llego, dia desde el que puede volver */
    private double[] p(int a, int b) { return par.computeIfAbsent(k(a, b), x -> new double[] {Math.max(0, -trato(a, b)) * 4, 0, 0}); }
    public int trato(int a, int b) { return com.codecinis.core.grimorios.Portadores.trato(magias.applyAsInt(a), magias.applyAsInt(b)); }
    public static List<Integer> son() { return TODAS.keySet().stream().filter(Activas::es).toList(); }
    public double afin(int clase) { return afin.getOrDefault(clase, 0.0); }
    public int dia() { return dia; }
    /** Lo que se hizo hace poco con eso: hoy entero, y los dias anteriores cada vez menos. */ public double reciente(Eje e) { return hoy[e.ordinal()] + cerca[e.ordinal()]; }

    /** Alguien hizo algo. En un dia cuenta hasta un tope: repetir lo mismo no mueve el mundo. */
    public void acto(Eje e, double cuanto) { hoy[e.ordinal()] = Math.max(-POR_DIA, Math.min(POR_DIA, hoy[e.ordinal()] + cuanto)); }

    /** Paso un dia. Devuelve como termino lo que habia, si termino; lo que empieza queda en {@link #abierto}. */
    public Fin pasa(int cual, Random r) {
        if (dia < 0) { dia = cual; return null; } if (cual <= dia) return null; dia = cual; List<Integer> l = son();
        for (int c : l) { double q = 0; for (int i = 0; i < 5; i++) q += TODAS.get(c).cuida[i] * hoy[i]; afin.put(c, corta(afin(c) * .985 + q * .45, 50)); }
        for (int i = 0; i < 5; i++) { cerca[i] = cerca[i] * .8 + hoy[i]; hoy[i] = 0; }
        for (int i = 0; i < l.size(); i++) for (int j = i + 1; j < l.size(); j++) { int a = l.get(i), b = l.get(j), n = trato(a, b); double[] t = p(a, b); t[0] = Math.max(0, Math.min(TOPE, t[0] * ENFRIA + Math.max(0, -afin(a) * afin(b) / 900) + Math.min(1.4, Math.max(0, -n)) * .4 - Math.max(0, n) * .5)); }
        if (huella >= 0 && dia >= huellaHasta) huella = -1;
        if (abierto != null) { if (!Activas.es(abierto.a) || !Activas.es(abierto.b)) { abierto = null; return null; } if (dia < abierto.hasta) return null; double hacia = 1 / (1 + Math.exp(-(afin(abierto.a) - afin(abierto.b)) / 9)); int g = r.nextDouble() < .18 + (Math.abs(afin(abierto.a) - afin(abierto.b)) < 6 ? .25 : 0) ? -1 : r.nextDouble() < hacia ? abierto.a : abierto.b; return cierra(g, true); }
        if (dia - ultimo < AIRE) return null; List<Lee> hay = lee(); double todo = 0; for (Lee x : hay) todo += x.fuerza; if (todo <= 0) return null; double en = r.nextDouble() * todo; for (Lee x : hay) if ((en -= x.fuerza) <= 0) { if (r.nextDouble() < 1 - Math.exp(-x.fuerza / 22)) abre(x, r); break; } return null;
    }
    private void abre(Lee x, Random r) {
        double[] t = p(x.a, x.b); int g = x.seria; t[1] = Math.min(2, Math.max(t[1], g + 1));
        // Viene primero el que esta mas molesto; si dan igual, cualquiera.
        int a = afin(x.a) < afin(x.b) - 1 ? x.a : afin(x.b) < afin(x.a) - 1 ? x.b : r.nextBoolean() ? x.a : x.b; abierto = new Asunto(a, a == x.a ? x.b : x.a, g, dia, dia + DURA[g], causa(a, a == x.a ? x.b : x.a)); eco.remove(k(x.a, x.b));
    }
    /** Lo que mas pesa entre esos dos: lo ultimo que se hizo, lo que quedo de otro asunto, o que nunca se llevaron. */
    private String causa(int a, int b) {
        String e = eco.get(k(a, b)); int m = -1; double de = 1.5; for (int i = 0; i < 5; i++) { double q = Math.abs(TODAS.get(a).cuida[i] - TODAS.get(b).cuida[i]) * Math.abs(cerca[i]); if (q > de) { de = q; m = i; } } if (e != null) return e; return m < 0 ? "siempre" : Eje.values()[m].clave() + (cerca[m] > 0 ? ".mas" : ".menos");
    }
    /** Se cierra. @param gana la clase a la que se le dio la razon, o −1 si se arreglaron */
    public Fin cierra(int gana, boolean solo) {
        Asunto x = abierto; if (x == null) return null; double[] t = p(x.a, x.b); boolean pacta = gana < 0; int pierde = pacta ? -1 : x.otro(gana); t[0] *= pacta ? .25 : .5; t[2] = dia + DESCANSA; if (pacta) t[1] = 0; ultimo = dia; abierto = null;
        if (pacta) { for (int c : new int[] {x.a, x.b}) if (!solo) afin.put(c, corta(afin(c) + 3, 50)); return new Fin(x, -1, solo); } afin.put(gana, corta(afin(gana) + (solo ? 1 : 5), 50)); afin.put(pierde, corta(afin(pierde) - (solo ? 1 : 6), 50));
        // Los demas miran: los amigos del que perdio se tensan con el que gano.
        for (int c : son()) if (c != gana && c != pierde && trato(c, pierde) > 0) { p(c, gana)[0] = Math.min(TOPE, p(c, gana)[0] + 5 * new double[] {.4, 1, 1.8}[x.grado]); eco.put(k(c, gana), "eco." + gana + "." + pierde); } if (x.grado == CRISIS) { huella = gana; huellaHasta = dia + 7; } return new Fin(x, gana, solo);
    }
    /** Todavia nadie vino a contarlo: espera un dia mas, sin pasar de lo que se le puede esperar. Falso si ya se espero bastante. */
    public boolean espera(int cual) { Asunto x = abierto; if (x == null || cual < x.hasta) return true; if (x.hasta - x.desde >= DURA[x.grado] + PACIENCIA) return false; x.hasta = cual + 1; return true; }
    private static double corta(double v, double t) { return Math.max(-t, Math.min(t, v)); }

    /** Las tensiones que hoy pueden volverse algo, de la mas probable a la menos. */
    public List<Lee> lee() {
        List<Lee> l = new ArrayList<>(); List<Integer> s = son(); double todo = 0; for (int i = 0; i < s.size(); i++) for (int j = i + 1; j < s.size(); j++) { double[] t = p(s.get(i), s.get(j)); if (t[0] > 5 && dia >= t[2]) { todo += t[0]; l.add(new Lee(s.get(i), s.get(j), t[0], 0, Math.min(t[0] < 14 ? PEDIDO : t[0] < 24 ? DISPUTA : CRISIS, (int) t[1]))); } }
        double de = todo; List<Lee> r = new ArrayList<>(); for (Lee x : l) r.add(new Lee(x.a, x.b, x.fuerza, x.fuerza / de * (1 - Math.exp(-x.fuerza / 22)), x.seria)); r.sort(Comparator.comparingDouble(x -> -x.probable)); return r;
    }
    /** El Canciller mueve una pieza: sube o baja una tension, sin pasar de lo que ya hay a la mitad ni al doble. */
    public boolean mueve(int a, int b, double cuanto) { if (!Activas.es(a) || !Activas.es(b) || a == b) return false; double[] t = p(a, b); double d = Math.max(-t[0] / 2, Math.min(Math.max(4, t[0]), cuanto)); t[0] = Math.max(0, Math.min(TOPE, t[0] + d)); return d != 0; }
    /** Cuanto falta para lo que se pide, segun lo grave. */ public static int cuanto(Cosa c, int grado) { return c.n * (grado + 1); }
    /** Para un trato, la mitad de cada parte. */ public static int mitad(Cosa c, int grado) { return (cuanto(c, grado) + 1) / 2; }

    // ---------------------------------------------------------------- guardar

    public String guarda() {
        StringBuilder s = new StringBuilder("d " + dia + " " + ultimo + " " + huella + " " + huellaHasta); s.append("\nh"); for (double v : hoy) s.append(' ').append(n(v)); s.append("\nc"); for (double v : cerca) s.append(' ').append(n(v)); afin.forEach((k, v) -> s.append("\na ").append(k).append(' ').append(n(v)));
        par.forEach((k, v) -> s.append("\np ").append(k).append(' ').append(n(v[0])).append(' ').append((int) v[1]).append(' ').append((int) v[2])); eco.forEach((k, v) -> s.append("\ne ").append(k).append(' ').append(v)); if (abierto != null) s.append("\nx ").append(abierto.a).append(' ').append(abierto.b).append(' ').append(abierto.grado).append(' ').append(abierto.desde).append(' ').append(abierto.hasta).append(' ').append(abierto.causa); return s.toString();
    }
    private static String n(double v) { return String.format(Locale.ROOT, "%.3f", v); }
    /** Lo que no entiende lo salta: un mundo de otra version no se pierde por esto. */
    public void lee(String t) {
        for (String x : t.split("\n")) try { String[] q = x.split(" "); switch (q[0]) {
            case "d" -> { dia = i(q[1]); ultimo = i(q[2]); huella = i(q[3]); huellaHasta = i(q[4]); } case "h" -> { for (int j = 0; j < 5; j++) hoy[j] = Double.parseDouble(q[j + 1]); } case "c" -> { for (int j = 0; j < 5; j++) cerca[j] = Double.parseDouble(q[j + 1]); }
            case "a" -> afin.put(i(q[1]), Double.parseDouble(q[2])); case "p" -> par.put(i(q[1]), new double[] {Double.parseDouble(q[2]), i(q[3]), i(q[4])}); case "e" -> eco.put(i(q[1]), q[2]); case "x" -> { if (TODAS.containsKey(i(q[1])) && TODAS.containsKey(i(q[2]))) abierto = new Asunto(i(q[1]), i(q[2]), i(q[3]), i(q[4]), i(q[5]), q[6]); } default -> { } } } catch (RuntimeException e) { /* una linea que no se entiende */ }
    }
    private static int i(String s) { return Integer.parseInt(s); }
}
