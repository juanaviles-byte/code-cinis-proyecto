package nexo.bloques;

import java.util.*;
import nexo.materia.*;

/**
 * La capa de granos de toda la interfaz. Hace dos cosas con la única simulación, «nexo.materia»:
 * el barrido, donde un borde irregular de granos encendidos consume la pantalla vieja y deja la nueva,
 * y el polvo que cae de lo que se toca y se apila sobre los botones. Quieta no gasta nada.
 */
final class Barrido {
    private static final int R = 10, TROZOS = 4; static final float DURA = .55f;
    final int ancho, alto; final Materia materia; private final Materiales tabla; private final int[] granos; final int[] px; int version;
    private final byte vivo, resto; private final byte[] trozo = new byte[TROZOS]; private int cual; private final float[] vida = new float[TROZOS]; private final Random r = new Random(7);
    private int[] viejo, nuevo; private int[] tapa; private float t = 9; /** 1 si avanza hacia la derecha, -1 si vuelve. */ int lado = 1; private float pasos, edad; /** Segundos desde que terminó de barrer: después no queda ningún grano posado. */ private float caen = 9; private boolean viva;

    Barrido(int ancho, int alto, Materiales tabla, int[] tapa) {
        this.ancho = ancho; this.alto = alto; this.tabla = tabla; this.tapa = tapa; materia = new Materia(ancho, alto, tabla); granos = new int[ancho * alto]; px = new int[ancho * alto]; vivo = tabla.de("barrido_vivo"); resto = tabla.de("barrido_resto"); for (int i = 0; i < TROZOS; i++) trozo[i] = tabla.de("trozo" + i);
    }
    /** El borde no es recto. La misma cuenta está en los sombreadores, para que los objetos se corten por el mismo lugar. */
    private static float diente(int j) { return (float) (4.5 * Math.sin(j * .31 + 1) + 3 * Math.sin(j * .83 + 2) + 1.5 * Math.sin(j * 2.1)); }
    boolean barriendo() { return t < 1; } /** Hay granos o barrido que mostrar. */ boolean visible() { return viva; }
    float corte() { float a = Mate(t) * (ancho + 2 * R) - R; return lado > 0 ? a : ancho - a; }
    private static float Mate(float v) { return Math.max(0, Math.min(1, v)); }

    /** Barre de una imagen a otra. Una imagen nula es la tapa oscura que cubre todo mientras se carga otra clase. */
    void barrer(int[] viejo, int[] nuevo, int lado) { this.viejo = viejo; this.nuevo = nuevo; this.lado = lado; t = 0; edad = 0; viva = true; materia.vaciar(); }
    void terminar() { t = 9; viejo = nuevo = null; viva = false; materia.vaciar(); }
    void hacia(int[] nuevo) { if (barriendo() && this.nuevo != null) this.nuevo = nuevo; }

    /** Lo que se ve y no debe taparse es pared: el polvo se apila encima. */
    void paredes(List<int[]> cajas) { materia.cambiar(Materiales.PARED, Materiales.VACIO, 0, 0, ancho - 1, alto - 1); for (int[] c : cajas) materia.llenar(Math.max(0, c[0]), Math.max(0, c[1]), Math.min(ancho, c[0] + c[2]) - 1, Math.min(alto, c[1] + c[3]) - 1, Materiales.PARED); }
    /** Polvo de lo que se tocó, con sus mismos colores. */
    void soltar(int x, int y, int an, int al, int[] tela, int cuantos, float dura) {
        cual = (cual + 1) % TROZOS; int[] c = new int[8]; for (int i = 0; i < 8; i++) { int k = 0; do c[i] = tela[r.nextInt(tela.length)] | 0; while (c[i] >>> 24 < 128 && ++k < 40); c[i] = Lienzo.tono(c[i] | 0xff000000, 1f + .7f * r.nextFloat()); } tabla.pintura(trozo[cual], c); materia.cambiar(trozo[cual], Materiales.VACIO, 0, 0, ancho - 1, alto - 1); vida[cual] = dura;
        for (int k = 0; k < cuantos; k++) materia.echar(x + r.nextInt(Math.max(1, an)), y + r.nextInt(Math.max(1, al)), trozo[cual]); viva = true; edad = 0;
    }

    void actualizar(float dt) {
        if (!viva) return; edad += dt; for (int i = 0; i < TROZOS; i++) if (vida[i] > 0) { vida[i] -= dt; if (vida[i] <= 0) materia.cambiar(trozo[i], Materiales.VACIO, 0, 0, ancho - 1, alto - 1); else if (vida[i] < .25f) materia.cambiar(trozo[i], Materiales.VACIO, .16f, 0, 0, ancho - 1, alto - 1); } boolean barre = barriendo(); if (barre) { t += dt / DURA; caen = 0; } else if (caen < 2) { caen += dt; if (caen > .3f) for (byte m : new byte[] {vivo, resto}) materia.cambiar(m, Materiales.VACIO, caen > .8f ? 1 : .12f, 0, 0, ancho - 1, alto - 1); } pasos = Math.min(3, pasos + dt * 60);
        while (pasos >= 1) { pasos--; if (barre) { float c = corte(); for (int j = 0; j < alto; j++) { int a = r.nextInt(100); if (a < 34) materia.echar(Math.round(c + diente(j)) - lado * (1 + r.nextInt(4)), j, a < 24 ? vivo : resto); } } materia.paso(); }
        if (!barre && (materia.despiertas() == 0 || edad > 6)) terminar();
    }
    /** Granos que siguen a la vista. */ int sueltos() { int n = 0; for (int y = 0; y < alto; y++) for (int x = 0; x < ancho; x++) if (materia.que(x, y) > Materiales.PARED) n++; return viva ? n : 0; }
    void componer(Lienzo l) {
        if (!viva) return; materia.pintar(granos); boolean barre = barriendo(); float c = corte();
        for (int j = 0, i = 0; j < alto; j++) { float b = c + diente(j); for (int x = 0; x < ancho; x++, i++) {
            int v; if (!barre) v = nuevo == null ? l.px[i] : nuevo[i]; else { float d = (b - x) * lado; int[] de = d > 0 ? nuevo : viejo; v = de == null ? tapa[(j & 15) * 16 + (x & 15)] : de[i]; if (d > 0 && d < 5) v = tabla.color(vivo, Math.min(3, (int) (d * .8f))); else if (d <= 0 && d > -4) v = 0xe0100a08; }
            int g = granos[i]; px[i] = g == 0 ? v : g | 0xff000000; } }
        version = Lienzo.otraSerie();
    }
}
