package nexo.motor;

import java.io.IOException;
import java.util.Arrays;

/** Corte de sombras en su versión base: tres escalones de piedra negra entre dos torres negras y vino con llamas negras y cinco sombras coronadas que cambian de fila. Gemela de «CorteBloques». */
public final class CorteBase extends ArtefactoBase {
    private static final int N = 5, ADELANTE = 0, DETRAS = 1, DESCANSA = 2; private static final int[] MEDIO = {3, 5, 5, 4, 3}, TALLA = {33, 26, 24, 29, 17}; private static final float[] ALTO = {2, 5, 8}, PIE = {7.0f, 4.4f, 1.7f}; private static final float FRENTE = 8.6f, SUBE = .29f;
    private final int[] fila = new int[N], cara = {-1, -1, -1, -1, -1}; private final float[] fy = new float[N], fz = new float[N], hunde = new float[N], seca = new float[N]; private final Parte[] sombra = new Parte[N]; private final byte humo, jiron, chispa, luz, vino, honda, gris; private int lleva = -1, floja = -1; private float dx, dy;
    public CorteBase(Escena e, Recursos rec) throws IOException {
        super(e, rec, "monarca_del_abismo", "corte de sombras", tablero(), 76, 58, .25f, .5f, .9f, FRENTE); alto = 15; humo = de("sombra"); jiron = de("jiron"); chispa = de("chispa_cristal"); luz = de("luz_cristal"); vino = de("llama_vino"); honda = de("llama_honda"); gris = de("polvo_gris"); for (int k = 0; k < N; k++) { sombra[k] = parte("sombra " + k); Arrays.fill(fila, DESCANSA); lugar(k, 1); moldear(k, 0); }
        for (int k = 0; k < 3; k++) for (int x = 8; x < an - 8; x++) if (Math.floorMod(x - 8, 12) > 1) materia.poner(x, canto(k), PARED); for (int y = 8; y < al; y++) { materia.poner(7, y, PARED); materia.poner(an - 8, y, PARED); }
    }
    private static Maqueta tablero() {
        Maqueta m = mesa(20, 14, 9, 0x380f18, 0x1c0a0f, 0x1d060b); int[] alto = {8, 5, 2}, negra = {0x4e4044, 0x5a4b4f}; for (int f = 0; f < 3; f++) for (int z = f * 3; z < f * 3 + 3; z++) for (int x = 2; x < 18; x++) for (int y = 1; y < alto[f]; y++) m.pon(x, y, z, y == alto[f] - 1 ? 0xa29498 : negra[(x / 2 + y) % 2]);
        for (int s = 0; s < 2; s++) { int a = s == 0 ? 0 : 18; m.caja(a, 1, 3, a + 1, 5, 6, 0x1c0a0f).caja(a, 6, 4, a + 1, 8, 5, 0x3e101c).caja(a + s, 9, 4, a + s, 10, 4, 0x6e1a2e); m.pon(a + s, 11, 4, 0xd02a4a, .85f).pon(a + s, 12, 4, 0x0c0408); m.pon(a + 1 - s, 4, 6, 0xa01c38, .4f).pon(a + 1 - s, 1, 7, 0x6f6a6b).pon(a + 1 - s, 2, 7, 0x524c4e).pon(a + 1 - s, 3, 7, 0x6f6a6b); } return m.ordenar();
    }
    String clave() { return "formacion"; } byte[] datos() { byte[] d = new byte[N]; for (int k = 0; k < N; k++) d[k] = (byte) fila[k]; return d; } String[] letreros() { return new String[] {es("listo") ? "Detener" : "A descansar", "Otra orden"}; }
    private boolean todas() { for (int f : fila) if (f != DESCANSA) return false; return true; }
    @Override void empezar() { Arrays.fill(fila, DESCANSA); lleva = floja = -1; } @Override void deshacer() { if (es("listo")) poner("tomado"); else { empezar(); poner("quieto"); } } @Override void volver() { if (es("lugar")) Arrays.fill(fila, DESCANSA); floja = -1; poner(todas() ? "quieto" : "tomado"); }
    @Override boolean medias() { return es("tomado") && lleva < 0; }
    /** Cada sombra se arrastra a su escalón; tocar una de las dos torres da la orden. */
    @Override void toma(float x, float y, float asp) { if (es("listo")) return; int k = quien(x, y, asp); if (k >= 0) { lleva = k; poner("tomado"); sigue(x, y, asp); } else if (!todas()) for (int s = 0; s < 2; s++) if (lejos(x, y, asp, 1 + s * 18, 7.5f, 4.5f, 2) < 1) { poner("listo"); return; } }
    private int quien(float x, float y, float asp) { int m = -1; float d = 1; for (int k = 0; k < N; k++) { float q = lejos(x, y, asp, centro(k), fy[k] - hunde[k] + TALLA[k] * .055f, fz[k], 1.7f); if (q < d) { d = q; m = k; } } return m; }
    @Override void sigue(float x, float y, float asp) { if (lleva < 0) return; float[] q = pared(x, y, asp, 7.5f); dx = Mate.topar(q[0], 2.5f, 17.5f); dy = Mate.topar(q[1] - TALLA[lleva] * .055f, 2, 12); int m = 0; float d = 9; for (int f = 0; f < 3; f++) { float[] w = punto(centro(lleva), ALTO[f] + TALLA[lleva] * .055f, PIE[f]), s = e.enPantalla(w[0], w[1], w[2], asp); if (Math.abs(s[1] - y) < d) { d = Math.abs(s[1] - y); m = f; } } fila[lleva] = m; }
    @Override void suelta() { if (lleva < 0) return; int k = lleva; lleva = -1; echar(humo, gx(k) - 4, gy(k) - 4, gx(k) + 4, gy(k), 22); poner(todas() ? "quieto" : "tomado"); }
    @Override boolean encima(float x, float y, float asp) { return quien(x, y, asp) >= 0; }
    /** 0 a 4: las sombras; 5 a 7: los escalones, de adelante hacia atrás; 8: la torre. */
    @Override float[] guia(int i) { return i < N ? punto(centro(i), fy[i] - hunde[i] + TALLA[i] * .055f, fz[i]) : i < 8 ? punto(centro(2), ALTO[i - 5] + 1.5f, PIE[i - 5]) : punto(1, 7.5f, 4.5f); }
    private int renglon(float y) { return al - Math.round((y - Y0) / C); } private int canto(int k) { return renglon(ALTO[k] + (FRENTE - 3 * (3 - k)) * SUBE) ; }
    private static float centro(int k) { return 4 + k * 3; } private int gx(int k) { return Math.round((centro(k) - X0) / C); } private int gy(int k) { return renglon(fy[k] + (FRENTE - fz[k]) * SUBE); }
    private static void bl(Malla m, float x, float y, float z, float an, float al, float fo, int c) { m.caja(x + an / 2, y + al / 2, z + fo / 2, an, al, fo, 1, .06f, c); }
    /** Las mismas cinco siluetas de Bloques, con cantos suaves. Sin ojos, por corrección: se nota que despiertan por la corona. Cara 0 duerme, 1 despierta, 2 encendida, 3 quemada. */
    private void moldear(int k, int q) {
        if (cara[k] == q) return; cara[k] = q; Malla m = sombra[k].m; m.vaciar(); int s = Malla.rgb(q == 3 ? 0x240a16 : 0x250a10), b = Malla.rgb(q == 3 ? 0x3a0e20 : 0x200b11); float cx = 0, cy = 0, w = 9;
        switch (k) {
            case 0: bl(m, -7, 0, -5, 14, 9, 10, s); bl(m, -5, 8, -4, 10, 10, 8, s); bl(m, -7, 16, -5, 14, 4, 10, b); bl(m, -4, 20, -4, 8, 8, 8, s); cy = 28; break;
            case 1: bl(m, -9, 0, -5, 7, 7, 9, s); bl(m, 2, 0, -5, 7, 7, 9, s); bl(m, -9, 6, -5, 18, 10, 10, s); bl(m, -14, 10, -6, 28, 6, 12, b); bl(m, -14, 3, -4, 5, 8, 8, s); bl(m, 9, 3, -4, 5, 8, 8, s); bl(m, -4, 15, -3, 8, 6, 8, s); cy = 21; break;
            case 2: bl(m, -10, 0, -5, 9, 9, 9, s); bl(m, -11, 8, -5, 14, 11, 10, s); bl(m, -9, 17, -4, 9, 4, 8, b); bl(m, 1, 7, -1, 5, 6, 6, s); bl(m, 4, 6, 0, 8, 7, 8, s); bl(m, 3, 0, -2, 3, 9, 3, b); cx = 8; cy = 13; break;
            case 3: bl(m, -7, 0, -5, 14, 8, 9, s); bl(m, -9, 7, -5, 18, 8, 10, b); bl(m, -5, 15, -4, 10, 8, 8, s); for (int g = -1; g <= 1; g += 2) { bl(m, g > 0 ? 5 : -10, 19, -2, 5, 4, 4, b); bl(m, g > 0 ? 8 : -12, 21, -2, 4, 7, 4, b); bl(m, g > 0 ? 10 : -13, 26, -2, 3, 6, 3, b); } cy = 23; break;
            default: bl(m, -5, 0, -4, 10, 6, 8, s); bl(m, -5, 5, -4, 10, 7, 9, b); cy = 12; w = 11;
        }
        int c = q == 0 ? Malla.rgb(0x5a1424) : q == 1 ? Malla.rgb(0xfb4a6f, .6f) : q == 2 ? Malla.rgb(0xdec4c9, .95f) : Malla.rgb(0x8a1c3c, .3f); float z = k == 2 ? 0 : -4; bl(m, cx - w / 2, cy, z, w, 2, 8, c); for (int g = -1; g <= 1; g++) { bl(m, cx + g * (w / 2 - 1) - 1, cy + 1, z + 5, 2.2f, g == 0 ? 6 : 4, 2.2f, c); if (g != 0) bl(m, cx + g * (w / 2 - 1) - 1, cy + 1, z, 2.2f, 4, 2.2f, c); } m.listo();
    }
    void llega(String n) { if (n.equals("materiales")) for (int k = N - 1; k >= 0; k--) if (fila[k] != DESCANSA) floja = k; if (n.equals("lugar")) for (int k = 0; k < N; k++) lugar(k, 1); if (n.equals("aceptado")) for (int k = 0; k < N; k++) if (fila[k] == ADELANTE) echar(chispa, gx(k) - 3, gy(k) - TALLA[k] * 2 / 5 - 4, gx(k) + 3, gy(k) - TALLA[k] * 2 / 5 + 2, 14); }
    private void lugar(int k, float q) { int f = es("lugar") && reloj > .1f ? DESCANSA : fila[k]; float ty = ALTO[f], tz = PIE[f] + (es("aceptado") && f == ADELANTE ? 1.1f : 0), th = f == DESCANSA ? es("lugar") ? 1.3f : .8f : 0; if (k == lleva) { ty = dy; tz = 7.5f; th = 0; q = Math.min(1, q * 2); } fy[k] += (ty - fy[k]) * q; fz[k] += (tz - fz[k]) * q; hunde[k] += (Math.min(th, TALLA[k] * .06f) - hunde[k]) * q; seca[k] += ((k == floja ? 1 : 0) - seca[k]) * Math.min(1, q * .35f); }
    void vive(float dt) {
        float v = .5f + .5f * Mate.vaiven(e.hora * 2.4f); if (es("quieto") || es("tomado")) { if (todas() && lleva < 0) for (int k = 0; k < N; k++) seña(centro(k), fy[k] + 2.6f + .3f * v, fz[k] + .4f, .3f, 0xdec4c9, v); else if (lleva >= 0) for (int i = -3; i <= 3; i++) seña(centro(lleva) + i * .42f, ALTO[fila[lleva]] + .2f, 3 * (3 - fila[lleva]) + .1f, .3f, 0xeedfe2, .5f + .5f * v); else for (int s = 0; s < 2; s++) for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6 + e.hora; seña(1 + s * 18 + 1.7f * (float) Math.cos(a), 11.6f + .5f * v, 4.5f + 1.7f * (float) Math.sin(a), .28f, 0xeedfe2, .3f + .7f * v); } }
        for (int k = 0; k < 2; k++) if (r.nextInt(3) > 0) materia.echar(k == 0 ? en(0, 6) : an - 1 - en(0, 6), Math.max(3, renglon(13)) + en(-1, 2), r.nextInt(4) == 0 ? vino : honda);
        for (int k = 0; k < N; k++) {
            lugar(k, 1 - (float) Math.exp(-dt * (es("lugar") ? 3.4f : 8))); boolean pie = fila[k] != DESCANSA || k == lleva, arde = es("mala") && pie; moldear(k, arde ? 3 : es("lugar") || !pie || seca[k] > .1f ? 0 : es("aceptado") && fila[k] == ADELANTE ? 2 : 1); int x = gx(k), y = gy(k), m = MEDIO[k], h = Math.round(TALLA[k] * .47f);
            float s = arde && reloj < 1.6f ? (float) Math.sin(reloj * 50 + k) * .08f : 0, late = pie ? .06f * Mate.vaiven(vivo * 1.6f + k * 1.3f) : 0, g = .118f; sombra[k].en(Mate.mover((k == lleva ? dx : centro(k)) + s, fy[k] - hunde[k] + late, fz[k]), Mate.girar(1, k * 6 - 12), Mate.escalar(g * (1 + seca[k] * .15f), g * Math.max(.16f, 1 - seca[k] * .84f), g));
            if (k == floja) { if (reloj < 1.3f) for (int i = 0; i < 2; i++) materia.echar(x + en(-m, m), y - en(1, Math.max(2, Math.round(h * (1 - seca[k])))), gris); continue; }
            if (r.nextFloat() < (k == lleva ? .95f : pie ? .8f : .12f)) materia.echar(x + en(-m, m), y - 1, humo); if (pie && r.nextInt(70) == 0) materia.echar(x + en(-m, m), y - en(2, h), jiron); if (es("aceptado") && fila[k] == ADELANTE && r.nextInt(14) == 0) materia.echar(x + en(-m, m), y - h - en(0, 3), luz);
            if (arde && reloj < 2.2f) for (int i = 0; i < 5; i++) materia.echar(x + en(-m, m), y - en(0, Math.round((h + 3) * Math.min(1, reloj * 1.1f))), r.nextInt(5) < 3 ? honda : vino);
        }
        materia.sacar(humo, 40, 0, al - 2, an - 1, al - 1);
    }
    @Override float frente() { return FRENTE; } @Override boolean plano(byte q) { return true; }
    float luz(byte q) { return q == chispa || q == luz ? .9f : q == vino ? .55f : 0; } float[] foco() { return new float[] {10, 8, 9, es("aceptado") ? 80 : 34}; }
}
