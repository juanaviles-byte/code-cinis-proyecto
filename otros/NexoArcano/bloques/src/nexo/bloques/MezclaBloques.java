package nexo.bloques;

import java.io.IOException;
import nexo.materia.*;
import nexo.motor.Mate;
import nexo.motor.Mezcla;

/** Gran Alquimista: elijo dos frascos, los vierto en el caldero y remuevo. Los líquidos caen, llenan y se mezclan donde se tocan; el resultado lo decide el juego con «verter». */
final class MezclaBloques extends Gesto {
    private static final int ELIGE = 0, VIERTE = 1, REMUEVE = 2, ESPERA = 3, SUBE = 4, LISTO = 5, DEVUELVE = 6, NIEGA = 7;
    private static final int AN = 208, AL = 140, CARGA = 430, X0 = 80, X1 = 127, Y0 = 74, Y1 = 109, CX = 104, ARRIBA = 42, FUERA = -26;
    private final byte[] liq = new byte[4]; private byte mez, aura; private final byte gris, vapor, humo; private final Cuerpo[] f = {frasco(), frasco()}; private final Cuerpo nuevo = frasco(), cuchara = cuchara();
    private final int[] sel = {-1, -1}, cual = {-1, -1}; private final boolean[] quiere = new boolean[2], real = new boolean[2]; private final float[] va = new float[2], ang = new float[2];
    private int fase; /** Casi vacío, termina de vaciarse solo. */ private final boolean[] solo = new boolean[2]; private float reloj, tira, x0, listo, revuelto, cuX = CX, cuY = -8, dX = CX, dY = 92, ny = FUERA, pasos, giro; private int dedo = -1; private boolean movio, remueve, pedido, llego, dijo; private String razon = "";

