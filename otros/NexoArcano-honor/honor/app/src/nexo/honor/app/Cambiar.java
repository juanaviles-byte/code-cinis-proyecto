package nexo.honor.app;

import java.util.*;

/** Quién anda con él y quién descansa: se arrastra de una maceta a los tres, o al revés. */
final class Cambiar extends Pantalla {
    private static final int[] SX = {240, 632, 1025}; private static final float FILA = 460, Y0 = 1010, TECHO = 590, PISO = 1560, SUELO = 2090; private static final int MIO = 100;
    private Datos.Esbirro lleva, elegido; private float lx, ly, x0, y0, uy, corre, falla; private boolean arrastra, rueda; private int espera = -1; Cambiar(Lienzo l) { super(l); }
    @Override boolean cose() { return false; } @Override boolean atras() { l.va("colonia", null); return true; } @Override boolean viva() { return lleva != null || falla > 0 || espera >= 0; } @Override void sale() { lleva = elegido = null; }
    @Override void entra(Object x) { lleva = elegido = null; falla = 0; rueda = arrastra = false; if (x instanceof Datos.Esbirro) { elegido = (Datos.Esbirro) x; if (l.toma()) { lleva = elegido; arrastra = true; lx = x0 = l.dedoX(); ly = y0 = l.dedoY(); } if (!elegido.vivo) corre = Math.max(0, Math.min(tope(), (elegido.maceta / 4 - 1) * FILA)); } }
    private int filas() { return Math.max(2, (l.datos.lugares() + 3) / 4); } private float tope() { return (filas() - 2) * FILA; } private float px(int k) { return Estantes.x(k, l.datos.lugares()); } private float py(int k) { return Y0 + k / 4 * FILA - corre; }
    /** Dónde está el dedo: una maceta, uno de los tres lugares o nada. */
    private int donde(float x, float y) { if (y > 1642 && y < 2200) for (int i = 0; i < 3; i++) if (Math.abs(x - SX[i]) < 190) return MIO + i; if (y > TECHO && y < PISO) for (int k = 0; k < l.datos.lugares(); k++) if (Math.abs(x - px(k)) < 150 && y > py(k) - 330 && y < py(k) + 110) return k; return -1; }
    private Object quien(int d) { if (d < 0) return null; if (d < MIO) return l.datos.en(d); List<Datos.Esbirro> g = l.datos.vivos(); return d - MIO < g.size() ? g.get(d - MIO) : null; }
    private boolean sirve(Datos.Esbirro e, int d) { if (e == null || d < 0 || e.encargo >= 0 || e.vivo == d >= MIO) return false; Object o = quien(d); return o == null || o instanceof Datos.Esbirro && ((Datos.Esbirro) o).encargo < 0; }

    private void mueve(Datos.Esbirro e, int d) {
        if (espera >= 0) return; if (!sirve(e, d)) { no(""); return; } Datos.Esbirro otro = (Datos.Esbirro) quien(d), entra = e.vivo ? otro : e, sale = e.vivo ? e : otro; elegido = null; espera = d; l.casa.vibra(Lienzo.TOQUE);
        if (sale == null) { pide("traer_esbirro", entra, () -> l.datos.trae(entra)); return; } if (entra == null) { pide("guardar_esbirro", sale, () -> l.datos.alVivero(sale, d)); return; }
        /* con los tres lugares llenos primero sale uno; si después no puede entrar el otro, el que salió queda en el vivero */
        l.casa.pide("guardar_esbirro", cual(sale), (si, razon) -> { if (!si) { espera = -1; no(razon); return; } l.casa.pide("traer_esbirro", cual(entra), (si2, razon2) -> { espera = -1; if (si2) { l.datos.cambia(sale, entra); listo(); } else { l.datos.saca(sale); l.colonia(); no(razon2); } }); });
    }
    private byte[] cual(Datos.Esbirro e) { return new byte[] {(byte) l.datos.todos.indexOf(e)}; }
    private void pide(String clave, Datos.Esbirro e, Runnable haz) { l.casa.pide(clave, cual(e), (si, razon) -> { espera = -1; if (!si) { no(razon); return; } haz.run(); listo(); }); }
    private void listo() { l.hecho("cambiar"); l.colonia(); l.casa.vibra(Lienzo.SI); } private void no(String razon) { falla = 1; l.casa.vibra(Lienzo.NO); if (!razon.isEmpty()) l.di(l.razon(razon)); }

