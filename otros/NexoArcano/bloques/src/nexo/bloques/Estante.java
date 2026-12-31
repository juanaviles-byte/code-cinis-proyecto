package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.*;

/** El estante de los libros en cubos: se pasa con el dedo y se toca el que se quiere, igual que en el libro. Los colores y dibujos de cada tapa salen de su renglón en «estante.txt». */
final class Estante extends Gesto {
    private static final int LARGO = 34; private static final int[][] SIN = {};
    /** Un libro: colores, material y dibujos propios. Vale todo lo que su renglón no diga. */
    private static final class Lomo {
        int alto = 3, ancho = 18, costilla = 0xffa08050, placa = 0xffd0b890, hojas = 0xfff0e4c8, cierre = 0xffa08050, canto = 0xff6a4a2c, veta; int[] tonos = {0xff6e5a48, 0xff7e6a56, 0xff5a4838}, cinta = {0xffc8a060, 0xff8a6a40}; String material = "cuero", icono = "i_marca"; boolean roto; int[][] adorno = SIN, cima = SIN; final int semilla;
        Lomo(int semilla) { this.semilla = semilla; }
        void leer(String[] p) {
            Map<String, String> m = new HashMap<>(); for (int i = 1; i < p.length; i++) { int k = p[i].indexOf('='); m.put(p[i].substring(0, k), p[i].substring(k + 1)); }
            for (Map.Entry<String, String> e : m.entrySet()) { String v = e.getValue(); switch (e.getKey()) { case "alto": alto = Math.max(0, Math.min(8, Integer.parseInt(v))); break; case "ancho": ancho = Math.max(17, Math.min(19, Integer.parseInt(v))); break; case "material": material = v; break; case "tonos": tonos = colores(v, 3); break; case "cinta": cinta = colores(v, 2); break; case "costilla": costilla = Pintor.hex(v); break; case "placa": placa = Pintor.hex(v); break; case "hojas": hojas = Pintor.hex(v); break; case "cierre": cierre = Pintor.hex(v); break; case "canto": canto = Pintor.hex(v); break; case "veta": veta = Pintor.hex(v); break; case "roto": roto = v.equals("1"); break; case "icono": icono = v; break; case "adorno": adorno = dibujo(v, m); break; case "cima": cima = dibujo(v, m); break; default: } }
        }
        /** Al menos «n» colores: si faltan, se repite el último. */ private static int[] colores(String v, int n) { String[] q = v.split(","); int[] r = new int[Math.max(n, q.length)]; for (int i = 0; i < r.length; i++) r[i] = Pintor.hex(q[Math.min(i, q.length - 1)]); return r; }
        private static int[][] dibujo(String v, Map<String, String> m) { String[] f = v.split("/"); int[][] r = new int[f.length][]; for (int j = 0; j < f.length; j++) { r[j] = new int[f[j].length()]; for (int i = 0; i < r[j].length; i++) { String c = m.get(f[j].substring(i, i + 1)); if (c != null) r[j][i] = Pintor.hex(c); } } return r; }

