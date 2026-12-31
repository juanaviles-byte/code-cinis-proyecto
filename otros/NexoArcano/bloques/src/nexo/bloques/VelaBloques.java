package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;

/** Heraldo de los Dioses: elijo las palabras de mi voto, acerco la pajuela y sostengo hasta que la vela prende. La cera corre y se endurece de verdad. */
final class VelaBloques extends Artefacto {
    private static final int CX = 92, PIE = 118, TOPE = 58, ANCHO = 15; private static final String[] DIBUJOS = {"v_cuidar", "v_decir", "v_volver"}, NOMBRES = {"Cuidar", "Decir", "Volver"};
    private final boolean[] palabra = new boolean[3]; private final List<Integer> orden = new ArrayList<>(); private final Cosa vela, plato, pajuela; private final Mecha mecha = new Mecha(CX, TOPE - 5, 1.1f); private boolean lleva; private float dx = 160, dy = 92; private final byte oro, mota, grande, chica, negra, humo, tibia, fria, gris, cae;
    VelaBloques(Interfaz u) throws IOException {
        super(u, "heraldo_de_los_dioses", "voto"); oro = de("chispa_oro"); mota = de("mota"); grande = de("llama_oro"); chica = de("llama_chica"); negra = de("llama_negra"); humo = de("humo_claro"); tibia = de("cera_tibia"); fria = de("cera_fria"); gris = de("cera_gris"); cae = de("cera_negra"); Pintor p = u.clase.pintor;
        Forma f = new Forma(); pieza(f, -ANCHO, 0, -ANCHO, ANCHO * 2, PIE - TOPE, ANCHO * 2, p.de("cera"), false); pieza(f, -ANCHO + 3, PIE - TOPE, -ANCHO + 3, ANCHO * 2 - 6, 2, ANCHO * 2 - 6, p.de("cera"), false); pieza(f, -1, PIE - TOPE + 2, -1, 2, 5, 2, p.de("tabla"), false); f.listo(); vela = new Cosa(f, Cosa.INTERFAZ);
        f = new Forma(); pieza(f, -30, 0, -22, 60, 5, 44, p.de("oro"), false); pieza(f, -34, 5, -26, 68, 3, 52, p.de("oro"), false); pieza(f, -22, -6, -16, 44, 6, 32, p.de("oro"), false); pieza(f, 34, -2, -4, 12, 3, 8, p.de("oro"), false); pieza(f, 43, 1, -4, 3, 10, 8, p.de("oro"), false); pieza(f, 34, 8, -4, 12, 3, 8, p.de("oro"), false); f.listo(); plato = new Cosa(f, Cosa.INTERFAZ);
        f = new Forma(); pieza(f, 0, -2, -2, 40, 3, 3, p.de("tabla"), false); pieza(f, -5, -3, -3, 6, 5, 5, p.de("oro"), true); f.listo(); pajuela = new Cosa(f, Cosa.INTERFAZ);
        materia.llenar(CX - ANCHO + 1, TOPE + 1, CX + ANCHO - 2, PIE, PARED); materia.llenar(CX - 33, PIE + 1, CX + 33, AL - 1, PARED); materia.llenar(CX - 34, PIE - 2, CX - 33, PIE, PARED); materia.llenar(CX + 33, PIE - 2, CX + 34, PIE, PARED);
    }
    String huella() { return fase + " " + orden; } boolean tocando() { return lleva; }
    byte[] datos() { byte[] b = new byte[orden.size()]; for (int i = 0; i < b.length; i++) b[i] = (byte) (int) orden.get(i); return b; }
    /** Las palabras quedan grabadas en la cera, en el orden en que se eligieron. */
    private void graba() { materia.llenar(CX - 8, TOPE + 4, CX + 8, PIE - 1, PARED); for (int k = 0; k < orden.size(); k++) sella(DIBUJOS[orden.get(k)], CX - 8, TOPE + 4 + k * 18, PARED, 0xffc8902a, 0xff7a4e10); }
    void casilla(int i) { if (fase > TOMADO) return; palabra[i] = !palabra[i]; if (palabra[i]) orden.add(i); else orden.remove((Integer) i); while (orden.size() > 3) palabra[orden.remove(0)] = false; graba(); fase(orden.isEmpty() ? QUIETO : TOMADO); }
    void boton(int i) { if (fase == LISTO || fase == ACEPTADO) apaga(fase == LISTO ? TOMADO : QUIETO); }
    private void apaga(int a) { mecha.apaga(); echar(humo, CX - 4, TOPE - 20, CX + 4, TOPE - 6, 50); if (a == QUIETO) { orden.clear(); Arrays.fill(palabra, false); graba(); todo(fria, gris); } fase(a); }
    boolean abajo(float x, float y) { if (fase == ESPERA || fase == NIEGA || fase == ACEPTADO) return false; if (fase == LISTO) { if (mecha.cerca(x, y)) apaga(TOMADO); return false; } lleva = true; dx = x; dy = y; return true; }
    void mueve(float x, float y) { if (lleva) { dx = x; dy = y; } } void arriba() { lleva = false; } void dos(float abre, float gira) { arriba(); }
    void acepta() { echar(mota, CX - 30, TOPE - 24, CX + 30, TOPE, 60); u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("brasa_viva", 0), 12); }
    void rechaza() { if (razon.equals("materiales")) for (int k = 0; k < 90; k++) materia.echar(en(CX - ANCHO - 2, CX + ANCHO), en(TOPE - 6, TOPE), gris); }
    void vuelve() { mecha.apaga(); razon = ""; fase(orden.isEmpty() ? QUIETO : TOMADO); }
    void vive(float dt) {
        if (!lleva) { float k = 1 - (float) Math.exp(-dt * 9); dx += (160 - dx) * k; dy += (92 + 1.5f * Mate.vaiven(u.hora * 2) - dy) * k; }
        boolean toca = lleva && mecha.cerca(dx, dy) && fase == TOMADO; if (fase <= TOMADO && r.nextInt(2) == 0) materia.echar(Math.round(dx) - 3 + r.nextInt(4), Math.round(dy) - 4, chica);
        if (toca && r.nextFloat() < .3f + mecha.calor) materia.echar(CX + en(-7, 7), TOPE - 6 + en(-7, 4), oro); if (mecha.calienta(toca, fase <= TOMADO ? dt : 0)) { echar(oro, CX - 8, TOPE - 16, CX + 8, TOPE - 4, 60); lleva = false; fase(LISTO); }
        boolean arde = fase == LISTO || fase == ESPERA || fase == ACEPTADO || no("lugar") && reloj < 1.6f; if (arde) llama(fase == ACEPTADO ? 21 : 13, fase == ACEPTADO ? 5 : 3, no("lugar") ? Math.min(1, reloj * 1.2f) : 0, fase == ACEPTADO ? grande : chica);
        if (fase == ACEPTADO) { if (r.nextInt(9) == 0) materia.echar(CX + en(-26, 26), TOPE - en(4, 26), mota); if (materia.contar(fria) < 260 && r.nextInt(3) == 0) { boolean izq = r.nextInt(5) < 3; materia.echar(izq ? CX - ANCHO : CX + ANCHO - 1, TOPE, tibia); } }
        if (no("materiales") && reloj < 1.5f && r.nextInt(2) == 0) materia.echar(CX + en(-3, 3), TOPE - 7, humo); if (no("mala") && reloj < 2) { llama(Math.round(17 * (1 - reloj / 2)) + 1, 4, 0, negra); materia.echar(r.nextBoolean() ? CX - ANCHO : CX + ANCHO - 1, TOPE + en(0, 6), cae); }
        if (fase == QUIETO && fria != 0 && materia.contar(fria) > 0) todo(fria, gris, .1f);
    }
    /** El cuerpo de la llama: una gota que se mece, con el centro claro. El viento la acuesta. */
    private void llama(int alto, float ancho, float viento, byte m) { for (int j = 0; j < alto; j++) { float q = j / (float) alto, w = ancho * (float) Math.sin(Math.PI * Math.pow(q * .9f + .1f, .55)), c = CX + (float) Math.sin(u.hora * 9 - j * .35f) * 1.6f * q + viento * j * 1.7f; int fila = TOPE - 5 - Math.round(j * (1 - viento * .55f)); for (int k = Math.round(c - w); k <= Math.round(c + w); k++) if (r.nextInt(3) > 0) materia.echar(k, fila, m != negra && Math.abs(k - c) < w * .45f && q < .6f ? oro : m); } }
    void cosas(List<Cosa> l) {
        float s = no("mala") && reloj < 1.6f ? (float) Math.sin(reloj * 50) * 2 : 0; plato.matriz = Mate.cadena(u.lugarPlano(x + CX, y + PIE + 8, -36), Mate.girar(0, 9), Mate.girar(1, -8)); l.add(plato); vela.matriz = Mate.cadena(u.lugarPlano(x + CX + s, y + PIE, -24), Mate.girar(0, 6), Mate.girar(1, -4)); vela.tinte = no("materiales") ? 0x90707070 : no("mala") ? 0xa0201828 : 0; l.add(vela);
        pajuela.visible = fase <= TOMADO; pajuela.matriz = Mate.cadena(u.lugarPlano(x + dx, y + dy, 60), Mate.girar(1, -16), Mate.girar(2, -32)); l.add(pajuela);
    }
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "muro", .52f, 0); for (int s = 0; s < 2; s++) { l.teja(x + (s == 0 ? 4 : AN - 20), y, 16, AL, "muro", .72f, 0); l.teja(x + (s == 0 ? 2 : AN - 22), y, 20, 8, "oro", .8f, 0); } l.caja(x + CX - 40, y + 10, 80, AL - 24, 0x70201408); l.borde(x + CX - 41, y + 9, 82, AL - 22, 0xffa87420, 0xff5a3a0c); l.teja(x, y + AL - 14, AN, 14, "tabla", .8f, 0); l.caja(x, y + AL - 14, AN, 1, 0xffb08050); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == QUIETO ? "Elige las palabras de tu voto." : fase == TOMADO ? "Acerca la llama a la mecha y sostenla." : fase == LISTO ? "Prendió. Si dudas, apágala." : fase == ESPERA ? "La llama escucha…" : fase == ACEPTADO ? "Tu voto está dicho. Arderá a tu lado hasta el amanecer." : razon.equals("materiales") ? "Falta cera para este voto." : razon.equals("mala") ? "Tu senda apaga lo que promete." : "Aquí el viento no la deja.";
        dice(l, x, y, an, t); casillas(l, x, al > 130 ? y + 46 : y + 34, an, DIBUJOS, NOMBRES, palabra); if (fase == LISTO) u.botonDe(l, x, y + al - 21, an, "Apagar", 0); else if (fase == ACEPTADO) u.botonDe(l, x, y + al - 21, an, "Otro voto", 0);
    }
}
