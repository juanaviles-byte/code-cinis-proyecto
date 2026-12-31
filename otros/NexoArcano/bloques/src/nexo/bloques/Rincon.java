package nexo.bloques;

import java.util.*;

/**
 * El lugar de una clase, armado con bloques. Se lee de un archivo de texto y se hornea en una sola malla,
 * con la luz repartida casilla por casilla (de 15 a 0) y las esquinas oscurecidas, igual que en el juego.
 */
final class Rincon {
    static final class Caja { float[] m; String[] t = new String[6]; boolean brilla, cruz; }
    static final class Modelo { final List<Caja> cajas = new ArrayList<>(); }
    static final class Bloque { String nombre; Modelo modelo; final Map<String, String> telas = new HashMap<>(); int luz, giro; /** «vitral»: vidrio pintado que se enciende con la luz de afuera. */ boolean tapa, claro, vitral; boolean[] lleno; }
    static final class Emisor { /** Cuándo suelta: siempre, de «noche», de «dia», con «sol» o con «lluvia». */ String cuando = "", que; float x, y, z, ax, ay, az; int cada; int[] colores; }

    final int an, al, fo; final Bloque[] casa; final byte[] luz, cielo; final Pintor pintor; final List<Emisor> emisores = new ArrayList<>(); final Forma solida = new Forma(), clara = new Forma(), /** Lo que muestra el cielo de afuera. */ fuera = new Forma();
    Rincon(int an, int al, int fo, Pintor p) { this.an = an; this.al = al; this.fo = fo; pintor = p; int n = an * al * fo; casa = new Bloque[n]; luz = new byte[n]; cielo = new byte[n]; }
    private int i(int x, int y, int z) { return (y * fo + z) * an + x; }
    boolean dentro(int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < an && y < al && z < fo; }
    Bloque en(int x, int y, int z) { return dentro(x, y, z) ? casa[i(x, y, z)] : null; }
    void pon(int x, int y, int z, Bloque b) { if (dentro(x, y, z)) casa[i(x, y, z)] = b; }
    private boolean tapa(int x, int y, int z) { Bloque b = en(x, y, z); return b != null && b.tapa; }

    // ---- modelos ----
    /** caja x0 y0 z0 x1 y1 z1 TELA [arriba=TELA] [abajo=] [norte=] [sur=] [este=] [oeste=] [lados=] [sin=cara,cara] [brilla] */
    static Caja caja(String[] p) {
        Caja c = new Caja(); c.m = new float[6]; for (int k = 0; k < 6; k++) c.m[k] = Float.parseFloat(p[k + 1]); Arrays.fill(c.t, p[7]); c.cruz = p[0].equals("cruz"); List<String> n = Arrays.asList("abajo", "arriba", "norte", "sur", "oeste", "este");
        for (int k = 8; k < p.length; k++) { if (p[k].equals("brilla")) { c.brilla = true; continue; } String[] q = p[k].split("="); if (q[0].equals("sin")) for (String s : q[1].split(",")) c.t[n.indexOf(s)] = null; else if (q[0].equals("lados")) for (int j = 2; j < 6; j++) c.t[j] = q[1]; else c.t[n.indexOf(q[0])] = q[1]; } return c;
    }
    /** Gira un modelo en cuartos de vuelta, mirado desde arriba. */
    static Modelo girado(Modelo m, int g) {
        if (g == 0) return m; Modelo r = new Modelo(); for (Caja c : m.cajas) { Caja d = new Caja(); d.brilla = c.brilla; d.cruz = c.cruz; float[] q = c.m; d.m = new float[] {16 - q[5], q[1], q[0], 16 - q[2], q[4], q[3]}; d.t[0] = c.t[0]; d.t[1] = c.t[1]; d.t[Forma.ESTE] = c.t[Forma.NORTE]; d.t[Forma.SUR] = c.t[Forma.ESTE]; d.t[Forma.OESTE] = c.t[Forma.SUR]; d.t[Forma.NORTE] = c.t[Forma.OESTE]; r.cajas.add(d); } return girado(r, g - 1);
    }

