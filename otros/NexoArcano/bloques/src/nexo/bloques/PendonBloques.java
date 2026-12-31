package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;

/** Caballero del Alba: pinto la tela de mi pendón con el dedo, la pintura escurre y se seca, y elijo con un broche a quién protege. */
final class PendonBloques extends Artefacto {
    static final int CO = 12, FI = 8; private static final int L = 12, H = 10, TA = CO * L, TB = FI * H, X0 = 30, Y0 = 20, SX = 122, SY = 134, B = 4;
    private static final int[] CLARO = {0xfff6ecde, 0xfff0b830, 0xffdc6c88, 0xff4a74b8}; private static final String[] BROCHES = {"b_ti", "b_lado", "b_todos"}, FRASE = {"Lo alzas por ti.", "Lo alzas por quien va a tu lado.", "Lo alzas por todos."};
    private static final int[] NOCHE = {0xff1c2244, 0xff2c2c54, 0xff443862, 0xff6a4a6c, 0xff8c5c6c}, ALBA = {0xff7488c4, 0xffa498c0, 0xffdca4b0, 0xfff4b898, 0xffffdc9c};
    private final byte[] grilla = new byte[CO * FI], gota = new byte[TA / 2]; private final float[] moja = new float[CO * FI]; private final int[] tela = new int[TA * TB], cielo = new int[AN * AL]; private final byte[] tinta = new byte[4]; private final byte oro, petalo, jiron, tizne; private final Cosa lanza;
    private int color = 2, broche = -1, pintadas; private boolean dedo, telaNueva = true; private float alba, hecho = -1, gris, enrolla, pudre, dibuja, rayo;
    PendonBloques(Interfaz u) throws IOException {
        super(u, "caballero_del_alba", "pendon"); conHoja(); tinta[0] = de("blanca"); tinta[1] = de("dorada"); tinta[2] = de("rosada"); tinta[3] = de("azul"); oro = de("oro"); petalo = de("petalo"); jiron = de("jiron"); tizne = de("tizne_a"); Pintor p = u.clase.pintor; Forma f = new Forma(); pieza(f, -2.5f, -122, -2.5f, 5, 118, 5, p.de("madera"), false); for (int i = 0; i < 3; i++) pieza(f, -4, i == 0 ? -20 : i == 1 ? -88 : -120, -4, 8, 4, 8, p.de("oro"), false); pieza(f, -5, -5, -2, 10, 3, 4, p.de("oro"), false); pieza(f, -4, -2, -1.5f, 8, 6, 3, p.de("acero"), false); pieza(f, -3, 4, -1.5f, 6, 5, 3, p.de("acero"), false); pieza(f, -1.5f, 9, -1.5f, 3, 6, 3, p.de("acero"), false); f.listo(); lanza = new Cosa(f, Cosa.INTERFAZ);
    }
    String huella() { return fase + " " + pintadas + " " + broche; } boolean tocando() { return dedo; }
    byte[] datos() { byte[] b = new byte[CO * FI / 4 + 1]; for (int i = 0; i < grilla.length; i++) b[i / 4] |= grilla[i] << i % 4 * 2; b[b.length - 1] = (byte) broche; return b; }

