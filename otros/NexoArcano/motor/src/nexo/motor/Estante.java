package nexo.motor;

import java.util.*;

/**
 * El estante donde se elige libro: las tapas en chico, de pie en sus casillas. Se pasa con el dedo y se toca la que se quiere.
 * Cómo se pasa y se elige está en «Repisa», que también usa Bloques. Aquí está el dibujo, menos el pincel: así la tablet y la vista previa del PC dibujan lo mismo.
 */
public final class Estante extends Repisa {
    /** Con qué se dibuja. Los colores llevan su transparencia; las medidas son puntos de la pantalla. */
    public interface Lienzo { void caja(float x, float y, float w, float h, int color); /** La tapa en chico; «luz» va de 0 a 1. */ void tapa(String id, float x, float y, float w, float h, float luz); /** Un renglón centrado en «cx», con su línea de base en «y». */ void texto(String t, float cx, float y, float alto, int color); float ancho(String t, float alto); }
    /** Alto por ancho de las tapas dibujadas en `recursos/tapas`. */ public static final float FORMA = 1.46f; /** El fondo de una casilla, igual al de esos dibujos. */ public static final int HUECO = 0xff140e0a;
    private static final int MADERA = 0xff3a2618, OSCURA = 0xff24170e, CANTO = 0xff6a4428, FILO = 0xff8e6038, TINTA = 0xfff6e8cc, COBRE = 0xfff5a866, BRASA = 0xffff8a2c;
    private final List<String> ids, nombres; private final List<String[]> partido = new ArrayList<>(); private final Random r = new Random(7);
    private float u, tapaW, tapaH, letra; private Lienzo mide;
    /** Migas de brasa y polvo del estante: caen, se posan en la tabla y se apagan. x, y, vx, vy, vida, tono. */ private final float[][] miga = new float[90][6]; private int cual;

    public Estante(List<String> ids, List<String> nombres) { this.ids = ids; this.nombres = nombres; }
    /** Ancho y alto de la pantalla, y cuánto mide un centímetro en ella. */
    public void medir(float w, float h, float cm, Lienzo l) {
        mide = l; u = Math.max(2, Math.round(cm * .05f)); float cielo = Math.max(1.7f * cm, h * .1f), pie = .55f * cm, alto = h - cielo - pie; letra = Math.min(.62f * cm, w * .06f); int filas = Math.max(1, Math.round(alto / (6.4f * cm))); tapaH = alto / filas - 2.3f * letra - .85f * cm; tapaW = tapaH / FORMA;
        float tope = w * .36f; if (tapaW > tope) { tapaW = tope; tapaH = tapaW * FORMA; } casillas(ids.size(), w, h, cm, cielo, pie, filas, Math.max(tapaW + .9f * cm, 4.35f * cm), alto / filas); partido.clear(); for (String n : nombres) partido.add(partir(n, celdaW - .5f * cm, t -> mide.ancho(t, letra)));
    }
    public void abrir(String id) { abrir(ids.indexOf(id)); for (float[] m : miga) m[4] = 0; }
    private float base(int i) { return techo(i) + .45f * cm + tapaH; }
    @Override protected int otro(float x, float y) { float[] c = cerrar(); return x >= c[0] - .15f * cm && x <= c[0] + c[2] + .15f * cm && y >= c[1] - .15f * cm && y <= c[1] + c[3] + .15f * cm ? -2 : -1; }
    @Override protected void saca(int b) { for (int i = 0; i < 26; i++) suelta(cx(b) + (r.nextFloat() - .5f) * tapaW, base(b) - r.nextFloat() * tapaH, 1); }
    /** Dónde está el botón de cerrar: x, y, ancho, alto. */ public float[] cerrar() { float a = Math.max(2.4f * cm, mide.ancho("Cerrar", letra) + cm); return new float[] {w - a - .3f * cm, .28f * cm, a, 1.1f * cm}; }
    public float[] casilla() { return new float[] {celdaW, celdaH}; } public float[] tapa() { return new float[] {tapaW, tapaH}; } /** Lo más que se sale un nombre de su casilla; cero o menos si caben todos. */ public float sobra() { float m = -1e9f; for (String[] p : partido) for (String s : p) m = Math.max(m, mide.ancho(s, letra) - celdaW); return m; }