        /** El color de la tapa en un punto, sin luz ni adornos. «an» y «al» son la medida de la cara. */
        int tela(int x, int y, int an, int al) {
            float g = (int) (Pintor.az(x, y, semilla) * 3) * .05f + .95f; int c, a = tonos[0], b = tonos[1], d = tonos[2];
            switch (material) {
                case "tela": c = (x + y) % 2 == 0 ? a : Pintor.mezcla(a, d, .35f); if ((y + x / 2) % 9 == 0) c = b; break;
                case "metal": { int q = Math.floorMod(y, 12), p = Math.floorMod(x, 12), r = tonos[Math.min(3, tonos.length - 1)]; c = q == 11 ? Lienzo.tono(d, .8f) : q == 0 ? b : Pintor.az(0, y, semilla) > .6f ? b : Pintor.az(x / 5, y / 5, semilla) > .8f ? d : a; if (q == 2 && p == 2) c = r; if (q == 3 && p == 3) c = Lienzo.tono(d, .7f); g = 1; break; }
                case "losas": { int f = Math.floorDiv(y, 6), p = Math.floorMod(x + f % 2 * 5, 10), q = Math.floorMod(y, 6); float v = Pintor.az(Math.floorDiv(x + f % 2 * 5, 10), f, semilla); c = p == 9 || q == 5 ? tonos[Math.min(3, tonos.length - 1)] : v < .34f ? a : v < .67f ? b : d; if (q == 0 && p != 9) c = Lienzo.tono(c, 1.1f); break; }
                case "parches": { int f = Math.floorDiv(y, 7), p = Math.floorDiv(x + f % 2 * 4, 8); float v = Pintor.az(p, f, semilla + 2); boolean orilla = Math.floorMod(y, 7) == 6 || Math.floorMod(x + f % 2 * 4, 8) == 7; c = v < .42f ? a : v < .74f ? b : d; if (orilla) c = Lienzo.tono(a, .72f); break; }
                case "franjas": { float f = (float) y * tonos.length / al; int k = Math.min(tonos.length - 1, (int) f); c = tonos[k]; float v = Pintor.az(x / 4, y / 3, semilla); c = f - k < 1.01f * tonos.length / al ? Lienzo.tono(c, 1.25f) : (k + 1) - f <= 1.01f * tonos.length / al ? Lienzo.tono(c, .55f) : v > .72f ? Lienzo.tono(c, 1.12f) : v < .22f ? Lienzo.tono(c, .84f) : c; break; }
                case "mitades": { int m = an / 2; c = x == m ? d : x < m ? a : b; if (Pintor.az(x / 3, y / 4, semilla) > .84f) c = Lienzo.tono(c, x < m ? .92f : 1.3f); break; }
                case "cielo": { c = Pintor.mezcla(a, b, (int) (6f * y / al) / 5f > 1 ? 1 : (int) (6f * y / al) / 5f); g = 1; float v = Pintor.az(x, y, semilla + 5); if (v > .965f && y < al * 3 / 4) c = v > .985f ? d : Pintor.mezcla(c, d, .55f); break; }
                default: { float v = Pintor.ru(x, y, 4, 4, semilla) * .7f + Pintor.az(x, y, semilla) * .3f; c = v > .6f ? b : v < .36f ? d : a; }
            }
            c = Lienzo.tono(c, g); if (veta != 0) { float w = an * .5f + (an * .36f) * (Pintor.ru(1, y / 3, 2, 2, semilla + 9) * 2 - 1) + (y / 3 % 2 == 0 ? 1 : -1); int q = Math.round(w) - x; if (q == 0) c = veta; else if (Math.abs(q) == 1 && y % 3 == 0) c = Pintor.mezcla(c, veta, .55f); } return c;
        }
        /** Un lomo es redondo: claro a un tercio, oscuro en las orillas. */ private static float curva(int x, int an) { float u = (x + .5f) / an, d = (u - .34f) / .3f; return Math.max(.5f, Math.round((.8f + .34f * (float) Math.exp(-d * d) - (u > .86f ? .16f : 0) - (x == 0 ? .14f : 0)) * 20) / 20f); }
        /** Dónde empieza cada una de las cuatro costillas; miden dos de alto. */ private static int[] costillas(int al) { int s = al > 45 ? 1 : 0; return new int[] {1 + 2 * s, 20 + 2 * s, al - 7 - 2 * s, al - 3 - s}; }
        /** El lomo entero en un recuadro. */
        void pintar(Lienzo l, int x, int y, int an, int al) {
            int[] r = costillas(al); for (int j = 0; j < al; j++) for (int i = 0; i < an; i++) { if (falta(i, j, an, al)) continue; float s = curva(i, an) * (j == 0 ? 1.2f : j == al - 1 ? .6f : 1); boolean tras = false; for (int q : r) tras |= j == q + 2; boolean en = j > r[0] + 1 && j < r[1]; int c = en ? j == r[0] + 2 || j == r[1] - 1 ? Lienzo.tono(placa, .6f) : placa : tela(i, j, an, al); l.punto(x + i, y + j, Lienzo.tono(c, s * (tras && !en ? .66f : 1))); }
            for (int q : r) for (int i = 0; i < an; i++) { if (falta(i, q, an, al)) continue; float s = curva(i, an); l.punto(x + i, y + q, Lienzo.tono(costilla, s * 1.25f)); l.punto(x + i, y + q + 1, Lienzo.tono(costilla, s * .74f)); }
            if (l.pintor.hay(icono)) l.sprite(x + (an - 16) / 2, y + (r[0] + 2 + r[1] - 16) / 2, icono, 0); estampa(l, x + an / 2, y + (r[1] + 2 + r[2]) / 2, adorno);
        }
        /** Sus dos tonos vivos, para las migas que suelta al salir. */ static int[] chispa(Lomo q) { return new int[] {q.cinta[0] | 0xff000000, 0xffffd890, q.tonos[1] | 0xff000000}; }
        /** Los bordes que se deshacen, abajo a la derecha. */ private boolean falta(int i, int j, int an, int al) { return roto && j > al / 3 && Pintor.az(i / 2, j / 2, 71) < (i - an + 5) * .16f * j / al; }
        /** Un dibujo del renglón, centrado, con su sombra. */
        static void estampa(Lienzo l, int cx, int cy, int[][] d) { if (d.length == 0) return; int x = cx - d[0].length / 2, y = cy - d.length / 2; for (int k = 0; k < 2; k++) for (int j = 0; j < d.length; j++) for (int i = 0; i < d[j].length; i++) if (d[j][i] != 0) l.punto(x + i + 1 - k, y + j + 1 - k, k == 0 ? 0x70000000 : d[j][i]); }
        /** Una tapa, vista de frente; la de atrás va sin ícono y con la bisagra al otro lado. */
        void tapa(Lienzo l, int an, int al, boolean frente) {
            for (int j = 0; j < al; j++) for (int i = 0; i < an; i++) { int k = frente ? i : an - 1 - i, o = Math.min(Math.min(k, an - 1 - k), Math.min(j, al - 1 - j)); int c = tela(i + 3, j, an, al); float s = k == 4 ? .6f : k == 5 ? 1.12f : o == 0 ? .7f : 1; if (o == 2 && k > 5) c = costilla; l.punto(i, j, Lienzo.tono(c, s)); }
            int cx = frente ? an / 2 + 2 : an / 2 - 2, e = al > 45 ? 5 : 4; if (frente) { l.caja(cx - 10, e, 20, 20, Lienzo.tono(costilla, .55f)); l.caja(cx - 9, e, 18, 1, Lienzo.tono(costilla, 1.2f)); l.caja(cx - 9, e + 1, 18, 18, placa); }
        }
    }

