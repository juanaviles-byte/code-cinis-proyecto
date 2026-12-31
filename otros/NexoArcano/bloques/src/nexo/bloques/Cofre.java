package nexo.bloques;

import java.util.*;
import nexo.motor.Mate;

/** Accesos: un cofre con los atajos del juego. Los objetos se toman con el dedo y se ordenan como en un inventario. Todavía no abren nada: son de ejemplo. */
final class Cofre extends Gesto {
    private static final String[][] COSAS = {{"o_mochila", "Mochila", "Lo que llevas puesto."}, {"o_mapa", "Mapa", "Dónde estás y dónde has estado."}, {"o_recetas", "Recetas", "Cómo se hace cada cosa."}, {"o_diario", "Encargos", "Lo que prometiste hacer."}, {"o_mesa", "Mesa de trabajo", "Para armar sin buscar una mesa."}};
    private final int[] lugar = new int[27]; private int elegido = -1, toma = -1, lado = 24, gx, gy; private float dx, dy, x0, y0; private boolean corre; private Cosa suelta;
    Cofre(Interfaz u) { super(u); Arrays.fill(lugar, -1); for (int i = 0; i < COSAS.length; i++) lugar[i] = i; } String titulo() { return "Accesos"; } void entrar() {} void fondo(Lienzo l, int x, int y) {} void actualizar(float dt) {}
    private int en(float x, float y) { int a = (int) Math.floor((x + this.x - gx) / lado), b = (int) Math.floor((y + this.y - gy) / lado); return a < 0 || b < 0 || a > 8 || b > 2 ? -1 : b * 9 + a; }
    boolean abajo(float x, float y) { int c = en(x, y); if (c < 0) return false; if (lugar[c] < 0) { elegido = -1; u.cambio(); return false; } toma = c; corre = false; x0 = dx = x; y0 = dy = y; elegido = lugar[c]; String d = COSAS[elegido][0]; suelta = new Cosa(Forma.relieve(u.clase.pintor.cuadro(d, 0), u.clase.pintor.de(d)), Cosa.INTERFAZ); u.cambio(); return true; }
    void mueve(float x, float y) { dx = x; dy = y; if (!corre && Math.hypot(x - x0, y - y0) > 4) { corre = true; u.cambio(); } }
    void arriba() { if (toma >= 0 && corre) { int c = en(dx, dy); if (c >= 0) { int o = lugar[c]; lugar[c] = lugar[toma]; lugar[toma] = o; } } toma = -1; corre = false; suelta = null; u.cambio(); }
    void cosas(List<Cosa> l) { if (suelta == null || !corre) return; suelta.matriz = Mate.cadena(u.lugarPlano(x + dx, y + dy - 6, 60), Mate.girar(1, 14 * Mate.vaiven(u.hora * 3)), Mate.escalar(1.25f, 1.25f, 1.25f), Mate.mover(-8, -8, -8)); l.add(suelta); }
    void panel(Lienzo l, int x, int y, int an, int al) {
        lado = u.parado ? 23 : 24; gx = x + (an - 9 * lado) / 2; gy = y + 2; for (int i = 0; i < 27; i++) { int a = gx + i % 9 * lado, b = gy + i / 9 * lado; l.casilla(a, b, lado, lado, u.clase.panel); if (lugar[i] >= 0 && !(i == toma && corre)) { l.sprite(a + (lado - 16) / 2, b + (lado - 16) / 2, COSAS[lugar[i]][0], 0); if (lugar[i] == elegido) l.borde(a, b, lado, lado, -1, -1); } }
        int j = gy + 3 * lado + 5; if (elegido >= 0) { int w = Math.max(l.letra.ancho(COSAS[elegido][1], false), l.letra.ancho(COSAS[elegido][2], false)) + 14; l.etiqueta(x + (an - w) / 2, j, w, 32); l.texto(x + (an - w) / 2 + 7, j + 7, COSAS[elegido][1], 0xffffffff); l.texto(x + (an - w) / 2 + 7, j + 18, COSAS[elegido][2], 0xffb8b8ff); j += 38; } u.parrafo(l, x + 1, j, an - 4, elegido < 0 ? "Aquí estarán los accesos del juego, en una versión próxima. Estos son de ejemplo: tócalos u ordénalos." : "De ejemplo: todavía no abre nada.", Interfaz.TINTA);
    }
}
