package nexo.motor;

import java.io.IOException;
import java.util.*;
import nexo.nuevo.Cara;

/** La máscara en su versión base: hierro negro de pie sobre la arena, con el rostro puesto en el juego, y tres trozos de costra para llevar a la frente. Gemelo de «MascaraBloques». */
public final class MascaraBase extends ArtefactoBase {
    private static final int N = 3; private static final float P = .4f, CX = 9, PIE = 2.1f; private static final float[] LUGAR = {3.6f, 9, 14.4f};
    private static final String[][] ESPECIE = {{"#######", "#.....#", "#.#.#.#", "#.....#", "#..#..#", "#.###.#", "#######"}, {".#####.", "#.....#", "#.#.#.#", "#.....#", ".#.#.#.", ".#####.", "..#.#.."}, {"#.....#", ".#...#.", "#.###.#", ".#####.", "#.###.#", ".#...#.", "#.....#"}}; private static final int[] TINTA = {0x6cae5c, 0xe4e0d4, 0xd0483c};
    private final Cara rostro; private final Parte cara = parte("máscara"); private final Parte[] trozo = new Parte[N]; private final float[][] va = new float[N][3]; private final byte arena, viva, sube, gris, negra, costra; private int lleva = -1, dentro = -1; private float dedoX, dedoY, miraX, miraY, baja, brota;

    public MascaraBase(Escena e, Recursos rec) throws IOException {
        super(e, rec, "soberano_de_la_sima", "máscara", mesa(18, 1, 9, 0x1e1d26, 0x2a2934, 0x0e0d13).ordenar(), 72, 60, .25f, 0, 1.05f, 2.4f); rostro = new Cara(rec::leer); alto = 15.4f; arena = de("arena"); viva = de("arena_viva"); sube = de("arena_sube"); gris = de("arena_gris"); negra = de("arena_negra"); costra = de("costra");
        Malla m;
        for (int k = 0; k < N; k++) { trozo[k] = parte("trozo " + k); m = trozo[k].m; m.caja(0, 0, 0, 2.5f, 2.3f, 1.1f, .3f, .1f, Malla.rgb(0x2a2638)); m.caja(-.95f, -.85f, .1f, 1.1f, .9f, 1.2f, .2f, .1f, Malla.rgb(0x3b3854)); m.caja(.95f, .8f, .1f, .9f, 1, 1.2f, .2f, .1f, Malla.rgb(0x35314b)); m.caja(1.05f, -.35f, .35f, .28f, 1.1f, .7f, .08f, .1f, Malla.rgb(0xa074f7, .8f)); relieve(m, ESPECIE[k], -.8f, -.8f, .5f, .23f, .22f, Malla.rgb(TINTA[k], .12f)); m.listo(); }
        rostro.vive(0); arma();
    }
    private void gesto(String n) { rostro.gesto(n); }
    /** Vuelve a poner las caras: solo cuando algo saltó. */
    private void arma() { Malla m = cara.m; m.vaciar(); rostro.arma(P, (q, nx, ny, nz, color, luz) -> { float tx = q[3] - q[0], ty = q[4] - q[1], tz = q[5] - q[2], l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-6f; int c = Malla.rgb(color, luz ? .85f : 0), a = m.nv; for (int i = 0; i < 4; i++) m.punto(q[i * 3], q[i * 3 + 1], q[i * 3 + 2], nx, ny, nz, tx / l, ty / l, tz / l, i == 1 || i == 2 ? .03f : 0, i > 1 ? .03f : 0, c); m.cuadro(a, a + 1, a + 2, a + 3); }); m.listo(); }