    /** Cómo se pasa y se elige es lo mismo que en el libro: vive en «Repisa». Aquí se dibuja en cubos. */
    private final class Fila extends Repisa {
        private int tapaAl; private final List<String[]> nombres = new ArrayList<>(); private int de = -1;
        void medir(int an, int al) { if (de == an * 1000 + al) return; de = an * 1000 + al; int filas = u.parado ? 3 : 2, alto = (al - 4) / filas; tapaAl = Math.min(50, alto - 27); casillas(lomos.length, an, al, CM, 0, al - filas * alto, filas, 74, alto); nombres.clear(); for (String[] c : u.clases) nombres.add(partir(c[1], celdaW - 5, t -> u.letra.ancho(t, false))); calma = u.ajuste("detalle", 1) == 0; int yo = 0; while (yo < u.clases.length - 1 && !mio(yo)) yo++; abrir(yo); }
        @Override protected void polvo() { int[] v = ve(); if (v[1] < v[0]) return; int i = v[0] + (int) (Pintor.az(++sopla, 3, 19) * (v[1] - v[0] + 1)), a = Math.round(cx(i)) - 12; if (a > 4 && a + 24 < w - 4) u.polvo(x + a, y + Math.round(techo(i)) + tapaAl + 2, 24, 2, u.clase.pintor.cuadro("estante_madera", 0), 6, .5f); }
        @Override protected void saca(int i) { u.polvo(x + Math.round(cx(i)) - 17, y + Math.round(techo(i)) + 3, 34, tapaAl, Lomo.chispa(lomos[i]), 60, .5f); }
        boolean rueda1(float dt) { return rueda(dt); } int va() { return elegido; } float salida() { return sale; } float corrida() { return corre; }
        float[] donde(int i) { float a = cx(i); return a < 0 || a > w ? null : new float[] {a, techo(i) + 3 + tapaAl / 2f}; }
        void pintar(Lienzo l, int x, int y) {
            int an = Math.round(w), al = Math.round(h), c = Math.round(celdaH); int[] v = ve(); l.desde = x; l.hasta = x + an; l.teja(x, y, an, al, "estante_fondo", .8f, 0);
            for (int f = 0; f < filas; f++) { int b = y + f * c + 3 + tapaAl; for (int k = 0; k < 6; k++) l.caja(x, y + f * c + k, an, 1, (0xa0 - k * 0x18) << 24); tabla(l, x, b, an, 3); l.caja(x, b + 3, an, c - tapaAl - 6, 0xff1a0f08); }
            for (int i = v[0]; i <= v[1]; i++) {
                int m = Math.round(cx(i)), b = y + Math.round(techo(i)) + 3 + tapaAl, a = x + m - LARGO / 2, s = i == bajo ? 2 : 0; l.caja(x + m + Math.round(celdaW / 2) - 1, b - tapaAl - 3, 2, tapaAl + 3, 0xff6a4428); l.caja(x + m + Math.round(celdaW / 2) - 1, b - tapaAl - 3, 1, tapaAl + 3, 0xff9a6c40);
                if (i != elegido) { Lienzo t = tapa(i, tapaAl); l.caja(a + LARGO, b - tapaAl + 2, 2, tapaAl - 2, 0x70000000); for (int j = 0; j < tapaAl; j++) for (int k = 0; k < LARGO; k++) l.punto(a + k, b - tapaAl + j - s, t.px[j * LARGO + k]); float hi = hilo(i); if (hi > 0) for (int k = 4; k < tapaAl - 4; k += 6) { l.caja(a - 1, b - tapaAl + k - s, 4, 3, (int) (110 * hi) << 24 | lomos[i].cinta[0] & 0xffffff); l.caja(a - 1, b - tapaAl + k + 1 - s, 3, 1, (int) (255 * hi) << 24 | Lienzo.tono(lomos[i].cinta[0], 1.7f) & 0xffffff); } if (mio(i)) { l.borde(a - 1, b - tapaAl - 1 - s, LARGO + 2, tapaAl + 2, -1, -1); l.borde(a - 2, b - tapaAl - 2 - s, LARGO + 4, tapaAl + 4, 0xff000000, 0xff000000); } }
                String[] t = nombres.get(i); int q = b + 3 + (c - tapaAl - 6 - 10 * t.length) / 2 + 2; for (String z : t) { l.centrado(x + m, q, z, mio(i) ? 0xffffd890 : 0xfffff0d0, true); q += 10; }
            }
            if (tope() > 0) { int largo = an * 2 / 5, p = Math.max(12, Math.round(largo * w / (tope() + w))), en = x + (an - largo) / 2; l.caja(en, y + al - 3, largo, 2, 0xff120a05); l.caja(en + Math.round((largo - p) * Mate.topar(corre / tope(), 0, 1)), y + al - 3, p, 2, 0xfff5a866); }
            l.desde = 0; l.hasta = Integer.MAX_VALUE; l.borde(x - 1, y - 1, an + 2, al + 2, 0xff26140a, 0xffb0804e);
        }
        /** Verdadero mientras algo se mueve. */ boolean anda() { return elegido >= 0 || bajo >= 0 || !quieto() || hilando(); }
    }
    private static final int CM = 16; private final Lomo[] lomos; private final Lienzo[] tapas; private final Fila fila = new Fila(); private Cosa libro; private int sopla; private boolean anduvo, dicho;
    Estante(Interfaz u) {
        super(u); lomos = new Lomo[u.clases.length]; tapas = new Lienzo[lomos.length]; Map<String, String[]> r = new HashMap<>(); try { for (String l : u.rec.texto("estante.txt").split("\r?\n")) if (!l.isEmpty() && !l.startsWith("#")) { String[] p = l.trim().split("\\s+"); r.put(p[0], p); } } catch (IOException e) { r.clear(); }
        for (int i = 0; i < lomos.length; i++) { lomos[i] = new Lomo(31 + i * 7); String[] p = r.get(u.clases[i][0]); if (p != null) try { lomos[i].leer(p); } catch (RuntimeException e) { lomos[i] = new Lomo(31 + i * 7); } }
    }
    String titulo() { return "Elige tu libro"; } void entrar() {} void fondo(Lienzo l, int x, int y) {}
    private boolean mio(int i) { return u.clases[i][0].equals(u.clase.id); } private long ms() { return Math.round(u.hora * 1000.0); }
    // el dedo: igual que en el estante del libro
    boolean abajo(float x, float y) { ax = x; ay = y; fila.abajo(x, y, ms()); u.cambio(); return true; } void mueve(float x, float y) { ax = x; ay = y; fila.mueve(x, y, ms()); u.cambio(); } void arriba() { fila.arriba(ax, ay, ms()); u.cambio(); } void corta() { fila.corta(); u.cambio(); } void dos(float abre, float gira) { corta(); }
    private float ax, ay;
    void actualizar(float dt) { boolean fin = fila.rueda1(dt), anda = fila.anda(); if (anda || anduvo) u.cambio(); anduvo = anda; if (!fin || dicho) return; dicho = true; String id = u.clases[fila.va()][0]; if (id.equals(u.clase.id)) { u.regresar(); return; } u.app.enlace("clase", id); u.cambiar(id); }
    String huella() { return fila.va() + " " + Math.round(fila.corrida()); }
    /** El centro de un libro, si está a la vista: para los guiones de prueba. */ float[] guia(int i) { return fila.donde(i); } void ir(float parte) { fila.ir(parte); u.cambio(); }

