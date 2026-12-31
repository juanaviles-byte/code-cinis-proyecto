package com.codecinis.core.vestuario;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Las piezas con que se viste a un ser que ya existe, leídas de {@code assets/codecinis/vestuario/<archivo>.txt}. No conoce
 * Minecraft. El formato está en {@code VESTUARIO.md}. Todo en píxeles: X a su izquierda, Y desde los pies, Z negativo adelante.
 */
public final class Vestuario {
    /** Lado de la hoja de materiales y de cada cuadro. */
    public static final int HOJA = 512, CUADRO = 32;

    public record Material(String nombre, int lugar, String grano, int[] color) { }
    public record Parte(char letra, String ruta, float x, float y, float z) { }
    /** Una caja del cuerpo de base: lo que queda adentro no se dibuja. */
    public record Caja(char parte, float x, float y, float z, float w, float h, float d) { }
    public record Ser(String nombre, String id, int tope, int lejos, int turno, List<Parte> partes, List<Caja> cajas) {
        public int parte(char c) { for (int i = 0; i < partes.size(); i++) if (partes.get(i).letra == c) return i; return -1; }
    }
    /** Un término: a qué se suma (0 a 6), cuánto, y por qué señales se multiplica. */
    record Termino(int que, float cuanto, int[] senal, float[] n, float[] d, float[] desde, boolean[] alReves) { }
    record Grupo(String nombre, char parte, float x, float y, float z, List<Termino> mueve, Termino solo) { }
    record Cubo(String donde, float x, float y, float z, float w, float h, float d, String color, boolean espejo, float gx, float gy, float gz, float tono, boolean luz, boolean detalle, boolean fijo, int edad) { }
    public record Pieza(String nombre, String zona, List<Grupo> grupos, List<Cubo> cubos) {
        public int cuantos() { int n = 0; for (Cubo c : cubos) n += c.espejo ? 2 : 1; return n; }
    }
    /** Quién es: su paleta, lo que dice y entre qué se elige en cada zona. */
    public record Identidad(String nombre, String ser, int numero, String a, String b, String visible, String frase, Map<String, List<String>> lleva) { }

    public final Map<String, Material> materiales = new LinkedHashMap<>();
    public final Map<String, Ser> seres = new LinkedHashMap<>();
    public final Map<String, Pieza> piezas = new LinkedHashMap<>();
    public final Map<String, Identidad> identidades = new LinkedHashMap<>();

