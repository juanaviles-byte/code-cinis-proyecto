package nexo.honor.app;

import android.graphics.*;

/** Las esporas que caen hacia donde se inclina el teléfono, en cualquier ángulo. Se juntan abajo y se van solas. */
final class Esporas {
    static final int X = 150, Y = 480, LADO = 6, AN = 180, AL = 216; private final Granos g = new Granos(AN, AL); private final Bitmap b = Bitmap.createBitmap(AN, AL, Bitmap.Config.ARGB_8888); private final int[] px = new int[AN * AL], color = new int[64]; private final RectF r = new RectF(X, Y, X + AN * LADO, Y + AL * LADO); private final Paint seco = new Paint(); private int colores = 0, hay; private float acumula; private final java.util.Random z = new java.util.Random(4);
    /** Suelta «n» granos alrededor de un punto de la hoja. */
    void suelta(float x, float y, int rgb, int n, int ancho) { int q = 0; for (int i = 1; i <= colores; i++) if (color[i] == rgb) q = i; if (q == 0) { if (colores >= 60) colores = 0; q = ++colores; color[q] = rgb; } for (int i = 0; i < n && hay < 1400; i++) if (g.echar((int) ((x - X) / LADO + (z.nextFloat() - .5f) * ancho), (int) ((y - Y) / LADO + (z.nextFloat() - .5f) * ancho), q)) hay++; }
    boolean quedan() { return hay > 0; }
    /** Cuántas se posaron desde la última vez, y a qué lado: -1 izquierda, 1 derecha. */ int posadas; float lado;
    void paso(float dt, float fx, float fy) {
        if (hay == 0) return; acumula += dt * 60; int veces = Math.min(3, (int) acumula); acumula -= (int) acumula; for (int i = 0; i < veces; i++) g.paso(fx, fy); g.disuelve(z, veces * .0035f); hay = g.cuantos(); posadas = g.posados; lado = posadas == 0 ? 0 : (g.sumaX / (float) posadas - AN / 2f) / (AN / 2f);
    }
    void oidas() { g.posados = g.sumaX = posadas = 0;
    }
    void dibuja(Canvas c, boolean noche) { if (hay == 0) return; for (int j = 0; j < AL; j++) for (int i = 0; i < AN; i++) { int q = g.que(i, j); px[j * AN + i] = q == 0 ? 0 : 0xff000000 | Pincel.luz(color[q], .86f + .28f * ((i * 7 + j * 13) % 8) / 8f); } b.setPixels(px, 0, AN, 0, 0, AN, AL); c.drawBitmap(b, null, r, seco); }
}
