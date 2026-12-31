package nexo.motor;

import java.io.IOException;
import java.util.Arrays;
import nexo.materia.*;

/** Cinturón de frascos en su versión base: correa de cuero entre dos postes, cuatro frascos de vidrio con su líquido y hebilla de cobre. Gemelo de «CinturonBloques». */
public final class CinturonBase extends ArtefactoBase {
    private static final int N = 4, ALTO = 7, BAJO = 31; private final Cuerpo[] f = new Cuerpo[N]; private final Parte[] vidrio = new Parte[N]; private final int[] orden = {0, 1, 2, 3}, cabe = new int[N]; private final float[] fx = new float[N], fy = new float[N], ang = new float[N]; private final byte[] liq = new byte[N], aire = new byte[N]; private final byte turbio, poso, humo; private final Parte correa = parte("correa"), aguja = parte("aguja"); private float pin = -55, dedoX; private int lleva = -1; private boolean sucio; private static final byte[] BASE = {0, 1, 2, 3};
    public CinturonBase(Escena e, Recursos rec) throws IOException {
        super(e, rec, "alquimista_errante", "cinturón de frascos", postes(), 74, 55, .25f, .6f, 1, 3.6f); turbio = de("turbio"); poso = de("poso"); humo = de("humo"); alto = 16;
        for (int k = 0; k < N; k++) { liq[k] = de("brebaje" + k); aire[k] = de("aliento" + k); f[k] = frasco(k); vidrio[k] = parte("frasco " + k); soplar(k); int n = 0; for (byte b : f[k].forma) if (b == Cuerpo.DENTRO) n++; cabe[k] = Math.round(n * .7f); fx[k] = lugar(k); fy[k] = ALTO; materia.mover(f[k], fx[k], fy[k], 0); materia.llenar(f[k], liq[k], cabe[k]); }
        Malla m = correa.m; int c = Malla.rgb(0x74482a), o = Malla.rgb(0x5a321a), h = Malla.rgb(0xeee2c6), d = Malla.rgb(0xd08656), s = Malla.rgb(0xa86434); float y = Y(3.5f); m.caja(9.4f, y, Z, 17.6f, 1.9f, .4f, .12f, .1f, c); for (int k = 0; k < 2; k++) m.caja(9.4f, y + (k == 0 ? .8f : -.8f), Z + .16f, 17.6f, .22f, .26f, .05f, .1f, o); for (int i = 0; i < 26; i++) m.caja(1.4f + i * .64f, y + .55f, Z + .22f, .34f, .09f, .06f, .02f, .1f, h); for (int k = 0; k < N; k++) m.caja(X(lugar(k)), y - .1f, Z + .45f, 1.5f, 2.3f, .5f, .14f, .1f, o).caja(X(lugar(k)), y + .1f, Z + .74f, .36f, .36f, .1f, .08f, .1f, d);
        float bx = X(64); for (int k = -1; k <= 1; k += 2) m.caja(bx, y + k * 1.35f, Z + .5f, 3.4f, .5f, .7f, .14f, .1f, d).caja(bx + k * 1.45f, y, Z + .5f, .5f, 3.0f, .7f, .14f, .1f, k < 0 ? s : d); m.listo(); aguja.m.caja(-1.45f, 0, 0, 3.0f, .34f, .3f, .1f, .1f, Malla.rgb(0xeaa97e)); aguja.m.listo();
    }
    private static float lugar(int i) { return 8 + i * 15; }
    private static Maqueta postes() { Maqueta m = mesa(20, 16, 8, 0x7a5230, 0x946a40, 0x2e1a0c); for (int s = 0; s < 2; s++) { int x = s * 19; m.caja(x, 1, 3, x, 15, 3, 0x624226); m.pon(x, 15, 3, 0x7a5634).pon(x, 1, 2, 0x4a301a).pon(x, 1, 4, 0x4a301a); } for (int x = 0; x < 20; x++) m.pon(x, 15, 3, 0x7a5634); for (int k = 0; k < 4; k++) m.caja(2 + k, 1, 6, 2 + k, 1, 7, k % 2 == 0 ? 0xe2d2b0 : 0xa08660); return m.ordenar(); }
    private static float medio(int k, float y) { if (y < 7) return 2; switch (k) { case 0: return Math.min(6, (float) Math.sqrt(Math.max(4, 36 - (y - 14.5f) * (y - 14.5f)))); case 1: return y < 8 ? 3 : 4; case 2: return Math.min(5.4f, 2 + (y - 6) * .36f); default: return y < 8 ? 3.5f : 5.2f; } }
    private static Cuerpo frasco(int k) { Cuerpo c = new Cuerpo(16, 23); c.ejeY = 2; for (int y = 0; y < 23; y++) for (int x = 0; x < 16; x++) { float q = Math.abs(x + .5f - 8), d = medio(k, y); int i = y * 16 + x; if (y >= 2 && y < 21 && q < d) c.forma[i] = Cuerpo.DENTRO; else if (y < 2 && q < 2) c.forma[i] = Cuerpo.PARED; } // pared de dos granos: al inclinarse no se cuela nada
        for (int y = 2; y < 23; y++) for (int x = 0; x < 16; x++) if (c.forma[y * 16 + x] == Cuerpo.FUERA) for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) if (x + a >= 0 && x + a < 16 && y + b >= 0 && y + b < 23 && c.forma[(y + b) * 16 + x + a] == Cuerpo.DENTRO) c.forma[y * 16 + x] = Cuerpo.PARED; return c; }
    /** Vidrio de borde azul oscuro a un lado y claro al otro, con collar de cobre y corcho: el mismo de los frascos del libro. */
    private void soplar(int k) {
        Malla m = vidrio[k].m; int azul = Malla.rgb(0x2b3c58), claro = Malla.rgb(0xcfdfe8, .12f); for (int y = 2; y < 21; y += 2) { float d = (medio(k, y) + medio(k, Math.min(20, y + 1))) / 2, b = (2 - y - 1) * C; for (int s = -1; s <= 1; s += 2) m.caja(s * (d + .5f) * C, b, 0, .26f, 2 * C + .03f, .55f, .05f, .1f, s < 0 ? claro : azul); } float d = medio(k, 20); m.caja(0, (2 - 21.4f) * C, 0, (2 * d + 1.6f) * C, .26f, 1.5f, .08f, .1f, azul);
        m.en(Mate.mover(0, -.35f, 0)).torno(new float[] {.5f, -.3f, .78f, -.25f, .78f, .15f, .5f, .2f}, 12, .1f, Malla.rgb(0xb8763e)); m.en(Mate.mover(0, 0, 0)).torno(new float[] {.42f, -.1f, .5f, .5f, .44f, .62f, 0, .62f}, 12, .1f, Malla.rgb(0xc89a5a)); m.en(); m.listo();
    }
    private int donde(int k) { for (int i = 0; i < N; i++) if (orden[i] == k) return i; return 0; }
    private void coloca() { for (int k = 0; k < N; k++) materia.mover(f[k], Math.round(lugar(donde(k))), BAJO, 0); for (int k = 0; k < N; k++) { for (byte b : new byte[] {turbio, poso, liq[k]}) todo(b, NADA); fx[k] = lugar(donde(k)); fy[k] = ALTO; ang[k] = 0; materia.mover(f[k], fx[k], fy[k], 0); } for (int k = 0; k < N; k++) materia.llenar(f[k], liq[k], cabe[k]); }
    String clave() { return "cinturon"; } byte[] datos() { byte[] d = new byte[N]; for (int i = 0; i < N; i++) d[i] = (byte) orden[i]; return d; } String[] letreros() { return new String[] {"Abrir hebilla", "Otro orden"}; } @Override boolean medias() { return false; }
    @Override void empezar() { for (int i = 0; i < N; i++) orden[i] = i; sucio = true; }
    /** Un frasco se descuelga, pasa por debajo de los demás y se cuelga donde lo sueltan. Tocar la hebilla la cierra. */
    @Override void toma(float x, float y, float asp) { if (es("listo")) return; if (lejos(x, y, asp, X(64), Y(3.5f), Z + .5f, 2.4f) < 1) { poner("listo"); return; } float[] q = pared(x, y, asp, Z); float c = columna(q[0]); int j = (int) Mate.topar(Math.round((c - 8) / 15), 0, N - 1); if (Math.abs(c - lugar(j)) > 7 || quietos() >= 0) return; lleva = orden[j]; dedoX = c; poner("tomado"); }
    private int quietos() { for (int k = 0; k < N; k++) if (Math.abs(fx[k] - lugar(donde(k))) > 1 || fy[k] > ALTO + 1) return k; return -1; }
    @Override void sigue(float x, float y, float asp) { if (lleva < 0) return; dedoX = Mate.topar(columna(pared(x, y, asp, Z)[0]), 7, 54); if (fy[lleva] < BAJO - 1) return; int j = (int) Mate.topar(Math.round((dedoX - 8) / 15), 0, N - 1), de = donde(lleva); while (de != j) { int s = de < j ? 1 : -1; orden[de] = orden[de + s]; de += s; } orden[j] = lleva; }
    @Override boolean encima(float x, float y, float asp) { for (int j = 0; j < N; j++) if (lejos(x, y, asp, X(lugar(j)), Y(20), Z, 1.9f) < 1) return true; return false; }
    @Override void suelta() { if (lleva >= 0) { lleva = -1; poner("quieto"); } }
    @Override float[] guia(int i) { return i < N ? punto(X(lugar(i)), Y(20), Z) : punto(X(64), Y(3.5f), Z + .5f); }
    void llega(String n) {
        if (n.equals("quieto") && sucio) { sucio = false; coloca(); }
        if (no()) sucio = true;
        if (n.equals("materiales")) todo(liq[orden[0]], poso); else if (n.equals("mala")) for (byte b : liq) todo(b, turbio, .85f);
    }
    void vive(float dt) {
        if (es("quieto")) { float v = .5f + .5f * Mate.vaiven(e.hora * 2.2f); for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8; seña(X(64) + 2.5f * (float) Math.cos(a), Y(3.5f) + 2.2f * (float) Math.sin(a), Z + .9f, .24f, 0xffb070, .2f + .6f * v); } }
        for (int k = 0; k < N; k++) { boolean este = k == lleva; float ax = fx[k], tx = este ? fy[k] > BAJO - 1 ? dedoX : fx[k] : lugar(donde(k)), ty = este || fy[k] > ALTO + 1 && Math.abs(fx[k] - tx) > 1 ? BAJO : ALTO, v = 110 * dt; fx[k] += Mate.topar((tx - fx[k]) * Math.min(1, dt * 12), -v, v); fy[k] += Mate.topar((ty - fy[k]) * Math.min(1, dt * 12), -v, v); if (Math.abs(ty - fy[k]) < .3f) fy[k] = ty; if (Math.abs(tx - fx[k]) < .3f) fx[k] = tx; ang[k] += (Mate.topar((fx[k] - ax) / Math.max(.001f, dt) * .55f, -13, 13) - ang[k]) * Math.min(1, dt * 7); float s = es("lugar") && reloj < 1.6f ? 6 * (float) Math.sin(reloj * 24 + k * 2) * (1 - reloj / 1.6f) : 0; int a = Math.round(ang[k] + s); materia.mover(f[k], Math.round(fx[k]), Math.round(fy[k]), a); vidrio[k].en(Mate.mover(X(Math.round(fx[k])), Y(Math.round(fy[k])), Z), Mate.girar(2, -a)); }
        if (es("aceptado") && reloj < 3.2f) for (int i = 0; i < N; i++) if (reloj > i * .3f && r.nextInt(3) == 0) materia.echar((int) lugar(i) + en(-2, 2), ALTO - 3, aire[orden[i]]); if (es("mala") && reloj < 2 && r.nextInt(3) == 0) materia.echar((int) lugar(r.nextInt(N)) + en(-2, 2), ALTO - 3, humo);
        for (byte b : liq) materia.sacar(b, 1, 0, al - 3, an - 1, al - 1); materia.sacar(turbio, 1, 0, al - 3, an - 1, al - 1);
        boolean cerrado = es("listo") || es("aceptado") || es("materiales") || es("mala"); pin += ((cerrado ? 0 : -55) - pin) * (1 - (float) Math.exp(-dt * 9)); aguja.en(Mate.mover(X(64) + 1.5f, Y(3.5f), Z + .95f), Mate.girar(2, pin));
    }
    @Override float frente() { return Z + .8f; } @Override boolean plano(byte q) { for (byte b : aire) if (q == b) return true; return false; }
    float luz(byte q) { for (int k = 0; k < N; k++) if (q == liq[k]) return es("aceptado") ? .38f : .2f; else if (q == aire[k]) return .5f; return 0; } float[] foco() { return new float[] {9, 7, Z + 2, es("aceptado") ? 60 : 30}; }
}
