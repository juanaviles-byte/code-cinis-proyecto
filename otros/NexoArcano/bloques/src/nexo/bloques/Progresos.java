package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Árbol: la pantalla de progresos. Solo se dibuja lo que el personaje ya sabe: nada insinúa cuánto falta ni dónde. */
final class Progresos extends Gesto {
    private static final int AN = 208, AL = 140;
    /** Uno despierto: dibujo, nombre, qué enseñó, lugar, de cuál sale y su marco: 0 tarea, 1 meta, 2 reto. */
    private static final class Nodo { String dibujo, nombre, que; int x, y, de, marco; Nodo(String d, String n, String q, int x, int y, int de, int m) { dibujo = d; nombre = n; que = q; this.x = x; this.y = y; this.de = de; marco = m; } }
    private final Nodo[] nodos; /** Lo que ocupa lo sabido: el tablero nunca es más grande que eso. */ private final int pan, pal; private final byte lumbre, pavesa; private int elegido = -1; private float mx, my, x0, y0, ax, ay, pasos, reloj; private boolean dedo, corrio; private final Random r = new Random(9); private final int[] fondo;
    Progresos(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/lugares.txt")); ventana(AN, AL, t); conHoja(); lumbre = t.de("lumbre"); pavesa = t.de("pavesa"); String[] g = u.clase.gesto.equals("trazo") ? null : Interfaz.dinamica(u.clase.gesto);
        nodos = new Nodo[] {new Nodo("guia", "Despierta", "Abriste el libro por primera vez.", 24, 82, -1, 0), new Nodo("i_trazo", "Primer trazo", "Quemaste un signo con el dedo.", 76, 48, 0, 0), new Nodo(g == null ? "i_marca" : "i_" + g[0], g == null ? "Mi marca" : g[1], g == null ? "Tu emblema, en la tapa." : "El gesto de " + u.clase.nombre + ".", 76, 112, 0, 1), new Nodo("chispa", "Chispa", "El conjuro que prende.", 130, 24, 1, 0), new Nodo("candil", "Candil", "La luz que te acompaña.", 130, 72, 1, 0), new Nodo("i_altar", "Primer ritual", "Un altar completo en tu mundo.", 182, 72, 4, 2)};
        int mx1 = 0, my1 = 0; for (Nodo n : nodos) { mx1 = Math.max(mx1, n.x + 22); my1 = Math.max(my1, n.y + 22); } pan = Math.max(AN, mx1); pal = Math.max(AL, my1);
        fondo = u.clase.pintor.cuadro(u.clase.bloques.containsKey("piso") ? u.clase.bloques.get("piso").telas.get("a") : "c_oscura", 0);
    }
    String titulo() { return "Lo que despierta"; } void entrar() {} String huella() { return elegido + ""; }
    boolean abajo(float x, float y) { dedo = true; corrio = false; x0 = x; y0 = y; ax = mx; ay = my; return true; }
    void mueve(float x, float y) { if (!dedo) return; if (Math.hypot(x - x0, y - y0) > 5) corrio = true; if (corrio) { mx = Mate.topar(ax - x + x0, 0, pan - AN); my = Mate.topar(ay - y + y0, 0, pal - AL); hojaNueva = true; } }
    void arriba() { dedo = false; if (corrio) return; int e = -1; for (int i = 0; i < nodos.length; i++) if (Math.abs(x0 + mx - nodos[i].x) < 15 && Math.abs(y0 + my - nodos[i].y) < 15) e = i; elegido = e; hojaNueva = true; u.cambio(); if (e >= 0) for (int k = 0; k < 40; k++) materia.echar(Math.round(nodos[e].x - mx) - 13 + r.nextInt(26), Math.round(nodos[e].y - my) + 13 + r.nextInt(3), pavesa); }
    void actualizar(float dt) { pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; reloj++; if (reloj % 5 == 0) { Nodo n = nodos[(int) (reloj / 5) % nodos.length]; int a = Math.round(n.x - mx) - 12 + r.nextInt(24), b = Math.round(n.y - my) - 14; materia.echar(a, b, lumbre); } materia.paso(); } }
    void fondo(Lienzo l, int x, int y) {}
    @Override void dibujar() {
        Lienzo h = hoja; int a = Math.round(mx), b = Math.round(my); for (int j = 0; j < AL; j++) for (int i = 0; i < AN; i++) h.punto(i, j, Lienzo.tono(fondo[(j + b & 15) * 16 + (i + a & 15)] | 0xff000000, .42f));
        for (int k = 0; k < 2; k++) for (Nodo n : nodos) if (n.de >= 0) { Nodo d = nodos[n.de]; int m = (d.x + n.x) / 2; tramo(h, d.x - a, d.y - b, m - a, d.y - b, k, 1); tramo(h, m - a, d.y - b, m - a, n.y - b, k, 1); tramo(h, m - a, n.y - b, n.x - a, n.y - b, k, 1); }
        for (int i = 0; i < nodos.length; i++) { Nodo n = nodos[i]; marco(h, n.x - a - 13, n.y - b - 13, n.marco, i == elegido); h.sprite(n.x - a - 8, n.y - b - 8, n.dibujo, 0); }
        for (int k = 0; k < 6; k++) { int c = (90 - k * 15) << 24; h.caja(0, k, AN, 1, c); h.caja(0, AL - 1 - k, AN, 1, c); h.caja(k, 0, 1, AL, c); h.caja(AN - 1 - k, 0, 1, AL, c); }
    }
    private static void tramo(Lienzo h, int x0, int y0, int x1, int y1, int k, int g) { int o = k == 0 ? 2 : 0; h.caja(Math.min(x0, x1) - o, Math.min(y0, y1) - o, Math.abs(x1 - x0) + 1 + 2 * o, Math.abs(y1 - y0) + 1 + 2 * o, k == 0 ? 0xff000000 : 0xffffffff); }
    /** Los tres marcos del juego en dorado, porque aquí solo aparece lo logrado: recto, redondeado y con puntas. */
    private static void marco(Lienzo h, int x, int y, int cual, boolean si) {
        int base = si ? 0xffe8b84a : 0xffb8892e; for (int j = 0; j < 26; j++) for (int i = 0; i < 26; i++) { int p = Math.min(i, 25 - i), q = Math.min(j, 25 - j), m = Math.min(p, q); boolean fuera = cual == 1 ? p + q < 4 : cual == 2 ? p == 0 && q != 0 && q % 6 > 2 || q == 0 && p != 0 && p % 6 > 2 : p + q == 0; if (fuera) continue; boolean canto = m == 0 || cual == 1 && p + q == 4 || cual == 2 && m == 1 && (p == 1 ? q % 6 > 2 : p % 6 > 2); h.punto(x + i, y + j, canto ? 0xff1a1206 : m < 3 ? i + j < 26 ? Lienzo.tono(base, 1.35f) : Lienzo.tono(base, .7f) : base); }
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        if (elegido < 0) { int j = u.parrafo(l, x + 1, y + 1, an - 4, "Cada brasa encendida es algo que ya sabes hacer.", Interfaz.TINTA); u.parrafo(l, x + 1, j + 6, an - 4, "Toca una para recordarla.", Interfaz.TINTA); return; }
        Nodo n = nodos[elegido]; List<String> r = l.letra.partir(n.que, an - 16, false); int h = 24 + r.size() * 10 + 4; l.etiqueta(x, y, an, h); l.texto(x + 7, y + 8, n.nombre, 0xffffd860); int j = y + 21; for (String s : r) { l.texto(x + 7, j, s, 0xffd8d0e8); j += 10; } u.parrafo(l, x + 1, y + h + 6, an - 4, "Es un ejemplo: aquí irá lo que de verdad lograste.", Interfaz.TINTA);
    }
}
