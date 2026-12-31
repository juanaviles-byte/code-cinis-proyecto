package nexo.motor;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;

/**
 * Lo que comparten los artefactos nuevos en su versión base, la del libro: los siete estados de la ficha y la materia viva hecha de granitos con volumen.
 * El dedo los lleva de «quieto» a «listo»; un momento después se hace el pedido, y el juego decide si termina en «aceptado» o en uno de los tres «no».
 */
public abstract class ArtefactoBase extends Obra {
    static final byte PARED = Materiales.PARED, NADA = Materiales.VACIO; final Materiales t; final Materia materia; final int an, al; /** Tamaño de un grano, y dónde cae la esquina de abajo de la cuadrícula. */ final float C, X0, Y0, Z;
    final class Parte { final Malla m = new Malla(); final Escena.Pieza p; float[] local; boolean ver = true; Parte(String n) { p = e.obra(n, m); p.visible = false; } void en(float[]... q) { local = Mate.cadena(q); } }
    private final List<Parte> partes = new ArrayList<>(); private final Parte granos; final Random r = new Random(23); String estado = "quieto"; private String dibujado = ""; float reloj, vivo, pasos, sacude; private final Accion accion; private final float[] grano = new float[5]; float ancho, alto, fondo; int luzColor;

    ArtefactoBase(Escena e, Recursos rec, String clase, String n, Maqueta mesa, int an, int al, float c, float x0, float y0, float z) throws IOException {
        super(e, n, mesa); accion = Accion.de(clase); inclina = 58; rueda = false; tiempo = 1.4f; this.an = an; this.al = al; C = c; X0 = x0; Y0 = y0; Z = z; ancho = mesa.ancho; fondo = mesa.fondo; alto = mesa.alto; t = new Materiales(rec.texto("comun/materia/comun.txt"), rec.texto("comun/materia/" + clase + ".txt")); materia = new Materia(an, al, t); granos = parte(n + " granos");
    }
    Parte parte(String n) { Parte q = new Parte(n); partes.add(q); return q; }
    byte de(String n) { return t.de(n); } boolean es(String n) { return estado.equals(n); } boolean no() { return es("materiales") || es("lugar") || es("mala"); }
    float X(float c) { return X0 + c * C; } float Y(float f) { return Y0 + (al - f) * C; }
    int en(int a, int b) { return a + r.nextInt(Math.max(1, b - a + 1)); }
    void echar(byte m, int x0, int y0, int x1, int y1, int n) { for (int k = 0; k < n; k++) materia.echar(en(x0, x1), en(y0, y1), m); }
    void todo(byte a, byte b) { materia.cambiar(a, b, 0, 0, an - 1, al - 1); } void todo(byte a, byte b, float q) { materia.cambiar(a, b, q, 0, 0, an - 1, al - 1); }

