package nexo.nuevo;

import java.util.*;

/** El trato de la clase y qué hace cada mineral. En el yunque, el lingote elegido. */
final class PaginaHerreria extends Pagina {
    private static final String F = "minerales.txt", G = "tratos.txt"; private String elegido = ""; PaginaHerreria(Cuaderno c) { super(c, "Herrería"); } boolean hay() { return c.t.hay(F) && c.t.hay(G); } String huella() { return elegido; } float alza() { return .42f; } float lado() { return 1; }
    void entra() { String p = Datos.en(c.d.partes("trato"), 0); if (!p.isEmpty()) elegido = p; else if (elegido.isEmpty()) elegido = c.t.de(F).get(0)[0]; }
    /** El color de cada mineral: los del juego de siempre llevan el suyo; los demás, el que recuerda su nombre. */
    static int color(String id) { String q = " hierro d8d8d8 cobre d9805a oro ffd23c netherita 4a4348 diamante 5ce0d8 cuarzo f0e8e0 amatista a074e0 hueso e8e4cc madera 9a7446 cuero 8a5230 cinisita ff6a20 vigilita 6cb4e8 umbrio 3a2c58 ambar_de_raiz f0a030 fulgurio f8f060 resonita 48b8b0 gravita 5a4c8c azogue b8c4d0 verdacero 5a9c5c nubarita dce8f4 vacuita 201c30 rencorio 9c2434 espejuela c8e8f0 escarchina 9cd0f4 salobrina 4c98a8 ceralita e8c478 moholita 6a8c40 turbalita 5c4632 lunaria c4ccec campanil c89c48 solera b07850 goterita 4c88d8 sordina 6c6874 glosita d4a0d8 votivita f4c860 grana c03048 hilvana d8c8a8 tizna 3c3434 retorna 58c0a0 apretina a89078 carmina d84868 deslada 8cb0b8 lavaria e85018 codicia e8b820 ladrilla a85840 corolina e890a0 perlada ece4e8 crepuscina b06898 espinela d05878 ventolina a8dcc8 "; int i = q.indexOf(" " + id + " "); return i < 0 ? Figuras.color(id) : Integer.parseInt(q.substring(i + id.length() + 2, i + id.length() + 8), 16); }
    void molde(Granos.Molde m) {
        for (float[] q : new float[][] {{-7, -9, -5, 7, -6, 5}, {-5, -6, -3, 5, -4, 3}, {-3, -4, -2, 3, 0, 2}, {-9, 0, -4, 8, 5, 4}, {8, 2, -3, 11, 5, 3}, {11, 3, -2, 13, 5, 2}}) m.caja(q[0], q[1], q[2], q[3], q[4], q[5], 1, 0x5a5862, 0, .12f); int col = color(elegido); boolean viva = elegido.equals("cinisita") || elegido.equals("fulgurio") || elegido.equals("lavaria"); for (int k = 0; k < 2; k++) m.caja(-4 + k, 5 + k * 2, -2 + k * .5f, 4 - k, 7 + k * 2, 2 - k * .5f, k == 0 ? 1 : .75f, col, viva ? 1 : 0, .10f);
    }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] q = c.mio(G); if (q != null) { h.subtitulo(Datos.en(q, 2)); h.texto(Datos.en(q, 3)); } else if ((q = c.mio("autor/oficios.txt")) != null) { h.subtitulo(Datos.en(q, 2)); h.texto(Datos.en(q, 3)); }
        String[] lleva = c.d.partes("trato"); if (lleva.length > 0) { h.linea(); h.dato("En la mano", c.t.dice(F, lleva[0], 1)); h.suave(c.t.dice(F, lleva[0], 2)); for (String[] z : c.t.de(G)) if (Datos.en(z, 1).equals(Datos.en(lleva, 1))) h.dato("Trato", Datos.en(z, 2)); }
        h.subtitulo("Minerales"); for (String[] z : c.t.de(F)) { boolean esta = z[0].equals(elegido); h.fila(Datos.en(z, 1), "", esta, color(z[0]), () -> elegido = z[0]); if (esta) { h.texto(Datos.en(z, 2)); h.baja(.15f); } }
    }
}