    @Override void dibuja(Pincel p, float dt) {
        falla = Math.max(0, falla - dt * 2); p.vivero(); if (!p.noche) p.caja(0, 0, Pincel.W, Pincel.H, 0x050b0a, .18f); p.letrero("Cambiar", 495); int n = l.datos.lugares(); if (!rueda) corre = Math.max(0, Math.min(tope(), corre)); int meta = arrastra ? donde(lx, ly - 60) : -1; Datos.Esbirro activo = lleva != null ? lleva : elegido;
        p.c.save(); p.c.clipRect(0, TECHO, Pincel.W, PISO + 60); for (int f = 0; f < filas(); f++) { float y = Y0 + f * FILA - corre; if (p.noche) p.hebra(40, y, 1184, 52, 0x3a2456); else p.pieza("repisa", 38, y); for (int k = f * 4; k < Math.min(n, f * 4 + 4); k++) { Object o = l.datos.en(k); Estantes.maceta(l, p, k, px(k), y + 8, 1.12f, arrastra && o == lleva && o != null); marco(p, px(k) - 138, y - 310, 276, 320, k, o, activo, meta); if (o instanceof Datos.Esbirro) p.centroCabe(px(k), y + 72, ((Datos.Esbirro) o).visible(), 1, 280, p.noche ? 0x1d7672 : Pincel.CREMA); if (espera == k) p.espera(px(k), y - 170); } } p.c.restore();
        p.panel(42, 1642, 1182, 558); p.centroCabe(632, 1672, "Contigo", 2, 800, p.acento()); List<Datos.Esbirro> g = l.datos.vivos(); for (int i = 0; i < 3; i++) { Datos.Esbirro e = i < g.size() ? g.get(i) : null; marco(p, SX[i] - 180, 1756, 360, 420, MIO + i, e, activo, meta); if (espera == MIO + i) p.espera(SX[i], 1960); if (e == null) { p.sombra(SX[i], SUELO, 110, .5f); continue; } if (e.encargo >= 0) { p.figura(p.capas.de("enc-" + e.encargo), SX[i], SUELO - 30, .9f, .9f, 0, 0, true); p.centroCabe(SX[i], 2110, Estantes.falta(e), 1, 330, p.suave()); continue; } if (!(arrastra && e == lleva)) dibuja(p, e, SX[i], SUELO, 330, i); p.centroCabe(SX[i], 2110, e.visible(), 1, 330, p.tinta()); }
        p.boton(p.mx(52, 1160), 2272, 1160, 236, "Listo", true, () -> { l.casa.vibra(Lienzo.TOQUE); l.va("colonia", null); });
        if (arrastra && lleva != null) { p.brillo(lx, ly - 120, 190, 190, Pincel.VIVO, .35f); dibuja(p, lleva, lx, ly - 10, 380, 0); } else if (espera < 0 && !g.isEmpty() && !l.datos.guardados().isEmpty() && elegido == null) { Datos.Esbirro a = l.datos.guardados().get(0); float ax = px(a.maceta), ay = py(a.maceta) - 170, bx = SX[Math.min(2, g.size())], by = 1950; if (l.mano("cambiar", dt, ax, ay, bx, by)) for (int i = 0; i < 12; i++) p.caja(ax + (bx - ax) * i / 11f - 6, ay + (by - ay) * i / 11f - 6, 12, 12, Pincel.VIVO, .8f); }
    }
    private void dibuja(Pincel p, Datos.Esbirro e, float x, float base, float alto, int i) { float r = .014f * (float) Math.sin(p.hora * 2 + i); p.criatura(e, l.cuidado.de(l.datos.todos.indexOf(e)), i % 2, (p.hora + i) % 4.6 < .14, x + falla * 10 * (float) Math.sin(p.hora * 40), base, alto, 1 - r, 1 + r, 0, 0, true, false); }
    private void marco(Pincel p, float x, float y, float an, float al, int d, Object o, Datos.Esbirro a, int meta) { boolean el = a != null && o == a, va = sirve(a, d); if (!el && !va) return; float f = el || d == meta ? 1 : .35f + .2f * (float) Math.sin(p.hora * 3); if (d == meta && va) p.brillo(x + an / 2, y + al / 2, an * .7f, al * .7f, Pincel.VIVO, .4f); int g = p.bloques() ? 12 : 8; for (int s = 0; s < 4; s++) { float cx = s % 2 == 0 ? x : x + an - 60, cy = s < 2 ? y : y + al - g; p.caja(cx, cy, 60, g, Pincel.VIVO, f); p.caja(s % 2 == 0 ? x : x + an - g, s < 2 ? y : y + al - 60, g, 60, Pincel.VIVO, f); } }

    @Override boolean baja(float x, float y) { x0 = lx = x; y0 = uy = ly = y; arrastra = rueda = false; lleva = null; if (espera >= 0 || y > 2240) return false; Object o = quien(donde(x, y)); if (o instanceof Datos.Esbirro && ((Datos.Esbirro) o).encargo < 0) { lleva = (Datos.Esbirro) o; l.casa.vibra(Lienzo.TOQUE); } return true; }
    @Override void mueve(float x, float y) { if (Math.hypot(x - x0, y - y0) > 34 && !arrastra && !rueda) { if (lleva != null) { arrastra = true; elegido = null; } else if (y0 < PISO) rueda = true; } if (rueda) corre = Math.max(-60, Math.min(tope() + 60, corre - (y - uy))); uy = ly = y; lx = x; }
    @Override void sube(float x, float y, boolean toque) { Datos.Esbirro e = lleva; boolean iba = arrastra; lleva = null; arrastra = rueda = false; if (iba) { int d = donde(x, y - 60); if (sirve(e, d)) mueve(e, d); else elegido = e; return; } if (!toque) return; int d = donde(x, y); if (d < 0) { elegido = null; return; } if (elegido != null && sirve(elegido, d)) mueve(elegido, d); else elegido = e == elegido ? null : e; }
}
