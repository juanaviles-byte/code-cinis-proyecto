package nexo.nuevo;

import java.util.*;

/** El álbum de cartas y el mazo con su dorso. */
final class PaginaCartas extends Pagina {
    private static final String F = "cartas.txt", G = "cartas-otras.txt", M = "mazos.txt", T = "tintas.txt"; private String elegida = "", mirado = ""; private boolean otros; PaginaCartas(Cuaderno c) { super(c, "Cartas"); }
    boolean hay() { return c.t.hay(F); } float lado() { return .5f; }
    /** Los colores de las ocho tintas, los mismos con que la app ya viste a sus clases. */ static final Map<String, Integer> TINTA = Map.of("virtud", 0xffc83a, "vigilia", 0x5cb4dc, "alquimia", 0xff8a1c, "naturaleza", 0x5cb03c, "temple", 0xd05a2c, "sombras", 0x8a48e0, "corrupcion", 0xb8203a, "oficio", 0xc4753b); private static int tinta(String s, int si) { return TINTA.getOrDefault(s, si); }
    private Map<String, Integer> tengo() { Map<String, Integer> m = new HashMap<>(); for (String[] q : c.d.lista("cartas")) m.merge(limpio(q[0]), Datos.numero(q, 1, 1), Integer::sum); return m; } private static String limpio(String s) { return s.startsWith("+") ? s.substring(1) : s; }
    private String mio() { return Datos.en(c.d.partes("mazo"), 0); } private String[] mazo() { String[] q = c.t.uno(M, mirado.isEmpty() ? mio() : mirado); return q; } private String[] carta(String id) { String[] q = c.t.uno(F, id); return q != null ? q : c.t.uno(F, "+" + id); }
    String huella() { return elegida + mirado + c.d.de("mazo"); }
    void molde(Granos.Molde m) {
        String[] q = c.t.uno(F, elegida), o = q == null ? c.t.uno(G, elegida) : null, z = mazo(); if (q != null || o != null) { naipe(m, tinta(Datos.en(q == null ? o : q, 5), z == null ? 0x8a6a44 : tinta(Datos.en(z, 2), 0x8a6a44)), 0xeadfc4, 0x3a2a20, elegida.hashCode(), false, false, false); return; }
        int marco = z == null ? 0x8a5a34 : tinta(Datos.en(z, 2), 0x6a6670); naipe(m, marco, 0x241f2c, z == null ? 0xc4a06a : tinta(Datos.en(z, 3), Granos.luz(marco, 1.35f) & 0xffffff), z == null ? 5 : z[0].hashCode(), true, false, false);
    }
    /** Una carta de bloquecillos: marco levantado, signo en relieve y su dorso. */
    static void naipe(Granos.Molde m, int marco, int centro, int tono, int dibujo, boolean dorso, boolean reves, boolean luz) {
        float s = .5f; int an = 26, al = 40; for (int j = 0; j < al; j++) for (int i = 0; i < an; i++) { boolean canto = i < 2 || j < 2 || i >= an - 2 || j >= al - 2, filo = !canto && (i == 3 || j == 3 || i == an - 4 || j == al - 4); int a = Math.min(i, an - 1 - i), b = dorso ? Math.min(j, al - 1 - j) + 2 : j; if (reves) b = al - 1 - b; boolean marca = !canto && a > 3 && b > 7 && b < 30 && signo(dibujo, (12 - a) / 2, (b - 8) / 2); int col = canto ? marco : marca ? tono : filo ? Granos.mezcla(centro, marco, .6f) : centro; float x = (i - an / 2f + .5f) * s, y = (al / 2f - j - .5f) * s; m.punto(x, y, 0, 0, 0, 0, Granos.tono(col, i, j, .09f), marca && luz ? .7f : 0); if (canto || marca) m.punto(x, y, s, 0, 0, 0, Granos.tono(col, j, i, .09f), marca && luz ? .7f : 0); m.punto(x, y, -s, 0, 0, 0, Granos.tono(marco, i, j, .16f), 0); }
    }
    /** Un signo de lados iguales, siempre el mismo para la misma carta. */ static boolean signo(int semilla, int i, int j) { if (i < 0 || j < 0 || j > 10) return false; int h = semilla * 0x9E3779B1 + (i * 7 + j) * 0x85EBCA6B; h = (h ^ h >>> 15) * 0xC2B2AE35; float borde = (float) Math.hypot(i / 5f, (j - 5) / 6f); return ((h ^ h >>> 13) & 255) < 235 - 190 * borde; }
    void escribe(Hoja h) {
        h.titulo(nombre);
        String[] d = c.d.partes("mazo"), z = mazo(); h.subtitulo("Mazo"); if (d.length > 2) { h.dato("Ganados", d[1]); h.dato("Perdidos", d[2]); }
        if (z != null) { h.fila(Datos.en(z, 1), "", elegida.isEmpty(), tinta(Datos.en(z, 2), 0x6a6670), () -> { elegida = ""; }); tinta(h, Datos.en(z, 2)); tinta(h, Datos.en(z, 3)); if (!z[0].equals(mio())) h.boton("Usar este dorso", () -> c.pide("dorso", PaginaMapa.letras(z[0]))); veinte(h, z); }
        h.fila("Ver los mazos", otros ? "−" : "+", false, 0, () -> otros = !otros); if (otros) for (String[] q : c.t.de(M)) if (!Datos.en(q, 2).isEmpty() && (z == null || !q[0].equals(z[0]))) h.fila(Datos.en(q, 1), "", false, tinta(Datos.en(q, 2), 0x6a6670), () -> { mirado = q[0]; elegida = ""; otros = false; });
        Map<String, Integer> t = tengo(); List<String[]> l = c.t.de(F); int van = 0; for (String[] q : l) if (t.containsKey(limpio(q[0]))) van++; h.subtitulo("Álbum: " + van + " de " + l.size()); for (String[] q : l) if (t.containsKey(limpio(q[0]))) una(h, q, t.get(limpio(q[0]))); int faltan = l.size() - van, por = Math.max(1, (int) (h.w / (.8f * h.u))); if (faltan > 0) { h.baja(.1f); for (int i = 0; i < faltan; i++) h.cuadro(h.x + i % por * .8f * h.u, h.y + i / por * .98f * h.u, .66f * h.u, .86f * h.u, Granos.mezcla(h.e.papelD, h.e.tinta, .32f), true); h.y += ((faltan - 1) / por + 1) * .98f * h.u; }
    }
    private void una(Hoja h, String[] q, int n) { boolean esta = q[0].equals(elegida); h.fila(Datos.en(q, 1), n > 1 ? "×" + n : "", esta, tinta(Datos.en(q, 5), 0x8a6a44), () -> { elegida = q[0]; }); if (!esta) return; h.dato("Cuesta", Datos.en(q, 2)); h.dato("Golpe", Datos.en(q, 3)); h.dato("Aguante", Datos.en(q, 4)); tinta(h, Datos.en(q, 5)); h.suave(Datos.en(q, 6)); h.baja(.15f); }
    /** Las veinte cartas del mazo, juntando las repetidas. */
    private void veinte(Hoja h, String[] z) { Map<String, Integer> n = new LinkedHashMap<>(); for (String k : Datos.en(z, 4).split(",")) if (!k.isEmpty()) n.merge(k, 1, Integer::sum); for (Map.Entry<String, Integer> k : n.entrySet()) { String id = k.getKey().split(":")[0], tin = k.getKey().contains(":") ? k.getKey().split(":")[1] : ""; String[] q = carta(id); if (q != null) { String[] r = q.clone(); if (r.length > 5 && r[5].isEmpty()) r[5] = tin; una(h, r, k.getValue()); continue; } String[] o = c.t.uno(G, id); if (o == null) continue; boolean esta = id.equals(elegida); h.fila(Datos.en(o, 2), k.getValue() > 1 ? "×" + k.getValue() : "", esta, 0xb8a888, () -> { elegida = id; }); if (!esta) continue; h.dato("Cuesta", Datos.en(o, 3)); h.suave(Datos.en(o, 4)); if (!Datos.en(o, 5).isEmpty()) par(h, "Al revés", Datos.en(o, 5)); h.baja(.15f); } }
    private void tinta(Hoja h, String id) { String[] q = c.t.uno(T, id); if (q == null) return; h.parrafo(Datos.en(q, 1), .48f, h.e.acento); h.suave(Datos.en(q, 2)); h.dato("Con tres iguales", Datos.en(q, 3)); h.baja(.08f); }
    private static void par(Hoja h, String n, String v) { if (v.isEmpty()) return; h.parrafo(n, .46f, h.e.suave); h.texto(v); }
}
