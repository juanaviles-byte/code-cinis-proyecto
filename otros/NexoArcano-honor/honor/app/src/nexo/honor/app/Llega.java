package nexo.honor.app;

import nexo.micelio.*;

/** Lo que el juego cuenta de la crianza. Propuesta: vivero, siembra-maceta, etapa-cuál, encargo-cuál y vuelve-cuál. Lo que no calza se ignora. */
final class Llega {
    private Llega() { }
    /** Verdadero si algo cambió y vale un golpecito. */
    static boolean da(Lienzo l, String k, String v) {
        Datos d = l.datos; String[] p = v.split(";"); int g = k.indexOf('-'), i = g < 0 ? -1 : Integer.parseInt(k.substring(g + 1)); String q = g < 0 ? k : k.substring(0, g); boolean si = false; if (g >= 0 && i < 0) return false;
        if (q.equals("vivero") && p.length > 1) { int c = Datos.rango(p[0], 0, 255), m = Datos.rango(p[1], 0, 99); si = c != d.cosas || m != d.macetas; d.cosas = c; d.macetas = m; }
        else if (q.equals("siembra")) { Datos.Siembra s = null; for (Datos.Siembra x : d.siembras) if (x.maceta == i) s = x; if (s == null) return false; float f = Float.parseFloat(p[0]); if (!(f >= 0 && f <= Vivero.BROTA)) return false; s.suya = true; if (f <= 0) { d.brota(s); si = true; } else s.falta = f; }
        else if (i < d.todos.size() && i >= 0) { Datos.Esbirro e = d.todos.get(i);
            if (q.equals("etapa")) { int a = Datos.rango(p[0], 0, 3), n = p.length > 1 ? Datos.rango(p[1], 0, 9) : 0, r = p.length > 2 ? Datos.rango(p[2], -1, 3) : -1; si = a != e.etapa; e.etapa = a; e.lecciones = n; e.rama = r; }
            else if (q.equals("encargo") && p.length > 1) { int t = Datos.rango(p[0], 0, 5), f = Datos.rango(p[1], 0, 999); if (!e.vivo) return false; si = !e.sale || e.encargo != t; e.encargo = t; e.sale = true; e.falta = f; }
            else if (q.equals("vuelve") && p.length > 3) { int t = Datos.rango(p[0], 0, 5), n = Datos.rango(p[1], 0, 99), c = Datos.rango(p[2], 0, 2), x = Datos.rango(p[3], 0, 3); /* el juego lo repite al volver a unirse: solo vale para el que anda afuera */ if (!e.afuera() || e.encargo != t) return false; e.encargo = -1; e.sale = false; e.trajo = new int[] {t, n, c, x}; l.pasa(); if (c > 0) l.cuidado.cansa(i, 15, 20); l.guarda(); si = true; }
            else return false; }
        else return false;
        l.colonia(); if (si) l.refresca(); return si;
    }
}
