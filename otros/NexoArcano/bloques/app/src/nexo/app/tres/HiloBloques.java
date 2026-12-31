package nexo.app.tres;

import android.os.*;
import android.view.*;
import java.util.Locale;
import nexo.bloques.*;
import nexo.motor.Recursos;

/** Un solo hilo mueve y dibuja Bloques, y cuenta los cuadros. */
public final class HiloBloques implements SurfaceHolder.Callback, Choreographer.FrameCallback {
    public interface Oyente { /** En el hilo de dibujo, recién creada. */ void lista(Interfaz u) throws Exception; void cuadros(String texto); void medido(String nombre, String tabla); void avance(String texto); void falla(Throwable e); /** Ya se ve el primer cuadro después de despertar. */ void visto(); /** No llegó a verse: hay que volver al libro. */ void noAbre(); /** Temperatura de la batería, aviso de calor y carga. */ String ambiente(); }
    public interface Tarea { void con(Interfaz u); }
    private final HandlerThread hilo = new HandlerThread("bloques", android.os.Process.THREAD_PRIORITY_DISPLAY); private final Handler h, principal = new Handler(Looper.getMainLooper()); private final SurfaceView vista; private final Recursos rec; private final Oyente oye;
    private Interfaz u; private PantallaBloques motor; private Surface sup; private int an, al; private boolean activo; private volatile float escala = 1; private long antes, desde, toque; private int cuantos, tarde, saltados; private float peor; private volatile float hz = 60;

