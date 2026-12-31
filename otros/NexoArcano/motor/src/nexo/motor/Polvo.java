package nexo.motor;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;

/**
 * La materia viva del libro: una sola ventana de granos, que se acuesta sobre la página o se para dentro de una maqueta.
 * La simulación es «nexo.materia», la misma de Bloques. Aquí solo se elige dónde va, qué se suelta y cómo se ve cada grano.
 * Hay una ventana activa a la vez, y quieta no gasta nada.
 */
final class Polvo {
    static final byte NADA = Materiales.VACIO, PARED = Materiales.PARED; private static final int PASOS = 40;
    private final Escena e; private final Map<String, Materiales> tablas = new HashMap<>(); private final Map<String, String> textos = new HashMap<>(); final Malla malla = new Malla(); Escena.Pieza p;
    Materiales t; Materia m; private int[] px = {}; private String quien = "", sitio = ""; int an, al; float C = .25f, X0, Y0, Z; private float[] mat = Mate.identidad(); private boolean acostada; private float pasos, suelo, vivo;
    /** Granos que se ven ahora, y cuántos caben: si hay más, dejan de soltarse. */ int granos, tope = 1700;
    private final float[] giroFrente = new float[4], giroTecho = new float[4]; private final Random azar = new Random(7);

    Polvo(Escena e, Recursos rec, Collection<String> clases) throws IOException {
        this.e = e; Malla.giro(0, 0, 1, 1, 0, 0, giroFrente, 0); Malla.giro(0, 1, 0, 1, 0, 0, giroTecho, 0);
        for (String n : new String[] {"comun", "papel", "altar", "jardin", "linea"}) textos.put(n, rec.texto("comun/materia/" + n + ".txt")); for (String c : clases) textos.put(c, rec.texto("comun/materia/" + c + ".txt"));
    }
    /** Los materiales de una clase y de un lugar del libro («papel», «altar», «jardin», «linea» o ninguno). */
    private Materiales tabla(String clase, String extra) { return tablas.computeIfAbsent(clase + "/" + extra, k -> new Materiales(textos.get("comun"), textos.getOrDefault(clase, textos.get("inicial")), textos.getOrDefault(extra, ""))); }
    /** Lee los materiales de una clase antes de necesitarlos, de a uno por cuadro: así ningún gesto se traba. */
    void precargar(String clase) { for (String x : new String[] {"", "papel", "altar", "jardin", "linea"}) faltan.add(new String[] {clase, x}); } private final ArrayDeque<String[]> faltan = new ArrayDeque<>();
    byte de(String n) { return t.de(n); }
    int en(int n) { return azar.nextInt(Math.max(1, n)); } float suerte() { return azar.nextFloat(); }

    // ---------- dónde está la ventana ----------
    private String extra(String s) { return textos.containsKey(s) ? s : ""; }
    private boolean preparar(String clase, String s, int a, int b, float c) {
        if (m != null && quien.equals(clase) && sitio.equals(s) && an == a && al == b) return false; String sitioAntes = sitio; boolean otra = m == null || !quien.equals(clase) || an != a || al != b; quien = clase; sitio = s; C = c;
        otra |= !extra(sitioAntes).equals(extra(s)); if (otra) { t = tabla(clase, s); apagados(); an = a; al = b; m = new Materia(a, b, t); px = new int[a * b]; } else m.vaciar(); pasos = 0; vivo = 0; granos = 0; malla.vaciar(); malla.listo(); return nueva = true;
    }
    /** Recién hecha: quien la usa debe volver a poner sus paredes. */ boolean nueva;
    /** Acostada sobre la página: los granos caen hacia quien sostiene el libro. Si solo se corre, conserva lo que tiene. */
    boolean acostar(String clase, String s, float x0, float x1, float z0, float z1, float y, float c) {
        boolean n = preparar(clase, s, Math.max(8, Math.round((x1 - x0) / c)), Math.max(8, Math.round((z1 - z0) / c)), c); acostada = true; X0 = 0; Y0 = 0; Z = 0; suelo = y; mat = new float[] {1, 0, 0, 0, 0, 0, -1, 0, 0, 1, 0, 0, x0, y, z0 + al * c, 1}; return n;
    }
    /** De pie dentro de una maqueta, en el plano «z» de sus bloques. */
    boolean parar(String clase, String s, float[] base, float x0, float y0, float z, int a, int b, float c) { boolean n = preparar(clase, s, a, b, c); acostada = false; X0 = x0; Y0 = y0; Z = z; mat = base; return n; }
    boolean es(String s) { return m != null && sitio.equals(s); }
    void quitar() { if (m == null || granos == 0 && vivo <= 0) return; m.vaciar(); nueva = true; granos = 0; vivo = 0; malla.vaciar(); malla.listo(); p.visible = false; }

