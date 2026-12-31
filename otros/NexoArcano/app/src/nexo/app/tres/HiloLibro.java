package nexo.app.tres;

import android.os.*;
import android.view.*;
import java.util.Locale;
import nexo.motor.*;

/** Un solo hilo mueve y dibuja el libro, sea cual sea el motor. Aquí también se cuentan los cuadros. */
public final class HiloLibro implements SurfaceHolder.Callback, Choreographer.FrameCallback {
    public interface Oyente { void cuadros(String motor, int nivel, float fps, float peor, int atrasados, float hz); void medido(String tabla); void falla(Throwable e); void avance(String texto); /** Temperatura, aviso de calor y batería. */ String ambiente(); void girado(long ms, boolean igual); /** En el hilo del libro: recién creado, o después de una demostración. */ void listo(Escena e); /** Ya se ve el primer cuadro después de despertar. */ void visto(); /** Mientras dura una demostración nada se envía ni se guarda. */ void demostrado(String cual, String fila); /** Un libro más del recorrido: la tabla hasta aquí, y si ya terminó. */ void recorrido(String tabla, boolean fin); }
    /** Quien anota por dónde va el libro mientras se abre. */ public interface Rastro { boolean simple(); void empieza(); void grafica(String g); void paso(String p); void vive(); }
    public interface Tarea { void con(Escena e); }
    private final HandlerThread hilo = new HandlerThread("libro", android.os.Process.THREAD_PRIORITY_DISPLAY); private final Handler h; private final Handler principal = new Handler(Looper.getMainLooper()); private final SurfaceView vista; private final Recursos rec; private final Oyente oye; private final Rastro rastro; private int vistos; private long desdeVivo;
    private Escena escena; private Motor3D motor; private Surface sup; private int an, al; private boolean activo; private volatile int nivel = 2; private boolean esperandoMedida;
    private long antes, desde; private volatile long toque; private int cuantos, atrasados; private float peor; private volatile float hz = 60; private int salto;
    private static final float[] ESCALA = {0, .70f, .78f, 1f};

    public HiloLibro(SurfaceView v, Recursos rec, Oyente o, Rastro r) { vista = v; this.rec = rec; oye = o; rastro = r; if (r.simple()) nivel = 1; hilo.start(); h = new Handler(hilo.getLooper()); v.getHolder().addCallback(this); }

    private void preparar() {
        try {
            vistos = 0; rastro.empieza(); if (ritmo == null && !rastro.simple()) marcarRitmo(vista.getContext()); rastro.paso("pintar materiales"); Throwable[] mal = new Throwable[1]; Texturas[] tex = new Texturas[Texturas.CUANTAS]; Thread[] ts = new Thread[Texturas.CUANTAS]; for (int i = 0; i < tex.length; i++) { final int k = i; ts[i] = new Thread(() -> { try { tex[k] = Texturas.crear(k); } catch (Throwable x) { mal[0] = x; } }); ts[i].start(); } for (Thread t : ts) t.join(); if (mal[0] != null) throw new IllegalStateException("no pude pintar los materiales", mal[0]);
            rastro.paso("armar el libro"); escena = new Escena(new Fuente(rec.abrir("letra.txt")), 2600, rec); oye.listo(escena); if (donde != null) escena.tomar(donde); else escena.abrirEn(1.3f); donde = null; motor = new MotorLigero(rec, tex, rastro); aplicarNivel(); if (sup != null) ponerSuperficie(); reiniciarCuenta();
        } catch (Exception | LinkageError | OutOfMemoryError e) { fallar(e); }
    }
    private void fallar(Throwable e) { android.util.Log.e("NexoArcano", "falla del libro", e); principal.post(() -> oye.falla(e)); }

