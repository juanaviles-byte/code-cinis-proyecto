package nexo.motor;

import java.util.List;

/**
 * Cómo se elige un libro, igual en las dos vistas: se pasa el estante con el dedo, se toca uno y ese sale y se abre. El toque que frena no elige y un dedo cortado tampoco.
 * El orden es el de «aspectos/lista.txt», por columnas. Aquí no hay dibujo: cada vista hereda de ésta y pinta sus propias tapas.
 */
public abstract class Repisa {
    /** Lo que tarda en salir el libro elegido, en segundos. */ private static final float SALE = .42f;
    protected float w, h, cm, cielo, pie, margen, celdaW, celdaH, corre, va, sale, hora; protected int filas = 1, cols = 1, total, puesto = -1, elegido = -1, bajo = -1; private float x0, y0, ultX, corrio; private long toco; private boolean dedo, jala;
    /** Pantalla, centímetro y casillas. Al girar, lo que estaba a la vista sigue a la vista. */
    protected final void casillas(int total, float w, float h, float cm, float cielo, float pie, int filas, float celdaW, float celdaH) { float antes = corre / Math.max(1, this.celdaW * this.filas); this.total = total; this.w = w; this.h = h; this.cm = cm; this.cielo = cielo; this.pie = pie; this.filas = filas; this.celdaW = celdaW; this.celdaH = celdaH; margen = .3f * cm; cols = (total + filas - 1) / filas; corre = Math.max(0, Math.min(tope(), antes * celdaW * filas)); }
    protected final float tope() { return Math.max(0, cols * celdaW + 2 * margen - w); } protected final float cx(int i) { return margen + (i / filas + .5f) * celdaW - corre; } protected final float techo(int i) { return cielo + (i % filas) * celdaH; }
    /** Al abrirlo, el libro que se lleva puesto queda a la vista. */
    public void abrir(int i) { puesto = i; nace = hora; java.util.Calendar c = java.util.Calendar.getInstance(); int d = dia > 0 ? dia : c.get(java.util.Calendar.MONTH) * 100 + 100 + c.get(java.util.Calendar.DAY_OF_MONTH); hila = !calma && d == 1226; elegido = bajo = -1; sale = va = 0; dedo = jala = false; corre = Math.max(0, Math.min(tope(), (Math.max(0, puesto) / filas + .5f) * celdaW + margen - w / 2)); }
    /** Un botón propio del dibujo bajo ese punto: su número, de -2 hacia abajo, o -1. */ protected int otro(float x, float y) { return -1; }
    /** El estante se movió casi un centímetro. */ protected void polvo() {} /** Un libro acaba de ser elegido. */ protected void saca(int i) {}

    // ---------- los hilos de los lomos ----------
    /** Mes por cien más día, para las pruebas; con cero vale la fecha del aparato. */ public static int dia = Integer.getInteger("nexo.dia", 0); /** Con el detalle en «Ligero» no hay adornos. */ public static volatile boolean calma; private boolean hila; private float nace;
    /** Cuánto brilla el hilo de ese libro, de 0 a 1: primero el que se lleva puesto y después los demás, de a uno hacia los lados. */ protected final float hilo(int i) { return hila ? Math.max(0, Math.min(1, (hora - nace - .6f - .3f * Math.abs(i - Math.max(0, puesto))) * 2)) : 0; }
    /** Verdadero mientras queda alguno por encender. */ protected final boolean hilando() { return hila && hora - nace < 1.2f + .3f * total; }

    // ---------- el dedo ----------
    public final void abajo(float x, float y, long ms) { if (elegido >= 0) return; boolean corria = Math.abs(va) > 2 * cm; dedo = true; jala = false; x0 = ultX = x; y0 = y; toco = ms; va = 0; corrio = 0; bajo = otro(x, y) != -1 ? otro(x, y) : corria ? -1 : libro(x, y); } // el toque que frena el estante no elige
    public final void mueve(float x, float y, long ms) { if (!dedo) return; if (Math.abs(y - y0) > .5f * cm) bajo = -1; if (!jala && Math.abs(x - x0) > .18f * cm) { jala = true; bajo = -1; ultX = x; toco = ms; return; } if (!jala) return; float d = ultX - x, k = corre < 0 || corre > tope() ? .4f : 1; corre += d * k; float dt = Math.max(1, ms - toco) / 1000f; va += (d / dt - va) * Math.min(1, dt * 28); ultX = x; toco = ms; corrio += Math.abs(d); if (corrio > .8f * cm) { corrio = 0; polvo(); } }
    /** Dice qué pasó: el número del libro elegido, el de un botón propio, o -1 si nada. */
    public final int arriba(float x, float y, long ms) { if (!dedo) return -1; dedo = false; if (jala) { if (ms - toco > 90) va = 0; jala = false; return -1; } int b = otro(x, y) != -1 ? otro(x, y) : libro(x, y); if (b != bajo) b = -1; bajo = -1; if (b >= 0) { elegido = b; sale = 0; saca(b); } return b; }
    public final void corta() { dedo = jala = false; bajo = -1; va = 0; }
    /** Qué libro hay en ese punto, o -1. Toda la casilla sirve, con su nombre. */ public final int libro(float x, float y) { if (y < cielo || y > h - pie) return -1; int f = (int) ((y - cielo) / celdaH), c = (int) Math.floor((x + corre - margen) / celdaW), i = c * filas + f; return c < 0 || f >= filas || i >= total ? -1 : i; }
    /** Primera y última tapa a la vista: las demás no se dibujan. */ public final int[] ve() { int a = Math.max(0, (int) Math.floor((corre - margen) / celdaW)), b = Math.min(cols - 1, (int) Math.floor((corre + w - margen) / celdaW)); return new int[] {a * filas, Math.min(total - 1, b * filas + filas - 1)}; }
    public final void ir(float parte) { corre = tope() * parte; } public final boolean quieto() { return !dedo && Math.abs(va) < 2 && corre >= 0 && corre <= tope() && elegido < 0; }
    /** Un cuadro del estante. Verdadero cuando el libro elegido ya salió de su casilla. */
    protected final boolean rueda(float dt) { hora += dt; if (!dedo) { corre += va * dt; va *= (float) Math.exp(-dt * 2.6f); float t = tope(), f = corre < 0 ? 0 : corre > t ? t : corre; if (f != corre) { va *= (float) Math.exp(-dt * 14); corre += (f - corre) * (1 - (float) Math.exp(-dt * 11)); } } if (elegido < 0) return false; sale += dt / SALE; return sale >= 1; }
    /** El nombre en uno o dos renglones, cortado donde quede más parejo. «ancho» lo mide con la letra de cada vista. */
    public interface Regla { float ancho(String t); } public static String[] partir(String n, float cabe, Regla r) { if (r.ancho(n) <= cabe) return new String[] {n}; String[] mejor = {n}; float d = 1e9f; for (int i = n.indexOf(' '); i > 0; i = n.indexOf(' ', i + 1)) { float m = Math.max(r.ancho(n.substring(0, i)), r.ancho(n.substring(i + 1))); if (m < d) { d = m; mejor = new String[] {n.substring(0, i), n.substring(i + 1)}; } } return mejor; }
}