    // ---- pintar ----
    private float ancho() { return (122 + 26 * alba) / TA; } /** Cuánto baja cada columna de la tela: onda, y al principio cuelga. */ private int onda(int sx) { float q = (sx & ~1) / (float) TA; return Math.round((float) Math.sin(q * 7.5f - u.hora * 3.6f) * (2.2f + 2.4f * alba) * Math.min(1, q * 4) + q * q * 9 * (1 - alba)); }
    boolean abajo(float x, float y) { if (fase > LISTO) return false; dedo = true; mueve(x, y); return true; }
    void mueve(float x, float y) {
        if (!dedo) return; int sx = (int) ((x - X0) / ancho()); if (sx < 0 || sx >= TA) return; int sy = (int) y - Y0 - onda(sx); if (sy < 0 || sy >= TB) return; int i = sy / H * CO + sx / L; if (grilla[i] == color && moja[i] > 0) return; if (grilla[i] != color) { grilla[i] = (byte) color; telaNueva = true; } if (pintadas++ == 0 || fase == QUIETO) fase(TOMADO); moja[i] = 1; echar(tinta[color], (int) x - 4, (int) y - 2, (int) x + 4, (int) y + 3, 7);
    }
    void arriba() { dedo = false; }
    void casilla(int i) { if (fase > LISTO) return; if (i < 4) { color = i; u.cambio(); return; } if (pintadas == 0) { u.cambio(); return; } broche = i - 4; echar(oro, X0 + 2, Y0 + 2, X0 + 20, Y0 + 20, 14); fase(LISTO); }
    void boton(int i) { if (fase == ESPERA || fase == NIEGA) return; Arrays.fill(grilla, (byte) 0); Arrays.fill(moja, 0); pintadas = 0; broche = -1; telaNueva = true; hecho = -1; fase(QUIETO); }
    /** La tela plana: cada casilla con su borde escurrido sobre la de abajo, urdimbre fina y galón de oro. */
    private void colorear() {
        for (int sy = 0; sy < TB; sy++) for (int sx = 0; sx < TA; sx++) { int f = sy / H, c = sx / L, q = grilla[f * CO + c]; if (f > 0) { int a = grilla[(f - 1) * CO + c], z = (int) (Pintor.az(sx / 2, f, 13) * 6) - 1; if (a != q && a != 0 && sy % H < z) q = a; } int v = CLARO[q]; float k = .93f + .07f * Pintor.az(sx, sy, 3) - ((sx + sy) % 4 == 0 ? .05f : 0); if (sy < 3 || sy >= TB - 3) { v = 0xffd8a030; k = sy == 0 || sy == TB - 3 ? 1.1f : sy % 3 == 1 ? .95f : .75f; } tela[sy * TA + sx] = Lienzo.tono(v, k); }
    }
    void acepta() { hecho = 0; echar(oro, X0, Y0, X0 + 120, Y0 + TB, 50); } void rechaza() { if (razon.equals("lugar")) tiembla = .35f; }
    void vuelve() { razon = ""; broche = -1; fase(TOMADO); }

