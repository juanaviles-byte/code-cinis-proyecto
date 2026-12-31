package nexo.bloques;

import java.util.*;

/**
 * Pinta las texturas de 16×16 al abrir la app. Ninguna viene de Minecraft ni de otro mod: salen de estas recetas o de dibujos escritos en texto.
 *   textura NOMBRE RECETA color color... [opción=número]
 *   sprite NOMBRE  (letra=color ...)  y después 16 renglones de 16 letras; el punto es transparente
 */
public final class Pintor {
    public static final int L = 16;
    /** Dónde quedó cada textura: primera capa, cuadros y pasos por cuadro (20 pasos son un segundo, como en el juego). */
    static final class Tela { int capa, cuadros = 1, pasos = 1; boolean suave; }
    final List<int[]> capas = new ArrayList<>(); private final Map<String, Tela> telas = new HashMap<>();
    Pintor() { int[] b = new int[256]; Arrays.fill(b, 0xffffffff); guarda("blanco", b); telas.put("afuera", de("blanco")); }

    /** Todas las texturas en una sola tira, como la pide la gráfica. La arma el hilo que arma la clase; si no, quien la necesite. */ private java.nio.ByteBuffer tira;
    synchronized java.nio.ByteBuffer tira() { if (tira == null) { int[] t = new int[capas.size() * 256]; int k = 0; for (int[] c : capas) for (int v : sangrar(c)) t[k++] = Forma.rgba(v); java.nio.ByteBuffer b = java.nio.ByteBuffer.allocateDirect(k * 4).order(java.nio.ByteOrder.nativeOrder()); b.asIntBuffer().put(t); tira = b; } return tira; }
    synchronized void soltar() { tira = null; }
    /** Lo transparente toma el color de su vecino: así los bordes no se ensucian de negro al alejarse. */
    private static int[] sangrar(int[] a) { int[] b = a.clone(); int s = 0, n = 0, r = 0, g = 0, az = 0; for (int c : a) if (c >>> 24 > 0) { r += c >> 16 & 255; g += c >> 8 & 255; az += c & 255; n++; } if (n == 0) return b; s = r / n << 16 | g / n << 8 | az / n; for (int i = 0; i < 256; i++) if (b[i] >>> 24 == 0) b[i] = s; return b; }

    Tela de(String n) { Tela t = telas.get(n); if (t == null) throw new IllegalArgumentException("falta la textura «" + n + "»"); return t; }
    boolean hay(String n) { return telas.containsKey(n); }
    int[] cuadro(String n, float paso) { Tela t = de(n); return capas.get(t.capa + (int) (paso / t.pasos) % t.cuadros); }
    private Tela guarda(String n, int[]... c) { Tela t = new Tela(); t.capa = capas.size(); t.cuadros = c.length; Collections.addAll(capas, c); telas.put(n, t); return t; }

