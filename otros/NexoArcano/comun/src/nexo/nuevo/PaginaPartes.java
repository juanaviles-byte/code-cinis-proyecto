package nexo.nuevo;

import java.util.*;

/** El cuerpo por partes: seis lugares, lo que hay para cada uno y el que ya está levantado. */
final class PaginaPartes extends Pagina {
    private static final String F = "partes.txt"; private static final String[] LUGARES = {"Cabeza", "Torso", "Brazo derecho", "Brazo izquierdo", "Patas", "Espalda"}, CLAVE = {"cabeza", "torso", "brazo", "brazo", "patas", "espalda"}; private int lugar = 1; PaginaPartes(Cuaderno c) { super(c, "Cuerpos por partes"); }
    boolean hay() { return c.t.hay(F); } float lado() { return 1; } String huella() { return lugar + c.d.de("levantado") + c.d.de("partes"); }
    /** De la caja del dibujo a su lugar: las dos piernas son uno solo. */ private static int de(int caja) { return caja == 5 ? 4 : caja == 6 ? 5 : caja; } private static final float[] ESPALDA = {-3, 13, -5, 3, 23, -2};
    private List<String[]> para(int i) { List<String[]> r = new ArrayList<>(); for (String[] q : c.t.de(F)) if (Datos.en(q, 3).toLowerCase(Locale.ROOT).startsWith(CLAVE[i])) r.add(q); return r; } private Map<String, Integer> tengo() { Map<String, Integer> m = new HashMap<>(); for (String[] q : c.d.lista("partes")) m.put(q[0], Datos.numero(q, 1, 1)); return m; }
    /** Lo que lleva puesto en ese lugar. El guion quiere decir que no lleva. */ private String puesto(int i) { String s = Datos.en(c.d.partes("levantado"), 3 + i); return s.equals("-") ? "" : s; } private String[] parte(int i, String id) { for (String[] q : para(i)) if (q[0].equals(id) || q[0].equals(id + "_" + CLAVE[i]) || Datos.en(q, 2).equals(id)) return q; return null; }
    void molde(Granos.Molde m) {
        Map<String, Integer> t = tengo(); for (int i = 0; i < 7; i++) { int k = de(i); String de = puesto(k); if (de.isEmpty()) for (String[] q : para(k)) if (t.containsKey(q[0])) { de = Datos.en(q, 2); break; } boolean hay = !de.isEmpty(), esta = k == lugar; float s = esta ? 1.5f : 0, dx = k == 2 ? -s : k == 3 ? s : 0, dy = k == 0 ? s : k == 4 ? -s : 0, dz = k == 5 ? -s : k == 1 ? s : 0; float[] q = i == 6 ? ESPALDA : Figuras.PERSONA[i]; m.caja(q[0] + dx, q[1] - 16 + dy, q[2] + dz, q[3] + dx, q[4] - 16 + dy, q[5] + dz, 1, hay ? Figuras.color(de) : 0x4a4640, 0, .14f); }
        float dy = lugar == 0 ? 1.5f : 0; for (int k = -1; k <= 1; k += 2) for (int j = 0; j < 2; j++) m.punto(k * 2 + (j - .5f), 12.5f + dy, 4.06f, 0, 0, 1, 0x141014, 0);
    }
    @Override float giro() { return lugar == 5 ? 2.6f : 0; }
    void toca(float x, float y, Cuaderno.Marco m) { float mejor = 1.6f * c.hoja.u; for (int i = 0; i < 7; i++) { float[] q = i == 6 ? ESPALDA : Figuras.PERSONA[i], v = c.pantalla((q[0] + q[3]) / 2, (q[1] + q[4]) / 2 - 16, (q[2] + q[5]) / 2); float d = (float) Math.hypot(v[0] - x, v[1] - y) + (i == 6 ? .5f * c.hoja.u : 0); if (d < mejor) { mejor = d; lugar = de(i); } } }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] v = c.d.partes("levantado"), tope = c.d.partes("tope"); if (v.length > 2 && !v[0].isEmpty()) { h.subtitulo(v[0]); h.dato("Vida", v[1] + " de " + v[2]); h.barra(Datos.numero(v, 1, 0) / (float) Math.max(1, Datos.numero(v, 2, 1)), 0xe8323c); String de = Datos.en(v, 9); if (!de.isEmpty()) h.dato("Hecho de", Character.toUpperCase(de.charAt(0)) + de.substring(1)); } if (tope.length > 1) { h.dato("Puntos", tope[0] + " de " + tope[1]); h.barra(Datos.numero(tope, 0, 0) / (float) Math.max(1, Datos.numero(tope, 1, 1)), h.e.hiloVivo); }
        Map<String, Integer> t = tengo(); for (int i = 0; i < 6; i++) { int k = i; List<String[]> l = para(i); int n = 0; for (String[] q : l) n += t.getOrDefault(q[0], 0); boolean esta = i == lugar; h.fila(LUGARES[i], n > 0 ? "×" + n : "", esta, 0, () -> lugar = k); if (!esta) continue; String[] lleva = puesto(i).isEmpty() ? null : parte(i, puesto(i)); if (lleva != null) h.dato("Lleva", Datos.en(lleva, 1)); for (String[] q : l) { Integer hay = t.get(q[0]); if (hay == null) continue; h.dato(Datos.en(q, 1), "×" + hay); h.suave(Datos.en(q, 4)); if (!Datos.en(q, 5).isEmpty()) h.dato("Puntos", Datos.en(q, 5)); h.baja(.08f); } }
    }
}
