package nexo.herreria;

import java.util.Arrays;

/** Una pieza en obra: su familia, sus tres moldes, sus tres metales, cuánto se vertió y sus golpes. La forma la calculan «Moldes» y «Martillo», las mismas cuentas del juego: aquí no se escribe otra. */
public final class Taller {
    public static final int MOLDE = 0, METAL = 1, VERTER = 2, MARTILLAR = 3, TEMPLAR = 4; public static final int FUERA = 0, ENTRA = 1, REBOTA = -1;
    /** Los granos de un arma recién vertida. El juego tiene que usar los mismos al revisar los golpes. */ public static final int GRANOS = 480;
    /** El pedido más largo: familia, tres moldes, tres metales de dos bytes y doce golpes de dos. */ public static final int LARGO = 34;
    /** Cuánto corre el dedo, en puntos de la hoja, para que un toque pase a ser un golpe con dirección. */ private static final float TOQUE = 3;
    /** Lo que trae el jugador, por número de material. Vacío mientras el juego no lo cuente: entonces se practica con todos. */ private static volatile int[] bolsa;
    /** Cuántas veces se usó cada molde desde que se abrió la app. */ private static final int[] USOS = new int[5 * 3 * 8];
    /** Sube cada vez que algo cambia. */ public int version = 1;
    private int familia, puestos; private final int[] molde = new int[3], metal = {-1, -1, -1}, orden = new int[3]; private float lleno; private boolean templada; private Martillo martillo; private Hoja hoja;
    public Taller() { rehace(); }

    /** «metales=0:12,1:5»: número de material y cuántos hay. Un dato raro no cambia nada. */
    public static void bolsa(String s) {
        int[] b = new int[Aleacion.MATERIAL.length]; if (!s.isEmpty()) for (String p : s.split(",")) { String[] q = p.split(":"); try { int m = Integer.parseInt(q[0].trim()), n = Integer.parseInt(q[1].trim()); if (m < 0 || m >= b.length || n < 0) return; b[m] = n; } catch (RuntimeException e) { return; } } bolsa = b;
    }
    public static void sinBolsa() { bolsa = null; }
    /** Si queda uno para poner. */ public boolean hay(int material) { int[] b = bolsa; if (b == null) return true; int n = b[material]; for (int m : metal) if (m == material) n--; return n > 0; }

    private void rehace() { martillo = familia == Moldes.ARMA ? new Martillo(molde[0], molde[1], molde[2], GRANOS) : null; hoja = martillo != null ? martillo.hoja() : Moldes.llena(familia, molde[0], molde[1], molde[2], GRANOS); version++; }
    public int paso() { return lleno >= 1 ? templada || familia != Moldes.ARMA ? TEMPLAR : MARTILLAR : puestos == 3 ? VERTER : puestos > 0 ? METAL : MOLDE; }
    public Hoja hoja() { return hoja; } public int familia() { return familia; } public int molde(int i) { return molde[i]; } public int metal(int parte) { return metal[parte]; } public float lleno() { return lleno; } public boolean templada() { return templada; } public int quedan() { return martillo == null ? 0 : martillo.quedan(); }
    /** Hay algo que deshacer. */ public boolean empezada() { return puestos > 0; }

    // ---- molde ----
    public void familia(int f) { if (paso() > METAL || f == familia) return; familia = f; Arrays.fill(molde, 0); rehace(); }
    /** Qué molde cambia al tocar una parte de la hoja. En escudos, joyas y armaduras la orilla sigue a la forma. */ public int moldeDe(int parte) { int m = familia == Moldes.ARMA || familia == Moldes.ARCO || parte == 0 ? parte : 3 - parte; return Moldes.PARTES[familia][m].length > 1 ? m : 0; }
    public void cambia(int parte, int hacia) { if (paso() > METAL) return; int m = moldeDe(parte), n = Moldes.PARTES[familia][m].length; molde[m] = Math.floorMod(molde[m] + hacia, n); rehace(); }
    /** Qué tan usado está el molde a la vista: 0 nuevo, 1 muy gastado. */ public float gasto() { return Math.max(0, Math.min(1, (USOS[familia * 24 + molde[0]] - 3) / 5f)); }