    // ---------- soltar ----------
    /** Celda donde se ve un punto de la escena, mirado desde el ojo: así lo que se suelta sale justo de donde parece. */
    float[] donde(float x, float y, float z) { float oy = Escena.PLANO + Escena.OJO, k = (oy - suelo) / (oy - y), ox = e.ojoX(), oz = e.ojoZ(); return new float[] {(ox + (x - ox) * k - mat[12]) / C, (oz + (z - oz) * k - mat[14]) / C + al}; }
    int columna(float x) { return (int) Math.floor((x - X0) / C); } int fila(float y) { return al - 1 - (int) Math.floor((y - Y0) / C); }
    /** Suelta granos alrededor de un punto de la escena. «radio» va en unidades del libro. */
    void soltar(byte q, float x, float y, float z, int n, float radio) { if (m == null || granos > tope) return; float[] d = donde(x, y, z); float r = radio / C; for (int i = 0; i < n; i++) m.echar(Math.round(d[0] + (suerte() * 2 - 1) * r), Math.round(d[1] + (suerte() * 2 - 1) * r), q); vivo = 1; }
    void soltar(String q, float x, float y, float z, int n, float radio) { if (m != null) soltar(t.de(q), x, y, z, n, radio); }
    /** Lo mismo en una maqueta: el punto va en bloques. */
    void echar(byte q, float x, float y, int n, float radio) { if (m == null || granos > tope) return; int r = Math.max(0, Math.round(radio / C)), a = columna(x), b = fila(y); for (int i = 0; i < n; i++) m.echar(a + en(2 * r + 1) - r, b + en(2 * r + 1) - r, q); vivo = 1; }

    // ---------- moverse y verse ----------
    void actualizar(float dt) {
        if (!faltan.isEmpty()) { String[] q = faltan.poll(); tabla(q[0], q[1]); }
        if (m == null || vivo <= 0) { p.visible = false; return; } pasos = Math.min(3, pasos + dt * PASOS); boolean cambio = false; while (pasos >= 1) { pasos--; m.paso(); cambio = true; }
        if (cambio || malla.nt == 0) { m.pintar(px); dibujar(); } if (granos == 0 && m.despiertas() == 0) vivo -= dt * 4; p.matriz = mat; p.visible = granos > 0;
    }
    /** Cada grano es un cuadrito con frente y, si no tiene nada encima, un techo que toma la luz. Los líquidos se ven unidos. */
    private void dibujar() {
        Malla q = malla; q.vaciar(); granos = 0; float hondo = C * 1.1f;
        for (int y = 0, i = 0; y < al; y++) for (int x = 0; x < an; x++, i++) {
            byte k = m.que(x, y); if (k <= PARED) continue; granos++; byte f = t.familia(k); int c = px[i], a = c >>> 24; float r = f == Materiales.LIQUIDO || f == Materiales.SOLIDO ? .53f : f == Materiales.GAS ? .30f + .35f * a / 255 : .40f + .12f * Mate.azar(x, y, 73), luz = f == Materiales.FUEGO ? .95f : f == Materiales.LIQUIDO ? .62f : f == Materiales.GAS ? .10f : brilla(k);
            float cx = X0 + (x + .5f) * C, cy = Y0 + (al - y - .5f) * C, x0 = cx - r * C, x1 = cx + r * C, y0 = cy - r * C, y1 = cy + r * C, z = Z + hondo * (.5f + .5f * Mate.azar(x, y, 74)); int col = Malla.rgb(c & 0xffffff, luz);
            while ((q.nv + 8) * Malla.NUMEROS > q.v.length) { q.v = Arrays.copyOf(q.v, q.v.length * 2); q.color = Arrays.copyOf(q.color, q.color.length * 2); } while ((q.nt + 4) * 3 > q.tri.length) q.tri = Arrays.copyOf(q.tri, q.tri.length * 2);
            int b = q.nv; punto(giroFrente, x0, y0, z, col); punto(giroFrente, x1, y0, z, col); punto(giroFrente, x1, y1, z, col); punto(giroFrente, x0, y1, z, col); cuadro(b);
            if (m.que(x, y - 1) == NADA) { b = q.nv; punto(giroTecho, x0, y1, z, col); punto(giroTecho, x1, y1, z, col); punto(giroTecho, x1, y1, z - hondo, col); punto(giroTecho, x0, y1, z - hondo, col); cuadro(b); }
        } q.listo();
    }
    private void punto(float[] g, float x, float y, float z, int c) { Malla q = malla; int i = q.nv * Malla.NUMEROS; float[] v = q.v; v[i] = x; v[i + 1] = y; v[i + 2] = z; v[i + 3] = g[0]; v[i + 4] = g[1]; v[i + 5] = g[2]; v[i + 6] = g[3]; v[i + 7] = 0; v[i + 8] = 0; q.color[q.nv++] = c; }
    private void cuadro(int b) { int k = malla.nt * 3; int[] i = malla.tri; i[k] = b; i[k + 1] = b + 1; i[k + 2] = b + 2; i[k + 3] = b; i[k + 4] = b + 2; i[k + 5] = b + 3; malla.nt += 2; }
    /** Luz propia de lo que no es fuego: lo encendido se ve también de noche. */
    private float brilla(byte k) { if (luces.isEmpty()) return .06f; Float f = luces.get(k); return f == null ? .06f : f; } private final Map<Byte, Float> luces = new HashMap<>();
    void encendido(String n, float luz) { if (t.hay(n)) luces.put(t.de(n), luz); } void apagados() { luces.clear(); }
}
