package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;
import nexo.motor.Mate;

/** Juez Crepuscular: corro la línea entre la luz y la sombra; al soltarla, el mazo se alza. La arena del suelo cambia de bando con ella. */
final class LineaBloques extends Gesto {
    private static final int LISTO = 0, MUEVE = 1, ALZA = 2, ESPERA = 3, CAE = 4, DICHO = 5, AN = 208, AL = 140, SUELO = 118; private final byte claro, oscuro, gris, filo; private int fase, vista = -99; private float f, meta, antes, agarre, reloj, pasos, alzado, cae, onda = 9, apaga = 9, tiembla; private boolean llego, dijo; private String razon = ""; private final Random r = new Random(15); private final Cosa mazo, taco;
    LineaBloques(Interfaz u) throws IOException {
        super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/linea.txt")); ventana(AN, AL, t); conHoja(); claro = t.de("claro"); oscuro = t.de("oscuro"); gris = t.de("gris"); filo = t.de("filo"); f = meta = antes = u.juicio; Pintor p = u.clase.pintor;
        Forma m = new Forma(); m.caja(-2, 0, -2, 2, 16, 2, p.de("c_mazo"), -1, false); mueve(m, m.nv - 24, 0, 0); int a = m.nv; m.caja(-2, 0, -2, 2, 16, 2, p.de("c_mazo"), -1, false); mueve(m, a, 0, 16); a = m.nv; m.caja(0, 0, 0, 16, 12, 12, p.de("c_mazo"), -1, false); for (int i = a; i < m.nv; i++) { m.v[i * 9] -= 8; m.v[i * 9 + 1] += 30; m.v[i * 9 + 2] -= 6; } for (int s = 0; s < 2; s++) { a = m.nv; m.caja(0, 0, 0, 5, 14, 14, p.de("c_hueso"), -1, false); for (int i = a; i < m.nv; i++) { m.v[i * 9] += s == 0 ? -13 : 8; m.v[i * 9 + 1] += 29; m.v[i * 9 + 2] -= 7; } } m.caja(-3, 0, -3, 3, 2, 3, p.de("c_hueso"), -1, false); m.listo(); mazo = new Cosa(m, Cosa.INTERFAZ);
        Forma k = new Forma(); k.caja(-14, 0, -8, 0, 8, 8, p.de("c_hueso"), -1, false); k.caja(0, 0, -8, 14, 8, 8, p.de("c_mazo"), -1, false); k.caja(-10, -14, -6, 10, 0, 6, p.de("c_oscura"), -1, false); k.caja(41, -14, -3, 47, 12, 3, p.de("c_hierro"), -1, false); k.listo(); taco = new Cosa(k, Cosa.INTERFAZ);
        for (int x = 0; x < AN; x++) { int h = 9 + Math.round(5 * (float) Math.sin(x * .05) + 3 * (float) Math.sin(x * .13 + 1)); for (int y = AL - h; y < AL; y++) materia.poner(x, y, claro); }
    }
    private static void mueve(Forma f, int de, float x, float y) { for (int i = de; i < f.nv; i++) { f.v[i * 9] += x; f.v[i * 9 + 1] += y; } }
    private int lx() { return Math.round(14 + f * 180); } void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + " " + Math.round(f * 100); } private void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    boolean abajo(float x, float y) { if (fase == ESPERA || fase == CAE || Math.abs(x - lx()) > 16) return false; if (fase != ALZA) antes = meta; agarre = lx() - x; fase(MUEVE); return true; }
    void mueve(float x, float y) { if (fase != MUEVE) return; int v = Math.round(meta * 100); meta = Mate.topar((x + agarre - 14) / 180, 0, 1); if (v != Math.round(meta * 100)) u.cambio(); }
    void arriba() { if (fase != MUEVE) return; razon = ""; if (Math.abs(meta - antes) < .05f) { meta = antes; fase(LISTO); } else fase(ALZA); } void dos(float abre, float gira) { if (fase == MUEVE) { meta = antes; fase(LISTO); } }
    void respuesta(boolean si, String razon) { if (fase != ESPERA) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; onda += dt; apaga += dt; tiembla = Math.max(0, tiembla - dt); f += (meta - f) * (1 - (float) Math.exp(-dt * (fase == MUEVE ? 18 : 6))); float sube = fase == ALZA || fase == ESPERA ? 62 : fase == MUEVE ? 14 : 0;
        if (fase == CAE) { cae += 1500 * dt; alzado -= cae * dt; if (alzado <= 0) { alzado = cae = 0; u.juicio = f; onda = 0; golpe(); fase(DICHO); } } else alzado += (sube - alzado) * (1 - (float) Math.exp(-dt * (sube > 0 ? 5 : 3)));
        if (fase == ALZA && reloj > 1.1f) { llego = false; fase(ESPERA); u.pedir("juicio", new byte[] {(byte) Math.round(meta * 100)}); } if (fase == ESPERA && llego && reloj > .35f) { llego = false; if (dijo) { cae = 0; fase(CAE); } else { meta = antes; if (razon.equals("materiales")) apaga = 0; else tiembla = 1.1f; fase(LISTO); } }
        int a = lx(); if (a != vista) { vista = a; hojaNueva = true; } boolean muerta = apaga < 1.6f; if (muerta && apaga < .1f) { materia.cambiar(claro, gris, 0, 0, AN - 1, AL - 1); materia.cambiar(oscuro, gris, 0, 0, AN - 1, AL - 1); hojaNueva = true; } else if (!muerta) { if (materia.contar(gris) > 0) { materia.cambiar(gris, claro, 0, 0, a, AL - 1); hojaNueva = true; } materia.cambiar(gris, oscuro, a, 0, AN - 1, AL - 1); materia.cambiar(oscuro, claro, 0, 0, a - 1, AL - 1); materia.cambiar(claro, oscuro, a, 0, AN - 1, AL - 1); }
        if (!muerta && (fase == MUEVE || r.nextInt(6) == 0)) for (int k = 0; k < 2; k++) materia.echar(a - 1 + r.nextInt(3), r.nextInt(SUELO), filo); pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    /** El golpe levanta la arena desde el taco hacia los lados. */
    private void golpe() { for (int x = 2; x < AN - 2; x++) { int d = Math.abs(x - 104), h = Math.max(0, 34 - d / 4); byte m = x < lx() ? claro : oscuro; int n = materia.sacar(m, h / 4, x, 90, x, AL - 1); for (int k = 0; k < n; k++) for (int q = 0; q < 40; q++) if (materia.echar(x, SUELO + 4 - q - r.nextInt(h + 1), m)) break; } for (int k = 0; k < 60; k++) materia.echar(90 + r.nextInt(28), SUELO - 16 + r.nextInt(8), filo); }
    void cosas(List<Cosa> l) {
        float t = tiembla > 0 ? (float) Math.sin(tiembla * 50) * 3 : 0, salto = onda < .5f ? 7 * (float) Math.sin(onda / .5f * Math.PI) * (1 - onda) : 0; taco.matriz = Mate.cadena(u.lugarPlano(x + 104 + t, y + SUELO + 6, 30), Mate.girar(0, 14), Mate.girar(1, -12)); l.add(taco);
        mazo.matriz = Mate.cadena(u.lugarPlano(x + 148 + t, y + SUELO - 6, 30), Mate.girar(0, 14), Mate.girar(1, -12), Mate.girar(2, 90 - alzado - salto), Mate.escalar(1.3f, 1.3f, 1.3f)); l.add(mazo);
    }
    void fondo(Lienzo l, int x, int y) {}
    @Override void dibujar() {
        Lienzo h = hoja; int a = lx(); boolean muerta = apaga < 1.6f; int[] c = u.clase.pintor.cuadro("c_claro", 0), o = u.clase.pintor.cuadro("c_noche", 0); int s = 9 + Math.round(9 * f), m = 9 + Math.round(9 * (1 - f)); for (int j = 0; j < AL; j++) { int b = a + (j / 6 % 3 - 1); for (int i = 0; i < AN; i++) { boolean luz = i < b; int v = (luz ? c : o)[(j & 15) * 16 + (i & 15)]; float q = luz ? .72f + .28f * Math.max(0, 1 - (Math.abs(i - 28) + Math.abs(j - 34)) / 90f) : .8f + .5f * Math.max(0, 1 - (Math.abs(i - 180) + Math.abs(j - 34)) / 80f); h.punto(i, j, Lienzo.tono(v, q)); } int g = muerta ? 0xff8a8a92 : 0xffffffff; h.caja(b - 1, j, 2, 1, g); h.punto(b - 2, j, muerta ? 0xff6a6a72 : 0xffffe2a0); h.punto(b + 1, j, muerta ? 0xff5a5a62 : 0xffa987ff); }
        if (a > 28 + s) { h.caja(28 - s, 34 - s, 2 * s, 2 * s, 0xffffc860); h.caja(28 - s + 2, 34 - s + 2, 2 * s - 4, 2 * s - 4, 0xfffff0b0); } if (a < 180 - m) { h.caja(180 - m, 34 - m, 2 * m, 2 * m, 0xffb7a4e8); h.caja(180 - m + 2, 34 - m + 2, 2 * m - 4, 2 * m - 4, 0xffe4dcfa); h.caja(180 - m / 2, 34 - m / 3, 4, 4, 0xffb7a4e8); h.caja(180 + m / 3, 34 + m / 4, 3, 3, 0xffb7a4e8); }
        for (int j = -7; j <= 7; j++) { int w = 7 - Math.abs(j); h.caja(a - w - 1, 70 + j, 2 * w + 2, 1, 0xff141020); if (w > 1) { h.caja(a - w + 1, 70 + j, w - 1, 1, 0xfffff2d0); h.caja(a, 70 + j, w - 1, 1, 0xff8a5ad0); } }
    }
    void panel(Lienzo l, int x, int y, int an, int al) {
        String t = fase == MUEVE ? "Suéltala donde deba quedar." : fase == ALZA ? "El mazo se alza. Si dudas, tómala otra vez." : fase == ESPERA ? "El mazo espera la respuesta." : fase == CAE || fase == DICHO ? "Dicho." : razon.equals("materiales") ? "Falta algo: la línea se apagó y volvió." : razon.equals("lugar") ? "Aquí no se dicta. La línea volvió." : "Corre la línea entre la luz y la sombra."; int j = u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA); if (fase == LISTO && razon.isEmpty() || fase == DICHO) j = u.parrafo(l, x + 1, j + 6, an - 4, "Al soltarla, el mazo se alza. Puedes tomarla antes de que caiga.", Interfaz.TINTA);
        int v = Math.round(meta * 100), b = y + al - 34; l.texto(x + 1, b, "Luz " + v, Interfaz.TINTA, false, false); String s = "Sombra " + (100 - v); l.texto(x + an - 2 - l.letra.ancho(s, false), b, s, Interfaz.TINTA, false, false); l.caja(x, b + 12, an, 9, 0xff000000); int q = Math.round((an - 2) * meta); l.caja(x + 1, b + 13, q, 7, 0xffffe0a0); l.caja(x + 1 + q, b + 13, an - 2 - q, 7, 0xff54427a);
    }
}