    // ---- el mueble ----
    void panel(Lienzo l, int x, int y, int an, int al) { fila.medir(an, al); fila.pintar(l, x, y); }
    /** Una tabla de canto: luz arriba, sombra abajo. */ private static void tabla(Lienzo l, int x, int y, int an, int al) { l.teja(x, y, an, al, "estante_madera", 1.05f, 0); l.caja(x, y, an, 1, 0xffc08a56); l.caja(x, y + al - 2, an, 1, 0x60000000); l.caja(x, y + al - 1, an, 1, 0xff1e0f07); }
    /** La tapa de un libro, pintada una sola vez: la misma cara que lleva en cubos al salir. */
    private Lienzo tapa(int i, int al) {
        Lienzo t = tapas[i]; if (t != null && t.alto == al) return t; Lomo q = lomos[i]; t = tapas[i] = new Lienzo(LARGO, al, u.letra, u.clase.pintor); q.tapa(t, LARGO, al, true); int e = al > 45 ? 5 : 4, cx = LARGO / 2 + 2; if (t.pintor.hay(q.icono)) t.sprite(cx - 8, e + 2, q.icono, 0); Lomo.estampa(t, cx, e + 20 + (al - e - 22) / 2, q.adorno);
        for (int k = 0; k < 2; k++) { int b = k == 0 ? 0 : al - 5; t.caja(LARGO - 5, b, 5, 5, q.canto); t.caja(LARGO - 5, b, 5, 1, Lienzo.tono(q.canto, 1.4f)); t.punto(LARGO - 3, b + 2, Lienzo.tono(q.canto, 1.7f)); } t.caja(LARGO - 4, al / 2 - 1, 4, 5, q.cierre); t.caja(LARGO - 4, al / 2 - 1, 4, 1, Lienzo.tono(q.cierre, 1.4f)); return t;
    }

