package nexo.honor.app;

import java.util.*;
import nexo.micelio.Ramas;

/** Medio minuto con un pulgar: aprende haciendo lo suyo. Fallar no castiga y una lección al día basta. */
final class Entrenar extends Pantalla {
    static final String[] RAMA = {"Colmillo", "Enjambre", "Corteza", "Savia"}, HACE = {"Mantén y suelta justo", "Sigue el ritmo", "Inclina para taparlo", "Respira con él"}; /** Atacar rojo, proteger dorado, ayudar verde. */ private static final int[] LUZ = {0xe8323c, 0xe8323c, 0xffc850, 0x46e16e};
    private static final float DURA = 30, SUELO = 1500, PULSO = .8f, AIRE = 6; private Datos.Esbirro e; private int rama = -1; private float t, bien, carga, salto, golpe, dx, escudo, cae, meta, vale, fin; private int lado; private boolean dedo, pide; private double junto; private final Random z = new Random(); Entrenar(Lienzo l) { super(l); }
    @Override boolean cose() { return false; } @Override void sale() { rama = -1; } @Override boolean viva() { return rama >= 0 || fin > 0; } @Override boolean atras() { if (rama >= 0) { rama = -1; return true; } l.va("colonia", e); return true; }
    @Override void entra(Object x) { List<Datos.Esbirro> g = l.datos.conmigo(); e = x instanceof Datos.Esbirro && g.contains(x) ? (Datos.Esbirro) x : g.isEmpty() ? null : g.get(0); rama = -1; fin = 0; }
    @Override void desliza(int h) { List<Datos.Esbirro> g = l.datos.conmigo(); if (rama >= 0 || g.size() < 2) return; e = g.get(Math.floorMod(g.indexOf(e) + h, g.size())); l.casa.vibra(Lienzo.PUNTADA); } private boolean hoy() { return e != null && e.leccion == l.dia(); }
    private void parte(int r) { if (e == null || pide) return; rama = r; t = bien = carga = golpe = salto = vale = 0; dedo = false; escudo = 632; cae = 0; lado = 0; meta = 632; junto = 0; l.casa.vibra(Lienzo.PUNTADA); }
    private void acierta() { bien++; vale = 1; l.casa.vibra(Lienzo.SI); if (!l.calma) l.esporas.suelta(632, 1200, LUZ[rama], 10, 60); }

