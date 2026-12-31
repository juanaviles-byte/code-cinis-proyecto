package nexo.bloques;

/** Deja usar en la edición del teléfono las mismas piezas y la misma letra de la vista Bloques. */
public final class Puente {
    public static Letra letra; private static final Pintor P = new Pintor();
    public static void abre(String texto) { letra = new Letra(texto); }
    public static boolean tiene(char c) { try { letra.de(c); return true; } catch (IllegalArgumentException e) { return false; } }
    public static int ancho(String t) { return letra.ancho(t, false); }
    public static int[] panel(int an, int al, int base) { Lienzo l = new Lienzo(an, al, letra, P); l.panel(0, 0, an, al, base | 0xff000000); return l.px; }
    public static int[] casilla(int an, int al, int base) { Lienzo l = new Lienzo(an, al, letra, P); l.casilla(0, 0, an, al, base | 0xff000000); return l.px; }
    public static int[] placa(int an, int al, int base, boolean elegida) { Lienzo l = new Lienzo(an, al, letra, P); l.placa(0, 0, an, al, base | 0xff000000, false); if (elegida) l.borde(0, 0, an, al, 0xffffffff, 0xffffffff); return l.px; }
    public static int[] etiqueta(int an, int al) { Lienzo l = new Lienzo(an, al, letra, P); l.etiqueta(0, 0, an, al); return l.px; }
    public static int[] texto(String t, int color, boolean sombra) { int an = ancho(t) + 2; Lienzo l = new Lienzo(an, 14, letra, P); l.texto(0, 2, t, color, sombra, false); return l.px; }
}
