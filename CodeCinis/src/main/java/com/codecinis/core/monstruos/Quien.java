package com.codecinis.core.monstruos;

import com.codecinis.core.vestuario.Puesta;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Quién es cada monstruo: qué es según su relación con el mundo, y cuál de sus historias le tocó. Se lee de
 * {@code vestuario/monstruos_quien.txt}. No conoce Minecraft. De la semilla sale siempre el mismo cuerpo.
 */
public final class Quien {
    /** Una parte de su cuerpo hecha de piezas nuestras. {@code lado}: 0 fija, 1 va del lado que le tocó a él, 2 elige el suyo. */
    public record Zona(String nombre, String[] piezas, String[][] tonos, int lado, boolean cae, String rompe) { }
    /** Algo que hace solo este: cuándo, con qué gesto y cómo se cuenta. */
    public record Mana(Cosa cuando, Verbo verbo, String dice) { }
    /** Cómo le cambió una parte del cuerpo: escala, corrimiento (medidas del modelo, Y abajo), giro en radianes, y si la dibujamos nosotros. */
    public record Hueso(float sx, float sy, float sz, float dx, float dy, float dz, float rx, float ry, float rz, boolean oculta) { }

    public final String ser, nombre, frase; public final int historia, numero;
    public final Map<Character, Hueso> huesos = new LinkedHashMap<>();
    /** Adelante, de lado, giro, cabeza y ladeo de la cabeza, en radianes. */
    public final float[] postura = new float[5];
    public final List<Zona> zonas = new ArrayList<>(); public final Mana[] manas = new Mana[2];
    /** Lo que suelta si se hizo fama («minecraft» y cuántos), y dónde sale más: dígitos de lugar, y «A» cerca de una aldea. */
    public String suelta = "", sale = ""; public int cuantos = 1;
    public Verbo aviso = Verbo.EMPINA; public String avisoDice = "";

    private Quien(String ser, int historia, String nombre, String frase, int numero) { this.ser = ser; this.historia = historia; this.nombre = nombre; this.frase = frase; this.numero = numero; }