    // ---------- vivir ----------
    private void suelta(float x, float y, int tono) { float[] m = miga[cual = (cual + 1) % miga.length]; m[0] = x; m[1] = y; m[2] = (r.nextFloat() - .5f) * 3 * cm; m[3] = -(tono == 1 ? 3 : tono == 2 ? 1 : 0) * r.nextFloat() * cm; m[4] = 1; m[5] = tono; }
    /** Al pasar el estante, cae polvo de las tablas. */ @Override protected void polvo() { int[] v = ve(); if (v[1] < v[0]) return; int i = v[0] + r.nextInt(v[1] - v[0] + 1); suelta(cx(i) + (r.nextFloat() - .5f) * celdaW, cielo + (i % filas) * celdaH + .3f * cm, 0); }
    /** Un cuadro. Verdadero cuando el libro elegido ya salió de su casilla. */
    public boolean vive(float dt) {
        for (float[] m : miga) if (m[4] > 0) { m[3] += 14 * cm * dt; m[0] += m[2] * dt; m[1] += m[3] * dt; float piso = cielo + (float) Math.ceil(Math.max(0, m[1] - cielo - .45f * cm - tapaH) / celdaH) * celdaH + .45f * cm + tapaH; if (m[1] > piso - 2 * u && m[1] - m[3] * dt <= piso) { m[1] = piso - u; m[3] = 0; m[2] *= (float) Math.exp(-dt * 12); } m[4] -= dt * (m[5] > 0 ? .8f : .6f); }
        if (puesto >= 0 && r.nextInt(9) == 0) suelta(cx(puesto) + (r.nextFloat() - .5f) * tapaW * .9f, base(puesto) - .05f * cm, 2); return rueda(dt);
    }

