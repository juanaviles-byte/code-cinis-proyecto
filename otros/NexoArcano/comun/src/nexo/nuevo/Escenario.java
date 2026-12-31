package nexo.nuevo;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/** El lugar donde se para el cuerpo de una página: la hoja del libro, o el lugar de la clase en Bloques. La página escribe de un lado y el motor de esa vista lee del otro, cada uno en su hilo. Las medidas de pantalla van de 0 a 1. */
public final class Escenario {
    // ---- lo que cuenta el motor
    /** Falso mientras se pasa la hoja: todavía no hay dónde escribir. */ public volatile boolean listo; /** El libro se fue a otra hoja por su cuenta. */ public volatile boolean fuera;
    /** Las dos hojas a la vista: x, y, ancho y alto de la izquierda y de la derecha. Con una sola a la vista, las dos son la misma. Nada si la vista no tiene hojas. */ public volatile float[] hojas;
    /** Del cuerpo a la pantalla. */ public volatile float[] matriz;
    // ---- lo que pide la página
    /** El recuadro donde cabe el cuerpo: x, y, ancho y alto. */ public volatile float[] hueco = {.05f, .1f, .4f, .8f}; public volatile Bulto bulto; /** Lo que giró el dedo, en radianes. */ public volatile float gira, alza; /** Bloquecillos sueltos sobre el cuerpo, si la página los tiene. */ public volatile Rejilla rejilla;
    /** Golpes que sueltan bloquecillos: cuántos. */ public final ConcurrentLinkedQueue<Integer> golpes = new ConcurrentLinkedQueue<>();
    /** Dónde se ve un punto del cuerpo, o nada si aún no está. */
    public float[] lugar(float x, float y, float z) { float[] m = matriz; if (m == null) return null; float w = m[3] * x + m[7] * y + m[11] * z + m[15]; return new float[] {.5f + .5f * (m[0] * x + m[4] * y + m[8] * z + m[12]) / w, .5f - .5f * (m[1] * x + m[5] * y + m[9] * z + m[13]) / w}; }
    /** La malla del motor de cada vista. */ public interface Pone { void vaciar(); /** Una cara: doce números desde «i», sus esquinas. */ void cara(float[] p, int i, float nx, float ny, float nz, int color, boolean luz); void listo(); }

    // ---- medir
    private final float[] ms = new float[1200]; private int n; private long antes; public volatile boolean mide;
    /** El motor avisa cada cuadro que dibuja. */ public synchronized void cuadro(long t) { if (!mide) { antes = 0; return; } if (antes != 0 && n < ms.length) ms[n++] = (t - antes) / 1e6f; antes = t; }
    public synchronized void limpia() { n = 0; antes = 0; } public synchronized float[] tiempos() { float[] r = Arrays.copyOf(ms, n); Arrays.sort(r); return r; }

    /** Un cuadro de bloquecillos que cambia siempre: la materia de «Materia». Una celda mide uno; la primera va arriba a la izquierda y el centro queda en el cero. */
    public static final class Rejilla {
        public final int an, al; public final int[] px; public Rejilla(int an, int al, int[] px) { this.an = an; this.al = al; this.px = px; } private static final int[][] D = {{0, 0, 1}, {0, 1, 0}, {-1, 0, 0}, {1, 0, 0}};
        /** Cada bloquecillo lleva su frente y solo los lados que quedan a la vista. Cero es vacío; el primer byte dice si alumbra. */
        public void arma(Pone m) { m.vaciar(); float[] p = new float[12]; for (int y = 0; y < al; y++) for (int x = 0; x < an; x++) { int c = px[y * an + x]; if (c == 0) continue; float a = x - an / 2f + .5f, b = al / 2f - y - .5f; for (int d = 0; d < 4; d++) { if (d == 1 && y > 0 && px[(y - 1) * an + x] != 0 || d == 2 && x > 0 && px[y * an + x - 1] != 0 || d == 3 && x < an - 1 && px[y * an + x + 1] != 0) continue; Bulto.cara(p, 0, a, b, .5f, .5f, D[d]); m.cara(p, 0, D[d][0], D[d][1], D[d][2], c & 0xffffff, c >>> 24 > 128); } } m.listo(); }
    }
}
