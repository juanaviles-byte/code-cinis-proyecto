package nexo.nuevo;

/** La clase puesta cuando la app no trae su libro: su título, sus colores, sus botones y sus conjuros. Solo para la edición del autor. */
final class PaginaFicha extends Pagina {
    PaginaFicha(Cuaderno c) { super(c, "Ficha"); } boolean hay() { return c.clase.startsWith("prestada") && c.d.hay("ficha"); } String huella() { return c.d.de("ficha"); } float lado() { return 1; } float alza() { return .16f; } float giro() { return -.28f; }
    private int[] tonos() { int[] t = Tonos.de(c.d.de("ficha")); return t == null ? Figuras.CUERO : t; }
    void molde(Granos.Molde m) { Figuras.libro(m, tonos(), true); }
    void escribe(Hoja h) {
        h.titulo(Datos.en(c.d.partes("ficha"), 0)); float a = Math.min(1.1f * h.u, h.w / 6); int[] t = tonos(); for (int i = 0; i < 5; i++) h.cuadro(h.x + i * (a + .14f * h.u), h.y + .06f * h.u, a, a * .7f, t[i] | 0xff000000, false); h.y += a * .7f + .2f * h.u;
        grupo(h, "Botones", "ficha-botones", true); grupo(h, "Conjuros", "ficha-conjuros", false);
    }
    private void grupo(Hoja h, String titulo, String dato, boolean botones) { if (!c.d.hay(dato)) return; h.subtitulo(titulo); for (String q : c.d.de(dato).split(";")) { int i = q.indexOf('~'); String n = i < 0 ? q : q.substring(0, i), que = i < 0 ? "" : q.substring(i + 1); if (n.trim().isEmpty()) continue; h.baja(.06f); h.texto(botones ? PaginaMetal.boton(n.trim()) : n.trim()); h.suave(que.trim()); } }
}
