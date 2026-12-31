package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Botánico de Ceniza: siembro un dibujo sobre la tierra, le acerco una brasa y arde en el mismo orden. De la ceniza nace el jardín. */
final class JardinBloques extends Gesto {
    static final int MAX = 48, L = 16; private static final int SIEMBRA = 0, ESPERA = 1, ARDE = 2, NACE = 3, JARDIN = 4, AN = 208, AL = 140, CX = 8, CY = 7, X0 = 58, Y0 = 9, BX = 28, BY = 36, GRANOS = 4; private static final float PASO = .085f, FUEGO = 1.15f;
    private final byte espora, llama, pavesa, humo; private final int[] orden = new int[MAX], tandas = new int[MAX + 1]; private final float[] nace = new float[MAX]; private final boolean[] hay = new boolean[256]; private int n, nt, fase, debe; private float reloj, pasos, ux, uy, bx = BX, by = BY, apaga = 9, dibuja; private boolean siembra, brasa, llego, dijo; private String razon = ""; private final Random r = new Random(14); private final Cosa cubo;
    JardinBloques(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/jardin.txt")); ventana(AN, AL, t); conHoja(); espora = t.de("espora"); llama = t.de("llama"); pavesa = t.de("pavesa"); humo = t.de("humo"); Forma f = new Forma(); f.caja(0, 0, 0, 16, 16, 16, u.clase.pintor.de("brasa_viva"), -1, true); f.listo(); cubo = new Cosa(f, Cosa.INTERFAZ); cuenco(); debe = MAX * GRANOS;
    }
    /** Un cuenco de madera a la izquierda: las esporas que quedan son granos de verdad. */
    private void cuenco() { int[] q = u.clase.pintor.cuadro("c_tabla", 0); for (int y = 96; y < 138; y++) for (int x = 5; x < 51; x++) if (x < 8 || x > 47 || y > 134) materia.pintar(x, y, Materiales.PARED, x == 5 || x == 50 || y == 137 || y == 96 ? 0xff24140c : Lienzo.tono(q[(y & 15) * 16 + (x & 15)], x < 8 ? 1.1f : .85f)); }
    private static int lugar(int c) { return c + (c >= 8 ? 2 : 0); } private static int px(int q) { return X0 + lugar(q % L) * CX; } private static int py(int q) { return Y0 + lugar(q / L) * CY; }
    void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + n; } private void fase(int f) { fase = f; reloj = 0; hojaNueva = true; u.cambio(); }
    void boton(int i) { if (fase == JARDIN) { while (n > 0) quita(); nt = 0; fase(SIEMBRA); } else if (fase == SIEMBRA && nt > 0) { int h = tandas[--nt]; while (n > h) quita(); hojaNueva = true; u.cambio(); } }
    /** La espora vuelve volando a su cuenco. */ private void quita() { hay[orden[--n]] = false; debe += GRANOS; }
    private void siembra(float x, float y) { int a = (int) Math.floor((x - X0) / CX), b = (int) Math.floor((y - Y0) / CY); if (a < 0 || b < 0 || a > 17 || b > 17 || a == 8 || a == 9 || b == 8 || b == 9) return; int q = (b > 9 ? b - 2 : b) * L + (a > 9 ? a - 2 : a); if (hay[q] || n >= MAX) return; hay[q] = true; orden[n++] = q; int k = Math.min(debe, GRANOS); debe -= k; materia.sacar(espora, GRANOS - k, 6, 60, 49, AL - 1); hojaNueva = true; u.cambio(); }
    boolean abajo(float x, float y) { if (fase != SIEMBRA) return false; if (Math.hypot(x - BX, y - BY) < 18) { if (n == 0) return false; brasa = true; bx = x; by = y; return true; } if (x < X0 - 4) return false; siembra = true; tandas[nt++] = n; if (nt > MAX) nt = MAX; ux = x; uy = y; siembra(x, y); return true; }
    void mueve(float x, float y) {
        if (brasa) { bx = x; by = y; if (x > X0 + 4 && x < X0 + 140 && y > Y0 && y < Y0 + 126) { brasa = false; llego = false; fase(ESPERA); byte[] d = new byte[n]; for (int i = 0; i < n; i++) d[i] = (byte) orden[i]; u.pedir("sembrar", d); } return; }
        if (!siembra) return; int k = 1 + (int) (Math.hypot(x - ux, y - uy) / 3); for (int i = 1; i <= k; i++) siembra(ux + (x - ux) * i / k, uy + (y - uy) * i / k); ux = x; uy = y;
    }
    void arriba() { if (siembra && nt > 0 && tandas[nt - 1] == n) nt--; siembra = brasa = false; u.cambio(); }
    void dos(float abre, float gira) { if (siembra && nt > 0) { int h = tandas[--nt]; while (n > h) quita(); hojaNueva = true; } siembra = brasa = false; }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; apaga += dt; dibuja += dt; if (!brasa && fase != ESPERA) { float k = 1 - (float) Math.exp(-dt * 7); bx += (BX - bx) * k; by += (BY - by) * k; } boolean anima = false;
        switch (fase) {
            case ESPERA: if (llego && reloj > .4f) { llego = false; if (dijo) { razon = ""; fase(ARDE); } else { if (razon.equals("materiales")) { while (n > 0) quita(); nt = 0; } else { apaga = 0; for (int k = 0; k < 90; k++) materia.echar(Math.round(bx) - 8 + r.nextInt(16), Math.max(0, Math.round(by) - 8 + r.nextInt(14)), humo); } fase(SIEMBRA); } } break;
            case ARDE: anima = true; for (int i = 0; i < n; i++) { float t = reloj - i * PASO; if (t > 0 && t < FUEGO) { int q = orden[i], k = t < .12f ? 8 : 1; while (k-- > 0) if (r.nextInt(3) > 0 || t < .12f) materia.echar(px(q) + r.nextInt(CX), py(q) + r.nextInt(CY), llama); } } if (reloj > n * PASO + FUEGO + .7f) { for (int i = 0; i < n; i++) nace[i] = i * .035f + Pintor.az(orden[i], 1, 85) * .5f; fase(NACE); } break;
            case NACE: anima = true; if (r.nextInt(4) == 0) { int q = orden[r.nextInt(n)]; materia.echar(px(q) + 3, py(q) - 4, pavesa); } if (reloj > n * .035f + 1.6f) fase(JARDIN); break;
        }
        if (anima && dibuja > .08f) { dibuja = 0; hojaNueva = true; } if (debe > 0) { int k = Math.min(debe, 5), p = 0; for (int i = 0; i < k * 3 && p < k; i++) if (materia.echar(10 + r.nextInt(36), 92 + r.nextInt(6), espora)) p++; debe -= p; } if ((brasa || fase == ESPERA) && r.nextInt(2) == 0) materia.echar(Math.round(bx) - 5 + r.nextInt(10), Math.max(0, Math.round(by) - 9), llama);
        pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    void cosas(List<Cosa> l) { if (fase >= ARDE) return; boolean fria = apaga < 1.6f; cubo.tinte = fria ? 0xa06a6662 : 0; float q = brasa ? 0 : 1.5f * Mate.vaiven(u.hora * 2), e = brasa ? 1.05f : .9f; cubo.matriz = Mate.cadena(u.lugarPlano(x + bx, y + by + q, 40), Mate.girar(0, 28), Mate.girar(1, 35 + u.hora * 20), Mate.escalar(e, e, e), Mate.mover(-8, -8, -8)); l.add(cubo); }
    void fondo(Lienzo l, int x, int y) {}
    @Override void dibujar() {
        Lienzo h = hoja; h.teja(0, 0, AN, AL, "c_piedra", .42f, 0); h.caja(BX - 12, BY + 12, 24, 5, 0xff24140c); h.teja(BX - 11, BY + 13, 22, 3, "c_tabla", 1, 0); h.caja(BX - 4, BY + 17, 8, AL - 45 - BY, 0xff24140c); h.teja(BX - 3, BY + 17, 6, AL - 45 - BY, "c_tabla", .7f, 0); h.caja(8, 97, 40, 38, 0xff1c120c);
        h.caja(X0 - 3, Y0 - 3, 150, 132, 0xff24140c); h.teja(X0 - 2, Y0 - 2, 148, 130, "c_tronco", 1, 0); int[] hu = u.clase.pintor.cuadro("c_humus", 0), se = u.clase.pintor.cuadro("c_senda", 0); for (int j = 0; j < 126; j++) for (int i = 0; i < 144; i++) { int a = i / CX, b = j / CY; boolean senda = a == 8 || a == 9 || b == 8 || b == 9; int t = (senda ? se : hu)[(j & 15) * 16 + (i & 15)]; h.punto(X0 + i, Y0 + j, senda ? t : Lienzo.tono(t, j % CY == CY - 1 ? .55f : j % CY == 0 ? 1.25f : i % CX == CX - 1 ? .82f : 1)); }
        Integer[] o = new Integer[n]; for (int i = 0; i < n; i++) o[i] = i; Arrays.sort(o, (a, b) -> orden[a] - orden[b]);
        for (int i : o) { int q = orden[i], a = px(q), b = py(q); float t = fase == ARDE ? reloj - i * PASO : fase > ARDE ? 9 : -1; if (t < 0) { h.caja(a + 2, b + 2, 4, 3, 0xff4a6a20); h.caja(a + 2, b + 2, 3, 2, 0xffc8f07a); h.punto(a + 3, b + 1, 0xffe8ffb0); continue; } for (int k = 0; k < CX * CY; k++) { float z = Pintor.az(a + k % CX, b + k / CX, 86); h.punto(a + k % CX, b + k / CX, t < FUEGO ? z > .7f ? 0xffffb040 : z > .4f ? 0xffd8500c : 0xff3a1a10 : z > .75f ? 0xffa29c97 : z > .3f ? 0xff7a7571 : 0xff5a5450); } if (fase >= NACE && (fase == JARDIN || reloj - nace[i] > .5f)) for (int k = 0; k < CX * CY; k++) { float z = Pintor.az(a + k % CX, b + k / CX, 88); if (z > .12f) h.punto(a + k % CX, b + k / CX, z > .7f ? 0xff6ca53e : z > .4f ? 0xff5d9134 : 0xff4c7a2a); } if (fase >= NACE) planta(h, a, b, q, fase == JARDIN ? 1 : Mate.topar((reloj - nace[i]) / .9f, 0, 1)); }
    }
    /** Brote, tallo y flor: crece por escalones, como un cultivo del juego. */
    private static void planta(Lienzo h, int a, int b, int q, float t) {
        int e = (int) (t * 4); if (e == 0) return; int tipo = (int) (Pintor.az(q, 2, 87) * 4), alto = 5 + (int) (Pintor.az(q, 3, 87) * 4), c = Math.min(alto, e * alto / 3), s = a + 4, p = b + 5; for (int k = 0; k < c; k++) h.punto(s, p - k, k % 2 == 0 ? 0xff3e8a2a : 0xff5fae38); h.punto(s - 1, p - 1, 0xff6fc040); h.punto(s + 1, p - 2, 0xff6fc040); if (e > 1) { h.punto(s - 2, p - 2, 0xff4f9a2f); h.punto(s + 2, p - 3, 0xff4f9a2f); } if (e < 4) return;
        int y = p - alto; if (tipo == 3) { h.caja(s - 2, y - 2, 5, 3, 0xff57a634); h.caja(s - 1, y - 3, 3, 1, 0xff9bf04a); h.punto(s, y - 1, 0xffffe27a); return; } int f = tipo == 0 ? 0xffff9a2a : tipo == 1 ? 0xffffd23c : 0xfff2622e; h.caja(s - 1, y - 1, 3, 3, f); h.punto(s, y - 2, f); h.punto(s, y + 2, Lienzo.tono(f, .7f)); h.punto(s - 2, y, f); h.punto(s + 2, y, Lienzo.tono(f, .7f)); h.punto(s, y, 0xfffff6c8);
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == ESPERA ? "La tierra lo piensa…" : fase == ARDE ? "Lo que arde también abona." : fase == NACE ? "Algo empuja desde abajo." : fase == JARDIN ? "Bajo la ceniza había un brote que te esperaba." : razon.equals("materiales") && n == 0 ? "Faltan esporas: volvieron al cuenco." : razon.equals("lugar") ? "Aquí no prende. La brasa se apagó." : "Siembra un dibujo con el dedo sobre la tierra."; int j = u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA);
        if (fase == SIEMBRA) { j = u.parrafo(l, x + 1, j + 6, an - 4, "Después arrastra la brasa hasta el terreno.", Interfaz.TINTA); u.parrafo(l, x + 1, j + 6, an - 4, "Esporas: " + n + " de " + MAX, Interfaz.TINTA); if (nt > 0) u.botonDe(l, x, y + al - 21, an, "Recoger", 0); } else if (fase == JARDIN) u.botonDe(l, x, y + al - 21, an, "Otro terreno", 0);
    }
}
