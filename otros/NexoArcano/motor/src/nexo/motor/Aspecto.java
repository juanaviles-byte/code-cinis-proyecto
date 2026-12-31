package nexo.motor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import nexo.ficha.Ficha;

/**
 * Cómo se viste el libro: papel, tinta, brasa, cuero, metal, pieza grande, ambiente, dibujo vivo y gesto.
 * Todo sale de un archivo de texto en «aspectos/». Agregar una clase es agregar un archivo: el motor no cambia.
 */
public final class Aspecto {
    /** La veta del lomo en uno de sus tres estados. */
    public static final class Brasa { public int roca = 0x1c1613, borde = 0x3a0d04, lava = 0xff6a10, vivo = 0xffc04a, grieta = 0xff5a0c, hoja; public float calor = 1; }
    public static final class Caja { public String material; public int grupo; public float x, y, z, ax, ay, az, luz; public int color; }
    /** Una parte de la pieza grande que se mece alrededor de su punto de apoyo. */
    public static final class Grupo { public float x, y, z, mece; public boolean sombra = true; }
    /** Dibujo de cuadritos que vive en la página. */
    public static final class Dibujo { public final List<String> filas = new ArrayList<>(); public final Map<Character, float[]> tintas = new HashMap<>(); public int ancho; }

    /** Lo que comparte con Bloques. */ public Ficha ficha;
    public String id = "", nombre = "", gesto = "", signos = "espiral"; public boolean llama;
    public int papelI = 0xffffff, papelD = 0xffffff, tintaI = 0x241712, tintaD = 0x241712, cuero = 0xffffff, metal = 0xffffff, canto = 0xffffff, luz = 0xffffff, chispaA = 0xffb52e, chispaB = 0xe2480b, vueloA, vueloB; public int vuelo; public String flota = "";
    public final Brasa viva = new Brasa(), apagada = new Brasa(), mala = new Brasa();
    public final List<Caja> tapa = new ArrayList<>(), pieza = new ArrayList<>(); public final Grupo[] grupos = {new Grupo(), new Grupo(), new Grupo(), new Grupo()};
    public final Dibujo dibujo = new Dibujo();
    /** Colores del árbol (corteza, veta encendida, hoja o 0, fruto) y de la isla de la misión (suelo, senda, copas, espino). */
    public int[] arbol = {0x2a2321, 0xff7a1c, 0, 0xffb040}, senda = {0x6fae3e, 0xc2a066, 0x3f7d2c, 0x5a3a22};
    /** Dónde va mi emblema en la tapa: distancia al lomo, salida, altura y lado. */
    public float[] marca = {4.3f, .14f, .55f, 4.9f}; /** Si la tapa lleva la hebilla de cobre. */ public boolean hebilla = true;
    /** Sus seis objetos (los que no describe quedan como los del libro inicial), los adornos de la tapa abierta y el cuero de cada lado. */
    final Map<String, List<Formas.Forma>> objetos = new HashMap<>(); final Map<String, float[]> fichas = new HashMap<>(); final List<Formas.Forma> marco = new ArrayList<>();
    String cubierta = "cuero"; int cubreI = 0xffffff, cubreD = 0xffffff; /** Eje de la palanca: punto, dirección y cuánto gira. */ float[] eje = {0, 1.9f, 0, 0, 1}; int farol = 0xffb05a;
    /** Título y párrafos de la portada, y los de la página de su gesto. */
    public String[] portada = {"Hola"}, pagina = {"Página en blanco", "Espera tu oficio. Cuando lo elijas, aquí aprenderás su gesto."};

