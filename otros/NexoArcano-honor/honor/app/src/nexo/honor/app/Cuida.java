package nexo.honor.app;

import java.util.*;

/** Las manos del cuidado: un toque, o arrastrar la comida, llevar la nube, acariciar, tapar y bajar la luz. Las reglas están en «Cuidado»; aquí solo se toca y se dibuja. */
final class Cuida {
    /** Todo cuidado se ve en verde: es ayudar. */ static final int VERDE = 0x46e16e, NADA = -1, TAPAR = 4; static final String[] ROTULO = {"Comer", "Agua", "Cariño", "Dormir"}; private static final int[][] ARCO = {{172, 2230}, {478, 2060}, {786, 2060}, {1092, 2230}};
    private static final int[][] MIGA = {{0x7fa650, 0x4f7a3a}, {0xa87a4a, 0x74462a}, {0x5a4028, 0xc96a24}}; private static final class Suelo { int tipo; float x, y, t; Vida.Ser quien; }
    /** Lo que le está pasando a uno ahora mismo. */ private static final class Algo { float masca, tapado, moja, roce, oscuro, no, mimo, crece; int come; boolean dio, seco; }
    private final Lienzo l; private final Vida v; private final Map<Datos.Esbirro, Algo> algo = new HashMap<>(); private final List<Suelo> suelo = new ArrayList<>();
    /** Lo que mide un Anciano aquí, y si se usa el dibujo grande. */ float alto = 430; boolean cerca; /** Lo que mide el que está solo y cerca, o 0. */ float fijo;
    private float mx, my, mk = 1; private int lleva = NADA, boton = NADA; private float lx, ly, junto, toque, ultX; private boolean abajo, nube, corrio, largo; private Vida.Ser mano, sola; private float nx = 700, na, vx, nubeSola; private boolean oscuro; private float sombra, cuenta = 60, gotea;
    Cuida(Lienzo l, Vida v) { this.l = l; this.v = v; }
    /** Dónde está la escena en la pantalla. */ void marco(float x, float y, float k) { mx = x; my = y; mk = k; }
    private float ax(float x) { return (x - mx) / mk; } private float ay(float y) { return (y - my) / mk; }
    void brota(float x, float y, int rgb, int n, int ancho) { if (!l.calma) l.esporas.suelta(x * mk + mx, y * mk + my, rgb, n, Math.round(ancho * mk)); }
    private Algo de(Vida.Ser s) { return algo.computeIfAbsent(s.e, k -> new Algo()); } private int id(Vida.Ser s) { return l.datos.todos.indexOf(s.e); } Cuidado.Uno uno(Vida.Ser s) { return l.cuidado.de(id(s)); }
    float mide(Vida.Ser s) { float m = fijo > 0 ? fijo : alto * Datos.ALTO[s.e.etapa]; if (s.e.talla) return m; float c = de(s).crece; c = c * c * (3 - 2 * c); return 322 + (m - 322) * c; }
    void entra() { algo.clear(); suelo.clear(); lleva = boton = NADA; nube = abajo = largo = false; mano = sola = null; oscuro = false; sombra = na = nubeSola = 0; l.pasa(); if (dormidos()) v.termina(); }
    boolean activa() { if (abajo || oscuro || na > 0 || nubeSola > 0 || !suelo.isEmpty() || sombra > .01f) return true; for (Algo a : algo.values()) if (a.masca > 0 || a.tapado > 0 || a.mimo > 0) return true; return false; }
    /** Alguno está dormido por falta de visitas: no hay escenas hasta que despierte. */ boolean dormidos() { for (Vida.Ser s : v.seres) if (uno(s).dormido) return true; return false; }
    private boolean cierra(Vida.Ser s) { Algo a = de(s); return a.tapado > 0 || a.oscuro > 1.2f || a.mimo > 0 || a.roce > 60 && mano == s; }
    /** El dibujo de cada cuidado. */ String dibujo(Vida.Ser s, int que) { return que == Cuidado.COMIDA ? "cuida-" + l.cuidado.plato(s.e, id(s)) : que == Cuidado.AGUA ? "cuida-3" : que == Cuidado.COMPANIA ? "carino" : "cuida-5"; }
    /** Lo único que pide, o -1. */ int pide(Vida.Ser s) { Cuidado.Uno u = uno(s); if (s.e.caracter == Datos.PEGOTE && !u.dormido && u.tiene[2] < Cuidado.NORMAL) return Cuidado.COMPANIA; return l.cuidado.pide(id(s)); }

