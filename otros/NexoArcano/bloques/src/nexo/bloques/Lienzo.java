package nexo.bloques;

import java.util.*;

/** La interfaz plana. Se pinta píxel por píxel en la medida del juego y se amplía siempre por un número entero: nada puede quedar borroso ni a medio píxel. */
final class Lienzo {
    private static int serie; final int ancho, alto; final int[] px; int version = ++serie; final Letra letra; final Pintor pintor;
    /** Textos escritos: x, y, ancho, alto y color. Sirven para comprobar que se leen. */
    static final class Texto { int x, y, an, al, color; String que; } final List<Texto> textos = new ArrayList<>();
    Lienzo(int ancho, int alto, Letra letra, Pintor pintor) { this.ancho = ancho; this.alto = alto; this.letra = letra; this.pintor = pintor; px = new int[ancho * alto]; }
    /** Hay algo nuevo que mandar a la pantalla. */ void listo() { version = ++serie; } static int otraSerie() { return ++serie; }
    void limpiar() { Arrays.fill(px, 0); textos.clear(); }

    /** Solo se pinta entre estas columnas: para lo que se pasa con el dedo y asoma por los lados. */ int desde, hasta = Integer.MAX_VALUE;
    void punto(int x, int y, int c) { if (x < 0 || y < 0 || x >= ancho || y >= alto || x < desde || x >= hasta) return; int f = c >>> 24, i = y * ancho + x; if (f == 255) { px[i] = c; return; } if (f == 0) return; int b = px[i], fb = b >>> 24, fr = f + fb * (255 - f) / 255, r = fr << 24; for (int s = 0; s < 24; s += 8) r |= ((c >>> s & 255) * f + (b >>> s & 255) * fb * (255 - f) / 255) / fr << s; px[i] = r; }
    void caja(int x, int y, int an, int al, int c) { for (int j = y; j < y + al; j++) for (int i = x; i < x + an; i++) punto(i, j, c); }
    void borde(int x, int y, int an, int al, int claro, int oscuro) { caja(x, y, an, 1, claro); caja(x, y, 1, al, claro); caja(x, y + al - 1, an, 1, oscuro); caja(x + an - 1, y, 1, al, oscuro); punto(x + an - 1, y, claro); punto(x, y + al - 1, oscuro); }
    /** Cubre un recuadro repitiendo una textura; «luz» la oscurece, como el fondo de los menús. */
    void teja(int x, int y, int an, int al, String t, float luz, float paso) { int[] q = pintor.cuadro(t, paso); for (int j = 0; j < al; j++) for (int i = 0; i < an; i++) { int c = q[(j & 15) * 16 + (i & 15)]; if (c >>> 24 != 0) punto(x + i, y + j, tono(c, luz)); } }
    static int tono(int c, float l) { int r = c & 0xff000000; for (int s = 0; s < 24; s += 8) r |= Math.min(255, Math.round((c >>> s & 255) * l)) << s; return r; }
    void sprite(int x, int y, String t, float paso) { int[] q = pintor.cuadro(t, paso); for (int i = 0; i < 256; i++) if (q[i] != 0) punto(x + i % 16, y + i / 16, q[i]); }
    void silueta(int x, int y, String t, int c) { int[] q = pintor.cuadro(t, 0); for (int i = 0; i < 256; i++) if (q[i] >>> 24 > 128) punto(x + i % 16, y + i / 16, c); }

    int texto(int x, int y, String t, int c, boolean sombra, boolean negra) {
        if ((c & 0xff000000) == 0) c |= 0xff000000; if (sombra) escribe(x + 1, y + 1, t, tono(c, .25f), negra); int fin = escribe(x, y, t, c, negra); Texto q = new Texto(); q.x = x; q.y = y - 2; q.an = fin - x; q.al = 11; q.color = c; q.que = t; if (x > desde && fin < hasta - 1) textos.add(q); return fin;
    }
    int texto(int x, int y, String t, int c) { return texto(x, y, t, c, true, false); }
    void centrado(int cx, int y, String t, int c, boolean sombra) { texto(cx - letra.ancho(t, false) / 2, y, t, c, sombra, false); }
    private int escribe(int x, int y, String t, int c, boolean negra) { for (int k = 0; k < t.length(); k++) { Letra.Signo s = letra.de(t.charAt(k)); for (int f = 0; f < 12; f++) if (s.filas[f] != 0) for (int i = 0; i < 6; i++) if ((s.filas[f] >> i & 1) != 0) { punto(x + i, y + f - Letra.SOBRE, c); if (negra) punto(x + i + 1, y + f - Letra.SOBRE, c); } x += s.ancho + (negra ? 2 : 1); } return x - 1; }

