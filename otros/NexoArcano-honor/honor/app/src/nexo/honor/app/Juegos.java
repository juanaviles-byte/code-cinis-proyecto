package nexo.honor.app;

import java.time.LocalDate;
import java.util.*;

/** El álbum de la colonia. */
final class Juegos {
    private Juegos() { } static void arma(Lienzo l) { l.hojas.put("album", new Album(l)); }
    /** El primer día, el primer amigo y cada herencia. */
    static final class Album extends Pantalla {
        private int hoja; Album(Lienzo l) { super(l); } @Override void entra(Object x) { hoja = 0; } @Override boolean atras() { l.va("colonia", null); return true; }
        private static final String[] MES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"}; static String dia(long d) { LocalDate f = LocalDate.ofEpochDay(Math.max(0, Math.min(99999, d))); return f.getDayOfMonth() + " de " + MES[f.getMonthValue() - 1] + " de " + f.getYear(); }
        private void uno(Pincel p, Datos.Esbirro e, float x, float y, float k, int lado) { float s = .014f * (float) Math.sin(p.hora * 2 + x); p.figura(p.esbirro(e, lado, (p.hora + x * .01) % 4.7 < .14), x, y, k * (1 - s), k * (1 + s), 0, 0, true); }
        @Override void desliza(int h) { int n = Math.max(1, (l.cuidado.recuerdos.size() + 2) / 3); hoja = Math.floorMod(hoja + h, n); l.casa.vibra(Lienzo.PUNTADA); }
        @Override void dibuja(Pincel p, float dt) {
            p.fondo(true); l.costura(); p.titulo("Álbum"); List<Cuidado.Recuerdo> r = l.cuidado.recuerdos; int n = Math.max(1, (r.size() + 2) / 3); if (hoja >= n) hoja = 0; if (n > 1) p.flechas(() -> desliza(-1), () -> desliza(1));
            for (int i = 0; i < 3; i++) { int k = hoja * 3 + i; float y = 600 + i * 390; if (k >= r.size()) continue; Cuidado.Recuerdo c = r.get(k); p.panel(198, y, 984, 348); Datos.Esbirro a = c.a >= 0 && c.a < l.datos.todos.size() ? l.datos.todos.get(c.a) : null, b = c.b >= 0 && c.b < l.datos.todos.size() ? l.datos.todos.get(c.b) : null; if (a != null) uno(p, a, b == null ? 370 : 330, y + 310, .72f, 0); if (b != null) uno(p, b, 520, y + 312, c.tipo == Cuidado.HEREDA ? .5f : .72f, 1);
                String t = c.tipo == Cuidado.PRIMERO ? "Primer día" : c.tipo == Cuidado.AMIGO ? "Primer amigo" : "Herencia"; p.centroCabe(890, y + 70, t, 2, 540, p.acento()); String[] w = {a == null ? "" : b == null ? a.visible() : a.visible() + " y " + b.visible(), dia(c.dia)}; int g = p.letras.cabeTodo(1, 560, w); p.centro(890, y + 180, w[0], g, p.tinta()); p.centro(890, y + 250, w[1], g, p.suave()); }
            l.cintas(-1); p.boton(30, 1992, 1206, 168, "Vivero", true, () -> l.va("colonia", null)); l.objetos();
        }
    }
}
