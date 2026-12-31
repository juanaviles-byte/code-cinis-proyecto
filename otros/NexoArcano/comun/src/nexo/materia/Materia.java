package nexo.materia;

import java.util.Arrays;
import static nexo.materia.Materiales.*;

/**
 * Arena que cae: una cuadrícula donde cada celda guarda un material y solo mira a sus vecinas.
 * No conoce la interfaz, la gráfica ni el juego. Solo trabaja en las zonas que cambian: lo quieto no gasta.
 */
public final class Materia {
    private static final int Z = 16; // lado de cada zona
    public final int ancho, alto; public final Materiales tabla;
    private final byte[] celda, tono, vida, cae, vez; private final int[] fijo, velo; private final boolean[] suya;
    private final int zx, zy; private int[] ahora, luego; private final int[] sucio = {0, 0, 0, 0}; private boolean haySucio;
    private int azar = 0x2545f491; private byte turno = 1; private boolean derecha;
    /** Celdas miradas en el último paso: sirve para medir. */
    public int miradas;
    /** Si lo que sube puede salir por arriba. */
    public boolean abierta = true;

    public Materia(int ancho, int alto, Materiales tabla) {
        this.ancho = ancho; this.alto = alto; this.tabla = tabla; int n = ancho * alto; celda = new byte[n]; tono = new byte[n]; vida = new byte[n]; cae = new byte[n]; vez = new byte[n]; fijo = new int[n]; velo = new int[n]; suya = new boolean[n];
        zx = (ancho + Z - 1) / Z; zy = (alto + Z - 1) / Z; ahora = new int[zx * zy * 4]; luego = new int[zx * zy * 4]; limpiar(ahora); limpiar(luego); ensucia(0, 0, ancho - 1, alto - 1);
    }
    private static void limpiar(int[] r) { for (int i = 0; i < r.length; i += 4) { r[i] = r[i + 1] = Integer.MAX_VALUE; r[i + 2] = r[i + 3] = -1; } }
    public void vaciar() { Arrays.fill(celda, VACIO); Arrays.fill(fijo, 0); Arrays.fill(velo, 0); limpiar(luego); ensucia(0, 0, ancho - 1, alto - 1); }

    private int azar() { int a = azar; a ^= a << 13; a ^= a >>> 17; a ^= a << 5; return azar = a; }
    private boolean suerte(int p) { return p >= 65536 || p > 0 && (azar() & 0xffff) < p; }
    public boolean dentro(int x, int y) { return x >= 0 && y >= 0 && x < ancho && y < alto; }
    public byte que(int x, int y) { return dentro(x, y) ? celda[y * ancho + x] : PARED; }
    public byte familia(int x, int y) { return tabla.familia[que(x, y)]; }

