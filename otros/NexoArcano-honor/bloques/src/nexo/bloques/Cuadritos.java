package nexo.bloques;

import java.util.function.IntPredicate;

/** Un dibujo de 16×16 vuelto objeto de cubitos, entero o por partes. Mide «lado» por punto, tiene «fondo» de grosor y su centro queda en el cero. */
final class Cuadritos {
    private Cuadritos() {}
    /** «es» dice qué puntos entran (y·16+x). Los del color «vivo» alumbran solos. Lo que queda tapado por un vecino no se arma. */
    static void arma(Forma f, int[] q, IntPredicate es, float lado, float fondo, int vivo, Pintor.Tela t) {
        f.vaciar(); for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int i = y * 16 + x; if (!hay(q, es, x, y)) continue; int n = x; while (n < 15 && hay(q, es, n + 1, y) && q[y * 16 + n + 1] == q[i]) n++; float a = (x - 8) * lado, b = (n - 7) * lado, c = (7 - y) * lado; boolean luz = q[i] == vivo; f.caja(a, c, -fondo / 2, b, c + lado, fondo / 2, t, q[i], luz, 1 << Forma.SUR | (hay(q, es, x - 1, y) ? 0 : 1 << Forma.OESTE) | (hay(q, es, n + 1, y) ? 0 : 1 << Forma.ESTE));
            for (int k = x; k <= n; k++) { int m = (hay(q, es, k, y - 1) ? 0 : 1 << Forma.ARRIBA) | (hay(q, es, k, y + 1) ? 0 : 1 << Forma.ABAJO); if (m != 0) f.caja((k - 8) * lado, c, -fondo / 2, (k - 7) * lado, c + lado, fondo / 2, t, q[i], luz, m); } x = n; } f.listo();
    }
    private static boolean hay(int[] q, IntPredicate es, int x, int y) { return x >= 0 && y >= 0 && x < 16 && y < 16 && q[y * 16 + x] >>> 24 > 127 && es.test(y * 16 + x); }
}
