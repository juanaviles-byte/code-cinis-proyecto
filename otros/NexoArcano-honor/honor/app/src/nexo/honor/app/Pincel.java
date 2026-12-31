package nexo.honor.app;

import android.graphics.*;
import java.util.*;

/** Todo lo que se dibuja pasa por aquí, con las mismas medidas de las láminas: 1264 por 2736. De noche, cada pieza es solo un hilo de luz. */
final class Pincel {
    static final int W = 1264, H = 2736, C = 696, LOMO = 120, MORADO = 0x7a48b0, CREMA = 0xf4ead0, VIVO = 0x7ce3db, HILO = 0x2cb9b2, X0 = 30, PASO = 201, AN = 198;
    static final String[] SECCIONES = {"Hoy", "Páginas", "Árbol", "Misiones", "Crónica", "Ajustes"}, OBJETOS = {"Guía", "Misión", "Dibujar", "Accesos", "PC", "Apoyar"};
    static final class Zona { float x, y, an, al; Runnable haz; String clave; boolean toca(float a, float b) { return a >= x && b >= y && a < x + an && b < y + al; } }
    Capas capas; final Letras letras = new Letras(); boolean noche, zurda; Canvas c; List<Zona> zonas = new ArrayList<>(); String pulsada; float hundida; double hora;
    private final Paint seco = new Paint(), suave = new Paint(Paint.FILTER_BITMAP_FLAG), lleno = new Paint(), luz = new Paint(), raya = new Paint(), tenue = new Paint(Paint.FILTER_BITMAP_FLAG); private final RectF r = new RectF(); private final Map<Integer, Shader> luces = new HashMap<>(); private final Shader oscuro = new RadialGradient(0, 0, 1, new int[] {0x99000000, 0x66000000, 0}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP);
    Pincel() { luz.setBlendMode(BlendMode.PLUS); raya.setStyle(Paint.Style.STROKE); ColorMatrix m = new ColorMatrix(); m.setScale(.42f, .46f, .48f, 1); tenue.setColorFilter(new ColorMatrixColorFilter(m)); }
    boolean bloques() { return capas.bloques; } void usa(Capas q) { capas = q; letras.bloques = q.bloques; }
    void empieza(Canvas c, double hora) { this.c = c; this.hora = hora; zonas = new ArrayList<>(); }
    /** Para zurdos, la zona del pulgar se ve en espejo. */
    float mx(float x, float an) { return zurda ? W - x - an : x; }
    /** Corrimiento de lo que se toca, igual al del dibujo. */ float dx, dy, dk = 1; /** Dibuja desde aquí corrido y agrandado; lo que se toca también. */ void marco(float x, float y, float k) { c.save(); c.translate(x, y); c.scale(k, k); dx = x; dy = y; dk = k; } void suelta() { c.restore(); dx = dy = 0; dk = 1; } void zona(float x, float y, float an, float al, String clave, Runnable haz) { Zona z = new Zona(); z.x = x * dk + dx; z.y = y * dk + dy; z.an = an * dk; z.al = al * dk; z.clave = clave; z.haz = haz; zonas.add(z); }
    private float baja(String clave) { return clave != null && clave.equals(pulsada) ? 8 * hundida : 0; }

