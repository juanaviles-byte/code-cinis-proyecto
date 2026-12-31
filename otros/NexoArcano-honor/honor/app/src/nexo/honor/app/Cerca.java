package nexo.honor.app;

import java.util.*;

/** Uno solo, de cerca: se lo cuida con un toque, con el dedo encima o arrastrando. */
final class Cerca extends Pantalla {
    private static final float[] MIDE = {250, 300, 370, 420}; private static final float K = 2, X = 560 - 700 * K, Y = 1700 - 1385 * K; private final Vida v = new Vida(System.nanoTime()); private final Cuida q; private Datos.Esbirro e; private float t, pasa, x0, y0, largo, ux; private long t0; private boolean cuerpo; Cerca(Lienzo l) { super(l); q = new Cuida(l, v); q.cerca = true; v.afuera = false; }
    @Override boolean cose() { return false; } @Override boolean atras() { l.va("colonia", null); return true; } @Override void sale() { l.guarda(); } @Override boolean viva() { return t < 1 || pasa != 0 || q.activa(); }
    @Override void entra(Object x) { t = 0; pasa = 0; List<Datos.Esbirro> g = l.datos.conmigo(); pon(x instanceof Datos.Esbirro && g.contains(x) ? (Datos.Esbirro) x : g.isEmpty() ? null : g.get(0)); }
    private void pon(Datos.Esbirro x) { e = x; v.pon(x == null ? Collections.emptyList() : Collections.singletonList(x)); if (x != null) { q.fijo = MIDE[x.etapa]; for (Vida.Ser s : v.seres) { s.x = s.ax; s.y = s.ay; } } q.entra(); }
    private void otro(int h) { List<Datos.Esbirro> g = l.datos.conmigo(); if (g.size() < 2) return; l.guarda(); l.hecho("deslizar"); pon(g.get(Math.floorMod(g.indexOf(e) + h, g.size()))); pasa = h; l.casa.vibra(Lienzo.PUNTADA); }
    @Override void desliza(int h) { otro(h); }
    @Override void dibuja(Pincel p, float dt) {
        List<Datos.Esbirro> g = l.datos.conmigo(); if (e == null || !g.contains(e)) { l.va("colonia", null); return; } t = Math.min(1, t + dt * 3.2f); float s = 1 - (1 - t) * (1 - t) * (1 - t); pasa = Math.abs(pasa) < .02f ? 0 : pasa * Math.max(0, 1 - dt * 9); boolean cuida = q.activa(); v.paso(dt, true, p.noche); q.paso(dt); p.vivero(); p.caja(0, 0, Pincel.W, Pincel.H, 0x050b0a, p.noche ? 0 : .62f * s);
        float k = 1 + (K - 1) * s, x = Estantes.MX + (X - Estantes.MX) * s + pasa * 900, y = Estantes.MY + (Y - Estantes.MY) * s; q.marco(x, y, k); float r = .008f * (float) Math.sin(p.hora * 1.2); p.figura(p.capas.de("abuelo"), 930, 1330, .9f * (1 - r), .9f * (1 + r), 0, 0, true); if (!p.noche) p.brillo(560, 1330, 620, 560, e.espora(), .10f * s);
        int n = g.size(); if (n > 1) { Datos.Esbirro o = g.get((g.indexOf(e) + 1) % n); p.criatura(o, l.cuidado.de(l.datos.todos.indexOf(o)), 1, (p.hora + 2) % 5 < .14, 1120, 1400, 330, 1 - r, 1 + r, 0, 0, true, false); if (!p.noche) p.caja(0, 0, Pincel.W, Pincel.H, 0x050b0a, .12f * s); p.zona(1010, 1130, 240, 300, null, () -> otro(1)); }
        p.marco(x, y, k); for (Vida.Ser z : v.seres) q.ser(p, z, z.guino < 0, z.x, .014f * (float) Math.sin(p.hora * 2.2)); q.cosas(p); q.nube(p); for (Vida.Ser z : v.seres) q.nubecita(p, z, .72f); p.suelta(); q.penumbra(p);
        p.letrero(e.visible(), 505); p.centroCabe(632, 604, Datos.CARACTER[e.caracter][0], 2, 900, p.noche ? 0x2a9a93 : Pincel.VIVO); for (int i = 0; i < n; i++) { boolean si = g.get(i) == e; float w = si ? 26 : 16; p.caja(632 + (i - (n - 1) / 2f) * 56 - w / 2, 1803 - w / 2, w, w, si ? Pincel.VIVO : Pincel.CREMA, si ? 1 : .5f); }
        Vida.Ser yo = v.seres.isEmpty() ? null : v.seres.get(0); q.arco(p, yo); p.boton(336, 2436, 594, 168, "Ver su ficha", false, () -> l.va("esbirro", e)); q.enMano(p); if (yo != null && t >= 1 && !cuida) { float cx = yo.x * k + x, cy = yo.y * k + y - q.mide(yo) * k * .7f; if (!l.mano("acariciar", dt, cx - 130, cy, cx + 130, cy)) if (!l.mano("arrastrar", dt, p.mx(32, 280) + 140, 2230, cx, cy + 200)) if (n > 1) l.mano("deslizar", dt, 1000, 1000, 300, 1000); }
    }
    @Override boolean baja(float x, float y) { x0 = ux = x; y0 = y; largo = 0; t0 = System.nanoTime(); cuerpo = q.baja(x, y); return cuerpo; }
    @Override void mueve(float x, float y) { largo += Math.abs(x - ux); ux = x; q.mueve(x, y); }
    @Override void sube(float x, float y, boolean toque) { q.sube(x, y); float d = x - x0; if (y0 < 1780 && Math.abs(d) > 320 && Math.abs(d) > .92f * largo && (System.nanoTime() - t0) / 1e9 < .32) { otro(d < 0 ? 1 : -1); return; } if (largo > 300 && y0 < 1780) l.hecho("acariciar"); else if (y0 > 1900 && !toque) l.hecho("arrastrar"); }
    /** Tocar afuera vuelve. */ @Override void afuera(float x, float y) { if (y < 1900) l.va("colonia", null); }
}
