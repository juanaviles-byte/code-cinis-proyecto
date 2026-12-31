package nexo.bloques;

import java.util.*;
import nexo.motor.Mate;
import nexo.nuevo.Bloquecillos;

/** Los bloquecillos de los juegos de Bloques: saltan de lo que roza el dedo, brotan cuando el juego acepta y caen unos pocos cuando no. Gemelo de «Saltos» del libro. */
final class SaltosBloques {
    private final Interfaz u; private final CuerposBloques.Pinta malla = new CuerposBloques.Pinta(); private final Bloquecillos salta = new Bloquecillos(90); private final Cosa c = new Cosa(malla.f, Cosa.INTERFAZ); private final Random azar = new Random(5); private float ax = -99, ay, sigue; private static final float LADO = 4.5f;
    SaltosBloques(Interfaz u) { this.u = u; salta.peso = 340; } void quita() { salta.quita(); ax = -99; } void suelta() { ax = -99; }
    /** El color que se ve en ese punto de la ventana, o nada. */ private static int color(Gesto g, int x, int y) { if (g.px == null || g.materia == null || x < 0 || y < 0 || x >= g.materia.ancho || y >= g.materia.alto) return 0; int c = g.px[y * g.materia.ancho + x]; return c >>> 24 < 90 ? 0 : c; }
    void roza(Gesto g, float x, float y) { if (Math.hypot(x - ax, y - ay) < 8) return; ax = x; ay = y; uno(g, x, y); }
    private void uno(Gesto g, float x, float y) { sigue = 0; int q = color(g, (int) x, (int) y); boolean aire = q == 0; if (aire) q = u.clase.ficha.brasa[nexo.ficha.Ficha.VIVA][4]; for (int i = aire ? 1 : 2; i > 0; i--) salta.suelta(x, -y, 0, LADO, 95, q & 0xffffff, aire); }
    void contesta(Gesto g, boolean si) { for (int i = si ? 44 : 12; i > 0; i--) { int x = 0, y = 0, q = 0; for (int k = 0; k < 40 && q == 0; k++) { x = azar.nextInt(Math.max(1, g.an)); y = azar.nextInt(Math.max(1, g.al)); q = color(g, x, y); } if (q == 0) q = u.clase.ficha.brasa[nexo.ficha.Ficha.VIVA][azar.nextInt(2) + 3]; salta.suelta(x, -y, 0, LADO * (si ? 1.2f : 1), si ? 170 : 50, q & 0xffffff, false); } }
    void actualizar(Gesto g, float dt, List<Cosa> l) { if (ax > -99 && (sigue += dt) > .15f) uno(g, ax, ay); /* sostener también suelta */ malla.t = u.clase.pintor.de("blanco"); salta.piso = -g.al; if (salta.vive(dt)) salta.arma(malla); c.visible = salta.cuantos() > 0; if (!c.visible) return; c.luz = 15; c.matriz = u.lugarPlano(g.x, g.y, 60); l.add(c); }
}
