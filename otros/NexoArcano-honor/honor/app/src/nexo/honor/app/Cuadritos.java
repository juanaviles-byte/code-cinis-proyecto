package nexo.honor.app;

import android.graphics.*;
import nexo.materia.*;

/** Muestra la materia viva del proyecto. En el libro cada cuadrito lleva un filo de luz; en Bloques, no. */
final class Cuadritos {
    final Materia m; private final int lado, an, al; private final int[] celdas, fino; private final Bitmap b; private final RectF r = new RectF(); private final Paint seco = new Paint(); private boolean primera = true; private final boolean filo;
    Cuadritos(Materia m, int lado, boolean filo) { this.m = m; this.lado = lado; this.filo = filo; celdas = new int[m.ancho * m.alto]; an = filo ? m.ancho * lado : m.ancho; al = filo ? m.alto * lado : m.alto; fino = filo ? new int[an * al] : celdas; b = Bitmap.createBitmap(an, al, Bitmap.Config.ARGB_8888); }
    void dibuja(Canvas c, float x, float y, boolean noche) {
        if (primera) { m.despierta(0, 0); m.despierta(m.ancho - 1, m.alto - 1); primera = false; }
        if (m.pintar(celdas)) { if (filo) for (int j = 0; j < m.alto; j++) for (int i = 0; i < m.ancho; i++) { int q = celdas[j * m.ancho + i], d = j * lado * an + i * lado; if (q >>> 24 == 0) { for (int v = 0; v < lado; v++) java.util.Arrays.fill(fino, d + v * an, d + v * an + lado, 0); continue; } boolean arriba = j == 0 || celdas[(j - 1) * m.ancho + i] >>> 24 == 0; int claro = q & 0xff000000 | Pincel.luz(q & 0xffffff, arriba ? 1.5f : 1.14f), oscuro = q & 0xff000000 | Pincel.luz(q & 0xffffff, .78f); for (int v = 0; v < lado; v++) for (int u = 0; u < lado; u++) fino[d + v * an + u] = v == 0 || u == 0 ? claro : v == lado - 1 || u == lado - 1 ? oscuro : q; } b.setPixels(fino, 0, an, 0, 0, an, al); }
        r.set(x, y, x + m.ancho * lado, y + m.alto * lado); seco.setAlpha(noche ? 110 : 255); c.drawBitmap(b, null, r, seco);
    }
}