    // ---- los cuatro, en arco, donde llega el pulgar ----
    private float cx(int i) { return l.p.mx(ARCO[i][0] - 140, 280); } private int arco(float x, float y) { if (cerca) for (int i = 0; i < 4; i++) if (x >= cx(i) && x < cx(i) + 280 && y >= ARCO[i][1] - 140 && y < ARCO[i][1] + 140) return i; return NADA; }
    void arco(Pincel p, Vida.Ser s) { int pide = s == null ? -1 : pide(s), k = p.letras.cabeTodo(2, 240, ROTULO); for (int i = 0; i < 4; i++) { int q = i; float x = cx(i), y = ARCO[i][1] - 140; if (pide == i || boton == i) p.brillo(x + 140, y + 140, 230, 230, VERDE, .34f + .10f * (float) Math.sin(p.hora * 3)); p.dibujado(x, y, 280, 280, "arco" + i, s == null ? "carino" : dibujo(s, i), i == 0 ? 1.7f : i == 1 ? 1.45f : i == 2 ? .82f : 1.2f, ROTULO[i], k, pide == i, s == null, () -> { if (largo) { largo = false; return; } if (s != null) mima(s, q); }); } }
    /** Un toque basta: se lo da entero. */
    void mima(Vida.Ser s, int que) { v.termina(); Algo a = de(s); if (a.masca > 0 || a.tapado > 0 || a.mimo > 0 || nubeSola > 0) return; l.casa.vibra(Lienzo.PUNTADA); if (que == Cuidado.COMIDA) deja(l.cuidado.plato(s.e, id(s)), s.x + (s.x < 700 ? 110 : -110), s.y + 10, s); else if (que == Cuidado.AGUA) { a.moja = 0; sola = s; nubeSola = 2.2f; nx = s.x; } else if (que == Cuidado.COMPANIA) a.mimo = 1.5f; else tapa(s); }

    // ---- el dedo ----
    private Vida.Ser bajo(float x, float y, float mas) { Vida.Ser r = null; for (Vida.Ser s : v.seres) { float m = mide(s); if (Math.abs(x - s.x) < m * .42f + 20 + mas && y > s.y - s.alza - m - 20 - mas && y < s.y - s.alza + 20 + mas && (r == null || Math.abs(x - s.x) < Math.abs(x - r.x))) r = s; } return r; }
    boolean baja(float x, float y) { ultX = x; toque = 0; corrio = largo = false; lx = ax(x); ly = ay(y); boton = arco(x, y); if (boton >= 0) { abajo = true; return true; } mano = bajo(lx, ly, 0); if (mano == null) return false; abajo = true; de(mano).dio = false; return true; }
    void mueve(float x, float y) {
        float dx = (x - ultX) / mk; ultX = x; lx = ax(x); ly = ay(y); if (boton >= 0 && lleva < 0 && !nube && !largo && arco(x, y) != boton && !v.seres.isEmpty()) { v.termina(); if (boton == Cuidado.COMIDA) lleva = l.cuidado.plato(v.seres.get(0).e, id(v.seres.get(0))); else if (boton == Cuidado.AGUA) { nube = true; nx = lx; vx = 0; for (Algo a : algo.values()) a.moja = 0; } else if (boton == Cuidado.DESCANSO) lleva = TAPAR; else mano = v.seres.get(0); boton = NADA; }
        if (mano != null) { Vida.Ser s = mano; float m = mide(s); if (Math.abs(lx - s.x) < m * .6f && ly > s.y - s.alza - m * 1.3f && ly < s.y - s.alza + 60) { Algo a = de(s); if (!corrio && Math.abs(dx) > 2) { corrio = true; v.termina(); } float antes = a.roce; a.roce += Math.abs(dx) * 322 / m; s.giro = Math.max(-11, Math.min(11, s.giro + dx * .10f)); if ((int) (a.roce / 110) > (int) (antes / 110)) { l.casa.vibra(Lienzo.TOQUE); brota(lx, ly, VERDE, 3, 14); } if (a.roce > 560 && !a.dio) { a.dio = true; a.roce = 0; da(s, Cuidado.COMPANIA, 0); } } } if (nube) { nx = Math.max(300, Math.min(1100, lx)); }
    }
    void sube(float x, float y) { abajo = nube = oscuro = false; mano = null; boton = NADA; int q = lleva; lleva = NADA; if (q < 0 || arco(x, y) >= 0) return; Vida.Ser s = bajo(ax(x), ay(y), 40); if (q == TAPAR) { if (s != null) tapa(s); return; } deja(q, ax(x), ay(y), s); }
    private void deja(int tipo, float x, float y, Vida.Ser s) { if (suelo.size() > 5) suelo.remove(0); Suelo q = new Suelo(); q.tipo = tipo; q.x = cerca ? Math.max(560, Math.min(860, x)) : Math.max(270, Math.min(1130, x)); q.y = cerca ? Math.max(1392, Math.min(1420, y)) : Math.max(1400, Math.min(1525, y)); q.quien = s != null ? s : hambriento(q.x); suelo.add(q); l.casa.vibra(Lienzo.TOQUE); }
    /** Va el que tiene más hambre; si ninguno, el más cercano se asoma a mirar. */
    private Vida.Ser hambriento(float x) { Vida.Ser r = null; float m = 1e9f; for (Vida.Ser s : v.seres) { int i = id(s); float f = l.cuidado.quiere(s.e, i, Cuidado.COMIDA) == Cuidado.SUMA ? l.cuidado.de(i).tiene[0] : 1000 + Math.abs(s.x - x); if (f < m && de(s).masca <= 0) { m = f; r = s; } } return r; }
    private void tapa(Vida.Ser s) { v.termina(); Algo a = de(s); a.tapado = 5; a.dio = false; l.casa.vibra(Lienzo.PUNTADA); }

