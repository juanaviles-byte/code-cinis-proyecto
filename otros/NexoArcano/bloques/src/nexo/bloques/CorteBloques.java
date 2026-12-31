package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;

/** Monarca del Abismo: cinco sombras descansan en lo alto de la corte. Arrastro cada una a su fila y doy la orden. De ellas escurre sombra que baja sola por los escalones. */
final class CorteBloques extends Artefacto {
    static final int N = 5, ADELANTE = 0, DETRAS = 1, DESCANSA = 2; static final float GRANDE = 1.14f; private static final int BASE = 139, PASO = 34, DORMIDA = 0, DESPIERTA = 1, ENCENDIDA = 2; private static final float GIRO = 20, CO = (float) Math.cos(Math.toRadians(GIRO)), SI = (float) Math.sin(Math.toRadians(GIRO));
    /** Por fila: alto del escalón, lugar de los pies y canto del frente. */ private static final int[] ALTO = {10, 40, 70}, PIE = {-24, -56, -86}, CANTO = {0, -40, -70}; private static final String[] FILAS = {"Adelante", "Detrás", "Descansa"}, DIBUJOS = {"c_alta", "c_ancha", "c_corva", "c_cuernos", "c_chica"}; private static final int[] MEDIO = {8, 15, 13, 11, 8}, TALLA = {37, 32, 26, 34, 20};
    private final int[] fila = {DESCANSA, DESCANSA, DESCANSA, DESCANSA, DESCANSA}; private final float[] fx = new float[N], fy = new float[N], fz = new float[N], hunde = new float[N], seca = new float[N]; private final Forma[][] forma = new Forma[N][3]; private final Cosa[] sombra = new Cosa[N]; private final Cosa corte; private int toma = -1, vacia = -1; private float dx, dy; private final byte humo, jiron, chispa, luz, vino, honda, gris;
    CorteBloques(Interfaz u) throws IOException {
        super(u, "monarca_del_abismo", "formacion"); humo = de("sombra"); jiron = de("jiron"); chispa = de("chispa_cristal"); luz = de("luz_cristal"); vino = de("llama_vino"); honda = de("llama_honda"); gris = de("polvo_gris"); Pintor p = u.clase.pintor;
        Forma f = new Forma(); for (int k = 0; k < 3; k++) { int abajo = k == 0 ? 0 : ALTO[k - 1], ancho = 170; pieza(f, -85, abajo, CANTO[k] - 6, ancho, ALTO[k] - abajo - 3, 6, p.de("grada"), false); int fondo = k == 0 ? 40 : 32; pieza(f, -86, ALTO[k] - 3, CANTO[k] - fondo, ancho + 2, 3, fondo + 2, p.de("negra_tapa"), false); for (int i = 0; i < 6; i++) pieza(f, -86 + i * PASO, abajo, CANTO[k] - 2, 2, ALTO[k] - abajo - 3, 3, p.de("torre"), false); }
        for (int s = -1; s <= 1; s += 2) { torre(f, p, s * 95, 0, -30, 18, 34); torre(f, p, s * 95, 34, -30, 14, 24); torre(f, p, s * 95, 58, -30, 10, 18); torre(f, p, s * 95, 76, -30, 7, 14); pieza(f, s * 95 - 3, 90, -33, 6, 11, 6, p.de("cristal_vivo"), true); pieza(f, s * 95 - 2, 101, -32, 4, 4, 4, p.de("cristal_vivo"), true); for (int i = 0; i < 5; i++) { float cy = 6 + i * 9, cx = s * 95 - s * 4; if (i % 2 == 0) { pieza(f, cx - 3, cy, -18, 2, 10, 2, p.de("hierro"), false); pieza(f, cx + 1, cy, -18, 2, 10, 2, p.de("hierro"), false); pieza(f, cx - 1, cy, -18, 2, 2, 2, p.de("hierro"), false); pieza(f, cx - 1, cy + 8, -18, 2, 2, 2, p.de("hierro"), false); } else pieza(f, cx - 1, cy - 2, -19, 2, 14, 4, p.de("hierro"), false); } }
        f.listo(); corte = new Cosa(f, Cosa.INTERFAZ); for (int k = 0; k < N; k++) { for (int e = 0; e < 3; e++) forma[k][e] = figura(p, k, e); sombra[k] = new Cosa(forma[k][0], Cosa.INTERFAZ); lugar(k, 1); }
        for (int k = 0; k < 3; k++) { int y = canto(k); for (int x = 19; x < AN - 19; x++) if ((x - 19) % PASO >= 1) materia.poner(x, y, PARED); } for (int y = 20; y < AL; y++) { materia.poner(18, y, PARED); materia.poner(AN - 19, y, PARED); }
    }
    private static void torre(Forma f, Pintor p, float cx, float y, float cz, float an, float al) { pieza(f, cx - an / 2, y, cz - an / 2, an, al, an, p.de("torre"), false); }
    /** Fila de granos donde se apoya la sombra que escurre. */ private static int canto(int k) { return Math.round(BASE - ALTO[k] * CO + CANTO[k] * SI); }
    private static int centro(int k) { return 36 + k * PASO; } private float vx(int k) { return 104 + fx[k]; } private float vy(int k) { return BASE - fy[k] * CO + fz[k] * SI; }
    /** Cinco siluetas distintas: alta, ancha, encorvada, con cuernos y pequeña. Todas llevan corona y ninguna tiene ojos. */
    private static Forma figura(Pintor p, int k, int e) {
        Forma f = new Forma(); Pintor.Tela s = p.de("sombra"), b = p.de("sombra_borde"); float cx = 0, cy = 0, w = 8;
        switch (k) {
            case 0: pieza(f, -7, 0, -5, 14, 8, 10, s, false); pieza(f, -5, 8, -4, 10, 10, 8, s, false); pieza(f, -6, 17, -4, 12, 3, 8, b, false); pieza(f, -4, 20, -4, 8, 8, 8, s, false); cy = 28; break;
            case 1: pieza(f, -9, 0, -5, 7, 7, 9, s, false); pieza(f, 2, 0, -5, 7, 7, 9, s, false); pieza(f, -9, 6, -5, 18, 10, 10, s, false); pieza(f, -14, 10, -6, 28, 6, 12, b, false); pieza(f, -14, 3, -4, 5, 8, 8, s, false); pieza(f, 9, 3, -4, 5, 8, 8, s, false); pieza(f, -5, 15, -2, 10, 8, 9, s, false); cy = 23; w = 10; break;
            case 2: pieza(f, -10, 0, -5, 9, 9, 9, s, false); pieza(f, -11, 8, -5, 14, 11, 10, s, false); pieza(f, -9, 17, -4, 9, 4, 8, b, false); pieza(f, 1, 7, -1, 5, 6, 6, s, false); pieza(f, 4, 6, 0, 8, 7, 8, s, false); pieza(f, 3, 0, -2, 3, 9, 3, b, false); cx = 8; cy = 13; break;
            case 3: pieza(f, -7, 0, -5, 14, 7, 9, s, false); pieza(f, -9, 7, -5, 18, 8, 10, b, false); pieza(f, -5, 15, -4, 10, 8, 8, s, false); for (int q = -1; q <= 1; q += 2) { pieza(f, q > 0 ? 5 : -10, 19, -2, 5, 4, 4, b, false); pieza(f, q > 0 ? 8 : -12, 21, -2, 4, 7, 4, b, false); pieza(f, q > 0 ? 10 : -13, 26, -2, 3, 6, 3, b, false); } cy = 23; break;
            default: pieza(f, -5, 0, -4, 10, 5, 8, s, false); pieza(f, -5, 5, -4, 10, 7, 9, b, false); cy = 12; w = 10;
        }
        Pintor.Tela c = p.de(e == DORMIDA ? "cristal_quieto" : e == DESPIERTA ? "cristal" : "cristal_vivo"); boolean l = e == ENCENDIDA; float z = k == 2 ? 0 : k == 1 ? -2 : -4; pieza(f, cx - w / 2, cy, z, w, 2, 8, c, l); for (int q = -1; q <= 1; q++) pieza(f, cx + q * (w / 2 - 1) - 1, cy + 2, z + 5, 2, q == 0 ? 5 : 3, 2, c, l); for (int q = -1; q <= 1; q += 2) pieza(f, cx + q * (w / 2 - 1) - 1, cy + 2, z, 2, 3, 2, c, l);
        f.listo(); return f;
    }
    String huella() { return fase + " " + Arrays.toString(fila).replace(" ", ""); } boolean tocando() { return toma >= 0; } byte[] datos() { byte[] b = new byte[N]; for (int i = 0; i < N; i++) b[i] = (byte) fila[i]; return b; }
    private boolean todas() { for (int f : fila) if (f != DESCANSA) return false; return true; }
    boolean abajo(float x, float y) { if (fase > TOMADO) return false; int k = Math.max(0, Math.min(N - 1, Math.round((x - centro(0)) / PASO))); float h = y - vy(k); if (Math.abs(x - vx(k)) > PASO / 2f || h > 12 || h < -TALLA[k] - 12) return false; toma = k; dx = x; dy = y; fase(TOMADO); return true; }
    void mueve(float x, float y) { if (toma < 0) return; dx = x; dy = y; int f = cerca(y); if (f != fila[toma]) { fila[toma] = f; u.cambio(); } }
    /** La fila más cercana a los pies de la figura que se lleva. */ private int cerca(float y) { float pies = y + TALLA[Math.max(0, toma)] * .4f; int m = 0; for (int k = 1; k < 3; k++) if (Math.abs(pies - sitio(k)) < Math.abs(pies - sitio(m))) m = k; return m; } private static float sitio(int k) { return BASE - ALTO[k] * CO + PIE[k] * SI; }
    void arriba() { if (toma < 0) return; int k = toma; toma = -1; echar(humo, Math.round(vx(k)) - 8, Math.round(sitio(fila[k])) - 4, Math.round(vx(k)) + 8, Math.round(sitio(fila[k])), 24); fase(todas() ? QUIETO : TOMADO); } void dos(float abre, float gira) { arriba(); }
    void boton(int i) { if (fase == TOMADO && toma < 0 && !todas()) fase(LISTO); else if (fase == LISTO) fase(TOMADO); else if (fase == ACEPTADO) { Arrays.fill(fila, DESCANSA); fase(QUIETO); } }
    void acepta() { for (int k = 0; k < N; k++) if (fila[k] == ADELANTE) echar(chispa, Math.round(vx(k)) - 8, Math.round(vy(k)) - TALLA[k] - 6, Math.round(vx(k)) + 8, Math.round(vy(k)) - TALLA[k] + 4, 26); }
    void rechaza() { vacia = -1; if (razon.equals("materiales")) for (int k = N - 1; k >= 0; k--) if (fila[k] != DESCANSA && (vacia < 0 || fila[k] <= fila[vacia])) vacia = k; if (razon.equals("mala")) tiembla = 1.6f; }
    void vuelve() { razon = ""; vacia = -1; fase(TOMADO); }
    private void lugar(int k, float q) { boolean lleva = k == toma, baja = no("lugar"); int f = baja ? DESCANSA : fila[k]; float tx = centro(k) - 104, ty = ALTO[f], tz = PIE[f], th = f == DESCANSA && !lleva ? baja ? 15 : 9 : 0; if (lleva) { tx = Mate.topar(dx, 22, 186) - 104; tz = 8; ty = (BASE - Mate.topar(dy, 26, 136) - TALLA[k] * .5f + tz * SI) / CO; } else if (f == ADELANTE && fase == ACEPTADO) tz = PIE[f] + 20; fx[k] += (tx - fx[k]) * q; fy[k] += (ty - fy[k]) * q; fz[k] += (tz - fz[k]) * q; hunde[k] += (Math.min(th, TALLA[k] * .6f) - hunde[k]) * q; seca[k] += ((k == vacia ? 1 : 0) - seca[k]) * Math.min(1, q * .35f); }
    void vive(float dt) {
        for (int k = 0; k < N; k++) {
            lugar(k, 1 - (float) Math.exp(-dt * (k == toma ? 22 : no("lugar") ? 3.4f : 9))); int x = Math.round(vx(k)), y = Math.round(vy(k)), m = MEDIO[k]; boolean pie = fila[k] != DESCANSA || k == toma;
            if (k == vacia) { if (reloj < 1.3f) for (int i = 0; i < 4; i++) materia.echar(x + en(-m, m), y - en(2, Math.max(3, Math.round(TALLA[k] * (1 - seca[k])))), gris); continue; }
            for (int i = pie ? 5 : 1; i > 0; i--) if (r.nextFloat() < (pie ? .62f : .1f)) materia.echar(x + en(-m, m), y - en(0, k == toma ? 8 : 3), humo); if (pie && r.nextInt(26) == 0) materia.echar(x + en(-m, m), y - en(4, TALLA[k]), jiron);
            if (fase == ACEPTADO && fila[k] == ADELANTE && r.nextInt(11) == 0) materia.echar(x + en(-m, m), y - TALLA[k] - en(0, 5), luz); if (no("mala") && pie && reloj < 2.2f) { int alto = Math.round(TALLA[k] * Math.min(1, reloj * 1.1f)); for (int i = 0; i < 9; i++) { int q = en(0, alto + 6), w = Math.max(2, m + 2 - q * m / (TALLA[k] + 12)); materia.echar(x + en(-w, w), y - q, r.nextInt(5) < 3 ? honda : vino); } }
        }
        materia.sacar(humo, 60, 0, AL - 2, AN - 1, AL - 1); for (int k = 0; k < 3; k++) for (byte b : new byte[] {luz, jiron}) materia.sacar(b, 40, 0, canto(k) + 1, AN - 1, canto(k) + 1); // lo que llega al suelo se pierde, y el gas no se junta bajo los escalones
    }
    void cosas(List<Cosa> l) {
        float[] g = Mate.cadena(u.lugarPlano(x + 104, y + BASE, -40), Mate.girar(0, GIRO)); corte.matriz = g; l.add(corte); boolean mala = no("mala");
        for (int k = 0; k < N; k++) { boolean pie = fila[k] != DESCANSA || k == toma; Cosa c = sombra[k]; c.forma = forma[k][no("lugar") || !pie || k == vacia ? DORMIDA : fase == ACEPTADO && fila[k] == ADELANTE ? ENCENDIDA : DESPIERTA]; float s = mala && pie ? sacude() * .5f : 0, late = pie ? .6f * Mate.vaiven(u.hora * 1.6f + k * 1.3f) : 0, alto = Math.max(.16f, 1 - seca[k] * .84f); c.matriz = Mate.cadena(g, Mate.mover(fx[k] + s, fy[k] - hunde[k] + late, fz[k]), Mate.girar(1, k * 5 - 10 + (k == toma ? 8 * Mate.vaiven(u.hora * 5) : 0)), Mate.escalar(GRANDE * (1 + seca[k] * .15f), GRANDE * alto, GRANDE)); c.tinte = seca[k] > .02f ? Math.round(seca[k] * 190) << 24 | 0x8a8690 : mala && pie ? 0x504a0e22 : 0; l.add(c); }
    }
    void fondo(Lienzo l, int x, int y) { l.teja(x, y, AN, AL, "muro", .8f, 0); for (int k = 0; k < N; k++) { int c = x + centro(k); l.caja(c - 11, y + 5, 22, 50, 0xff1a090c); l.teja(c - 10, y + 7, 20, 48, "cristal", .42f, 0); l.caja(c - 10, y + 7, 3, 3, 0xff1a090c); l.caja(c + 7, y + 7, 3, 3, 0xff1a090c); } }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = toma >= 0 ? "Llévala a su fila." : fase == QUIETO ? "Arrastra cada sombra a su fila." : fase == TOMADO ? "Da la orden cuando estén en su lugar." : fase == LISTO ? "Orden dada. Si dudas, detenla." : fase == ESPERA ? "La corte escucha…" : fase == ACEPTADO ? "La fila de adelante da un paso." : razon.equals("materiales") ? "Una sombra se quedó vacía." : razon.equals("mala") ? "Tu senda las quema." : "Aquí no pueden salir. Vuelven a descansar.";
        dice(l, x, y, an, t); int b = y + (al > 130 ? 38 : 26), a = x + (an - 122) / 2; for (int k = 0; k < 3; k++) { int f = 2 - k, q = b + k * 19; l.casilla(a, q, 122, 18, u.clase.panel); l.caja(a + 1, q + 1, 52, 16, u.clase.panel); l.texto(a + 3, q + 5, FILAS[f], Interfaz.TINTA, false, false); for (int i = 0; i < N; i++) if (fila[i] == f) l.sprite(a + 54 + i * 13 - 1, q + 1, DIBUJOS[i], 0); }
        if (fase == TOMADO && toma < 0 && !todas()) u.botonDe(l, x, y + al - 21, an, "Dar la orden", 0); else if (fase == LISTO) u.botonDe(l, x, y + al - 21, an, "Detener", 0); else if (fase == ACEPTADO) u.botonDe(l, x, y + al - 21, an, "Otra orden", 0);
    }
}
