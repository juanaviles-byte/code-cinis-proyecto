package nexo.nuevo;

import java.util.*;

/** La piel del Ingeniero: cuánto cubre, la Brasa que gasta y sus acciones. Sale del cierre y corre por el cuerpo; con «cuna», la mesa lo arma desde abajo. */
final class PaginaPiel extends Pagina {
    private static final String F = "piel.txt"; PaginaPiel(Cuaderno c) { super(c, "Piel"); }
    boolean hay() { return c.t.hay(F); } private boolean enCuna() { return c.d.hay("cuna"); } private int cubre() { return enCuna() ? Datos.numero(c.d.de("cuna"), 0) : Datos.numero(c.d.partes("piel"), 0, 0); } private String ahora() { return Datos.en(c.d.partes("piel"), 4); }
    String huella() { return enCuna() + " " + cubre() / 2 + " " + puno(); } private boolean puno() { return ahora().equals("atrapa") || ahora().equals("golpe"); } float lado() { return 1; }
    void molde(Granos.Molde m) {
        m.orden = 0; for (int i = 0; i < 6; i++) Figuras.parte(m, i, i == 0 ? 0xa8785c : i < 4 ? 0x5a5048 : 0x3e3a38, .10f); for (int k = -1; k <= 1; k += 2) m.punto(k * 2.5f, 12.5f, 4.06f, 0, 0, 1, 0x241a18, 0); m.orden = -1; float[] e = new float[12];
        // la cuna va primero: ya está ahí cuando empieza a subir la piel
        Modelo u = enCuna() ? c.t.modelo("piel/cuna") : null; if (u != null) for (int k = 0; k < 4; k++) { double a = k * Math.PI / 2; float co = (float) Math.cos(a), se = (float) Math.sin(a); int n = k; u.cuadros((g, p, nx, ny, nz, col, luz) -> { if (n > 0 && !u.grupos.get(g).equals("petalo")) return; for (int i = 0; i < 12; i += 3) { float b = p[i + 2] - 3; e[i] = p[i] * co + b * se; e[i + 1] = p[i + 1] - 17.5f; e[i + 2] = -p[i] * se + b * co; } m.cara(e, nx * co + nz * se, ny, -nx * se + nz * co, col, luz); }); }
        if (corre.isEmpty()) ordena(); float van = cubre() / 100f; for (float[] p : enCuna() ? sube : corre) { if (p[0] > van) break; m.orden = Math.min(1, p[0] / Math.max(.05f, van)); pon(m, p); } if (puno() && van > .8f) { m.orden = 1; for (float[] p : punos) pon(m, p); }
    }
    private static void pon(Granos.Molde m, float[] p) { m.cara(Arrays.copyOfRange(p, 1, 13), p[13], p[14], p[15], (int) p[16], p[17] > 0); }
    /** Las caras de la piel en el orden en que llegan, así al avanzar solo llegan las nuevas: del cierre hacia afuera, o de los pies a la cabeza en la cuna. */ private final List<float[]> corre = new ArrayList<>(), sube = new ArrayList<>(), punos = new ArrayList<>();
    private void ordena() {
        Modelo q = c.t.modelo("piel/piel"); if (q == null) return; int[] paso = new int[q.grupos.size()]; for (int i = 0; i < paso.length; i++) { String g = q.grupos.get(i); paso[i] = Datos.numero(g.substring(g.indexOf('.') + 1), 0); } // cada grupo dice a cuántos pasos queda del cierre; el nueve son los puños grandes
        q.cuadros((g, e, nx, ny, nz, col, luz) -> { float x = (e[0] + e[6]) / 2, y = (e[1] + e[7]) / 2, z = (e[2] + e[8]) / 2, azar = (Granos.tono(0x808080, (int) x * 7 + (int) z, (int) y, .9f) & 255) / 255f; float[] p = new float[18]; p[0] = (paso[g] + azar) / 7; for (int i = 0; i < 12; i++) p[i + 1] = e[i] + (i % 3 == 1 ? 8 : 0); p[13] = nx; p[14] = ny; p[15] = nz; p[16] = col; p[17] = luz ? 1 : 0; if (paso[g] == 9) { punos.add(p); return; } corre.add(p); p = p.clone(); p[0] = Math.max(.01f, Math.min(1, (y + 24.8f + azar) / 34.2f)); sube.add(p); }); Comparator<float[]> o = (a, b) -> Float.compare(a[0], b[0]); corre.sort(o); sube.sort(o);
    }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] p = c.d.partes("piel"); if (enCuna()) h.dato(c.t.dice(F, "cuna", 1), cubre() + " %"); else if (p.length > 0) h.dato("Cubre", cubre() + " %"); if (enCuna() || p.length > 0) h.barra(cubre() / 100f, 0xff9632); h.dato("Brasa por golpe", Datos.en(p, 1)); h.dato("Arma", dice(Datos.en(p, 2))); h.dato("Armadura", dice(Datos.en(p, 3))); h.dato("Ahora", dice(ahora()));
        for (String[] q : c.t.de(F)) { h.linea(); h.parrafo(Datos.en(q, 1), .54f, ahora().equals(q[0]) ? h.e.acento : h.e.tinta); h.dato("Botón", Datos.en(q, 2)); h.dato("Brasa", Datos.en(q, 3)); h.suave(Datos.en(q, 4)); }
    }
    private String dice(String id) { String n = c.t.dice(F, id, 1); if (!n.isEmpty() || id.isEmpty()) return n; if (id.equals("cenida")) return "Ceñida"; return Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' '); }
}