    String clave() { return "incrustar"; } byte[] datos() { return new byte[] {(byte) Math.max(0, dentro)}; } String[] letreros() { return new String[] {"Sacarlo", "Otro trozo"}; } @Override boolean medias() { return false; }
    @Override float frente() { return Z + 3.1f; } @Override boolean plano(byte q) { return q == costra || q == sube; } @Override float grueso() { return 1.1f; }
    private static final float FX = CX, FY = PIE + (Cara.FRENTE - Cara.ABAJO) * P; /** El trozo tomado va por delante de la máscara. */ private static final float DELANTE = 6.2f;
    @Override void empezar() { dentro = lleva = -1; for (int k = 0; k < N; k++) { va[k][0] = LUGAR[k]; va[k][1] = 2.3f; va[k][2] = 7.4f; } materia.vaciar(); siembra(); }
    /** Dos montones a los lados: la arena que falta por prestar. */
    private void siembra() { for (int x = 0; x < an; x++) { int h = Math.round(4 + 5 * (float) Math.pow(Math.abs(x - 35.5f) / 36, 2) + 2 * Mate.azar(x / 3, 1, 88)); for (int y = al - h; y < al; y++) if (materia.que(x, y) == NADA) materia.poner(x, y, Mate.azar(x, y, 89) > .94f ? viva : arena); } }
    @Override void toma(float x, float y, float asp) { if (es("listo")) return; int k = -1; float d = 1; for (int i = 0; i < N; i++) { float q = lejos(x, y, asp, va[i][0], va[i][1], va[i][2], 2); if (q < d) { d = q; k = i; } } if (k < 0) return; lleva = k; sigue(x, y, asp); poner("tomado"); }
    @Override void sigue(float x, float y, float asp) { if (lleva < 0) return; float[] q = pared(x, y, asp, DELANTE); dedoX = Mate.topar(q[0], 1, 17); dedoY = Mate.topar(q[1], 1.6f, 14); }
    @Override void suelta() { if (lleva < 0) return; int k = lleva; lleva = -1; if (Math.hypot(va[k][0] - FX, va[k][1] - FY) < 2.6f) { dentro = k; poner("listo"); } else poner("quieto"); }
    @Override boolean agarra() { return lleva >= 0; } @Override boolean encima(float x, float y, float asp) { for (int i = 0; i < N; i++) if (lejos(x, y, asp, va[i][0], va[i][1], va[i][2], 2) < 1) return true; return false; }
    @Override float[] guia(int i) { return i < N ? punto(LUGAR[i], 2.3f, 7.4f) : punto(FX, FY, DELANTE); } @Override void deshacer() { dentro = -1; poner("quieto"); } @Override void volver() { dentro = -1; for (byte b : new byte[] {gris, negra}) todo(b, arena); poner("quieto"); }
    void llega(String n) {
        gesto(n.equals("tomado") ? "desafio" : n.equals("listo") || n.equals("aceptado") ? "conjuro" : n.equals("materiales") ? "herida" : n.equals("mala") ? "abierta" : "calma"); if (n.equals("aceptado") && dentro < 0) dentro = 0;
        if (n.equals("materiales")) { todo(arena, gris); todo(viva, gris); } else if (n.equals("mala")) brota = 1.6f; else if (n.equals("aceptado")) brota = 2.4f; if (n.equals("quieto")) siembra();
    }
    void vive(float dt) {
        float s = 1 - (float) Math.exp(-dt * 7), px = lleva >= 0 ? va[lleva][0] - CX : 0, py = lleva >= 0 ? va[lleva][1] - 7 : es("materiales") ? -6 : 0; miraX += (px - miraX) * s; miraY += (py - miraY) * s; baja += ((es("materiales") ? 1 : 0) - baja) * s; float t = es("lugar") && reloj < 1.3f ? 5 * (float) Math.sin(reloj * 40) * (1.3f - reloj) : 0;
        cara.en(Mate.mover(CX, PIE, Z), Mate.girar(1, Mate.topar(miraX * 2.4f, -16, 16) + t), Mate.girar(0, Mate.topar(-miraY * 1.1f, -7, 12) - 2)); rostro.mira(miraX * .16f, miraY * .16f); if (rostro.vive(dt)) arma();
        for (int k = 0; k < N; k++) { boolean este = k == lleva, puesta = k == dentro && !es("lugar"); float tx = este ? dedoX : puesta ? FX : LUGAR[k], ty = este ? dedoY : puesta ? FY : 2.3f, tz = este ? DELANTE : puesta ? Z + 2.6f : 7.4f, f = Math.min(1, dt * (este ? 22 : 9)); va[k][0] += (tx - va[k][0]) * f; va[k][1] += (ty - va[k][1]) * f; va[k][2] += (tz - va[k][2]) * f; float g = puesta ? .62f : este ? 1.12f : 1, me = este || puesta ? 0 : 4 * Mate.vaiven(vivo * .6f + k * 2); trozo[k].en(Mate.mover(va[k][0], va[k][1], va[k][2]), Mate.girar(0, este || puesta ? 0 : -28), Mate.girar(2, me), Mate.escalar(g, g, g)); }
        if (lleva >= 0 && r.nextInt(3) == 0) materia.echar((int) columna(va[lleva][0]) + en(-4, 4), (int) fila(va[lleva][1] - 1.4f), costra);
        if (es("quieto") || es("tomado")) { float v = .5f + .5f * Mate.vaiven(vivo * 2.2f); if (es("tomado")) for (int i = 0; i < 14; i++) { double a = i * Math.PI / 7 + vivo; seña(FX + 2.1f * (float) Math.cos(a), FY + 2.1f * (float) Math.sin(a), Z + 3, .24f, 0xa074f7, .35f + .6f * v); } }
        if (brota > 0) { brota -= dt; if (es("aceptado")) { for (int i = 0; i < 3; i++) { int x = r.nextBoolean() ? en(2, 17) : en(54, an - 3); materia.echar(x, al - 12 - en(0, 8), sube); } todo(arena, viva, .02f); } else { int x = Math.round(columna(CX + 2.1f)); echar(negra, x - 1, (int) fila(PIE + 26 * P), x + 1, (int) fila(PIE + 6 * P), 3); } }
        if (es("quieto") && materia.contar(viva) > 60) todo(viva, arena, .03f);
    }
    float luz(byte q) { return q == viva ? .7f : q == sube ? .5f : q == costra ? .1f : 0; } float[] foco() { return new float[] {CX, 8, Z + 5, es("aceptado") || es("listo") ? 70 : 34}; }
}