    private void ponerSuperficie() { try { motor.superficie(sup, an, al); } catch (Exception | LinkageError e) { fallar(e); } }
    /** Android puede quitar la gráfica: el libro se arma otra vez en la misma página. Dos intentos; si no, se avisa. */ private int perdidos, intentos;
    private void rehacer() { perdidos = 0; if (++intentos > 2) { intentos = 0; activo = false; fallar(new IllegalStateException("se perdió la gráfica")); return; } sinPruebas(); nexo.ficha.Estado s = new nexo.ficha.Estado(); escena.cancelar(); escena.dejar(s); armarOtraVez(s); }
    private void sinPruebas() { if (midiendo) cortar(); if (paseo != null) finPaseo("La prueba se interrumpió."); if (demo != null) finDemo(); }
    private void armarOtraVez(nexo.ficha.Estado s) { try { if (motor != null) motor.cerrar(); } catch (RuntimeException e) { android.util.Log.e("NexoArcano", "al soltar la gráfica", e); } motor = null; escena = null; giro = 0; giroListo = false; donde = s; preparar(); }
    /** Un error al atender el dedo o al mover la escena nunca cierra la app: se anota, se suelta lo que había en la mano y el libro sigue; si no basta, se arma de nuevo en la portada. A la cuarta vez en un minuto se detiene y avisa. */ private int tropiezos; private long tropezo;
    private void cuida(Tarea t) { if (escena == null) return; try { t.con(escena); } catch (RuntimeException | LinkageError e) { tropezar(e, false); } }
    private void tropezar(Throwable e, boolean deNuevo) {
        long ya = SystemClock.elapsedRealtime(); if (ya - tropezo > 60_000) tropiezos = 0; tropezo = ya; fallar(e); if (++tropiezos > 3) { activo = false; return; }
        if (!deNuevo) try { escena.cancelar(); return; } catch (RuntimeException | LinkageError x) { android.util.Log.e("NexoArcano", "no pude soltar el gesto", x); }
        try { sinPruebas(); } catch (RuntimeException | LinkageError x) { midiendo = false; paseo = null; demo = null; } armarOtraVez(null);
    }
    /** Prueba por USB: se queda sin gráfica, como si Android la hubiera quitado. */ public void perder() { h.post(() -> { if (motor instanceof MotorLigero) ((MotorLigero) motor).perder(); }); }
    private void aplicarNivel() { if (motor == null) return; motor.nivel(nivel); escena.magia.candidatos(new int[] {0, 1100, 2000, 3400}[nivel]); escena.chispas = new int[] {0, 34, 70, 130}[nivel]; }

    /** Sale del modo simple: el libro se arma otra vez, completo y en la misma página. */ public void completo() { h.post(() -> { sinPruebas(); nivel = 2; nexo.ficha.Estado s = null; if (escena != null) { s = new nexo.ficha.Estado(); escena.cancelar(); escena.dejar(s); } armarOtraVez(s); principal.post(this::tamano); }); }
    public boolean ligero() { return nivel == 1; } public void nivel(int n) { h.post(() -> { if (!midiendo) cambiarNivel(n); }); }
    private void cambiarNivel(int n) { nivel = n; ajuste = 1; aplicarNivel(); principal.post(this::tamano); reiniciarCuenta(); }
    private void tamano() { int w = vista.getWidth(), al = vista.getHeight(); float k = ESCALA[nivel] * (conPaginas && nivel > 1 ? Math.min(.86f, ajuste) : ajuste); if (w > 0) vista.getHolder().setFixedSize(Math.round(w * k) & ~1, Math.round(al * k) & ~1); }
    /** Si la gráfica queda apenas pasada y pierde uno o dos cuadros por segundo durante cuatro seguidos, el dibujo se achica un poco. Vuelve al cambiar de nivel o al abrir la app. */ private volatile float ajuste = 1; private int aprieta; private long trabajo;
    private void afloja(int tarde, int van) { if (nivel < 2 || midiendo || conPaginas || van < 50) { aprieta = 0; return; } boolean grafica = trabajo / Math.max(1, van) < 12_000_000L; if (tarde == 0 || tarde > 8 || !grafica) { aprieta = Math.max(0, aprieta - 1); return; } if (++aprieta < 4 || ajuste < .87f) return; aprieta = 0; ajuste -= .07f; principal.post(this::tamano); }
    /** Con una página del juego encima hay otra capa que mezclar: el libro de atrás se dibuja un poco más chico y sigue a sesenta. */ private volatile boolean conPaginas; public void paginas(boolean si) { if (conPaginas != si) { conPaginas = si; tamano(); } }
    public void redimensionar() { principal.post(this::tamano); }
    /** Todo lo que toca el libro pasa por su hilo. */
    /** Alguien toca lo que está encima del libro: tampoco descansa. */ public void toco() { toque = System.nanoTime(); }
    public void haz(Tarea t) { h.post(() -> { if (escena != null && !midiendo && demo == null && paseo == null) { toque = System.nanoTime(); cuida(t); } }); }
    public void suave(Tarea t) { h.post(() -> { if (paseo != null) tarde.add(t); else if (escena != null && !midiendo) cuida(t); }); }
    /** Lo que manda el juego o cambia el lector: si hay una prueba de libros en marcha, espera a que termine. */
    public void dato(Tarea t) { h.post(() -> { if (paseo != null) tarde.add(t); else haz(t); }); } private final java.util.List<Tarea> tarde = new java.util.ArrayList<>();