    /** Se lo da, y él muestra cómo le cayó: con un salto, mirando a otro lado o esperando otra cosa. */
    void da(Vida.Ser s, int que, int como) {
        int i = id(s); if (i < 0) return; l.pasa(); Cuidado.Uno u = l.cuidado.de(i); int antes = u.estados(), q = l.cuidado.quiere(s.e, i, que); boolean paso = l.cuidado.cuida(s.e, i, que, como, l.dia()); l.guarda(); Algo a = de(s);
        if (q == Cuidado.ESPERA) { a.no = 1.6f; l.casa.vibra(Lienzo.FALTAN); return; } if (q == Cuidado.LLENA) { if (que == Cuidado.COMIDA) a.no = 1; l.casa.vibra(Lienzo.TOQUE); return; }
        boolean gusta = que == Cuidado.COMIDA && como == Cuidado.gusto(s.e); if (que != Cuidado.DESCANSO) s.salta(gusta ? 430 : 260); l.casa.vibra(gusta || que == Cuidado.COMPANIA ? Lienzo.SI : Lienzo.PUNTADA); brota(s.x, s.y - mide(s) * .7f, VERDE, gusta ? 34 : 16, 34); if (u.estados() != antes) l.manda(i); if (paso) { l.casa.vibra(Lienzo.SI); l.di(Cuidado.PASOS[u.paso()]); }
    }

