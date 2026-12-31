package nexo.bloques;

import java.io.IOException;
import java.util.Random;
import nexo.materia.*;

/** Misiones: un mapa a medio llenar donde alguien dejó sus huellas. Una lumbre va adelante y muestra hacia dónde caminar. */
final class Mapa extends Gesto {
    private static final int AN = 208, AL = 140; private final byte lumbre, pavesa; private int huellas; private float u01, pasos; private final Random r = new Random(4); private Lienzo papel;
    Mapa(Interfaz u) throws IOException { super(u); Materiales t = new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/lugares.txt")); ventana(AN, AL, t); conHoja(); lumbre = t.de("lumbre"); pavesa = t.de("pavesa"); }
    private static float px(float t) { return 24 + 156 * t; } private static float py(float t) { return 72 + 38 * (float) Math.cos(t * 5.2f) * (1 - .2f * t); }
    String titulo() { return "Huellas"; } void entrar() {} void boton(int i) { u01 = 0; huellas = 0; hojaNueva = true; }
    /** Tocar el mapa levanta polvo de lumbre donde está el dedo. */ boolean abajo(float x, float y) { for (int k = 0; k < 24; k++) materia.echar((int) x - 5 + r.nextInt(10), (int) y - 5 + r.nextInt(10), pavesa); return true; }
    void actualizar(float dt) { u01 = Math.min(1, u01 + dt / 7); int h = (int) (u01 * 26); if (h != huellas) { huellas = h; hojaNueva = true; } pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; float t = Math.min(1, u01 + .03f); int a = Math.round(px(t)), b = Math.round(py(t)); for (int k = 0; k < 3; k++) materia.echar(a - 2 + r.nextInt(5), b - 1 + r.nextInt(3), lumbre); if (u01 < 1 && r.nextInt(5) == 0) materia.echar(a - 1, b + 2, pavesa); materia.paso(); } }
    void fondo(Lienzo l, int x, int y) {}
    private static float ru(float x, float y, int s) { int a = (int) Math.floor(x), b = (int) Math.floor(y); float fx = x - a, fy = y - b; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); float p = Pintor.az(a, b, s) * (1 - fx) + Pintor.az(a + 1, b, s) * fx, q = Pintor.az(a, b + 1, s) * (1 - fx) + Pintor.az(a + 1, b + 1, s) * fx; return p + (q - p) * fy; }
    /** El terreno con los tonos de un mapa del juego: cada punto es más claro u oscuro según suba o baje. */
    private void levantar() {
        papel = new Lienzo(AN, AL, u.letra, u.clase.pintor); papel.teja(0, 0, AN, AL, "c_papel", 1, 0); int m = 7, L = 2; float[] antes = new float[AN], sx = new float[53], sy = new float[53]; for (int i = 0; i <= 52; i++) { sx[i] = px(i / 52f); sy[i] = py(i / 52f); }
        for (int y = m; y < AL - m; y += L) for (int x = m; x < AN - m; x += L) {
            float h = ru(x / 34f, y / 34f, 8) * .65f + ru(x / 13f, y / 13f, 9) * .35f, s = 99 * 99; for (int i = 0; i <= 52; i++) { float dx = sx[i] - x, dy = sy[i] - y; s = Math.min(s, dx * dx + dy * dy); } s = (float) Math.sqrt(s); float fin = (float) Math.hypot(px(1) - x, py(1) - y); h = Math.max(h, .46f * Math.max(0, 1 - Math.max(0, s - 6) / 10));
            float orilla = Math.min(Math.min(x - m, AN - m - x), Math.min(y - m, AL - m - y)); if (s > 30 + 34 * ru(x / 18f, y / 18f, 10) || orilla < 5 * Pintor.az(x / 4, y / 4, 11)) { antes[x] = h; continue; } // lo que nadie ha visto queda en blanco
            int c = h < .36f ? 0xff3f6fc4 : h < .41f ? 0xffd8c888 : s < 3 || fin < 9 ? 0xffb89a68 : h > .72f ? 0xff8a8a8a : ru(x / 9f, y / 9f, 12) > .56f ? 0xff3e7a2c : 0xff72a844; float d = h - antes[x]; antes[x] = h; papel.caja(x, y, L, L, Lienzo.tono(c, h < .36f ? .8f + h * .6f : d > .012f ? 1.12f : d < -.012f ? .78f : .95f)); }
        int fx = Math.round(px(1)), fy = Math.round(py(1)); for (int k = 0; k < 9; k++) { double g = k * .7; int a = fx + (int) Math.round(12 * Math.cos(g)), b = fy + (int) Math.round(10 * Math.sin(g)); if (a < AN - 9) { papel.caja(a - 1, b - 2, 3, 4, 0xff3a2a1e); papel.punto(a, b - 3, 0xff3a2a1e); } } for (int k = -3; k <= 3; k++) { papel.caja(fx + k, fy + k, 2, 1, 0xffb01810); papel.caja(fx + k, fy - k, 2, 1, 0xffb01810); }
        papel.borde(0, 0, AN, AL, 0xfff8f0d4, 0xff9a865c);
    }
    @Override void dibujar() { if (papel == null) levantar(); System.arraycopy(papel.px, 0, hoja.px, 0, papel.px.length); for (int k = 0; k < huellas; k++) { float t = k / 26f, dx = px(t + .01f) - px(t), dy = py(t + .01f) - py(t), n = (float) Math.hypot(dx, dy); dx /= n; dy /= n; int s = k % 2 == 0 ? 2 : -2, a = Math.round(px(t) - dy * s), b = Math.round(py(t) + dx * s); for (int j = 0; j < 5; j++) if (j != 2) hoja.caja(Math.round(a + dx * j) - (Math.abs(dy) > Math.abs(dx) ? 1 : 0), Math.round(b + dy * j) - (Math.abs(dy) > Math.abs(dx) ? 0 : 1), Math.abs(dy) > Math.abs(dx) ? 3 : 1, Math.abs(dy) > Math.abs(dx) ? 1 : 3, 0xff2e1c10); } }
    void panel(Lienzo l, int x, int y, int an, int al) { int j = u.parrafo(l, x + 1, y + 1, an - 4, "Alguien pasó por aquí antes que tú.", Interfaz.TINTA); j = u.parrafo(l, x + 1, j + 6, an - 4, "Sigue la luz: camina hacia donde debes ir.", Interfaz.TINTA); u.botonDe(l, x, y + al - 21, an, "Ver la luz otra vez", 0); }
}