    // ---- poner, sacar y contar ----
    public void poner(int x, int y, byte m) { if (!dentro(x, y)) return; int i = y * ancho + x; escribe(i, m); fijo[i] = 0; despierta(x, y); }
    /** Un sólido con su propio color: para dibujos que no se mueven. */
    public void pintar(int x, int y, byte m, int color) { poner(x, y, m); if (dentro(x, y)) fijo[y * ancho + x] = color; }
    /** Pone material solo si ahí no hay nada. */
    public boolean echar(int x, int y, byte m) { if (!dentro(x, y) || celda[y * ancho + x] != VACIO) return false; poner(x, y, m); return true; }
    public void llenar(int x0, int y0, int x1, int y1, byte m) { for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) poner(x, y, m); }
    private void escribe(int i, byte m) { celda[i] = m; int a = azar(); tono[i] = (byte) (a >>> 8 & 63); int v = tabla.vida[m]; vida[i] = (byte) (v == 0 ? 0 : Math.max(1, v / 2 + (a >>> 16 & 0x7fff) % (v / 2 + 1))); cae[i] = 0; }
    public int contar(byte m) { int n = 0; for (byte c : celda) if (c == m) n++; return n; }
    public int contar(byte m, int x0, int y0, int x1, int y1) { int n = 0; for (int y = Math.max(0, y0); y <= Math.min(alto - 1, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(ancho - 1, x1); x++) if (celda[y * ancho + x] == m) n++; return n; }
    /** Cambia un material por otro en un recuadro. */
    public int cambiar(byte de, byte a, int x0, int y0, int x1, int y1) { int n = 0; for (int y = Math.max(0, y0); y <= Math.min(alto - 1, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(ancho - 1, x1); x++) if (celda[y * ancho + x] == de) { poner(x, y, a); n++; } return n; }
    /** Lo mismo, pero solo una parte al azar. */
    public int cambiar(byte de, byte a, float parte, int x0, int y0, int x1, int y1) { int p = Math.round(parte * 65536), n = 0; for (int y = Math.max(0, y0); y <= Math.min(alto - 1, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(ancho - 1, x1); x++) if (celda[y * ancho + x] == de && suerte(p)) { poner(x, y, a); n++; } return n; }
    /** Revuelve los líquidos cerca de un punto: cambia de lugar «veces» pares de celdas. No crea ni borra nada. */
    public void revolver(int cx, int cy, int radio, int veces) {
        for (int k = 0; k < veces; k++) { int a = azar(), lado = 2 * radio + 1, x = cx - radio + (a & 0xffff) % lado, y = cy - radio + (a >>> 16) % lado; a = azar(); int nx = x + (a & 0xff) % 13 - 6, ny = y + (a >>> 8 & 0xff) % 13 - 6; if (!dentro(x, y) || !dentro(nx, ny)) continue;
            int i = y * ancho + x, j = ny * ancho + nx; if (tabla.familia[celda[i]] != LIQUIDO || tabla.familia[celda[j]] != LIQUIDO || celda[i] == celda[j]) continue; byte m = celda[i], t = tono[i]; celda[i] = celda[j]; tono[i] = tono[j]; celda[j] = m; tono[j] = t; despierta(x, y); despierta(nx, ny); }
    }
    /** Saca hasta «n» celdas de un material, de arriba hacia abajo, y dice cuántas sacó. */
    public int sacar(byte m, int n, int x0, int y0, int x1, int y1) { int s = 0; for (int y = Math.max(0, y0); y <= Math.min(alto - 1, y1) && s < n; y++) for (int x = Math.max(0, x0); x <= Math.min(ancho - 1, x1) && s < n; x++) if (celda[y * ancho + x] == m) { poner(x, y, VACIO); s++; } return s; }

    // ---- zonas despiertas ----
    /** La celda y sus vecinas se mirarán en el próximo paso. */
    public void despierta(int x, int y) {
        int x0 = Math.max(0, x - 1), x1 = Math.min(ancho - 1, x + 1), y0 = Math.max(0, y - 1), y1 = Math.min(alto - 1, y + 1); ensucia(x0, y0, x1, y1);
        for (int b = y0 / Z; b <= y1 / Z; b++) for (int a = x0 / Z; a <= x1 / Z; a++) { int k = (b * zx + a) * 4; int[] r = luego; int c = Math.max(x0, a * Z), d = Math.max(y0, b * Z), e = Math.min(x1, a * Z + Z - 1), f = Math.min(y1, b * Z + Z - 1); if (c < r[k]) r[k] = c; if (d < r[k + 1]) r[k + 1] = d; if (e > r[k + 2]) r[k + 2] = e; if (f > r[k + 3]) r[k + 3] = f; }
    }
    private void ensucia(int x0, int y0, int x1, int y1) { if (!haySucio) { haySucio = true; sucio[0] = x0; sucio[1] = y0; sucio[2] = x1; sucio[3] = y1; return; } if (x0 < sucio[0]) sucio[0] = x0; if (y0 < sucio[1]) sucio[1] = y0; if (x1 > sucio[2]) sucio[2] = x1; if (y1 > sucio[3]) sucio[3] = y1; }
    /** Zonas que se moverán en el próximo paso. Cero significa que todo está quieto. */
    public boolean cambio() { boolean s = haySucio; haySucio = false; return s; }
    /** Zonas que siguen trabajando. */
    public int despiertas() { int n = 0; for (int i = 2; i < luego.length; i += 4) if (luego[i] >= 0) n++; return n; }

    // ---- un paso ----
    public void paso() {
        int[] t = ahora; ahora = luego; luego = t; limpiar(luego); turno = (byte) (turno == 1 ? 2 : 1); derecha = !derecha; miradas = 0;
        // de abajo hacia arriba y por renglones completos: así un chorro cae parejo aunque cruce de una zona a otra
        for (int b = zy - 1; b >= 0; b--) for (int y = Math.min(alto, b * Z + Z) - 1; y >= b * Z; y--) for (int q = 0; q < zx; q++) {
            int a = derecha ? q : zx - 1 - q, k = (b * zx + a) * 4; if (ahora[k + 2] < 0 || y < ahora[k + 1] || y > ahora[k + 3]) continue;
            int x0 = ahora[k], x1 = ahora[k + 2]; miradas += x1 - x0 + 1; if (derecha) for (int x = x0; x <= x1; x++) mira(x, y); else for (int x = x1; x >= x0; x--) mira(x, y);
        }
    }
    private void mira(int x, int y) {
        int i = y * ancho + x; byte m = celda[i]; if (m == VACIO || m == PARED) return; if (vez[i] == turno) { vez[i] = 0; despierta(x, y); return; } Materiales t = tabla;
        if (t.reacciona[m] && reaccionar(x, y, i, m)) return;
        switch (t.familia[m]) {
            case SOLIDO: if (t.pBrota[m] > 0) { despierta(x, y); if (suerte(t.pBrota[m])) { int d = azar() >>> 5 & 3, vx = x + (d == 0 ? -1 : d == 1 ? 1 : 0); if (!echar(vx, y - 1, t.brota[m])) echar(vx, y, t.brota[m]); } } break;
            case POLVO: polvo(x, y, i, m); break; case LIQUIDO: liquido(x, y, i, m); break; case GAS: gas(x, y, i, m); break; case FUEGO: fuego(x, y, i, m); break;
        }
    }
    /** Mira una vecina al azar. Si el par reacciona, cambian las dos; si pudo y no quiso, siguen despiertas. */
    private boolean reaccionar(int x, int y, int i, byte m) {
        boolean puede = false; int d0 = azar() >>> 7 & 3;
        for (int k = 0; k < 4; k++) { int d = d0 + k & 3, vx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), vy = y + (d == 2 ? 1 : d == 3 ? -1 : 0); if (!dentro(vx, vy)) continue; int j = vy * ancho + vx; byte n = celda[j]; int par = m * 64 + n, p = tabla.pReaccion[par]; if (p == 0) continue; puede = true;
            if (suerte(p)) { byte q = tabla.queda[n * 64 + m]; muda(i, tabla.queda[par]); muda(j, q); vez[i] = vez[j] = turno; despierta(x, y); despierta(vx, vy); return true; } }
        if (puede) despierta(x, y); return false;
    }
    private void muda(int i, byte m) { if (celda[i] != m) { escribe(i, m); fijo[i] = 0; } }

    /** Si «m» puede ocupar esa celda, moviendo lo que haya. Lo más pesado se hunde en lo más liviano, despacio. */
    private boolean cabe(byte m, int x, int y) {
        if (x < 0 || y < 0 || x >= ancho || y >= alto) return false; byte n = celda[y * ancho + x]; if (n == VACIO) return true; byte f = tabla.familia[n]; if (f == GAS || f == FUEGO) return tabla.familia[m] < GAS;
        return f == LIQUIDO && tabla.densidad[m] > tabla.densidad[n] && (azar() & 3) == 0;
    }
    private boolean pesaMas(byte m, int x, int y) { if (!dentro(x, y)) return false; byte n = celda[y * ancho + x]; return tabla.familia[n] == LIQUIDO && n != m && tabla.densidad[m] > tabla.densidad[n]; }
    private void va(int x, int y, int nx, int ny) {
        int i = y * ancho + x, j = ny * ancho + nx; byte a = celda[i], b = tono[i], c = vida[i], d = cae[i]; celda[i] = celda[j]; tono[i] = tono[j]; vida[i] = vida[j]; cae[i] = cae[j]; celda[j] = a; tono[j] = b; vida[j] = c; cae[j] = d; vez[j] = turno; if (celda[i] != VACIO) vez[i] = turno;
        despierta(x, y); despierta(nx, ny); if (tabla.familia[a] == LIQUIDO) { avisa(x, y, 1); avisa(x, y, -1); }
    }
    /** Al quedar un hueco, despierta al líquido que desde lejos podría correrse hasta él. */
    private void avisa(int x, int y, int d) { if (y == 0 || libre(x + d, y)) return; int i = (y - 1) * ancho; byte m0 = que(x + d, y - 1); for (int n = 1; n < 64; n++) { int px = x + d * n; if (px < 0 || px >= ancho) return; byte m = celda[i + px]; if (m != m0 && !libre(px, y - 1)) { if (tabla.familia[m] == LIQUIDO) despierta(px, y - 1); return; } if (n == 1 && m0 != VACIO && tabla.familia[m0] == LIQUIDO) despierta(px, y - 1); } }
    /** Cae cada vez más rápido, hasta cuatro celdas por paso. */
    private boolean caer(int x, int y, int i, byte m) {
        int v = 1 + cae[i] / 3, ny = y; while (v-- > 0 && cabe(m, x, ny + 1)) { boolean libre = celda[(ny + 1) * ancho + x] == VACIO; ny++; if (!libre) break; } if (ny == y) { cae[i] = 0; return false; }
        if (cae[i] < 9) cae[i]++; va(x, y, x, ny); return true;
    }
    private void polvo(int x, int y, int i, byte m) {
        if (tabla.flota[m] > 0 && suerte(tabla.flota[m])) { if (libre(x, y + 1) || libre(x - 1, y + 1) || libre(x + 1, y + 1)) despierta(x, y); return; } // flota: baja de a poco
        if (caer(x, y, i, m)) return; int d = (azar() & 64) == 0 ? 1 : -1; boolean hueco = false;
        for (int k = 0; k < 2; k++, d = -d) if (baja(m, x + d, y + 1) && baja(m, x + d, y)) { hueco = true; if (suerte(tabla.resbala[m]) && cabe(m, x + d, y + 1)) { va(x, y, x + d, y + 1); return; } }
        if (hueco || pesaMas(m, x, y + 1)) despierta(x, y);
    }
    /** Un líquido se corre hasta cuatro veces por paso: por eso llena parejo y no se amontona como la arena. */
    private void liquido(int x, int y, int i, byte m) {
        if (tabla.lento[m] > 0 && suerte(tabla.lento[m])) { if (libre(x, y + 1) || libre(x - 1, y) || libre(x + 1, y)) despierta(x, y); return; }
        for (int salto = 0; salto < 4; salto++) { fueX = -1; corre(x, y, y * ancho + x, m); if (fueX < 0 || celda[fueY * ancho + fueX] != m) return; x = fueX; y = fueY; }
    }
    private int fueX, fueY; private void lleva(int x, int y, int nx, int ny) { va(x, y, nx, ny); fueX = nx; fueY = ny; }
    private void corre(int x, int y, int i, byte m) {
        if (caer(x, y, i, m)) return; int d = (tono[i] & 1) == 0 ? 1 : -1; boolean hueco = pesaMas(m, x, y + 1);
        for (int k = 0; k < 2; k++, d = -d) if (baja(m, x + d, y + 1) && baja(m, x + d, y)) { hueco = true; if (cabe(m, x + d, y + 1)) { lleva(x, y, x + d, y + 1); return; } }
        for (int k = 0; k < 2; k++, d = -d) for (int n = 1, r = tabla.reparte[m]; n <= r; n++) { if (!baja(m, x + d * n, y)) break; if (baja(m, x + d * n, y + 1)) { hueco = true; if (cabe(m, x + d * n, y)) { lleva(x, y, x + d * n, y); return; } break; } } // se corre solo si encuentra por dónde bajar: así la superficie se aquieta
        if (hueco) despierta(x, y);
    }
    /** Lo mismo que «cabe», pero sin azar: si por ahí hay salida, la celda no debe dormirse. */
    private boolean baja(byte m, int x, int y) { return libre(x, y) || pesaMas(m, x, y); }
    private boolean libre(int x, int y) { if (!dentro(x, y)) return false; byte f = tabla.familia[celda[y * ancho + x]]; return f == VACIO || f == GAS || f == FUEGO; }
    private boolean sube(byte m, int x, int y) { if (!dentro(x, y)) return false; byte n = celda[y * ancho + x], f = tabla.familia[n]; return f == VACIO || f == LIQUIDO && tabla.familia[m] == GAS; }
    private void gas(int x, int y, int i, byte m) {
        despierta(x, y); if (tabla.vida[m] > 0 && (azar() & 1) == 0 && --vida[i] <= 0) { acaba(x, y, m); return; } if (y == 0 && abierta) { poner(x, y, VACIO); return; }
        if (tabla.lento[m] > 0 && suerte(tabla.lento[m])) return; int d = (azar() & 32) == 0 ? 1 : -1;
        if (sube(m, x, y - 1) && (azar() & 7) > 1) va(x, y, x, y - 1); else if (sube(m, x + d, y - 1)) va(x, y, x + d, y - 1); else if (sube(m, x - d, y - 1)) va(x, y, x - d, y - 1); else if (libre(x + d, y) && que(x + d, y) == VACIO) va(x, y, x + d, y);
    }
    private void fuego(int x, int y, int i, byte m) {
        despierta(x, y); int a = azar(), d = a & 3, vx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), vy = y + (d == 2 ? 1 : d == 3 ? -1 : 0); byte n = que(vx, vy);
        if (tabla.arde[n] > 0 && suerte(tabla.arde[n])) { byte q = suerte(tabla.pDeja[n]) ? tabla.deja[n] : m; poner(vx, vy, q); vez[vy * ancho + vx] = turno; } // consume a la vecina
        if (--vida[i] <= 0) { acaba(x, y, m); return; } int l = (a >>> 9) % 3 - 1; int dado = a >>> 26 & 15; boolean suelta = tabla.arde[que(x, y + 1)] > 0 ? dado == 0 : dado > 3; if (suelta && que(x + l, y - 1) == VACIO && y > 0) va(x, y, x + l, y - 1);
    }
    private void acaba(int x, int y, byte m) { poner(x, y, suerte(tabla.pMuere[m]) ? tabla.muere[m] : VACIO); }

    // ---- objetos que se mueven ----
    private byte[] gM = new byte[512], gT = new byte[512], gV = new byte[512]; private float[] gX = new float[512], gY = new float[512]; private int guardadas;
    private void guarda(int i, float x, float y) { if (guardadas == gM.length) { int n = guardadas * 2; gM = Arrays.copyOf(gM, n); gT = Arrays.copyOf(gT, n); gV = Arrays.copyOf(gV, n); gX = Arrays.copyOf(gX, n); gY = Arrays.copyOf(gY, n); } gM[guardadas] = celda[i]; gT[guardadas] = tono[i]; gV[guardadas] = vida[i]; gX[guardadas] = x; gY[guardadas++] = y; }

    /** Lleva un cuerpo a otro lugar o giro. Lo de dentro viaja con él; lo de afuera se aparta. Nada se pierde. */
    public void mover(Cuerpo c, float x, float y, float angulo) {
        x = Math.round(x); y = Math.round(y); if (c.puesto && c.x == x && c.y == y && c.angulo == angulo) return; float dy = y - c.y; guardadas = 0; double r0 = Math.toRadians(c.angulo), c0 = Math.cos(r0), s0 = Math.sin(r0);
        for (int k = 0; k < c.cuantas; k++) { int i = c.celdas[k]; int px = i % ancho, py = i / ancho; velo[i] = 0; if (c.tipos[k] == Cuerpo.PARED) { celda[i] = VACIO; fijo[i] = 0; } else if (celda[i] > PARED && tabla.familia[celda[i]] != SOLIDO) { double dx = px + .5 - c.x, ey = py + .5 - c.y; guarda(i, (float) (dx * c0 + ey * s0), (float) (-dx * s0 + ey * c0)); celda[i] = VACIO; } despierta(px, py); }
        int suyas = guardadas; c.x = x; c.y = y; c.angulo = angulo; c.puesto = true; c.cuantas = 0; double r = Math.toRadians(angulo), co = Math.cos(r), se = Math.sin(r); int[] b = c.caja();
        for (int py = Math.max(0, b[1]); py <= Math.min(alto - 1, b[3]); py++) for (int px = Math.max(0, b[0]); px <= Math.min(ancho - 1, b[2]); px++) { double dx = px + .5 - x, ey = py + .5 - y; int lx = (int) Math.floor(dx * co + ey * se + c.ejeX), ly = (int) Math.floor(-dx * se + ey * co + c.ejeY); if (lx < 0 || ly < 0 || lx >= c.ancho || ly >= c.alto) continue;
            int l = ly * c.ancho + lx, i = py * ancho + px; byte f = c.forma[l]; if (f == Cuerpo.FUERA) continue; if (f == Cuerpo.PARED) { byte q = celda[i]; if (tabla.familia[q] == SOLIDO) continue; if (q != VACIO) guarda(i, px, py); celda[i] = PARED; fijo[i] = c.imagen[l]; } else { suya[i] = true; velo[i] = c.imagen[l]; } c.agrega(i, f); despierta(px, py); }
        for (int k = 0; k < suyas; k++) ubica(k, (int) Math.floor(x + gX[k] * co - gY[k] * se), (int) Math.floor(y + gX[k] * se + gY[k] * co), true, dy > 0 ? -1 : 1);
        if (guardadas > suyas) aparta(c, suyas, dy >= 0 ? -1 : 1);
        for (int k = 0; k < c.cuantas; k++) suya[c.celdas[k]] = false;
    }
    private int[] cola = new int[0], visto = new int[0]; private int marca;
    /** Lo que el cuerpo empuja busca hueco rodeando las paredes: nunca las atraviesa. */
    private void aparta(Cuerpo c, int k, int hacia) {
        if (cola.length == 0) { cola = new int[ancho * alto]; visto = new int[ancho * alto]; } marca += 2; int de = 0, a = 0; for (int q = 0; q < c.cuantas; q++) if (c.tipos[q] == Cuerpo.PARED) visto[c.celdas[q]] = marca; // las paredes del propio cuerpo sí dejan pasar
        for (int q = k; q < guardadas; q++) { int i = (int) gY[q] * ancho + (int) gX[q]; if (visto[i] <= marca) { visto[i] = marca + 1; cola[a++] = i; } }
        while (de < a && k < guardadas) { int i = cola[de++], px = i % ancho, py = i / ancho; for (int d = 0; d < 4 && k < guardadas; d++) { int nx = px + (d == 1 ? 1 : d == 2 ? -1 : 0), ny = py + (d == 0 ? hacia : d == 3 ? -hacia : 0); if (!dentro(nx, ny)) continue; int j = ny * ancho + nx; if (visto[j] > marca || suya[j]) continue; if (visto[j] != marca && tabla.familia[celda[j]] == SOLIDO) continue; visto[j] = marca + 1; cola[a++] = j; if (celda[j] == VACIO) { pon(k++, j); despierta(nx, ny); } } }
        for (; k < guardadas; k++) ubica(k, (int) gX[k], (int) gY[k], false, hacia);
    }
    private void pon(int k, int i) { celda[i] = gM[k]; tono[i] = gT[k]; vida[i] = gV[k]; cae[i] = 0; fijo[i] = 0; }
    /** Busca el hueco más cercano, primero dentro del mismo cuerpo. */
    private void ubica(int k, int x, int y, boolean mia, int hacia) {
        for (int pasada = mia ? 0 : 1; pasada < 2; pasada++) for (int r = 0; r < (pasada == 0 ? 26 : 90); r++) for (int j = -r; j <= r; j++) { int py = y + j * hacia; if (py < 0 || py >= alto) continue; int salto = Math.abs(j) == r || r == 0 ? 1 : 2 * r; for (int q = -r; q <= r; q += salto) { int px = x + q; if (px < 0 || px >= ancho) continue; int i = py * ancho + px; if (celda[i] != VACIO || (pasada == 0 ? !suya[i] : !mia && suya[i])) continue; celda[i] = gM[k]; tono[i] = gT[k]; vida[i] = gV[k]; cae[i] = 0; despierta(px, py); return; } }
    }
    /** Lo quita de la cuadrícula y vacía lo que llevaba dentro. */
    public void quitar(Cuerpo c) { for (int k = 0; k < c.cuantas; k++) { int i = c.celdas[k]; velo[i] = 0; fijo[i] = 0; celda[i] = VACIO; despierta(i % ancho, i / ancho); } c.cuantas = 0; c.puesto = false; }
    /** Vuelve a marcarlo sin moverlo, después de cambiar su forma (por ejemplo, al sacarle el corcho). */
    public void rehacer(Cuerpo c) { if (!c.puesto) return; float a = c.angulo; c.angulo = a + .001f; mover(c, c.x, c.y, a); }
    /** Cuánto material hay dentro de un cuerpo. */
    public int dentroDe(Cuerpo c, byte m) { int n = 0; for (int k = 0; k < c.cuantas; k++) if (c.tipos[k] == Cuerpo.DENTRO && celda[c.celdas[k]] == m) n++; return n; }
    /** Llena un cuerpo desde el fondo, según hacia dónde esté girado. */
    public int llenar(Cuerpo c, byte m, int n) { int p = 0; for (int y = alto - 1; y >= 0 && p < n; y--) for (int k = 0; k < c.cuantas && p < n; k++) if (c.tipos[k] == Cuerpo.DENTRO && c.celdas[k] / ancho == y && celda[c.celdas[k]] == VACIO) { poner(c.celdas[k] % ancho, y, m); p++; } return p; }

    // ---- dibujo: una sola textura ----
    /** Pinta en «px» (AARRGGBB, ancho × alto) solo lo que cambió. Devuelve si cambió algo. */
    public boolean pintar(int[] px) {
        if (!haySucio) return false; haySucio = false;
        for (int y = sucio[1]; y <= sucio[3]; y++) for (int x = sucio[0], i = y * ancho + x; x <= sucio[2]; x++, i++) {
            byte m = celda[i]; int c = fijo[i]; if (c == 0 && m != VACIO) { int[] q = tabla.color[m]; int n = tono[i]; if (tabla.vida[m] > 0) n = Math.max(0, q.length - 1 - vida[i] * q.length / (tabla.vida[m] + 1)); c = q[n % q.length]; if (tabla.cresta[m] != 0 && y > 0) { byte f = tabla.familia[celda[i - ancho]]; if (f == VACIO || f == GAS) c = tabla.cresta[m]; } }
            if (velo[i] != 0) c = encima(c, velo[i]); px[i] = c;
        }
        return true;
    }
    private static int encima(int a, int b) { int f = b >>> 24, fa = a >>> 24; if (fa == 0) return b; int r = 0; for (int s = 0; s < 24; s += 8) r |= ((a >>> s & 255) * (255 - f) + (b >>> s & 255) * f) / 255 << s; return Math.max(fa, f) << 24 | r; }
}
