package nexo.honor.app;

import java.util.*;

/** La primera pantalla es su vivero: los que descansan arriba, los tres adelante y el libro flotando. Lo demás está dentro del libro. */
final class Estantes extends Pantalla {
    static final float ALTO = 240, FILA = 372, Y0 = 1190, TECHO = 790, PISO = 1612, MX = -68, MY = 560; static final int[] X = {180, 482, 784, 1086};
    final Vida v = new Vida(System.nanoTime()); private final Cuida q; private final Map<Datos.Esbirro, int[]> vuelven = new HashMap<>(); private float corre, impulso, y0, uy, x0, quieto, salto; private boolean dedo, movio, enEstante; private Object bajo; Estantes(Lienzo l) { super(l); q = new Cuida(l, v); v.afuera = false; q.marco(MX, MY, 1); }
    @Override boolean cose() { return false; } @Override boolean atras() { return false; } @Override void sale() { l.guarda(); dedo = false; }
    @Override void entra(Object trae) {
        l.pasa(); List<Datos.Esbirro> g = l.datos.conmigo(); v.pon(g); q.entra(); dedo = false; if (!l.datos.todos.isEmpty() && l.cuidado.recuerda(Cuidado.PRIMERO, l.dia(), 0, -1)) l.guarda(); v.prestan = null; for (int i = 0; i < v.seres.size(); i++) for (int k = i + 1; k < v.seres.size(); k++) if (v.prestan == null && l.datos.amigos(v.seres.get(i).e, v.seres.get(k).e)) v.prestan = new Vida.Ser[] {v.seres.get(i), v.seres.get(k)};
        vuelven.clear(); for (Vida.Ser s : v.seres) if (s.e.trajo != null) { vuelven.put(s.e, s.e.trajo); s.x = 1430; s.y = s.ay = 1480; }
        if (trae instanceof Datos.Esbirro) { Datos.Esbirro e = (Datos.Esbirro) trae; for (Vida.Ser s : v.seres) if (s.e == e) s.salta(320); if (!e.vivo) muestra(e.maceta); } if (trae instanceof Datos.Siembra) { muestra(((Datos.Siembra) trae).maceta); }
    }
    private int filas() { return Math.max(2, (l.datos.lugares() + 3) / 4); } private float tope() { return (filas() - 2) * FILA; } private void muestra(int k) { corre = Math.max(0, Math.min(tope(), (k / 4 - 1) * FILA)); }
    /** Con dos macetas van al medio. */ static float x(int k, int n) { return n <= 2 ? X[1 + k] : X[k % 4]; }

