package nexo.nuevo;

import java.util.*;

/** Los textos fijos, los mismos archivos que lleva el juego. Uno que todavía no está completo no aparece: la página que lo necesita no se muestra. */
public final class Textos {
    public static final class Foto { public int[] px; public int an, al;
        /** Lee un PNG de los nuestros: ocho por canal, rojo, verde, azul y alfa, sin entrelazar. */
        public static Foto leer(byte[] b) throws java.io.IOException {
            Foto f = new Foto(); int i = 8; java.io.ByteArrayOutputStream z = new java.io.ByteArrayOutputStream(); while (i + 8 <= b.length) { int n = num(b, i); String t = new String(b, i + 4, 4, java.nio.charset.StandardCharsets.US_ASCII); if (t.equals("IHDR")) { f.an = num(b, i + 8); f.al = num(b, i + 12); if (b[i + 16] != 8 || b[i + 17] != 6 || b[i + 20] != 0) throw new java.io.IOException("ese dibujo no es de los nuestros"); } else if (t.equals("IDAT")) z.write(b, i + 8, n); i += n + 12; }
            int l = f.an * 4; byte[] v = new byte[l], a = new byte[l]; f.px = new int[f.an * f.al]; try (java.io.DataInputStream e = new java.io.DataInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(z.toByteArray())))) { for (int y = 0; y < f.al; y++) { int filtro = e.readUnsignedByte(); e.readFully(v); for (int x = 0; x < l; x++) { int q = x < 4 ? 0 : v[x - 4] & 255, r = a[x] & 255, s = x < 4 ? 0 : a[x - 4] & 255, m = 0; if (filtro == 1) m = q; else if (filtro == 2) m = r; else if (filtro == 3) m = (q + r) / 2; else if (filtro == 4) { int p = q + r - s, pa = Math.abs(p - q), pb = Math.abs(p - r), pc = Math.abs(p - s); m = pa <= pb && pa <= pc ? q : pb <= pc ? r : s; } v[x] += (byte) m; } for (int x = 0; x < f.an; x++) f.px[y * f.an + x] = (v[x * 4 + 3] & 255) << 24 | (v[x * 4] & 255) << 16 | (v[x * 4 + 1] & 255) << 8 | v[x * 4 + 2] & 255; byte[] t = a; a = v; v = t; } } return f;
        }
        private static int num(byte[] b, int i) { return (b[i] & 255) << 24 | (b[i + 1] & 255) << 16 | (b[i + 2] & 255) << 8 | b[i + 3] & 255; } } public interface Trae { String texto(String nombre) throws java.io.IOException; /** Un dibujo, en alfa, rojo, verde y azul. */ Foto foto(String nombre) throws java.io.IOException; }
    private final Trae trae; private final Map<String, List<String[]>> leidos = new HashMap<>();
    public Textos(Trae t) { trae = t; }
    /** Los renglones de un archivo, partidos en columnas. Vacío si no está. */
    public List<String[]> de(String archivo) { return leidos.computeIfAbsent(archivo, a -> { List<String[]> r = new ArrayList<>(); String s = crudo(a); for (String l : s.split("\r?\n")) { if (l.trim().isEmpty() || l.trim().startsWith("#")) continue; String[] p = l.split("\\|", -1); for (int i = 0; i < p.length; i++) p[i] = p[i].trim(); r.add(p); } return r; }); }
    private final Map<String, Modelo> modelos = new HashMap<>();
    /** Una figura de cajas: «ruta.txt», «ruta.png» y «ruta_luz.png». Nada si falta. */ public Modelo modelo(String ruta) { if (modelos.containsKey(ruta)) return modelos.get(ruta); Modelo m = null; try { Foto a = trae.foto(ruta + ".png"), b = null; try { b = trae.foto(ruta + "_luz.png"); } catch (java.io.IOException sinLuz) { } m = new Modelo(trae.texto(ruta + ".txt"), a.px, b == null ? null : b.px, a.an, a.al); } catch (java.io.IOException | RuntimeException e) { m = null; } modelos.put(ruta, m); return m; } public Foto foto(String n) { try { return trae.foto(n); } catch (java.io.IOException e) { return null; } }
    public String crudo(String archivo) { try { return trae.texto(archivo); } catch (java.io.IOException e) { return ""; } }
    private final Map<String, Map<String, String>> dichos = new HashMap<>();
    /** Una frase de un archivo «"clave": "frase"». Vacía si no está. */ public String dicho(String archivo, String clave) { return dichos.computeIfAbsent(archivo, a -> { Map<String, String> r = new HashMap<>(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(crudo(a)); while (m.find()) r.put(m.group(1), m.group(2).replace("\\\"", "\"").replace("\\n", " ").replace("%%", "%")); return r; }).getOrDefault(clave, ""); }
    /** Los elementos «{…}» de un archivo, cada uno con sus frases. */ public List<Map<String, String>> grupos(String archivo) { List<Map<String, String>> l = new ArrayList<>(); java.util.regex.Matcher g = java.util.regex.Pattern.compile("\\{([^{}]*)\\}").matcher(crudo(archivo)); while (g.find()) { Map<String, String> r = new HashMap<>(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"").matcher(g.group(1)); while (m.find()) r.put(m.group(1), m.group(2)); l.add(r); } return l; }
    public boolean hay(String archivo) { return !de(archivo).isEmpty(); }
    /** El renglón que empieza con ese nombre, o nada. */ public String[] uno(String archivo, String id) { for (String[] p : de(archivo)) if (p[0].equals(id)) return p; return null; }
    /** La columna de ese renglón; si no está, nada. */ public String dice(String archivo, String id, int columna) { String[] p = uno(archivo, id); return p == null || columna >= p.length ? "" : p[columna]; }
}