    // ---- piezas ----
    boolean pieza(String n, float x, float y) { Capas.Trozo t = capas.de(n); if (t == null) return false; r.set(x + t.ox, y + t.oy, x + t.ox + t.donde.width(), y + t.oy + t.donde.height()); c.drawBitmap(t.de, t.donde, r, suave); return true; }
    void fondo(boolean hoja) { Bitmap b = noche ? capas.noche : hoja ? capas.hoja : capas.fondo; r.set(0, 0, W, H); if (noche && hoja && bloques()) { c.drawColor(0xff000000); return; } c.drawBitmap(b, null, r, suave); }
    void caja(float x, float y, float an, float al, int rgb) { lleno.setColor(0xff000000 | rgb); c.drawRect(x, y, x + an, y + al, lleno); } void caja(float x, float y, float an, float al, int rgb, float a) { lleno.setColor(Math.round(255 * a) << 24 | rgb); c.drawRect(x, y, x + an, y + al, lleno); }
    void brillo(float x, float y, float rx, float ry, int rgb, float f) { if (f <= 0) return; Shader s = luces.get(rgb); if (s == null) luces.put(rgb, s = new RadialGradient(0, 0, 1, new int[] {0xff000000 | rgb, 0x55000000 | rgb, rgb}, new float[] {0, .4f, 1}, Shader.TileMode.CLAMP)); luz.setShader(s); luz.setAlpha(Math.round(255 * Math.min(1, f))); c.save(); c.translate(x, y); c.scale(rx, ry); c.drawRect(-1, -1, 1, 1, luz); c.restore(); }
    void panel(float x, float y, int an, int al) { if (noche) { hebra(x, y, an, al, 0x123c3a); return; } pieza("panel-" + an + "x" + al, x, y); }
    void hebra(float x, float y, float an, float al, int rgb) { int g = bloques() ? 6 : 4; raya.setStrokeWidth(g); raya.setColor(0xff000000 | rgb); raya.setPathEffect(rayado(g)); c.drawLine(x + 24, y, x + an - 24, y, raya); c.drawLine(x + 24, y + al, x + an - 24, y + al, raya); c.drawLine(x, y + 24, x, y + al - 24, raya); c.drawLine(x + an, y + 24, x + an, y + al - 24, raya); raya.setPathEffect(null); }
    private PathEffect r4, r6; private PathEffect rayado(int g) { return g == 4 ? r4 == null ? r4 = new DashPathEffect(new float[] {8, 4}, 0) : r4 : r6 == null ? r6 = new DashPathEffect(new float[] {12, 6}, 0) : r6; }
    int letraBoton = -1;
    void boton(float x, float y, int an, int al, String t, boolean elegido, Runnable haz) {
        x = mx(x, an); String k = "b" + (int) x + "," + (int) y; if (haz != null) zona(x, y, an, al, k, haz); float b = baja(k); y += b; if (noche) hebra(x, y, an, al, elegido ? HILO : 0x1d7672); else pieza("boton-" + an + "x" + al + "-" + (elegido ? 1 : 0), x, y);
        if (b > 0) brillo(x + an / 2f, y + al / 2f, an * .6f, al * .7f, VIVO, .22f); if (t != null) { int q = letras.cabe(t, al >= 350 ? 3 : 2, an - 36); if (letraBoton >= 0) q = Math.min(q, letraBoton); if (noche) q = Math.min(q, al > 200 ? 2 : 1); centro(x + an / 2f, y + (al - (bloques() || noche ? 0 : 16) - letras.alto(q)) / 2f, t, q, noche ? elegido ? HILO : 0x1d7672 : CREMA); }
    }
    void casilla(float x, float y, int an, int al, boolean elegida) { if (noche) hebra(x, y, an, al, elegida ? HILO : 0x3a2456); else { pieza("casilla-" + an + "x" + al, x, y); if (elegida) borde(x, y, an, al, bloques() ? 6 : 5, VIVO); } }
    void borde(float x, float y, float an, float al, int g, int rgb) { caja(x, y, an, g, rgb); caja(x, y + al - g, an, g, rgb); caja(x, y + g, g, al - 2 * g, rgb); caja(x + an - g, y + g, g, al - 2 * g, rgb); for (int i = 1; i < 5; i++) { raya.setStrokeWidth(4); raya.setColor((60 - i * 12) << 24 | rgb); c.drawRect(x - i * 4 + 2, y - i * 4 + 2, x + an + i * 4 - 2, y + al + i * 4 - 2, raya); } }

