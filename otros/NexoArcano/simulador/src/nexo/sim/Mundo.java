package nexo.sim;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.*;
import nexo.motor.Maqueta;
import nexo.motor.Maquetas;
import nexo.motor.Mezcla;

/** Un trocito de mundo de mentira: aquí se ve el efecto de lo que hago en el libro. */
final class Mundo extends JComponent {
    private static final int N = 32, ANCHO = 520, ALTO = 460, SUELO = 330; private byte[] signo; private String nombre = ""; private int giro = -1; private int[] siembra; private BufferedImage dibujo; private int que, a, b; private byte[] datos; private static final int FRASCO = 1, JUICIO = 2, CADENA = 3, JURA = 4, MARCA = 5; private long desde = System.nanoTime();
    private final Timer reloj = new Timer(50, e -> repaint());
    Mundo() { setPreferredSize(new Dimension(ANCHO, ALTO)); setMaximumSize(getPreferredSize()); }
    private void empezar() { desde = System.nanoTime(); if (!reloj.isRunning()) reloj.start(); repaint(); }
    private void otro(int q, byte[] d) { vacio(); que = q; datos = d == null ? null : d.clone(); empezar(); }
    void frasco(int x, int y) { otro(FRASCO, null); a = x; b = y; } void juzga(int cuanto) { otro(JUICIO, null); a = cuanto; } void ordena(byte[] o) { otro(CADENA, o); } void jura(byte[] s) { otro(JURA, s); } void marca(byte[] s) { otro(MARCA, s); }
    void vacio() { que = 0; signo = null; siembra = null; giro = -1; dibujo = null; reloj.stop(); repaint(); }
    void arde(String cual, byte[] s) { vacio(); nombre = cual; signo = s.clone(); empezar(); }
    void proyecta(int cuartos) { vacio(); giro = cuartos; dibujo = bloques(girada(Maquetas.altar(), cuartos), 15, true); empezar(); }
    void siembra(int[] casillas) { vacio(); siembra = casillas; empezar(); }
    private float azar(int a, int b) { int h = a * 374761393 + b * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xffff) / 65535f; }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0; g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); float t = (System.nanoTime() - desde) / 1e9f; int w = getWidth(), h = getHeight();
        g.setPaint(new GradientPaint(0, 0, new Color(0x1a2036), 0, h, new Color(0x3b3a4a))); g.fillRect(0, 0, w, h); for (int i = 0; i < 40; i++) { g.setColor(new Color(255, 255, 255, 60 + (int) (120 * azar(i, 1)))); g.fillRect((int) (azar(i, 2) * w), (int) (azar(i, 3) * 190), 2, 2); }
        suelo(g, w);
        if (que == FRASCO) frasco(g, t, w); else if (que == JUICIO) juicio(g, t, w, h); else if (que == CADENA) cadena(g, t, w); else if (que == JURA) jurado(g, t, w); else if (que == MARCA) tapa(g, t, w); else if (signo != null) signo(g, t, w); else if (giro >= 0) { float sube = Math.min(1, t / 1.4f); int alto = (int) (dibujo.getHeight() * sube); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, .62f + .22f * (float) Math.sin(t * 2.6))); int x = (w - dibujo.getWidth()) / 2, y = SUELO + 95 - dibujo.getHeight(); g.setClip(x, y + dibujo.getHeight() - alto, dibujo.getWidth(), alto); g.drawImage(dibujo, x, y, null); g.setClip(null); g.setComposite(AlphaComposite.SrcOver); }
        else if (siembra != null) jardin(g, t, w); else letra(g, "Aquí se verá lo que hagas en el libro.", w);
    }
    private void letra(Graphics2D g, String s, int w) { g.setFont(new Font("Segoe UI", Font.BOLD, 18)); g.setColor(new Color(0xf6e8cc)); g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, 34); }
    private void suelo(Graphics2D g, int w) { for (int z = -7; z < 8; z++) for (int x = -7; x < 8; x++) { int px = w / 2 + (x - z) * 22, py = SUELO + (x + z) * 11; int v = (int) (18 * azar(x + 20, z + 40)); rombo(g, px, py, 22, 11, new Color(58 + v, 92 + v, 46 + v / 2)); } }
    private static void rombo(Graphics2D g, float x, float y, float a, float b, Color c) { Path2D p = new Path2D.Float(); p.moveTo(x, y - b); p.lineTo(x + a, y); p.lineTo(x, y + b); p.lineTo(x - a, y); p.closePath(); g.setColor(c); g.fill(p); }

    /** Mi signo, ardiendo en el aire tal como lo dibujé. */
    private void signo(Graphics2D g, float t, int w) {
        letra(g, "Tu signo de " + nombre + " arde en el mundo", w); int c = 8, x0 = (w - N * c) / 2, y0 = 62; float nace = Math.min(1, t / .8f);
        g.setPaint(new RadialGradientPaint(w / 2f, SUELO + 10, 190, new float[] {0, 1}, new Color[] {new Color(255, 150, 50, (int) (nace * (95 + 25 * Math.sin(t * 7)))), new Color(255, 120, 30, 0)})); g.fillOval(w / 2 - 210, SUELO - 80, 420, 180);
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) { int v = signo[j * N + i] & 255; if (v < 90 || azar(i, j) > nace) continue; float late = .5f + .5f * (float) Math.sin(t * 6 + i * .7 + j * .9), d = (float) Math.hypot(i - 15.5, j - 15.5) / 22; int x = x0 + i * c, y = y0 + j * c;
            for (int k = 3; k > 0; k--) { float f = (t * 1.6f + azar(i * 7 + k, j)) % 1; g.setColor(new Color(255, (int) (190 * (1 - f)) + 40, 30, (int) (150 * (1 - f)))); int s = (int) (c * (1 - f * .7f)); g.fillRect(x + (c - s) / 2, (int) (y - f * 20), s, s); }
            g.setColor(new Color(255, Math.min(255, (int) (235 - 130 * d + 30 * late)), (int) Math.max(20, 150 - 190 * d + 40 * late))); g.fillRect(x, y, c, c); }
    }
    private static float entre(float a, float b, float t) { t = Math.max(0, Math.min(1, (t - a) / (b - a))); return t * t * (3 - 2 * t); }
    /** Un frasco nuevo, con el color que nació de los dos, cae a mis pies. */
    private void frasco(Graphics2D g, float t, int w) {
        letra(g, "Tu frasco está listo", w); int c = Mezcla.junta(a, b), q = 9, x0 = w / 2 - 6 * q; float baja = entre(0, .55f, t), y0 = SUELO - 130 - 190 * (1 - baja) + (baja < 1 ? 0 : 5 * (float) Math.sin(t * 2.4));
        String[] f = {"....tttt....", "....tttt....", "...vvvvvv...", "....v..v....", "....v..v....", "...v....v...", "..v......v..", ".v.llllll.v.", "v.llllllll.v", "vllllllllllv", "vllllllllllv", ".vllllllllv.", "..vvvvvvvv.."};
        g.setPaint(new RadialGradientPaint(w / 2f, SUELO + 12, 150, new float[] {0, 1}, new Color[] {new Color(c >> 16 & 255, c >> 8 & 255, c & 255, 110), new Color(c >> 16 & 255, c >> 8 & 255, c & 255, 0)})); g.fillOval(w / 2 - 150, SUELO - 50, 300, 124);
        for (int j = 0; j < f.length; j++) for (int i = 0; i < 12; i++) { char k = f[j].charAt(i); if (k == '.') continue; Color p = new Color(k == 't' ? 0xb07a44 : k == 'v' ? 0x9fb6c8 : c); if (k == 'l' && azar(i + (int) (t * 5), j) > .86f) p = p.brighter(); g.setColor(p); g.fillRect(x0 + i * q, (int) y0 + j * q, q, q); }
        g.setColor(new Color(255, 255, 255, 170)); g.fillRect(x0 + 2 * q, (int) y0 + 8 * q, q, 3 * q); for (int i = 0; i < 2; i++) { g.setColor(new Color(Mezcla.color(i == 0 ? a : b))); g.fillRect(w / 2 - 34 + i * 38, 46, 28, 28); }
    }
    /** El mismo campo, partido en día y noche justo donde quedó la línea. */
    private void juicio(Graphics2D g, float t, int w, int h) {
        int x = (int) (w * a / 100f * entre(0, .8f, t)); Shape antes = g.getClip(); g.clipRect(0, 0, x, h); g.setPaint(new GradientPaint(0, 0, new Color(0x86bfe8), 0, h, new Color(0xf3e2b8))); g.fillRect(0, 0, w, h); for (int z = -7; z < 8; z++) for (int i = -7; i < 8; i++) { int v = (int) (18 * azar(i + 20, z + 40)); rombo(g, w / 2 + (i - z) * 22, SUELO + (i + z) * 11, 22, 11, new Color(118 + v, 176 + v, 80 + v / 2)); }
        g.setColor(new Color(0xffd94a)); g.fillRect(60, 90, 54, 54); g.setClip(antes); g.clipRect(x, 0, w - x, h); g.setColor(new Color(20, 12, 44, 110)); g.fillRect(0, 0, w, h); g.setColor(new Color(0xd9ccff)); g.fillRect(w - 114, 90, 46, 46); g.setClip(antes);
        for (int y = 0; y < h; y += 14) { g.setColor(y / 14 % 2 == 0 ? Color.WHITE : new Color(0xc9b4ff)); g.fillRect(x - 3 + (int) (5 * (azar(y, 3) - .5f)), y, 6, 14); } g.setColor(new Color(0, 0, 0, 120)); g.fillRect(w / 2 - 190, 12, 380, 32); letra(g, "La línea quedó donde la pusiste", w);
    }
    /** Mis deudas en el orden nuevo: la primera, cerrada y fría. */
    private void cadena(Graphics2D g, float t, int w) {
        letra(g, "Este es tu nuevo orden", w); int[] rayas = {3, 5, 2, 4, 1}; for (int i = 0; i < 5; i++) { float n = entre(i * .16f, i * .16f + .4f, t); if (n <= 0) continue; int an = 210, al = 50, x = (w - an) / 2, y = 62 + i * 66 - (int) (40 * (1 - n)); boolean uno = i == 0;
            g.setColor(new Color(uno ? 0x9aa7b4 : 0x6d7178)); g.fillRect(x, y, an, 11); g.fillRect(x, y + al - 11, an, 11); g.fillRect(x, y, 11, al); g.fillRect(x + an - 11, y, 11, uno ? al : 18); g.setColor(new Color(0x4a3328)); g.fillRect(x + 26, y + 15, an - 52, al - 30); int r = rayas[datos[i]]; g.setColor(new Color(uno ? 0xcfd6dc : 0xff4a26)); for (int k = 0; k < r; k++) g.fillRect(w / 2 - r * 9 + k * 18 + 5, y + 17, 8, al - 34); if (i < 4) { g.setColor(new Color(0x8b9098)); g.fillRect(w / 2 - 8, y + al, 16, 16); } }
    }
    private void puntos(Graphics2D g, int x0, int y0, int c, float t, Color frio) { float arde = 1 - entre(.8f, 2.6f, t); for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) if ((datos[j * N + i] & 255) > 90 && azar(i, j) <= t / .7f) { g.setColor(new Color((int) (frio.getRed() + (255 - frio.getRed()) * arde), (int) (frio.getGreen() + (150 + 70 * azar(j, i) - frio.getGreen()) * arde), (int) (frio.getBlue() + (40 - frio.getBlue()) * arde))); g.fillRect(x0 + i * c, y0 + j * c, c, c); } }
    /** Mi firma se quema y se enfría en el papel del juramento. */
    private void jurado(Graphics2D g, float t, int w) { letra(g, "Tu juramento quedó firmado", w); int x = w / 2 - 130, y = 56; g.setColor(new Color(0, 0, 0, 90)); g.fillRect(x + 8, y + 10, 260, 330); g.setColor(new Color(0xe9d8b2)); g.fillRect(x, y, 260, 330); g.setColor(new Color(0x6b5136)); for (int i = 0; i < 3; i++) g.fillRect(x + 30, y + 26 + i * 16, 200 - i * 34, 5); puntos(g, x + 18, y + 88, 7, t, new Color(0x3a2014)); }
    /** Mi emblema grabado en la tapa del libro que llevo en la mano. */
    private void tapa(Graphics2D g, float t, int w) { letra(g, "Tu marca está en la tapa", w); int x = w / 2 - 125, y = 56; g.setColor(new Color(0, 0, 0, 90)); g.fillRect(x + 8, y + 10, 250, 330); g.setColor(new Color(0x6a2632)); g.fillRect(x, y, 250, 330); g.setColor(new Color(0x4a1a24)); g.fillRect(x, y, 26, 330); g.setColor(new Color(0xc8764a)); for (int i = 0; i < 4; i++) g.fillRect(x + (i % 2 == 0 ? 26 : 214), y + (i < 2 ? 0 : 294), 36, 36); g.setColor(new Color(0x3b3a42)); g.fillRect(x + 48, y + 74, 178, 178); puntos(g, x + 57, y + 83, 5, t, new Color(0xe0a268)); }
    private void jardin(Graphics2D g, float t, int w) {
        letra(g, "Nace el jardín que sembraste", w); int n = siembra.length; for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) rombo(g, px(x, z, w), py(x, z), 13, 6.5f, new Color(z % 2 == 0 ? 0x7a4d30 : 0x68402a));
        float[] cuando = new float[256]; java.util.Arrays.fill(cuando, -1); for (int i = 0; i < n; i++) cuando[siembra[i]] = i * .085f; float fin = n * .085f + 1.4f;
        for (int s = 0; s < 31; s++) for (int x = 0; x < 16; x++) { int z = s - x; if (z < 0 || z > 15 || cuando[z * 16 + x] < 0) continue; float a = t - cuando[z * 16 + x], X = px(x, z, w), Y = py(x, z);
            if (a < 0) { g.setColor(new Color(0x8ee84a)); g.fillRect((int) X - 3, (int) Y - 6, 6, 6); continue; } if (a < 1.1f) { for (int k = 0; k < 5; k++) { float f = (a * 1.8f + k / 5f) % 1; int q = (int) (11 * (1 - f * .7f)); g.setColor(new Color(255, (int) (210 * (1 - f)) + 30, 30, (int) (230 * (1 - f * .6f)))); g.fillRect((int) (X - q / 2f + 5 * (azar(k, x + z * 16) - .5f)), (int) (Y - 6 - f * 26), q, q); } continue; }
            rombo(g, X, Y, 13, 6.5f, new Color(0x77716b)); float c = Math.max(0, Math.min(1, (t - fin - cuando[z * 16 + x]) / .7f)); if (c <= 0) continue; int al = (int) (c * (14 + 10 * azar(x, z))); g.setColor(new Color(0x4f9a2f)); g.fillRect((int) X - 2, (int) Y - al, 4, al); int f = (int) (c * 5); g.fillRect((int) X - 7, (int) Y - f, 14, f); int[] flor = {0xff9a2a, 0xffd23c, 0xf2622e, 0x7ccb48}; g.setColor(new Color(flor[(int) (azar(x * 5, z) * 3.99f)])); int q = (int) (c * 12); g.fillRect((int) X - q / 2, (int) Y - al - q / 2, q, q); }
    }
    private static float px(int x, int z, int w) { return w / 2f + (x - z) * 13; } private static float py(int x, int z) { return SUELO - 80 + (x + z) * 6.5f; }

    private static Maqueta girada(Maqueta m, int cuartos) { for (int c = 0; c < cuartos; c++) { Maqueta q = new Maqueta(m.fondo, m.alto, m.ancho); for (int y = 0; y < m.alto; y++) for (int z = 0; z < m.fondo; z++) for (int x = 0; x < m.ancho; x++) if (m.en(x, y, z) != 0) q.pon(z, y, m.ancho - 1 - x, m.en(x, y, z) & 0xffffff); m = q; } return m; }
    /** Bloques vistos en diagonal. Como silueta, son de luz y se ve a través. */
    private static BufferedImage bloques(Maqueta m, int lado, boolean silueta) {
        float a = lado, b = lado / 2f, h = lado * 1.1f; BufferedImage im = new BufferedImage((int) ((m.ancho + m.fondo) * a) + 4, (int) ((m.ancho + m.fondo) * b + m.alto * h) + 4, BufferedImage.TYPE_INT_ARGB); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); float x0 = m.fondo * a + 2, y0 = m.alto * h + 2;
        for (int y = 0; y < m.alto; y++) for (int z = 0; z < m.fondo; z++) for (int x = 0; x < m.ancho; x++) { int c = m.en(x, y, z); if (c == 0) continue; float X = x0 + (x - z) * a, Y = y0 + (x + z) * b - y * h; boolean arriba = m.hay(x, y + 1, z), izq = m.hay(x, y, z + 1), der = m.hay(x + 1, y, z);
            if (!arriba) cara(g, silueta, 0xffd98a, 90, X, Y - h, X + a, Y - h + b, X, Y - h + 2 * b, X - a, Y - h + b); if (!izq) cara(g, silueta, 0xffa84a, 70, X - a, Y - h + b, X, Y - h + 2 * b, X, Y + 2 * b, X - a, Y + b); if (!der) cara(g, silueta, 0xd9782e, 70, X + a, Y - h + b, X, Y - h + 2 * b, X, Y + 2 * b, X + a, Y + b); }
        g.dispose(); return im;
    }
    private static void cara(Graphics2D g, boolean s, int c, int alfa, float... p) { Path2D q = new Path2D.Float(); q.moveTo(p[0], p[1]); for (int i = 2; i < p.length; i += 2) q.lineTo(p[i], p[i + 1]); q.closePath(); g.setComposite(AlphaComposite.Src); g.setColor(new Color(c >> 16 & 255, c >> 8 & 255, c & 255, s ? alfa : 255)); g.fill(q); g.setColor(new Color(255, 226, 160, 210)); g.draw(q); }
}
