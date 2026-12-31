package nexo.motor;

/**
 * Lo escrito en una página. Cuatro canales: tinta, orden en que aparece, calor de brasa y papel quemado.
 * El motor revela la tinta sin que haya que redibujar nada; solo se vuelve a enviar cuando algo cambia.
 */
public final class Pagina {
    public static final int ANCHO = 288, ALTO = 384, MARGEN = 30, CUADRO = 7, LADO = 32;
    /** Zona del signo: 32×32 cuadros de 7 puntos, centrada en la página. */
    public static final int SX = (ANCHO - CUADRO * LADO) / 2, SY = (ALTO - CUADRO * LADO) / 2;
    public final byte[] tinta = new byte[ANCHO * ALTO * 4];
    private final float[] calor = new float[ANCHO * ALTO];
    private final float[] signo = new float[LADO * LADO];
    private boolean caliente;
    /** Marco y signos de la clase, ya dibujados: cada página nueva parte de una copia. */
    public static byte[] marco;
    public int version = 1;
    /** Cuánto se ha escrito, de 0 a 1. */
    public float escrito = 1;
    private int orden, x, y;
    /** Hasta dónde llega lo escrito, de 0 a 1: los cubos no pasan por encima. */
    public float finTexto; /** Cada renglón escrito: x0, y0, x1, y1 en puntos de la página. */ public final java.util.List<int[]> renglones = new java.util.ArrayList<>();

    /** Hasta qué orden de tinta se ve ahora. */
    public float umbral() { return escrito >= 1 ? 2 : escrito * Math.max(orden / 24 + 4, 40) / 255f; }

    public void limpiar() {
        if (marco != null) System.arraycopy(marco, 0, tinta, 0, tinta.length); else java.util.Arrays.fill(tinta, (byte) 0); java.util.Arrays.fill(calor, 0); java.util.Arrays.fill(signo, 0);
        finTexto = 0; renglones.clear(); orden = 0; x = MARGEN; y = MARGEN; caliente = false; version++;
    }

    private void gota(int px, int py, int fuerza) {
        if (px < 0 || py < 0 || px >= ANCHO || py >= ALTO) return;
        int q = (py * ANCHO + px) * 4; tinta[q] = (byte) Math.max(tinta[q] & 255, fuerza); tinta[q + 1] = (byte) Math.min(254, 1 + orden / 24);
    }

