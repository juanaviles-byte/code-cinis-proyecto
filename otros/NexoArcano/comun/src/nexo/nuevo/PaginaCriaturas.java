package nexo.nuevo;

import java.util.*;

/** El álbum de cuerpos: los que tiene se ven enteros; los demás, en sombra y sin nombre. */
final class PaginaCriaturas extends Pagina {
    private static final String F = "autor/cuerpos.txt"; private String elegida = ""; PaginaCriaturas(Cuaderno c) { super(c, "Criaturas"); }
    boolean hay() { return c.t.hay(F); } private Map<String, Integer> tiene() { Map<String, Integer> m = new LinkedHashMap<>(); for (String[] q : c.d.lista("cuerpos")) m.put(q[0], Datos.numero(q, 1, 0)); return m; }
    void entra() { if (c.t.uno(F, c.d.de("cuerpo")) != null) elegida = c.d.de("cuerpo"); else if (elegida.isEmpty()) elegida = c.t.de(F).get(0)[0]; } String huella() { return elegida + tiene().containsKey(elegida); }
    void molde(Granos.Molde m) { Modelo q = c.t.modelo("autor/criaturas/" + elegida); if (q == null) return; boolean mia = tiene().containsKey(elegida); q.cuadros((g, p, nx, ny, nz, col, luz) -> m.cara(p, nx, ny, nz, mia ? col : Granos.tono(0x2c2a34, (int) p[0], (int) p[1], .10f), mia && luz)); }
    void escribe(Hoja h) {
        Map<String, Integer> t = tiene(); h.titulo(nombre); h.suave(t.size() + " de " + c.t.de(F).size()); h.baja(.1f); String ahora = c.d.de("cuerpo"); for (String[] q : c.t.de(F)) { boolean mia = t.containsKey(q[0]), esta = q[0].equals(elegida); h.fila(mia ? Datos.en(q, 1) : "", !mia ? "" : q[0].equals(ahora) ? "Ahora" : "", esta, mia ? 0xa074f7 : 0x2c2a34, () -> elegida = q[0]); if (!esta) continue; if (!mia) { h.suave(Datos.en(q, 5)); h.baja(.1f); continue; } h.puntos("Confianza", t.get(q[0]), 3); h.dato("R2", Datos.en(q, 2)); h.dato("L2", Datos.en(q, 3)); h.dato("Cuánto duele", dolor(t.get(q[0]))); h.baja(.15f); }
    }
    /** El dolor baja con la confianza, como dice la primera línea del archivo. */ private static String dolor(int n) { return n <= 0 ? "Dos corazones" : n == 1 ? "Menos" : "Apenas uno"; }
}
