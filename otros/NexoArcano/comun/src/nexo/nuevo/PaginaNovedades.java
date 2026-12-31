package nexo.nuevo;

import java.util.*;

/** «Qué hay de nuevo»: las mismas líneas que muestra el juego. Las que aún no leyó llevan luz. */
final class PaginaNovedades extends Pagina {
    private static final String F = "novedades.txt"; PaginaNovedades(Cuaderno c) { super(c, "Qué hay de nuevo"); } boolean hay() { return c.t.hay(F); } String huella() { return c.d.de("novedades"); } float lado() { return 1; } float alza() { return .45f; }
    /** Un libro abierto con su brasa encima: crece con lo que falta leer. */ void molde(Granos.Molde m) { for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 10; i++) for (int j = -7; j <= 7; j++) { int y = Math.round(1.6f * (float) Math.sin(i / 9f * 2.6f)) - 6; float a = k * (i + .5f); boolean letra = i > 1 && i < 8 && Math.abs(j) < 6 && j % 2 == 0 && (Granos.tono(0x808080, i * k, j, .9f) & 255) > 90; for (int q = 0; q < 2; q++) m.punto(a, y - q, j, 0, 0, 0, Granos.tono(q == 1 ? 0xcdbf9f : letra ? 0x6a4a34 : 0xeadfc4, i * k, j + q, .08f), 0); m.punto(a, y - 2, j, 0, 0, 0, Granos.tono(0x7a3b20, i * k, j, .14f), 0); }
        int leidas = Datos.numero(c.d.de("novedades"), 0), n = Math.max(0, c.t.de(F).size() - leidas), r = n > 3 ? 3 : 2; for (int x = -r; x < r; x++) for (int y = -r; y < r; y++) for (int z = -r; z < r; z++) { int canto = (x == -r || x == r - 1 ? 1 : 0) + (y == -r || y == r - 1 ? 1 : 0) + (z == -r || z == r - 1 ? 1 : 0); if (canto == 0) continue; m.punto(x + .5f, y + 3.5f, z + .5f, 0, 0, 0, Granos.tono((canto > 1 ? c.e.hilo : c.e.hiloVivo) & 0xffffff, x + 7 * y, z, .12f), 1); } }
    void escribe(Hoja h) { h.titulo(nombre); int leidas = c.d.hay("novedades") ? Datos.numero(c.d.de("novedades"), 0) : 999, i = 0; for (String[] q : c.t.de(F)) { if (i++ > 0) h.linea(); h.parrafo(Datos.en(q, 1), .54f, i > leidas ? h.e.acento : h.e.tinta); h.suave(Datos.en(q, 2)); }
        /* la que solo toca a la clase puesta */ String[] mia = c.mio("autor/novedades.txt"); if (mia != null) { h.linea(); h.parrafo(Datos.en(mia, 1), .54f, h.e.tinta); h.suave(Datos.en(mia, 2)); } }
}