    MezclaBloques(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/gran_alquimista.txt")); ventana(AN, AL, t); for (int i = 0; i < 4; i++) liq[i] = t.de("sustancia" + i); gris = t.de("polvo_gris"); vapor = t.de("vapor"); humo = t.de("humo"); construir(t);
    }
    /** Medio caldero, visto por dentro, sobre la leña encendida. */
    private void construir(Materiales t) {
        int[] piso = u.clase.pintor.cuadro("plancha_cobre", 0); byte p = Materiales.PARED; for (int y = 132; y < AL; y++) for (int x = 0; x < AN; x++) materia.pintar(x, y, p, Lienzo.tono(piso[(y - 132 & 15) * 16 + (x & 15)], .72f));
        for (int y = 68; y < 122; y++) for (int x = 70; x < 138; x++) { boolean borde = y < 74 && (x >= 70 && x < X0 || x > X1 && x < 138), lado = y >= 74 && y <= Y1 && (x >= 72 && x < X0 || x > X1 && x < 136), fondo = y > Y1 && y < 116 && x >= 72 + (y - Y1) && x < 136 - (y - Y1), pata = y >= 116 && (x >= 80 && x < 86 || x >= 122 && x < 128); if (!borde && !lado && !fondo && !pata) continue;
            int c = y == 68 || x == 72 && lado ? 0xff74747f : borde && y == 73 || y == 115 || x == 135 || pata && (x == 85 || x == 127) ? 0xff1a1a20 : y >= 84 && y < 87 ? y == 84 ? 0xffeaa97e : y == 85 ? 0xffc8764a : 0xff8a4e2e : Pintor.az(x / 2, y / 2, 31) > .55f ? 0xff44444f : 0xff363640; if (x == X0 - 1 || x == X1 + 1 || y == Y1 + 1 && x >= X0 && x <= X1) c = 0xff24242c; materia.pintar(x, y, p, c); }
        int[] corteza = {0xff3a2412, 0xff4e3420, 0xff63452c, 0xff2a1a0e}; for (int k = 0; k < 3; k++) for (int j = 0; j < 5; j++) for (int i = 0; i < 26; i++) { int x = (k == 0 ? 80 : k == 1 ? 102 : 91) + i, y = (k == 2 ? 122 : 127) + j; if ((i == 0 || i == 25) && (j == 0 || j == 4)) continue; materia.pintar(x, y, p, i > 22 ? j == 2 ? 0xff8a5e38 : 0xffa87c4c : corteza[(int) (Pintor.az(i / 4, j + k * 7, 37) * 4)]); }
        byte r = t.de("rescoldo"), ceniza = t.de("ceniza"); for (int x = 82; x < 127; x++) { if (Pintor.az(x, 1, 41) > .35f) materia.poner(x, x > 91 && x < 116 ? 122 : 127, r); if (Pintor.az(x, 2, 41) > .6f) materia.poner(x, 130, r); } for (int x = 70; x < 140; x++) if (Pintor.az(x, 3, 41) > .3f) materia.echar(x, 131, ceniza);
    }
    /** Matraz de vidrio: cuello angosto, cuerpo ancho y dos cuadritos de pared para que nada se filtre. */
    private static Cuerpo frasco() {
        Cuerpo c = new Cuerpo(30, 42); c.ejeY = 24; for (int y = 0; y < 42; y++) { float d = y < 14 ? 4 : y < 37 ? 4 + (y - 13) * 9f / 23 : 13 - (y - 36) * .7f; for (int x = 0; x < 30; x++) { float q = Math.abs(x + .5f - 15); int i = y * 30 + x; if (y < 40 && q < d) { c.forma[i] = Cuerpo.DENTRO; c.imagen[i] = velo(x, y, d); } else if (q < (y < 2 ? 7 : y >= 40 ? 14 : d + 2)) { c.forma[i] = Cuerpo.PARED; c.imagen[i] = y < 2 ? y == 0 ? 0xffe8f2f8 : 0xff9db4c4 : y == 41 || q >= d + 1 ? 0xff2b3c58 : x < 15 ? 0xffcfe0ea : 0xff8fa8ba; } } } return c;
    }
    private static int velo(int x, int y, float d) { return y > 15 && x == (int) (15 - d) + 2 && y < 36 ? 0xb0ffffff : y > 24 && x == (int) (15 - d) + 3 && y < 33 ? 0x60ffffff : 0x1ccfe0ea; }
    /** Mientras el frasco entra o sale, su líquido es solo dibujo: así no se pierde nada fuera de la ventana. */
    private void pinta(Cuerpo c, int color, float n) { int base = 39 - Math.round(24 * n); for (int y = 0; y < 42; y++) { float d = y < 14 ? 4 : y < 37 ? 4 + (y - 13) * 9f / 23 : 13 - (y - 36) * .7f; for (int x = 0; x < 30; x++) { int i = y * 30 + x; if (c.forma[i] != Cuerpo.DENTRO) continue; int v = velo(x, y, d); c.imagen[i] = color != 0 && n > 0 && y > base ? (v >>> 24 > 80 ? Pintor.mezcla(color, -1, .5f) : y == base + 1 ? Pintor.mezcla(color, -1, .4f) : color) | 0xff000000 : v; } } }
    private static Cuerpo cuchara() { Cuerpo c = new Cuerpo(11, 74); c.ejeY = 69; for (int y = 0; y < 74; y++) for (int x = 0; x < 11; x++) { boolean palo = x >= 4 && x < 7 && y < 66, pala = y >= 65 && (y < 73 ? x >= 1 && x < 10 : x >= 3 && x < 8); if (!palo && !pala) continue; int i = y * 11 + x; c.forma[i] = Cuerpo.PARED; c.imagen[i] = pala ? y == 65 || x == 1 ? 0xfff0b88e : x == 9 || y == 73 ? 0xff6e3a22 : 0xffc8764a : x == 4 ? 0xff8a5e38 : x == 5 ? 0xff6e4828 : 0xff3a2412; } return c; }

    
    void entrar() { fase = ELIGE; }
    boolean ocupado() { return fase == ESPERA || fase == SUBE; } String huella() { return fase + " " + sel[0] + sel[1]; }
    private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    private int junta() { return Mezcla.junta(sel[0], sel[1]) | 0xff000000; }

