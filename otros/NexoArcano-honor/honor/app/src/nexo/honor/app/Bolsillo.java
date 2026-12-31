package nexo.honor.app;

/** Las dos hojas que usan lo propio del teléfono: el Altar de Bolsillo, con su etiqueta, y la página privada, con la huella. */
final class Bolsillo {
    /** Lo que la pantalla sabe hacer con la etiqueta y la huella. */
    interface Llaves { /** 0 no tiene, 1 está apagado, 2 listo. */ int etiqueta(); void prepara(java.util.function.Consumer<String> dice); void suelta(); void ajustesNfc(); boolean hayHuella(); void huella(Runnable si, java.util.function.Consumer<String> no); void secreta(boolean si); }
    private Bolsillo() { }
    static void arma(Lienzo l, Llaves k) { l.hojas.put("altar", new Altar(l, k)); l.hojas.put("privada", new Privada(l, k)); }

    /** Una etiqueta pegada donde él quiera abre el menú. El botón hace lo mismo. */
    static final class Altar extends Pantalla {
        private final Llaves k; private boolean espera; private String dice = ""; private float late; Altar(Lienzo l, Llaves k) { super(l); this.k = k; }
        @Override void entra(Object x) { espera = false; dice = ""; } @Override void sale() { if (espera) k.suelta(); espera = false; }
        @Override void dibuja(Pincel p, float dt) { int e = k.etiqueta(); p.fondo(true); l.costura(); p.titulo("Altar de Bolsillo"); late = espera ? late + dt : 0; for (int i = 0; espera && i < 3; i++) { float f = (late * .6f + i / 3f) % 1; p.brillo(C, 900, 160 + 300 * f, 130 + 240 * f, Pincel.VIVO, .35f * (1 - f)); } float r = .01f * (float) Math.sin(p.hora * 2); p.figura(p.capas.de(p.noche ? "abuelo-noche" : "abuelo"), C, 1130, .9f * (1 - r), .9f * (1 + r), 0, 0, true); p.zona(430, 600, 540, 560, null, this::menu);
            p.panel(198, 1350, 984, 390); p.centroCabe(C, 1386, espera ? "Acerca la etiqueta" : "Etiqueta NFC", 2, 900, p.acento()); p.frase(C, 1510, !dice.isEmpty() ? dice : e == 0 ? "Este teléfono no lee etiquetas." : e == 1 ? "El NFC está apagado." : espera ? "Ponla detrás del teléfono, arriba." : "Al tocarla se abre el menú.", 930, p.tinta()); p.frase(C, 1610, espera ? "Se borra lo que tenga escrito." : "El botón hace lo mismo.", 930, p.tinta()); l.cintas(-1);
            p.boton(30, 1992, 600, 312, "Abrir menú", true, this::menu); p.boton(636, 1992, 600, 312, espera ? "Cancelar" : e == 1 ? "Encender" : "Preparar", false, () -> { l.casa.vibra(Lienzo.PUNTADA); if (espera) { k.suelta(); espera = false; return; } if (e == 0) { l.casa.vibra(Lienzo.NO); return; } if (e == 1) { k.ajustesNfc(); return; } espera = true; dice = ""; k.prepara(t -> { if (!espera) return; dice = t; espera = false; l.casa.vibra(t.startsWith("Lista") ? Lienzo.SI : Lienzo.NO); l.toco(); }); }); l.objetos(); }
        private void menu() { l.casa.vibra(Lienzo.SI); l.va("accesos", null); } @Override boolean atras() { l.va("accesos", null); return true; } @Override boolean viva() { return espera; }
    }

    /** Un dibujo solo suyo. Se abre con la huella y se cierra al salir. */
    static final class Privada extends Pantalla {
        private final Llaves k; private boolean abierta, traza; private String dice = ""; private final StringBuilder t = new StringBuilder(); private int puntos; private float ux, uy; private static final int Y0 = 600, AL = 1128; Privada(Lienzo l, Llaves k) { super(l); this.k = k; }
        @Override void entra(Object x) { abierta = false; dice = ""; pide(); } @Override void sale() { if (abierta) guarda(); abierta = false; t.setLength(0); k.secreta(false); } private void guarda() { l.casa.anota("privada", t.toString()); }
        private void pide() { if (!k.hayHuella()) { dice = "Registra tu huella en Ajustes."; return; } k.huella(() -> { abierta = true; k.secreta(true); t.setLength(0); t.append(l.casa.lee("privada", "")); puntos = t.length() == 0 ? 0 : t.toString().split(";").length; l.casa.vibra(Lienzo.SI); l.toco(); }, m -> { dice = m; l.toco(); }); }
        @Override void dibuja(Pincel p, float dt) { p.fondo(true); l.costura(); p.titulo("Página privada"); p.panel(198, Y0, 984, AL); if (!abierta) { p.centroCabe(C, 1040, "Cerrada", 3, 900, p.acento()); p.frase(C, 1240, dice.isEmpty() ? "Se abre con tu huella." : dice, 930, p.tinta()); } else { trazos(p, t, 198, Y0, p.tinta()); if (t.length() == 0) p.centroCabe(C, 1120, "Dibuja aquí", 2, 900, p.suave()); }
            l.cintas(-1); p.boton(30, 1992, 600, 312, abierta ? "Borrar" : "Volver", false, () -> { l.casa.vibra(Lienzo.PUNTADA); if (abierta) { t.setLength(0); puntos = 0; guarda(); } else l.va("accesos", null); }); p.boton(636, 1992, 600, 312, abierta ? "Cerrar" : "Abrir", true, () -> { l.casa.vibra(Lienzo.PUNTADA); if (abierta) l.va("accesos", null); else pide(); }); l.objetos(); }
        private void punto(float x, float y) { if (puntos > 3000) return; if (t.length() > 0) t.append(';'); t.append(Math.round(x - 198)).append(',').append(Math.round(y - Y0)); puntos++; ux = x; uy = y; } private boolean dentro(float x, float y) { return x > 212 && x < 1168 && y > Y0 + 14 && y < Y0 + AL - 14; }
        @Override boolean baja(float x, float y) { traza = abierta && dentro(x, y); if (traza) { if (t.length() > 0) t.append(";-"); punto(x, y); } return traza; } @Override void mueve(float x, float y) { if (traza && dentro(x, y) && Math.hypot(x - ux, y - uy) > 9) punto(x, y); } @Override void sube(float x, float y, boolean q) { if (traza) guarda(); traza = false; } @Override boolean atras() { l.va("accesos", null); return true; } @Override boolean viva() { return traza; }
    }
    /** Una lista de puntos «x,y» separados por «;», con «-» entre una línea y otra. */
    static void trazos(Pincel p, CharSequence t, float ox, float oy, int rgb) { int g = p.bloques() ? 6 : 5; float ax = 0, ay = 0; boolean hay = false; int n = t.length(), i = 0; while (i < n) { int x = 0, y = 0; if (t.charAt(i) == '-') { hay = false; i += 2; continue; } while (i < n && t.charAt(i) != ',') x = x * 10 + t.charAt(i++) - '0'; i++; while (i < n && t.charAt(i) != ';') y = y * 10 + t.charAt(i++) - '0'; i++; float bx = ox + x, by = oy + y; if (!hay) { ax = bx; ay = by; hay = true; } int k = (int) Math.max(1, Math.hypot(bx - ax, by - ay) / (2 * g)); for (int j = 0; j <= k; j++) { float u = ax + (bx - ax) * j / k, v = ay + (by - ay) * j / k; p.caja(u - u % g - g, v - v % g - g, 3 * g, 3 * g, rgb); } ax = bx; ay = by; } }
}