    /** Una maceta con quien la ocupa. «y» es donde se apoya. La usa también la hoja de cambiar. */
    static void maceta(Lienzo l, Pincel p, int k, float x, float y, float f, boolean sinNadie) {
        Object o = sinNadie ? null : l.datos.en(k); Datos.Siembra s = o instanceof Datos.Siembra ? (Datos.Siembra) o : null; boolean seca = s != null && s.seca() && !s.suya; p.figura(p.capas.de(seca ? "maceta-seca" : "maceta"), x, y, f, f, 0, 0, true); float b = y - 112 * f, r = .014f * (float) Math.sin(p.hora * 1.7 + k);
        if (o instanceof Datos.Esbirro) { Datos.Esbirro e = (Datos.Esbirro) o; p.criatura(e, Cuidado.PLENO, k % 2, Math.sin(p.hora * .5 + k * 1.9) < .55, x, b, ALTO * f, 1 - r, 1 + r, 1.5f * (float) Math.sin(p.hora * .9 + k), 0, false, false); }
        if (s != null) { float a = 1 - s.falta / nexo.micelio.Vivero.BROTA; int c = s.acompana >= 0 ? nexo.color.Paleta.deHongos(s.hongo, s.acompana) : nexo.color.Paleta.pigmento(s.hongo); float g = f * (a < .5f ? .8f + a * .8f : .8f + (a - .5f) * .9f); p.figura(p.capas.tenido("semilla-" + (a < .5f ? 0 : 1), 0x9cd65a, c, nexo.color.Paleta.motas(c), null, false), x, b, g * (1 - r), g * (1 + r), 2 * (float) Math.sin(p.hora * 1.3 + k), 0, false); if (s.don >= 0) p.chispas(x, b, 90 * f, 130 * f); }
    }
    @Override void dibuja(Pincel p, float dt) {
        tiempo(dt); p.vivero(); int n = l.datos.lugares(); if (!dedo) { corre += impulso * dt; impulso *= Math.max(0, 1 - 4 * dt); if (corre < 0) corre += -corre * Math.min(1, dt * 10); if (corre > tope()) corre -= (corre - tope()) * Math.min(1, dt * 10); }
        p.c.save(); p.c.clipRect(p.noche ? 0 : 44, TECHO, p.noche ? 1264 : 1220, PISO); for (int f = 0; f < filas(); f++) { float y = Y0 + f * FILA - corre; if (y < TECHO + 60 || y > PISO + 330) continue; if (p.noche) p.hebra(40, y, 1184, 52, 0x3a2456); else p.pieza("repisa", 38, y); for (int k = f * 4; k < Math.min(n, f * 4 + 4); k++) uno(p, k, x(k, n), y + 8, y); } p.c.restore();
        if (tope() > 0 && !p.noche) { float t = 700f / (tope() + 700), a = PISO - TECHO - 40; p.caja(1226, TECHO + 20 + (a - a * t) * Math.max(0, Math.min(1, corre / tope())), 8, a * t, Pincel.CREMA, .4f); }
        p.letrero("Vivero", 495); salto = Math.max(0, salto - dt * 3); float fl = 7 * (float) Math.sin(p.hora * 1.1), h = (float) Math.sin((1 - salto) * Math.PI) * salto; p.brillo(632, 730, 250, 190, Pincel.VIVO, .16f + .06f * (float) Math.sin(p.hora * 1.4)); p.figura(p.capas.de(p.noche ? "libro-flota-noche" : "libro-flota"), 632, 846, 1 + h * .05f, 1 - h * .05f, .6f * (float) Math.sin(p.hora * .7), 8 + fl, false); p.zona(440, 580, 384, 270, "libro", () -> { salto = 1; l.casa.vibra(Lienzo.PUNTADA); l.va("inicio", null); });
        p.marco(MX, MY, 1); List<Vida.Ser> orden = new ArrayList<>(v.seres); orden.sort((a, b) -> Float.compare(a.y, b.y)); for (Vida.Ser s : orden) ser(p, s); q.cosas(p); cosa(p); q.nube(p); for (Vida.Ser s : orden) q.nubecita(p, s, 1); p.suelta(); carteles(p);
        botones(p); if (!v.seres.isEmpty()) { Vida.Ser s = v.seres.get(0); float x = s.x + MX, y = s.y + MY - q.mide(s) * .5f; if (!l.mano("tocar", dt, x, y, x, y)) if (l.datos.todos.size() > 1) l.mano("mantener", dt, x, y, x, y + 14); }
    }
    private void tiempo(float dt) {
        boolean cuida = q.activa(); if (!l.calma || v.escena != Vida.NADA || cuida) v.paso(dt, l.calma || cuida || q.dormidos(), l.p.noche); q.paso(dt); quieto += dt;
        for (Datos.Siembra s : new ArrayList<>(l.datos.siembras)) if (s.falta <= 0 && !s.suya) { Datos.Esbirro e = l.datos.brota(s); l.colonia(); l.casa.vibra(Lienzo.SI); if (!l.calma) l.esporas.suelta(x(e.maceta, l.datos.lugares()), Y0 - 160 + e.maceta / 4 * FILA - corre, e.espora(), 24, 40); }
        if (!vuelven.isEmpty()) for (Vida.Ser s : v.seres) { int[] t = vuelven.get(s.e); if (t != null && s.llego()) { vuelven.remove(s.e); s.e.trajo = null; l.colonia(); s.salta(420); l.casa.vibra(Lienzo.SI); if (!l.calma) l.esporas.suelta(s.x + MX, s.y + MY - 300, Pincel.VIVO, 30, 60); l.di(Salidas.trajo(t)); break; } }
        if (dedo && !movio && bajo != null && quieto > .45f) { Object b = bajo; dedo = false; l.olvida(); l.hecho("mantener"); l.casa.vibra(Lienzo.PUNTADA); l.va("cambiar", b); }
        if (v.comieron != null) { Datos.Esbirro a = v.comieron[0].e, b = v.comieron[1].e; v.comieron = null; if (!l.casa.unido()) { boolean si = l.datos.comieron(a, b, l.dia()); l.colonia(); if (si) { l.amigos(a, b); l.di("Ahora son amigos: " + a.visible() + " y " + b.visible()); l.casa.vibra(Lienzo.SI); } } }
    }
    private void uno(Pincel p, int k, float x, float y, float repisa) {
        maceta(l, p, k, x, y, 1, false); Object o = l.datos.en(k); if (repisa < TECHO + 200 || repisa > PISO + 40) return; Datos.Siembra s = o instanceof Datos.Siembra ? (Datos.Siembra) o : null;
        if (s != null && s.seca() && !s.suya) { p.c.save(); p.c.translate(x + 62, y - 262); p.c.scale(.72f, .72f); p.pide(0, 0, "cuida-3", .8f); p.c.restore(); }
        p.zona(x - 125, y - 300, 250, 320, null, () -> { l.casa.vibra(Lienzo.PUNTADA); if (o instanceof Datos.Esbirro) l.va("esbirro", o); else if (s == null) l.va("cama", k); else if (s.suya) l.di("Brota en " + Math.max(1, Math.round(s.falta)) + " min"); else if (s.agua < Datos.RIEGO - 1) { s.agua = Datos.RIEGO; l.colonia(); l.casa.vibra(Lienzo.SI); if (!l.calma) l.esporas.suelta(x, y - 200, Cuida.VERDE, 16, 40); } else l.di("Brota en " + Math.max(1, Math.round(s.falta)) + " min"); });
    }
    private void ser(Pincel p, Vida.Ser s) {
        boolean ojos = s.duerme || s.guino < 0; float m = q.mide(s), k = m / 322, dx = s.tiembla * 4 * (float) Math.sin(p.hora * 60 + s.x), r = .014f * (float) Math.sin(p.hora * 2.2 + s.x * .01); Capas.Trozo t = s.sinGorro && s.e.etapa >= 2 ? p.capas.tenido("pelado-" + s.e.hongo + "-" + s.lado, s.e.cuerpo >= 0 ? s.e.cuerpo : Pincel.CUERPO[s.e.hongo], Pincel.luz(s.e.colorSombrero(), .88f), s.e.colorMotas(), null, false) : null;
        if (t != null) p.figura(t, s.x + dx, s.y, k * s.sx * (1 - r), k * s.sy * (1 + r), s.giro, s.alza, true); else q.ser(p, s, ojos, s.x + dx, r); if (v.escena == Vida.SOMBRERO && v.cosa && v.seres.size() > 1 && s == v.quien(1)) { Datos.Esbirro d = v.quien(0).e; p.figura(p.capas.tenido("gorro-" + d.hongo, 0, Pincel.luz(d.colorSombrero(), .88f), d.colorMotas(), null, false), s.x + dx, s.y - 90 * k, .62f * k, .62f * k, 4 * (float) Math.sin(p.hora * 9), s.alza, false); }
        int[] tr = vuelven.get(s.e); if (tr != null) p.figura(p.capas.de("enc-" + tr[0]), s.x, s.y - m + 10, .6f, .6f, 5 * (float) Math.sin(p.hora * 7), s.alza, false);
        p.zona(s.x - m * .42f - 20, s.y - s.alza - m - 20, m * .84f + 40, m + 50, null, () -> { l.hecho("tocar"); l.casa.vibra(Lienzo.PUNTADA); l.va("cerca", s.e); });
    }
    private void cosa(Pincel p) { if (!v.cosa) return; float x = v.cosaX, y = v.cosaY - v.cosaAlza; switch (v.escena) { case Vida.POLILLA: { float a = (float) Math.abs(Math.sin(p.hora * 22)); p.brillo(x, y, 60, 60, 0xffe0a0, .5f); p.caja(x - 6, y - 12, 12, 24, 0xe8d8b0); p.caja(x - 6 - 24 * a, y - 12, 24 * a, 18, 0xfff0c8); p.caja(x + 6, y - 12, 24 * a, 18, 0xfff0c8); break; } case Vida.FLOR: p.caja(x - 3, y - 6, 6, 48, 0x5c8f3a); p.caja(x - 18, y - 30, 36, 12, 0xf4ead0); p.caja(x - 6, y - 42, 12, 36, 0xf4ead0); p.caja(x - 6, y - 30, 12, 12, 0xffb648); break; case Vida.COMIDA: p.sombra(x, y, 54, .6f); p.caja(x - 42, y - 30, 84, 24, 0x74462a); p.caja(x - 30, y - 6, 60, 6, 0x5a3a22); p.caja(x - 36, y - 36, 72, 12, 0xc96a24); p.caja(x - 18, y - 42, 18, 6, 0xe0bc4a); break; default: } }
    /** El que anda de encargo deja huellas y un cartel con lo que falta. */
    private void carteles(Pincel p) {
        int k = 0; for (Datos.Esbirro e : l.datos.vivos()) { if (!e.afuera()) continue; float x = k++ == 0 ? 894 : 34; for (int i = 0; i < 5; i++) { float a = x + 40 + i * 58, b = 2030 + (i & 1) * 26; p.caja(a, b, 24, 14, p.noche ? 0x1d7672 : 0x1c1510, .55f - i * .06f); p.caja(a + 26, b + 3, 8, 8, p.noche ? 0x1d7672 : 0x1c1510, .5f - i * .06f); } cartel(p, x, 1804, e); p.zona(x, 1804, 336, 174, null, () -> { l.casa.vibra(Lienzo.TOQUE); l.va("encargo", e); }); }
    }
    static void cartel(Pincel p, float x, float y, Datos.Esbirro e) { p.panel(x, y, 336, 174); p.figura(p.capas.de("enc-" + e.encargo), x + 74, y + 126, .52f, .52f, 0, 0, true); String t = falta(e); int k = p.letras.cabe(t, 2, 176); p.centro(x + 220, y + 84 - p.letras.alto(k) / 2f, t, k, p.tinta()); }
    static String falta(Datos.Esbirro e) { return !e.sale ? "Al unirse" : e.falta < 1 ? "Ya viene" : Math.round(e.falta) + " min"; }
    private void botones(Pincel p) {
        String[] t = {"Entrenar", "Encargo", "Sembrar", "Bosque"}, va = {"entrenar", "encargo", "cama", ""}; int k = p.letras.cabeTodo(2, 284, t); for (int i = 0; i < 4; i++) { int c = i; p.dibujado(p.mx(28 + i * 304, 296), 2130, 296, 330, "ir" + i, "ir-" + i, 1, t[i], k, false, i == 3, () -> { if (c == 3) { l.casa.vibra(Lienzo.FALTAN); l.di("Todavía no"); } else { l.casa.vibra(Lienzo.TOQUE); l.va(va[c], null); } }); }
        p.caja(572, 2486, 120, p.bloques() ? 6 : 8, p.noche ? 0x1d7672 : Pincel.CREMA, .75f); p.zona(392, 2510, 480, 150, "libro2", () -> { l.casa.vibra(Lienzo.TOQUE); l.va("inicio", null); }); float b = "libro2".equals(p.pulsada) ? 8 * p.hundida : 0; if (p.noche) p.hebra(392, 2510 + b, 480, 150, Pincel.HILO); else p.pieza("boton-480x150-0", 392, 2510 + b); p.figura(p.capas.de(p.noche ? "libro-chico-noche" : "libro-chico"), 490, 2628 + b, 1, 1, 0, 0, false); int q = p.letras.cabe("Libro", 3, 260); p.centro(690, 2585 + b - p.letras.alto(q) / 2f - (p.bloques() ? 0 : 8), "Libro", q, p.noche ? Pincel.HILO : Pincel.CREMA);
    }

