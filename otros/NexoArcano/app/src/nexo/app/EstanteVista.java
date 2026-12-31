package nexo.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.*;
import android.util.DisplayMetrics;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import nexo.motor.Estante;

/** El estante en la pantalla: pone el pincel y el dedo; todo lo demás está en «Estante». Guarda en memoria solo las tapas que están a la vista y unas pocas más. */
final class EstanteVista extends View implements Estante.Lienzo {
    interface Oyente { void elegido(String id); void cerrado(); }
    private final Estante estante; private final List<String> ids; private final Oyente oye; private final Paint p = new Paint(), foto = new Paint(Paint.FILTER_BITMAP_FLAG), letra = new Paint(Paint.ANTI_ALIAS_FLAG); private final Rect r = new Rect(); private Canvas c; private long antes; private boolean abierto, yaDije; private int elige = -1; private String puesto = "inicial";
    private final LinkedHashMap<String, Bitmap> tapas = new LinkedHashMap<String, Bitmap>(24, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, Bitmap> e) { return size() > 30; } }; private final Set<String> pedidas = new HashSet<>(); private final ExecutorService lee = Executors.newSingleThreadExecutor();

    EstanteVista(Context x, List<String> ids, List<String> nombres, Oyente o) { super(x); this.ids = ids; oye = o; estante = new Estante(ids, nombres); letra.setTypeface(Piedra.letra); letra.setTextAlign(Paint.Align.CENTER); setContentDescription("Estante de libros"); }
    /** Los puntos que hay en un centímetro. Si el aparato informa una medida absurda, vale la densidad de Android. */
    private float centimetro() { DisplayMetrics m = getResources().getDisplayMetrics(); float d = m.xdpi > m.densityDpi * .6f && m.xdpi < m.densityDpi * 1.6f ? m.xdpi : m.densityDpi; return d / 2.54f; }
    @Override protected void onSizeChanged(int w, int h, int a, int b) { if (w > 0 && h > 0) { estante.corta(); estante.medir(w, h, centimetro(), this); if (a == 0) estante.abrir(puesto); } }
    void abrir(String id) { puesto = id; abierto = true; yaDije = false; elige = -1; antes = 0; setVisibility(VISIBLE); if (getWidth() > 0) estante.abrir(id); invalidate(); }
    void cerrar() { abierto = false; setVisibility(GONE); tapas.clear(); pedidas.clear(); } boolean abierto() { return abierto; } void terminar() { lee.shutdownNow(); }

    @Override protected void onDraw(Canvas lienzo) {
        if (!abierto || getWidth() == 0) return; long t = System.nanoTime(); float dt = antes == 0 ? 1 / 60f : Math.min(.05f, (t - antes) / 1e9f); antes = t; boolean fin = estante.vive(dt); c = lienzo; estante.dibujar(this); c = null; if (fin && !yaDije && elige >= 0) { yaDije = true; String id = ids.get(elige); post(() -> oye.elegido(id)); } postInvalidateOnAnimation();
    }
    @SuppressLint("ClickableViewAccessibility") @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY(); long t = e.getEventTime(); switch (e.getActionMasked()) { case MotionEvent.ACTION_DOWN: estante.abajo(x, y, t); break; case MotionEvent.ACTION_MOVE: for (int i = 0; i < e.getHistorySize(); i++) estante.mueve(e.getHistoricalX(i), e.getHistoricalY(i), e.getHistoricalEventTime(i)); estante.mueve(x, y, t); break; case MotionEvent.ACTION_POINTER_DOWN: case MotionEvent.ACTION_CANCEL: estante.corta(); break;
            case MotionEvent.ACTION_UP: int q = estante.arriba(x, y, t); if (q != -1) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); if (q == -2) oye.cerrado(); else if (q >= 0) elige = q; break; default: } return true;
    }

    // ---------- el pincel ----------
    @Override public void caja(float x, float y, float w, float h, int color) { p.setColor(color); int a = Math.round(x), b = Math.round(y); c.drawRect(a, b, Math.max(a + 1, Math.round(x + w)), Math.max(b + 1, Math.round(y + h)), p); }
    @Override public void tapa(String id, float x, float y, float w, float h, float luz) { Bitmap b = tapas.get(id); if (b == null) { traer(id); caja(x, y, w, h, 0xff2a1a10); return; } r.set(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h)); c.drawBitmap(b, null, r, foto); if (luz < 1) caja(x, y, w, h, (int) ((1 - luz) * 255) << 24); }
    /** Se lee aparte, para que el estante no se trabe al pasar. */
    private void traer(String id) { if (!pedidas.add(id) || lee.isShutdown()) return; lee.execute(() -> { Bitmap b = null; try (InputStream e = getContext().getAssets().open("tapas/" + id + ".jpg")) { BitmapFactory.Options o = new BitmapFactory.Options(); o.inPreferredConfig = Bitmap.Config.RGB_565; b = BitmapFactory.decodeStream(e, null, o); } catch (IOException x) { android.util.Log.w("NexoArcano", "sin tapa: " + id); } Bitmap l = b; post(() -> { if (l == null) return; pedidas.remove(id); if (abierto) tapas.put(id, l); }); }); }
    @Override public void texto(String t, float cx, float y, float alto, int color) { letra.setTextSize(alto); letra.setColor(color); c.drawText(t, cx, y, letra); }
    @Override public float ancho(String t, float alto) { letra.setTextSize(alto); return letra.measureText(t); }
}