    @Override public void surfaceCreated(SurfaceHolder s) { principal.post(this::tamano); }
    @Override public void surfaceChanged(SurfaceHolder s, int f, int w, int alto) { Surface x = s.getSurface(); if (!rastro.simple()) try { x.setFrameRate(60, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT); } catch (RuntimeException e) { /* la tablet decide */ } hz = vista.getDisplay() == null ? 60 : vista.getDisplay().getRefreshRate(); h.post(() -> { sup = x; an = w; al = alto; if (motor != null) ponerSuperficie(); reiniciarCuenta(); if (giro != 0) giroListo = true; }); }
    // ---------- giro: cuánto tarda en verse de nuevo y si todo sigue en su lugar ----------
    private volatile long giro; private boolean giroListo; private String giroAntes;
    public void vaAGirar() { long t = System.nanoTime(); h.post(() -> { if (escena == null) return; escena.cancelar(); giroAntes = escena.huella(); giroListo = false; giro = t; }); }
    @Override public void surfaceDestroyed(SurfaceHolder s) { java.util.concurrent.CountDownLatch c = new java.util.concurrent.CountDownLatch(1); if (!h.post(() -> { if (motor != null) motor.sinSuperficie(); sup = null; c.countDown(); })) return; try { c.await(3, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }

    /** El libro se arma la primera vez que se muestra: si la persona usa Bloques, no gasta memoria. */
    public void seguir() { h.post(() -> { if (escena == null) preparar(); if (!activo) { activo = true; antes = 0; toque = System.nanoTime(); reiniciarCuenta(); Choreographer.getInstance().postFrameCallback(this); } }); }
    private nexo.ficha.Estado donde; private boolean estreno;
    /** La otra vista toma la pantalla: aquí se anota dónde estaba y se suelta todo, hasta la gráfica. «listo» sabe si había algo que anotar. */
    public void dormir(nexo.ficha.Estado s, java.util.function.Consumer<Boolean> listo) { h.post(() -> {
        activo = false; Choreographer.getInstance().removeFrameCallback(this); if (midiendo) cortar(); if (paseo != null) finPaseo("La prueba se interrumpió."); boolean habia = escena != null; if (habia) { escena.cancelar(); escena.dejar(s); } try { if (motor != null) motor.cerrar(); } catch (RuntimeException e) { android.util.Log.e("NexoArcano", "al soltar el libro", e); } motor = null; escena = null; demo = null; tanteo = null; giro = 0; giroListo = false; principal.post(() -> listo.accept(habia)); }); }
    /** Vuelve a armarse en el lugar que dejó la otra vista. Sin lugar, se abre como la primera vez. */
    public void despertar(nexo.ficha.Estado s) { h.post(() -> { donde = s; estreno = true; if (escena == null) preparar(); }); }
    public void pausar() { h.post(() -> { activo = false; if (midiendo) cortar(); if (paseo != null) finPaseo("La prueba se interrumpió."); Choreographer.getInstance().removeFrameCallback(this); }); }
    public void terminar() { h.post(() -> { activo = false; if (motor != null) motor.cerrar(); motor = null; }); hilo.quitSafely(); }

    private PerformanceHintManager.Session ritmo;
    /** Le avisa a Android cuánto trabajo hay por cuadro, para que el procesador no baje el paso entre hojas. */
    private void marcarRitmo(android.content.Context c) { if (Build.VERSION.SDK_INT < 31) return; PerformanceHintManager m = c.getSystemService(PerformanceHintManager.class); if (m != null) try { ritmo = m.createHintSession(new int[] {android.os.Process.myTid()}, 9_000_000L); } catch (RuntimeException e) { ritmo = null; /* el teléfono decide solo */ } }
    private void reiniciarCuenta() { cuantos = atrasados = 0; peor = 0; desde = 0; antes = 0; }

    @Override public void doFrame(long t) {
        if (!activo) return; Choreographer.getInstance().postFrameCallback(this); if (motor == null || sup == null || escena == null) return; if (tapado && !midiendo && demo == null && paseo == null) { antes = 0; giro = 0; giroListo = false; return; } // el estante lo cubre: no se dibuja lo que nadie ve
        boolean quieto = !midiendo && demo == null && paseo == null && t - toque > 25_000_000_000L; // nadie la toca hace rato: baja a 30 cuadros y descansa
        if (quieto && ++salto % Math.max(1, Math.round(hz / 30)) != 0) return;
        float dt = antes == 0 ? 1 / 60f : (t - antes) / 1e9f; if (tanteo != null) tanteado(t); if (paseo != null) try { pasear(Math.min(dt, .05f)); } catch (RuntimeException e) { android.util.Log.e("NexoArcano", "la prueba de los libros falló", e); finPaseo("La prueba falló en este libro."); } else if (midiendo) guion(t); else if (demo != null && !demo.paso(escena, Math.min(dt, .05f), (float) an / Math.max(1, al))) finDemo();
        long c0 = System.nanoTime(); try { escena.actualizar(dt); } catch (RuntimeException | LinkageError e) { tropezar(e, true); return; } long c1 = System.nanoTime(); boolean salio; try { salio = motor.dibujar(escena, t); } catch (RuntimeException | OutOfMemoryError e) { if (paseo != null) finPaseo("El dibujo falló en este libro."); fallar(e); activo = false; return; }
        trabajo += System.nanoTime() - c0 - motor.espera(); if (cuenta(t)) { long c2 = System.nanoTime(), e = motor.espera(); tMueve += c1 - c0; tDibuja += c2 - c1 - e; tEspera += e; pMueve = Math.max(pMueve, c1 - c0); pDibuja = Math.max(pDibuja, c2 - c1 - e); tN++; }
        if (antes != 0 && salio) { float ms = dt * 1000; cuantos++; peor = Math.max(peor, ms); if (ms > 1000 / 60f + 3) atrasados++; if (cuenta(t)) { mN++; mSuma += ms; if (ms > 1000 / 60f + 3) { mTarde++; } mCajas[Math.min(mCajas.length - 1, (int) (ms * 4))]++; } }
        if (ritmo != null) try { ritmo.reportActualWorkDuration(Math.max(1, System.nanoTime() - c0)); } catch (RuntimeException e) { ritmo = null; }
        if (salio && vistos >= 0) { if (vistos++ == 0) desdeVivo = t; else if (vistos > 30 && t - desdeVivo > 3 * S) { vistos = -1; rastro.vive(); } }
        if (!salio) { if (++perdidos > 30) { rehacer(); return; } } else perdidos = intentos = 0; if (salio && estreno) { estreno = false; principal.post(oye::visto); } if (salio) antes = t; if (salio && giroListo) { long ms = (System.nanoTime() - giro) / 1_000_000L; boolean igual = escena.huella().equals(giroAntes); giro = 0; giroListo = false; principal.post(() -> oye.girado(ms, igual)); } if (desde == 0) { desde = t; cuantos = 0; return; }
        if (t - desde > 1_000_000_000L) { float f = cuantos * 1e9f / (t - desde), p = peor; int at = atrasados, n = nivel; String m = motor.nombre(); float r = hz; principal.post(() -> oye.cuadros(m, n, f, p, at, r)); afloja(atrasados, cuantos); trabajo = 0; desde = t; cuantos = atrasados = 0; peor = 0; }
    }

    // ---------- pruebas de fluidez: siempre la misma escena y los mismos movimientos ----------
    private static final long S = 1_000_000_000L; private static final int MINUTOS = 5;
    private volatile boolean midiendo; private boolean larga, mDedo; private int mCaso, mNivel, mN, mTarde; private float mSuma, mBrasa; private final int[] mCajas = new int[1000]; private long calienta, termina, mHoja; private final StringBuilder tabla = new StringBuilder();
    /** Corta: el nivel ligero una vez y el medio tres veces, un minuto en total. Larga: cinco minutos seguidos en nivel medio. */
    public void medir(boolean esLarga) { h.post(() -> {
        if (midiendo || paseo != null || escena == null) return; midiendo = true; larga = esLarga; mCaso = -1; mNivel = nivel; mBrasa = escena.brasa; escena.brasa = .75f; escena.inclinaX = escena.inclinaY = 0; tabla.setLength(0); escena.cancelar(); escena.abrir(true); escena.vuelta = true; escena.saltar(Escena.PORTADA); siguiente(System.nanoTime()); }); }
    private Guion demo; private String demoCual;
    /** Juega sola una dinámica: sirve para medirla y para grabar su video. No envía ni guarda nada. */
    public void demostrar(String cual) { h.post(() -> { if (midiendo || demo != null || paseo != null || escena == null) return; demoCual = cual; escena.avisos = new Escena.Avisos() { public void pedir(String c, byte[] d) { h.postDelayed(() -> { if (escena != null) escena.respuesta(true, ""); }, 450); } public void guardar(String n, byte[] d) { } }; escena.olvidar(); escena.abrir(true); borrarCuenta(); calienta = System.nanoTime() + S; demo = new Guion(cual); }); }
    private void finDemo() { reparto(demoCual); demo = null; int van = 0, q = 0; while (q < mCajas.length - 1 && (van += mCajas[q]) < mN * .99f) q++; String f = String.format(Locale.ROOT, "%s;%.1f;%.1f;%.1f;%s", demoCual, 1000f * mN / Math.max(1, mSuma), (q + 1) / 4f, 100f * mTarde / Math.max(1, mN), oye.ambiente()); toque = System.nanoTime(); escena.olvidar(); oye.listo(escena); principal.post(() -> oye.demostrado(demoCual, f)); }
    public void parar() { h.post(() -> { if (midiendo) cortar(); if (paseo != null) finPaseo("La detuviste tú."); }); }
    public boolean midiendo() { return midiendo || paseo != null; } /** Verdadero mientras el estante tapa el libro: así el libro descansa. */ public volatile boolean tapado;
    private boolean cuenta(long t) { return paseo != null ? paseo.mide() : (midiendo || demo != null || tanteo != null) && t > calienta; }
    // ---------- la prueba de todos los libros, uno por uno ----------
    private volatile Recorrido paseo; private int pVa; private nexo.ficha.Estado pDonde; private final StringBuilder pTabla = new StringBuilder(); private float pX, pY; private long pDesde;
    /** Recorre todos los libros sin que nadie toque nada: hojas y gesto de cada uno. Cada libro queda anotado apenas termina. */
    public void recorrer(Runnable no) { h.post(() -> { if (midiendo || demo != null || paseo != null || escena == null) { principal.post(no); return; } pNivel = nivel; pDonde = new nexo.ficha.Estado(); escena.dejar(pDonde); pTabla.setLength(0); pVa = 0; pX = escena.inclinaX; pY = escena.inclinaY; escena.inclinaX = escena.inclinaY = 0; Recorrido r = new Recorrido(escena.clases()); escena.avisos = new Escena.Avisos() { public void pedir(String c, byte[] d) { r.pidio(); h.postDelayed(() -> { if (escena != null) escena.respuesta(true, ""); }, 450); } public void guardar(String n, byte[] d) { } }; escena.olvidar(); if (nivel != 2) cambiarNivel(2); borrarCuenta(); pDesde = System.nanoTime(); paseo = r; decirVa(); }); }
    private int pNivel; private void decirVa() { Recorrido r = paseo; String s = "Libro " + (r.va() + 1) + " de " + r.cuantos() + ". No toques la tablet. Vuelve atrás para detenerla."; principal.post(() -> oye.avance(s)); }
    private void pasear(float dt) {
        toque = System.nanoTime(); String antes = paseo.libro(); boolean sigue = paseo.paso(escena, dt, (float) an / Math.max(1, al)); if (sigue && paseo.va() == pVa) return; anotarLibro(antes); borrarCuenta(); pVa = paseo.va(); if (!sigue) { finPaseo(null); return; } String t = pTabla.toString(); principal.post(() -> oye.recorrido(t, false)); if (caliente()) { finPaseo("La tablet avisó que está muy caliente: paré para cuidarla."); return; } decirVa();
    }
    /** Android avisa el calor de 0 a 6; desde 3 ya es fuerte. */ private boolean caliente() { String[] p = oye.ambiente().split(";"); return p.length > 1 && Integer.parseInt(p[1]) >= 3; }
    private void anotarLibro(String id) { if (mN < 30) return; int van = 0, q = 0; while (q < mCajas.length - 1 && (van += mCajas[q]) < mN * .99f) q++; pTabla.append(String.format(Locale.ROOT, "%s;%.1f;%.1f;%.1f;%s\n", id, 1000f * mN / Math.max(1, mSuma), (q + 1) / 4f, 100f * mTarde / mN, oye.ambiente())); }
    private void finPaseo(String porque) { Recorrido r = paseo; if (r == null) return; if (porque != null) { anotarLibro(r.libro()); pTabla.append(porque).append('\n'); } pTabla.append(String.format(Locale.ROOT, "Duró %.1f minutos. Gestos que llegaron al final: %d de %d.\n", (System.nanoTime() - pDesde) / 60e9, r.pedidos, r.cuantos())); r.suelta(escena); paseo = null; borrarCuenta(); toque = System.nanoTime(); escena.inclinaX = pX; escena.inclinaY = pY; escena.olvidar(); if (pNivel != nivel) cambiarNivel(pNivel); oye.listo(escena); escena.tomar(pDonde); for (Tarea x : tarde) x.con(escena); tarde.clear(); String t = pTabla.toString(); principal.post(() -> { oye.avance(null); oye.recorrido(t, true); }); }
    private void anotar() {
        if (mN < 30) return; reparto("prueba"); int van = 0, q = 0; while (q < mCajas.length - 1 && (van += mCajas[q]) < mN * .99f) q++;
        String f = String.format(Locale.ROOT, "%s;%s;%.1f;%.1f;%.1f;%s\n", motor.nombre(), larga ? "min " + (mCaso + 1) : "nivel " + nivel, 1000f * mN / mSuma, (q + 1) / 4f, 100f * mTarde / mN, oye.ambiente()); tabla.append(f);
    }
    private long tMueve, tDibuja, tEspera, pMueve, pDibuja; private int tN;
    /** En qué se va el tiempo de cada cuadro, en milésimas: mover, dibujar y esperar a la pantalla. Solo va al registro. */
    /** Prueba de taller: la misma escena, apagando una cosa por vez. */
    private int[] tanteo; private int tCaso; public void tantear(int[] casos) { h.post(() -> { if (midiendo || demo != null || escena == null) return; tanteo = casos; tCaso = 0; toque = System.nanoTime(); escena.abrir(true); nexo.motor.MotorPropio.quita = casos[0]; borrarCuenta(); calienta = toque + S / 2; termina = toque + 7 * S; }); }
    private void tanteado(long t) { toque = t; if (t < termina) return; reparto("quita " + tanteo[tCaso] + String.format(Locale.ROOT, ": %.1f cuadros, %.1f %% atrasados", 1000f * mN / Math.max(1, mSuma), 100f * mTarde / Math.max(1, mN))); borrarCuenta(); calienta = t + S / 2; termina = t + 7 * S; if (++tCaso == tanteo.length) { tanteo = null; nexo.motor.MotorPropio.quita = 0; } else nexo.motor.MotorPropio.quita = tanteo[tCaso]; }
    private void reparto(String que) { double n = Math.max(1, tN) * 1e6; android.util.Log.i("NexoArcano", String.format(Locale.ROOT, "Reparto %s: mover %.1f (peor %.1f), dibujar %.1f (peor %.1f), esperar %.1f", que, tMueve / n, pMueve / 1e6, tDibuja / n, pDibuja / 1e6, tEspera / n)); }
    private void borrarCuenta() { tMueve = tDibuja = tEspera = pMueve = pDibuja = 0; tN = 0; mN = mTarde = 0; mSuma = 0; java.util.Arrays.fill(mCajas, 0); }
    private void soltarDedo() { if (mDedo) { escena.dedoArriba(); mDedo = false; } }
    private void siguiente(long t) {
        if (mCaso >= 0) anotar(); mCaso++; borrarCuenta(); if (mCaso == (larga ? MINUTOS : 4)) { acabar(tabla.toString()); return; }
        if (larga) {
            if (mCaso == 0) { soltarDedo(); cambiarNivel(2); mHoja = t + 2 * S; calienta = t + 3 * S; termina = t + 63 * S; } else { calienta = t; termina = t + 60 * S; }
            int k = mCaso + 1; principal.post(() -> oye.avance("Midiendo: minuto " + k + " de " + MINUTOS + ". No toques la tablet."));
        } else { soltarDedo(); cambiarNivel(mCaso == 0 ? 1 : 2); calienta = t + 2 * S; termina = t + 14 * S; mHoja = calienta + S / 3; }
    }
    private void cortar() { soltarDedo(); anotar(); acabar(tabla + "La prueba se interrumpió.\n"); }
    private void acabar(String s) { midiendo = false; escena.vuelta = false; escena.brasa = mBrasa; toque = System.nanoTime(); cambiarNivel(mNivel); principal.post(() -> { oye.avance(null); oye.medido(s); }); }
    private void guion(long t) {
        if (t > termina) { siguiente(t); if (!midiendo) return; } float asp = (float) an / Math.max(1, al), s = (t - mHoja) / 1e9f; if (s < 0) return; s %= 2.2f; // cada 2,2 s pasa una hoja, como lo haría un dedo
        if (s < .5f) { float[] d = escena.enPantalla(16.4f - s * 56, 2.4f, 2, asp); if (!mDedo) { escena.mirarPagina(1); escena.dedoAbajo(d[0], d[1], asp); mDedo = true; } else escena.dedoMueve(d[0], d[1], asp); } else soltarDedo();
    }
}
