package nexo.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.*;
import android.util.DisplayMetrics;
import android.view.*;
import java.io.*;
import java.util.*;
import nexo.motor.Aspecto;
import nexo.motor.Recursos;
import nexo.nuevo.*;

/** Las páginas nuevas en la pantalla: pone el pincel y el dedo; lo demás está en «Cuaderno». Vale para las dos vistas. */
final class CuadernoVista extends View implements Pincel {
    interface Oyente { /** El dedo está en estas páginas: el libro de atrás no descansa. */ void toco(); boolean pedir(String clave, byte[] datos); void cerrado(); void cuadros(String t); void medido(String tabla); }
    private final Cuaderno cuaderno; private final Oyente oye; private final Recursos rec; private final Paint p = new Paint(), teja = new Paint(), letra = new Paint(Paint.ANTI_ALIAS_FLAG); private Canvas c; private boolean abierto; private long antes; private String vista = "";
    private final Map<int[], BitmapShader> telas = new IdentityHashMap<>(); private final Matrix m = new Matrix();

    CuadernoVista(Context x, Datos d, Oyente o) {
        super(x); oye = o; rec = Recursos.conPrestada(n -> x.getAssets().open(n)); teja.setFilterBitmap(false); letra.setTypeface(Piedra.letra); setContentDescription("Páginas nuevas del juego");
        cuaderno = new Cuaderno(d, new Textos(new Textos.Trae() {
            @Override public String texto(String n) throws IOException { return rec.texto(n.startsWith("../") ? "comun/" + n.substring(3) : "comun/datos/" + n); }
            @Override public Textos.Foto foto(String n) throws IOException { return Textos.Foto.leer(rec.leer("comun/datos/" + n)); }
        }), new Cuaderno.Fuera() { @Override public boolean pedir(String k, byte[] b) { return oye.pedir(k, b); } @Override public void cerrar() { oye.cerrado(); } @Override public void toque() { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); } });
    }
    private float centimetro() { DisplayMetrics d = getResources().getDisplayMetrics(); float q = d.xdpi > d.densityDpi * .6f && d.xdpi < d.densityDpi * 1.6f ? d.xdpi : d.densityDpi; return q / 2.54f; }
    @Override protected void onSizeChanged(int w, int h, int a, int b) { if (w > 0 && h > 0) { cuaderno.corta(); cuaderno.medir(w, h, centimetro()); } }
    /** Los colores de la clase puesta, en el estilo de la vista desde la que se abre. */
    private Estilo estilo(String id, boolean cubos) {
        int hilo = 0xc4753b, vivo = 0xffc04a, panel = 0xc6c6c6, boton = 0x6b6b6b; try { nexo.ficha.Ficha f = rec.ficha(id); int[] t = f.brasa[nexo.ficha.Ficha.VIVA]; hilo = t[3]; vivo = t[4]; if (!cubos) { try (InputStream e = rec.abrir("aspectos/" + id + ".txt")) { Aspecto a = Aspecto.leer(e, f); return Estilo.libro(a.papelI, a.papelD, a.tintaD, a.cuero & 0xffffff, a.metal, hilo, vivo); } } for (String l : rec.texto("bloques/clases/" + id + ".txt").split("\r?\n")) { if (l.startsWith("panel ")) panel = Integer.parseInt(l.substring(6).trim(), 16); else if (l.startsWith("boton ")) boton = Integer.parseInt(l.substring(6).trim(), 16); } } catch (IOException | RuntimeException e) { if (!cubos) return Estilo.libro(0xe8dcc0, 0xeee2c8, 0x241712, 0x5a3a26, 0xc4753b, hilo, vivo); }
        return Estilo.cubos(panel, boton, hilo, vivo);
    }
    /** Falso si todavía no hay ninguna página que mostrar. */
    /** Solo el libro cerrado, sin letras. */ void tapa(boolean si) { cuaderno.tapa(si); } boolean tapa() { return abierto && cuaderno.tapa(); }
    boolean abrir(String clase, boolean cubos) { telas.clear(); vista = cubos ? "Bloques" : "libro"; cuaderno.estilo(estilo(clase, cubos), clase); cuaderno.abrir(); if (cuaderno.nombres().isEmpty()) return false; abierto = true; antes = 0; setVisibility(VISIBLE); if (getWidth() > 0) cuaderno.medir(getWidth(), getHeight(), centimetro()); invalidate(); return true; }
    /** Lo que comparte con el motor de la vista. */ Escenario foro() { return cuaderno.foro; } void cerrar() { abierto = false; mide = null; cuaderno.foro.mide = false; setVisibility(GONE); } boolean abierto() { return abierto; } void ir(String n) { cuaderno.ir(n); } void responde(boolean si, String razon) { cuaderno.responde(si, razon); } List<String> nombres() { return cuaderno.nombres(); }

    // ---------- medir: cada página seis segundos, girando sola ----------
    private StringBuilder mide; private int pagina; private long empezo;
    void medir() { mide = new StringBuilder("vista;página;cuadros;1 % más lento (ms);atrasados (%);caras\n"); pagina = -1; empezo = 0; paso = cuaderno.nombres(); invalidate(); } /** Las que había al empezar: si el juego cuenta algo a la mitad, ninguna se salta. */ private List<String> paso = new ArrayList<>();
    private void sigueMidiendo(long t) {
        Escenario f = cuaderno.foro; if (!f.listo) { empezo = t; return; } if (!f.mide && t - empezo > 1_500_000_000L) { f.limpia(); f.mide = true; } if (pagina >= 0 && t - empezo < 6_000_000_000L) return; List<String> n = paso;
        if (pagina >= 0) { float[] q = f.tiempos(); float s = 0; int a = 0; for (float x : q) { s += x; if (x > 25) a++; } if (q.length > 0) mide.append(String.format(Locale.ROOT, "%s;%s;%.1f;%.1f;%.1f;%d%n", vista, n.get(pagina), 1000 * q.length / s, q[q.length * 99 / 100], 100f * a / q.length, f.bulto == null ? 0 : f.bulto.cuantas)); }
        f.mide = false; f.limpia(); if (++pagina >= n.size()) { String q = mide.toString(); mide = null; oye.medido(q); return; } cuaderno.ir(n.get(pagina)); empezo = t;
    }

    /** Solo se vuelve a dibujar si algo se mueve; si no, basta mirar de vez en cuando si llegó algo. */
    @Override protected void onDraw(Canvas lienzo) {
        if (!abierto || getWidth() == 0) return; if (cuaderno.foro.fuera) { post(oye::cerrado); return; } long t = System.nanoTime(); float ms = antes == 0 ? 16.7f : (t - antes) / 1e6f; antes = t; if (mide != null) { oye.toco(); sigueMidiendo(t); cuaderno.vuelta(Math.min(.05f, ms / 1000) * .8f); }
        c = lienzo; cuaderno.dibujar(this, Math.min(.05f, ms / 1000)); c = null; declara(); if (mide != null || !cuaderno.quieto()) postInvalidateOnAnimation(); else postInvalidateDelayed(120);
    }
    @SuppressLint("ClickableViewAccessibility") @Override public boolean onTouchEvent(MotionEvent e) {
        oye.toco(); float x = e.getX(), y = e.getY(); long t = e.getEventTime(); switch (e.getActionMasked()) { case MotionEvent.ACTION_DOWN: if (!cuaderno.abajo(x, y, t)) return false; break; case MotionEvent.ACTION_MOVE: cuaderno.mueve(x, y, t); break; case MotionEvent.ACTION_POINTER_DOWN: case MotionEvent.ACTION_CANCEL: cuaderno.corta(); break; case MotionEvent.ACTION_UP: cuaderno.arriba(x, y, t); break; default: } invalidate(); return true;
    }

    // ---------- lo vacío no se mezcla ----------
    /** La pantalla en casillas: en cuáles se pintó algo. Lo demás se declara vacío y la tablet no gasta en mezclarlo con el libro; solo así llega a sesenta cuadros. */
    private static final int CA = 20, CB = 24; private boolean[] pinta = new boolean[CA * CB], pinto = new boolean[CA * CB]; private final Rect corte = new Rect(); private final int[] sitio = new int[2];
    private void marca(float x0, float y0, float x1, float y1) {
        if (!c.getClipBounds(corte)) return; x0 = Math.max(x0, corte.left) - 2; y0 = Math.max(y0, corte.top) - 2; x1 = Math.min(x1, corte.right) + 2; y1 = Math.min(y1, corte.bottom) + 2; if (x1 <= x0 || y1 <= y0) return; float w = getWidth() / (float) CA, h = getHeight() / (float) CB;
        for (int j = Math.max(0, (int) (y0 / h)), jj = Math.min(CB - 1, (int) (y1 / h)); j <= jj; j++) for (int i = Math.max(0, (int) (x0 / w)), ii = Math.min(CA - 1, (int) (x1 / w)); i <= ii; i++) pinta[j * CA + i] = true;
    }
    /** Si cambió lo pintado, la tablet vuelve a preguntar qué está vacío. */
    private void declara() { boolean[] q = pinto; if (!Arrays.equals(pinta, pinto)) { pinto = pinta; pinta = q; post(() -> { if (getParent() != null) getParent().requestTransparentRegion(this); }); } Arrays.fill(pinta, false); }
    @Override public boolean gatherTransparentRegion(Region r) {
        if (r == null || !abierto) return true; getLocationInWindow(sitio); int w = getWidth(), h = getHeight();
        for (int j = 0; j < CB; j++) for (int i = 0; i < CA; i++) if (pinto[j * CA + i]) { int k = i; while (k + 1 < CA && pinto[j * CA + k + 1]) k++; r.op(sitio[0] + w * i / CA, sitio[1] + h * j / CB, sitio[0] + w * (k + 1) / CA + 1, sitio[1] + h * (j + 1) / CB + 1, Region.Op.DIFFERENCE); i = k; } return true;
    }

    // ---------- el pincel ----------
    @Override public void caja(float x, float y, float w, float h, int color) { marca(x, y, x + w, y + h); p.setColor(color); int a = Math.round(x), b = Math.round(y); c.drawRect(a, b, Math.max(a + 1, Math.round(x + w)), Math.max(b + 1, Math.round(y + h)), p); }
    @Override public void trama(int[] px, int l, float x, float y, float w, float h, float k) { marca(x, y, x + w, y + h); BitmapShader s = telas.get(px); if (s == null) telas.put(px, s = new BitmapShader(Bitmap.createBitmap(px, l, l, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)); m.setScale(k, k); m.postTranslate(Math.round(x), Math.round(y)); s.setLocalMatrix(m); teja.setShader(s); c.drawRect(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), teja); }
    @Override public void texto(String t, float x, float y, float alto, int color) { marca(x, y - alto, x + ancho(t, alto), y + alto * .35f); letra.setTextSize(alto); letra.setColor(color); c.drawText(t, x, y, letra); }
    @Override public float ancho(String t, float alto) { letra.setTextSize(alto); return letra.measureText(t); }
    @Override public void recorta(float x, float y, float w, float h) { c.save(); c.clipRect(x, y, x + w, y + h); } @Override public void suelta() { c.restore(); }
}