    // ---------- dibujar ----------
    public void dibujar(Lienzo l) {
        l.caja(0, 0, w, h, OSCURA); int[] v = ve(); for (int f = 0; f < filas; f++) tabla(l, f);
        for (int i = v[0]; i <= v[1]; i++) if (i != elegido) casilla(l, i); for (float[] m : miga) if (m[4] > 0) { int q = m[5] > 0 ? m[4] > .6f ? 0xffffe0a0 : m[4] > .3f ? BRASA : 0xffa83c10 : 0xff9a7a58; l.caja(m[0] - u, m[1] - u, 2 * u, 2 * u, q); }
        l.caja(0, 0, w, cielo, MADERA); veta(l, 0, cielo, 5); l.caja(0, cielo - 2 * u, w, u, FILO); l.caja(0, cielo - u, w, u, 0xff120a05); float[] c = cerrar(); boolean parado = h > w; l.texto("Elige tu libro", parado ? .5f * cm + mide.ancho("Elige tu libro", letra * 1.35f) / 2 : w / 2, .28f * cm + .8f * cm, letra * 1.35f, TINTA);
        boolean hunde = bajo == -2; l.caja(c[0], c[1], c[2], c[3], 0xff1c110b); l.caja(c[0] + u, c[1] + u, c[2] - 2 * u, c[3] - 2 * u, 0xff6e3a22); l.caja(c[0] + u, c[1] + u, c[2] - 2 * u, u, hunde ? 0xff3a1a10 : 0xffd98a5c); l.caja(c[0] + u, c[1] + c[3] - 2 * u, c[2] - 2 * u, u, hunde ? 0xffd98a5c : 0xff3a1a10); l.texto("Cerrar", c[0] + c[2] / 2, c[1] + c[3] / 2 + letra * .32f, letra, 0xfffff4dc);
        // cuánto queda por ver
        l.caja(0, h - pie, w, pie, MADERA); l.caja(0, h - pie, w, u, FILO); float t = tope(); if (t > 0) { float largo = w * .4f, x = (w - largo) / 2, y = h - pie / 2, a = largo * w / (t + w), en = (largo - a) * Math.max(0, Math.min(1, corre / t)); l.caja(x, y - u, largo, 2 * u, 0xff120a05); l.caja(x + en, y - 2 * u, a, 4 * u, COBRE); }
        if (elegido >= 0) { float q = Math.min(1, sale), s = q * q * (3 - 2 * q); l.caja(0, 0, w, h, (int) (222 * s) << 24 | 0x140e0a); float k = 1 + 1.1f * s, x = cx(elegido) + (w / 2 - cx(elegido)) * s, y = base(elegido) - tapaH / 2 + (h / 2 - base(elegido) + tapaH / 2) * s; l.tapa(ids.get(elegido), x - tapaW * k / 2, y - tapaH * k / 2, tapaW * k, tapaH * k, 1); for (float[] m : miga) if (m[4] > .3f && m[5] == 1) l.caja(m[0] - u, m[1] - u, 2 * u, 2 * u, BRASA); }
    }
    private void tabla(Lienzo l, int f) { float y = cielo + f * celdaH; l.caja(0, y, w, celdaH, OSCURA); float b = y + .45f * cm + tapaH, alto = y + celdaH - b; l.caja(0, b, w, alto, MADERA); veta(l, b, alto, f); l.caja(0, b, w, 2 * u, FILO); l.caja(0, b + 2 * u, w, u, CANTO); l.caja(0, b + alto - u, w, u, 0xff120a05); }
    private void veta(Lienzo l, float y, float alto, int s) { float paso = 2.3f * cm, x = -((corre * .999f) % paso); int k = (int) (corre / paso); for (int i = 0; x + i * paso < w; i++) for (int j = 0; j < 3; j++) { float a = Mate.azar(i + k, j, 40 + s), e = Mate.azar(i + k, j, 60 + s); l.caja(x + i * paso + a * paso * .5f, y + 3 * u + (alto - 6 * u) * (j + e * .8f) / 3, paso * (.25f + .3f * e), u, a > .5f ? 0xff442e1e : 0xff301f13); } }
    private void casilla(Lienzo l, int i) {
        float x = cx(i), b = base(i), a = x - tapaW / 2, y = b - tapaH, m = .16f * cm; boolean mio = i == puesto, toca = i == bajo; l.caja(x - celdaW / 2 + .1f * cm, y - .3f * cm, celdaW - .2f * cm, tapaH + .3f * cm, HUECO); float palo = x + celdaW / 2 - 2 * u; l.caja(palo, y - .45f * cm, 4 * u, tapaH + .45f * cm, CANTO); l.caja(palo, y - .45f * cm, u, tapaH + .45f * cm, FILO);
        if (mio) for (int k = 0; k < 7; k++) { float q = .55f + .45f * (float) Math.sin(hora * 2.2f + k * 1.9f), lado = tapaW / 7; l.caja(a + k * lado + u, b - 2 * u, lado - 2 * u, 3 * u, mezcla(0xff7a2a0c, 0xffffb050, q)); }
        float sube = toca ? m : 0; l.tapa(ids.get(i), a, y - sube - (mio ? 2 * u : 0), tapaW, tapaH, elegido >= 0 ? .55f : 1); float q1 = hilo(i); if (q1 > 0) for (int k = 0; k < 7; k++) { float py = y - sube - (mio ? 2 * u : 0) + tapaH * (.33f + .09f * k), px = a + tapaW * .09f; l.caja(px - 2 * u, py, 4 * u, 3 * u, (int) (90 * q1) << 24 | 0xff8a2c); l.caja(px - u, py + u, 3 * u, u, (int) (255 * q1) << 24 | 0xffe0a0); } String[] t = partido.get(i); float ren = letra * 1.02f, y1 = b + 3 * u + (y - .45f * cm + celdaH - b - 3 * u - ren * t.length) / 2 + ren * .8f; for (int k = 0; k < t.length; k++) l.texto(t[k], x, y1 + k * ren, letra, mio ? 0xffffc890 : TINTA);
    }
    private static int mezcla(int a, int b, float q) { int c = 0xff; for (int s = 16; s >= 0; s -= 8) c = c << 8 | (int) ((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * q); return c; }
}
