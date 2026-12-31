package nexo.materia;

import java.util.*;

/**
 * Los materiales y sus reacciones, leídos de archivos de texto. Agregar un material es agregar un renglón.
 *
 *   material NOMBRE FAMILIA color=rrggbb,rrggbb... [cresta=rrggbb] [densidad=n] [reparte=n] [resbala=p] [lento=p] [flota=p] [vida=n] [muere=MATERIAL:p] [arde=p] [deja=MATERIAL:p] [brota=MATERIAL:p]
 *   reaccion A B -> C D p
 *
 * «p» es la probabilidad en cada paso, de 0 a 1. «vacio» es la celda sin nada.
 */
public final class Materiales {
    public static final byte VACIO = 0, SOLIDO = 1, POLVO = 2, LIQUIDO = 3, GAS = 4, FUEGO = 5;
    /** Pared de un objeto que se mueve: siempre existe y ocupa el lugar 1. */
    public static final byte PARED = 1;
    private static final int MAX = 64; private static final List<String> FAMILIAS = Arrays.asList("vacio", "solido", "polvo", "liquido", "gas", "fuego");

    private final Map<String, Integer> lugar = new LinkedHashMap<>();
    final byte[] familia = new byte[MAX]; final int[] densidad = new int[MAX], reparte = new int[MAX], vida = new int[MAX]; final int[][] color = new int[MAX][]; final int[] cresta = new int[MAX];
    // las probabilidades se guardan de 0 a 65536, para compararlas con un azar entero
    final int[] resbala = new int[MAX], lento = new int[MAX], flota = new int[MAX], arde = new int[MAX], pMuere = new int[MAX], pDeja = new int[MAX], pBrota = new int[MAX]; final byte[] muere = new byte[MAX], deja = new byte[MAX], brota = new byte[MAX];
    /** Por cada par: en qué se convierte cada uno y con qué probabilidad. */
    final byte[] queda = new byte[MAX * MAX]; final int[] pReaccion = new int[MAX * MAX]; final boolean[] reacciona = new boolean[MAX];

    public Materiales(String... textos) {
        nuevo("vacio", VACIO); nuevo("pared", SOLIDO); List<String> renglones = new ArrayList<>(); for (String t : textos) renglones.addAll(Arrays.asList(t.split("\r?\n")));
        for (String l : renglones) { String[] p = l.trim().split("\\s+"); if (p[0].equals("material")) { int f = FAMILIAS.indexOf(p[2]); if (f < 1) throw new IllegalArgumentException("no conozco la familia «" + p[2] + "»: " + l); nuevo(p[1], (byte) f); } }
        for (String l : renglones) { l = l.trim(); if (l.isEmpty() || l.startsWith("#")) continue; String[] p = l.split("\\s+");
            if (p[0].equals("material")) propiedades(de(p[1]), p); else if (p[0].equals("reaccion")) { int a = de(p[1]), b = de(p[2]), c = de(p[4]), d = de(p[5]), q = prob(p[6]); par(a, b, c, q); par(b, a, d, q); } else throw new IllegalArgumentException("no entiendo: " + l); }
    }
    private void par(int a, int b, int queda, int p) { this.queda[a * MAX + b] = (byte) queda; pReaccion[a * MAX + b] = p; reacciona[a] = true; }
    private void nuevo(String n, byte f) { if (lugar.containsKey(n)) return; int i = lugar.size(); if (i >= MAX) throw new IllegalArgumentException("demasiados materiales"); lugar.put(n, i); familia[i] = f; color[i] = new int[] {0}; resbala[i] = 65536; }
    /** El número de un material. */
    public byte de(String n) { Integer i = lugar.get(n); if (i == null) throw new IllegalArgumentException("no conozco el material «" + n + "»"); return (byte) (int) i; }
    public boolean hay(String n) { return lugar.containsKey(n); }
    public int color(byte m, int tono) { int[] c = color[m]; return c[tono % c.length]; }
    public byte familia(byte m) { return familia[m]; }
    /** Cambia los colores de un material: para el polvo que toma los de lo que se tocó. */
    public void pintura(byte m, int... c) { color[m] = c.clone(); }
    static int prob(String s) { return Math.round(Float.parseFloat(s) * 65536); }

    private void propiedades(int m, String[] p) {
        for (int i = 3; i < p.length; i++) { String k = p[i].substring(0, p[i].indexOf('=')), v = p[i].substring(k.length() + 1);
            switch (k) {
                case "color": { String[] c = v.split(","); color[m] = new int[c.length]; for (int j = 0; j < c.length; j++) color[m][j] = tinta(c[j]); break; }
                case "cresta": cresta[m] = tinta(v); break; case "densidad": densidad[m] = Integer.parseInt(v); break; case "reparte": reparte[m] = Integer.parseInt(v); break; case "vida": vida[m] = Math.min(120, Integer.parseInt(v)); break;
                case "resbala": resbala[m] = prob(v); break; case "lento": lento[m] = prob(v); break; case "flota": flota[m] = prob(v); break; case "arde": arde[m] = prob(v); break;
                case "muere": muere[m] = de(v.split(":")[0]); pMuere[m] = prob(v.split(":")[1]); break; case "deja": deja[m] = de(v.split(":")[0]); pDeja[m] = prob(v.split(":")[1]); break; case "brota": brota[m] = de(v.split(":")[0]); pBrota[m] = prob(v.split(":")[1]); break;
                default: throw new IllegalArgumentException("no conozco la propiedad «" + k + "»");
            } }
    }
    /** rrggbb, o rrggbbaa si se transparenta. */
    private static int tinta(String s) { long v = Long.parseLong(s, 16); return s.length() > 6 ? (int) ((v & 255) << 24 | v >> 8) : 0xff000000 | (int) v; }
}
