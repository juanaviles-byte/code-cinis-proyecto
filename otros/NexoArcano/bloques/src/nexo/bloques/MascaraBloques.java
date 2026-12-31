package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;
import nexo.nuevo.Cara;

/** Soberano de la Sima: llevo un trozo de costra a la frente de la máscara, y el próximo corrupto sale de esa especie. La máscara mira al dedo. */
final class MascaraBloques extends Artefacto {
    private static final int N = 3, CX = 104, PIE = 121; private static final float P = 3.2f; private static final int FX = 104, FY = Math.round(PIE - (Cara.FRENTE - Cara.ABAJO) * P); private static final int[] LUGAR = {28, 180, 180}, ALTURA = {92, 58, 106}; private static final String[] NOMBRE = {"zombi", "esqueleto", "arana"}, ESPECIE = {"Zombi", "Esqueleto", "Araña"};
    private final Cara rostro; private final Cosa cara; private final Cosa[] trozo = new Cosa[N]; private final float[][] va = new float[N][2]; private final byte arena, viva, sube, gris, negra, costra; private int lleva = -1, dentro = -1; private float dedoX, dedoY, miraX, miraY, vivo, brota; private final Pintor.Tela lisa;
    MascaraBloques(Interfaz u) throws IOException {
        super(u, "soberano_de_la_sima", "incrustar"); rostro = new Cara(u.rec::leer); lisa = u.clase.pintor.de("blanco"); arena = de("arena"); viva = de("arena_viva"); sube = de("arena_sube"); gris = de("arena_gris"); negra = de("arena_negra"); costra = de("costra"); cara = new Cosa(new Forma(), Cosa.INTERFAZ);
        Forma f;
        for (int k = 0; k < N; k++) { f = new Forma(); Cuadritos.arma(f, u.clase.pintor.cuadro("trozo_" + NOMBRE[k], 0), i -> true, 2, 8, 0xffa074f7, lisa); trozo[k] = new Cosa(f, Cosa.INTERFAZ); va[k][0] = lugar(k); va[k][1] = ALTURA[k]; } rostro.vive(0); arma(); siembra();
    }
    private static int lugar(int k) { return LUGAR[k]; }
    private void gesto(String n) { rostro.gesto(n); }
    /** Vuelve a poner las caras: solo cuando algo saltó. */
    private void arma() { Forma f = cara.forma; f.vaciar(); rostro.arma(P, (q, nx, ny, nz, color, luz) -> { float l = luz ? 16 : -1; int c = Forma.rgba(color | 0xff000000), a = f.nv; for (int i = 0; i < 4; i++) f.punto(q[i * 3], q[i * 3 + 1], q[i * 3 + 2], lisa, l, l, i == 1 || i == 2 ? 15 : 1, i > 1 ? 15 : 1, c); f.cuadro(a, a + 1, a + 2, a + 3); }); f.listo(); }
    private void siembra() { for (int x = 0; x < AN; x++) { int h = Math.round(6 + 12 * (float) Math.pow(Math.abs(x - 104) / 104f, 2) + 3 * Pintor.az(x / 5, 1, 88)); for (int y = AL - h; y < AL; y++) if (materia.que(x, y) == NADA) materia.poner(x, y, Pintor.az(x, y, 89) > .95f ? viva : arena); } }
    String huella() { return fase + " " + dentro; } boolean tocando() { return lleva >= 0; } byte[] datos() { return new byte[] {(byte) Math.max(0, dentro)}; } float[] guia(int i) { return i < N ? new float[] {LUGAR[i], ALTURA[i]} : new float[] {FX, FY}; }
    private void pone(int k) { dentro = k; gesto("conjuro"); fase(LISTO); } void casilla(int i) { if (fase == QUIETO) pone(i); } void boton(int i) { if (fase == LISTO || fase == ACEPTADO) { dentro = -1; gesto("calma"); siembra(); fase(QUIETO); } }
    boolean abajo(float x, float y) { if (fase != QUIETO) return false; for (int k = 0; k < N; k++) if (Math.abs(x - va[k][0]) < 19 && Math.abs(y - va[k][1]) < 19) { lleva = k; dedoX = x; dedoY = y; gesto("desafio"); fase(TOMADO); return true; } return false; }
    void mueve(float x, float y) { dedoX = x; dedoY = y; } void arriba() { if (lleva < 0) return; int k = lleva; lleva = -1; if (Math.hypot(dedoX - FX, dedoY - FY) < 26) pone(k); else { gesto("calma"); fase(QUIETO); } }
    @Override void corta() { if (lleva >= 0) { lleva = -1; gesto("calma"); fase(QUIETO); } } void dos(float abre, float gira) { corta(); }
    void acepta() { brota = 2.6f; u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("brasa_viva", 0), 12); }
    void rechaza() { if (razon.equals("materiales")) { gesto("herida"); todo(arena, gris); todo(viva, gris); } else if (razon.equals("mala")) { gesto("abierta"); brota = 1.8f; } else { gesto("calma"); tiembla = 1.3f; dentro = -1; } }
    void vuelve() { for (byte b : new byte[] {gris, negra}) todo(b, arena); dentro = -1; gesto("calma"); siembra(); fase(QUIETO); }
    void vive(float dt) {
        vivo += dt; float s = 1 - (float) Math.exp(-dt * 7), px = lleva >= 0 ? va[lleva][0] - CX : 0, py = lleva >= 0 ? va[lleva][1] - 62 : no("materiales") ? 60 : 0; miraX += (px - miraX) * s; miraY += (py - miraY) * s; rostro.mira(miraX * .018f, -miraY * .018f); if (rostro.vive(dt)) arma();
        for (int k = 0; k < N; k++) { boolean este = k == lleva, puesta = k == dentro; float f = Math.min(1, dt * (este ? 24 : 10)), tx = este ? dedoX : puesta ? FX : LUGAR[k], ty = este ? dedoY : puesta ? FY : ALTURA[k]; va[k][0] += (tx - va[k][0]) * f; va[k][1] += (ty - va[k][1]) * f; }
        if (lleva >= 0 && r.nextInt(2) == 0) materia.echar(Math.round(va[lleva][0]) + en(-10, 10), Math.round(va[lleva][1]) + 15, costra);
        if (brota > 0) { brota -= dt; if (fase == ACEPTADO) { for (int i = 0; i < 6; i++) materia.echar(r.nextBoolean() ? en(4, 50) : en(158, AN - 5), en(80, AL - 26), sube); todo(arena, viva, .015f); } else if (no("mala")) echar(negra, 118, 40, 124, 92, 5); }
        if (fase == QUIETO && materia.contar(viva) > 160) todo(viva, arena, .03f);
    }
    void cosas(List<Cosa> l) {
        float[] g = Mate.cadena(u.lugarPlano(x + CX + sacude(), y + PIE, -36), Mate.girar(1, Mate.topar(miraX * .20f, -17, 17)), Mate.girar(0, Mate.topar(miraY * .14f, -7, 11))); cara.matriz = g; cara.tinte = no("mala") ? 0x30100818 : 0; l.add(cara);
        for (int k = 0; k < N; k++) { boolean puesta = k == dentro; float q = puesta ? .55f : k == lleva ? 1.12f : 1; trozo[k].matriz = Mate.cadena(u.lugarPlano(x + va[k][0], y + va[k][1], puesta ? -8 : k == lleva ? 26 : 8), Mate.girar(1, puesta || k == lleva ? 0 : 14 * Mate.vaiven(vivo * .6f + k * 2)), Mate.escalar(q, q, q)); l.add(trozo[k]); }
    }
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "muro", .7f, 0); for (int s = 0; s < 2; s++) { int a = x + (s == 0 ? 6 : AN - 18); l.teja(a, y, 12, AL, "hierro", .7f, 0); l.caja(a - 1, y, 1, AL, 0xff08070b); l.caja(a + 12, y, 1, AL, 0xff08070b); } l.caja(x + 44, y + 4, 120, AL - 10, 0x60000000); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = lleva >= 0 ? "Llévalo hasta la frente." : fase == QUIETO ? "Arrastra un trozo, o toca uno aquí." : fase == LISTO ? "Listo. Si dudas, sácalo." : fase == ESPERA ? "La máscara escucha…" : fase == ACEPTADO ? "Hecho: así saldrá el próximo." : razon.equals("materiales") ? "Falta arena: se volvió ceniza." : razon.equals("mala") ? "Tu senda abre la grieta." : "Aquí no puedes cambiarlo.";
        dice(l, x, y, an, t); boolean[] si = new boolean[N]; if (dentro >= 0) si[dentro] = true; casillas(l, x, al > 130 ? y + 44 : y + 34, an, new String[] {"trozo_zombi", "trozo_esqueleto", "trozo_arana"}, al > 130 && an > 130 ? ESPECIE : null, si); if (fase == LISTO || fase == ACEPTADO) u.botonDe(l, x, y + al - 21, an, fase == ACEPTADO ? "Otro trozo" : "Sacarlo", 0);
    }
}