    // ---- lo que hago con las manos ----
    void casilla(int i) {
        if (i > 3) return; if (fase == VIERTE && !toco() && (i == sel[0] || i == sel[1])) { int otro = i == sel[0] ? 1 : 0, k = 1 - otro; suelta(k); if (k == 0) { fase(ELIGE); } fase(ELIGE); return; } if (fase != ELIGE) return;
        if (sel[0] == i) suelta(0); else if (sel[1] == i) suelta(1); else { int k = sel[0] < 0 ? 0 : 1; if (sel[k] >= 0) return; sel[k] = i; quiere[k] = true; } u.cambio(); if (sel[0] >= 0 && sel[1] >= 0) { String n = Math.min(sel[0], sel[1]) + "" + Math.max(sel[0], sel[1]); mez = materia.tabla.de("mezcla" + n); aura = materia.tabla.de("aura" + n); fase(VIERTE); sinPulso = u.inclinada; }
    }
    private float sinPulso; private void suelta(int k) { sel[k] = -1; quiere[k] = false; }
    private boolean toco() { return dentro(liq[sel[0]]) + dentro(liq[sel[1]]) + dentro(mez) > 0; }
    private int dentro(byte m) { return m == 0 ? 0 : materia.contar(m, X0, 68, X1, Y1); }
    void boton(int i) { if (fase == LISTO) { fase(ELIGE); suelta(0); suelta(1); } else if (fase == ELIGE) { suelta(0); suelta(1); u.cambio(); } else if (fase == VIERTE || fase == REMUEVE) { quiere[0] = quiere[1] = true; fase(DEVUELVE); } }
    boolean abajo(float x, float y) { movio = false; x0 = x; tira = 0; if (fase == VIERTE) { dedo = x < CX ? 0 : 1; return true; } if (fase == REMUEVE) { remueve = true; mueve(x, y); return true; } return false; }
    void mueve(float x, float y) { if (fase == VIERTE && dedo >= 0) tira = (x - x0) * (dedo == 0 ? 1 : -1); if (remueve) { dX = Mate.topar(x, 87, 121); dY = Mate.topar(y + 6, 92, 105); } }
    void arriba() { dedo = -1; tira = 0; remueve = false; }
    void dos(float abre, float gira) { arriba(); }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }

    // ---- cada cuadro ----
    void actualizar(float dt) {
        reloj += dt; float cuadros = dt * 60; for (int k = 0; k < 2; k++) mueveFrasco(k, dt);
        boolean conCuchara = fase == REMUEVE || fase == ESPERA || fase == NIEGA && !razon.equals("materiales"); if (fase == ESPERA || fase == NIEGA) { giro += dt * 8; dX = CX + 15 * (float) Math.cos(giro); dY = 98 + 6 * (float) Math.sin(giro); } mueveCuchara(conCuchara, cuadros);
        switch (fase) {
            case VIERTE: if (sel[0] >= 0 && !quiere[0] && !quiere[1] && va[0] <= 0 && va[1] <= 0) { fuga(); dX = CX; dY = 90; revuelto = 0; fase(REMUEVE); } break;
            case REMUEVE: { int m = dentro(mez), t = m + dentro(liq[sel[0]]) + dentro(liq[sel[1]]); listo = t == 0 ? 0 : m / (float) t; if (listo >= .78f && revuelto > 340) { fase(ESPERA); remueve = false; llego = false; giro = (float) Math.atan2(cuY - 98, cuX - CX); u.pedir("verter", new byte[] {(byte) sel[0], (byte) sel[1]}); } break; }
            case ESPERA: if (llego && reloj > .7f) { llego = false; if (dijo) { for (int k = 0; k < 2; k++) materia.cambiar(liq[sel[k]], mez, X0, 60, X1, Y1); pinta(nuevo, 0, 0); ny = FUERA; fase(SUBE); } else { if (razon.equals("materiales")) { for (int k = 0; k < 2; k++) materia.cambiar(liq[sel[k]], gris, X0, 60, X1, Y1); materia.cambiar(mez, gris, X0, 60, X1, Y1); } fase(NIEGA); } } break;
            case SUBE: sube(cuadros); break;
            case LISTO: if (az() < .35f) { double a = az() * 6.28; materia.echar(CX + (int) (Math.cos(a) * 20), ARRIBA + 4 + (int) (Math.sin(a) * 18), aura); } break;
            case NIEGA: niega(cuadros); break;
            case DEVUELVE: devuelve(); break;
            case ELIGE: if (nuevo.puesto) saleNuevo(cuadros); limpiaResto(); break;
        }
        pasos = Math.min(3, pasos + cuadros); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    private int dado = 77; private float az() { dado = dado * 1103515245 + 12345; return (dado >>> 8 & 0xffff) / 65536f; }
    private void mueveFrasco(int k, float dt) {
        int s = sel[k]; boolean dentro = quiere[k] && s >= 0 && (cual[k] == s || va[k] <= 0) && !nuevo.puesto; if (dentro && va[k] <= 0 && cual[k] != s) { cual[k] = s; } Cuerpo c = f[k]; if (dentro && va[k] <= 0 && !real[k]) pinta(c, fase == DEVUELVE ? 0 : Mezcla.color(s) | 0xff000000, 1);
        if (!dentro && real[k]) { int n = materia.dentroDe(c, liq[cual[k]]); float a = c.angulo; if (Math.abs(ang[k]) > 1) { ang[k] *= .8f; } else { ang[k] = 0; materia.quitar(c); pinta(c, Mezcla.color(cual[k]) | 0xff000000, n / (float) CARGA); real[k] = false; } }
        if (dentro) va[k] = Math.min(1, va[k] + dt * 2.6f); else if (!real[k]) va[k] = Math.max(0, va[k] - dt * 2.6f); if (va[k] <= 0) { if (c.puesto) materia.quitar(c); if (!dentro) cual[k] = -1; return; }
        if (va[k] >= 1 && !real[k] && dentro) { real[k] = true; pinta(c, 0, 0); materia.mover(c, k == 0 ? 66 : 142, ARRIBA, 0); materia.rehacer(c); if (fase != DEVUELVE) materia.llenar(c, liq[s], CARGA); }
        float meta = 0; if (!quiere[k]) solo[k] = false; if (real[k] && fase == VIERTE && quiere[k]) { float in = (k == 0 ? 1 : -1) * (u.inclinada - sinPulso); meta = Math.max(dedo == k ? Mate.topar(tira * 1.9f, 0, 126) : 0, Mate.topar((in - .10f) * 260, 0, 126)); if (ang[k] > 90 && materia.dentroDe(c, liq[s]) < CARGA * .4f) solo[k] = true; if (solo[k]) meta = 126; ang[k] += (meta - ang[k]) * (1 - (float) Math.exp(-dt * 7)); if (meta == 0 && ang[k] < .5f) ang[k] = 0; int queda = materia.dentroDe(c, liq[s]); if (queda < 26) quiere[k] = false; } else if (fase == DEVUELVE) ang[k] *= .85f;
        float e = 1 - (1 - va[k]) * (1 - va[k]); materia.mover(c, k == 0 ? 66 : 142, FUERA + (ARRIBA - FUERA) * e, Math.round(k == 0 ? ang[k] : -ang[k]));
    }
    private void mueveCuchara(boolean esta, float cuadros) {
        float tx = esta ? dX : CX, ty = esta ? dY : -8; if (!esta && !cuchara.puesto) return; float dx = tx - cuX, dy = ty - cuY, d = (float) Math.hypot(dx, dy), v = Math.min(1, 3.4f * cuadros / Math.max(.01f, d)); cuX += dx * v; cuY += dy * v; materia.mover(cuchara, cuX, cuY, Math.round((cuX - CX) * .55f)); float anda = d * v; if (cuY > 74 && fase == REMUEVE && remueve) revuelto += anda; if (cuY > 74 && anda > .3f) materia.revolver(Math.round(cuX), Math.round(cuY), 11, Math.round(anda * 11)); if (!esta && cuY <= -7) { materia.quitar(cuchara); cuY = -8; }
    }
    /** Lo que cayó afuera se vuelve vapor sobre el piso caliente. */
    private void fuga() { for (int k = 0; k < 2; k++) { byte m = liq[sel[k]]; materia.cambiar(m, vapor, 0, 0, X0 - 1, AL - 1); materia.cambiar(m, vapor, X1 + 1, 0, AN - 1, AL - 1); materia.cambiar(m, vapor, X0, 0, X1, 60); } materia.cambiar(mez, vapor, 0, 0, X0 - 1, AL - 1); materia.cambiar(mez, vapor, X1 + 1, 0, AN - 1, AL - 1); }
    private void sube(float cuadros) {
        if (cuchara.puesto) return; int hay = nuevo.puesto ? materia.dentroDe(nuevo, mez) : 0, afuera = dentro(mez) - hay;
        if (!nuevo.puesto && afuera > CARGA + 40) { materia.sacar(mez, Math.round(9 * cuadros), X0, 60, X1, Y1); for (int i = 0; i < 3; i++) materia.echar(X0 + 2 + (int) (az() * 44), 72, i == 0 ? aura : vapor); return; } // primero se concentra
        boolean lleno = hay >= CARGA * .92f || reloj > 6; float meta = lleno ? ARRIBA + 4 : 90; ny += Mate.topar(meta - ny, -1.3f * cuadros, 2.6f * cuadros); materia.mover(nuevo, CX, ny, 0);
        if (!lleno && ny > 74) { int n = Math.min(11, CARGA - hay); materia.sacar(mez, n, X0, 60, 88, Y1); materia.sacar(mez, n, 120, 60, X1, Y1); materia.llenar(nuevo, mez, n); }
        if (lleno) { materia.sacar(mez, 14, X0, Math.min(Y1, Math.round(ny) + 19), X1, Y1); if (Math.abs(ny - meta) < .5f && materia.contar(mez, X0, 74, X1, Y1) == 0) { u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("ambar", 0), 10); fase(LISTO); } }
    }
    private void saleNuevo(float cuadros) { if (ny > FUERA) { if (materia.dentroDe(nuevo, mez) > 0) { materia.quitar(nuevo); pinta(nuevo, materia.tabla.color(mez, 0), 1); } ny -= 3 * cuadros; materia.mover(nuevo, CX, ny, 0); } else { materia.quitar(nuevo); pinta(nuevo, 0, 0); } }
    private void limpiaResto() { if (materia.contar(gris) > 0) materia.sacar(gris, 9, X0, 60, X1, Y1); }
    /** Cada «no» se ve distinto: sin materiales, la mezcla muere en polvo gris; si aquí no se puede, el caldero hierve y la escupe. */
    private void niega(float cuadros) {
        if (razon.equals("materiales")) { if (reloj > 2.2f) { materia.sacar(gris, 8, X0, 60, X1, Y1); if (az() < .5f) materia.echar(X0 + 6 + (int) (az() * 36), 72, humo); if (materia.contar(gris) == 0) { suelta(0); suelta(1); listo = 0; fase(ELIGE); } } return; }
        if (reloj < 1.5f) { byte a = liq[sel[0]], b = liq[sel[1]]; if (dentro(mez) > .4f * (dentro(mez) + dentro(a) + dentro(b))) { materia.cambiar(mez, a, .02f, X0, 60, X1, Y1); materia.cambiar(mez, b, .02f, X0, 60, X1, Y1); } for (int i = 0; i < 4; i++) { byte m = i % 2 == 0 ? a : b; int x = X0 + 3 + (int) (az() * 42), y = 48 + (int) (az() * 24); if (materia.que(x, y) == 0 && materia.sacar(m, 1, X0, 60, X1, Y1) > 0) materia.echar(x, y, m); materia.echar(X0 + 2 + (int) (az() * 44), 70, vapor); } } else if (reloj > 2) { fuga(); revuelto = 200; fase(REMUEVE); }
    }
    /** Todo vuelve a sus frascos: nada se gastó. */
    private void devuelve() {
        if (reloj < .3f || !real[0] || !real[1]) return; byte a = liq[sel[0]], b = liq[sel[1]]; int[] hay = {materia.dentroDe(f[0], a), materia.dentroDe(f[1], b)}; int s = materia.sacar(mez, 8, X0, 66, X1, Y1) + materia.sacar(a, 6, X0, 66, X1, Y1) + materia.sacar(b, 6, X0, 66, X1, Y1); boolean vacio = s == 0;
        for (int k = 0; k < 2; k++) if (hay[k] < CARGA) materia.llenar(f[k], k == 0 ? a : b, Math.min(CARGA - hay[k], 11)); if (vacio && hay[0] >= CARGA - 14 && hay[1] >= CARGA - 14) { fuga(); suelta(0); suelta(1); listo = 0; fase(ELIGE); }
    }

    // ---- panel ----
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "ladrillo_hondo", .62f, 0); for (int k = 0; k < 2; k++) l.teja(x + (k == 0 ? 0 : AN - 16), y, 16, AL, "cobre_tubo", .55f, 0); for (int j = 68; j <= Y1; j++) l.caja(x + X0, y + j, 48, 1, Pintor.mezcla(0xff1e1e25, 0xff121217, (j - 68) / 42f)); l.caja(x + X0, y + 68, 48, 1, 0xff4e4e5a); l.caja(x + X0, y + 84, 48, 3, 0xff5a3220); }
    static void matraz(Lienzo l, int x, int y, int color, int[] q) { for (int i = 0; i < 256; i++) { int c = q[i]; if (c == 0) continue; if (c == 0xffff0001) c = color; else if (c == 0xffff0002) c = Pintor.mezcla(color, -1, .55f); else if (c == 0xffff0003) c = Lienzo.tono(color, .7f); l.punto(x + i % 16, y + i / 16, c); } }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == ELIGE ? "Elige dos frascos." : fase == VIERTE ? "Inclina cada frasco hacia el caldero." : fase == REMUEVE ? "Remueve en círculos." : fase == LISTO ? "Lista: una mezcla nueva." : fase == DEVUELVE ? "Todo vuelve a su frasco." : fase == NIEGA ? razon.equals("materiales") ? "Le falta algo a la mezcla." : "Aquí no quiere unirse." : "El caldero trabaja…"; int j = y + 1; for (String s : l.letra.partir(t, an - 4, false)) { l.texto(x + 1, j, s, Interfaz.TINTA, false, false); j += 10; }
        int[] q = l.pintor.cuadro("frasco", 0), v = l.pintor.cuadro("frasco_vacio", 0); int cx = x + an / 2, base = u.clase.panel, y1 = y + 24, y2 = al > 130 ? y + 66 : y + 56; for (int i = 0; i < 4; i++) { int px = cx - 58 + i * 29; boolean fuera = sel[0] == i || sel[1] == i; l.casilla(px, y1, 28, 28, base); matraz(l, px + 6, y1 + 6, Mezcla.color(i) | 0xff000000, fuera ? v : q); if (fuera) l.borde(px, y1, 28, 28, -1, -1); u.zona("casilla", i, px, y1, 28, 28); }
        int px = cx - 54; for (int k = 0; k < 2; k++) { l.casilla(px + k * 38, y2, 26, 26, base); if (sel[k] >= 0) matraz(l, px + k * 38 + 5, y2 + 5, Mezcla.color(sel[k]) | 0xff000000, q); } l.sprite(px + 24, y2 + 5, "mas", 0); l.sprite(px + 64, y2 + 5, "flecha", 0); l.casilla(px + 82, y2, 26, 26, base); if (fase == LISTO) matraz(l, px + 87, y2 + 5, junta(), q);
        if (fase == LISTO) u.botonDe(l, x, y + al - 21, an, "Otra mezcla", 0); else if ((fase == ELIGE || fase == VIERTE || fase == REMUEVE) && sel[0] >= 0 || fase == ELIGE && sel[1] >= 0) u.botonDe(l, x, y + al - 21, an, "Devolver", 0);
    }
}