    // ---- el libro que sale ----
    void cosas(List<Cosa> c) {
        int i = fila.va(); if (i < 0) return; if (libro == null) { libro = new Cosa(armar(lomos[i], fila.tapaAl), Cosa.INTERFAZ); libro.luz = 16; }
        // sale de su casilla de frente, crece hasta el centro y se ladea apenas para mostrar que es de cubos
        float t = Math.min(1, fila.salida()), f = t * t * (3 - 2 * t), e = 1 + 1.1f * f; float[] d = fila.donde(i); libro.matriz = Mate.cadena(u.lugarPlano(this.x + d[0] + (an / 2f - d[0]) * f, this.y + d[1] + (al / 2f - d[1]) * f, 60), Mate.girar(0, 10 * f), Mate.girar(1, 24 * f), Mate.escalar(e, e, e), Mate.mover(-LARGO / 2f, -fila.tapaAl / 2f, 0)); c.add(libro);
    }
    /** El libro en cajas, en píxeles: el mismo lomo del estante, sus dos tapas, hojas, costillas, cierre, cintas y el ícono en relieve. */
    private Forma armar(Lomo q, int al) {
        Forma f = new Forma(); Pintor p = u.clase.pintor; Pintor.Tela b = p.de("blanco"); int g = 17; float z = g / 2f; Lienzo a = new Lienzo(g, al, u.letra, p); q.pintar(a, 0, 0, g, al); cara(f, a, Forma.OESTE, 0, z, b); int hondo = Lienzo.tono(q.tonos[0] | 0xff000000, .55f);
        for (int k = 0; k < 2; k++) { boolean fr = k == 0; Lienzo t = new Lienzo(LARGO, al, u.letra, p); q.tapa(t, LARGO, al, fr); cara(f, t, fr ? Forma.SUR : Forma.NORTE, fr ? z : -z, z, b); float n = fr ? z - 2 : -z, m = fr ? z : 2 - z; f.caja(0, 0, n, LARGO, al, m, b, hondo, false, 1 | 2 | 1 << Forma.ESTE); f.caja(2, 0, n, LARGO, al, m, b, hondo, false, fr ? 1 << Forma.NORTE : 1 << Forma.SUR); }
        f.caja(0, 0, 2 - z, 2, al, z - 2, b, hondo, false, 1 | 2 | 1 << Forma.ESTE); for (int k = 0; k < 7; k++) { float w = (g - 4) / 7f, o = 2 - z + k * w; f.caja(2, 1.5f + Pintor.az(k, 1, q.semilla), o, LARGO - 1.2f - 2.4f * Pintor.az(k, 2, q.semilla), al - 1.4f - 1.6f * Pintor.az(k, 3, q.semilla), o + w, b, Lienzo.tono(q.hojas, k % 2 == 0 ? 1 : .86f), false); }
        for (int r : Lomo.costillas(al)) { f.caja(-1.2f, al - r - 2, -z - .7f, 4, al - r, z + .7f, b, q.costilla, false); f.caja(-1.5f, al - r - 1.2f, -z + 2, 0, al - r, z - 2, b, Lienzo.tono(q.costilla, 1.25f), false); }
        for (int k = 0; k < 4; k++) { boolean ar = k % 2 == 0, fr = k < 2; float y = ar ? al - 6 : -.7f, n = fr ? z - 2.2f : -z - .8f; f.caja(LARGO - 6, y, n, LARGO + .7f, y + 6.7f, n + 3, b, q.canto, false); f.caja(LARGO - 4, y + 2.4f, fr ? n + 3 : n - .5f, LARGO - 2, y + 4.4f, fr ? n + 3.5f : n, b, Lienzo.tono(q.canto, 1.45f), false); }
        float m = al * .42f; f.caja(LARGO + .2f, m - 3, -z - 1.2f, LARGO + 1.6f, m + 3, z + 1.2f, b, q.cierre, false); for (int k = 0; k < 2; k++) f.caja(LARGO - 5, m - 3, k == 0 ? z : -z - 1.2f, LARGO + .2f, m + 3, k == 0 ? z + 1.2f : -z, b, q.cierre, false); f.caja(LARGO + 1.6f, m - 1.5f, -1.5f, LARGO + 2.6f, m + 1.5f, 1.5f, b, Lienzo.tono(q.cierre, 1.4f), false);
        for (int k = 0; k < 2; k++) { float x = 12 + k * 9, y = -4.5f - 2 * k, o = k * 2 - 1.5f; f.caja(x, y, o, x + 3, 2, o + .8f, b, q.cinta[k], false); f.caja(x, y - 1, o, x + 1, y, o + .8f, b, q.cinta[k], false); f.caja(x + 2, y - 1, o, x + 3, y, o + .8f, b, q.cinta[k], false); }
        int e = al > 45 ? 5 : 4, cx = LARGO / 2 + 2; if (p.hay(q.icono)) pegar(f, Forma.relieve(p.cuadro(q.icono, 0), p.de(q.icono)), p.de(q.icono), cx - 8, al - e - 18, z - 7.4f); int alto = q.adorno.length; bulto(f, q.adorno, cx - 5, (al - e - 20 + 3 + alto) / 2f, z, .8f, b); if (q.cima.length > 0) for (int j = 0; j < q.cima.length; j++) for (int i = 0, w = q.cima[j].length; i < w; i++) if (q.cima[j][i] != 0) { float o = i - w / 2f, y = al + q.cima.length - 1 - j; f.caja(0, y, o, 3, y + 1, o + 1, b, q.cima[j][i], false); }
        // la luz va pintada: el libro se ve igual de claro en cualquier lugar y a cualquier hora
        float[] luz = {.5f, 1.12f, 1, 1, .84f, .8f}; for (int i = 0; i < f.nv; i += 4) { int o = i * 9; float ax = f.v[o + 9] - f.v[o], ay = f.v[o + 10] - f.v[o + 1], az = f.v[o + 11] - f.v[o + 2], bx = f.v[o + 18] - f.v[o], by = f.v[o + 19] - f.v[o + 1], bz = f.v[o + 20] - f.v[o + 2], nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx; int k = Math.abs(ny) > Math.abs(nx) + Math.abs(nz) ? ny > 0 ? Forma.ARRIBA : Forma.ABAJO : Math.abs(nx) > Math.abs(nz) ? nx > 0 ? Forma.ESTE : Forma.OESTE : Forma.SUR; for (int j = 0; j < 4; j++) f.color[i + j] = Lienzo.tono(f.color[i + j], luz[k]); }
        f.listo(); return f;
    }
    /** Un dibujo del renglón levantado sobre la tapa: una caja por cada tramo del mismo color. */
    private static void bulto(Forma f, int[][] d, float x, float y, float z, float grueso, Pintor.Tela b) { for (int j = 0; j < d.length; j++) for (int i = 0; i < d[j].length; ) { int c = d[j][i], k = i; while (k < d[j].length && d[j][k] == c) k++; if (c != 0) f.caja(x + i, y - j - 1, z, x + k, y - j, z + grueso, b, c, false, 63 & ~(1 << Forma.NORTE)); i = k; } }
    /** Pasa una cara pintada a la malla, juntando en un solo cuadro lo que tiene el mismo color. */
    private static void cara(Forma f, Lienzo l, int cual, float plano, float z, Pintor.Tela b) {
        boolean[] ya = new boolean[l.px.length]; for (int j = 0; j < l.alto; j++) for (int i = 0; i < l.ancho; i++) { int o = j * l.ancho + i, c = l.px[o]; if (ya[o] || c == 0) continue; int w = 1, h = 1; while (i + w < l.ancho && !ya[o + w] && l.px[o + w] == c) w++; for (boolean sigue = true; sigue && j + h < l.alto; ) { for (int k = 0; k < w && sigue; k++) { int q = o + h * l.ancho + k; sigue = !ya[q] && l.px[q] == c; } if (sigue) h++; } for (int n = 0; n < h; n++) for (int k = 0; k < w; k++) ya[o + n * l.ancho + k] = true;
            float y0 = l.alto - j - h, y1 = l.alto - j; if (cual == Forma.OESTE) f.caja(plano, y0, i - z, plano, y1, i + w - z, b, c, false, 1 << cual); else if (cual == Forma.SUR) f.caja(i, y0, plano, i + w, y1, plano, b, c, false, 1 << cual); else f.caja(l.ancho - i - w, y0, plano, l.ancho - i, y1, plano, b, c, false, 1 << cual); }
    }
    /** Suma otra malla, corrida. */ private static void pegar(Forma f, Forma o, Pintor.Tela t, float x, float y, float z) { int a = f.nv; for (int i = 0; i < o.nv; i++) f.punto(o.v[i * 9] + x, o.v[i * 9 + 1] + y, o.v[i * 9 + 2] + z, t, -1, -1, o.v[i * 9 + 7] * 16, o.v[i * 9 + 8] * 16, o.color[i]); for (int i = 0; i < o.nt * 3; i += 6) f.cuadro(a + o.tri[i], a + o.tri[i + 1], a + o.tri[i + 2], a + o.tri[i + 5]); }
}
