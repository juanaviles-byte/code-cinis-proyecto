package nexo.nuevo;

import java.util.*;

/** Las cartas con que se llama a una criatura o se es ella: el mazo abierto en abanico y la elegida de pie sobre su carta. */
final class PaginaAlmacen extends Pagina {
    private static final String F = "almacen.txt", T = "almacen-textos.json", K = "codecinis.formas."; private static final int VAN = 7; private String elegida = ""; PaginaAlmacen(Cuaderno c) { super(c, "Cartas para llamar"); }
    boolean hay() { return c.t.hay(F); } float lado() { return 1; } float alza() { return .36f; } private List<String[]> mazo() { return c.d.lista("almacen"); } private String di(String k) { return c.t.dicho(T, K + k); }
    private String[] una() { List<String[]> l = mazo(); for (String[] q : l) if (q[0].equals(elegida)) return q; return l.isEmpty() ? null : l.get(0); } private static boolean libre(String[] q) { return Datos.en(q, 2).equals("libre") || Datos.en(q, 2).isEmpty(); } private static float gris(String[] q) { String e = Datos.en(q, 2); return e.equals("invocada") ? .85f : e.equals("descansa") ? .6f : 0; }
    String huella() { StringBuilder s = new StringBuilder(); String[] u = una(); if (u != null) s.append(u[0]); for (String[] q : mazo()) s.append(q[0]).append(Datos.en(q, 1)).append(Datos.en(q, 2)); return s.toString(); }
    /** Las del abanico: las que siguen a la elegida, dando la vuelta. */ private List<String[]> abanico() { List<String[]> l = mazo(), r = new ArrayList<>(); String[] u = una(); int de = u == null ? 0 : l.indexOf(u); for (int i = 1; i < l.size() && r.size() < VAN; i++) r.add(l.get((de + i) % l.size())); return r; }
    private static float[] sitio(int i, int n) { float d = i - (n - 1) / 2f; return new float[] {Math.round(d * 7), Math.round(29 - d * d * 1.2f), -17 - i, -d * .18f}; }
    void molde(Granos.Molde m) {
        List<String[]> l = abanico(); String[] u = una(); int n = Math.max(l.size(), u == null ? 5 : 0); for (int i = 0; i < n; i++) { String[] q = i < l.size() ? l.get(i) : null; float[] s = sitio(i, n); m.orden = .55f + .4f * i / n; carta(m, s, q == null ? 0x6a5a48 : Fieras.apaga(Fieras.color(q[0]), gris(q)), q == null ? 5 : q[0].hashCode()); } m.orden = -1; if (u == null) return;
        // su carta, acostada, con el nivel en tres cuadros en el borde de adelante
        int marco = Fieras.apaga(Fieras.color(u[0]), gris(u)), nivel = Datos.numero(u, 1, 1), centro = Fieras.apaga(0xe4d8bc, gris(u)); for (int j = 0; j < 34; j++) for (int i = 0; i < 24; i++) { boolean canto = i < 2 || j < 2 || i > 21 || j > 31; m.punto(i - 11.5f, 0, j - 15.5f, 0, 0, 0, Granos.tono(canto ? marco : centro, i, j, .09f), 0); if (canto) m.punto(i - 11.5f, 1, j - 15.5f, 0, 0, 0, Granos.tono(marco, j, i, .09f), 0); }
        for (int k = 0; k < 3; k++) for (int j = 0; j < 3; j++) for (int i = 0; i < 4; i++) m.punto((k - 1) * 6 + i - 1.5f, 1, 12.5f + j, 0, 0, 0, k < nivel ? Fieras.apaga(0xffb43c, gris(u)) : 0x5c5246, k < nivel && gris(u) == 0 ? .8f : 0); Fieras.pon(m, u[0], .5f, gris(u));
    }
    private static void carta(Granos.Molde m, float[] s, int marco, int dibujo) { for (int j = 0; j < 19; j++) for (int i = 0; i < 13; i++) { boolean canto = i == 0 || j == 0 || i == 12 || j == 18; int a = Math.min(i, 12 - i), b = Math.min(j, 18 - j); boolean marca = !canto && a > 1 && b > 2 && PaginaCartas.signo(dibujo, 6 - a, b - 2); m.punto(s[0] + i - 6, s[1] + 9 - j + Math.round((i - 6) * s[3]), s[2], 0, 0, 0, Granos.tono(canto || marca ? marco : 0x2a2430, i, j, .10f), 0); } }
    void toca(float x, float y, Cuaderno.Marco m) { List<String[]> l = abanico(); float mejor = 1.3f * c.hoja.u; String cual = ""; for (int i = 0; i < l.size(); i++) { float[] s = sitio(i, l.size()), v = c.pantalla(s[0], s[1] + 4, s[2]); float d = (float) Math.hypot(v[0] - x, v[1] - y); if (d < mejor) { mejor = d; cual = l.get(i)[0]; } } if (!cual.isEmpty()) elegida = cual; }
    /** La que descansa lleva su cuenta encima. */ @Override void encima(Hoja h, Cuaderno.Marco m) { String[] u = una(); if (u == null || !Datos.en(u, 2).equals("descansa")) return; float[] v = c.pantalla(0, Fieras.alto(u[0]) + 5, 0); if (v[0] < 0) return; String t = Datos.en(u, 3) + " s"; float l = .62f * h.u, w = h.p.ancho(t, l) + .4f * h.u; h.cuadro(v[0] - w / 2, v[1] - .55f * h.u, w, .85f * h.u, 0xff2a1f1a, false); h.centro(t, v[0], v[1] + .06f * h.u, l, 0xfffff0d8); }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] via = c.mio("vias.txt"); if (via == null) via = c.mio("autor/vias.txt"); if (via == null) via = c.t.uno("vias.txt", "0"); h.texto(Datos.en(via == null ? new String[0] : via, 1)); h.baja(.08f); h.suave(di("almacen.dice")); h.baja(.15f);
        List<String[]> l = mazo(); if (l.isEmpty()) { h.subtitulo(di("almacen.nada")); h.suave(di("almacen.nada.dice")); return; } String[] u = una();
        for (String[] q : l) {
            boolean esta = q == u || q[0].equals(u[0]); String e = Datos.en(q, 2); h.fila(nombre(q[0]), e.equals("descansa") ? Datos.en(q, 3) + " s" : "", esta, Fieras.apaga(Fieras.color(q[0]), gris(q)) | 0x010101, () -> elegida = q[0]); if (!esta) continue; h.baja(.06f); h.puntos("Nivel", Datos.numero(q, 1, 1), 3);
            for (String a : Datos.en(q, 4).split(",")) for (String[] s : c.abre) { String n = c.t.dice(s[0], a, 1); if (!n.isEmpty()) { h.suave(di(s[1]).replace("%s", n)); break; } }
            if (e.equals("descansa")) h.texto(di("cartas.descansa").replace("%s", Datos.en(q, 3))); else if (!libre(q)) h.texto(di("almacen.uso." + e)); else pedidos(h, q[0]); h.baja(.1f);
        }
    }
    /** Los botones que le sirven a la clase puesta; a las demás la carta les queda para mirarla. */
    private void pedidos(Hoja h, String carta) { String[] p = c.mio("llaman.txt"); if (p == null) p = c.mio("autor/llaman.txt"); if (p == null || p.length < 2) return; h.baja(.08f); int n = p.length - 1; float a = (h.w - .2f * h.u * (n - 1)) / n; for (int i = 0; i < n; i++) { String[] b = p[i + 1].split("~"); h.boton(b[0], h.x + i * (a + .2f * h.u), a, () -> c.pide("carta", PaginaMapa.letras(b[1] + " " + carta)), true); } h.y += 1.34f * h.u; }
    private String nombre(String e) { String n = c.t.dice(F, e, 1); if (!n.isEmpty()) return n; n = e.substring(e.indexOf(':') + 1).replace('_', ' '); return n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1); }
}
