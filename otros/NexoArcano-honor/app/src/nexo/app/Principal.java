package nexo.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.*;
import android.hardware.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import app.nexoarcano.R;
import nexo.app.tres.HiloLibro;
import nexo.motor.Escena;
import nexo.red.*;

/** La pantalla es el libro: sus cintas y los objetos de la tapa son los controles, acostada o parada. */
public final class Principal extends Activity implements EnlaceTablet.Oyente, HiloLibro.Oyente, TecladoBluetooth.Oyente, SensorEventListener {
    static final String VERSION = "0.4.8";
    static final String FRASE = "¡El ñandú comió piñones, qué güeno! ÁÉÍÓÚÜÑ ¿áéíóúüñ?";
    private final Handler ui = new Handler(Looper.getMainLooper()); private final ExecutorService envios = Executors.newSingleThreadExecutor(); private final BlockingQueue<String> codigo = new ArrayBlockingQueue<>(1); private final Map<Integer, Long> salidas = new ConcurrentHashMap<>();
    private FrameLayout raiz; private SurfaceView vista; private HiloLibro libro; private EnlaceTablet enlace; private TecladoBluetooth azul; private SensorManager sensores; private WifiManager.WifiLock radio; private WifiManager.MulticastLock difusion;
    private static final String[] NOMBRES = {"Hoy", "Páginas", "Árbol", "Misiones", "Crónica", "Ajustes", "Guía", "Misión", "Dibujar", "Accesos", "PC", "Apoyar"};
    private TextView cuadros, aviso, redEstado, redResultado, azulEstado, tabla; private View panel; private ScrollView pPC, pFluidez, pGuia; private LinearLayout marcador, conocidos; private final StringBuilder cifras = new StringBuilder(); private TextView muestraCodigo; private final TextView[] bNivel = new TextView[4];
    private Informe informe; private Broche broche; private TextView progreso, bMedir, tLibro; private EstanteVista estante; private boolean apoyada; private int giros, atras; private long giroPeor, pideSalir; private boolean giroBien = true;
    private volatile boolean conectada; private final java.util.concurrent.atomic.AtomicInteger numero = new java.util.concurrent.atomic.AtomicInteger(1); private float asp = 1.66f; private final Runnable borrarAviso = () -> aviso.animate().alpha(0).setDuration(400);

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); File carpeta = getExternalFilesDir(null); informe = new Informe(carpeta != null ? carpeta : getFilesDir()); Piedra.letra = getResources().getFont(R.font.jersey); rapida(); armar(); entera();
        libro = new HiloLibro(vista, n -> getAssets().open(n), this); azul = new TecladoBluetooth(this, this); sensores = getSystemService(SensorManager.class);
        WifiManager w = getApplicationContext().getSystemService(WifiManager.class); radio = w.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "nexo"); radio.setReferenceCounted(false); difusion = w.createMulticastLock("nexo"); difusion.setReferenceCounted(false);
        try { ClavesArchivo c = new ClavesArchivo(new File(getFilesDir(), "vinculos.properties")); enlace = new EnlaceTablet(c.id(), Build.MODEL, c, this); descarga = new Descarga(new File(getFilesDir(), "version"), Instalador.codigo(this), m -> enlace.enviar(m), novedad); } catch (IOException e) { decir("No pude leer los vínculos: " + e.getMessage()); }
        try { existen.addAll(nexo.ficha.Ficha.lista(((nexo.motor.Recursos) n -> getAssets().open(n)).texto(nexo.motor.Recursos.LISTA))); } catch (IOException e) { decir("No pude leer la lista de libros."); }
        enCubos = memoria().getBoolean("bloques", false); if (enCubos) { recuerda(false); despierta(null); }
    }
    /** Por ahora la meta es 60 cuadros parejos: 120 queda para después. */
    private void rapida() { Display d = getDisplay(); if (d == null) return; Display.Mode ya = d.getMode(), mejor = ya; for (Display.Mode m : d.getSupportedModes()) if (m.getPhysicalWidth() == ya.getPhysicalWidth() && Math.abs(m.getRefreshRate() - 60) < Math.abs(mejor.getRefreshRate() - 60)) mejor = m; WindowManager.LayoutParams p = getWindow().getAttributes(); p.preferredDisplayModeId = mejor.getModeId(); p.rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_JUMPCUT; getWindow().setAttributes(p); }
    private void entera() { getWindow().setDecorFitsSystemWindows(false); WindowInsetsController c = getWindow().getInsetsController(); if (c != null) { c.hide(WindowInsets.Type.systemBars()); c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); } }
    @Override public void onWindowFocusChanged(boolean si) { super.onWindowFocusChanged(si); if (si) entera(); else if (azul != null) azul.soltar(); }

    @Override protected void onResume() { super.onResume(); Instalador.oyente = t -> ui.post(() -> { ofrecer(otraVez(), t); decir(t); }); if (faltaPermiso) { faltaPermiso = false; if (getPackageManager().canRequestPackageInstalls()) instalar(); else ofrecer(otraVez(), "Falta ese permiso para poder instalarla."); } visible = true; if (!cambiando) { if (enCubos) cubos.seguir(); else libro.seguir(); } radio.acquire(); difusion.acquire(); if (enlace != null) enlace.iniciar(); Sensor s = sensores.getDefaultSensor(Sensor.TYPE_GRAVITY); if (s != null) sensores.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME); Sensor l = sensores.getDefaultSensor(Sensor.TYPE_LIGHT); if (l != null) sensores.registerListener(this, l, SensorManager.SENSOR_DELAY_NORMAL); }
    /** Permite iniciar las pruebas desde el PC, por USB. */
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); String p = i.getStringExtra("prueba"); if (p == null) return; if (p.equals("corta") || p.equals("larga")) medir(p.equals("larga")); else if (p.startsWith("demo-")) { mostrar(null); libro.demostrar(p.substring(5)); } else if (p.startsWith("libro-")) vestir(p.substring(6)); else if (p.startsWith("tanteo-")) { String[] n = p.substring(7).split("-"); int[] v = new int[n.length]; for (int k = 0; k < v.length; k++) v[k] = Integer.parseInt(n[k]); libro.tantear(v); } else if (p.startsWith("pliego-")) { int k = Integer.parseInt(p.substring(7)); libro.haz(s -> s.saltar(k)); } else if (p.equals("libros")) recorrer(); else if (p.equals("estante")) abrirEstante(); else if (p.equals("bluetooth")) { mostrar(pPC); activarAzul(); } else if (p.equals("apoyar")) apoyar(true); else if (p.equals("girar")) girarSola(8); }
    /** Prueba por USB: la app se gira sola ocho veces y al final vuelve a obedecer a la tablet. */
    private void girarSola(int quedan) { setRequestedOrientation(quedan == 0 ? ActivityInfo.SCREEN_ORIENTATION_FULL_USER : quedan % 2 == 0 ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE); if (quedan > 0) ui.postDelayed(() -> girarSola(quedan - 1), 3000); }
    @Override protected void onPause() { visible = false; sensores.unregisterListener(this); azul.soltar(); libro.pausar(); if (cubos != null) cubos.pausar(); if (enlace != null) { EnlaceTablet e = enlace; envios.execute(e::detener); } radio.release(); difusion.release(); super.onPause(); }
    @Override protected void onDestroy() { Instalador.oyente = null; if (estante != null) estante.terminar(); azul.cerrar(); libro.terminar(); if (cubos != null) cubos.terminar(); envios.shutdown(); super.onDestroy(); }
    @SuppressLint("GestureBackNavigation") @Override public void onBackPressed() {
        long t = SystemClock.uptimeMillis(); if (libro.midiendo()) { libro.parar(); return; } if (estante != null && estante.abierto()) { guardarEstante(); return; } if (panel != null) { mostrar(null); return; }
        if (cambiando) return; if (enCubos) { if (midiendoCubos) cubos.parar(); else cubos.atras(this::salir); return; }
        if (t - toqueLibro < 900) { atras++; informe.pon("Gesto atrás al hojear", atras + " veces. Se ignoró."); return; } // vino de pasar una hoja
        if (apoyada) return; salir();
    }
    private void salir() { long t = SystemClock.uptimeMillis(); if (t - pideSalir < 2500) moveTaskToBack(true); else { pideSalir = t; decir("Vuelve atrás otra vez para salir."); } }
    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (libro != null) libro.vaAGirar(); }
    /** Mientras se ve el libro, los bordes son suyos: Android no toma el roce como «atrás». Con un panel abierto, sí. */
    private void bordes() { vista.setSystemGestureExclusionRects(panel == null ? Collections.singletonList(new android.graphics.Rect(0, 0, vista.getWidth(), vista.getHeight())) : Collections.emptyList()); }
    private void apoyar(boolean si) { if (si) { guardarEstante(); mostrar(null); } apoyada = si; broche.setVisibility(si ? View.VISIBLE : View.GONE); if (si) { broche.mostrar(); libro.haz(Escena::cancelar); } setRequestedOrientation(si ? ActivityInfo.SCREEN_ORIENTATION_LOCKED : ActivityInfo.SCREEN_ORIENTATION_FULL_USER); libro.suave(s -> { s.conNombres = !si; s.apoyada = si; }); if (!si) decir("El libro despierta."); }

    // ---------- la otra vista: Bloques ----------
    private Cubos cubos; private volatile boolean enCubos, malaAhora; private volatile float brasaAhora = .75f; private boolean midiendoCubos, cambiando, visible; private String textoPC;
    /** Lo que pasa de una vista a la otra: clase, página y el signo que aún no se graba. */ private final nexo.ficha.Estado lugar = new nexo.ficha.Estado(); private ImageView tapadera; private final Runnable destapar = this::destapar;
    /** Cambia de vista. Nunca hay dos armadas: la que se va anota dónde estaba y suelta todo, y recién entonces se arma la otra. Mientras tanto se ve una foto de la que se fue. */
    private void interfaz(boolean bloques) {
        guardarEstante(); mostrar(null); if (cambiando || bloques == enCubos) return; if (espera != 0) { ui.postDelayed(() -> interfaz(bloques), 150); return; } // el juego está por contestar
        cambiando = true; recuerda(false); fotografiar(bloques ? vista : cubos, () -> { enCubos = bloques; java.util.function.Consumer<Boolean> sigue = habia -> { if (!isDestroyed()) despierta(habia ? lugar : null); }; if (bloques) libro.dormir(lugar, sigue); else cubos.dormir(lugar, sigue); });
    }
    /** Con qué vista se abre la app. Bloques se anota recién cuando ya se vio: si no logra abrirse, la próxima vez se abre el libro. */ private void recuerda(boolean bloques) { memoria().edit().putBoolean("bloques", bloques).apply(); }
    /** Bloques no llegó a verse: se vuelve al libro, en el mismo lugar. */
    private void vuelveAlLibro() { if (cambiando || !enCubos || isDestroyed()) return; cambiando = true; recuerda(false); boolean traia = deOtra; enCubos = false; cubos.dormir(lugar, habia -> { if (!isDestroyed()) despierta(habia || traia ? lugar : null); }); } private boolean deOtra;
    /** Arma la vista que toca y la muestra. La clase guardada manda: pudo cambiarla el juego mientras tanto. */
    private void despierta(nexo.ficha.Estado s) {
        String id = casa.clase(); deOtra = s != null; if (s != null) s.clase = id;
        if (enCubos) { if (cubos == null) { cubos = new Cubos(this, casa); raiz.addView(cubos, 1, new FrameLayout.LayoutParams(-1, -1)); } vista.setVisibility(View.GONE); cubos.setVisibility(View.VISIBLE); cubos.despertar(s); cubos.brasa(brasaAhora); cubos.mala(malaAhora); if (textoPC != null) cubos.estadoPC(textoPC); if (visible) cubos.seguir(); }
        else { if (cubos != null) cubos.setVisibility(View.GONE); vista.setVisibility(View.VISIBLE); libro.despertar(s); marcarClase(id); if (visible) libro.seguir(); }
        cambiando = false; if (tapadera != null) ui.postDelayed(destapar, 6000);
    }
    /** Una foto a media escala de lo que se ve, puesta encima de las vistas y debajo de los avisos. Si Android no la da, se cambia igual. */
    private void fotografiar(SurfaceView de, Runnable sigue) {
        boolean[] ya = {false}; int w = de.getWidth() / 2, h = de.getHeight() / 2; Runnable una = () -> { if (!ya[0]) { ya[0] = true; sigue.run(); } }; if (w < 1 || h < 1 || !de.getHolder().getSurface().isValid()) { una.run(); return; }
        try { android.graphics.Bitmap f = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); PixelCopy.request(de, f, r -> { if (ya[0]) return; if (r == PixelCopy.SUCCESS) { quitarTapa(); tapadera = new ImageView(this); tapadera.setScaleType(ImageView.ScaleType.FIT_XY); tapadera.setImageBitmap(f); tapadera.setOnTouchListener((v, e) -> true); raiz.addView(tapadera, raiz.indexOfChild(cuadros), new FrameLayout.LayoutParams(-1, -1)); tapadera.post(una); } else una.run(); }, ui); ui.postDelayed(una, 500); } catch (IllegalArgumentException | OutOfMemoryError e) { una.run(); }
    }
    private void quitarTapa() { ui.removeCallbacks(destapar); if (tapadera != null) { raiz.removeView(tapadera); tapadera = null; } }
    private void destapar() { ui.removeCallbacks(destapar); ImageView t = tapadera; if (t == null || cambiando) return; tapadera = null; t.setOnTouchListener(null); t.animate().alpha(0).setDuration(180).withEndAction(() -> raiz.removeView(t)); }
    @Override public void visto() { destapar(); }
    private void alPC(String t) { textoPC = t; if (cubos != null) cubos.estadoPC(t); }
    private final Cubos.Casa casa = new Cubos.Casa() {
        @Override public void pedir(String c, byte[] d) { Principal.this.pedir(c, d); } @Override public void guardar(String n, byte[] d) { Principal.this.guardar(n, d); } @Override public void visto() { if (enCubos && !cambiando) recuerda(true); destapar(); } @Override public void noAbre() { vuelveAlLibro(); } @Override public String clase() { return nexo.motor.Aspecto.completo(memoria().getString("clase", "inicial")); }
        @Override public byte[] leer(String n) { byte[] ya = dibujos.get(n); if (ya != null) return ya.clone(); File f = new File(getFilesDir(), n); if (!f.isFile() || f.length() != 1024) return null; try (DataInputStream e = new DataInputStream(new FileInputStream(f))) { byte[] d = new byte[1024]; e.readFully(d); return d; } catch (IOException e) { return null; } }
        @Override public int ajuste(String n, int si) { return memoria().getInt("bloques-" + n, si); }
        @Override public void guardaAjuste(String n, int v) {
            if (n.equals("apoyada")) { setRequestedOrientation(v == 1 ? ActivityInfo.SCREEN_ORIENTATION_LOCKED : ActivityInfo.SCREEN_ORIENTATION_FULL_USER); return; } memoria().edit().putInt("bloques-" + n, v).apply(); if (n.equals("luz")) { modoLuz = v; alumbrar(); } else if (n.equals("cuadros")) cuadros.setVisibility(v == 1 ? View.VISIBLE : View.GONE);
        }
        @Override public void enlace(String q, String d) {
            switch (q) { case "clase": memoria().edit().putString("clase", d).apply(); break; case "interfaz": interfaz(false); break; case "version": mostrar(pFluidez); actualizar(); break; case "prueba": cubos.probar(); break; case "compartir": compartir(); break;
                case "vincular": if (enlace != null) enlace.vincular(true); alPC("Buscando el PC. El código aparecerá en el televisor."); break; case "codigo": codigo.offer(d); break; case "frase": enviarTexto(FRASE); break; case "bluetooth": activarAzul(); break; case "visible": visible(); break; case "teclado": azul.espana = d.equals("españa"); break;
                case "mueve": { String[] n = d.split(","); azul.mouse(0, Integer.parseInt(n[0]), Integer.parseInt(n[1]), 0); break; } case "toca": azul.mouse(1, 0, 0, 0); azul.mouse(0, 0, 0, 0); break; default: }
        }
        @Override public void cuadros(String t) { cuadros.setText(t); } @Override public void medido(String n, String t) { informe.pon("Bloques: " + n, t); decir("Listo. Los resultados están en «Compartir resultados»."); }
        @Override public void avance(String t) { midiendoCubos = t != null; progreso.setVisibility(t == null ? View.GONE : View.VISIBLE); if (t != null) progreso.setText(t); } @Override public void falla(String q) { decir("Algo falló en Bloques: " + q); } @Override public String ambiente() { return Principal.this.ambiente(); }
    };


    // ---------- pantalla ----------
    private int dp(float v) { return Piedra.dp(this, v); }
    private TextView boton(String t, Runnable r) { return Piedra.boton(this, t, r); }
    private static final int NADA = -2;
    private void lugar(View v, int ancho, int gravedad, int margen) { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ancho, NADA, gravedad); p.setMargins(margen, margen, margen, margen); raiz.addView(v, p); }

    private void armar() {
        raiz = new FrameLayout(this); vista = new SurfaceView(this); raiz.addView(vista, new FrameLayout.LayoutParams(-1, -1)); vista.setOnTouchListener((v, e) -> tocar(e)); vista.addOnLayoutChangeListener((v, a, b, c, d, e, f, g, h) -> { if (d <= b || (c - a == g - e && d - b == h - f)) return; asp = (float) (c - a) / (d - b); if (libro != null) { libro.redimensionar(); ui.post(this::reubicar); } ui.post(this::bordes); });
        cuadros = Piedra.texto(this, "", 16, 0xff5a3a22); cuadros.setVisibility(View.GONE); lugar(cuadros, NADA, Gravity.TOP | Gravity.CENTER_HORIZONTAL, dp(20));
        aviso = Piedra.texto(this, "", 25, Piedra.TINTA); aviso.setBackground(new Piedra.Marco(Piedra.PANEL, 0xffc9774a, 0xff3a1c12, dp(2.5f))); aviso.setPadding(dp(20), dp(12), dp(20), dp(14)); aviso.setAlpha(0); aviso.setGravity(Gravity.CENTER); aviso.setMaxWidth(dp(620)); lugar(aviso, NADA, Gravity.TOP | Gravity.CENTER_HORIZONTAL, dp(16));
        pPC = panelPC(); pFluidez = panelFluidez(); pGuia = panelGuia(); broche = new Broche(this, () -> apoyar(false)); broche.setVisibility(View.GONE); raiz.addView(broche, new FrameLayout.LayoutParams(-1, -1));
        progreso = Piedra.texto(this, "", 22, Piedra.TINTA); progreso.setBackground(new Piedra.Marco(Piedra.PANEL, 0xffc9774a, 0xff3a1c12, dp(2.5f))); progreso.setPadding(dp(16), dp(8), dp(16), dp(10)); progreso.setVisibility(View.GONE); lugar(progreso, NADA, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, dp(14)); setContentView(raiz);
    }
    /** Un panel abierto se vuelve a acomodar cuando la tablet gira. */
    private void reubicar() { if (panel != null) { View p = panel; mostrar(null); mostrar(p); } }
    private void nombre(int i, String t, int tono) { libro.suave(s -> s.nombrar(i, t, tono)); }
    private ScrollView panel(String titulo, LinearLayout c) {
        ScrollView s = new ScrollView(this); s.setBackground(new Piedra.Marco(Piedra.PANEL, 0xffc9774a, 0xff3a1c12, dp(3))); s.setPadding(dp(18), dp(14), dp(18), dp(14)); LinearLayout f = new LinearLayout(this); f.setGravity(Gravity.CENTER_VERTICAL); f.addView(Piedra.texto(this, titulo, 32, Piedra.COBRE), new LinearLayout.LayoutParams(0, NADA, 1)); f.addView(boton("Cerrar", () -> mostrar(null))); c.addView(f, 0); s.addView(c); return s;
    }
    private void mostrar(View p) { mostrar0(p); bordes(); }
    private void mostrar0(View p) { if (panel != null) raiz.removeView(panel); InputMethodManager t = getSystemService(InputMethodManager.class); t.hideSoftInputFromWindow(raiz.getWindowToken(), 0); if (p == panel) p = null; panel = p; if (p == null) return; if (p == pFluidez) { for (View v : soloLibro) v.setVisibility(enCubos ? View.GONE : View.VISIBLE); tLibro.setText(nombreDe(casa.clase())); } boolean parado = raiz.getHeight() > raiz.getWidth(); FrameLayout.LayoutParams l = parado ? new FrameLayout.LayoutParams(-1, raiz.getHeight() * 3 / 5, Gravity.BOTTOM) : new FrameLayout.LayoutParams(Math.min(dp(500), raiz.getWidth() / 2), -1, Gravity.END); l.setMargins(dp(8), dp(8), dp(8), dp(8)); raiz.addView(p, l); p.setAlpha(0); p.setTranslationX(parado ? 0 : dp(40)); p.animate().alpha(1).translationX(0).setDuration(160); if (p == pPC) listar(); }

    private ScrollView panelPC() {
        LinearLayout c = Piedra.columna(this); Piedra.pon(c, Piedra.texto(this, "Por la red", 27, Piedra.COBRE), 10); redEstado = Piedra.texto(this, "Abre el simulador en el PC.", 23, Piedra.TINTA); Piedra.pon(c, redEstado, 6);
        Piedra.pon(c, Piedra.fila(this, boton("Vincular PC", () -> { if (enlace != null) { enlace.vincular(true); redEstado.setText("Buscando el PC. El código aparecerá en el televisor."); ui.removeCallbacks(sinHallar); ui.postDelayed(sinHallar, 25000); } }), boton("Enviar frase", () -> enviarTexto(FRASE))), 8); Piedra.pon(c, boton("Probar la red: 30 envíos", this::probarRed), 4);
        marcador = Piedra.columna(this); muestraCodigo = Piedra.texto(this, "", 52, Piedra.TINTA); muestraCodigo.setGravity(Gravity.CENTER); Piedra.pon(marcador, muestraCodigo, 4); String[][] teclas = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"Borrar", "0", "Listo"}}; for (String[] f : teclas) { View[] v = new View[3]; for (int i = 0; i < 3; i++) { String k = f[i]; v[i] = boton(k, () -> cifra(k)); } marcador.addView(Piedra.fila(this, v)); } marcador.setVisibility(View.GONE); Piedra.pon(c, marcador, 6);
        redResultado = Piedra.texto(this, "", 22, Piedra.SUAVE); Piedra.pon(c, redResultado, 6);
        Piedra.pon(c, Piedra.texto(this, "Por Bluetooth", 27, Piedra.COBRE), 22); azulEstado = Piedra.texto(this, "Toca «Activar» para saber si este aparato sirve de teclado.", 23, Piedra.TINTA); Piedra.pon(c, azulEstado, 6); Piedra.pon(c, Piedra.fila(this, boton("Activar", this::activarAzul), boton("Hacer visible", this::visible)), 8); conocidos = Piedra.columna(this); Piedra.pon(c, conocidos, 0);
        TextView[] pais = new TextView[1]; pais[0] = boton("Teclado: Latino", () -> { azul.espana = !azul.espana; pais[0].setText(azul.espana ? "Teclado: España" : "Teclado: Latino"); }); Piedra.pon(c, Piedra.fila(this, boton("Escribir «ñandú»", () -> { if (azul.listo()) azul.escribir("El ñandú comió. ¿Sí? ¡Qué güeno!"); else decir("Primero une la tablet con el PC."); }), pais[0]), 4);
        TextView mouse = Piedra.texto(this, "Panel táctil: desliza para mover, toca para hacer clic", 21, Piedra.SUAVE); mouse.setGravity(Gravity.CENTER); mouse.setMinHeight(dp(210)); mouse.setPadding(dp(16), dp(16), dp(16), dp(16)); mouse.setBackground(new Piedra.Marco(0xff211710, 0xff3a1c12, 0xff7a3b20, dp(2.5f))); mouse.setOnTouchListener(new Panel()); Piedra.pon(c, mouse, 8); return panel("Tu PC", c);
    }
    private ScrollView panelFluidez() {
        LinearLayout c = Piedra.columna(this); Piedra.pon(c, Piedra.texto(this, "Cómo se ve y cómo se mueve el libro.", 23, Piedra.TINTA), 8);
        Piedra.pon(c, Piedra.texto(this, "Vista", 27, Piedra.COBRE), 14); Piedra.pon(c, Piedra.fila(this, boton("Libro en 3D", () -> interfaz(false)), boton("Bloques", () -> interfaz(true))), 4);
        Piedra.pon(c, Piedra.texto(this, "Libro", 27, Piedra.COBRE), 14); tLibro = Piedra.texto(this, "", 25, Piedra.TINTA); Piedra.pon(c, tLibro, 4); Piedra.pon(c, boton("Elegir en el estante", this::abrirEstante), 6);
        Piedra.pon(c, Piedra.texto(this, "Versión", 27, Piedra.COBRE), 14); tVersion = Piedra.texto(this, TENGO + " Con el PC vinculado puedo buscar una nueva.", 23, Piedra.TINTA); Piedra.pon(c, tVersion, 4); bVersion = boton("Buscar versión nueva", this::actualizar); Piedra.pon(c, bVersion, 6);
        Piedra.pon(c, Piedra.texto(this, "Detalle", 27, Piedra.COBRE), 14); String[] n = {"", "Ligero", "Medio"}; for (int i = 1; i < 3; i++) { int k = i; bNivel[i] = boton(n[i], () -> libro.nivel(k)); } Piedra.pon(c, Piedra.fila(this, bNivel[1], bNivel[2]), 4); soloLibro.add(c.getChildAt(c.getChildCount() - 2)); soloLibro.add(c.getChildAt(c.getChildCount() - 1));
        Piedra.pon(c, Piedra.texto(this, "Prueba", 27, Piedra.COBRE), 14); Piedra.pon(c, boton("Probar los 26 libros", this::recorrer), 4); Piedra.pon(c, Piedra.texto(this, "Dura unos cinco minutos. Deja la tablet quieta: abre los libros uno por uno y juega sola el gesto de cada uno.", 20, Piedra.SUAVE), 4);
        Piedra.pon(c, boton("Compartir resultados", this::compartir), 8);
        TextView[] luz = new TextView[1]; luz[0] = boton(LUZ[0], () -> { modoLuz = (modoLuz + 1) % 3; luz[0].setText(LUZ[modoLuz]); alumbrar(); }); Piedra.pon(c, luz[0], 14); tabla = Piedra.texto(this, "", 22, Piedra.TINTA); tabla.setLineSpacing(0, 1.2f); Piedra.pon(c, tabla, 12); Piedra.pon(c, Piedra.fila(this, boton("Cerrar o abrir el libro", () -> { mostrar(null); libro.haz(e -> e.abrir(!e.abierto())); }), boton("Contador de cuadros", () -> cuadros.setVisibility(cuadros.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE))), 12); soloLibro.add(luz[0]); soloLibro.add(c.getChildAt(c.getChildCount() - 1)); return panel("Ajustes", c);
    }
    /** Lo que solo sirve con el libro en 3D: Bloques tiene sus propios botones. */ private final List<View> soloLibro = new ArrayList<>();
    /** El nombre de una clase, tal como está en su ficha. */ private String nombreDe(String id) { try { return ((nexo.motor.Recursos) n -> getAssets().open(n)).ficha(id).nombre; } catch (IOException e) { return id; } }
    private ScrollView panelGuia() {
        LinearLayout c = Piedra.columna(this); String[][] t = {{"El libro", "Pasa las hojas desde el borde. Deja el dedo sobre la brasa. Inclina la tablet. Gírala: también funciona parada, con una página a la vez; ahí basta deslizar el dedo de lado, hacia la izquierda para avanzar y hacia la derecha para volver. Si vas a dejarla en las piernas, toca el broche, «Apoyar»."}, {"Mi trazo", "Toca el tintero y elige Chispa o Candil. Dibuja: el papel se quema detrás de tu dedo. Después grábalo o vuélvelo ceniza."}, {"Proyectar", "Toca la cinta verde, «Páginas», hasta llegar al altar. Gíralo con un dedo, acércalo con dos y empújalo hacia arriba."}, {"Cada libro y su gesto", "En «Ajustes» toca «Elegir en el estante»: pasa las tapas con el dedo y toca la que quieras. Su artefacto está en la cinta verde, «Páginas», después del altar, y la misma página te dice cómo usarlo. Después de cada gesto tienes un momento para arrepentirte."}, {"=botanico_de_ceniza", "Siembra un dibujo en la tierra y arrastra hasta él una brasa del lomo."}, {"=gran_alquimista", "Toca dos frascos. Inclina la tablet, o arrástralos, para verter. Remueve en círculos hasta que cambie el color."}, {"=juez_crepuscular", "Arrastra la línea entre la luz y la sombra. Al soltarla el mazo se alza; si dudas, tómala otra vez antes de que caiga."}, {"=caballero_de_la_deuda", "Levanta un eslabón y ponlo arriba de todos."}, {"Juramento", "Sigue en «Páginas». Lee a qué te comprometes; después aparece «Firmar». Puedes borrar o volver."}, {"Mi marca", "Es la página que sigue. Dibuja tu emblema y grábalo: queda en la tapa de todos tus libros."}, {"Sin PC", "Si no hay un PC unido, el libro practica contigo y acepta todo."}, {"El PC", "Toca la palanca, «PC». Vincula el simulador y envía la frase. Después activa el Bluetooth."}, {"La fluidez", "Toca la cinta turquesa, «Ajustes». Ahí están la prueba, el brillo nocturno y el contador de cuadros."}};
        for (String[] x : t) { Piedra.pon(c, Piedra.texto(this, x[0].startsWith("=") ? nombreDe(x[0].substring(1)) : x[0], 27, Piedra.COBRE), 16); Piedra.pon(c, Piedra.texto(this, x[1], 23, Piedra.TINTA), 4); } return panel("Qué probar", c);
    }
    // brillo nocturno: baja la luz del libro y la de la pantalla; en automático lo decide el sensor de luz
    private static final String[] LUZ = {"Brillo nocturno: automático", "Brillo nocturno: encendido", "Brillo nocturno: apagado"}; private int modoLuz; private volatile boolean noche; private boolean oscuro; private long cambiaLuz;
    private void alumbrar() { boolean n = modoLuz == 1 || modoLuz == 0 && oscuro; if (n == noche) return; noche = n; WindowManager.LayoutParams p = getWindow().getAttributes(); p.screenBrightness = n ? .13f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE; getWindow().setAttributes(p); libro.suave(e -> e.noche = n); }
    private void recorrer() { if (cambiando) return; if (enCubos) { mostrar(null); cubos.probar(); return; } guardarEstante(); mostrar(null); if (apoyada) apoyar(false); setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED); libro.recorrer(() -> setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_USER)); }
    private String cuandoLibros = ""; @Override public void recorrido(String t, boolean fin) { if (cuandoLibros.isEmpty()) cuandoLibros = new java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.ROOT).format(new Date()) + (raiz.getWidth() > raiz.getHeight() ? ", acostada" : ", parada"); informe.pon("Prueba de los libros", "Empezó el " + cuandoLibros + (fin ? "" : ". Sin terminar") + "\nlibro;cuadros;1 % más lento (ms);atrasados (%);grados;aviso de calor;batería (%)\n" + t); if (!fin) return; cuandoLibros = ""; setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_USER); StringBuilder s = new StringBuilder("Cuadros por segundo · el 1 % más lento · grados · batería\n"); for (String l : t.trim().split("\n")) { String[] p = l.split(";"); if (p.length < 7) s.append(l).append('\n'); else s.append(bClase.getOrDefault(p[0], p[0])).append(":  ").append(p[1]).append("  ·  ").append(p[2]).append(" ms  ·  ").append(p[4]).append("  ·  ").append(p[6]).append(" %\n"); } tabla.setText(s.toString().trim()); if (panel != pFluidez) mostrar(pFluidez); }
    private void medir(boolean larga) { guardarEstante(); mostrar(null); libro.medir(larga); }
    private void compartir() { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Nexo Arcano " + VERSION + " en " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + "\n\n" + informe.texto()), "Compartir resultados")); }
    private void decir(String t) { ui.removeCallbacks(borrarAviso); aviso.setText(t); aviso.animate().cancel(); aviso.setAlpha(1); ui.postDelayed(borrarAviso, Math.max(2600, t.length() * 70L)); }

    // ---------- dedo sobre el libro ----------
    private volatile long toqueLibro; private float dx0, dy0; private long t0; private int objeto; private volatile boolean tomado;
    private boolean tocar(MotionEvent e) {
        float x = e.getX() / vista.getWidth(), y = e.getY() / vista.getHeight(), a = asp; int que = e.getActionMasked(); toqueLibro = SystemClock.uptimeMillis();
        if (que == MotionEvent.ACTION_DOWN) { dx0 = e.getX(); dy0 = e.getY(); t0 = e.getEventTime(); tomado = false; dosDedos = varios = false; libro.haz(s -> { objeto = s.queHay(x, y, a); tomado = s.dedoAbajo(x, y, a); }); }
        else if (que == MotionEvent.ACTION_POINTER_DOWN) { varios = true; if (e.getPointerCount() == 2) { dosDedos = true; medirDos(e); } else dosDedos = false; libro.haz(Escena::cancelar); }
        else if (que == MotionEvent.ACTION_POINTER_UP) dosDedos = false;
        else if (que == MotionEvent.ACTION_MOVE && varios) { if (!dosDedos || e.getPointerCount() < 2) return true; float l = largoDos, g = giroDos; medirDos(e); float abre = largoDos / Math.max(1, l), gira = giroDos - g; float vuelta = gira > 180 ? gira - 360 : gira < -180 ? gira + 360 : gira; libro.haz(s -> s.dosDedos(abre, vuelta)); }
        else if (que == MotionEvent.ACTION_MOVE) { int n = e.getHistorySize(); float[] h = new float[(n + 1) * 2]; for (int i = 0; i < n; i++) { h[i * 2] = e.getHistoricalX(i) / vista.getWidth(); h[i * 2 + 1] = e.getHistoricalY(i) / vista.getHeight(); } h[n * 2] = x; h[n * 2 + 1] = y; libro.haz(s -> { for (int i = 0; i < h.length; i += 2) s.dedoMueve(h[i], h[i + 1], a); }); }
        else if (que == MotionEvent.ACTION_UP || que == MotionEvent.ACTION_CANCEL) {
            boolean toque = que == MotionEvent.ACTION_UP && Math.hypot(e.getX() - dx0, e.getY() - dy0) < dp(14) && e.getEventTime() - t0 < 450 && !varios, corta = que == MotionEvent.ACTION_CANCEL; libro.haz(s -> { if (corta) s.cancelar(); else s.dedoArriba(); int o = objeto; if (toque && !tomado) ui.post(() -> tocarObjeto(o)); });
        } return true;
    }
    private boolean varios, dosDedos; private float largoDos, giroDos; private void medirDos(MotionEvent e) { float a = e.getX(1) - e.getX(0), b = e.getY(1) - e.getY(0); largoDos = (float) Math.hypot(a, b); giroDos = (float) Math.toDegrees(Math.atan2(b, a)); }
    private void tocarObjeto(int o) {
        if (o == Escena.CINTA + 5) { mostrar(pFluidez); return; } if (o >= Escena.BOTON) return; if (o >= Escena.CINTA) { libro.haz(s -> s.cinta(o - Escena.CINTA)); return; }
        if (o == Escena.TINTERO) libro.haz(Escena::tintero); else if (o == Escena.PALANCA) mostrar(pPC); else if (o == Escena.BROCHE) apoyar(true); else if (o == Escena.FAROL) mostrar(pGuia); else if (o == Escena.BRUJULA) libro.haz(s -> s.saltar(Escena.MISIONES)); else if (o == Escena.MOCHILA) decir("La mochila traerá los accesos del juego en una versión próxima."); else if (o == Escena.LIBRO) libro.haz(s -> { if (!s.abierto()) s.abrir(true); });
    }
    // ---------- lo que hago en el libro y lo que contesta el juego ----------
    private final Map<String, String> bClase = new LinkedHashMap<>(); /** Las clases que esta app conoce. */ private final Set<String> existen = new HashSet<>(); private volatile int espera; private final Object turno = new Object();
    private SharedPreferences memoria() { return getSharedPreferences("libro", MODE_PRIVATE); }
    private void vestir(String id0) { String id = nexo.motor.Aspecto.completo(id0); if (!existen.contains(id)) return; if (enCubos && cubos != null) cubos.vestir(id); memoria().edit().putString("clase", id).apply(); marcarClase(id); libro.dato(s -> s.vestir(id)); }
    private String puesta = "inicial"; private void marcarClase(String id) { puesta = id; tLibro.setText(bClase.getOrDefault(id, "")); }
    // ---------- el estante ----------
    private void abrirEstante() { if (cambiando) return; if (enCubos) { mostrar(null); cubos.abrir("estante"); return; } if (bClase.isEmpty() || libro.midiendo()) return; mostrar(null); if (estante == null) { estante = new EstanteVista(this, new ArrayList<>(bClase.keySet()), new ArrayList<>(bClase.values()), new EstanteVista.Oyente() { @Override public void elegido(String id) { guardarEstante(); vestir(id); } @Override public void cerrado() { guardarEstante(); } }); raiz.addView(estante, raiz.indexOfChild(aviso), new FrameLayout.LayoutParams(-1, -1)); } libro.haz(Escena::cancelar); estante.abrir(puesta); libro.tapado = true; }
    private void guardarEstante() { libro.tapado = false; if (estante != null && estante.abierto()) estante.cerrar(); }
    @Override public void listo(Escena s) {
        s.avisos = new Escena.Avisos() { @Override public void pedir(String c, byte[] d) { Principal.this.pedir(c, d); } @Override public void guardar(String n, byte[] d) { Principal.this.guardar(n, d); } };
        for (String n : new String[] {"trazo-chispa", "trazo-candil", "marca", "firma"}) { byte[] d = casa.leer(n); if (d != null) s.recordar(n, d); } s.brasa = brasaAhora; s.malaSenda = malaAhora; s.noche = noche; s.palancaArriba = conectada; s.nombrar(10, conectada ? "PC unido" : "PC", conectada ? Escena.UNIDO : Escena.CREMA);
        String antes = memoria().getString("clase", "inicial"), mia = nexo.motor.Aspecto.completo(antes); if (!mia.equals(antes)) memoria().edit().putString("clase", mia).apply(); s.vestirYa(mia); List<String[]> v = new ArrayList<>(); for (nexo.motor.Aspecto a : s.clases()) v.add(new String[] {a.id, a.nombre});
        ui.post(() -> { if (bClase.isEmpty()) for (String[] a : v) bClase.put(a[0], a[1]); marcarClase(casa.clase()); });
    }
    /** Los dibujos grabados mientras la app está abierta: la otra vista los lee de aquí aunque el archivo se esté escribiendo. */ private final Map<String, byte[]> dibujos = new ConcurrentHashMap<>(); private void guardar(String n, byte[] d) { byte[] c = d.clone(); dibujos.put(n, c); envios.execute(() -> escribir(n, c)); }
    /** Primero a un archivo aparte: si la tablet se apaga a medias, el signo anterior sigue sano. */
    private void escribir(String n, byte[] d) { File f = new File(getFilesDir(), n), t = new File(getFilesDir(), n + ".nuevo"); try (FileOutputStream s = new FileOutputStream(t)) { s.write(d); s.getFD().sync(); } catch (IOException e) { ui.post(() -> decir("No pude guardar tu dibujo.")); return; } if (!t.renameTo(f)) ui.post(() -> decir("No pude guardar tu signo.")); }
    private void pedir(String clave, byte[] datos) {
        int id; synchronized (turno) { id = numero.getAndIncrement(); espera = id; } if (!conectada || enlace == null) { ui.postDelayed(() -> contestar(id, true, ""), 450); return; } // sin PC se practica
        byte[] d = datos.clone(); envios.execute(() -> { if (!enlace.enviar(Mensaje.pedido(id, clave, d))) contestar(id, false, "lugar"); }); ui.postDelayed(() -> contestar(id, false, "lugar"), 2500);
    }
    /** Solo vale la primera respuesta al último pedido. */
    private void contestar(int id, boolean si, String razon) { synchronized (turno) { if (espera != id) return; espera = 0; } if (enCubos) { if (cubos != null) cubos.responder(si, razon); } else libro.suave(s -> s.respuesta(si, razon)); }
    @Override public void demostrado(String cual, String fila) { informe.pon("Dinámica " + cual, "dinámica;cuadros;1 % más lento (ms);atrasados (%);grados;aviso de calor;batería (%)\n" + fila); }
    private void enviarTexto(String t) { envios.execute(() -> { int id = numero.getAndIncrement(); salidas.put(id, System.nanoTime()); if (enlace == null || !enlace.enviar(Mensaje.texto(id, t))) { salidas.remove(id); ui.post(() -> redResultado.setText("Todavía no hay un PC conectado.")); } }); }

    /** Treinta idas y vueltas del mismo texto: demora típica, la peor y lo que se perdió. */
    private volatile List<Long> tiempos;
    private void probarRed() { if (!conectada) { redResultado.setText("Primero vincula el PC."); return; } redResultado.setText("Probando…"); List<Long> v = Collections.synchronizedList(new ArrayList<>()); tiempos = v;
        envios.execute(() -> { for (int i = 0; i < 30; i++) { int id = numero.getAndIncrement(); salidas.put(id, System.nanoTime()); if (enlace == null || !enlace.enviar(Mensaje.texto(id, FRASE))) salidas.remove(id); SystemClock.sleep(100); } SystemClock.sleep(1500); tiempos = null; List<Long> o; synchronized (v) { o = new ArrayList<>(v); } Collections.sort(o);
            String t = o.isEmpty() ? "No volvió ninguna respuesta." : "Llegaron " + o.size() + " de 30. Lo normal: " + o.get(o.size() / 2) + " ms. La peor: " + o.get(o.size() - 1) + " ms."; informe.pon("Red", t + " Dirección " + direccion()); ui.post(() -> redResultado.setText(t)); }); }
    private static String direccion() { try { for (java.net.NetworkInterface n : Collections.list(java.net.NetworkInterface.getNetworkInterfaces())) if (n.isUp() && !n.isLoopback()) for (java.net.InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof java.net.Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress(); } catch (IOException e) { /* sin red */ } return "sin Wi-Fi"; }
    private final Runnable sinHallar = () -> { if (!conectada && marcador.getVisibility() != View.VISIBLE) { String d = direccion(); redEstado.setText("El PC no me encuentra. Escribe esta dirección en el simulador: " + d); informe.pon("Red", "El PC no encontró la tablet en 25 segundos. Dirección " + d); } };

    // ---------- versión nueva: llega desde el PC por el mismo vínculo ----------
    private static final String TENGO = "Tienes la " + VERSION + "."; private Descarga descarga; private TextView tVersion, bVersion; private Version nueva; private File archivo; private boolean faltaPermiso, bajando;
    private String otraVez() { return nueva != null && archivo != null ? "Instalar la " + nueva.nombre : "Buscar versión nueva"; }
    private void ofrecer(String boton, String texto) { bajando = false; bVersion.setText(boton); tVersion.setText(texto); }
    private void actualizar() {
        if (bajando || descarga == null) return; if (archivo != null) { instalar(); return; }
        if (nueva != null) { bajando = true; bVersion.setText("Descargando…"); envios.execute(descarga::empezar); return; }
        tVersion.setText("Preguntando al PC…"); envios.execute(() -> { if (!descarga.buscar()) ui.post(() -> tVersion.setText(TENGO + " Primero conecta el PC: abre ahí el simulador.")); });
    }
    private final Descarga.Oyente novedad = new Descarga.Oyente() {
        @Override public void nueva(Version v) { ui.post(() -> { boolean ya = nueva != null && nueva.codigo == v.codigo; nueva = v; if (ya && archivo != null) return; archivo = null; ofrecer("Actualizar a la " + v.nombre, TENGO + " Hay una nueva: la " + v.nombre + ". " + v.novedades); if (!ya) ui.postDelayed(() -> { if (!apoyada) decir("Hay una versión nueva del libro. Está en «Ajustes»."); }, 3200); }); }
        @Override public void alDia(boolean pregunte) { ui.post(() -> { nueva = null; archivo = null; ofrecer("Buscar versión nueva", pregunte ? TENGO + " Es la última que hay en tu PC." : TENGO); }); }
        @Override public void avance(int c) { ui.post(() -> tVersion.setText("Llegó el " + c + " %. Puedes seguir usando el libro.")); }
        @Override public void lista(Version v, File f) { String mal = Instalador.revisar(Principal.this, f, v); if (mal != null) { f.delete(); fallo(mal); return; } ui.post(() -> { nueva = v; archivo = f; ofrecer("Instalar la " + v.nombre, "La " + v.nombre + " está lista. Tus dibujos y tu PC vinculado se conservan."); if (panel == pFluidez) instalar(); else if (!apoyada) decir("La versión nueva está lista. Instálala en «Ajustes»."); }); }
        @Override public void fallo(String m) { ui.post(() -> { archivo = null; if (nueva == null) ofrecer("Buscar versión nueva", m); else ofrecer("Actualizar a la " + nueva.nombre, m); }); }
    };
    /** La primera vez Android pide permiso para que esta app instale. Lo da la persona, en la pantalla de Android. */
    private void instalar() {
        if (!getPackageManager().canRequestPackageInstalls()) { faltaPermiso = true; tVersion.setText("Activa el permiso para Nexo Arcano y vuelve atrás."); try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + getPackageName()))); } catch (ActivityNotFoundException e) { faltaPermiso = false; tVersion.setText("La tablet no me deja abrir ese permiso."); } return; }
        File f = archivo; if (f == null || bajando) return; bajando = true; bVersion.setText("Abriendo…"); envios.execute(() -> { try { Instalador.instalar(this, f); ui.post(() -> ofrecer(otraVez(), "Android te preguntará si quieres actualizar.")); } catch (IOException | RuntimeException e) { ui.post(() -> ofrecer(otraVez(), "No pude abrir el instalador. Intenta otra vez.")); } });
    }

    // ---------- red ----------
    @Override public void conectado(String d) { ui.post(() -> { conectada = true; nombre(10, "PC unido", Escena.UNIDO); redEstado.setText("Conectada con el PC."); alPC("Conectada con el PC."); marcador.setVisibility(View.GONE); if (enlace != null) enlace.vincular(false); decir("Tu PC y tu libro ya se conocen."); libro.haz(Escena::despertar); }); libro.suave(s -> s.palancaArriba = true); }
    @Override public void cortado(String m) { salidas.clear(); ui.post(() -> { conectada = false; nombre(10, "PC", Escena.CREMA); redEstado.setText("Se cortó. Se reconectará sola."); alPC("Se cortó. Se reconectará sola."); }); libro.suave(s -> s.palancaArriba = false); }
    @Override public void aviso(String t) { ui.post(() -> { redEstado.setText(t); alPC(t); marcador.setVisibility(View.GONE); }); }
    @Override public void llego(Mensaje m) {
        if (descarga != null && descarga.llego(m)) return;
        if (m.tipo == Tipos.ACUSE) { Long s = salidas.remove(m.id()); if (s == null) return; long ms = Math.round((System.nanoTime() - s) / 1e6); List<Long> v = tiempos; if (v != null) { v.add(ms); return; } ui.post(() -> { redResultado.setText("Llegó y volvió la respuesta en " + ms + " ms."); if (panel != pPC) decir("Llegó a tu PC. Ida y vuelta: " + ms + " ms."); }); }
        else if (m.tipo == Tipos.RESPUESTA_JUEGO && m.sano()) contestar(m.id(), m.si(), m.razon());
        else if (m.tipo == Tipos.ESTADO) for (String d : m.letras().split("\n")) { if (d.startsWith("libro=")) { String id = d.substring(6); ui.post(() -> vestir(id)); } else if (d.startsWith("mala=")) { boolean mala = d.equals("mala=si"); libro.dato(s -> s.malaSenda = mala); ui.post(() -> { malaAhora = mala; if (cubos != null) cubos.mala(mala); }); } else if (d.startsWith("brasa=")) try { float f = Math.max(0, Math.min(1, Float.parseFloat(d.substring(6)))); libro.dato(s -> s.brasa = f); ui.post(() -> { brasaAhora = f; if (cubos != null) cubos.brasa(f); }); } catch (NumberFormatException e) { /* dato dañado: se ignora */ } else if (d.equals("pide=letrero")) ui.post(() -> decir("El juego pide texto. Aquí aparecerá tu teclado.")); }
    }
    @Override public String pedirCodigo() throws IOException { codigo.clear(); ui.post(() -> { cifras.setLength(0); muestraCodigo.setText("_ _ _   _ _ _"); marcador.setVisibility(View.VISIBLE); redEstado.setText("Escribe el código que ves en el televisor."); if (enCubos && cubos != null) cubos.pedirCodigo(); else if (panel != pPC) mostrar(pPC); }); try { return codigo.poll(90, TimeUnit.SECONDS); } catch (InterruptedException e) { throw new IOException(e); } }
    private void cifra(String k) { if (k.equals("Borrar")) { if (cifras.length() > 0) cifras.setLength(cifras.length() - 1); } else if (k.equals("Listo")) { if (cifras.length() == 6) { codigo.offer(cifras.toString()); redEstado.setText("Comprobando…"); } return; } else if (cifras.length() < 6) cifras.append(k); StringBuilder s = new StringBuilder(); for (int i = 0; i < 6; i++) { s.append(i < cifras.length() ? cifras.charAt(i) : '_'); if (i < 5) s.append(i == 2 ? "   " : " "); } muestraCodigo.setText(s); }

    // ---------- Bluetooth ----------
    private boolean permiso() { if (Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) return true; requestPermissions(new String[] {Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE}, 1); return false; }
    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) activarAzul(); else azulEstado.setText("Sin ese permiso no puedo probar el teclado Bluetooth."); }
    private void activarAzul() { if (permiso()) { azul.abrir(); listar(); } }
    /** Android muestra su propia pregunta antes de hacer visible el aparato. */
    @SuppressLint("MissingPermission") private void visible() { if (permiso()) try { startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)); } catch (ActivityNotFoundException | SecurityException e) { decir("Este aparato no permite hacerse visible desde aquí."); } }
    @SuppressLint("MissingPermission") private void listar() { conocidos.removeAllViews(); if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return; for (BluetoothDevice d : azul.conocidos()) { BluetoothClass k = d.getBluetoothClass(); if (k == null || k.getMajorDeviceClass() != BluetoothClass.Device.Major.COMPUTER) continue; Piedra.pon(conocidos, boton("Unir a " + d.getName(), () -> azul.unir(d)), 4); } }
    @Override public void estado(String t, boolean si) { informe.pon("Bluetooth", t); ui.post(() -> { azulEstado.setText(t); azulEstado.setTextColor(si || t.startsWith("SÍ") ? Piedra.BIEN : t.startsWith("NO") ? Piedra.MAL : Piedra.TINTA); }); }
    private final class Panel implements View.OnTouchListener { private float x, y, restoX, restoY; private boolean movio; private long t; @SuppressLint("ClickableViewAccessibility") @Override public boolean onTouch(View v, MotionEvent e) { v.getParent().requestDisallowInterceptTouchEvent(true); switch (e.getActionMasked()) { case MotionEvent.ACTION_DOWN: x = e.getX(); y = e.getY(); t = e.getEventTime(); movio = false; break; case MotionEvent.ACTION_MOVE: float k = 1.1f; restoX += (e.getX() - x) * k; restoY += (e.getY() - y) * k; if (Math.abs(e.getX() - x) + Math.abs(e.getY() - y) > 2) movio = true; x = e.getX(); y = e.getY(); int a = (int) restoX, b = (int) restoY; if (a != 0 || b != 0) { azul.mouse(0, a, b, 0); restoX -= a; restoY -= b; } break; case MotionEvent.ACTION_UP: if (!movio && e.getEventTime() - t < 300) { azul.mouse(1, 0, 0, 0); azul.mouse(0, 0, 0, 0); } break; default: azul.mouse(0, 0, 0, 0); } return true; } }

    // ---------- libro ----------
    @Override public void cuadros(String motor, int nivel, float fps, float peor, int atrasados, float hz) { cuadros.setText(String.format(Locale.ROOT, "%.0f cuadros · peor %.0f ms · nivel %d", fps, peor, nivel)); cuadros.setTextColor(fps >= 58 ? 0xff3d5a22 : fps >= 28 ? 0xff5a3a22 : 0xffa02a10); for (int i = 1; i < 3; i++) bNivel[i].setSelected(i == nivel); }
    @Override public void medido(String t) {
        informe.pon("Fluidez", "motor;tramo;cuadros;1 % más lento (ms);atrasados (%);grados;aviso de calor;batería (%)\n" + t); StringBuilder s = new StringBuilder("Cuadros por segundo · el 1 % más lento · grados\n");
        for (String l : t.trim().split("\n")) { String[] p = l.split(";"); if (p.length < 6) s.append(l).append('\n'); else s.append(p[0]).append(", ").append(p[1]).append(":  ").append(p[2]).append("  ·  ").append(p[3]).append(" ms  ·  ").append(p[5]).append('\n'); } tabla.setText(s.toString().trim()); if (panel != pFluidez) mostrar(pFluidez);
    }
    @Override public void avance(String t) { progreso.setVisibility(t == null ? View.GONE : View.VISIBLE); if (t != null) progreso.setText(t); }
    @Override public String ambiente() { Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); int nivel = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0), g = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0); return String.format(Locale.ROOT, "%.1f;%d;%d", g / 10f, getSystemService(PowerManager.class).getCurrentThermalStatus(), nivel); }
    @Override public void girado(long ms, boolean igual) { giros++; giroPeor = Math.max(giroPeor, ms); giroBien &= igual; informe.pon("Giro", giros + " giros. El más lento tardó " + giroPeor + " ms. Todo quedó en su lugar: " + (giroBien ? "sí" : "NO")); }
    @Override public void falla(String q) { decir("Algo falló en el libro: " + q); }
    @Override public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_LIGHT) { boolean o = oscuro ? e.values[0] < 25 : e.values[0] < 8; long t = SystemClock.uptimeMillis(); if (o == oscuro) cambiaLuz = t; else if (t - cambiaLuz > 3000) { oscuro = o; cambiaLuz = t; alumbrar(); } return; } // espera tres segundos: una sombra no cuenta
        int r = getDisplay() == null ? 0 : getDisplay().getRotation(); float x = e.values[0], y = e.values[1]; float a = r == Surface.ROTATION_90 ? -y : r == Surface.ROTATION_270 ? y : r == Surface.ROTATION_180 ? -x : x, b = r == Surface.ROTATION_90 ? x : r == Surface.ROTATION_270 ? -x : r == Surface.ROTATION_180 ? -y : y; float ix = Math.max(-1, Math.min(1, -a / 4.5f)), iy = Math.max(-1, Math.min(1, (b - 5) / 5)); if (enCubos) { if (cubos != null) cubos.inclina(ix); } else libro.suave(s -> { s.inclinaX = ix; s.inclinaY = iy; }); }
    @Override public void onAccuracyChanged(Sensor s, int a) {}
}