    // ---- letra ----
    int tinta() { return noche ? 0x2a9a93 : bloques() ? 0x2a241c : 0x3a3020; } int acento() { return noche ? 0x3fd0c8 : bloques() ? 0x0a4644 : 0x0f6663; } int suave() { return noche ? 0x1d7672 : bloques() ? 0x3a2f20 : 0x54462f; } private static boolean claro(int q) { return (q >> 16 & 255) + (q >> 8 & 255) + (q & 255) > 330; }
    void texto(float x, float y, String t, int k, int rgb) { if (t.isEmpty()) return; Bitmap b = letras.frase(t, rgb, !noche && claro(rgb)); int e = letras.cuadro(k); y -= (bloques() ? 2 : 5) * e; x = Math.round(x); y = Math.round(y); r.set(x, y, x + b.getWidth() * e, y + b.getHeight() * e); c.drawBitmap(b, null, r, seco); }
    void centro(float cx, float y, String t, int k, int rgb) { texto(cx - letras.ancho(t, k) / 2f, y, t, k, rgb); }
    void centroCabe(float cx, float y, String t, int k, int max, int rgb) { centro(cx, y, t, letras.cabe(t, k, max), rgb); }
    /** Una frase centrada, del tamaño más grande que quepa, a la misma altura en las dos vistas. */
    void frase(float cx, float y, String t, int max, int rgb) { int k = letras.cabe(t, 1, max); centro(cx, bloques() ? y + 21 - letras.alto(k) / 2f : y, t, k, rgb); }
    void titulo(String t) { int k = letras.cabe(t, 3, 700); if (bloques() && !noche) { int an = Math.max(60, Math.min(180, ((letras.ancho(t, k) + 90) / 6 + 5) / 6 * 6)); pieza("titulo-" + an, C - an * 3, 396); centro(C, 468 - letras.alto(k) / 2f, t, k, 0x2a241c); } else centro(C + 6, bloques() ? 440 : 482, t, k, noche ? HILO : 0x3a3020); }
    /** Dos flechas a los lados del título: la hoja también se pasa deslizando. */
    void flechas(Runnable antes, Runnable luego) { for (int s = -1; s <= 1; s += 2) { Runnable q = s < 0 ? antes : luego; if (q == null) continue; int cx = s < 0 ? 236 : 1156, y = bloques() ? 468 : 510; for (int i = 0; i < 5; i++) caja(cx + (s < 0 ? i * 8 : -i * 8) + (s < 0 ? -16 : 8), y - i * 8 - 4, 8, 8 + i * 16, noche ? 0x1d7672 : bloques() ? 0x2a241c : 0x3a3020); zona(cx - 70, y - 90, 140, 180, "f" + s, q); } }

