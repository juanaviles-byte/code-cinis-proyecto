package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Mate;

/** Sombra del Umbral: sostengo el dedo hasta que la página queda a oscuras y dibujo sin ver. Al soltar, mis huellas aparecen un momento. */
final class UmbralBloques extends Artefacto {
    private static final int LLENO = 300, TOPE = 64; private float radio, luz = 1, dx, dy, vuelta; private int cx = 104, cy = 70, vista = -1; private boolean dedo, cierra; private final List<int[]> camino = new ArrayList<>(), pasos = new ArrayList<>(); private final Set<Integer> hechas = new HashSet<>(); private final float[] hx = {40, 96, 160, 70, 130, 190, 20}, hy = {30, 60, 34, 108, 112, 96, 88};
    private final byte jiron, suelta, polvo, huella, viva, corre, mota, trizas; private final Cosa candil, lumbre; private final Cosa[] cubo = new Cosa[7]; private final int[] papel, noche;
    UmbralBloques(Interfaz u) throws IOException {
        super(u, "sombra_del_umbral", "camino"); conHoja(); jiron = de("jiron"); suelta = de("luz_suelta"); polvo = de("polvo_sombra"); huella = de("huella"); viva = de("huella_viva"); corre = de("huella_corre"); mota = de("mota_violeta"); trizas = de("trizas"); Pintor p = u.clase.pintor; papel = p.cuadro("c_papel", 0); noche = p.cuadro("vacio", 0);
        Forma f = new Forma(); pieza(f, -9, 0, -9, 18, 3, 18, p.de("marco"), false); pieza(f, -4, 3, -4, 8, 13, 8, p.de("cera"), false); pieza(f, -.5f, 16, -.5f, 1, 3, 1, p.de("vacio"), false); f.listo(); candil = new Cosa(f, Cosa.INTERFAZ); f = new Forma(); pieza(f, -2, 19, -2, 4, 7, 4, p.de("c_luz"), true); pieza(f, -1, 26, -1, 2, 3, 2, p.de("c_luz"), true); f.listo(); lumbre = new Cosa(f, Cosa.INTERFAZ);
        for (int i = 0; i < cubo.length; i++) { f = new Forma(); float s = 2.5f + i % 3 * 1.5f; pieza(f, -s, -s, -s, 2 * s, 2 * s, 2 * s, p.de(i % 2 == 0 ? "marco" : "muro"), false); f.listo(); cubo[i] = new Cosa(f, Cosa.INTERFAZ); }
    }
    String huella() { return fase + " " + camino.size(); } boolean tocando() { return dedo; }
    /** Casillas de 16×16 en el orden del camino, igual que «sembrar». */ byte[] datos() { byte[] b = new byte[camino.size()]; for (int i = 0; i < b.length; i++) b[i] = (byte) (camino.get(i)[1] * 16 + camino.get(i)[0]); return b; }
    private void anota(float x, float y) { if (x < 0 || y < 0 || x >= AN || y >= AL || camino.size() >= TOPE) return; int a = (int) (x * 16 / AN), b = (int) (y * 16 / AL); if (hechas.add(b * 16 + a)) camino.add(new int[] {a, b}); int[] q = pasos.isEmpty() ? null : pasos.get(pasos.size() - 1); if (q == null || Math.hypot(q[0] - x, q[1] - y) > 13) pasos.add(new int[] {Math.round(x), Math.round(y)}); }
    private void olvida() { camino.clear(); pasos.clear(); hechas.clear(); todo(huella, polvo); todo(viva, polvo); vista = -1; } void boton(int i) { if (fase == LISTO) { olvida(); fase(TOMADO); } else if (fase == ACEPTADO || fase == TOMADO) { olvida(); cierra = true; fase(QUIETO); } }
    boolean abajo(float x, float y) { if (fase == QUIETO) { if (radio < 6) { cx = Math.round(x); cy = Math.round(y); } dedo = true; dx = x; dy = y; cierra = false; return true; } if (fase != TOMADO) return false; olvida(); dedo = true; dx = x; dy = y; anota(x, y); return true; }
    void mueve(float x, float y) { if (!dedo) return; if (fase == TOMADO) { int n = (int) Math.ceil(Math.hypot(x - dx, y - dy) / 3); for (int i = 1; i <= n; i++) anota(dx + (x - dx) * i / n, dy + (y - dy) * i / n); } dx = x; dy = y; }
    void arriba() { if (!dedo) return; dedo = false; if (fase == QUIETO) { cierra = true; return; } if (fase == TOMADO) { if (camino.size() >= 6) { pisa(huella); fase(LISTO); } else { olvida(); u.cambio(); } } } void dos(float abre, float gira) { dedo = false; if (fase == QUIETO) cierra = true; else if (fase == TOMADO) olvida(); }
    private void pisa(byte m) { for (int i = 0; i < pasos.size(); i++) pie(i, m); }
    private void pie(int i, byte m) { int[] a = pasos.get(i), b = pasos.get(Math.min(pasos.size() - 1, i + 1)), c = pasos.get(Math.max(0, i - 1)); float ex = b[0] - c[0], ey = b[1] - c[1], l = Math.max(.01f, (float) Math.hypot(ex, ey)); int s = i % 2 == 0 ? 1 : -1, px = Math.round(a[0] - ey / l * 4 * s), py = Math.round(a[1] + ex / l * 4 * s); boolean echado = Math.abs(ex) > Math.abs(ey); for (int k = -3; k <= 4; k++) for (int j = -1; j <= 1; j++) { if (k == 0 || k == 4 && j == s || k == -3 && j != 0) continue; int d = (echado ? ex : ey) < 0 ? -k : k; materia.poner(px + (echado ? d : j), py + (echado ? j : d), m); } }
    void acepta() { u.ambiente.trozos(u.clase.brasa[0] + .5f, u.clase.brasa[1] + 1, u.clase.brasa[2] + 1, u.clase.pintor.cuadro("brasa_viva", 0), 12); } void rechaza() { vuelta = 0; if (razon.equals("mala")) todo(huella, corre); }
    void vuelve() { olvida(); vuelta = 0; if (razon.equals("mala")) fase(TOMADO); else { radio = 0; fase(QUIETO); } hojaNueva = true; }
    void vive(float dt) {
        if (fase == QUIETO) { float a = radio; if (dedo) radio += dt * (70 + radio * .9f); else if (cierra) { radio -= dt * 330; if (radio <= 0) { radio = 0; cierra = false; } } if (radio != a) { hojaNueva = true; for (int k = 0; k < 14; k++) { double g = r.nextDouble() * 6.283; int gx = cx + (int) (Math.cos(g) * radio), gy = cy + (int) (Math.sin(g) * radio); materia.echar(gx, gy, dedo ? r.nextInt(3) == 0 ? suelta : jiron : r.nextInt(4) == 0 ? trizas : jiron); } } if (radio >= LLENO) { dedo = false; fase(TOMADO); } }
        luz += ((oscuro(26, 40) ? 0 : 1) - luz) * (1 - (float) Math.exp(-dt * 8)); if (fase == TOMADO && dedo && r.nextInt(2) == 0) materia.echar(Math.round(dx) + en(-4, 4), Math.round(dy) + en(-4, 4), mota);
        if (fase == ACEPTADO && !pasos.isEmpty()) { int i = (int) (reloj * 7) % (pasos.size() + 8); if (i != vista) { if (vista >= 0 && vista < pasos.size()) pie(vista, huella); vista = i; if (i < pasos.size()) { pie(i, viva); int[] a = pasos.get(i); echar(mota, a[0] - 4, a[1] - 6, a[0] + 4, a[1], 5); } } }
        if (fase == NIEGA && !razon.equals("mala")) { vuelta = Math.min(1, vuelta + dt * .55f); hojaNueva = true; if (vuelta > .3f) todo(huella, polvo, .06f); for (int k = 0; k < 4; k++) materia.echar(en(0, AN - 1), en(0, AL - 1), r.nextInt(3) == 0 ? suelta : jiron); }
    }
    /** La sombra avanza por cuadritos de cuatro: así se deshace en cubos, como el borde de su libro. */
    private final boolean[] tapa = new boolean[TA * TB]; private static final int TA = AN / 4, TB = AL / 4;
    private boolean oscuro(int i, int j) { return tapa[Math.min(TB - 1, Math.max(0, j >> 2)) * TA + Math.min(TA - 1, Math.max(0, i >> 2))]; }
    private void oscurece() { for (int b = 0; b < TB; b++) for (int a = 0; a < TA; a++) tapa[b * TA + a] = cubierto(a * 4 + 2, b * 4 + 2, Pintor.az(a, b, 29)); }
    private boolean cubierto(int i, int j, float az) { if (radio <= 0 || fase == QUIETO && Math.hypot(i - cx, j - cy) + az * 34 > radio) return false; if (fase != NIEGA || vuelta <= 0) return true; if (razon.equals("lugar")) return Math.min(Math.min(i, AN - i), Math.min(j, AL - j)) + az * 14 > vuelta * 100; if (razon.equals("materiales")) for (int k = 0; k < hx.length; k++) if (Math.hypot(i - hx[k], j - hy[k]) + az * 12 < vuelta * (44 + k * 3)) return false; return true; }
    /** La misma página dos veces, con luz y a oscuras; después solo se elige una por cuadrito, que cuesta muy poco. */
    private void preparar() {
        dia = new int[AN * AL]; oscura = new int[AN * AL]; for (int j = 0; j < AL; j++) for (int i = 0; i < AN; i++) { int n = j * AN + i; oscura[n] = Pintor.az(i >> 2, j >> 2, 31) > .93f ? 0xff140c20 : noche[(j & 15) * 16 + (i & 15)] | 0xff000000; dia[n] = Lienzo.tono(papel[(j & 15) * 16 + (i & 15)] | 0xff000000, Math.min(i, AN - 1 - i) < 3 || Math.min(j, AL - 1 - j) < 3 ? .72f : 1.06f - Math.min(.3f, (float) Math.hypot(i - 26, j - 34) * .0016f)); }
        for (int k = 0; k < 6; k++) for (int i = 58; i < 190; i++) if (Pintor.az(i / 5, k, 35) > .34f) dia[(24 + k * 18 + i / 23 % 2) * AN + i] = 0xff8a7a5c;
    }
    private int[] dia, oscura;
    @Override void dibujar() {
        if (dia == null) preparar(); oscurece(); int[] h = hoja.px; for (int b = 0; b < TB; b++) for (int a = 0; a < TA; a++) { boolean o = tapa[b * TA + a], filo = o && (!tapa[b * TA + Math.min(TA - 1, a + 1)] || !tapa[b * TA + Math.max(0, a - 1)] || !tapa[Math.min(TB - 1, b + 1) * TA + a] || !tapa[Math.max(0, b - 1) * TA + a]); int c = Pintor.az(a, b, 33) > .6f ? 0xff6a34a0 : 0xff2e1a4a; for (int j = b * 4; j < b * 4 + 4; j++) { int n = j * AN + a * 4; if (filo) Arrays.fill(h, n, n + 4, c); else System.arraycopy(o ? oscura : dia, n, h, n, 4); } }
    }
    void cosas(List<Cosa> l) {
        candil.matriz = Mate.cadena(u.lugarPlano(x + 26, y + 52, 8), Mate.girar(0, 14), Mate.girar(1, 24)); candil.tinte = luz < .5f ? 0xb0080610 : 0; lumbre.matriz = Mate.cadena(candil.matriz, Mate.escalar(1, .8f + .2f * Mate.vaiven(u.hora * 7), 1)); lumbre.visible = luz > .4f; l.add(candil); l.add(lumbre);
        for (int i = 0; i < cubo.length; i++) { float v = Mate.vaiven(u.hora * .8f + i * 1.7f); cubo[i].matriz = Mate.cadena(u.lugarPlano(x + 186 + i * 5 % 17 + v * 3, y + 14 + i * 18 + v * 4, 30), Mate.girar(0, 20 + v * 20), Mate.girar(1, u.hora * 20 + i * 40)); l.add(cubo[i]); }
    }
    void fondo(Lienzo l, int x, int y) {}
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == QUIETO ? "Sostén el dedo hasta que no quede luz." : fase == TOMADO ? "Ahora dibuja un camino. No lo verás hasta soltar." : fase == LISTO ? "Ese es tu camino. Si dudas, bórralo." : fase == ESPERA ? "La sombra escucha…" : fase == ACEPTADO ? "Está en el suelo. Solo tú lo ves." : razon.equals("materiales") ? "Falta sombra: se rompe en huecos." : razon.equals("mala") ? "Tu senda borra tus huellas." : "Aquí hay demasiada luz.";
        dice(l, x, y, an, t); if (fase == LISTO) u.botonDe(l, x, y + al - 21, an, "Borrar camino", 0); else if (fase == ACEPTADO) u.botonDe(l, x, y + al - 21, an, "Otro camino", 0); else if (fase == TOMADO) u.botonDe(l, x, y + al - 21, an, "Volver a la luz", 0);
    }
}
