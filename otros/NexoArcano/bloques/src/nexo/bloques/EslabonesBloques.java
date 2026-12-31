package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Caballero de la Deuda: cinco eslabones, cada uno con sus rayas. Levanto uno y lo pongo arriba: es lo que cumpliré primero. */
final class EslabonesBloques extends Gesto {
    private Brillo luces; @Override void brillo(List<Cosa> l) { if (luces == null) luces = Brillo.de(u, u.clase.id); if (luces != null && fase == CIERRA) luces.pon(l, x + CX, y + AL / 2f, reloj); }
    private static final int N = 5, LISTO = 0, LEVANTA = 1, COLOCA = 2, ESPERA = 3, CIERRA = 4, AN = 208, AL = 140, CX = 76, Y0 = 21, PASO = 23; private static final int[] RAYAS = {3, 5, 2, 4, 1};
    private final byte hierro, esquirla, escoria, humo; private int[] orden = {0, 1, 2, 3, 4}, antes = orden.clone(); private final float[] ex = new float[N], ey = new float[N]; private final Cosa[] eslabon = new Cosa[N]; private final Cosa gancho; private int fase, toma = -1; private float reloj, pasos, dx, dy, calor, frio = 9, tiembla; private boolean llego, dijo; private String razon = ""; private final Random r = new Random(16);
    EslabonesBloques(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/caballero_de_la_deuda.txt")); ventana(AN, AL, t); hierro = t.de("hierro"); esquirla = t.de("esquirla"); escoria = t.de("escoria"); humo = t.de("humo"); byte brasa = t.de("brasa"); Pintor p = u.clase.pintor;
        for (int k = 0; k < N; k++) { Forma f = new Forma(); pieza(f, -22, -9, -3, 44, 4, 6, p.de("c_eslabon"), false); pieza(f, -22, 5, -3, 44, 4, 6, p.de("c_eslabon"), false); pieza(f, -26, -7, -3, 5, 14, 6, p.de("c_eslabon"), false); pieza(f, 21, -7, -3, 5, 14, 6, p.de("c_eslabon"), false); pieza(f, -19, -5, -2, 38, 10, 2, p.de("c_hierro"), false); for (int i = 0; i < RAYAS[k]; i++) pieza(f, -(RAYAS[k] * 7 - 4) / 2f + i * 7, -4, 0, 3, 8, 1.2f, p.de("c_fragua"), true); if (k >= 0) { pieza(f, -4, 7, 3, 8, 8, 2, p.de("c_eslabon"), false); pieza(f, -4, 7, -5, 8, 8, 2, p.de("c_eslabon"), false); } f.listo(); eslabon[k] = new Cosa(f, Cosa.INTERFAZ); ex[k] = CX; ey[k] = Y0 + k * PASO; }
        Forma g = new Forma(); pieza(g, -18, 0, -6, 36, 5, 12, p.de("c_eslabon"), false); g.listo(); gancho = new Cosa(g, Cosa.INTERFAZ);
        for (int x = 0; x < AN; x++) { int h = 4 + (int) (Pintor.az(x / 5, 1, 91) * 4); for (int y = AL - h; y < AL; y++) materia.poner(x, y, x % 7 == 0 || y > AL - 3 ? Materiales.PARED : brasa); }
    }
    private static void pieza(Forma f, float x, float y, float z, float an, float al, float fo, Pintor.Tela t, boolean luz) { for (float i = 0; i < an; i += 16) { int a = f.nv; f.caja(0, 0, 0, Math.min(16, an - i), al, fo, t, -1, luz); for (int n = a; n < f.nv; n++) { f.v[n * 9] += x + i; f.v[n * 9 + 1] += y; f.v[n * 9 + 2] += z; } } }
    void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + Arrays.toString(orden).replace(" ", ""); } private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    boolean abajo(float x, float y) { if (fase == ESPERA || fase == CIERRA || Math.abs(x - CX) > 34) return false; int c = -1; for (int i = 0; i < N; i++) if (Math.abs(y - ey[orden[i]]) < PASO / 2f + 1) c = orden[i]; if (c < 0) return false; if (fase == COLOCA) orden = antes.clone(); antes = orden.clone(); toma = c; dx = x; dy = y; razon = ""; fase(LEVANTA); return true; }
    void mueve(float x, float y) { if (fase == LEVANTA) { dx = x; dy = y; } }
    void arriba() { if (fase != LEVANTA) return; boolean sube = dy < Y0 + PASO * .6f && orden[0] != toma; if (sube) { int[] o = new int[N]; o[0] = toma; int k = 1; for (int e : orden) if (e != toma) o[k++] = e; orden = o; chispas(CX, Y0 + 10, 30); fase(COLOCA); } else fase(LISTO); toma = -1; }
    void dos(float abre, float gira) { if (fase == LEVANTA) { toma = -1; fase(LISTO); } }
    private void chispas(int x, int y, int n) { for (int k = 0; k < n; k++) materia.echar(x - 30 + r.nextInt(60), y - 4 + r.nextInt(8), hierro); }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; frio += dt; tiembla = Math.max(0, tiembla - dt); calor = Math.max(0, calor - dt * .45f); float k = 1 - (float) Math.exp(-dt * 12); for (int i = 0; i < N; i++) { int e = orden[i]; boolean t = e == toma; float bx = t ? dx : CX, by = t ? dy : Y0 + i * PASO; ex[e] += (bx - ex[e]) * (t ? 1 : k); ey[e] += (by - ey[e]) * (t ? 1 : k); }
        switch (fase) {
            case LEVANTA: if (r.nextInt(3) == 0) materia.echar(Math.round(ex[toma]) - 24 + r.nextInt(48), Math.round(ey[toma]) + 12, esquirla); break;
            case COLOCA: if (reloj > 1.2f) { llego = false; fase(ESPERA); byte[] b = new byte[N]; for (int i = 0; i < N; i++) b[i] = (byte) orden[i]; u.pedir("eslabones", b); } break;
            case ESPERA: if (llego && reloj > .4f) { llego = false; if (dijo) { calor = 1; chispas(CX, Y0 + 8, 160); fase(CIERRA); } else { if (razon.equals("materiales")) { frio = 0; for (int i = 0; i < 100; i++) materia.echar(CX - 26 + r.nextInt(52), Y0 - 10 + r.nextInt(24), humo); } else tiembla = 1.1f; orden = antes.clone(); fase(LISTO); } } break;
            case CIERRA: if (reloj < 1 && r.nextInt(2) == 0) materia.echar(CX - 26 + r.nextInt(52), Y0 + 12, r.nextInt(3) == 0 ? escoria : hierro); if (reloj > 2) { antes = orden.clone(); fase(LISTO); } break;
        }
        pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    void cosas(List<Cosa> l) {
        gancho.matriz = Mate.cadena(u.lugarPlano(x + CX, y + 6, 0), Mate.girar(0, 8)); l.add(gancho); float t = tiembla > 0 ? (float) Math.sin(tiembla * 50) * 3 : 0, golpe = fase == CIERRA && reloj < .25f ? 1.18f - reloj * .7f : 1;
        for (int i = 0; i < N; i++) { int e = orden[i]; Cosa c = eslabon[e]; boolean m = e == toma, uno = i == 0; float v = m ? 0 : 3 * Mate.vaiven(u.hora * 1.1f + i * .4f); int al = uno ? Math.round(calor * 150) : 0; c.tinte = al > 0 ? al << 24 | 0xff7a2a : frio < 1.8f && uno ? 0x90505a66 : 0; c.matriz = Mate.cadena(u.lugarPlano(x + ex[e] + t, y + ey[e], m ? 50 : 6), Mate.girar(0, m ? 14 : 8), Mate.girar(1, v + (m ? -14 : -8)), Mate.escalar(uno ? golpe : 1, uno ? golpe : 1, 1)); l.add(c); }
    }
    void fondo(Lienzo l, int x, int y) {
        l.teja(x, y, AN, AL, "c_oscura", .3f, 0); for (int j = 0; j < 40; j++) l.caja(x, y + AL - 40 + j, AN, 1, j * 2 << 24 | 0xd83010); l.casilla(x + CX - 34, y + Y0 - 14, 68, 25, 0xff6a5a5c); for (int s = 0; s < 2; s++) { int a = x + (s == 0 ? 8 : 148), b = y + 6; l.caja(a, b, 6, AL - 12, 0xff141418); l.teja(a + 1, b + 1, 4, AL - 14, "c_hierro", .8f, 0); }
        l.teja(x + 160, y + 60, 40, 72, "c_hierro", .55f, 0); l.borde(x + 160, y + 60, 40, 72, 0xff4a4c56, 0xff0a0a0c); l.caja(x + 166, y + 82, 28, 30, 0xff1a0805); l.teja(x + 167, y + 92, 26, 19, "c_fragua", .9f, 0); for (int k = 0; k < 4; k++) l.caja(x + 170 + k * 6, y + 82, 2, 30, 0xff24242a);
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == LEVANTA ? "Ponlo arriba de todos." : fase == COLOCA ? "Si dudas, tómalo otra vez." : fase == ESPERA ? "El hierro escucha…" : fase == CIERRA ? "Cerrado: eso va primero." : razon.equals("materiales") ? "Falta algo: el hierro se enfrió." : razon.equals("lugar") ? "Aquí no se puede cerrar." : "Levanta un eslabón y ponlo arriba."; int j = u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA); if (fase == LISTO && razon.isEmpty()) j = u.parrafo(l, x + 1, j + 6, an - 4, "Ese se cierra: es lo que cumplirás antes que nada. Los demás esperan.", Interfaz.TINTA);
        int b = y + al - 28, p = Math.min(24, an / 5); l.texto(x + 1, b - 12, "En este orden:", Interfaz.TINTA, false, false); for (int i = 0; i < N; i++) { int cx = x + (an - p * N) / 2 + i * p; l.casilla(cx, b, p, 24, u.clase.panel); if (i == 0) l.borde(cx, b, p, 24, -1, -1); int n = RAYAS[orden[i]]; for (int q = 0; q < n; q++) l.caja(cx + p / 2 - n * 2 + q * 4 + 1, b + 7, 2, 10, 0xff8a1c08); }
    }
}