    @Override boolean baja(float x, float y) {
        dedo = true; movio = false; quieto = 0; x0 = x; y0 = uy = y; impulso = 0; enEstante = y > TECHO && y < PISO; bajo = null; for (Vida.Ser s : v.seres) { float m = q.mide(s); if (Math.abs(x - MX - s.x) < m * .42f + 20 && y - MY < s.y + 30 && y - MY > s.y - m - 20) bajo = s.e; } if (bajo == null && enEstante) { int n = l.datos.lugares(); for (int k = 0; k < n; k++) { float b = Y0 + 8 + k / 4 * FILA - corre; if (Math.abs(x - x(k, n)) < 125 && y < b + 20 && y > b - 300 && l.datos.en(k) instanceof Datos.Esbirro) bajo = l.datos.en(k); } } return true;
    }
    @Override void mueve(float x, float y) { if (Math.hypot(x - x0, y - y0) > 30) movio = true; if (movio && enEstante) { corre -= y - uy; impulso = Math.max(-2600, Math.min(2600, -(y - uy) * 60)); } uy = y; }
    @Override void sube(float x, float y, boolean toque) { if (movio && !enEstante && y0 - y > 260 && y0 > PISO && Math.abs(x - x0) < y0 - y) { l.casa.vibra(Lienzo.TOQUE); l.va("inicio", null); } dedo = false; }
    @Override boolean viva() { return !l.calma && v.escena != Vida.NADA || !vuelven.isEmpty() || q.activa() || dedo || Math.abs(impulso) > 8 || corre < -1 || corre > tope() + 1; }
}