    /** quieto · tomado · listo · aceptado · materiales · lugar · mala */
    public final void poner(String n) { estado = n; reloj = 0; llega(n); } /** Lo que cambia de golpe al entrar en un estado. */ abstract void llega(String n); /** Un cuadro de movimiento. */ abstract void vive(float dt);
    /** Cuánta luz propia tiene cada material. */ abstract float luz(byte q); /** Verdadero si se ve como una lámina pegada al frente, y no redondo. */ boolean plano(byte q) { return false; } float grueso() { return 9; } float frente() { return Z; }
    // ---------- el dedo ----------
    /** Lo que se le pide al juego, y con qué datos. */ abstract String clave(); abstract byte[] datos(); /** Nombre del botón que deshace, y del que empieza de nuevo. */ abstract String[] letreros();
    /** El dedo sobre la obra, en los tres momentos. «pared» y «celda» dicen qué toca. */ void toma(float x, float y, float asp) {} void sigue(float x, float y, float asp) {} void suelta() {}
    boolean espera, tocado; private String ofrecido = "-"; /** Cuánto queda para arrepentirse. */ static final float GRACIA = 1.4f;
    /** Dónde toca el dedo un plano de pie de la maqueta, en bloques: x, y. */
    float[] pared(float x, float y, float asp, float z) { float[] inv = Mate.inversa(mat), q = e.rayo(x, y, asp), a = Mate.aplicar(inv, q[0], q[1], q[2], 1), b = Mate.aplicar(inv, q[3], q[4], q[5], 1); float k = (z - a[2]) / (b[2] - a[2]); return new float[] {a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k}; }
    private float[] celdaDe(int cx, int cy, float x, float y) { byte q = materia.que(cx, cy); return q <= PARED ? null : new float[] {x, y, frente() + .4f, t.color(q, (int) (Mate.azar(cx, cy, 73) * 60)) & 0xffffff, luz(q)}; }
    @Override float[] grano(float x, float y, float asp) { float[] w = pared(x, y, asp, frente()); return celdaDe((int) Math.floor(columna(w[0])), (int) Math.floor(fila(w[1])), w[0], w[1]); } @Override float[] grano() { for (int k = 0; k < 40; k++) { int cx = r2.nextInt(an), cy = r2.nextInt(al); float[] g = celdaDe(cx, cy, X(cx), Y(cy)); if (g != null) return g; } return null; } /** Aparte, para que los adornos no cambien el azar del juego. */ private final Random r2 = new Random(9);
    float columna(float x) { return (x - X0) / C; } float fila(float y) { return al - (y - Y0) / C; }
    /** Qué tan cerca está el dedo de un punto de la maqueta: 0 encima, 1 al borde de su zona, que nunca mide menos de un centímetro. */
    float lejos(float x, float y, float asp, float bx, float by, float bz, float radio) { float[] w = punto(bx, by, bz), s = e.enPantalla(w[0], w[1], w[2], asp), b = e.enPantalla(w[0] + radio * escala, w[1], w[2], asp); float q = Math.max(Math.abs(b[0] - s[0]) * asp, .036f); return (float) Math.hypot((s[0] - x) * asp, s[1] - y) / q; }
    /** De varias cosas en fila, la más cercana al dedo, o -1. */
    int cual(float x, float y, float asp, float x0, float paso, int n, float by, float bz, float radio) { int m = -1; float d = 1; for (int i = 0; i < n; i++) { float q = lejos(x, y, asp, x0 + i * paso, by, bz, radio); if (q < d) { d = q; m = i; } } return m; }
    @Override boolean abajo(float x, float y, float asp) { if (!e.enHueco()) return false; if (m.avance > .1f) m.avance = 1; if (m.avance < 1 || espera || no() || es("aceptado")) return true; tocado = true; estabaListo = es("listo"); toma(x, y, asp); if (agarra()) cortado = false; ofrecer(); return true; }
    @Override void mueve(float x, float y, float asp) { if (tocado) sigue(x, y, asp); } @Override void arriba() { if (!tocado) return; tocado = false; suelta(); ofrecer(); } @Override void dos(float abre, float gira) { corta(); }
    /** Si el dedo de ahora tiene algo tomado. Quien deja piezas cayendo lo dice con exactitud: un toque al aire no confirma ni deshace lo que cae. */ boolean agarra() { return true; }
    private boolean estabaListo, /** El último gesto lo cortó Android: si algo termina de caer solo después, tampoco cuenta. */ cortado; /** Lo que quedó «listo» por un gesto cortado se devuelve: nadie lo confirmó. */ @Override void corta() { if (!tocado) return; boolean tenia = agarra(); tocado = false; suelta(); if (tenia) cortado = !estabaListo; if (es("listo") && cortado) deshacer(); ofrecer(); }
    /** Mientras el juego contesta, la hoja espera: así la respuesta siempre se ve. */ @Override boolean ocupada() { return espera; }
    @Override boolean suyo() { return !es("quieto") && !es("aceptado"); } @Override boolean reserva() { return true; } @Override String huella() { return estado + espera; }
    /** Hay algo a medias que se puede deshacer. */ boolean medias() { return es("tomado"); }
    void ofrecer() { String s = es("aceptado") ? letreros()[1] : !espera && (es("listo") || medias()) ? letreros()[0] : ""; if (s.equals(ofrecido)) return; ofrecido = s; if (s.isEmpty()) e.botones(); else e.botones(s); }
    @Override void boton(int i) { if (espera || no()) return; deshacer(); ofrecer(); } /** Todo vuelve a su lugar: nada se gastó. */ void deshacer() { poner("quieto"); } /** Después de un «no»: se puede intentar de nuevo sin repetir todo. */ void volver() { poner("quieto"); }
    @Override void respuesta(boolean si, String razon) { if (!espera) return; espera = false; if (si) e.destello(); poner(si ? "aceptado" : razon.equals("materiales") || razon.equals("mala") ? razon : "lugar"); ofrecer(); }
    private void decidir(float esta) { if (es("listo") && cortado && !espera) { deshacer(); ofrecer(); } if (es("listo") && !espera && !tocado && reloj > GRACIA && esta > .9f) { espera = true; ofrecer(); e.pedir(clave(), datos()); } if (no() && reloj > 2.9f) { volver(); ofrecer(); } }
    /** Cubito de luz que muestra qué se puede hacer ahora. */ void seña(float x, float y, float z, float lado, int c, float f) { float[] w = punto(x, y, z); e.magia.cubo(w[0], w[1], w[2], escala * lado * f, c, .9f * f); }