    public static Aspecto leer(InputStream en, Ficha ficha) throws IOException {
        Aspecto a = new Aspecto(); a.ficha = ficha; a.id = ficha.id; a.nombre = ficha.nombre; a.portada = new String[] {ficha.saludo, ficha.frase}; arde(a.viva, ficha, Ficha.VIVA); arde(a.apagada, ficha, Ficha.APAGADA); arde(a.mala, ficha, Ficha.MALA); BufferedReader r = new BufferedReader(new InputStreamReader(en, StandardCharsets.UTF_8)); boolean dibuja = false; int n = 0;
        for (String l; (l = r.readLine()) != null; ) { n++; try {
            if (dibuja) { if (l.equals("fin")) { dibuja = false; continue; } a.dibujo.filas.add(l); a.dibujo.ancho = Math.max(a.dibujo.ancho, l.length()); continue; }
            l = l.trim(); if (l.isEmpty() || l.startsWith("#")) continue; if (l.equals("dibujo")) { dibuja = true; continue; }
            int c = l.indexOf(' '); String k = l.substring(0, c), v = l.substring(c + 1).trim(); String[] p = v.split("\\s+");
            switch (k) {
                case "gesto": a.gesto = v; break; case "signos": a.signos = v; break; case "vivo": a.llama = v.equals("llama"); break;
                case "papel": a.papelI = hex(p[0]); a.papelD = hex(p[1]); break; case "tinta": a.tintaI = hex(p[0]); a.tintaD = hex(p[1]); break;
                case "cuero": a.cuero = a.cubreI = a.cubreD = hex(p[0]); break; case "cubierta": a.cubierta = p[0]; a.cubreI = hex(p[1]); a.cubreD = hex(p[2]); break;
                case "objeto": a.objetos.computeIfAbsent(p[0], x -> new ArrayList<>()).add(Formas.leer(p, 1)); break; case "ficha": a.fichas.put(p[0], new float[] {f(p[1]), f(p[2]), f(p[3]), f(p[4])}); break; case "eje": a.eje = new float[] {f(p[0]), f(p[1]), f(p[2]), f(p[3]), f(p[4])}; break; case "farol": a.farol = hex(p[0]); break;
                case "marco": { Formas.Forma q = Formas.leer(p, 2); String[] d = p[0].split("/"); q.donde = d[0]; q.paso = d.length > 1 ? f(d[1]) : 0; q.lado = p[1].charAt(0); a.marco.add(q); break; }
                case "metal": a.metal = hex(p[0]); break; case "canto": a.canto = hex(p[0]); break; case "luz": a.luz = hex(p[0]); break;
                case "chispas": a.chispaA = hex(p[0]); a.chispaB = hex(p[1]); break; case "flota": a.flota = p[0]; a.vuelo = Integer.parseInt(p[1]); a.vueloA = hex(p[2]); a.vueloB = hex(p[3]); break;
                case "brasa": brasa(p[0].equals("viva") ? a.viva : p[0].equals("apagada") ? a.apagada : a.mala, p); break;
                case "tapa": case "pieza": { Caja q = new Caja(); int i = 1; if (k.equals("tapa")) q.material = p[0]; else { q.material = p[0]; q.grupo = Integer.parseInt(p[1]); i = 2; } q.x = f(p[i]); q.y = f(p[i + 1]); q.z = f(p[i + 2]); q.ax = f(p[i + 3]); q.ay = f(p[i + 4]); q.az = f(p[i + 5]); q.color = hex(p[i + 6]); q.luz = p.length > i + 7 ? f(p[i + 7]) : 0; (k.equals("tapa") ? a.tapa : a.pieza).add(q); break; }
                case "grupo": { Grupo g = a.grupos[Integer.parseInt(p[0])]; g.x = f(p[1]); g.y = f(p[2]); g.z = f(p[3]); g.mece = f(p[4]); g.sombra = p.length < 6 || !p[5].equals("sinsombra"); break; }
                case "color": a.dibujo.tintas.put(p[0].charAt(0), new float[] {hex(p[1]), f(p[2]), f(p[3]), f(p[4])}); break; // color, luz, relieve y si se mece (1) o late (2)
                case "arbol": a.arbol = cuatro(p); break; case "marca": a.marca = new float[] {f(p[0]), f(p[1]), f(p[2]), f(p[3])}; break; case "hebilla": a.hebilla = v.equals("si"); break; case "senda": a.senda = cuatro(p); break; case "ayuda": a.portada = new String[] {ficha.saludo, ficha.frase, v}; break; case "pagina": a.pagina = (ficha.artefacto.isEmpty() ? v : ficha.artefacto + "|" + v).split(" *\\| *", -1) /* no \\s: en Android se come el espacio que no se parte, y una clase prestada quedaba sin renglones */; break;
                default: throw new IOException("no conozco «" + k + "»");
            }
        } catch (RuntimeException e) { throw new IOException("renglón " + n + " del aspecto: " + l, e); } }
        return a;
    }
    /** Los colores de la veta salen de la ficha. En las clases de dos pilares, las grietas llevan el color del segundo. */
    private static void arde(Brasa b, Ficha f, int e) { int[] t = f.brasa[e]; b.borde = tono(t[2], e == Ficha.VIVA ? .4f : .87f); b.lava = t[3]; b.vivo = t[4]; int c = t[2], m = Math.max(1, Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255))); b.grieta = f.pilares.length > 1 ? tono(c, Math.max(1, 190f / m)) : t[3]; }
    private static int tono(int c, float k) { int r = 0; for (int s = 16; s >= 0; s -= 8) r |= Math.min(255, Math.round((c >> s & 255) * k)) << s; return r; }
    /** Aquí solo va lo propio del dibujo: la roca, las hojas y cuánto calienta. */
    private static void brasa(Brasa b, String[] p) { for (int i = 1; i < p.length; i++) { String[] q = p[i].split("="); switch (q[0]) { case "roca": b.roca = hex(q[1]); break; case "hoja": b.hoja = hex(q[1]); break; case "calor": b.calor = f(q[1]); break; default: throw new IllegalArgumentException(q[0]); } } }
    private static int[] cuatro(String[] p) { return new int[] {hex(p[0]), hex(p[1]), hex(p[2]), hex(p[3])}; }
    private static int hex(String s) { return Integer.parseInt(s, 16); }
    private static float f(String s) { return Float.parseFloat(s); }

    /** Nombres internos de Code Cinis. Hasta la 0.4.5 se guardaban cortos: lo guardado así sigue abriendo su libro. */
    private static final Map<String, String> ANTES = Map.of("alquimista", "gran_alquimista", "botanico", "botanico_de_ceniza", "juez", "juez_crepuscular", "deuda", "caballero_de_la_deuda");
    public static String completo(String id) { return ANTES.getOrDefault(id, id); }

    /** Los nombres de archivo de todas las clases disponibles. */
    public static List<String> lista(InputStream en) throws IOException { ByteArrayOutputStream s = new ByteArrayOutputStream(); byte[] b = new byte[2048]; for (int n; (n = en.read(b)) > 0; ) s.write(b, 0, n); return Ficha.lista(new String(s.toByteArray(), StandardCharsets.UTF_8)); }

    static int mezcla(int a, int b, float t) { if (a == b || t <= 0) return a; if (t >= 1) return b; int r = 0; for (int s = 16; s >= 0; s -= 8) r |= Math.round(Mate.mezcla(a >> s & 255, b >> s & 255, t)) << s; return r; }
    static void lineal(int c, float[] r) { for (int i = 0; i < 3; i++) r[i] = LINEAL[c >> (16 - 8 * i) & 255]; }
    private static final float[] LINEAL = new float[256]; static { for (int i = 0; i < 256; i++) LINEAL[i] = (float) Math.pow(i / 255.0, 2.2); }
}