    public HiloBloques(SurfaceView v, Recursos rec, Oyente o) { vista = v; this.rec = rec; oye = o; hilo.start(); h = new Handler(hilo.getLooper()); v.getHolder().addCallback(this); }
    private void preparar() { try { marcarRitmo(vista.getContext()); Interfaz n = new Interfaz(rec); n.medida(an > 0 ? an : 2000, al > 0 ? al : 1200); oye.lista(n); if (donde != null) n.tomar(donde); donde = null; motor = new PantallaBloques(rec); u = n; if (sup != null) poner(); borrar(); } catch (Exception | LinkageError | OutOfMemoryError e) { fallar(e); } }
    private void fallar(Throwable e) { android.util.Log.e("Bloques", "falla", e); activo = false; boolean nunca = estreno; estreno = false; principal.post(() -> { oye.falla(e); if (nunca) oye.noAbre(); }); }
    /** Android puede quitar la gráfica: se arma otra vez, con lo mismo a la vista. Dos intentos; si no, se avisa. */ private int perdidos, intentos; private void rehacer() { perdidos = 0; if (++intentos > 2) { intentos = 0; fallar(new IllegalStateException("se perdió la gráfica")); return; } try { if (motor != null) motor.cerrar(); motor = null; motor = new PantallaBloques(rec); motor.superficie(sup, an, al); u.olvidada(); } catch (Exception | LinkageError | OutOfMemoryError e) { fallar(e); } }
    /** Un error al atender el dedo o al mover la escena nunca cierra la app: se anota y se vuelve a la primera página; si no basta, Bloques se arma de nuevo. A la cuarta vez en un minuto se detiene y avisa. */ private int tropiezos; private long tropezo;
    private void cuida(Tarea t) { if (u == null) return; try { t.con(u); } catch (RuntimeException | LinkageError e) { tropezar(e, false); } }
    private void tropezar(Throwable e, boolean deNuevo) {
        long ya = SystemClock.elapsedRealtime(); if (ya - tropezo > 60_000) tropiezos = 0; tropezo = ya; if (++tropiezos > 3) { fallar(e); return; } android.util.Log.e("Bloques", "tropiezo", e); principal.post(() -> oye.falla(e)); if (prueba != null) { prueba = null; espera.clear(); principal.post(() -> oye.avance(null)); }
        if (!deNuevo) try { u.cancelar(); u.abrirGesto("hoy"); return; } catch (RuntimeException | LinkageError x) { android.util.Log.e("Bloques", "no pude volver a la primera página", x); }
        try { if (motor != null) motor.cerrar(); } catch (RuntimeException x) { android.util.Log.e("Bloques", "al soltar", x); } motor = null; u = null; donde = null; preparar();
    }
    private void poner() { try { motor.superficie(sup, an, al); u.medida(an, al); u.olvidada(); } catch (Exception | LinkageError e) { fallar(e); } }
    /** Ligero dibuja a tres quintos: los píxeles siguen siendo enteros. */ public void escala(float e) { escala = e; principal.post(this::tamano); }
    private void tamano() { int w = vista.getWidth(), a = vista.getHeight(); if (w > 0) vista.getHolder().setFixedSize(Math.round(w * escala), Math.round(a * escala)); }
    /** Prueba por USB: se queda sin gráfica. */ public void perder() { h.post(() -> { if (motor != null) motor.perder(); }); }
    public void redimensionar() { principal.post(this::tamano); }
    /** Todo lo que toca la interfaz pasa por su hilo. Mientras se mide, el dedo no cuenta. */ public void haz(Tarea t) { h.post(() -> { if (u != null && prueba == null) { toque = System.nanoTime(); cuida(t); } }); }
    /** Lo que contesta el juego. La prueba se contesta sola. */ public void responder(boolean si, String razon) { h.post(() -> { if (u != null && prueba == null) cuida(x -> x.respuesta(si, razon)); }); }
    /** Un aviso del juego. Si llega durante la prueba, el último de cada nombre espera a que termine. */ public void avisa(String que, Tarea t) { h.post(() -> { if (u == null) return; if (prueba != null) espera.put(que, t); else cuida(t); }); } private final java.util.Map<String, Tarea> espera = new java.util.LinkedHashMap<>();
    public void suave(Tarea t) { h.post(() -> { if (u != null && prueba == null) cuida(t); }); } public float escala() { return escala; }
    @Override public void surfaceCreated(SurfaceHolder s) { principal.post(this::tamano); }
    @Override public void surfaceChanged(SurfaceHolder s, int f, int w, int a) { Surface x = s.getSurface(); try { x.setFrameRate(60, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT); } catch (RuntimeException e) { /* la tablet decide */ } hz = vista.getDisplay() == null ? 60 : vista.getDisplay().getRefreshRate(); h.post(() -> { sup = x; an = w; al = a; if (motor != null) { if (prueba != null) cortar("Se giró la pantalla."); poner(); } borrar(); }); }
    @Override public void surfaceDestroyed(SurfaceHolder s) { java.util.concurrent.CountDownLatch c = new java.util.concurrent.CountDownLatch(1); if (!h.post(() -> { if (motor != null) motor.sinSuperficie(); sup = null; c.countDown(); })) return; try { c.await(3, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    public void seguir() { h.post(() -> { if (!activo) { activo = true; toque = System.nanoTime(); borrar(); Choreographer.getInstance().postFrameCallback(this); } }); }
    private nexo.ficha.Estado donde; private boolean estreno;
    /** La otra vista toma la pantalla: aquí se anota dónde estaba y se suelta todo, hasta la gráfica. «listo» sabe si había algo que anotar. */
    public void dormir(nexo.ficha.Estado s, java.util.function.Consumer<Boolean> listo) { h.post(() -> {
        activo = false; Choreographer.getInstance().removeFrameCallback(this); if (prueba != null) cortar("Se cambió de vista."); boolean habia = u != null; if (habia) { u.cancelar(); u.dejar(s); } try { if (motor != null) motor.cerrar(); } catch (RuntimeException e) { android.util.Log.e("Bloques", "al soltar", e); } motor = null; u = null; espera.clear(); principal.post(() -> listo.accept(habia)); }); }
    /** Vuelve a armarse en el lugar que dejó la otra vista. Sin lugar, muestra la portada. */
    public void despertar(nexo.ficha.Estado s) { h.post(() -> { donde = s; estreno = true; if (u == null) preparar(); }); }
    public void pausar() { h.post(() -> { activo = false; if (prueba != null) cortar("Se salió de la app."); Choreographer.getInstance().removeFrameCallback(this); }); }
    public void terminar() { h.post(() -> { activo = false; if (motor != null) motor.cerrar(); motor = null; }); hilo.quitSafely(); }
    private PerformanceHintManager.Session ritmoDe;
    /** Le avisa a Android cuánto trabajo hay por cuadro, igual que el libro, para que el procesador no baje el paso justo antes de un cambio. */
    private void marcarRitmo(android.content.Context c) { if (Build.VERSION.SDK_INT < 31 || ritmoDe != null) return; PerformanceHintManager m = c.getSystemService(PerformanceHintManager.class); if (m != null) ritmoDe = m.createHintSession(new int[] {android.os.Process.myTid()}, 9_000_000L); }
    private void borrar() { cuantos = tarde = 0; peor = 0; desde = antes = 0; }

    @Override public void doFrame(long t) {
        if (!activo) return; Choreographer.getInstance().postFrameCallback(this); if (motor == null || sup == null || u == null) return;
        // Si nada cambió, la pantalla se queda como está y la gráfica descansa.
        long n0 = System.nanoTime(), n1 = n0; float dt = antes == 0 ? 1 / 60f : (t - antes) / 1e9f, paso = Math.min(dt, .05f); boolean salio;
        try { if (prueba != null) medir(paso); u.actualizar(paso); n1 = System.nanoTime(); if (!u.hayNuevo()) { saltados++; sobran++; antes = t; ritmo(t); return; } salio = motor.dibujar(u); long n2 = System.nanoTime(); if (ritmoDe != null) ritmoDe.reportActualWorkDuration(Math.max(1, n2 - n0)); if (n2 - n0 > 30_000_000L) android.util.Log.i("Bloques", String.format(Locale.ROOT, "cuadro lento: mover %d ms, dibujar %d ms, %s %s", (n1 - n0) / 1000000, (n2 - n1) / 1000000, u.clase(), u.abierta())); } catch (Exception | LinkageError e) { if (estreno) fallar(e); else tropezar(e, true); return; }
        if (!salio) { u.olvidada(); if (++perdidos > 30) rehacer(); return; } perdidos = intentos = 0; if (estreno) { estreno = false; principal.post(oye::visto); } float ms = dt * 1000; if (antes != 0) { cuantos++; peor = Math.max(peor, ms); if (ms > 1000 / 60f + 3) tarde++; if (prueba != null) anota(ms); } antes = t;
        ritmo(t);
    }
    /** Una vez por segundo dice cuántos cuadros dibujó y cuántos no hicieron falta. */
    private void ritmo(long t) {
        if (desde == 0) { desde = t; cuantos = saltados = 0; } else if (t - desde > 1_000_000_000L) { String s = String.format(Locale.ROOT, "%.0f dibujados, %.0f sin cambios · peor %.0f ms · %d tarde · %.0f Hz · %d mil triángulos", cuantos * 1e9f / (t - desde), saltados * 1e9f / (t - desde), peor, tarde, hz, motor.triangulos() / 1000); principal.post(() -> oye.cuadros(s)); desde = t; cuantos = tarde = saltados = 0; peor = 0; }
    }

    // ---------- la prueba: el mismo recorrido siempre ----------
    private Recorrido prueba; private int tramo, n, tardes, total, totalTardes; private float suma, peorT, sumaTotal; private final int[] cajas = new int[1000]; private long empezo; private final StringBuilder tabla = new StringBuilder(); private String antesDe = "";
    /** El recorrido una vez por todos los libros, tramo por tramo, en menos de cinco minutos. */
    public void probar() { h.post(() -> { if (prueba != null || u == null) return; try { prueba = new Recorrido(rec.texto("recorrido.txt")); } catch (java.io.IOException e) { fallar(e); return; } tramo = 0; total = totalTardes = 0; sumaTotal = 0; tabla.setLength(0); antesDe = oye.ambiente(); if (u.apoyada()) u.reposar(false); prueba.empieza(u); limpiar(); empezo = System.nanoTime(); aviso(); }); }
    public void parar() { h.post(() -> { if (prueba != null) cortar("La detuviste."); }); }
    private int sobran; private void limpiar() { n = tardes = sobran = 0; suma = peorT = 0; java.util.Arrays.fill(cajas, 0); }
    private void aviso() { String s = "Midiendo: " + prueba.nombre(Math.min(tramo, prueba.cuantos() - 1)) + ". No toques la tablet."; principal.post(() -> oye.avance(s)); }
    private void anota(float ms) { n++; total++; suma += ms; sumaTotal += ms; peorT = Math.max(peorT, ms); if (ms > 1000 / 60f + 3) { tardes++; totalTardes++; } cajas[Math.min(cajas.length - 1, (int) (ms * 4))]++; }
    private void fila(String nombre) { if (n < 10) { tabla.append(nombre).append(": casi todo quieto, sin cuadros que medir.\n"); return; } int van = 0, q = 0; while (q < cajas.length - 1 && (van += cajas[q]) < n * .99f) q++; tabla.append(String.format(Locale.ROOT, "%s: %.1f cuadros por segundo, 99 de cada 100 en %.0f ms o menos, el peor %.0f ms, %.1f %% tarde. %d cuadros no hicieron falta.\n   %s\n", nombre, 1000f * n / suma, (q + 1) / 4f, peorT, 100f * tardes / n, sobran, oye.ambiente())); }
    private void medir(float dt) throws java.io.IOException {
        prueba.paso(u, dt); if (prueba.tramo() != tramo) { fila(prueba.nombre(tramo)); limpiar(); tramo = prueba.tramo(); if (prueba.termino()) acabar(""); else aviso(); }
    }
    private void cortar(String motivo) { fila("Hasta el corte"); acabar(motivo + " La prueba quedó incompleta.\n"); }
    private void acabar(String nota) {
        try { prueba.acaba(u); } catch (java.io.IOException e) { fallar(e); } prueba = null; String s = String.format(Locale.ROOT, "Pantalla %d×%d a %.0f Hz. Duró %.0f segundos.\nAntes: %s\nDespués: %s\nEn total: %.1f cuadros por segundo, %.1f %% tarde\n%s%s", an, al, hz, (System.nanoTime() - empezo) / 1e9, antesDe, oye.ambiente(), 1000f * total / Math.max(1, sumaTotal), 100f * totalTardes / Math.max(1, total), nota, tabla);
        java.util.List<Tarea> l = new java.util.ArrayList<>(espera.values()); espera.clear(); for (Tarea t : l) cuida(t); toque = System.nanoTime(); principal.post(() -> { oye.avance(null); oye.medido("Prueba de todos los libros", s); });
    }
}