    // ---- luz ----
    void alumbrar(int cieloBase) {
        ArrayDeque<int[]> q = new ArrayDeque<>(), dia = new ArrayDeque<>(); Arrays.fill(luz, (byte) 0); Arrays.fill(cielo, (byte) cieloBase); for (int y = 0; y < al; y++) for (int z = 0; z < fo; z++) for (int x = 0; x < an; x++) { Bloque b = en(x, y, z); if (b != null && b.luz > 0) { if (deAfuera(b)) { cielo[i(x, y, z)] = (byte) Math.max(cieloBase, b.luz); dia.add(new int[] {x, y, z}); } else { luz[i(x, y, z)] = (byte) b.luz; q.add(new int[] {x, y, z}); } } } reparte(q, luz); reparte(dia, cielo);
    }
    /** La luz de una ventana es del cielo: cambia con la hora sin volver a hornear nada. */ private static boolean deAfuera(Bloque b) { return b.vitral || b.telas.containsValue("afuera"); }
    private void reparte(ArrayDeque<int[]> q, byte[] luz) {
        int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) { int[] c = q.poll(); int l = luz[i(c[0], c[1], c[2])] - 1; if (l <= 0) continue; for (int[] k : d) { int x = c[0] + k[0], y = c[1] + k[1], z = c[2] + k[2]; if (!dentro(x, y, z) || tapa(x, y, z) || luz[i(x, y, z)] >= l) continue; luz[i(x, y, z)] = (byte) l; q.add(new int[] {x, y, z}); } }
    }
    private int l(int x, int y, int z) { return dentro(x, y, z) ? luz[i(x, y, z)] : 0; } private int s(int x, int y, int z) { return dentro(x, y, z) ? cielo[i(x, y, z)] : 0; }
    /** Luz de un punto cualquiera, mezclada entre las casillas vecinas; para los objetos sueltos. */
    float luzEn(float x, float y, float z) { x -= .5f; y -= .5f; z -= .5f; int a = (int) Math.floor(x), b = (int) Math.floor(y), c = (int) Math.floor(z); float t = 0, p = 0; for (int k = 0; k < 8; k++) { int px = a + (k & 1), py = b + (k >> 1 & 1), pz = c + (k >> 2); if (tapa(px, py, pz)) continue; float w = Math.abs(1 - (k & 1) - (x - a)) * Math.abs(1 - (k >> 1 & 1) - (y - b)) * Math.abs(1 - (k >> 2) - (z - c)); t += w * l(px, py, pz); p += w; } return p < .01f ? 0 : t / p; }

    // ---- horneado ----
    /** En los lugares abiertos, un telón de cielo detrás de todo: con la tableta parada se ve por encima de los bloques. */ boolean telon;
    void hornear() {
        solida.vaciar(); clara.vaciar(); fuera.vaciar(); float[] e = new float[20];
        for (int y = 0; y < al; y++) for (int z = 0; z < fo; z++) for (int x = 0; x < an; x++) { Bloque b = en(x, y, z); if (b == null) continue; Forma g0 = b.claro ? clara : solida;
            for (Caja c : b.modelo.cajas) { if (c.cruz) { cruz(g0, x, y, z, c, b); continue; }
                for (int k = 0; k < 6; k++) { if (c.t[k] == null) continue; boolean borde = k == 0 ? c.m[1] <= 0 : k == 1 ? c.m[4] >= 16 : k == 2 ? c.m[2] <= 0 : k == 3 ? c.m[5] >= 16 : k == 4 ? c.m[0] <= 0 : c.m[3] >= 16; int nx = x + (k == 4 ? -1 : k == 5 ? 1 : 0), ny = y + (k == 0 ? -1 : k == 1 ? 1 : 0), nz = z + (k == 2 ? -1 : k == 3 ? 1 : 0);
                    if (borde && (tapa(nx, ny, nz) || !dentro(nx, ny, nz) && k != 3 || b.claro && en(nx, ny, nz) == b)) continue; String nt = tela(b, c.t[k]); Forma f = b.vitral || nt.equals("afuera") ? fuera : g0; Pintor.Tela t = pintor.de(nt); Forma.esquinas(k, c.m[0], c.m[1], c.m[2], c.m[3], c.m[4], c.m[5], e); int base = f.nv; float[] suma = new float[4];
                    for (int q = 0; q < 4; q++) { float px = e[q * 5], py = e[q * 5 + 1], pz = e[q * 5 + 2]; float lb, ls, som = 1; if (borde) { float[] r = suave(nx, ny, nz, k, px / 16, py / 16, pz / 16); lb = r[0]; ls = r[1]; som = r[2]; } else { lb = l(x, y, z); ls = s(x, y, z); if (b.tapa || lb == 0) { lb = Math.max(lb, l(nx, ny, nz)); ls = Math.max(ls, s(nx, ny, nz)); } } if (c.brilla) { lb = 16; som = 1; } suma[q] = som + lb / 15; int g = Math.round(255 * som * (c.brilla ? 1 : Forma.CARA[k])); f.punto(x + px / 16, y + py / 16, z + pz / 16, t, lb, ls, e[q * 5 + 3], e[q * 5 + 4], g | g << 8 | g << 16 | 0xff000000); }
                    if (suma[0] + suma[2] >= suma[1] + suma[3]) f.cuadro(base, base + 1, base + 2, base + 3); else f.cuadro(base + 1, base + 2, base + 3, base); } } }
        if (telon) fuera.caja(-40, -8, -7, an + 40, 60, -6, pintor.de("afuera"), -1, true, 63);
        else sube(); solida.listo(); clara.listo(); fuera.listo();
    }
    /** En una sala cerrada, la pared del fondo sigue hacia arriba y se pierde en la sombra: con la tableta parada se ve por encima del último bloque. */
    private void sube() {
        Bloque b = null; for (int x = 0; x < an && b == null; x++) if (tapa(x, al - 1, 0)) b = en(x, al - 1, 0); if (b == null) return;
        for (int x = -4; x < an + 4; x++) { int cx = Math.max(0, Math.min(an - 1, x)); if (tapa(cx, al - 1, 0)) b = en(cx, al - 1, 0); Pintor.Tela t = pintor.de(tela(b, "a")); float lb = l(cx, al - 1, 1), ls = s(cx, al - 1, 1);
            for (int k = 0; k < 6; k++) { int y = al + k, i = solida.nv, g = Math.round(255 * Forma.CARA[Forma.SUR] * Math.max(.3f, 1 - .14f * k)), c = g | g << 8 | g << 16 | 0xff000000; float f = Math.max(0, 1 - .2f * k); solida.punto(x, y + 1, 1, t, lb * f, ls * f, 0, 0, c); solida.punto(x, y, 1, t, lb * f, ls * f, 0, 16, c); solida.punto(x + 1, y, 1, t, lb * f, ls * f, 16, 16, c); solida.punto(x + 1, y + 1, 1, t, lb * f, ls * f, 16, 0, c); solida.cuadro(i, i + 1, i + 2, i + 3); } }
    }
    static String tela(Bloque b, String n) { String t = b.telas.get(n); if (t == null) t = b.telas.get("a"); if (t == null) throw new IllegalArgumentException("al bloque «" + b.nombre + "» le falta la textura " + n); return t; }
    /** Promedio de las cuatro casillas que rodean una esquina, para los cuatro cantos de la cara, y mezcla según dónde cae el punto. */
    private float[] suave(int x, int y, int z, int cara, float px, float py, float pz) {
        int eu = cara < 2 ? 0 : cara < 4 ? 0 : 2, ev = cara < 2 ? 2 : 1; float fu = eu == 0 ? px : pz, fv = ev == 2 ? pz : py; float[] r = new float[3];
        for (int k = 0; k < 4; k++) { int su = (k & 1) * 2 - 1, sv = (k >> 1) * 2 - 1; float w = ((k & 1) == 1 ? fu : 1 - fu) * ((k >> 1) == 1 ? fv : 1 - fv); if (w <= 0) continue; int ux = eu == 0 ? su : 0, uz = eu == 2 ? su : 0, vy = ev == 1 ? sv : 0, vz = ev == 2 ? sv : 0; boolean a = tapa(x + ux, y, z + uz), b = tapa(x, y + vy, z + vz), c = a && b || tapa(x + ux, y + vy, z + uz + vz);
            float s0 = tapa(x, y, z) ? .2f : 1, som = (s0 + (a ? .2f : 1) + (b ? .2f : 1) + (c ? .2f : 1)) / 4; int l0 = l(x, y, z), z0 = s(x, y, z); float lb = (l0 + (a ? l0 : l(x + ux, y, z + uz)) + (b ? l0 : l(x, y + vy, z + vz)) + (c ? l0 : l(x + ux, y + vy, z + uz + vz))) / 4f, ls = (z0 + (a ? z0 : s(x + ux, y, z + uz)) + (b ? z0 : s(x, y + vy, z + vz)) + (c ? z0 : s(x + ux, y + vy, z + uz + vz))) / 4f; r[0] += w * lb; r[1] += w * ls; r[2] += w * som; }
        return r;
    }
    /** Un pelo adentro del borde, para que no se cuele el lado contrario del dibujo. */
    private static float orilla(float v) { return Math.max(.012f, Math.min(15.988f, v)); }
    private void cruz(Forma f, int x, int y, int z, Caja c, Bloque b) { Pintor.Tela t = pintor.de(tela(b, c.t[2])); float a = c.m[0], d = c.m[3], y0 = c.m[1], y1 = c.m[4], lb = c.brilla ? 16 : l(x, y, z), ls = s(x, y, z); for (int k = 0; k < 4; k++) { float xa = k % 2 == 0 ? a : d, xb = k % 2 == 0 ? d : a, za = k < 2 ? a : d, zb = k < 2 ? d : a; int base = f.nv; f.punto(x + xa / 16, y + y1 / 16, z + za / 16, t, lb, ls, orilla(a), orilla(16 - y1), -1); f.punto(x + xa / 16, y + y0 / 16, z + za / 16, t, lb, ls, orilla(a), orilla(16 - y0), -1); f.punto(x + xb / 16, y + y0 / 16, z + zb / 16, t, lb, ls, orilla(d), orilla(16 - y0), -1); f.punto(x + xb / 16, y + y1 / 16, z + zb / 16, t, lb, ls, orilla(d), orilla(16 - y1), -1); f.cuadro(base, base + 1, base + 2, base + 3); } }

    // ---- tocar un bloque ----
    /** Avanza por un rayo hasta el primer bloque. Devuelve {x, y, z del punto, casilla x, y, z}, o nada. */
    float[] toca(float[] o, float[] d, float lejos) {
        for (float t = 0; t < lejos; t += 1 / 40f) { float x = o[0] + d[0] * t, y = o[1] + d[1] * t, z = o[2] + d[2] * t; int a = (int) Math.floor(x), b = (int) Math.floor(y), c = (int) Math.floor(z); Bloque q = en(a, b, c); if (q == null) continue; if (lleno(q)[((int) ((y - b) * 16) * 16 + (int) ((z - c) * 16)) * 16 + (int) ((x - a) * 16)]) return new float[] {x, y, z, a, b, c}; } return null;
    }
    private static boolean[] lleno(Bloque b) { if (b.lleno != null) return b.lleno; boolean[] r = new boolean[4096]; for (Caja c : b.modelo.cajas) for (int y = (int) Math.max(0, c.m[1]); y < Math.min(16, Math.ceil(c.m[4])); y++) for (int z = (int) Math.max(0, c.m[2]); z < Math.min(16, Math.ceil(c.m[5])); z++) for (int x = (int) Math.max(0, c.m[0]); x < Math.min(16, Math.ceil(c.m[3])); x++) r[(y * 16 + z) * 16 + x] = true; return b.lleno = r; }
}
