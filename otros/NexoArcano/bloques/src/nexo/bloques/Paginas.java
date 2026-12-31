package nexo.bloques;

import java.util.*;

/** Páginas: todo lo que puedo hacer con este libro, como la lista de recetas de una mesa. */
final class Paginas extends Gesto {
    private final List<String[]> cuales = new ArrayList<>();
    Paginas(Interfaz u) { super(u); for (String q : new String[] {"trazo", "altar", u.clase.gesto, "juramento", "marca"}) { String[] d = Interfaz.dinamica(q); if (d != null && !cuales.contains(d)) cuales.add(d); } }
    String titulo() { return "Páginas"; } void entrar() {} void casilla(int i) { u.abrirGesto(cuales.get(i)[0]); } void fondo(Lienzo l, int x, int y) {} void actualizar(float dt) {}
    void panel(Lienzo l, int x, int y, int an, int al) {
        int por = u.parado ? 1 : 2, filas = (cuales.size() + por - 1) / por, a = (an - 4 * (por - 1)) / por, h = Math.min(48, (al - 4 * (filas - 1)) / filas); for (int i = 0; i < cuales.size(); i++) { String[] d = cuales.get(i); int cx = x + i % por * (a + 4), cy = y + i / por * (h + 4); boolean hunde = u.hundida("casilla" + i); l.placa(cx, cy, a, h, u.clase.piedra, hunde); int o = hunde ? 1 : 0; l.casilla(cx + 7, cy + h / 2 - 13 + o, 26, 26, u.clase.panel); l.sprite(cx + 12, cy + h / 2 - 8 + o, "i_" + d[0], 0); List<String> r = l.letra.partir(d[0].equals("escudo") && !u.clase.id.equals("baluarte_del_temple") ? d[2].replace("oro", "metal") : d[2], a - 48, false); int j = cy + (h - 11 - r.size() * 10) / 2 + 2 + o; l.texto(cx + 40, j, d[1].isEmpty() ? u.clase.ficha.artefacto : d[1], Interfaz.CLARO); for (String s : r) l.texto(cx + 40, j += 10, s, Interfaz.CLARO); u.zona("casilla", i, cx, cy, a, h); }
    }
}
