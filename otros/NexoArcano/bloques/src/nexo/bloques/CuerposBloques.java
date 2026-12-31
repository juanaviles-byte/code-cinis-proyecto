package nexo.bloques;

import java.util.*;
import nexo.motor.Mate;
import nexo.nuevo.*;

/** Los cuerpos de las páginas del juego, de pie en el lugar de la clase. Gemelo de «Cuerpos» del libro. */
final class CuerposBloques {
    static final class Pinta implements Escenario.Pone { final Forma f = new Forma(); Pintor.Tela t; @Override public void vaciar() { f.vaciar(); } @Override public void listo() { f.listo(); }
        @Override public void cara(float[] p, int i, float nx, float ny, float nz, int color, boolean luz) { float l = luz ? 16 : -1; int c = Forma.rgba(color | 0xff000000), a = f.nv; for (int k = 0; k < 4; k++) f.punto(p[i + k * 3], p[i + k * 3 + 1], p[i + k * 3 + 2], t, l, l, k == 1 || k == 2 ? 15 : 1, k > 1 ? 15 : 1, c); f.cuadro(a, a + 1, a + 2, a + 3); } }
    private final Interfaz u; final Escenario s; private final Pinta[] q = {new Pinta(), new Pinta(), new Pinta(), new Pinta()}; private final Cosa[] c = new Cosa[4]; private final Armador arma = new Armador(); private final Bloquecillos salta = new Bloquecillos(120); private final Random azar = new Random(3); private Escenario.Rejilla puesta; private float k, x, y; private boolean estrena;
    CuerposBloques(Interfaz u, Escenario s) { this.u = u; this.s = s; for (int i = 0; i < 4; i++) c[i] = new Cosa(q[i].f, Cosa.INTERFAZ); }
    void actualizar(float dt, List<Cosa> l) {
        s.listo = true; Bulto b = s.bulto; if (b == null) return; for (Pinta p : q) p.t = u.clase.pintor.de("blanco"); if (b != arma.bulto()) { arma.pon(b); estrena = !b.sigue; if (estrena) salta.quita(); } arma.vive(dt, q[0], q[1]); // la luz de cada cara la pone la vista, según hacia dónde mira
        float[] h = s.hueco; float an = h[2] * u.w / u.escala, al = h[3] * u.h / u.escala, cx = ((h[0] + h[2] / 2) * u.w - u.origenX) / u.escala, cy = ((h[1] + h[3] / 2) * u.h - u.origenY) / u.escala, alto = b.arriba - b.abajo, va = Math.min(an / (2 * b.radio), al / (alto * (float) Math.cos(b.alza) + 2 * b.radio * Math.abs((float) Math.sin(b.alza)))), f = estrena ? 1 : 1 - (float) Math.exp(-dt * 9); estrena = false; k += (va - k) * f; x += (cx - x) * f; y += (cy - y) * f;
        float[] m = Mate.cadena(u.lugarPlano(x, y, -120), Mate.girar(0, (float) Math.toDegrees(s.alza)), Mate.girar(1, (float) Math.toDegrees(s.gira)), Mate.escalar(k, k, k), Mate.mover(0, -(b.abajo + b.arriba) / 2, 0)); s.matriz = Mate.por(u.vpPlano, m);
        Integer n; while ((n = s.golpes.poll()) != null) for (int i = 0; i < n && b.cuantas > 0; i++) { int j = azar.nextInt(b.cuantas) * 12, e = j / 12; float g = Math.abs(b.p[j + 3] - b.p[j]) + Math.abs(b.p[j + 4] - b.p[j + 1]) + Math.abs(b.p[j + 5] - b.p[j + 2]); salta.suelta((b.p[j] + b.p[j + 6]) / 2, (b.p[j + 1] + b.p[j + 7]) / 2, (b.p[j + 2] + b.p[j + 8]) / 2, g * 1.2f, b.radio * 1.7f, b.color[e], b.luz[e]); }
        Escenario.Rejilla r = s.rejilla; if (r != puesta) { puesta = r; if (r == null) { q[3].vaciar(); q[3].listo(); } else r.arma(q[3]); }
        salta.piso = b.abajo; salta.peso = b.radio * 3.4f; if (salta.vive(dt)) salta.arma(q[2]); c[1].visible = !arma.lista(); c[2].visible = salta.cuantos() > 0; c[3].visible = puesta != null; for (Cosa z : c) { z.matriz = m; z.luz = 15; l.add(z); }
    }
}