    // ---- el vivero ----
    static final int M = 632;
    void vivero() { if (noche) { c.drawColor(0xff000000); return; } r.set(0, 0, W, H); c.drawBitmap(capas.vivero, null, r, suave); }
    /** El nombre del lugar, claro y al medio. A los lados quedan libres dos espacios para letreros. */
    void letrero(String t, float y) { int k = letras.cabe(t, 3, 700); centro(M + 5, y - letras.alto(k) / 2f + 6, t, k, noche ? 0x000000 : 0x0a1412); centro(M, y - letras.alto(k) / 2f, t, k, noche ? HILO : CREMA); }
    /** Un botón con su dibujo arriba y su nombre abajo. «vale» es el tamaño del dibujo. */
    void dibujado(float x, float y, int an, int al, String clave, String dibujo, float vale, String t, int k, boolean si, boolean tenue, Runnable haz) { if (haz != null) zona(x, y, an, al, clave, haz); float b = baja(clave); y += b; if (noche) hebra(x, y, an, al, si ? HILO : 0x1d7672); else pieza("boton-" + an + "x" + al + "-" + (si ? 1 : 0), x, y); float s = 1 + .012f * (float) Math.sin(hora * 1.3 + x); figura(capas.de(dibujo), x + an / 2f, y + al * .61f, vale, vale * s, 0, 0, true); if (tenue) caja(x + 6, y + 6, an - 12, al - (bloques() ? 12 : 30), noche ? 0 : 0x14201e, noche ? .62f : .55f); centro(x + an / 2f, y + al * (al < 300 ? .79f : .82f) - letras.alto(k) / 2f - (bloques() ? 0 : 8), t, k, noche ? si ? HILO : tenue ? 0x0f4542 : 0x1d7672 : tenue ? 0xb8b09c : CREMA); }
    /** Lo que pide, en un solo dibujo dentro de su nube. */
    void pide(float x, float y, String dibujo, float vale) { float g = 1 + .03f * (float) Math.sin(hora * 2.6); int q = noche ? 0x10201f : CREMA, t = bloques() ? 12 : 8; float a = 78 * g; caja(x - a + t, y - a, 2 * a - 2 * t, 2 * a, q); caja(x - a, y - a + t, 2 * a, 2 * a - 2 * t, q); caja(x - 24, y + a, 30, t, q); caja(x - 18, y + a + t, 16, t, q); if (noche) hebra(x - a, y - a, 2 * a, 2 * a, HILO); figura(capas.de(dibujo), x, y + 40, vale, vale, 4 * (float) Math.sin(hora * 2.1), 0, false); }
    /** Todavía no contesta el juego. */
    void espera(float x, float y) { for (int i = 0; i < 3; i++) { float s = .5f + .5f * (float) Math.sin(hora * 6 - i * .9); caja(x - 48 + i * 36, y - 12 - 10 * s, 24, 24, noche ? HILO : CREMA, .45f + .55f * s); } }
    /** Los encantados brillan con luz propia. */
    void chispas(float x, float y, float an, float al) { for (int i = 0; i < 6; i++) { double g = i * 1.05 + hora * .5; float s = (float) Math.sin(hora * 2.4 + i * 1.7); if (s < -.2) continue; float px = x + an * .62f * (float) Math.cos(g), py = y - al * .5f - al * .5f * (float) Math.sin(g * 1.3 + i); int t = bloques() ? 12 : 8; caja(px, py, t, t, 0xfff2a0, .5f + .5f * s); brillo(px + t / 2f, py + t / 2f, 34, 34, 0xffe070, .5f * Math.max(0, s)); } }