    // ---- lo que pasa solo ----
    void paso(float dt) {
        cuenta += dt; if (cuenta > 60) { cuenta = 0; l.pasa(); } if (activa()) v.espera = Math.max(v.espera, 4); toque += dt; if (boton == Cuidado.DESCANSO && abajo && toque > .5f && !largo) { largo = oscuro = true; for (Algo a : algo.values()) { a.oscuro = 0; a.seco = false; } v.termina(); l.casa.vibra(Lienzo.PUNTADA); } sombra += ((oscuro ? 1 : 0) - sombra) * Math.min(1, dt * 3.4f); if (!oscuro && sombra < .01f) sombra = 0;
        boolean hay = nube || nubeSola > 0; if (nubeSola > 0) { nubeSola -= dt; if (sola != null) nx = sola.x; } na = Math.max(0, Math.min(1, na + (hay ? dt * 5 : -dt * 2.4f))); if (na > 0) { float g = nube && l.inclina && !l.calma ? l.casa.suelo()[0] : 0; if (Math.abs(g) < .5f) g = 0; vx += (Math.max(-1, Math.min(1, g / 4.5f)) * 620 - vx) * Math.min(1, dt * 4); nx = Math.max(300, Math.min(1100, nx + vx * dt)); gotea += dt; if (gotea > .34f && hay) { gotea = 0; l.casa.vibra(Lienzo.TOQUE); } }
        if (lleva >= 0 && lleva < 3) { Vida.Ser s = bajo(lx, ly, 10); if (s != null && uno(s).paso() >= 2 && de(s).masca <= 0) { junto += dt; if (junto > .3f) { junto = 0; muerde(s, lleva); lleva = NADA; } } else junto = 0; }
        for (Iterator<Suelo> it = suelo.iterator(); it.hasNext(); ) { Suelo q = it.next(); q.t += dt; Vida.Ser s = q.quien; if (s == null || !v.seres.contains(s) || q.t > 9) { it.remove(); continue; } if (de(s).masca > 0 || de(s).tapado > 0) continue; float lado = s.x < q.x ? -1 : 1; if (Math.abs(s.x - q.x) > 128 || Math.abs(s.y - q.y) > 40) s.va(q.x + lado * 104, q.y - 6); else { s.lado = lado < 0 ? 0 : 1; if (l.cuidado.quiere(s.e, id(s), Cuidado.COMIDA) == Cuidado.SUMA) { muerde(s, q.tipo); it.remove(); } else { if (q.t < 8) { q.t = 8; da(s, Cuidado.COMIDA, q.tipo); } } } }
        for (int i = 0; i < v.seres.size(); i++) { Vida.Ser s = v.seres.get(i); Algo a = de(s); if (!s.e.talla) { a.crece += dt / 2.2f; if (a.crece >= 1) { s.e.talla = true; l.colonia(); s.salta(260); brota(s.x, s.y - 160, Pincel.VIVO, 18, 40); } } a.no = Math.max(0, a.no - dt); if (mano != s && a.roce > 0) a.roce = Math.max(0, a.roce - dt * 90); /* las pasadas cortas se suman */
            if (a.masca > 0) { float m = a.masca; a.masca -= dt; s.giro = 5 * Math.max(0, (float) Math.sin(a.masca * 13)) * (s.lado == 0 ? 1 : -1); if ((int) (m * 3) != (int) (a.masca * 3) && a.masca > 0) l.casa.vibra(Lienzo.TOQUE); if (a.masca <= 0) { da(s, Cuidado.COMIDA, a.come); vuelve(i); } }
            if (a.mimo > 0) { a.mimo -= dt; s.giro = 6 * (float) Math.sin(a.mimo * 9); if (a.mimo <= 0) da(s, Cuidado.COMPANIA, 0); }
            if (a.tapado > 0) { a.tapado -= dt; if (a.tapado < 3.6f && !a.dio) { a.dio = true; da(s, Cuidado.DESCANSO, Cuidado.HOJA); } if (a.tapado <= 0) s.salta(200); }
            if (oscuro) { a.oscuro += dt; if (a.oscuro > 1.6f + i * .5f && !a.seco) { a.seco = true; da(s, Cuidado.DESCANSO, Cuidado.OSCURO); } } else a.oscuro = 0;
            if (na > .5f && Math.abs(s.x - nx) < 150 && (nube || sola == s)) { float antes = a.moja; a.moja += dt; s.tiembla = .5f; if (antes < 1.1f && a.moja >= 1.1f) da(s, Cuidado.AGUA, 0); } else if (v.escena == Vida.NADA) s.tiembla = 0; }
    }
    private void vuelve(int i) { boolean mas = false; for (Suelo q : suelo) if (q.quien == v.seres.get(i)) mas = true; if (!mas) v.seres.get(i).va(v.sitio(i)[0], v.sitio(i)[1]); }
    private void muerde(Vida.Ser s, int tipo) { Algo a = de(s); a.masca = 1.5f; a.come = tipo; }