    public static Vestuario lee(String... archivos) {
        Vestuario v = new Vestuario();
        for (String a : archivos) {
            try (InputStream en = Vestuario.class.getResourceAsStream("/assets/codecinis/vestuario/" + a + ".txt")) {
                if (en == null) throw new IllegalArgumentException("falta el vestuario «" + a + "»");
                v.suma(a, new String(en.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
        return v;
    }

    private static Vestuario comun;

    /** El de todo el mod: los materiales y los seres que estén. Se lee una vez, la primera que alguien lo pide. */
    public static synchronized Vestuario comun() {
        if (comun == null) { List<String> l = new ArrayList<>(); for (String a : List.of("materiales", "golems", "monstruos")) if (Vestuario.class.getResource("/assets/codecinis/vestuario/" + a + ".txt") != null) l.add(a); comun = lee(l.toArray(new String[0])); }
        return comun;
    }

    private String[] sigue;
    private int linea;

    public Vestuario suma(String archivo, String texto) {
        Pieza pieza = null; Ser ser = null; Identidad id = null;
        linea = 0;
        for (String cruda : texto.split("\r?\n")) {
            linea++;
            int k = cruda.indexOf(" #"); // el color va sin «#»: así un comentario al final no se confunde
            String l = (k >= 0 ? cruda.substring(0, k) : cruda).trim();
            if (l.isEmpty() || l.startsWith("#")) continue;
            String[] p = sigue = l.split("\\s+");
            try {
                switch (p[0]) {
                    case "material" -> { if (materiales.size() >= 256 && !materiales.containsKey(p[1])) throw new IllegalArgumentException("no caben más de 256 materiales");
                        int[] c = new int[4]; for (int i = 0; i < 4; i++) c[i] = Integer.parseInt(p[3 + i], 16);
                        Material v = materiales.get(p[1]); materiales.put(p[1], new Material(p[1], v == null ? materiales.size() : v.lugar, p[2], c)); }
                    case "ser" -> { ser = new Ser(p[1], p[2], (int) opcion("tope", 40), (int) opcion("lejos", 32), (int) opcion("turno", 1), new ArrayList<>(), new ArrayList<>()); seres.put(p[1], ser); }
                    case "caja" -> ser.cajas.add(new Caja(p[1].charAt(0), f(p[2]), f(p[3]), f(p[4]), f(p[5]), f(p[6]), f(p[7])));
                    case "parte" -> ser.partes.add(new Parte(p[1].charAt(0), p[2], f(p[3]), f(p[4]), f(p[5])));
                    case "pieza" -> { pieza = new Pieza(p[1], p[2], new ArrayList<>(), new ArrayList<>()); if (piezas.put(p[1], pieza) != null) throw new IllegalArgumentException("pieza repetida: " + p[1]); }
                    case "g" -> { List<Termino> m = new ArrayList<>(); Termino solo = null;
                        for (int i = 6; i < p.length; i++) if (p[i].startsWith("solo=")) solo = termino("s:1*" + p[i].substring(5)); else m.add(termino(p[i]));
                        pieza.grupos.add(new Grupo(p[1], p[2].charAt(0), f(p[3]), f(p[4]), f(p[5]), m, solo)); }
                    case "c" -> { String[] r = texto("r", "0,0,0").split(",");
                        pieza.cubos.add(new Cubo(p[1], f(p[2]), f(p[3]), f(p[4]), f(p[5]), f(p[6]), f(p[7]), p[8], hay("e"), f(r[0]), f(r[1]), f(r[2]), opcion("t", 1), hay("l"), hay("d"), hay("f"), (int) opcion("edad", 1))); }
                    case "identidad" -> { id = new Identidad(p[1], p[2], Integer.parseInt(p[3]), texto("A", ""), texto("B", ""), "", "", new LinkedHashMap<>()); identidades.put(p[1], id); }
                    case "dice" -> { String[] q = l.substring(5).split("\\|", 2); id = new Identidad(id.nombre, id.ser, id.numero, id.a, id.b, q[0].trim(), q[1].trim(), id.lleva); identidades.put(id.nombre, id); }
                    case "lleva" -> id.lleva.put(p[1], List.of(p[2].split(",")));
                    default -> throw new IllegalArgumentException("no entiendo «" + p[0] + "»");
                }
            } catch (RuntimeException e) { throw new IllegalArgumentException(archivo + ".txt, renglón " + linea + ": " + e.getMessage(), e); }
        }
        return this;
    }

    /** Todo lo que falta o sobra, en frases. Vacío: está bien. */
    public List<String> revisa() {
        List<String> mal = new ArrayList<>();
        for (Identidad i : identidades.values()) {
            Ser s = seres.get(i.ser);
            if (s == null) { mal.add(i.nombre + ": no existe el ser " + i.ser); continue; }
            for (String m : List.of(i.a, i.b)) if (!materiales.containsKey(m)) mal.add(i.nombre + ": falta el material " + m);
            i.lleva.forEach((zona, l) -> { for (String n : l) { if (n.equals("-")) continue; Pieza p = piezas.get(n);
                if (p == null) { mal.add(i.nombre + ": falta la pieza " + n); continue; }
                for (Grupo g : p.grupos) if (s.parte(g.parte) < 0) mal.add(n + ": el ser no tiene la parte " + g.parte);
                for (Cubo c : p.cubos) { boolean grupo = p.grupos.stream().anyMatch(g -> g.nombre.equals(c.donde)); if (!grupo && (c.donde.length() != 1 || s.parte(c.donde.charAt(0)) < 0)) mal.add(n + ": no sé dónde queda " + c.donde);
                    if (!c.color.matches("A|B|SUELO") && !materiales.containsKey(c.color)) mal.add(n + ": falta el material " + c.color); } } });
        }
        return mal;
    }

    public Identidad identidad(String n) { Identidad i = identidades.get(n); if (i == null) throw new IllegalArgumentException("no conozco la identidad «" + n + "»"); return i; }
    public Identidad identidad(String ser, int numero) { for (Identidad i : identidades.values()) if (i.numero == numero && i.ser.equals(ser)) return i; return null; }
    public Ser ser(String n) { return seres.get(n); }

    private Termino termino(String s) {
        int k = s.indexOf(':'); String que = s.substring(0, k); String[] x = s.substring(k + 1).split("\\*");
        int q = List.of("rx", "ry", "rz", "tx", "ty", "tz", "s").indexOf(que); if (q < 0) throw new IllegalArgumentException("no conozco el movimiento «" + que + "»");
        int n = x.length - 1; int[] cual = new int[n]; float[] a = new float[n], b = new float[n], e = new float[n]; boolean[] rev = new boolean[n];
        for (int i = 0; i < n; i++) { String w = x[i + 1]; if (w.startsWith("!")) { rev[i] = true; w = w.substring(1); } String[] y = w.split("/");
            cual[i] = Arrays.asList(Senales.NOMBRES).indexOf(y[0]); if (cual[i] < 0) throw new IllegalArgumentException("no conozco la señal «" + y[0] + "»"); a[i] = y.length > 1 ? f(y[1]) : 0; b[i] = y.length > 2 ? f(y[2]) : 0; e[i] = y.length > 3 ? f(y[3]) : 0;
            if (cual[i] < 5 && a[i] <= 0 || cual[i] > 1 && cual[i] < 5 && b[i] <= 0) throw new IllegalArgumentException("a «" + y[0] + "» le falta cada cuánto"); }
        return new Termino(q, f(x[0]), cual, a, b, e, rev);
    }
    private boolean hay(String o) { for (int i = 1; i < sigue.length; i++) if (sigue[i].equals(o)) return true; return false; }
    private String texto(String o, String si) { for (String s : sigue) if (s.startsWith(o + "=")) return s.substring(o.length() + 1); return si; }
    private float opcion(String o, float si) { String s = texto(o, null); return s == null ? si : f(s); }
    private static float f(String s) { return Float.parseFloat(s); }
}