    private void sigue(float dt) {
        t += dt; vale = Math.max(0, vale - dt * 2.5f); golpe = Math.max(0, golpe - dt * 2.2f); if (t >= DURA) { acaba(); return; }
        if (rama == 0) carga = dedo ? carga + dt : 0; else if (rama == 1) { if ((int) (t / PULSO) != (int) ((t - dt) / PULSO)) l.casa.vibra(Lienzo.TOQUE); }
        else if (rama == 2) { float g = l.inclina ? l.casa.suelo()[0] : 0; float ir = dedo ? dx : Math.abs(g) > .6f ? 632 + Math.max(-1, Math.min(1, g / 4)) * 330 : 632; escudo += (ir - escudo) * Math.min(1, dt * 9); cae += dt / 1.25f; if (cae >= 1) { if (Math.abs(escudo - meta) < 150) acierta(); else { golpe = 1; l.casa.vibra(Lienzo.TOQUE); } cae = 0; meta = 632 + (z.nextInt(3) - 1) * 300; } }
        else { boolean entra = t % AIRE < AIRE / 2; if (dedo == entra) junto += dt; if (junto > 3.5) { junto = 0; acierta(); } }
    }
    private void suelta() { if (rama != 0 || carga <= 0) return; float a = carga % 1.5f / 1.5f; salto = 1; if (Math.abs(a - .8f) < .13f) acierta(); else l.casa.vibra(Lienzo.TOQUE); carga = 0; }
    private void acaba() {
        int r = rama; boolean sirve = bien >= 3 && !hoy() && e.etapa < Ramas.ANCIANO && e.lecciones < Ramas.LECCIONES[e.etapa]; rama = -1; fin = 1.6f; if (!sirve) { l.casa.vibra(Lienzo.PUNTADA); return; } Datos.Esbirro x = e; int i = l.datos.todos.indexOf(x); pide = true;
        l.casa.pide("entrenar", new byte[] {(byte) i, (byte) r}, (si, razon) -> { pide = false; if (!si) { l.casa.vibra(Lienzo.NO); l.di(l.razon(razon)); return; } x.lecciones = Math.min(9, x.lecciones + 1); x.leccion = l.dia(); l.colonia(); l.pasa(); l.cuidado.cansa(i, 15, 20); l.guarda(); l.manda(i); l.casa.vibra(Lienzo.SI); l.di("Aprendió una lección"); });
    }
    @Override void dibuja(Pincel p, float dt) {
        if (rama >= 0) sigue(dt); fin = Math.max(0, fin - dt); salto = Math.max(0, salto - dt * 2.2f); p.vivero(); if (!p.noche) p.caja(0, 0, Pincel.W, Pincel.H, 0x050b0a, .5f); if (e == null) { p.letrero("Entrenar", 495); p.centroCabe(632, 1200, "Todos están afuera", 2, 1000, Pincel.CREMA); vuelve(p); return; }
        p.letrero(rama < 0 ? "Entrenar" : RAMA[rama], 495); p.centroCabe(632, 604, rama < 0 ? e.visible() : HACE[rama], 2, 1100, p.noche ? 0x2a9a93 : Pincel.VIVO); Cuidado.Uno u = l.cuidado.de(l.datos.todos.indexOf(e)); float r = .014f * (float) Math.sin(p.hora * 2.2), x = 632, alza = 0, sx = 1 - r, sy = 1 + r, giro = 0, mide = 300 + 260 * Datos.ALTO[e.etapa]; if (!p.noche) p.brillo(632, 1300, 560, 480, rama < 0 ? e.espora() : LUZ[rama], .12f + .25f * vale);
        if (rama == 0) { x = 380; float c = Math.min(1, carga * 3); sx += .10f * c; sy -= .16f * c; if (salto > 0) { float k = 1 - salto; x = 380 + 420 * (float) Math.sin(k * Math.PI); alza = 260 * (float) Math.sin(k * Math.PI); } float q = 1 + .10f * vale * (float) Math.sin(p.hora * 40); p.figura(p.capas.de("ir-0"), 960, SUELO, 1.9f * q, 1.9f * q, 8 * vale * (float) Math.sin(p.hora * 30), 0, true); aro(p, 960, SUELO - 140, 100, Pincel.CREMA, .9f); if (dedo) { float a = carga % 1.5f / 1.5f, ra = 340 - 300 * a; aro(p, 960, SUELO - 140, ra, Math.abs(a - .8f) < .13f ? LUZ[0] : 0xffffff, 1); } }
        else if (rama == 1) { float k = t % PULSO / PULSO, d = Math.min(k, 1 - k); aro(p, 632, 1180, 210 + 260 * k, LUZ[1], 1 - k); aro(p, 632, 1180, 210, Pincel.CREMA, d < .22f ? 1 : .4f); sy += .05f * (1 - k); if (salto > 0) alza = 60 * salto; }
        else if (rama == 2) { giro = 9 * golpe * (float) Math.sin(p.hora * 30); float y = 700 + 420 * cae * cae; p.figura(p.capas.de("rama-1"), meta, y + 60, 1.1f, 1.1f, 200 * cae, 0, false); }
        else if (rama == 3) { float f = .5f - .5f * (float) Math.cos(t / AIRE * 2 * Math.PI); boolean si = dedo == (t % AIRE < AIRE / 2); aro(p, 632, 1230, 230 + 170 * f, si ? LUZ[3] : Pincel.CREMA, si ? 1 : .5f); sx += .05f * f; sy += .07f * f; }
        p.tamano(e, u, 0, rama == 3 && dedo || p.hora % 4.4 < .13, x, SUELO, mide, sx, sy, giro, alza, true, true); if (rama == 2) p.figura(p.capas.de("rama-2"), escudo, SUELO - mide - 40, 1.6f, 1.6f, (escudo - 632) * .03f, 0, false);
        if (rama >= 0) { int n = 30; for (int i = 0; i < n; i++) p.caja(142 + i * 33, 1720, 22, 12, i < t ? LUZ[rama] : p.noche ? 0x123c3a : 0x34423f, i < t ? .95f : .8f); return; }
        if (e.etapa < Ramas.ANCIANO) { int n = Ramas.LECCIONES[e.etapa]; for (int i = 0; i < n; i++) { boolean si = i < e.lecciones; float a = 632 + (i - (n - 1) / 2f) * 74; p.caja(a - 24, 1716, 48, 48, si ? Pincel.VIVO : p.noche ? 0x123c3a : 0x34423f); if (si) p.brillo(a, 1740, 60, 60, Pincel.VIVO, .4f); } } if (pide) p.espera(632, 1880); else p.centroCabe(632, 1840, hoy() ? "Ya aprendió hoy" : "Una lección al día", 1, 1100, p.noche ? 0x2a9a93 : Pincel.CREMA); List<Datos.Esbirro> g = l.datos.conmigo(); if (g.size() > 1) for (int i = 0; i < g.size(); i++) { boolean si = g.get(i) == e; float w = si ? 26 : 16; p.caja(632 + (i - (g.size() - 1) / 2f) * 56 - w / 2, 1640 - w / 2, w, w, si ? Pincel.VIVO : Pincel.CREMA, si ? 1 : .5f); }
        int k = p.letras.cabeTodo(2, 286, RAMA); for (int i = 0; i < 4; i++) { int q = i; p.dibujado(p.mx(28 + i * 304, 296), 2130, 296, 330, "rama" + i, "rama-" + i, 1, RAMA[i], k, false, false, () -> parte(q)); } vuelve(p);
    }
    private void vuelve(Pincel p) { p.boton(392, 2510, 480, 150, "Volver", false, () -> { l.casa.vibra(Lienzo.TOQUE); l.va("colonia", e); }); }
    /** Un aro de cuadritos. */ private static void aro(Pincel p, float x, float y, float r, int c, float a) { int n = Math.max(16, Math.round(r / 9)), g = p.bloques() ? 18 : 12; for (int i = 0; i < n; i++) { double q = i * 2 * Math.PI / n; p.caja(x + r * (float) Math.cos(q) - g / 2f, y + r * (float) Math.sin(q) - g / 2f, g, g, c, Math.max(0, Math.min(1, a))); } }
    @Override boolean baja(float x, float y) { if (rama < 0) return false; dedo = true; dx = x; if (rama == 1) { float k = t % PULSO / PULSO; salto = 1; if (Math.min(k, 1 - k) < .22f) { bien += .2f; vale = 1; l.casa.vibra(Lienzo.PUNTADA); if (!l.calma) l.esporas.suelta(632, 1200, LUZ[1], 5, 60); } } return true; }
    @Override void mueve(float x, float y) { dx = x; } @Override void sube(float x, float y, boolean toque) { dedo = false; suelta(); }
}
