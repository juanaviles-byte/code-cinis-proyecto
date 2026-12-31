package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;

/** Baluarte del Temple: presiono sobre las grietas y se llenan de oro de abajo hacia arriba. Después elijo cómo soltará su fuerza. */
final class EscudoBloques extends Artefacto {
    private static final int CX = 104, Y0 = 9, PUNTA = 129; private static final float[][] GRIETAS = {{104, 128, 101, 112, 107, 98, 103, 86}, {103, 86, 90, 74, 86, 62, 72, 52, 70, 38, 62, 28}, {103, 86, 118, 72, 121, 58, 135, 48, 136, 34, 146, 24}, {103, 86, 100, 66, 108, 50, 103, 34, 109, 20}, {86, 62, 74, 66, 66, 62}, {121, 58, 134, 66, 143, 62}};
    private final int[] hueco; private int cuantas; private final Cosa escudo; private int modo = -1; private boolean aprieta; private float dx, dy, calma; private int paso; private int[] hondas; private final Pulso pulso = new Pulso(1.1f); private final byte oro, firme, vivo, plomo, hiel, golpe, polvo, piedra; private float destapa;
    static int medio(int y) { return y < 74 ? 50 : Math.max(3, Math.round(50 * (float) Math.sqrt(Math.max(0, 1 - Math.pow((y - 74) / 56.0, 1.7))))); }
    private static String de(Interfaz u) { return u.clase.gesto.equals("escudo") ? u.clase.id : "baluarte_del_temple"; } private boolean oro() { return de(u).equals("baluarte_del_temple"); } private String el() { return oro() ? "oro" : "metal"; }
    EscudoBloques(Interfaz u) throws IOException {
        super(u, de(u), "escudo"); oro = de("oro"); firme = de("oro_firme"); vivo = de("oro_vivo"); plomo = de("plomo"); hiel = de("hiel"); golpe = de("golpe_oro"); polvo = de("polvo_oro"); piedra = de("polvo_piedra"); Pintor p = u.clase.pintor;
        Forma f = new Forma(); for (int y = Y0; y < PUNTA; y += 8) { int w = medio(y + 4), h = Math.min(8, PUNTA - y); pieza(f, -w, -(y + h - 70), -5, 2 * w, h, 10, p.de("piedra"), false); int v = Math.max(5, w - medio(Math.min(PUNTA, y + 12)) + 5); if (v > w || y + 8 >= PUNTA) v = w + 2; for (int s = -1; s <= 1; s += 2) pieza(f, s < 0 ? -w - 2 : w + 2 - v, -(y + h - 70), -7, v, h, 15, p.de("oro"), false); }
        pieza(f, -52, 57, -7, 104, 7, 15, p.de("oro"), false); f.listo(); escudo = new Cosa(f, Cosa.INTERFAZ);
        materia.llenar(0, 0, AN - 1, AL - 1, PARED); hueco = new int[AN * AL]; for (float[] g : GRIETAS) for (int k = 0; k + 3 < g.length; k += 2) { int n = (int) Math.ceil(Math.hypot(g[k + 2] - g[k], g[k + 3] - g[k + 1])); for (int i = 0; i <= n; i++) { int a = Math.round(g[k] + (g[k + 2] - g[k]) * i / n), b = Math.round(g[k + 1] + (g[k + 3] - g[k + 1]) * i / n), w = 2 + (Pintor.az(a / 3, b / 3, 17) > .6f ? 1 : 0); for (int d = -w; d <= w; d++) for (int e = -1; e <= 1; e++) if (b + e < PUNTA - 2 && Math.abs(d) + Math.abs(e) <= w) abre(a + d, b + e); } }
        hondas = new int[cuantas]; for (int i = 0, k = 0; i < hueco.length; i++) if (hueco[i] == 1) hondas[k++] = i;
    }
    private void abre(int x, int y) { int i = y * AN + x; if (hueco[i] == 0) { hueco[i] = 1; cuantas++; materia.poner(x, y, NADA); } }
    String huella() { return fase + " " + modo + " " + Math.round(lleno() * 10); } boolean tocando() { return aprieta; } byte[] datos() { return new byte[] {(byte) modo}; }
    private float lleno() { return (materia.contar(oro) + materia.contar(firme) + materia.contar(vivo)) / (float) cuantas; }
    void casilla(int i) { if (fase > TOMADO) return; modo = modo == i ? -1 : i; u.cambio(); } void boton(int i) { if (fase == ESPERA || fase == NIEGA) return; todo(firme, oro); todo(vivo, oro); destapa = 2.4f; fase(QUIETO); }
    boolean abajo(float x, float y) { if (fase > TOMADO || destapa > 0 || y < Y0 || Math.abs(x - CX) > medio((int) y) + 6) return false; aprieta = true; dx = x; dy = y; if (fase == QUIETO) fase(TOMADO); return true; } void mueve(float x, float y) { dx = x; dy = y; } void arriba() { aprieta = false; } void dos(float abre, float gira) { aprieta = false; }
    void acepta() { u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("brasa_viva", 0), 12); }
    void rechaza() { if (razon.equals("materiales")) todo(firme, plomo); else if (razon.equals("mala")) todo(firme, hiel); else { todo(firme, oro); tiembla = 1.4f; } destapa = 3; }
    void vuelve() { for (byte m : new byte[] {oro, firme, vivo, plomo, hiel}) todo(m, NADA); destapa = 0; tapa(); fase(QUIETO); }
    /** El fondo de la punta se abre para que el metal se cuele, y se cierra al terminar. */
    private void abrePunta() { for (int y = PUNTA - 4; y < AL; y++) for (int x = CX - 2; x <= CX + 2; x++) if (materia.que(x, y) == PARED) materia.poner(x, y, NADA); } private void tapa() { for (int y = PUNTA - 4; y < AL; y++) for (int x = CX - 2; x <= CX + 2; x++) if (hueco[y * AN + x] == 0) materia.poner(x, y, PARED); }
    void vive(float dt) {
        pulso.anda(dt); int q20 = Math.round(lleno() * 20); if (q20 != paso) { paso = q20; u.cambio(); } if (destapa > 0) { destapa -= dt; abrePunta(); for (byte m : new byte[] {oro, plomo, hiel}) materia.sacar(m, 12, CX - 3, AL - 6, CX + 3, AL - 1); todo(oro, NADA, .012f); if (destapa <= 0) { todo(oro, NADA); tapa(); } }
        if (aprieta && fase == TOMADO) { int n = 3 + Math.round(6 * pulso.fuerza()); for (int k = 0; k < 90 && n > 0; k++) { int a = Math.round(dx) + en(-13, 13), b = Math.round(dy) + en(-13, 13); if (a >= 0 && b >= 0 && a < AN && b < AL && hueco[b * AN + a] == 1 && materia.echar(a, b, oro)) n--; } }
        if (fase == TOMADO) { float q = lleno(); if (q > .86f && q < 1) for (int i = 0, n = 5; i < hueco.length && n > 0; i++) if (hueco[i] == 1 && materia.que(i % AN, i / AN) == NADA) { materia.poner(i % AN, i / AN, oro); n--; } calma = q >= .995f && modo >= 0 && !aprieta ? calma + dt : 0; if (calma > .3f) { todo(oro, firme); calma = 0; fase(LISTO); } }
        if (fase == ACEPTADO || fase == LISTO) { todo(vivo, firme, .2f); if (fase == ACEPTADO) { float q = reloj * 34 % 190; if (modo == 0) { for (int k = 0; k < 220; k++) { double a = r.nextDouble() * 6.283; int gx = Math.round(CX + (float) Math.cos(a) * q * .75f), gy = Math.round(66 + (float) Math.sin(a) * q * .75f); if (materia.que(gx, gy) == firme) materia.poner(gx, gy, vivo); } } else { int fy = Math.round(130 - q); for (int k = 0; k < 220; k++) { int gx = en(50, 158), gy = fy + en(-3, 3); if (materia.que(gx, gy) == firme) materia.poner(gx, gy, vivo); } } } }
    }
    void cosas(List<Cosa> l) { float p = aprieta && fase == TOMADO ? pulso.fuerza() : 0; escudo.matriz = Mate.cadena(u.lugarPlano(x + CX + sacude(), y + 70, -18), Mate.girar(0, 3), Mate.girar(1, -4), Mate.escalar(1 + .012f * p, 1 + .012f * p, 1)); escudo.tinte = no("mala") ? 0x70180c14 : no("materiales") ? 0x50505050 : 0; l.add(escudo); }
    /** Una grieta sin oro se ve honda. */
    @Override void pintarMateria() { super.pintarMateria(); for (int i : hondas) if (px[i] == 0) px[i] = i % AN % 3 == 0 ? 0xff060406 : 0xff0e0a0e; }
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "muro", .7f, 0); for (int s = 0; s < 2; s++) { int a = x + (s == 0 ? 8 : AN - 24); l.teja(a, y, 16, AL, "muro_veta", .8f, 0); l.caja(a - 1, y, 1, AL, 0xff08070a); l.caja(a + 16, y, 1, AL, 0xff08070a); } l.caja(x + 40, y + 6, 128, AL - 12, 0x50000000); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        float q = lleno(); String t = destapa > 0 && fase != NIEGA ? "El " + el() + " se va. Nada se gastó." : fase <= TOMADO ? q < .86f ? "Presiona las grietas hasta llenarlas de " + el() + "." : "Elige cómo soltará su fuerza." : fase == LISTO ? "Listo. Si dudas, vacíalo." : fase == ESPERA ? "El escudo escucha…" : fase == ACEPTADO ? "Hecho. Tu escudo guarda esas vetas." : razon.equals("materiales") ? "Falta " + el() + ": se volvió plomo." : razon.equals("mala") ? "Tu senda pudre el " + el() + "." : "Aquí el " + el() + " no agarra.";
        dice(l, x, y, an, t); int b = al > 130 ? y + 40 : y + 24; l.barra(x + 4, b, an - 8, Math.min(1, q), oro() ? 0xfff0ac24 : 0xffa4aeba); casillas(l, x, b + 11, an, new String[] {"e_onda", "e_cupula"}, new String[] {"Onda", "Guarda"}, new boolean[] {modo == 0, modo == 1}); if (q > .02f && destapa <= 0 && fase != ESPERA && fase != NIEGA) u.botonDe(l, x, y + al - 21, an, fase == ACEPTADO ? "Otra vez" : "Vaciar", 0);
    }
}
