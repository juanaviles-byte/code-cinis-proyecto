package nexo.nuevo;

/** La carta de hoy, derecha o al revés, con su ventaja y su costo. */
final class PaginaArcano extends Pagina {
    private static final String A = "arcanos.txt"; private boolean todos; private String mirado = ""; PaginaArcano(Cuaderno c) { super(c, "Arcano del día"); } boolean hay() { return c.t.hay(A); } float lado() { return .5f; } void entra() { mirado = ""; }
    private String[] hoy() { return c.d.hay("arcano") ? c.t.uno(A, Datos.en(c.d.partes("arcano"), 0)) : null; } private String[] vista() { return mirado.isEmpty() ? hoy() : c.t.uno(A, mirado); } private boolean reves() { return mirado.isEmpty() && Datos.en(c.d.partes("arcano"), 1).equals("reves"); } String huella() { return mirado + c.d.de("arcano"); }
    void molde(Granos.Molde m) { String[] q = vista(); if (q == null) PaginaCartas.naipe(m, 0xc8a24a, 0x241f2c, 0x8a48e0, 22, true, false, false); else PaginaCartas.naipe(m, 0xc8a24a, 0x2a2140, 0xf0d890, q[0].hashCode() * 31 + 7, false, reves(), true); }
    void escribe(Hoja h) {
        h.titulo(nombre); String[] q = hoy(); if (q == null) h.boton("Sacar el arcano", () -> c.pide("arcano", new byte[0])); else { h.fila(Datos.en(q, 2), reves() ? "Al revés" : "Derecho", mirado.isEmpty(), 0xc8a24a, () -> mirado = ""); una(h, q); }
        h.baja(.2f); h.fila("Los arcanos", todos ? "−" : "+", false, 0, () -> todos = !todos); if (todos) for (String[] z : c.t.de(A)) { boolean esta = z[0].equals(mirado); h.fila(Datos.en(z, 2), z[0], esta, 0, () -> mirado = z[0].equals(mirado) ? "" : z[0]); if (esta) una(h, z); }
    }
    private static void una(Hoja h, String[] q) { h.parrafo("Ventaja", .46f, h.e.suave); h.texto(Datos.en(q, 3)); h.parrafo("Costo", .46f, h.e.suave); h.texto(Datos.en(q, 4)); h.baja(.15f); }
}
