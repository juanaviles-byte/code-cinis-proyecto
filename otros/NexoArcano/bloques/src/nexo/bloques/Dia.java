package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;

/** Hoy: el lugar donde vivo, en bloques, con la hora y el tiempo que hace afuera. Mientras no hable el juego, unos botones los cambian para probar. En el Nether y en el End la casa es de lo que hay allí. La lluvia es materia: moja el techo, corre y se seca. */
final class Dia extends Gesto {
    static final int AN = 208, AL = 140; private static final float LADO = 11.5f; private final byte gota, ascua; private final Bloquitos b = casa(); private Cosa cosa; private int mundo = -1; private float giro = 32, vista = 999, x0, pasos; private int cielo; private boolean dedo; private final Random r = new Random(3);
    Dia(Interfaz u) throws IOException { super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/lugares.txt")); ventana(AN, AL, t); gota = t.de("gota"); ascua = t.de("ascua_cae"); hacer(); }
    /** De qué se hace cada bloque en el Nether y en el End. */ private static final String[][] CAMBIA = {{"c_tierra", "nether_roca", "end_piedra"}, {"c_pasto", "nether_roca", "end_piedra"}, {"c_senda", "nether_senda", "end_ladrillo"}, {"c_tabla", "nether_tabla", "end_ladrillo"}, {"c_tronco", "nether_tronco", "end_morado"}, {"c_techo", "nether_ladrillo", "end_morado"}, {"c_hojas", "nether_hongo", "end_coro"}, {"c_adoquin", "nether_ladrillo", "end_negra"}, {"c_agua", "c_luz", "end_negra"}};
    private void hacer() { int m = u.tiempo.mundo; if (m == mundo) return; mundo = m; Bloquitos c = b; if (m > 0) { c = new Bloquitos(b.an, b.al, b.fo); for (int y = 0; y < b.al; y++) for (int z = 0; z < b.fo; z++) for (int x = 0; x < b.an; x++) { String q = b.que(x, y, z); if (q == null) continue; for (String[] k : CAMBIA) q = q.replace(k[0], k[m]); c.pon(x, y, z, q); } } cosa = new Cosa(c.forma(u.clase.pintor), Cosa.INTERFAZ); }
    private static Bloquitos casa() {
        Bloquitos b = new Bloquitos(9, 8, 9); b.caja(0, 0, 0, 8, 0, 8, "c_tierra|c_pasto"); for (int z = 5; z < 9; z++) b.pon(3 + z % 2, 0, z, "c_tierra|c_senda"); b.pon(3, 0, 5, "c_tierra|c_senda").pon(4, 0, 6, "c_tierra|c_senda");
        b.caja(1, 1, 1, 5, 3, 4, "c_tabla"); for (int x : new int[] {1, 5}) for (int z : new int[] {1, 4}) b.caja(x, 1, z, x, 3, z, "c_tronco"); b.pon(3, 1, 4, "c_tronco").pon(3, 2, 4, "c_tronco").pon(2, 2, 4, "c_luz").pon(4, 2, 4, "c_luz").pon(5, 2, 2, "c_luz").pon(5, 2, 3, "c_luz");
        b.caja(0, 4, 0, 6, 4, 5, "c_techo").caja(0, 5, 1, 6, 5, 4, "c_techo").caja(0, 6, 2, 6, 6, 3, "c_techo").pon(5, 6, 1, "c_adoquin").pon(5, 7, 1, "c_adoquin");
        b.caja(6, 1, 6, 8, 1, 8, "c_adoquin").pon(7, 1, 7, "c_agua"); b.caja(1, 1, 7, 1, 2, 7, "c_tronco").caja(0, 3, 6, 2, 3, 8, "c_hojas").pon(1, 4, 7, "c_hojas").pon(0, 4, 7, "c_hojas").pon(1, 4, 6, "c_hojas"); return b;
    }
    String titulo() { return "Hoy"; } void entrar() { techo(); }
    boolean abajo(float x, float y) { dedo = true; x0 = x; return true; } void mueve(float x, float y) { if (dedo) { giro += (x - x0) * .8f; x0 = x; } } void arriba() { dedo = false; }
    /** Donde hay bloque, la lluvia choca: la silueta es pared invisible. */
    private void techo() {
        vista = giro; materia.cambiar(Materiales.PARED, Materiales.VACIO, 0, 0, AN - 1, AL - 1); int q = Math.round(LADO * .55f); for (int y = 0; y < b.al; y++) for (int z = 0; z < b.fo; z++) for (int x = 0; x < b.an; x++) if (b.que(x, y, z) != null && b.que(x, y + 1, z) == null) { float[] p = b.plano(x + .5f, y + 1, z + .5f, LADO, giro, 28); int a = Math.round(AN / 2f + p[0]), c = Math.round(103 + p[1]); materia.llenar(a - q, c, a + q, c + q, Materiales.PARED); }
    }
    void actualizar(float dt) { if (Math.abs(giro - vista) > 2) techo(); pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; for (int k = 0; k < (u.tiempo.nublado < .5f ? 0 : 2 + u.tiempo.clima); k++) { int a = r.nextInt(AN); for (int j = 0; j < 4; j++) materia.echar(a, j, gota); } if (u.tiempo.otro[0] > .5f && r.nextInt(3) == 0) materia.echar(r.nextInt(AN), 26, ascua); materia.paso(); } if (cielo != u.tiempo.firma) { cielo = u.tiempo.firma; hacer(); u.cambio(); } }
    void cosas(List<Cosa> l) { cosa.matriz = Bloquitos.mira(u, x + AN / 2f, y + 103, -90, LADO, giro, 28); float o = Math.max(u.tiempo.estrellas * .5f, u.tiempo.nublado * .2f + u.tiempo.truena * .12f) - u.tiempo.rayo * .2f; int m = u.tiempo.mundo; if (m > 0) o = (m == 1 ? .16f : .34f) * u.tiempo.otro[m - 1]; cosa.tinte = Math.round(255 * Math.max(0, o)) << 24 | (m == 0 ? 0x0c1430 : m == 1 ? 0x3a0c06 : 0x120a20); l.add(cosa); }
    void boton(int i) { String q = i == 0 ? "hora" : i == 1 ? "clima" : "mundo"; int n = i == 0 ? Cielo.HORAS.length : i == 1 ? Cielo.CLIMAS.length : Cielo.MUNDOS.length; u.ajustar(q, (u.ajuste(q, i == 0 ? 1 : 0) + 1) % n); }
    /** El techo de roca del Nether, con puntas y piedra luminosa; el cielo quieto del End, con sus islas. */
    private void otro(Lienzo l, int x, int y) {
        boolean n = u.tiempo.mundo == 1; for (int i = 0; i < AN; i += 4) { float p = Pintor.az(i / 16, 4, 31); int cae = 14 + Math.round(26 * p * p * p) + (int) (Pintor.az(i, 6, 32) * 3) * 4; for (int j = 0; j < AL; j += 4) { float v = Pintor.az(i / 8, j / 8, 33) * .5f + Pintor.az(i, j, 34) * .5f; int c; if (!n) c = Pintor.mezcla(0xff09060f, 0xff231833, (float) Math.floor(v * 6) / 6); else if (j < cae) c = Pintor.az(i / 12, j / 8, 35) > .94f ? Pintor.mezcla(0xffc8803a, 0xffffc868, v) : Pintor.mezcla(0xff2c0c0c, 0xff74261c, (float) Math.floor((.35f + .5f * j / cae) * v * 8) / 6); else c = Pintor.mezcla(0xff42120e, 0xff96300f, Math.min(1, (float) Math.floor((j - cae) / 90f * 10 + v) / 10)); l.caja(x + i, y + j, 4, 4, c); } }
        if (n) { for (int i = 0; i < AN; i += 4) for (int j = 116; j < AL; j += 4) l.caja(x + i, y + j, 4, 4, Pintor.mezcla(0xffc83c0a, 0xffffa83a, (float) Math.floor(Pintor.az(i / 8, j, 39) * 4) / 3)); return; }
        for (int k = 0; k < 4; k++) { int cx = 22 + k * 56, cy = 34 + (int) (Pintor.az(k, 2, 58) * 6) * 9, an = 14 + (int) (Pintor.az(k, 3, 59) * 4) * 4; for (int i = -an; i < an; i += 4) { int al = 4 + (int) ((1 - Math.abs(i + 2) / (float) an) * 4) * 4; for (int j = 0; j < al; j += 4) if (cx + i >= 0 && cx + i + 4 <= AN) l.caja(x + cx + i, y + cy + j, 4, 4, j == 0 ? 0xff767456 : Pintor.mezcla(0xff34332a, 0xff504e3c, Pintor.az(i, j + k, 56))); } }
    }
    /** El mismo cielo de las ventanas, pintado en cuadritos: astros, nubes y estrellas. */
    void fondo(Lienzo l, int x, int y) {
        if (u.tiempo.mundo > 0) { otro(l, x, y); return; } Cielo c = u.tiempo; int arr = Cielo.argb(c.alto, 1), aba = Cielo.argb(c.bajo, 1), nube = Pintor.mezcla(Cielo.argb(c.luz, c.nublado > .5f ? .75f : 1), aba, .35f); for (int j = 0; j < AL; j += 4) for (int i = 0; i < AN; i += 4) { float t = Math.min(1, Math.max(0, 1 - j / 104f)); t = (float) Math.floor(t * 14 + Pintor.az(i, j, 1)) / 14; l.caja(x + i, y + j, 4, 4, Pintor.mezcla(aba, arr, Math.min(1, t))); }
        int e = Math.round(255 * c.estrellas); if (e > 8) for (int k = 0; k < 46; k++) l.caja(x + 4 + (int) (Pintor.az(k, 1, 4) * (AN - 8)), y + 4 + (int) (Pintor.az(k, 2, 4) * 96), 1 + k % 5 / 4, 1 + k % 5 / 4, e << 24 | 0xdce6ff); float libre = 1 - c.nublado; astro(l, x, y, c.vista, 16, libre, 0xfff0a8, 0xfffce0); astro(l, x, y, c.vista + Cielo.DIA / 2f, 12, libre * Math.max(.2f, c.estrellas), 0xb8c4dc, 0xe6eeff);
        for (int k = 0; k < (c.nublado > .5f ? 9 : 4); k++) { int a = x + 4 + k * 53 % (AN - 40), b = y + 12 + k * 17 % 30, n = 26 + k * 7 % 16; l.caja(a, b, Math.min(n, x + AN - a), 6, nube); l.caja(a + 4, b - 4, Math.min(n - 12, x + AN - a - 4), 4, nube); }
    }
    private void astro(Lienzo l, int x, int y, float hora, int lado, float f, int orilla, int medio) { double g = hora / Cielo.DIA * 2 * Math.PI; int a = Math.round(AN / 2f + 84 * (float) Math.cos(g)) - lado / 2, b = Math.round(100 - 88 * (float) Math.sin(g)) - lado / 2, q = Math.round(255 * f); if (q < 6 || b > 112) return; l.caja(x + Math.max(0, a), y + Math.max(0, b), lado, lado, q << 24 | orilla); l.caja(x + Math.max(0, a) + 2, y + Math.max(0, b) + 2, lado - 4, lado - 4, q << 24 | medio); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        int j = u.parrafo(l, x + 1, y + 1, an - 4, u.tiempo.cuando() + " " + u.tiempo.tiempo(), Interfaz.TINTA); if (u.tiempo.delJuego) { u.parrafo(l, x + 1, j + 6, an - 4, "Gíralo con un dedo.", Interfaz.TINTA); return; }
        j = u.parrafo(l, x + 1, j + 5, an - 4, "Ejemplo: aquí verás tu mundo de verdad.", Interfaz.TINTA); u.parrafo(l, x + 1, j + 5, an - 4, "Gíralo con un dedo.", Interfaz.TINTA);
        u.botonDe(l, x, y + al - 21, an, "Lugar: " + Cielo.MUNDOS[u.ajuste("mundo", 0)], 2); if (u.tiempo.mundo > 0) return; u.botonDe(l, x, y + al - 69, an, "Hora: " + Cielo.HORAS[u.ajuste("hora", 1)], 0); u.botonDe(l, x, y + al - 45, an, "Clima: " + Cielo.CLIMAS[u.ajuste("clima", 0)], 1);
    }
}