    // ---- azar y ruido que calzan de borde a borde ----
    static float az(int x, int y, int s) { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >>> 13)) * 1274126177; return ((h ^ (h >>> 16)) & 0xffffff) / 16777216f; }
    private static float suave(float t) { return t * t * (3 - 2 * t); }
    /** Ruido por celdas de ax × ay píxeles, con vuelta cada 16. */
    static float ru(float x, float y, int ax, int ay, int s) {
        float gx = x / ax, gy = y / ay; int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy), vx = 16 / ax, vy = 16 / ay; float fx = suave(gx - ix), fy = suave(gy - iy);
        int a = Math.floorMod(ix, vx), b = (a + 1) % vx, c = Math.floorMod(iy, vy), d = (c + 1) % vy; float p = az(a, c, s) + (az(b, c, s) - az(a, c, s)) * fx, q = az(a, d, s) + (az(b, d, s) - az(a, d, s)) * fx; return p + (q - p) * fy;
    }
    /** El mismo ruido en movimiento: vuelve a empezar cada «n» cuadros. */
    private static float ruT(float x, float y, float t, int n, int celda, int s) { int c = 4; float g = t / n * c; int i = (int) g; float f = suave(g - i); return ru(x, y, celda, celda, s + i % c * 57) * (1 - f) + ru(x, y, celda, celda, s + (i + 1) % c * 57) * f; }
    private static int de(int[] c, float v) { return c[Math.max(0, Math.min(c.length - 1, (int) (v * c.length)))]; }
    /** Estira el centro del ruido, que casi nunca llega a los extremos. */
    private static float abre(float v) { return Math.max(0, Math.min(.999f, (v - .5f) * 1.7f + .5f)); }
    /** Los dos centros más cercanos de un empedrado: {distancia 1, distancia 2, cuál, dx, dy}. */
    private static float[] piedras(int x, int y, int lado, int s) {
        float a = 99, b = 99, k = 0, mx = 0, my = 0; int n = 16 / lado;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { int cx = Math.floorDiv(x, lado) + i, cy = Math.floorDiv(y, lado) + j, wx = Math.floorMod(cx, n), wy = Math.floorMod(cy, n); float dx = (cx + .15f + .7f * az(wx, wy, s)) * lado - x - .5f, dy = (cy + .15f + .7f * az(wx, wy, s + 1)) * lado - y - .5f, d = (float) Math.hypot(dx, dy); if (d < a) { b = a; a = d; k = wx + wy * n; mx = dx; my = dy; } else if (d < b) b = d; }
        return new float[] {a, b, k, mx, my};
    }

    static int hex(String s) { long v = Long.parseLong(s, 16); return s.length() > 6 ? (int) ((v & 255) << 24 | v >> 8) : 0xff000000 | (int) v; }
    static int mezcla(int a, int b, float t) { int r = 0; for (int s = 0; s < 32; s += 8) r |= Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t) << s; return r; }

    void textura(String[] p) {
        List<Integer> l = new ArrayList<>(); Map<String, Float> o = new HashMap<>(); for (int i = 3; i < p.length; i++) if (p[i].contains("=")) o.put(p[i].split("=")[0], Float.parseFloat(p[i].split("=")[1])); else l.add(hex(p[i]));
        int[] c = new int[l.size()]; for (int i = 0; i < c.length; i++) c[i] = l.get(i); String r = p[2]; int semilla = o.getOrDefault("semilla", (float) (p[1].hashCode() & 1023)).intValue();
        int n = r.equals("lava") || r.equals("agua") ? 24 : r.equals("fuego") ? 16 : r.equals("brasa") ? 12 : r.equals("rayas") ? 8 : 1; int[][] q = new int[n][256];
        for (int f = 0; f < n; f++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) q[f][y * 16 + x] = punto(r, x, y, f, n, c, o, semilla);
        Tela t = guarda(p[1], q); t.pasos = r.equals("fuego") ? 1 : r.equals("brasa") ? 5 : r.equals("rayas") ? 6 : r.equals("agua") ? 3 : 2; t.suave = r.equals("brasa") || r.equals("rayas");
    }

    private int punto(String receta, int x, int y, int f, int n, int[] c, Map<String, Float> o, int s) {
        float g = az(x, y, s);
        switch (receta) {
            case "ruido": return de(c, abre(ru(x, y, 4, 2, s) * .5f + ru(x, y, 2, 1, s + 1) * .3f + g * .2f)); // piedra: manchas acostadas
            case "tierra": return de(c, abre(ru(x, y, 2, 2, s) * .45f + g * .55f));
            case "ladrillo": { // junta, sombra, base, claro
                int al = o.getOrDefault("alto", 8f).intValue(), an = o.getOrDefault("ancho", 8f).intValue(), fila = y / al, lx = Math.floorMod(x + (fila % 2) * an / 2 + (al == 4 ? 1 : 0), an), ly = y % al, cual = Math.floorDiv(x + (fila % 2) * an / 2, an) % (16 / an) + fila * 7;
                if (ly == al - 1 || lx == an - 1) return c[0]; float v = az(cual, 3, s); if (ly == 0 || lx == 0) return mezcla(c[3], c[2], g * .5f); if (ly == al - 2 || lx == an - 2) return c[1]; if (o.containsKey("grieta") && Math.abs(lx - 3 - Math.round(2 * ru(1, y, 2, 2, s) - 1 + (ly % 3 == 0 ? 1 : 0))) < 1 && v < o.get("grieta")) return c[0];
                return mezcla(c[2], v > .5f ? c[3] : c[1], (g < .3f ? .45f : 0) + (v - .5f) * .25f + .12f); }
            case "tabla": { // junta, oscuro, base, claro
                int fila = y / 4, ly = y % 4, corte = (int) (az(fila, 9, s) * 16); if (ly == 3) return mezcla(c[0], c[1], g * .4f); if (x == corte) return c[0]; float v = ru(x + fila * 5, y * 4 % 16, 4, 4, s + fila) * .6f + az(x / 3, y, s) * .4f; return ly == 0 && v > .35f ? c[3] : v < .3f ? c[1] : v > .72f ? c[3] : c[2]; }
            case "tronco": { float v = ru(x, y, 1, 8, s) * .7f + g * .3f; return de(c, abre(v)); }
            case "metal": { // oscuro, base, claro, brillo: plancha con canto y remaches
                boolean rem = o.containsKey("remache"); if (x == 0 || y == 0) return x == 15 || y == 15 ? c[1] : c[3]; if (x == 15 || y == 15) return c[0]; if (rem && (x == 2 || x == 13) && (y == 2 || y == 13)) return c[3]; if (rem && (x == 3 || x == 14) && (y == 3 || y == 14)) return c[0];
                float v = az(0, y, s) * .55f + ru(x, y, 8, 2, s) * .25f + g * .2f; int b = v < .34f ? mezcla(c[1], c[0], .35f) : v > .62f ? c[2] : c[1]; return mancha(b, x, y, c, o, s); }
            case "placa": { // cuatro planchas pequeñas, como el cobre cortado
                int lx = x % 8, ly = y % 8; if (lx == 7 || ly == 7) return c[0]; if (lx == 0 || ly == 0) return c[3]; float v = g * .5f + ru(x, y, 4, 4, s) * .5f; return mancha(v < .38f ? mezcla(c[1], c[0], .3f) : v > .66f ? c[2] : c[1], x, y, c, o, s); }
            case "adoquin": { float[] q = piedras(x, y, o.getOrDefault("lado", 4f).intValue() == 8 ? 8 : 4, s); float b = q[1] - q[0]; if (b < .9f) return c[0]; float v = (q[3] + q[4]) * .16f + .5f + (az((int) q[2], 1, s) - .5f) * .5f + (g - .5f) * .3f; return c[1 + Math.max(0, Math.min(c.length - 2, (int) (v * (c.length - 1))))]; }
            case "brasa": { // roca oscura, roca, lava honda, lava, vivo
                float[] q = piedras(x, y, 8, s); float b = q[1] - q[0], late = ruT(x, y, f, n, 8, s + 5); if (b < 1.6f + late * 1.5f) { float v = abre(late * .8f + (1.8f - b) * .15f); return v > .72f ? c[4] : v > .36f ? c[3] : c[2]; } return (q[3] + q[4]) + (g - .5f) * 4 > 1.2f ? c[1] : c[0]; }
            case "lava": return de(c, abre(ruT(x, y, f, n, 8, s) * .62f + ruT(x + 5, y + 3, n - f, n, 4, s + 9) * .38f));
            case "agua": { float v = abre(ruT(x, y, f, n, 4, s) * .6f + ruT(x, y, f, n, 8, s + 4) * .4f); return de(c, v); }
            case "fuego": { // de abajo arriba: vivo, medio, orilla
                float h = (15 - y) / 15f, v = ru(x, y + f, 4, 4, s) * .6f + ru(x, y + 2 * f, 2, 2, s + 3) * .4f - h * 1.05f + .38f - Math.abs(x - 7.5f) * .018f; return v < .0f ? 0 : v < .16f ? c[2] : v < .36f ? c[1] : c[0]; }
            case "vidrio": { boolean orilla = x == 0 || y == 0 || x == 15 || y == 15; if (orilla) return (x + y) % 5 == 0 ? c[1] : c[0]; int d = x + y; return (d == 9 || d == 10 || d == 24) && x > 1 && y > 1 && x < 14 && y < 14 && Math.abs(x - y) < 7 ? c[1] : 0; }
            case "reja": { int m = x % 4; if (y == 1 || y == 14) return m == 1 ? c[2] : c[1]; if (m == 1) return c[2]; if (m == 2) return g < .2f ? c[1] : c[0]; return 0; }
            case "rejilla": return x % 4 == 0 || y % 4 == 0 ? x % 4 == 0 && y % 4 == 0 ? c[2] : c[1] : x % 4 == 1 || y % 4 == 1 ? c[0] : 0; // reja acostada
            case "rayas": { // cuentas talladas que arden: transparente salvo el tallo
                int k = x / 3, m = x % 3; float late = ruT(x, y, f, n, 8, s); boolean palo = k < 4 && m == 2 && y > 2 + (k & 1) && y < 13 - (k * 5 & 1), cruce = Math.abs(y - (12.4f - x * .66f)) < .55f && x < 14; if (!palo && !cruce) return 0; return late > .56f ? c[2] : late > .4f ? c[1] : c[0]; }
            case "repisa": { // tabla arriba, al medio y abajo; entre ellas, frascos de colores: junta, madera, claro, fondo, y los líquidos
                int ly = y % 8; if (ly == 7) return c[0]; if (ly == 0) return g < .4f ? c[1] : c[2]; int k = x / 4, m = x % 4, q = c[4 + (int) (az(k, y / 8, s) * (c.length - 4))]; boolean bajo = az(k, y / 8, s + 2) < .4f; if (az(k, y / 8, s + 5) < .14f) return c[3]; if (ly <= (bajo ? 3 : 1)) return c[3]; if (ly == (bajo ? 4 : 2)) return m == 1 ? 0xffb07a44 : m == 2 ? 0xff8a5a30 : c[3]; if (m == 3) return c[3]; if (ly == (bajo ? 5 : 3)) return m == 1 ? 0xffd6e6ee : c[3]; return m == 0 ? mezcla(q, 0xffffffff, .45f) : m == 1 ? q : mezcla(q, 0xff000000, .3f); }
            case "libros": { int ly = y % 8; if (ly == 7) return c[0]; if (ly == 0) return g < .4f ? c[1] : c[2]; int k = x / 2 + y / 8 * 9; float v = az(k, 1, s); if (v < .1f || ly == 1 && v < .5f) return c[3]; int q = c[4 + (int) (az(k, 2, s) * (c.length - 4))]; return ly == 3 && v > .6f ? 0xffd8b45a : x % 2 == 0 ? mezcla(q, 0xffffffff, .14f) : mezcla(q, 0xff000000, .25f); }
            default: throw new IllegalArgumentException("no conozco la receta «" + receta + "»");
        }
    }
    /** Óxido o verdín sobre un metal: los colores que vienen después del cuarto. */
    private static int mancha(int b, int x, int y, int[] c, Map<String, Float> o, int s) { if (c.length < 5) return b; float m = ru(x, y, 4, 4, s + 40) * .6f + ru(x, y, 2, 2, s + 41) * .3f + az(x, y, s + 42) * .1f; return m > 1 - o.getOrDefault("mancha", .5f) ? c[4 + (int) (az(x, y, s + 43) * (c.length - 4))] : b; }

    // ---- dibujos escritos a mano ----
    /** Lee un dibujo desde el renglón «i» y devuelve el siguiente. */
    int sprite(String[] l, int i) {
        String[] p = l[i].trim().split("\\s+"); Map<Character, Integer> t = new HashMap<>(); for (int k = 2; k < p.length; k++) t.put(p[k].charAt(0), hex(p[k].substring(2))); int[] q = new int[256];
        for (int y = 0; y < 16; y++) { String r = l[i + 1 + y]; if (r.length() != 16) throw new IllegalArgumentException("sprite " + p[1] + ", fila " + y + ": tiene " + r.length() + " letras"); for (int x = 0; x < 16; x++) { char c = r.charAt(x); if (c == '.') continue; Integer v = t.get(c); if (v == null) throw new IllegalArgumentException("sprite " + p[1] + ": falta el color «" + c + "»"); q[y * 16 + x] = v; } }
        guarda(p[1], q); return i + 17;
    }
    /** Copia de un dibujo con otros colores: para los frascos, que comparten forma. */
    void copia(String nuevo, String de, int[][] cambios) { int[] a = capas.get(de(de).capa), b = a.clone(); for (int i = 0; i < 256; i++) for (int[] c : cambios) if (a[i] == c[0]) b[i] = c[1]; guarda(nuevo, b); }
}
