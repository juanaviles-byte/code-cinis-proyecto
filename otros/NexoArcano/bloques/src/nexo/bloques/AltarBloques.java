package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Altar de brasa: el ritual se arma bloque por bloque sobre la mesa. Un dedo lo gira, dos lo acercan y, empujado hacia arriba, sale al mundo. */
final class AltarBloques extends Gesto {
    private static final int ARMA = 0, LISTO = 1, ESPERA = 2, SALE = 3, FUERA = 4, AN = 208, AL = 140, PISO = 104; private static final float LADO = 10.5f, CAE = 26; private static final int[][] FALTAN = {{7, 5, 7}, {4, 6, 1}};
    private final byte grava, lumbre; private final Bloquitos b = altar(); private final Cosa cosa, falta; private int fase, puestos, modo; private float reloj, pasos, giro = 32, cerca = 1, empuje, meta, x0, y0, g0, avisa = 9, tiembla; private boolean llego, dijo; private String razon = ""; private final Random r = new Random(13);
    AltarBloques(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/altar.txt")); ventana(AN, AL, t); grava = t.de("grava"); lumbre = t.de("lumbre"); cosa = new Cosa(b.forma(u.clase.pintor), Cosa.INTERFAZ); cosa.forma.viva = true;
        Forma f = new Forma(); Pintor.Tela q = u.clase.pintor.de("blanco"); for (int[] p : FALTAN) for (int e = 0; e < 3; e++) for (int k = 0; k < 4; k++) { float[] a = {(p[0] - b.an / 2f) * 16, p[1] * 16, (p[2] - b.fo / 2f) * 16}, c = a.clone(); int i = (e + 1) % 3, j = (e + 2) % 3; a[i] += k % 2 * 14; a[j] += k / 2 * 14; c[e] = a[e] + 16; c[i] = a[i] + 2; c[j] = a[j] + 2; f.caja(a[0], a[1], a[2], c[0], c[1], c[2], q, 0xffff7a50, true); } f.listo(); falta = new Cosa(f, Cosa.INTERFAZ);
    }
    private static Bloquitos altar() {
        Bloquitos b = new Bloquitos(9, 7, 9); b.caja(0, 0, 0, 8, 0, 8, "c_adoquin").caja(1, 1, 1, 7, 1, 7, "c_piedra"); for (int s = 0; s < 4; s++) { int x = s % 2 == 0 ? 1 : 7, z = s < 2 ? 1 : 7; b.pon(x, 2, z, "c_cobre").caja(x, 3, z, x, 4, z, "c_oscura").pon(x, 5, z, "c_cobre"); if (s < 2) b.pon(x, 5, z, "c_oscura"); }
        b.caja(1, 6, 1, 7, 6, 1, "c_oscura").pon(1, 6, 1, "c_cobre").pon(7, 6, 1, "c_cobre"); b.caja(3, 2, 3, 5, 2, 5, "c_oscura").pon(4, 3, 4, "c_brasa").pon(3, 2, 6, "c_piedra").pon(4, 2, 6, "c_piedra").pon(5, 2, 6, "c_piedra"); b.pon(2, 1, 4, "c_fragua").pon(6, 1, 4, "c_fragua").pon(4, 1, 2, "c_fragua").pon(4, 1, 7, "c_fragua"); for (int[] f : FALTAN) b.pon(f[0], f[1], f[2], null); return b;
    }
    String titulo() { return "Altar de brasa"; } boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + Math.round(giro); } private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    void entrar() { puestos = 0; empuje = meta = 0; hasta(0); fase(ARMA); } private void hasta(int n) { puestos = n; cosa.forma.nt = b.hasta[n]; cosa.forma.listo(); }
    void boton(int i) { if (fase == FUERA) { u.pedir("recoger-ritual", new byte[0]); entrar(); } }
    boolean abajo(float x, float y) { if (fase == ARMA) { hasta(b.cuantos); fase(LISTO); } if (fase != LISTO) return false; modo = 0; x0 = x; y0 = y; g0 = giro; return true; }
    void mueve(float x, float y) { if (fase != LISTO) return; if (modo == 0 && Math.hypot(x - x0, y - y0) > 5) { modo = y0 - y > Math.abs(x - x0) ? 2 : 1; x0 = x; y0 = y; } if (modo == 1) giro = g0 + (x - x0) * .9f; if (modo == 2) meta = Mate.topar((y0 - y) / 70, 0, 1); }
    void arriba() { if (fase == LISTO && modo == 2) { if (meta > .72f) { meta = .85f; llego = false; fase(ESPERA); u.pedir("proyectar", new byte[] {(byte) Math.floorMod(Math.round((giro - 32) / 90), 4)}); } else meta = 0; } modo = 0; }
    void dos(float abre, float gira) { if (fase != LISTO) return; if (modo == 2) meta = 0; modo = 3; cerca = Mate.topar(cerca * abre, .7f, 1.25f); giro += gira; }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; avisa += dt; tiembla = Math.max(0, tiembla - dt); float antes = empuje; empuje += (meta - empuje) * (1 - (float) Math.exp(-dt * 9)); int base = Math.round(PISO - empuje * 30); // mientras sube, se le suelta grava por debajo
        switch (fase) {
            case ARMA: { int n = Math.min(b.cuantos, (int) (reloj * b.cuantos / 1.8f)); if (n != puestos) { hasta(n); if (r.nextInt(3) == 0) materia.echar(AN / 2 - 40 + r.nextInt(80), PISO - 20, grava); } if (n == b.cuantos) fase(LISTO); break; }
            case ESPERA: if (llego && reloj > .5f) { llego = false; if (dijo) { this.razon = ""; for (int k = 0; k < 260; k++) materia.echar(AN / 2 - 50 + r.nextInt(100), base - 20 + r.nextInt(40), k % 3 == 0 ? grava : lumbre); fase(SALE); } else { meta = 0; if (razon.equals("materiales")) avisa = 0; else tiembla = 1.1f; for (int k = 0; k < 90; k++) materia.echar(AN / 2 - 50 + r.nextInt(100), base + 10 + r.nextInt(10), grava); fase(LISTO); } } break;
            case SALE: meta = 1.4f; for (int k = 0; k < 3; k++) materia.echar(AN / 2 - 24 + r.nextInt(48), Math.max(0, base - 10 + r.nextInt(12)), lumbre); if (reloj > 1) { meta = empuje = 0; fase(FUERA); } break;
        }
        if (empuje > antes + .002f && fase != SALE) for (int k = 0; k < 3; k++) materia.echar(AN / 2 - 50 + r.nextInt(100), base + 12, grava); if (fase == ESPERA && r.nextInt(3) == 0) materia.echar(AN / 2 - 40 + r.nextInt(80), base + 14, lumbre);
        pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    void cosas(List<Cosa> l) {
        if (fase == FUERA) return; float s = fase == SALE ? 1 - Mate.paso(.1f, 1, reloj) : 1, t = tiembla > 0 ? (float) Math.sin(tiembla * 50) * 3 : 0, q = fase == ESPERA ? 1.5f * Mate.vaiven(u.hora * 3) : 0; if (s < .02f) return; cosa.matriz = Bloquitos.mira(u, x + AN / 2f + t, y + PISO - empuje * 30 + q, -90, LADO * cerca * s * (1 - .14f * empuje), giro, CAE); cosa.encanto = fase == ESPERA ? .7f : 0; l.add(cosa); // los bloques que faltan se muestran dos veces, sin prisa
        falta.visible = avisa < 2.4f && avisa % 1.2f < .8f; if (falta.visible) { falta.matriz = cosa.matriz; l.add(falta); }
    }
    void fondo(Lienzo l, int x, int y) {
        l.teja(x, y, AN, AL, "c_oscura", .55f, 0); l.teja(x, y + 68, AN, AL - 68, "c_tabla", .7f, 0); l.caja(x, y + 68, AN, 2, 0xff1a100a); boolean huella = fase == FUERA; for (int j = -34; j <= 34; j++) for (int i = -72; i <= 72; i++) { float d = Math.abs(i) / 72f + Math.abs(j) / 34f; if (d > 1 || y + PISO + j >= y + AL) continue; float a = Pintor.az(x + i + 99, j + 50, 81); if (!huella) l.punto(x + AN / 2 + i, y + PISO + j, 0x50000000); else if (d > .9f || a < .55f) l.punto(x + AN / 2 + i, y + PISO + j, d > .93f ? a > .6f ? 0xffff8a24 : 0xffa8400c : a < .2f ? 0xff8f8a86 : 0xc0241a14); }
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        if (fase == FUERA) { u.parrafo(l, x + 1, y + 1, an - 4, "Está en tu mundo. Aquí queda su huella.", Interfaz.TINTA); u.botonDe(l, x, y + al - 21, an, "Recoger", 0); return; }
        if (fase == ESPERA || fase == SALE) { u.parrafo(l, x + 1, y + 1, an - 4, fase == SALE ? "¡Va en camino!" : "Buscando dónde ponerlo…", Interfaz.TINTA); return; }
        int j = y + 1; if (!razon.isEmpty()) j = u.parrafo(l, x + 1, j, an - 4, razon.equals("materiales") ? "Faltan los bloques marcados." : "Ahí no cabe.", 0xff5a0800) + 5; j = u.parrafo(l, x + 1, j, an - 4, "Gíralo con un dedo y acércalo con dos.", Interfaz.TINTA); u.parrafo(l, x + 1, j + 6, an - 4, "Empújalo hacia arriba y saldrá a tu mundo.", Interfaz.TINTA);
    }
}