    /** Título al doble de tamaño; si no cabe, baja a otra línea. */
    public Pagina titulo(Fuente f, String t) { StringBuilder l = new StringBuilder(); for (String p : t.split(" ")) { if (l.length() > 0 && f.ancho(l + " " + p, 2) > ANCHO - 2 * MARGEN) { linea(f, l.toString(), 2); l.setLength(0); y += 2; } if (l.length() > 0) l.append(' '); l.append(p); } linea(f, l.toString(), 2); y += 12; return this; }
    public Pagina parrafo(Fuente f, String t) {
        StringBuilder l = new StringBuilder();
        for (String p : t.split(" ")) {
            if (l.length() > 0 && f.ancho(l + " " + p, 1) > ANCHO - 2 * MARGEN) { linea(f, l.toString(), 1); l.setLength(0); }
            if (l.length() > 0) l.append(' ');
            l.append(p);
        }
        linea(f, l.toString(), 1); y += 9; return this;
    }
    private void linea(Fuente f, String t, int k) {
        int px = MARGEN;
        for (int i = 0; i < t.length(); i++) {
            Fuente.Letra l = f.letra(t.charAt(i));
            for (int c = 0; c < 16; c++) for (int r = 0; r < Fuente.FILAS; r++) if ((l.filas[r] >> c & 1) != 0)
                for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) gota(px + c * k + a, y + r * k + b, 238 + (int) (Mate.azar(px + c, y + r, 3) * 17));
            px += l.avance * k; orden += 12 * k;
        }
        renglones.add(new int[] {MARGEN, y, px, y + Fuente.FILAS * k}); finTexto = (y + Fuente.FILAS * k + 2f) / ALTO; y += (Fuente.FILAS + 1) * k - (k - 1) * 8; version++;
    }

    // --- adornos de tinta: formas inventadas, sin letras ni símbolos ---
    private static void punto(byte[] t, float x, float y, int fuerza) { for (int k = 0; k < 4; k++) { int px = (k & 1) == 0 ? Math.round(x) : ANCHO - 1 - Math.round(x), py = k < 2 ? Math.round(y) : ALTO - 1 - Math.round(y), q = (py * ANCHO + px) * 4; if (px < 0 || py < 0 || px >= ANCHO || py >= ALTO) continue; t[q] = (byte) Math.max(t[q] & 255, fuerza); t[q + 1] = (byte) (1 + 34 * px / ANCHO); } }
    private static void curva(byte[] t, float grueso, int fuerza, float... p) { // pasa suave por los puntos
        int n = p.length / 2; for (int i = 0; i + 1 < n; i++) for (int k = 0; k <= 24; k++) { float u = k / 24f, x = suave(p, i, 0, u), y = suave(p, i, 1, u); for (float a = 0; a < grueso; a++) for (float b = 0; b < grueso; b++) punto(t, x + a, y + b, fuerza); } }
    private static float suave(float[] p, int i, int c, float u) { int n = p.length / 2; float a = p[Math.max(0, i - 1) * 2 + c], b = p[i * 2 + c], d = p[(i + 1) * 2 + c], e = p[Math.min(n - 1, i + 2) * 2 + c]; return .5f * (2 * b + (d - a) * u + (2 * a - 5 * b + 4 * d - e) * u * u + (3 * b - a - 3 * d + e) * u * u * u); }
    private static void hoja(byte[] t, float x, float y, float dx, float dy, int fuerza) { for (int k = 0; k <= 12; k++) { float u = k / 12f, g = 2.6f * (float) Math.sin(u * Math.PI); for (float s = -g; s <= g; s += .5f) punto(t, x + dx * u - dy * s / 7, y + dy * u + dx * s / 7, fuerza); } }
    /** Doble línea alrededor de la página, con las esquinas de cada clase. */
    public static byte[] marco(String signos) {
        byte[] t = new byte[ANCHO * ALTO * 4]; boolean rama = signos.equals("ramas"); int f = rama ? 170 : 128;
        for (int x = 40; x < ANCHO / 2 - 12; x++) { if (Mate.azar(x / 5, 1, 7) > .06f) punto(t, x, 11, 112); if (Mate.azar(x / 4, 2, 7) > .10f) punto(t, x, 15, 78); }
        for (int y = 40; y < ALTO / 2 - 14; y++) { if (Mate.azar(y / 5, 3, 7) > .06f) punto(t, 11, y, 112); if (Mate.azar(y / 4, 4, 7) > .10f) punto(t, 15, y, 78); }
        if (rama) { // enredadera que dobla la esquina
            curva(t, 2, f, 12, 58, 17, 46, 10, 34, 14, 22, 20, 14, 32, 10, 44, 16, 58, 11); curva(t, 1, f, 14, 22, 23, 23, 25, 17); hoja(t, 13, 50, -6, -5, f); hoja(t, 12, 38, 8, -3, f); hoja(t, 14, 26, -7, -4, f); hoja(t, 24, 12, -2, -7, f); hoja(t, 36, 11, 5, 7, f); hoja(t, 50, 14, 6, -5, f);
        } else if (signos.equals("tubos")) { // cañería que dobla la esquina, con sus uniones y una gota
            curva(t, 3, f, 14, 58, 14, 40); curva(t, 3, f, 14, 40, 14, 24, 16, 18, 24, 15); curva(t, 3, f, 24, 15, 58, 14); for (int[] q : new int[][] {{12, 38, 8, 4}, {12, 54, 8, 4}, {38, 12, 4, 8}, {54, 12, 4, 8}}) for (int j = 0; j < q[3]; j++) for (int i = 0; i < q[2]; i++) punto(t, q[0] + i, q[1] + j, 205); hoja(t, 26, 22, 0, 9, f);
        } else if (signos.equals("quiebre")) { // línea quebrada: de un lado llena, del otro solo el contorno
            curva(t, 2, 170, 12, 58, 18, 49); curva(t, 2, 170, 18, 49, 11, 39); curva(t, 2, 170, 11, 39, 21, 21); curva(t, 2, 170, 21, 21, 39, 11); curva(t, 2, 170, 39, 11, 49, 18); curva(t, 2, 170, 49, 18, 58, 12); for (int i = 0; i < 9; i++) for (int j = 0; j < 9 - i; j++) punto(t, 9 + i, 9 + j, f);
        } else if (signos.equals("cadena")) { // eslabones que rodean la esquina
            for (int[] q : new int[][] {{10, 44, 9, 15}, {13, 34, 3, 13}, {10, 21, 9, 15}, {21, 10, 15, 9}, {34, 13, 13, 3}, {44, 10, 15, 9}, {15, 15, 7, 7}}) for (int j = 0; j < q[3]; j++) for (int i = 0; i < q[2]; i++) if (i < 2 || j < 2 || i >= q[2] - 2 || j >= q[3] - 2) punto(t, q[0] + i, q[1] + j, 165);
        } else { // dos espirales que nacen de la misma esquina
            float[] a = new float[36], b = new float[36]; for (int i = 0; i < 18; i++) { double g = i * .56; float r = 8.6f * (1 - i / 21f); a[i * 2] = 30 + (float) Math.cos(g + 2.6) * r - i * .1f; a[i * 2 + 1] = 17 + (float) Math.sin(g + 2.6) * r * .72f; b[i * 2] = a[i * 2 + 1]; b[i * 2 + 1] = a[i * 2]; }
            curva(t, 1.6f, f, a); curva(t, 1.6f, f, b); curva(t, 2, f, 23, 21, 15, 15, 21, 23); hoja(t, 12, 12, 7, 7, f);
        }
        hoja(t, ANCHO / 2f - 1, 13, -8, 0, 112); punto(t, ANCHO / 2f - 1, 8, 112); punto(t, ANCHO / 2f - 1, 18, 112); hoja(t, 13, ALTO / 2f - 1, 0, -9, 112); return t;
    }
    /** Cuatro marcas que muestran hasta dónde llega el signo. */
    public void esquinas() { for (int i = 0; i < 14; i++) for (int k = 0; k < 4; k++) { int x = k % 2 == 0 ? SX - 4 : SX + CUADRO * LADO + 3, y = k < 2 ? SY - 4 : SY + CUADRO * LADO + 3, sx = k % 2 == 0 ? 1 : -1, sy = k < 2 ? 1 : -1; for (int g = 0; g < 2; g++) { tenue(x + sx * i, y + sy * g, 120); tenue(x + sx * g, y + sy * i, 120); } } version++; }
    private void tenue(int x, int y, int f) { if (x < 0 || y < 0 || x >= ANCHO || y >= ALTO) return; int q = (y * ANCHO + x) * 4; tinta[q] = (byte) Math.max(tinta[q] & 255, Math.min(255, f)); tinta[q + 1] = (byte) (2 + 34 * x / ANCHO); }
    /** El signo aprobado queda marcado a fuego: nace encendido y se enfría hasta ser parte del papel. */
    public void grabar(byte[] s) {
        for (int j = 0; j < LADO; j++) for (int i = 0; i < LADO; i++) { int f = s[j * LADO + i] & 255; if (f <= 90) continue;
            for (int y = 0; y < CUADRO; y++) for (int x = 0; x < CUADRO; x++) { int px = SX + i * CUADRO + x, py = SY + j * CUADRO + y, q = py * ANCHO + px; calor[q] = .85f + .15f * f / 255f; tinta[q * 4] = (byte) 235; tinta[q * 4 + 1] = 0; tinta[q * 4 + 3] = (byte) (150 + 80 * Mate.azar(px / 2, py / 2, 8)); } }
        caliente = true; version++;
    }
    /** Ruinas a pluma: torres rotas, arcos y piedras sueltas. */
    public void ruinas() { ruinas(268); finTexto = 0; }
    /** Las torres sobre un suelo a esa altura; con una sola página a la vista van debajo del texto. */
    public void ruinas(int suelo) {
         torre(150, suelo - 128, 34, 128, 3); torre(196, suelo - 86, 26, 86, 7); torre(70, suelo - 66, 24, 66, 5); torre(34, suelo - 38, 20, 38, 9); arco(98, suelo - 62, 46, 62); torre(228, suelo - 46, 22, 46, 4);
        for (int k = 0; k < 9; k++) { int x = 30 + (int) (Mate.azar(k, 1, 12) * 210), w = 8 + (int) (Mate.azar(k, 2, 12) * 13), h = 5 + (int) (Mate.azar(k, 3, 12) * 8), y = suelo + 6 + (int) (Mate.azar(k, 4, 12) * 34); recuadro(x, y, w, h, 150); trama(x + w * 2 / 3, y, w / 3, h, 90); }
        for (int x = 24; x < 264; x++) { int y = suelo + Math.round(3 * Mate.vaiven(x * .07f)); if (Mate.azar(x / 3, 0, 13) > .2f) { tenue(x, y, 150); tenue(x, y + 1, 90); } } version++;
    }
    private void recuadro(int x, int y, int w, int h, int f) { for (int i = 0; i <= w; i++) { tenue(x + i, y, f); tenue(x + i, y + h, f); } for (int i = 0; i <= h; i++) { tenue(x, y + i, f); tenue(x + w, y + i, f); } }
    private void trama(int x, int y, int w, int h, int f) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) if (Math.floorMod(i + j, 4) == 0) tenue(x + i, y + j, f); }
    private void torre(int x, int y, int w, int h, int s) {
        for (int j = 0; j <= h; j++) { tenue(x, y + j, 190); tenue(x + w, y + j, 190); } int alto = y; for (int i = 0; i <= w; i++) { if (i % 6 == 0) { int n = y - (int) (Mate.azar(i / 6, s, 14) * 13); for (int j = Math.min(n, alto); j <= Math.max(n, alto); j++) tenue(x + i, j, 190); alto = n; } tenue(x + i, alto, 190); }
        trama(x + w * 2 / 3, y + 2, w / 3, h - 2, 100); for (int j = 9; j < h - 4; j += 9) for (int i = 2; i < w - 3; i += 8) if (Mate.azar(i + x, j + s, 15) > .55f) for (int k = 0; k < 5; k++) tenue(x + i + k, y + j, 95);
        for (int j = 14; j < h - 18; j += 30) { recuadro(x + w / 3, y + j, 5, 9, 185); for (int a = 1; a < 5; a++) for (int b = 1; b < 9; b++) tenue(x + w / 3 + a, y + j + b, 170); }
    }
    private void arco(int x, int y, int w, int h) { recuadro(x, y, w, h, 180); for (int i = 0; i <= 40; i++) { double g = Math.PI * i / 40; tenue(x + w / 2 + (int) (Math.cos(g) * w * .32), y + h / 2 - (int) (Math.sin(g) * w * .32), 190); } for (int j = h / 2; j < h; j++) { tenue(x + w / 2 - (int) (w * .32), y + j, 190); tenue(x + w / 2 + (int) (w * .32), y + j, 190); } trama(x + w * 5 / 6, y + 2, w / 6, h - 2, 100); }

    // --- signo dibujado con el dedo ---
    /** Traza entre dos puntos de la página (0 a 1). Devuelve si algo quedó dentro de la zona del signo. */
    public boolean trazar(float u0, float w0, float u1, float w1) {
        float x0 = u0 * ANCHO, y0 = w0 * ALTO, x1 = u1 * ANCHO, y1 = w1 * ALTO; boolean dentro = false;
        int pasos = Math.max(1, (int) (Math.hypot(x1 - x0, y1 - y0) / 1.5));
        for (int i = 0; i <= pasos; i++) {
            float cx = Mate.mezcla(x0, x1, (float) i / pasos), cy = Mate.mezcla(y0, y1, (float) i / pasos);
            for (int j = -8; j <= 8; j++) for (int k = -8; k <= 8; k++) { // cuadritos de 2 puntos: centro al blanco vivo, borde quemado y luz sobre el papel
                int bx = (int) cx / 2 + k, by = (int) cy / 2 + j; float d = (float) Math.hypot(bx * 2 + 1 - cx, by * 2 + 1 - cy), roto = Mate.azar(bx, by, 9), diente = Mate.azar(Math.floorDiv(bx, 2), Math.floorDiv(by, 2), 19) * .65f + roto * .35f;
                if (d > 16) continue; boolean centro = d < 3.0f + 1.6f * roto, quemado = d < 4.6f + 7.5f * diente * diente; float luz = 1 - d / 16, c = centro ? 1.1f - d * .075f : .33f * luz * luz;
                for (int b = 0; b < 2; b++) for (int a = 0; a < 2; a++) {
                    int px = bx * 2 + a, py = by * 2 + b; if (px < 2 || py < 2 || px >= ANCHO - 2 || py >= ALTO - 2) continue;
                    int q = py * ANCHO + px; if (c > calor[q]) calor[q] = c;
                    if (centro) { tinta[q * 4] = (byte) 235; tinta[q * 4 + 1] = 0; } if (quemado) tinta[q * 4 + 3] = (byte) Math.max(tinta[q * 4 + 3] & 255, centro ? 255 : 255 - (int) (d * d * .9f));
                }
            }
            float sx = (cx - SX) / CUADRO, sy = (cy - SY) / CUADRO;
            for (int j = (int) Math.floor(sy - 1); j <= sy + 1; j++) for (int k = (int) Math.floor(sx - 1); k <= sx + 1; k++) if (k >= 0 && j >= 0 && k < LADO && j < LADO) {
                float f = Mate.topar(1.35f - (float) Math.hypot(k + .5f - sx, j + .5f - sy), 0, 1); if (f > 0) { signo[j * LADO + k] = Math.max(signo[j * LADO + k], f); dentro = true; }
            }
        }
        caliente = true; version++; return dentro;
    }
    public byte[] signo() { byte[] b = new byte[LADO * LADO]; for (int i = 0; i < b.length; i++) b[i] = (byte) Math.round(signo[i] * 255); return b; }
    public boolean haySigno() { for (float f : signo) if (f > .3f) return true; return false; }

    /** El trazo se enfría de a poco: brasa, carbón y al final solo una marca. */
    public void enfriar(float dt) {
        if (!caliente) return;
        float k = (float) Math.exp(-dt * .55f); boolean queda = false;
        for (int i = 0; i < calor.length; i++) if (calor[i] > 0) { float c = calor[i] * k; if (c < .03f) c = 0; else queda = true; calor[i] = c; tinta[i * 4 + 2] = (byte) Math.min(255, Math.round(c * 231)); }
        caliente = queda; version++;
    }
}