    private static final Map<String, List<Quien>> TODOS = new LinkedHashMap<>();
    private static final List<Quien> LISTA = new ArrayList<>();
    private static final Map<String, float[]> MEDIOS = new HashMap<>();
    static {
        Map<String, List<String>> lleva = new HashMap<>(); String id = "";
        for (String l : lee("monstruos")) if (l.startsWith("identidad ")) id = l.split(" ")[1]; else if (l.startsWith(" lleva ")) { String[] p = l.trim().split(" "); lleva.put(id + "/" + p[1], List.of(p[2].split(","))); }
        Quien q = null; int n = 0;
        for (String l : lee("monstruos_quien")) {
            if (l.isBlank() || l.startsWith("#")) continue;
            String[] p = l.trim().split(" ");
            switch (p[0]) {
                case "quien" -> { String[] t = l.split("\\|"); q = new Quien(p[1], Integer.parseInt(p[2]), t[1].trim(), t[2].trim(), LISTA.size()); LISTA.add(q); TODOS.computeIfAbsent(p[1], k -> new ArrayList<>()).add(q); n = 0; }
                case "hueso" -> { float[] a = numeros(p, 2, 10); float r = (float) (Math.PI / 180); q.huesos.put(p[1].charAt(0), new Hueso(a[0], a[1], a[2], a[3], -a[4], a[5], a[6] * r, a[7] * r, a[8] * r, a[9] != 0)); }
                case "mundo" -> { String[] o = p[1].split("\\*"); q.suelta = "minecraft:" + o[0]; q.cuantos = o.length > 1 ? Integer.parseInt(o[1]) : 1; q.sale = p[2]; }
                case "postura" -> { float[] a = numeros(p, 1, 5); for (int i = 0; i < 5; i++) q.postura[i] = a[i] * (float) (Math.PI / 180); }
                case "zona" -> { List<String> f = lleva.get(q.ser + "_" + q.historia + "/" + p[1]); String[] t = p[5].split(","); String[][] tonos = new String[t.length][]; for (int i = 0; i < t.length; i++) tonos[i] = t[i].split(":");
                    q.zonas.add(new Zona(p[1], f.toArray(new String[0]), tonos, p[2].equals("lado") ? 1 : p[2].equals("libre") ? 2 : 0, p[3].equals("cae"), p[4])); }
                case "forma" -> MEDIOS.put(p[1], new float[] {Float.parseFloat(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]), p[2].charAt(0)});
                case "mana" -> q.manas[n++] = new Mana(Cosa.valueOf(p[1]), Verbo.valueOf(p[2]), l.trim().split(" ", 4)[3]);
                case "aviso" -> { q.aviso = Verbo.valueOf(p[1]); q.avisoDice = l.trim().split(" ", 3)[2]; }
                default -> throw new IllegalStateException("monstruos_quien.txt: " + l);
            }
        }
    }
    private static float[] numeros(String[] p, int desde, int n) { float[] a = new float[n]; for (int i = 0; i < n; i++) a[i] = Float.parseFloat(p[desde + i]); return a; }
    private static List<String> lee(String a) {
        try (InputStream en = Quien.class.getResourceAsStream("/assets/codecinis/vestuario/" + a + ".txt")) { return List.of(new String(en.readAllBytes(), StandardCharsets.UTF_8).split("\n")); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }

    public static List<Quien> todos() { return LISTA; }
    /** Las historias de ese monstruo; vacía si no se lo toca. */
    public static List<Quien> de(String ser) { return TODOS.getOrDefault(ser, List.of()); }
    /** Nulo si no existe. */
    public static Quien de(String ser, int historia) { List<Quien> l = de(ser); return historia < 0 || historia >= l.size() ? null : l.get(historia); }

    /** Qué historia le toca: el lugar la inclina, no la obliga. {@code azar} entre 0 y 1. */
    public static Quien sale(String ser, int lugar, boolean aldea, double azar) {
        List<Quien> l = de(ser); int total = 0; for (Quien q : l) total += q.peso(lugar, aldea); double k = azar * total;
        for (Quien q : l) if ((k -= q.peso(lugar, aldea)) < 0) return q; return l.isEmpty() ? null : l.get(l.size() - 1);
    }
    private int peso(int lugar, boolean aldea) { return sale.indexOf('0' + lugar) >= 0 || aldea && sale.indexOf('A') >= 0 ? 3 : 2; }

    static int az(long s, int n) { long h = (s + 0x5DEECE66DL) * 0x9E3779B97F4A7C15L + n * 0xC2B2AE3D27D4EB4FL; h ^= h >>> 32; h *= 0xBF58476D1CE4E5B9L; return (int) (h >>> 40) & 0xffffff; }

    /** Si le tocó del otro lado: todo su cuerpo va en espejo. */
    public boolean zurdo(long semilla) { return (az(semilla, 90) & 1) == 1; }
    private boolean espejo(long semilla, int i) { int l = zonas.get(i).lado; return l == 1 && zurdo(semilla) || l == 2 && (az(semilla, i * 8 + 4) & 1) == 1; }

    /** Las piezas de su cuerpo. {@code caidas}: un bit por zona perdida. */
    public List<Puesta> viste(long semilla, int caidas) {
        List<Puesta> r = new ArrayList<>(zonas.size());
        for (int i = 0; i < zonas.size(); i++) {
            Zona z = zonas.get(i); int forma = forma(semilla, i); if ((caidas >> i & 1) != 0 && z.cae || z.piezas[forma].equals("-")) continue;
            String[] t = z.tonos[az(semilla, i * 8 + 1) % z.tonos.length]; r.add(new Puesta(z.piezas[forma], t[0], t[1], 0, 0, espejo(semilla, i)));
        }
        return r;
    }
    public int forma(long semilla, int zona) { return az(semilla, zona * 8) % zonas.get(zona).piezas.length; }

    private static final Map<Character, Character> OTRA = Map.of('D', 'I', 'I', 'D', 'E', 'Z', 'Z', 'E');
    /** Cómo le quedó esa parte, contando su lado y su talla (de 0,94 a 1,06). Nulo: como en el juego. */
    public Hueso hueso(char parte, long semilla) {
        boolean z = zurdo(semilla); Hueso h = huesos.get(z ? OTRA.getOrDefault(parte, parte) : parte); if (h == null) return null; if (!z) return h;
        return new Hueso(h.sx, h.sy, h.sz, -h.dx, h.dy, h.dz, h.rx, -h.ry, -h.rz, h.oculta);
    }

    /** La zona que da hacia ese lado (X a su izquierda, Y arriba, Z atrás), entre las que todavía pueden gastarse; −1 si ninguna. */
    public int zonaHacia(long semilla, int perdidas, float x, float y, float z) {
        int r = -1; float mas = -1e9F;
        for (int i = 0; i < zonas.size(); i++) {
            float[] c = medio(zonas.get(i).piezas[forma(semilla, i)]); if ((perdidas >> i & 1) != 0 || c == null) continue;
            float a = c[0] * (espejo(semilla, i) ? -1 : 1), b = c[1] - alto(ser), d = c[2], k = (float) Math.sqrt(a * a + b * b + d * d) + 2, p = (a * x + b * y + d * z) / k; if (p > mas) { mas = p; r = i; }
        }
        return r;
    }
    private static float alto(String ser) { return switch (ser) { case "arana", "cueva" -> 9; case "slime" -> 4; case "fantasma" -> 25; case "enderman" -> 24; default -> 15; }; }
    /** El centro de una pieza (x, y, z) y la letra de la parte donde más pesa. */
    public static float[] medio(String pieza) { return MEDIOS.get(pieza); }
    /** Dónde queda el centro de esa zona en él; nulo si ahí no lleva nada. */
    public float[] medio(long semilla, int zona) { float[] m = medio(zonas.get(zona).piezas[forma(semilla, zona)]); return m == null || !espejo(semilla, zona) ? m : new float[] {-m[0], m[1], m[2], OTRA.getOrDefault((char) m[3], (char) m[3])}; }
    public int porte(long semilla) { return az(semilla, 97) % 4; }

    /** El cuerpo como se ve. {@code detalle} 0: solo formas y lados; 1: también colores; 2: también porte. */
    public long cuerpo(long semilla, int detalle) {
        long h = numero + 1; h = h * 2 + (zurdo(semilla) ? 1 : 0);
        for (int i = 0; i < zonas.size(); i++) { Zona z = zonas.get(i); int f = forma(semilla, i); h = h * 10 + f; if (z.piezas[f].equals("-")) continue; if (z.lado == 2) h = h * 2 + (espejo(semilla, i) ? 1 : 0); if (detalle > 0) h = h * 13 + az(semilla, i * 8 + 1) % z.tonos.length; }
        return detalle > 1 ? h * 4 + porte(semilla) : h;
    }
}