    // ---- dibujo ----
    /** El esbirro con lo que le falta a la vista, sin barras ni números. */
    void ser(Pincel p, Vida.Ser s, boolean ojos, float x, float r) {
        Algo a = de(s); Cuidado.Uno u = uno(s); boolean quieto = s.llego() && s.alza <= 0 && a.masca <= 0 && mano != s && v.escena == Vida.NADA && a.moja <= 0; float gira = 0, m = mide(s), f = m / 322; int lado = s.lado; float sueno = u.tiene[Cuidado.DESCANSO], solo = u.tiene[Cuidado.COMPANIA];
        if (u.dormido) { ojos = true; gira = lado == 0 ? 7 : -7; } else { if (sueno < Cuidado.NORMAL) { ojos |= Math.sin(p.hora * .8 + s.x) > -.5; if (quieto) gira += 6 * (float) Math.sin(p.hora * 1.7 + s.x * .01); } else if (sueno < 72) ojos |= Math.sin(p.hora * .9 + s.x) > .72; if (quieto && a.tapado <= 0 && a.mimo <= 0) { if (solo < Cuidado.NORMAL || a.no > 0) lado = lado == 0 ? 2 : 3; else if (solo < 72) gira += lado == 0 ? 4 : -4; } }
        p.tamano(s.e, u, lado, ojos || cierra(s), x, s.y, m, s.sx * (1 - r), s.sy * (1 + r), s.giro + gira, s.alza, true, cerca);
        if (a.masca > 0) { float k = a.masca / 1.5f, bx = s.x + (s.lado == 0 ? 74 : -74) * f, by = s.y - 84 * f; p.figura(p.capas.de("cuida-" + a.come), bx, by + 34, .8f * k + .1f, .8f * k + .1f, 8 * (float) Math.sin(a.masca * 13), 0, false); for (int i = 0; i < 5; i++) { float h = (float) ((p.hora * 1.7 + i * .21) % 1); int t = p.bloques() ? 12 : 8; p.caja(bx + (i - 2) * 16 + 10 * h * (i - 2), by + 90 * f * h, t, t, MIGA[a.come][i & 1], 1 - h); } }
        if (a.moja > 0 && na > 0) for (int i = 0; i < 4; i++) { float h = (float) ((p.hora * 2.2 + i * .25) % 1); p.caja(s.x + (i - 1.5f) * 46 * f, s.y - 190 * f - 34 * h, 8, 8, 0xbfe8f4, (1 - h) * na); }
        if (a.tapado > 0) { float k = Math.min(1, Math.min(a.tapado, 5 - a.tapado) * 4) * f; p.figura(p.capas.de("manta"), s.x, s.y - 26 * f, (cerca ? .8f : 1.25f) * k, (cerca ? .8f : 1.25f) * k * (1 + .03f * (float) Math.sin(p.hora * 1.8)), 0, 0, false); }
        if (a.mimo > 0) { float k = 40 * (float) Math.sin(a.mimo * 9); p.brillo(s.x + k, s.y - m, m * .4f, m * .3f, VERDE, .5f); }
        if (u.paso() == 4 && v.escena == Vida.NADA && quieto && a.tapado <= 0) { int q = s.e.hongo; float g = .5f + .5f * (float) Math.sin(p.hora * 1.6), ox = m * .30f + 14; p.brillo(s.x + ox, s.y - 20, 66, 46, s.e.espora(), .22f + .16f * g); p.hongo(q, s.x + ox, s.y + 12, false, .7f + .05f * g); if (!u.suyo) { u.suyo = true; l.guarda(); } }
    }
    /** Lo que pide, en su nube. Tocarla lo cuida. */
    void nubecita(Pincel p, Vida.Ser s, float k) { int q = pide(s); Algo a = de(s); if (q < 0 || a.masca > 0 || a.tapado > 0 || a.mimo > 0 || nubeSola > 0 || s.alza > 0) return; float m = mide(s), x = s.x + m * .34f + 60 * k, y = s.y - m * .95f - 70 * k; p.c.save(); p.c.translate(x, y); p.c.scale(k, k); p.pide(0, 0, dibujo(s, q), .82f); p.c.restore(); p.zona(x - 90 * k, y - 90 * k, 180 * k, 200 * k, null, () -> { l.hecho("nube"); mima(s, q); }); }
    void cosas(Pincel p) { float f = cerca ? .8f : 1.1f; for (Suelo q : suelo) p.figura(p.capas.de("cuida-" + q.tipo), q.x, q.y, f, f, 0, Math.max(0, 60 - q.t * 420), true); }
    /** La nube y su lluvia, por delante. */
    void nube(Pincel p) { if (na <= 0) return; float m = 0; for (Vida.Ser s : v.seres) m = Math.max(m, mide(s)); float y = 1360 - m - 30 * na + 6 * (float) Math.sin(p.hora * 2); int t = p.bloques() ? 12 : 6; for (int i = 0; i < 34; i++) { float x = nx - 132 + (i * 83) % 264, h = (float) ((i * .137 + p.hora * 1.9) % 1); p.caja(x, y + 10 + h * (1480 - y), t, p.bloques() ? 36 : 40, 0x8fd0e8, .7f * na); } p.figura(p.capas.de("nube"), nx, y, .7f + .3f * na, .7f + .3f * na, 0, 0, false); }
    /** La penumbra cubre la escena, no los botones. */ void penumbra(Pincel p) { if (sombra > 0) p.caja(0, 0, Pincel.W, Pincel.H, 0x02060c, .62f * sombra); }
    void enMano(Pincel p) { if (lleva < 0) return; float x = lx * mk + mx, y = ly * mk + my; if (lleva == TAPAR) p.figura(p.capas.de("manta"), x, y + 40, 1.1f, 1.1f, 4 * (float) Math.sin(p.hora * 5), 0, false); else p.figura(p.capas.de("cuida-" + lleva), x, y - 20, 1.6f, 1.6f, 5 * (float) Math.sin(p.hora * 6), 0, false); }
}