    // ---- figuras ----
    void sombra(float x, float y, float rx, float a) { if (noche || a <= 0) return; lleno.setShader(oscuro); lleno.setColor(Math.round(255 * Math.min(1, a)) << 24); c.save(); c.translate(x, y); c.scale(rx, rx * .26f); c.drawRect(-1, -1, 1, 1, lleno); c.restore(); lleno.setShader(null); }
    /** Con los pies en «cx, base». «sx, sy» la estiran, «giro» la ladea y «alza» la despega del suelo. */
    void figura(Capas.Trozo t, float cx, float base, float sx, float sy, float giro, float alza, boolean conSombra) { if (t == null) return; float an = t.donde.width() * Math.abs(sx); if (conSombra) sombra(cx, base, an * .5f, .85f * Math.max(.25f, 1 - alza / 260)); c.save(); c.translate(cx, base - alza); if (giro != 0) c.rotate(giro); if (sx != 1 || sy != 1) c.scale(sx, sy); r.set(t.ox, t.oy, t.ox + t.donde.width(), t.oy + t.donde.height()); c.drawBitmap(t.de, t.donde, r, noche ? tenue : suave); c.restore(); }
    void figura2(String n, float x, float y) { Capas.Trozo o = capas.de(n); if (o == null) return; r.set(x + o.ox, y + o.oy, x + o.ox + o.donde.width(), y + o.oy + o.donde.height()); c.drawBitmap(o.de, o.donde, r, suave); }
    void hongo(int i, float cx, float base, boolean grande, float esc) { int q = nexo.color.Paleta.pigmento(i); figura(capas.tenido((grande ? "hongo-" : "honguito-") + i, 0xb8a888, q, nexo.color.Paleta.motas(q), null, false), cx, base, esc, esc, 0, 0, true); }
    Capas.Trozo esbirro(Datos.Esbirro e, int lado, boolean dormido) { return capas.tenido("esbirro-" + e.hongo + "-" + lado, e.cuerpo >= 0 ? e.cuerpo : CUERPO[e.hongo], luz(e.colorSombrero(), e.sombrero >= 0 ? 1 : .88f), e.colorMotas(), null, dormido); }
    /** Un esbirro como se siente hoy: sin comida se le achica el sombrero, sin agua se le parte la orilla, y si nadie vino en una semana está pálido. «lado» 2 y 3 son de espaldas. */
    void sentido(Datos.Esbirro e, Cuidado.Uno u, int lado, boolean ojos, float x, float y, float sx, float sy, float giro, float alza, boolean conSombra) {
        String n = e.hongo + "-" + Math.min(2, lado); if (lado >= 2 && capas.de("esbirro-" + n + "-f") == null) { lado -= 2; n = e.hongo + "-" + lado; } if (lado == 3) sx = -sx; int c = e.cuerpo >= 0 ? e.cuerpo : CUERPO[e.hongo], s = luz(e.colorSombrero(), e.sombrero >= 0 ? 1 : .88f), m = e.colorMotas(); if (u.dormido) { c = mez(c, 0xb4aa98, .5f); s = mez(s, 0xb4aa98, .5f); m = mez(m, 0xd0c8b8, .5f); }
        float g = Math.min(1, .62f + .38f * (u.tiene[0] - 25) / 53), a = u.tiene[1]; int grietas = a >= 76 ? 0 : a >= 62 ? 1 : a >= 50 ? 2 : a >= 35 ? 3 : 5; Capas.Trozo t = g > .985f && grietas == 0 ? null : capas.gorra(n, c, s, m, grietas), b = t == null ? null : capas.tenido("pelado-" + n, c, s, m, null, ojos); if (b == null) { figura(capas.tenido("esbirro-" + n, c, s, m, null, ojos), x, y, sx, sy, giro, alza, conSombra); return; }
        figura(b, x, y, sx, sy, giro, alza, conSombra); this.c.save(); this.c.translate(x, y - alza); if (giro != 0) this.c.rotate(giro); this.c.scale(sx, sy); this.c.translate(t.px, t.py); this.c.scale(g, g); this.c.translate(-t.px, -t.py); r.set(t.ox, t.oy, t.ox + t.donde.width(), t.oy + t.donde.height()); this.c.drawBitmap(t.de, t.donde, r, noche ? tenue : suave); this.c.restore();
    }
    /** Un esbirro de su porte. «alto» es lo que mide un Anciano en este lugar; «cerca» usa el dibujo grande. */
    void criatura(Datos.Esbirro e, Cuidado.Uno u, int lado, boolean ojos, float x, float y, float alto, float ex, float ey, float giro, float alza, boolean conSombra, boolean cerca) { tamano(e, u, lado, ojos, x, y, alto * Datos.ALTO[e.etapa], ex, ey, giro, alza, conSombra, cerca); }
    /** Lo mismo, pero diciendo cuánto mide él. */
    void tamano(Datos.Esbirro e, Cuidado.Uno u, int lado, boolean ojos, float x, float y, float mide, float ex, float ey, float giro, float alza, boolean conSombra, boolean cerca) {
        if (e.don >= 0 && !noche) brillo(x, y - alza - mide * .5f, mide * .8f, mide * .7f, 0xffe070, .13f); if (e.etapa >= 2) { float k = mide / 322; sentido(e, u, lado, ojos, x, y, k * ex, k * ey, giro, alza, conSombra); }
        else { String n = (cerca ? "cerca-" : "chico-") + e.etapa + "-" + e.hongo; float k = mide / (e.etapa == 0 ? 30f : 32f) / (cerca ? 13f : e.etapa == 0 ? 5.2f : 7.9f); int cu = e.cuerpo >= 0 ? e.cuerpo : CUERPO[e.hongo], so = luz(e.colorSombrero(), e.sombrero >= 0 ? 1 : .88f), mo = e.colorMotas(); if (u.dormido || u.tiene[0] < Cuidado.NORMAL || u.tiene[1] < Cuidado.NORMAL) { float f = u.dormido ? .5f : .26f; cu = mez(cu, 0xb4aa98, f); so = mez(so, 0xb4aa98, f); mo = mez(mo, 0xd0c8b8, f); } figura(capas.tenido(n, cu, so, mo, null, ojos), x, y, (lado % 2 == 0 ? 1 : -1) * k * ex, k * ey, giro, alza, conSombra); }
        if (e.don >= 0) chispas(x, y - alza, mide, mide);
    }
    static final int[] CUERPO = {0x8a7a5a, 0x4a425c, 0x7d7888, 0x857560, 0x6e5138, 0x39443e};
    static int luz(int q, float f) { int v = 0; for (int s = 0; s < 24; s += 8) v |= Math.max(0, Math.min(255, Math.round((q >> s & 255) * f))) << s; return v; } static int mez(int a, int b, float t) { int v = 0; for (int s = 0; s < 24; s += 8) v |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * t) << s; return v; }

    // ---- su trazo ----
    private String trazo = ""; private Bitmap trazada; private int tAn, tAl;
    /** Su trazo, en cuadritos y centrado en «cx, cy», dentro de ese alto y ancho. Se arma una vez por tamaño. */
    void firma(String t, float cx, float cy, int an, int al, int rgb, float a) {
        if (!t.equals(trazo) || tAn != an || tAl != al || trazada == null) { trazo = t; tAn = an; tAl = al; int[][] m = mascara(t, an / 6, al / 6); trazada = m == null ? null : Bitmap.createBitmap(m[1], m[0][0], m[0][1], Bitmap.Config.ARGB_8888); } if (trazada == null) return; Paint q = tinte; q.setColorFilter(new PorterDuffColorFilter(0xff000000 | rgb, PorterDuff.Mode.SRC_IN)); q.setAlpha(Math.round(255 * a)); r.set(cx - trazada.getWidth() * 3, cy - trazada.getHeight() * 3, cx + trazada.getWidth() * 3, cy + trazada.getHeight() * 3); c.drawBitmap(trazada, null, r, q);
    }
    private final Paint tinte = new Paint();
    /** El trazo en cuadritos: primero su medida, después -1 donde pasa. */
    static int[][] mascara(String t, int an, int al) {
        List<int[]> q = new ArrayList<>(); int x0 = 9999, x1 = -9999, y0 = 9999, y1 = -9999; for (String s : t.split(";")) { int i = s.indexOf(','); if (i <= 0) { q.add(null); continue; } int[] v; try { v = new int[] {Integer.parseInt(s.substring(0, i)), Integer.parseInt(s.substring(i + 1))}; } catch (NumberFormatException e) { return null; } q.add(v); x0 = Math.min(x0, v[0]); x1 = Math.max(x1, v[0]); y0 = Math.min(y0, v[1]); y1 = Math.max(y1, v[1]); } if (x1 < x0) return null;
        float e = Math.min((an - 3f) / Math.max(1, x1 - x0), (al - 3f) / Math.max(1, y1 - y0)); int w = Math.round((x1 - x0) * e) + 3, h = Math.round((y1 - y0) * e) + 3; int[] px = new int[w * h]; int[] a = null; for (int[] b : q) { if (b != null) { int[] de = a == null ? b : a; int n = (int) Math.max(1, Math.hypot(b[0] - de[0], b[1] - de[1]) * e * 1.5); for (int i = 0; i <= n; i++) { int x = Math.round((de[0] + (b[0] - de[0]) * i / (float) n - x0) * e), y = Math.round((de[1] + (b[1] - de[1]) * i / (float) n - y0) * e); for (int k = 0; k < 4; k++) { int u = x + k % 2, v = y + k / 2; if (u < w && v < h) px[v * w + u] = -1; } } } a = b; } return new int[][] {{w, h}, px};
    }

    // ---- la costura viva ----
    static final int PUNTADAS = 11, Y0 = 500, Y1 = 1700; static float yPuntada(int k) { return Y1 - (Y1 - Y0) * k / (float) (PUNTADAS - 1); }
    /** «brasa» de 0 a 1 enciende de abajo hacia arriba. «tira» dice cuánto tiembla cada puntada. */
    void costura(float brasa, float[] tira) { for (int k = 0; k < PUNTADAS; k++) { float y = yPuntada(k); boolean viva = (k + 1f) / PUNTADAS <= brasa + .001f; float m = tira == null ? 0 : tira[k]; if (!viva && noche) continue; float s = (float) Math.sin(hora * 1.7 - k * .55), dx = m * 5 * (float) Math.sin(hora * 46 + k); pieza("puntada-" + (k & 1) + "-" + (viva ? 1 : 0), LOMO - 84 + dx, y - 40 + (viva ? s * 2 : 0)); if (viva) brillo(LOMO, y - 12, 120, 60, k % 2 == 0 ? HILO : MORADO, .10f + .07f * s + m * .5f); else if (m > 0) brillo(LOMO, y - 12, 100, 50, HILO, m * .3f); } }

    // ---- la zona del pulgar ----
    void cintas(int activa, java.util.function.IntConsumer va) { int k = letras.cabeTodo(1, AN - 20, SECCIONES); for (int i = 0; i < 6; i++) { int q = i; float x = mx(X0 + i * PASO, AN), y = i == activa ? 1788 : 1800; String n = "cinta" + i; zona(x, 1788, AN, 180, n, () -> va.accept(q)); float b = baja(n); if (noche) { hebra(x, 1800, 192, 168, 0x3a2456); centro(x + AN / 2f, 1884 - letras.alto(k) / 2f, SECCIONES[i], k, 0x1d7672); continue; } pieza("cinta-" + i + "-" + (i == activa || b > 0 ? 1 : 0), x, y + b); centro(x + AN / 2f, y + b + 62 - letras.alto(k) / 2f, SECCIONES[i], k, CREMA); } }
    void partes(int elegida, String[] t, java.util.function.IntConsumer va) { int n = t.length, an = (1206 - 6 * (n - 1)) / n / 6 * 6; letraBoton = letras.cabeTodo(2, an - 36, t); for (int i = 0; i < n; i++) { int q = i; boton(X0 + i * (an + 6), 1788, an, 180, t[i], i == elegida, () -> va.accept(q)); } letraBoton = -1; }
    void objetos(java.util.function.IntConsumer va) { objetos(va, 0); } void objetos(java.util.function.IntConsumer va, float baja) { c.save(); c.translate(0, baja); dy += baja; if (bloques() && !noche) pieza("mesa", 18, 2358); int k = letras.cabeTodo(1, AN - 8, OBJETOS); for (int i = 0; i < 6; i++) { int q = i; float cx = mx(X0 + i * PASO, AN) + AN / 2f; String n = "objeto" + i; zona(cx - 99, 2366, AN, 320, n, () -> va.accept(q)); float b = baja(n) / 8; if (noche) { hebra(cx - 99, 2366, 192, 306, 0x3a2456); figura2("objeto-" + i + "-noche", cx, 2540); centro(cx, 2606, OBJETOS[i], k, 0x1d7672); continue; } pieza("casilla-186x" + (bloques() ? 204 : 208), cx - 93, bloques() ? 2376 : 2372); float s = 1 + .012f * (float) Math.sin(hora * 1.3 + i * 1.9); figura(capas.de("objeto-" + i), cx, 2540, 1 + b * .06f, s - b * .05f, 0, b * 14, true); centro(cx, 2606, OBJETOS[i], k, bloques() ? CREMA : 0xe6d8b0); } c.restore(); dy -= baja; }
}
