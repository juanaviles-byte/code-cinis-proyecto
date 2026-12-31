package nexo.nuevo;

import java.util.*;

/** Las ocho notas, lo que cobra cada una y lo que la clase le hace a un brebaje. En el caldero, la nota elegida. */
final class PaginaAlquimia extends Pagina {
    private static final String F = "notas.txt", G = "brebajes.txt"; private String elegida = ""; PaginaAlquimia(Cuaderno c) { super(c, "Alquimia"); } boolean hay() { return c.t.hay(F) && c.t.hay(G); } String huella() { return elegida + Datos.en(c.d.partes("brebaje"), 0) + Datos.en(c.d.partes("brebaje"), 1); } float alza() { return .8f; } float lado() { return 1; }
    void entra() { String p = Datos.en(c.d.partes("brebaje"), 0); if (!p.isEmpty()) elegida = p; else if (elegida.isEmpty()) elegida = c.t.de(F).get(0)[0]; }
    static int color(String id) { switch (id) { case "ardor": return 0xff7a1c; case "frio": return 0x7cc8f4; case "vida": return 0xe84860; case "ponzona": return 0x7cc83c; case "peso": return 0x8a7460; case "aire": return 0xdcecf4; case "luz": return 0xffe070; case "sombra": return 0x4a3470; default: return Figuras.color(id); } }
    void molde(Granos.Molde m) {
        String otra = Datos.en(c.d.partes("brebaje"), 0).equals(elegida) ? Datos.en(c.d.partes("brebaje"), 1) : ""; int a = color(elegida), b = otra.isEmpty() ? a : color(otra); boolean brilla = elegida.equals("ardor") || elegida.equals("luz");
        for (int y = 0; y < 12; y++) for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) { float r = (float) Math.hypot(x, z), g = y == 0 ? 5.4f : y == 1 || y == 9 ? 6.6f : y == 11 ? 7.5f : 7.2f; if (r > g) continue; boolean pared = r > g - 1.3f || y < 2; if (y == 10 && !pared) m.punto(x, y - 5, z, 0, 0, 0, Granos.tono((x + z & 3) < 2 ? a : b, x, z, .14f), brilla ? 1 : 0); else if (pared && (y < 11 || r > g - 1.3f)) m.punto(x, y - 5, z, 0, 0, 0, Granos.tono(0x4a4650, x + 9 * y, z, .13f), 0); }
        for (int k = 0; k < 4; k++) { int x = k % 2 == 0 ? -4 : 4, z = k < 2 ? -4 : 4; for (int y = 1; y < 3; y++) m.punto(x, -5 - y, z, 0, 0, 0, Granos.tono(0x3a3640, x, y, .1f), 0); } for (int i = 0; i < 9; i++) m.punto((i * 7 % 9 - 4) * 1f, -7 + (i % 3 == 0 ? 1 : 0), (i * 5 % 7 - 3) * 1f, 0, 0, 0, i % 2 == 0 ? 0xff7a1c : 0xffc040, 1); for (int k = 0; k < 5; k++) m.punto((k * 5 % 9 - 4) * .8f, 5 + k * 1.3f, (k * 7 % 9 - 4) * .8f, 0, 0, 0, Granos.tono(k % 2 == 0 ? a : b, k, 3, .1f), brilla ? 1 : 0);
    }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] q = c.mio(G), o = q == null ? c.mio("autor/oficios.txt") : null; String suyo = q != null ? Datos.en(q, 1) : o != null ? Datos.en(o, 4) : ""; if (!suyo.isEmpty()) h.texto(suyo);
        String[] b = c.d.partes("brebaje"); if (b.length > 0) { h.linea(); String n = mayor(c.t.dice(F, b[0], 1)), d = mayor(c.t.dice(F, Datos.en(b, 1), 1)); h.dato("Bebiste", d.isEmpty() || d.equals(n) ? n : n + " y " + d); if (Datos.numero(b, 2, 0) > 0) h.dato("Quedan", Datos.en(b, 2) + " s"); }
        h.subtitulo("Notas"); for (String[] z : c.t.de(F)) { boolean esta = z[0].equals(elegida); h.fila(mayor(Datos.en(z, 1)), "", esta, color(z[0]), () -> elegida = z[0]); if (esta) { h.texto(Datos.en(z, 2)); h.suave("Pero " + Datos.en(z, 3)); h.baja(.15f); } }
    }
    static String mayor(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}