    @Override float[] ocupa() { return new float[] {0, ancho, 0, fondo, alto}; } @Override void entrar() { super.entrar(); espera = tocado = cortado = false; ofrecido = "-"; empezar(); poner("quieto"); ofrecer(); } /** Al abrir su página: como nuevo. */ void empezar() {} @Override void oculta() { super.oculta(); for (Parte q : partes) q.p.visible = false; }
    @Override void actualizar(float dt, float esta) {
        reloj += dt; vivo += dt; colocar(dt, esta); boolean ver = p.visible && m.avance > .5f; if (!ver) { for (Parte q : partes) q.p.visible = false; return; } vive(dt); decidir(esta); pasos = Math.min(3, pasos + dt * 40); while (pasos >= 1) { pasos--; materia.paso(); } if (materia.cambio() || !dibujado.equals(estado)) { dibujado = estado; dibujarGranos(); }
        for (Parte q : partes) { q.p.visible = q.ver && q.m.nt > 0; q.p.matriz = q.local == null ? mat : Mate.por(mat, q.local); } if (accion != null && es("aceptado") && reloj < Accion.DURA) brillar(esta); float[] q = foco(); if (q != null) { float[] w = punto(q[0], q[1], q[2]); e.alumbrar(w[0], w[1] + 2, w[2] + 2, q[3] * esta); }
    }
    /** Lo que hace el objeto, dicho con luz y con movimiento: solo cuando el juego acepta. */
    private void brillar(float esta) { float r = Math.min(ancho, alto) * .36f; int c = Aspecto.mezcla(e.magia.chispaB, 0x0c0a0a, .78f); for (int i = 0; i < Accion.GRANOS; i++) if (accion.grano(i, reloj, grano)) { float[] w = punto(ancho / 2 + grano[0] * r, alto * .5f + grano[1] * r, Z + grano[2] * r); boolean luz = grano[4] > 0; e.magia.cubo(w[0], w[1], w[2], escala * grano[3] * r * esta, luz ? accion.brillo : c, luz ? .25f + .75f * grano[4] : .06f); } }
    /** Punto que alumbra la página y cuánto. */ float[] foco() { return null; }
    /** Cada celda es un granito con frente y techo. Cada fila seguida de granos es un disco: así el montón se ve redondo. */
    private void dibujarGranos() {
        Malla m = granos.m; m.vaciar(); for (int y = 0; y < al; y++) for (int x = 0, hasta = -1, desde = 0; x < an; x++) {
            byte q = materia.que(x, y); if (q <= PARED) continue; boolean lam = plano(q); if (x > hasta) { desde = hasta = x; while (hasta + 1 < an && materia.que(hasta + 1, y) > PARED) hasta++; } float R = (hasta - desde + 1) / 2f, lx = x + .5f - desde - R, h = Math.min(grueso(), (float) Math.sqrt(Math.max(.25f, R * R - lx * lx)) * C * .85f), z1 = lam ? frente() + C * .5f : Z + h, z0 = lam ? frente() : Z - h, x0 = X(x), x1 = x0 + C, y0 = Y(y + 1), y1 = y0 + C;
            int c = Malla.rgb(t.color(q, (int) (Mate.azar(x, y, 73) * 60)) & 0xffffff, luz(q)), i = m.punto(x0, y0, z1, 0, 0, 1, 1, 0, 0, 0, 0, c); m.punto(x1, y0, z1, 0, 0, 1, 1, 0, 0, .03f, 0, c); m.punto(x1, y1, z1, 0, 0, 1, 1, 0, 0, .03f, .03f, c); m.punto(x0, y1, z1, 0, 0, 1, 1, 0, 0, 0, .03f, c); m.cuadro(i, i + 1, i + 2, i + 3);
            if (materia.que(x, y - 1) == NADA) { i = m.punto(x0, y1, z1, 0, 1, 0, 1, 0, 0, 0, 0, c); m.punto(x1, y1, z1, 0, 1, 0, 1, 0, 0, .03f, 0, c); m.punto(x1, y1, z0, 0, 1, 0, 1, 0, 0, .03f, .03f, c); m.punto(x0, y1, z0, 0, 1, 0, 1, 0, 0, 0, .03f, c); m.cuadro(i, i + 1, i + 2, i + 3); }
        } m.listo();
    }
    /** Dibujo chico en relieve: cada letra es un cuadrito. Mide lo que diga «px» por cuadrito y se apoya en (x, y) por abajo a la izquierda. */
    static void relieve(Malla m, String[] f, float x, float y, float z, float px, float grueso, int c) { for (int j = 0; j < f.length; j++) for (int i = 0; i < f[j].length(); i++) if (f[j].charAt(i) == '#') { int n = i; while (n + 1 < f[j].length() && f[j].charAt(n + 1) == '#') n++; m.caja(x + (i + n + 1) * px / 2, y + (f.length - j - .5f) * px, z + grueso / 2, (n - i + 1) * px, px, grueso, .02f, .1f, c); i = n; } }
    /** Cubito de cinco caras, sin cantos: para cuando hay cientos. */
    static void cubo(Malla m, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        cara(m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, c); cara(m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, c); cara(m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, c); cara(m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, c); cara(m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, c);
    }
    private static void cara(Malla m, float a, float b, float c, float d, float e, float f, float g, float h, float i, float j, float k, float l, float nx, float ny, float nz, int color) { float tx = nx != 0 ? 0 : 1, tz = nx != 0 ? 1 : 0; int p = m.punto(a, b, c, nx, ny, nz, tx, 0, tz, 0, 0, color); m.punto(d, e, f, nx, ny, nz, tx, 0, tz, .08f, 0, color); m.punto(g, h, i, nx, ny, nz, tx, 0, tz, .08f, .08f, color); m.punto(j, k, l, nx, ny, nz, tx, 0, tz, 0, .08f, color); m.cuadro(p, p + 1, p + 2, p + 3); }
    /** Mesa de tablas de un bloque de alto. */
    static Maqueta mesa(int an, int al, int fo, int a, int b, int junta) { Maqueta m = new Maqueta(an, al, fo); for (int z = 0; z < fo; z++) for (int x = 0; x < an; x++) m.pon(x, 0, z, z % 3 == 2 ? junta : Mate.azar(x / 4, z, 71) > .5f ? a : b); return m; }
    public int triangulos() { int n = p.malla.nt; for (Parte q : partes) if (q.ver) n += q.m.nt; return n; }
}