    // ---- vivir ----
    void vive(float dt) {
        boolean falta = no("materiales"), lugar = no("lugar"), mala = no("mala"); float s = 1 - (float) Math.exp(-dt * 5); alba += ((fase == ACEPTADO ? 1 : 0) - alba) * (1 - (float) Math.exp(-dt * 1.7f)); enrolla += ((lugar ? 1 : 0) - enrolla) * s; if (falta) gris = Math.min(1, gris + dt / 1.6f); else gris = Math.max(0, gris - dt * 2.5f); if (mala) pudre = Math.min(1, pudre + dt / 2); else pudre = Math.max(0, pudre - dt * 2.5f);
        for (int i = 0; i < moja.length; i++) if (moja[i] > 0) { moja[i] = Math.max(0, moja[i] - dt / 2.6f); if (moja[i] > .35f && r.nextInt(26) == 0) { int sx = i % CO * L + r.nextInt(L); materia.echar(X0 + Math.round(sx * ancho()), Y0 + onda(sx) + i / CO * H + H, tinta[grilla[i]]); } }
        if (falta && gris < 1) for (int k = 0; k < 6; k++) { int sx = r.nextInt(TA), sy = (int) (gris * (TB - 1)); materia.echar(X0 + Math.round(sx * ancho()), Y0 + onda(sx) + sy, tinta[grilla[sy / H * CO + sx / L]]); } if (mala && pudre < 1) for (int k = 0; k < 3; k++) { int sx = r.nextInt(TA); materia.echar(X0 + Math.round(sx * ancho()), Y0 + onda(sx) + Math.min(TB - 1, corte(sx)), r.nextInt(3) == 0 ? tizne : jiron); }
        if (fase == ACEPTADO) { if (r.nextInt(4) == 0) materia.echar(en(34, AN - 4), en(2, 20), petalo); if (r.nextInt(5) == 0) materia.echar(SX + en(-30, 30), 108, oro); } for (byte m : tinta) materia.sacar(m, 60, 0, AL - 2, AN - 1, AL - 1); materia.sacar(petalo, 30, 0, AL - 2, AN - 1, AL - 1); materia.sacar(jiron, 40, 0, AL - 2, AN - 1, AL - 1); dibuja += dt; if (dibuja > .07f) { dibuja = 0; hojaNueva = true; }
    }
    /** Hasta qué fila queda tela cuando se pudre desde abajo. */ private int corte(int sx) { return pudre <= 0 ? TB : (int) (TB - pudre * (22 + 46 * Pintor.az(sx / 5, 1, 27) + 6 * Pintor.az(sx, 2, 27))); }
    /** El cielo en bloques de cuatro: noche con estrellas, o medio sol con rayos. */
    private void aclarar() {
        for (int y = 0; y < AL; y += B) for (int x = 0; x < AN; x += B) { float v = y / (float) AL * 4.6f + Pintor.az(x / B, y / B, 21) * .5f; int i = Math.min(4, (int) v), c = Pintor.mezcla(NOCHE[i], ALBA[i], alba); if (alba < .5f && i < 2 && Pintor.az(x / B, y / B, 22) > .965f) c = Pintor.mezcla(0xffc8c4e0, c, alba * 2); if (alba > .02f) { int dx = x + 2 - SX, dy = y + 2 - SY + Math.round(26 * (1 - alba)); float d = (float) Math.hypot(dx, dy); if (d < 34) c = d < 20 ? 0xfffffbe0 : d < 28 ? 0xffffeca0 : 0xffffd060; else if (d < 150 * alba && ((int) Math.floor(Math.atan2(dy, dx) * 14 / Math.PI + .5f) & 1) == 0) c = Pintor.mezcla(c, 0xfffff0b8, .42f * alba); } int m = 8 + (int) (Pintor.ru(x / 7f, 0, 4, 4, 23) * 4) * 4; if (y >= AL - m) c = Pintor.mezcla(y - B < AL - m ? 0xff3a3458 : 0xff2a2644, y - B < AL - m ? 0xffc88468 : 0xff8c5a60, alba); for (int j = y; j < y + B; j++) Arrays.fill(cielo, j * AN + x, j * AN + x + B, c); }
    }
    private static int luz(int c, int k) { return 0xff000000 | ((c & 0xff00ff) * k >> 8) & 0xff00ff | ((c & 0xff00) * k >> 8) & 0xff00; }
    @Override void dibujar() {
        if (telaNueva) { telaNueva = false; colorear(); } if (rayo != alba) { if (Math.abs(rayo - alba) > .004f || rayo == 0) { rayo = alba; aclarar(); } } int[] px = hoja.px; if (cielo[0] == 0) aclarar(); System.arraycopy(cielo, 0, px, 0, px.length); float an = ancho(); int w = Math.round(TA * an), ve = Math.round(w * (1 - enrolla)), corre = Math.round(sacude()), seca = Math.round(gris * TB);
        for (int x = 0; x < ve; x++) { int sx = Math.min(TA - 1, (int) (x / an)), dy = Math.round(onda(sx) * (1 - enrolla)), k = 226 + (int) (30 * Math.signum(Math.round(2.4 * Math.cos((sx & ~1) / (float) TA * 7.5f - u.hora * 3.6f)))), fin = corte(sx); for (int sy = 0; sy < TB; sy++) { if (sy >= fin) break; int y = Y0 + sy + dy, a = X0 + x + corre; if (y < 0 || y >= AL || a >= AN) continue; int c = tela[sy * TA + sx]; if (sy < seca) { int g = ((c >> 16 & 255) + (c >> 8 & 255) * 2 + (c & 255)) / 5 + 14; c = 0xff000000 | g << 16 | g << 8 | g; } int q = k; if (pudre > 0) { q = sy > fin - 5 ? 40 : (int) (k * (1 - .45f * pudre)); } else { float m = moja[sy / H * CO + sx / L]; if (m > .25f && (sx / 2 + sy) % 7 == 0 && sx % 5 != 0) { px[y * AN + a] = Pintor.mezcla(c, 0xffffffff, .38f * m); continue; } } px[y * AN + a] = luz(c, q); } }
        if (enrolla < .4f && pudre < .01f) for (int sy = 0; sy < TB; sy += 4) { int y = Y0 + sy + onda(TA - 1); for (int j = 0; j < 2; j++) for (int i = 0; i < 6; i++) hoja.punto(X0 + ve + i + corre, y + j + (i > 3 ? 1 : 0), i < 5 ? 0xffd8a030 : 0xff8c5c18); }
        if (enrolla > .03f) { int g = 6 + Math.round(9 * enrolla), sx = Math.min(TA - 1, Math.max(0, (int) (ve / an))); for (int i = 0; i < g; i++) { float e = i / (g - 1f); int k = (int) (120 + 136 * Math.sin(Math.PI * (.15f + .75f * e))); for (int sy = -2; sy < TB + 2; sy++) hoja.punto(X0 + ve + i + corre, Y0 + sy, luz(tela[Math.max(0, Math.min(TB - 1, sy)) * TA + Math.min(TA - 1, sx + i / 3 * 9 % 24)], Math.min(256, k))); } for (int q = 0; q < 2; q++) hoja.caja(X0 + ve - 1 + corre, Y0 + 18 + q * 40, g + 2, 4, q == 0 ? 0xffb07a20 : 0xffb07a20); }
        if (broche >= 0 && enrolla < .3f && pudre < .6f) { hoja.silueta(X0 + 5, Y0 + 6 + onda(12), BROCHES[broche], 0xff3a2018); hoja.sprite(X0 + 4, Y0 + 5 + onda(12), BROCHES[broche], 0); }
    }
    void cosas(List<Cosa> l) { lanza.matriz = Mate.cadena(u.lugarPlano(x + 22 + sacude(), y + 17, 30), Mate.girar(1, 32)); lanza.tinte = no("mala") ? (int) (110 * pudre) << 24 | 0x1c1418 : 0; l.add(lanza); }
    void fondo(Lienzo l, int x, int y) { l.caja(x, y, AN, AL, 0xff2c2c54); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        boolean alto = al > 130; dice(l, x, y, an, fase == ESPERA ? "El horizonte espera…" : fase == ACEPTADO ? "Amanece detrás de tu pendón." : fase == NIEGA ? razon.equals("materiales") ? "Los colores se escurren: falta tinte." : razon.equals("mala") ? "Tu senda pudre la tela." : "Aquí no: el pendón se enrolla." : broche >= 0 ? FRASE[broche] + " Si dudas, cambia." : pintadas == 0 ? "Elige un color y pinta la tela con el dedo." : "¿A quién protege? Elige un broche: tú, tu lado o todos."); int b = alto ? y + 36 : y + 28, g = alto ? (an - 104) / 2 : 2;
        for (int i = 0; i < 4; i++) { int a = x + g + i * (alto ? 27 : 24), lado = alto ? 23 : 22; l.casilla(a, b, lado, lado, u.clase.panel); l.caja(a + 3, b + 3, lado - 6, lado - 6, CLARO[i]); l.caja(a + 3, b + 3, lado - 6, 2, Lienzo.tono(CLARO[i], 1.2f)); l.caja(a + 3, b + lado - 5, lado - 6, 2, Lienzo.tono(CLARO[i], .72f)); if (color == i) l.borde(a - 1, b - 1, lado + 2, lado + 2, -1, -1); u.zona("casilla", i, a, b, lado, lado); }
        int c = alto ? b + 32 : b - 3, x0 = alto ? x + (an - 108) / 2 : x + an - 102; for (int i = 0; i < 3; i++) { int a = x0 + i * (alto ? 39 : 34); l.casilla(a, c, 30, 30, u.clase.panel); l.sprite(a + 7, c + 7, BROCHES[i], 0); if (pintadas == 0) l.caja(a + 1, c + 1, 28, 28, 0x90000000 | Lienzo.tono(u.clase.panel, .6f) & 0xffffff); if (broche == i) l.borde(a - 1, c - 1, 32, 32, -1, -1); u.zona("casilla", 4 + i, a, c, 30, 30); } if (pintadas > 0 && fase != ESPERA && fase != NIEGA) u.botonDe(l, x, y + al - 21, an, fase == ACEPTADO ? "Otro pendón" : "Lavar la tela", 0);
    }
}