    /** El punto con metal más cercano, o nada si está lejos. */
    private int[] cerca(float x, float y, float radio) { int[] r = null; float m = radio * radio; for (int b = Math.max(0, (int) (y - radio)); b <= Math.min(Moldes.ALTO - 1, (int) (y + radio)); b++) for (int a = Math.max(0, (int) (x - radio)); a <= Math.min(Moldes.ANCHO - 1, (int) (x + radio)); a++) if (hoja.hay(a, b)) { float d = (a + .5f - x) * (a + .5f - x) + (b + .5f - y) * (b + .5f - y); if (d < m) { m = d; r = new int[] {a, b}; } } return r; }
    /** Qué parte hay bajo el dedo, o -1. */ public int parte(float x, float y, float radio) { int[] c = cerca(x, y, radio); return c == null ? -1 : hoja.parte(c[0], c[1]); }
    /** El punto de una parte más cercano a su centro, para mostrar ahí lo suyo. */ public float[] centro(int parte) { float sx = 0, sy = 0; int n = 0; for (int i = 0; i < Moldes.N; i++) if (hoja.hay(i % Moldes.ANCHO, i / Moldes.ANCHO) && hoja.parte(i % Moldes.ANCHO, i / Moldes.ANCHO) == parte) { sx += i % Moldes.ANCHO + .5f; sy += i / Moldes.ANCHO + .5f; n++; } if (n == 0) return new float[] {16, 24}; sx /= n; sy /= n; float m = 1e9f; float[] r = {sx, sy}; for (int i = 0; i < Moldes.N; i++) { int a = i % Moldes.ANCHO, b = i / Moldes.ANCHO; if (!hoja.hay(a, b) || hoja.parte(a, b) != parte) continue; float d = (a + .5f - sx) * (a + .5f - sx) + (b + .5f - sy) * (b + .5f - sy); if (d < m) { m = d; r = new float[] {a + .5f, b + .5f}; } } return r; }

    // ---- metal ----
    public boolean pone(int parte, int material) { if (paso() > METAL || parte < 0 || metal[parte] == material || !hay(material)) return false; if (metal[parte] < 0) orden[puestos++] = parte; metal[parte] = material; version++; return true; }
    /** Devuelve verdadero cuando el molde termina de llenarse. */
    public boolean vierte(float cuanto) { if (paso() != VERTER || cuanto <= 0) return false; lleno = Math.min(1, lleno + cuanto); version++; if (lleno < 1) return false; USOS[familia * 24 + molde[0]]++; return true; }

    // ---- martillo ----
    /** Dónde empezó el dedo y cuánto corrió, en puntos de la hoja: un toque ensancha, hacia la punta alarga y hacia un lado curva hacia ese lado. */
    public int golpe(float x, float y, float dx, float dy) {
        if (paso() != MARTILLAR) return FUERA; int[] c = cerca(x, y, 4); if (c == null || c[1] > 30) return FUERA; int modo = Math.hypot(dx, dy) < TOQUE ? Martillo.ANCHA : Math.abs(dx) > Math.abs(dy) ? Martillo.CURVA : Martillo.LARGA; if (modo == Martillo.LARGA && dy > 0) return FUERA;
        int a = modo != Martillo.CURVA ? c[0] : dx < 0 ? Math.min(15, c[0]) : Math.max(16, c[0]); if (!martillo.golpea(a, c[1], modo)) return REBOTA; hoja = martillo.hoja(); version++; return ENTRA;
    }
    public boolean templa() { if (lleno < 1 || templada) return false; templada = true; version++; return true; }

    /** Un paso atrás, sin perder metal: sale del agua, deshace el último golpe, devuelve el metal al crisol o el último lingote a su lugar. */
    public boolean atras() {
        if (templada) templada = false; else if (martillo != null && martillo.quedan() < Martillo.TOPE) { byte[] g = martillo.golpes(); martillo = Martillo.desde(molde[0], molde[1], molde[2], GRANOS, Arrays.copyOf(g, g.length - 2)); hoja = martillo.hoja(); } else if (lleno > 0) lleno = 0; else if (puestos > 0) metal[orden[--puestos]] = -1; else return false; version++; return true;
    }
    /** Otra pieza, con los mismos moldes a la vista. */ public void nueva() { Arrays.fill(metal, -1); puestos = 0; lleno = 0; templada = false; rehace(); }

    /** Lo que viaja: familia, tres moldes, tres metales (el byte alto primero, en el orden de las partes de «Hoja») y los golpes. */
    public byte[] pedido() {
        byte[] g = martillo == null ? new byte[0] : martillo.golpes(), r = new byte[10 + g.length]; r[0] = (byte) familia; for (int i = 0; i < 3; i++) { r[1 + i] = (byte) molde[i]; int m = new Aleacion(Math.max(0, metal[i]), Math.max(0, metal[i]), 4).guardada(); r[4 + 2 * i] = (byte) (m >> 8); r[5 + 2 * i] = (byte) m; } System.arraycopy(g, 0, r, 10, g.length); return r;
    }
    /** Lo que debe revisar quien recibe el pedido: que todo exista y que los golpes, uno por uno, se puedan dar. */
    public static boolean vale(byte[] d) {
        if (d.length < 10 || d.length > LARGO || d[0] < 0 || d[0] >= Moldes.PARTES.length) return false; for (int i = 0; i < 3; i++) { if (d[1 + i] < 0 || d[1 + i] >= Moldes.PARTES[d[0]][i].length) return false; int m = (d[4 + 2 * i] & 255) << 8 | d[5 + 2 * i] & 255; try { if (Aleacion.lee(m).guardada() != m) return false; } catch (IllegalArgumentException e) { return false; } }
        return d[0] != Moldes.ARMA ? d.length == 10 : Martillo.desde(d[1], d[2], d[3], GRANOS, Arrays.copyOfRange(d, 10, d.length)) != null;
    }
}
