package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Alquimista Errante: bajo un frasco, lo llevo a otro lugar y los demás se corren para dejarle espacio. El líquido chapotea adentro. Cerrar la hebilla confirma el orden. */
final class CinturonBloques extends Artefacto {
    private static final int N = 4, ALTO = 33, BAJO = 90, X0 = 26, PASO = 40; private static final int[] TONO = {0xff58c832, 0xff2f7ae0, 0xfff2c230, 0xffe83a4a};
    private final Cuerpo[] f = new Cuerpo[N]; private final int[] orden = {0, 1, 2, 3}, cabe = new int[N]; private final float[] fx = new float[N], fy = new float[N], ang = new float[N], giro = new float[N]; private final byte[] liq = new byte[N], aire = new byte[N]; private final byte turbio, poso; private int toma = -1, dedo = -1; private boolean cerrado; private float dx, pin = -55; private final Cosa correa, hebilla, aguja;
    CinturonBloques(Interfaz u) throws IOException {
        super(u, "alquimista_errante", "cinturon"); turbio = de("turbio"); poso = de("poso"); Pintor p = u.clase.pintor; materia.llenar(0, 137, AN - 1, AL - 1, PARED);
        for (int k = 0; k < N; k++) { liq[k] = de("brebaje" + k); aire[k] = de("aliento" + k); f[k] = frasco(k); int n = 0; for (byte b : f[k].forma) if (b == Cuerpo.DENTRO) n++; cabe[k] = Math.round(n * .72f); fx[k] = X0 + k * PASO; fy[k] = ALTO; materia.mover(f[k], fx[k], fy[k], 0); materia.llenar(f[k], liq[k], cabe[k]); }
        Forma g = new Forma(); pieza(g, -104, -9, -3, 208, 18, 5, p.de("cuero"), false); pieza(g, -104, 9, -3, 208, 2, 6, p.de("tronco"), false); pieza(g, -104, -11, -3, 208, 2, 6, p.de("tronco"), false); for (int k = 0; k < N; k++) pieza(g, X0 + k * PASO - 104 - 9, -13, 0, 18, 26, 5, p.de("tronco"), false); for (int i = 0; i < 26; i++) pieza(g, -101 + i * 8, 6, 2, 4, 1, 1, p.de("manta"), false); g.listo(); correa = new Cosa(g, Cosa.INTERFAZ);
        g = new Forma(); pieza(g, -16, 12, 0, 32, 5, 7, p.de("cobre"), false); pieza(g, -16, -17, 0, 32, 5, 7, p.de("cobre"), false); pieza(g, -16, -12, 0, 5, 24, 7, p.de("cobre"), false); pieza(g, 11, -12, 0, 5, 24, 7, p.de("cobre"), false); g.listo(); hebilla = new Cosa(g, Cosa.INTERFAZ); g = new Forma(); pieza(g, -26, -2, 0, 28, 4, 4, p.de("cobre"), false); g.listo(); aguja = new Cosa(g, Cosa.INTERFAZ);
    }
    /** Cuatro vidrios distintos, para reconocerlos también sin el color. Se cuelgan del cuello. */
    private static float medio(int k, int y) { if (y < 13) return 3.5f; switch (k) { case 0: return y < 16 ? 3.5f + (y - 12) * 2.2f : (float) Math.sqrt(Math.max(9, 169 - (y - 28) * (y - 28))); case 1: return y < 16 ? 3.5f + (y - 12) : 8; case 2: return Math.min(13, 3.5f + (y - 12) * .38f); default: return y < 16 ? 3.5f + (y - 12) * 1.9f : 11; } }
    private static Cuerpo frasco(int k) {
        Cuerpo c = new Cuerpo(30, 46); c.ejeY = 5; for (int y = 0; y < 46; y++) for (int x = 0; x < 30; x++) { float q = Math.abs(x + .5f - 15), d = medio(k, y); int i = y * 30 + x; if (y < 5) { if (q < 4) { c.forma[i] = Cuerpo.PARED; c.imagen[i] = y == 0 ? 0xffe8c890 : x < 14 ? 0xffc89a5a : 0xff946838; } continue; }
            if (y < 42 && q < d) { c.forma[i] = Cuerpo.DENTRO; c.imagen[i] = y > 16 && y < 38 && x == (int) (15 - d) + 2 ? 0xb0ffffff : y > 22 && y < 32 && x == (int) (15 - d) + 3 ? 0x60ffffff : 0x1ccfe0ea; } else if (y < 44 && q < d + 2 || y >= 42 && y < 44 && q < medio(k, 41) + 2) { c.forma[i] = Cuerpo.PARED; c.imagen[i] = y >= 43 || q >= d + 1 ? 0xff1c2434 : x < 15 ? 0xffcfe0ea : 0xff8fa8ba; if (y >= 7 && y < 11) c.imagen[i] = x < 15 ? 0xff8c5a30 : 0xff5a321a; } } return c;
    }
    String huella() { return fase + " " + Arrays.toString(orden).replace(" ", ""); } boolean tocando() { return toma >= 0; } byte[] datos() { byte[] b = new byte[N]; for (int i = 0; i < N; i++) b[i] = (byte) orden[i]; return b; }
    private int lugar(int k) { for (int i = 0; i < N; i++) if (orden[i] == k) return i; return 0; }
    private void cierra(boolean si) { cerrado = si; if (si) fase(LISTO); else fase(TOMADO); } void boton(int i) { if (fase == ESPERA || fase == NIEGA || toma >= 0) return; cierra(!cerrado); }
    boolean abajo(float x, float y) { if (fase == ESPERA || fase == NIEGA) return false; if (x > 166 && y < 62) { boton(0); return true; } if (cerrado) return false; int i = Math.round((x - X0) / PASO); if (i < 0 || i >= N || y < 16 || y > 82 || Math.abs(x - X0 - i * PASO) > 19) return false; toma = orden[i]; dx = x; fase(TOMADO); return true; }
    void mueve(float x, float y) { if (toma < 0) return; dx = x; if (fy[toma] < BAJO - 8) return; int a = lugar(toma), b = Math.max(0, Math.min(N - 1, Math.round((x - X0) / PASO))); while (a != b) { int s = b > a ? 1 : -1; orden[a] = orden[a + s]; orden[a + s] = toma; a += s; u.cambio(); } }
    void arriba() { toma = -1; u.cambio(); } void dos(float abre, float gira) { arriba(); }
    void rechaza() { if (razon.equals("materiales")) materia.cambiar(liq[orden[0]], poso, 0, 0, AN - 1, AL - 1); else if (razon.equals("mala")) for (byte m : liq) todo(m, turbio, .8f); else tiembla = 1.3f; }
    void vuelve() { for (int k = 0; k < N; k++) { for (byte m : new byte[] {turbio, poso, liq[k]}) materia.sacar(m, 2000, Math.round(fx[k]) - 15, 0, Math.round(fx[k]) + 15, 100); materia.llenar(f[k], liq[k], cabe[k]); } cerrado = false; fase(TOMADO); }
    void vive(float dt) {
        for (int k = 0; k < N; k++) {
            float ax = fx[k], tx = X0 + lugar(k) * PASO, ty = ALTO, v = 260 * dt; if (k == toma) { ty = BAJO; if (fy[k] > BAJO - 8) tx = Mate.topar(dx, 18, 190); else tx = fx[k]; } else if (fy[k] > ALTO + 1 && Math.abs(fx[k] - tx) > 1) ty = BAJO;
            fx[k] += Mate.topar((tx - fx[k]) * Math.min(1, dt * 14), -v, v); if (Math.abs(tx - fx[k]) < .4f) fx[k] = tx; fy[k] += Mate.topar((ty - fy[k]) * Math.min(1, dt * 14), -v, v); if (Math.abs(ty - fy[k]) < .4f) fy[k] = ty;
            giro[k] += ((fx[k] - ax) / Math.max(.001f, dt) * .9f - ang[k] * 60 - giro[k] * 5) * dt; ang[k] = Mate.topar(ang[k] + giro[k] * dt * 6, -26, 26); if (Math.abs(ang[k]) < .5f && Math.abs(giro[k]) < 1) ang[k] = 0; float t = no("lugar") && reloj < 1.4f ? 9 * (float) Math.sin(reloj * 24 + k * 2) * (1 - reloj / 1.4f) : 0; materia.mover(f[k], Math.round(fx[k]), Math.round(fy[k]), Math.round(ang[k] + t));
        }
        if (fase == ACEPTADO && reloj < 3) for (int i = 0; i < N; i++) if (reloj > i * .35f && r.nextInt(3) == 0) materia.echar(X0 + i * PASO + en(-4, 4), ALTO - 7, aire[orden[i]]); if (no("mala") && reloj < 1.8f && r.nextInt(3) == 0) materia.echar(X0 + r.nextInt(N) * PASO + en(-4, 4), ALTO - 7, de("humo"));
        for (byte m : liq) materia.sacar(m, 1, 0, 130, AN - 1, 136); materia.sacar(turbio, 1, 0, 130, AN - 1, 136); // lo que se derrama no se queda
        if (no("lugar")) cerrado = false; float meta = cerrado ? 0 : -55; pin += (meta - pin) * (1 - (float) Math.exp(-dt * 11));
    }
    void cosas(List<Cosa> l) {
        float[] g = Mate.girar(0, 7); correa.matriz = Mate.cadena(u.lugarPlano(x + 104, y + 22, -20), g); l.add(correa); float s = sacude(); hebilla.matriz = Mate.cadena(u.lugarPlano(x + 186 + s, y + 23, 6), Mate.girar(0, 9), Mate.girar(1, -12)); hebilla.encanto = fase == ACEPTADO ? 1 : 0; l.add(hebilla); aguja.matriz = Mate.cadena(u.lugarPlano(x + 200 + s, y + 23, 20), Mate.girar(1, -12), Mate.girar(2, pin)); l.add(aguja);
    }
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "lona", .55f, 0); for (int k = 0; k < 4; k++) { l.teja(x + 6 + k * 60, y, 10, AL, "lona_franja", .5f, 0); } l.teja(x, y + 124, AN, 16, "madera", .8f, 0); l.caja(x, y + 124, AN, 1, 0xffb08050); for (int k = 0; k < N; k++) l.caja(x + X0 + k * PASO - 15, y + 78, 30, 2, 0x60000000); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = toma >= 0 ? "Llévalo a su lugar." : cerrado && fase == LISTO ? "Cerrado. Si dudas, ábrelo." : fase == ESPERA ? "El cinturón escucha…" : fase == ACEPTADO ? "Hecho: saldrán en este orden." : fase == NIEGA ? razon.equals("materiales") ? "Ese frasco está vacío." : razon.equals("mala") ? "Tu senda enturbia todo." : "Aquí no puedes cambiarlo." : fase == QUIETO ? "Toma un frasco y cámbialo de lugar." : "Cierra la hebilla cuando esté.";
        dice(l, x, y, an, t); int p = Math.min(28, an / N), b = al > 130 ? y + 54 : y + 44, a = x + (an - p * N) / 2; l.texto(x + 1, b - 12, "Primero:", Interfaz.TINTA, false, false); int[] q = l.pintor.cuadro("frasco", 0); for (int i = 0; i < N; i++) { l.casilla(a + i * p, b, p, 26, u.clase.panel); if (i == 0) l.borde(a, b, p, 26, -1, -1); MezclaBloques.matraz(l, a + i * p + (p - 16) / 2, b + 5, TONO[orden[i]], q); }
        if (fase != ESPERA && fase != NIEGA && toma < 0) u.botonDe(l, x, y + al - 21, an, cerrado ? "Abrir hebilla" : "Cerrar hebilla", 0);
    }
}
