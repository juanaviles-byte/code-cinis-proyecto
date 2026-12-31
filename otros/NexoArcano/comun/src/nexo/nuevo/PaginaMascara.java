package nexo.nuevo;

import java.util.*;

/** El rostro puesto, con su gesto, entre la capucha y la capa. Abajo, los cinco pasos. */
final class PaginaMascara extends Pagina {
    private static final String F = "autor/rostros.txt", R = "autor/mascara/"; private String mira = ""; PaginaMascara(Cuaderno c) { super(c, "Máscara"); }
    boolean hay() { return c.t.hay(F); } float alza() { return .06f; } float lado() { return 1; } void entra() { mira = ""; }
    private String mia() { return Datos.en(c.d.partes("rostro"), 0); } private String cual() { return !mira.isEmpty() ? mira : c.t.uno(F, mia()) != null ? mia() : c.t.de(F).get(0)[0]; } private String gesto() { return Datos.en(c.d.partes("rostro"), 1); } String huella() { return cual() + gesto(); }
    void molde(Granos.Molde m) {
        Modelo q = c.t.modelo(R + "mascara_" + cual()); if (q == null) return; float y0 = 5; float[][] va = new float[q.grupos.size()][]; for (int i = 0; i < va.length; i++) va[i] = Cara.lugar(q.grupos.get(i), gesto(), 0, false, 0, 0); float[] e = new float[12]; q.cuadros((g, p, nx, ny, nz, col, luz) -> { float[] v = va[g]; if (v[3] > 0) return; for (int i = 0; i < 12; i += 3) { e[i] = p[i] + v[0]; e[i + 1] = p[i + 1] + v[1] + y0; e[i + 2] = p[i + 2] + v[2]; } m.cara(e, nx, ny, nz, col, luz); });
        Textos.Foto t = c.t.foto(R + "capa.png"), l = c.t.foto(R + "capa_luz.png"); if (t != null) for (int j = 0; j < t.al; j++) for (int i = 0; i < t.an; i++) { int k = j * t.an + i, s = t.px[k], b = l == null ? 0 : l.px[k]; if (s >>> 24 < 100 && b >>> 24 < 60) continue; boolean luz = b >>> 24 >= 60; m.grande = 1.5f; float x = (i - t.an / 2f + .5f) * 1.5f, z = -9 - j * .2f, y = 1 - j * 1.15f; int col = (luz ? b : s) & 0xffffff; m.punto(x, y, z, 0, 0, 0, col, luz ? 1 : 0); } m.grande = 1;
        Modelo cap = c.t.modelo(R + "capucha"); if (cap == null) return; cap.cuadros((g, p, nx, ny, nz, col, luz) -> { float y = (p[1] + p[7]) / 2, z = (p[2] + p[8]) / 2; if (z > 3.6f && nz > .5f || y < -3.4f && z > 0) return; for (int i = 0; i < 12; i += 3) { e[i] = p[i] * 2.12f; e[i + 1] = p[i + 1] * 2.12f + y0 - 1; e[i + 2] = p[i + 2] * 2.12f - 4.6f; } m.cara(e, nx, ny, nz, col, luz); m.cara(new float[] {e[9], e[10], e[11], e[6], e[7], e[8], e[3], e[4], e[5], e[0], e[1], e[2]}, -nx, -ny, -nz, Granos.luz(col, .5f), false); }); // por dentro también se ve
    }
    /** Los cinco pasos, con el suyo marcado. */
    @Override void encima(Hoja h, Cuaderno.Marco m) { int va = Datos.numero(c.d.partes("rostro"), 2, 0); float a = .84f * h.u, x = m.x + (m.w - 5 * a - .8f * h.u) / 2, y = m.y + m.h - a - .1f * h.u, l = .5f * h.u; for (int i = 1; i <= 5; i++) { boolean este = i == va; h.cuadro(x, y, a, a, este ? h.e.hilo : i < va ? Granos.mezcla(h.e.boton, h.e.hilo, .4f) : h.e.boton, !este); h.centro(i + "", x + a / 2, y + a / 2 + l * .32f, l, este ? 0xff14100c : h.e.letraBoton); x += a + .2f * h.u; } }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] p = c.d.partes("rostro"); if (p.length > 3) { h.dato("Paso", p[2] + " de 5"); h.dato("Manto", p[3] + " %"); h.barra(Datos.numero(p, 3, 0) / 100f, h.e.hiloVivo); } Set<String> tiene = new HashSet<>(); for (String[] q : c.d.lista("rostros")) tiene.add(q[0]); h.subtitulo("Rostros");
        for (String[] q : c.t.de(F)) { boolean esta = q[0].equals(cual()), suyo = q[0].equals(mia()); h.fila(Datos.en(q, 1), suyo ? "Puesto" : tiene.contains(q[0]) ? "Tuyo" : "", esta, TINTA.getOrDefault(q[0], 0x8a8a8a), () -> mira = q[0]); if (!esta) continue; h.dato("Magia", Datos.en(q, 2)); h.suave(Datos.en(q, 3)); h.baja(.1f); }
    }
    private static final Map<String, Integer> TINTA = Map.of("madre", 0xa074f7, "virtud", 0xffd860, "temple", 0xff5a3a, "sombras", 0x6cc8ff, "oficio", 0xff9a38);
}