    // ---- piezas del juego ----
    /** Panel gris de cofre: canto negro sin esquinas, luz arriba y sombra abajo. */
    void panel(int x, int y, int an, int al, int base) {
        int neg = 0xff000000, luz = tono(base, 1.29f), som = tono(base, .43f); caja(x + 2, y, an - 4, 1, neg); caja(x + 2, y + al - 1, an - 4, 1, neg); caja(x, y + 2, 1, al - 4, neg); caja(x + an - 1, y + 2, 1, al - 4, neg); punto(x + 1, y + 1, neg); punto(x + an - 2, y + 1, neg); punto(x + 1, y + al - 2, neg); punto(x + an - 2, y + al - 2, neg);
        caja(x + 1, y + 2, an - 2, al - 4, base); caja(x + 2, y + 1, an - 4, al - 2, base); caja(x + 2, y + 1, an - 5, 2, luz); caja(x + 1, y + 2, 2, al - 5, luz); caja(x + 3, y + al - 3, an - 5, 2, som); caja(x + an - 3, y + 3, 2, al - 5, som); punto(x + 3, y + 3, luz); punto(x + an - 4, y + al - 4, som);
    }
    /** Casilla hundida. */
    void casilla(int x, int y, int an, int al, int base) { caja(x, y, an, al, tono(base, .70f)); borde(x, y, an, al, tono(base, .28f), 0xffffffff); punto(x + an - 1, y, tono(base, .70f)); punto(x, y + al - 1, tono(base, .70f)); }
    /** Botón de piedra de 20 de alto. */
    void boton(int x, int y, int an, String t, int base, boolean apretado, boolean elegido) { placa(x, y, an, 20, base, apretado); if (elegido) borde(x, y, an, 20, -1, -1); centrado(x + an / 2, y + 7 + (apretado ? 1 : 0), t, 0xffffff, true); }
    /** La misma piedra, de cualquier alto. */
    void placa(int x, int y, int an, int al, int base, boolean apretado) {
        caja(x, y, an, al, 0xff000000); int b = apretado ? tono(base, .6f) : base; for (int j = 1; j < al - 1; j++) for (int i = 1; i < an - 1; i++) { float g = Pintor.az(i / 3, j, 5) * .6f + Pintor.az(i, j, 6) * .4f; punto(x + i, y + j, tono(b, .92f + .16f * g)); } if (!apretado) { caja(x + 1, y + 1, an - 2, 1, tono(b, 1.75f)); caja(x + 1, y + 1, 1, al - 3, tono(b, 1.75f)); caja(x + 1, y + al - 3, an - 2, 2, tono(b, .58f)); caja(x + an - 2, y + 2, 1, al - 4, tono(b, .58f)); } else caja(x + 1, y + 1, an - 2, 2, tono(b, .55f));
    }
    /** Etiqueta oscura con borde morado. */
    void etiqueta(int x, int y, int an, int al) {
        int f = 0xf4100010; caja(x + 1, y, an - 2, al, f); caja(x, y + 1, 1, al - 2, f); caja(x + an - 1, y + 1, 1, al - 2, f); for (int j = 1; j < al - 1; j++) { int c = Pintor.mezcla(0xff2c0a68, 0xff1a0644, (j - 1) / (float) (al - 3)); punto(x + 1, y + j, c); punto(x + an - 2, y + j, c); } caja(x + 1, y + 1, an - 2, 1, 0xff2c0a68); caja(x + 1, y + al - 2, an - 2, 1, 0xff1a0644);
    }
    void barra(int x, int y, int an, float n, int vivo) { caja(x, y, an, 5, 0xff000000); for (int i = 1; i < an - 1; i++) { boolean lleno = i - 1 < n * (an - 2), corte = i % 10 == 0; for (int j = 1; j < 4; j++) punto(x + i, y + j, lleno ? tono(vivo, corte ? .55f : j == 1 ? 1.15f : j == 2 ? .9f : .6f) : tono(0xff40464a, corte ? .5f : j == 1 ? .55f : .85f)); } }
}
