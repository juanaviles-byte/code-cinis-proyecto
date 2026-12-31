package nexo.honor.app;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Las láminas aprobadas, separadas en capas. Lo que se puede teñir se vuelve a pintar aquí cuando cambia su color. */
final class Capas {
    static final class Trozo { Bitmap de; final Rect donde = new Rect(); int ox, oy, hoja; /** Desde dónde se achica. */ float px, py; }
    private final Map<String, Trozo> trozos = new HashMap<>(); private Bitmap[] hojas; private final Map<String, Trozo> tenidos = new LinkedHashMap<String, Trozo>(64, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, Trozo> e) { return size() > 130; } };
    Bitmap fondo, hoja, noche, vivero; final boolean bloques; private static final float[] LIN = new float[256], LUZ = new float[256]; private static final byte[] SAL = new byte[4097];
    static { for (int i = 0; i < 256; i++) { LIN[i] = (float) Math.pow(i / 255.0, 2.2); float v = i / 255f; LUZ[i] = v * v * 3; } for (int i = 0; i < SAL.length; i++) { double v = i / 1024.0; if (v > .7) v = .7 + .3 * (1 - Math.exp(-(v - .7) / .3)); SAL[i] = (byte) Math.round(255 * Math.pow(Math.min(1, v), 1 / 2.2)); } }

    Capas(AssetManager a, boolean bloques) throws IOException {
        this.bloques = bloques; String c = "micelio/" + (bloques ? "bloques/" : "libro/"); int n = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(a.open(c + "indice.txt"), StandardCharsets.UTF_8))) { for (String l; (l = r.readLine()) != null; ) { String[] p = l.split(" "); Trozo t = new Trozo(); t.hoja = Integer.parseInt(p[1]); int x = Integer.parseInt(p[2]), y = Integer.parseInt(p[3]); t.donde.set(x, y, x + Integer.parseInt(p[4]), y + Integer.parseInt(p[5])); t.ox = Integer.parseInt(p[6]); t.oy = Integer.parseInt(p[7]); trozos.put(p[0], t); n = Math.max(n, t.hoja + 1); } }
        hojas = new Bitmap[n]; Set<String> hay = new HashSet<>(Arrays.asList(a.list(c.substring(0, c.length() - 1)))); for (int i = 0; i < n; i++) { boolean tinta = hay.contains("tinta-" + i + ".png"); hojas[i] = abre(a, c + (tinta ? "tinta-" : "capas-") + i + ".png", !tinta); } for (Trozo t : trozos.values()) t.de = hojas[t.hoja];
        fondo = abre(a, c + "fondo.jpg", true); hoja = bloques ? abre(a, c + "hoja.jpg", true) : fondo; noche = abre(a, c + "noche.jpg", true); vivero = abre(a, c + "vivero.jpg", true);
    }
    private static Bitmap abre(AssetManager a, String n, boolean placa) throws IOException { BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false; o.inPremultiplied = placa; o.inPreferredConfig = placa ? Bitmap.Config.HARDWARE : Bitmap.Config.ARGB_8888; try (InputStream s = a.open(n)) { Bitmap b = BitmapFactory.decodeStream(s, null, o); if (b == null) throw new IOException("no se pudo abrir " + n); return b; } }
    Trozo de(String n) { return trozos.get(n); }

    /** El sombrero solo, separado del cuerpo, con la orilla partida en tantos lugares. Su «ox, oy» sigue siendo el de la figura entera. */
    Trozo gorra(String n, int cuerpo, int sombrero, int motas, int grietas) {
        String k = "gorra-" + n + grietas + Integer.toHexString(cuerpo) + "," + Integer.toHexString(sombrero) + "," + Integer.toHexString(motas); Trozo ya = tenidos.get(k); if (ya != null) return ya; Trozo f = trozos.get("esbirro-" + n + "-f"), fm = trozos.get("esbirro-" + n + "-m"), c = trozos.get("pelado-" + n + "-f"), cm = trozos.get("pelado-" + n + "-m"); if (f == null || c == null) return null; int an = f.donde.width(), al = f.donde.height(), w = c.donde.width(), h = c.donde.height(); int[] r = pinta("esbirro-" + n, cuerpo, sombrero, motas, null, false), m = lee(fm), pc = lee(c), pm = lee(cm);
        int x0 = an, x1 = 0, y0 = al, y1 = 0; int[] hondo = new int[an]; for (int y = 0; y < al; y++) for (int x = 0; x < an; x++) { int i = y * an + x, u = x + f.ox - c.ox, v = y + f.oy - c.oy; boolean dentro = u >= 0 && v >= 0 && u < w && v < h; int a = dentro ? pc[v * w + u] >>> 24 : 0; boolean gorro = (m[i] >> 16 & 255) + (m[i] >> 8 & 255) > 3, suyo = dentro && (pm[v * w + u] >> 16 & 255) + (pm[v * w + u] >> 8 & 255) > 20; if (r[i] >>> 24 < 8 || suyo || !gorro && a > 90) { r[i] = 0; continue; } if (r[i] >>> 24 < 90) continue; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); hondo[x] = y; } if (x1 <= x0) return null;
        int paso = bloques ? 6 : 2, ancho = Math.max(12, (x1 - x0) / 13); float[] donde = {.27f, .66f, .45f, .86f, .10f}; for (int g = 0; g < Math.min(5, grietas); g++) { int cx = x0 + Math.round((x1 - x0) * donde[g]), alto = Math.round((y1 - y0) * (.34f + .08f * (g & 1))); for (int x = Math.max(0, cx - ancho * 2); x < Math.min(an, cx + ancho * 2); x++) for (int y = hondo[x]; y > hondo[x] - alto - 12 && y >= 0; y--) { int sube = (hondo[x] - y) / paso * paso, corre = (sube / Math.max(1, paso * 3) & 1) == 0 ? 0 : paso; float d = Math.abs((x - cx - corre) / paso * paso) - ancho / 2f * (1 - sube / (float) alto); int i = y * an + x; if (sube < alto && d <= 0) r[i] = 0; else if (d <= paso + 1 && sube < alto + paso) r[i] = r[i] & 0xff000000 | Pincel.luz(r[i] & 0xffffff, .55f); } }
        Trozo t = hecho(r, an, al); t.ox = f.ox; t.oy = f.oy; t.px = f.ox + (x0 + x1) / 2f; t.py = f.oy + y1 - (y1 - y0) * .30f; tenidos.put(k, t); return t;
    }
    private static Trozo hecho(int[] r, int an, int al) { Bitmap b = Bitmap.createBitmap(r, an, al, Bitmap.Config.ARGB_8888); Bitmap h = b.copy(Bitmap.Config.HARDWARE, false); if (h != null) { b.recycle(); b = h; } Trozo t = new Trozo(); t.de = b; t.donde.set(0, 0, an, al); return t; }
    /** Vuelve a pintar una figura con sus colores. «injertos» son los colores de torso, brazos y piernas, o nulo. */
    Trozo tenido(String n, int cuerpo, int sombrero, int motas, int[] injertos, boolean dormido) {
        String k = n + (dormido ? "z" : "") + Integer.toHexString(cuerpo) + "," + Integer.toHexString(sombrero) + "," + Integer.toHexString(motas) + (injertos == null ? "" : Arrays.toString(injertos)); Trozo ya = tenidos.get(k); if (ya != null) return ya; Trozo f = trozos.get(n + "-f"); int[] r = pinta(n, cuerpo, sombrero, motas, injertos, dormido); if (r == null) return null; Trozo t = hecho(r, f.donde.width(), f.donde.height()); t.ox = f.ox; t.oy = f.oy; tenidos.put(k, t); return t;
    }
    private int[] pinta(String n, int cuerpo, int sombrero, int motas, int[] injertos, boolean dormido) {
        boolean pelado = dormido && n.startsWith("pelado-"); if (dormido && trozos.get(n + "-d") == null) dormido = false; Trozo f = trozos.get(n + (dormido ? "-d" : "-f")), m = trozos.get(n + "-m"), j = injertos == null ? null : trozos.get(n + "-n"); if (f == null || m == null) return null; int an = f.donde.width(), al = f.donde.height(); int[] pf = lee(f), pm = lee(m), pn = j == null ? null : lee(j), r = new int[an * al]; if (pelado) parpados(n, f, pf);
        if (!firma.isEmpty() && (n.startsWith("esbirro-") || n.startsWith("grande-"))) borda(pm, an, al, n.startsWith("grande-") ? 5 : 3); float[][] c = new float[6][]; int[] q = {sombrero, motas, cuerpo, j == null ? 0 : injertos[0], j == null ? 0 : injertos[1], j == null ? 0 : injertos[2]}; for (int i = 0; i < 6; i++) c[i] = new float[] {LIN[q[i] >> 16 & 255], LIN[q[i] >> 8 & 255], LIN[q[i] & 255]};
        for (int i = 0; i < r.length; i++) { int a = pf[i] >>> 24; if (a == 0) continue; float R = LIN[pf[i] >> 16 & 255], G = LIN[pf[i] >> 8 & 255], B = LIN[pf[i] & 255]; int v = pm[i]; for (int z = 0; z < 3; z++) { int h = v >> (16 - 8 * z) & 255; if (h != 0) { float w = LUZ[h]; R += w * c[z][0]; G += w * c[z][1]; B += w * c[z][2]; } } if (pn != null) { v = pn[i]; for (int z = 0; z < 3; z++) { int h = v >> (16 - 8 * z) & 255; if (h != 0) { float w = LUZ[h]; R += w * c[3 + z][0]; G += w * c[3 + z][1]; B += w * c[3 + z][2]; } } } r[i] = a << 24 | sal(R) << 16 | sal(G) << 8 | sal(B); }
        return r;
    }
    /** Al que no tiene sombrero también se le cierran los ojos: se copian del que sí lo tiene. */
    private void parpados(String n, Trozo t, int[] px) { Trozo a = trozos.get("esbirro" + n.substring(6) + "-f"), b = trozos.get("esbirro" + n.substring(6) + "-d"); if (a == null || b == null) return; int[] pa = lee(a), pb = lee(b); int an = a.donde.width(), w = t.donde.width(), h = t.donde.height(); for (int i = 0; i < pa.length; i++) if (pa[i] != pb[i]) { int x = i % an + a.ox - t.ox, y = i / an + a.oy - t.oy; if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = pb[i]; } }
    private String firma = "";
    /** Su trazo va bordado en los sombreros: donde pasa, el sombrero toma el color de las motas y conserva su luz. */
    void firma(String t) { if (t.length() < 12) t = ""; if (t.equals(firma)) return; firma = t; tenidos.clear(); }
    private void borda(int[] m, int an, int al, int lado) {
        int x0 = an, x1 = 0, y0 = al, y1 = 0; for (int i = 0; i < m.length; i++) if ((m[i] >> 16 & 255) > 24) { int x = i % an, y = i / an; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); } if (x1 <= x0) return;
        int[][] f = Pincel.mascara(firma, (int) ((x1 - x0) * .42f / lado), (int) ((y1 - y0) * .40f / lado)); if (f == null) return; int w = f[0][0], h = f[0][1], ox = (x0 + x1 - w * lado) / 2, oy = y0 + (int) ((y1 - y0) * .60f) - h * lado / 2; for (int y = 0; y < h * lado; y++) for (int x = 0; x < w * lado; x++) { if (f[1][y / lado * w + x / lado] == 0) continue; int u = ox + x, v = oy + y; if (u < 0 || v < 0 || u >= an || v >= al) continue; int i = v * an + u, q = m[i]; m[i] = Math.max(q >> 16 & 255, q >> 8 & 255) << 8 | q & 0xff0000ff; }
    }
    private static int sal(float v) { return SAL[Math.max(0, Math.min(4096, (int) (v * 1024)))] & 255; }
    private int[] lee(Trozo t) { int an = t.donde.width(), al = t.donde.height(); int[] p = new int[an * al]; t.de.getPixels(p, 0, an, t.donde.left, t.donde.top, an, al); return p; }
}
