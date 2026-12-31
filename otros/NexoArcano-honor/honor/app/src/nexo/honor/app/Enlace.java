package nexo.honor.app;

import android.content.*;
import android.os.*;
import android.provider.Settings;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import nexo.red.*;

/** El mismo vínculo de la app, por el camino que haya. Si un camino se corta, el PC vuelve a buscar por los otros. */
final class Enlace implements Conexion, Descarga.Oyente {
    interface Aviso { void estado(String clave, String valor); void cambio(); void codigo(); }
    private final Context c; private final Aviso oye; private final Handler ui = new Handler(Looper.getMainLooper()); private final ExecutorService hilo = Executors.newSingleThreadExecutor(); private volatile EnlaceTablet e; private volatile boolean porVincular, vinculado; private volatile int vez; private volatile String[] caminos = new String[3]; private volatile int por = -1, elegido; private String estado = "Sin PC: practicas"; private StringBuilder cifras; private final ArrayBlockingQueue<String> codigo = new ArrayBlockingQueue<>(1); private int cuenta = (int) (System.currentTimeMillis() / 1000); private boolean visible;
    private static final class Espera { int id; Lienzo.Respuesta r; Runnable tarde; boolean otra; } private final Map<Integer, Espera> esperan = new java.util.concurrent.ConcurrentHashMap<>();
    Enlace(Context c, int elegido, Aviso oye) { this.c = c; this.oye = oye; this.elegido = elegido; descarga = new Descarga(new File(c.getFilesDir(), "version"), nexo.app.Instalador.codigo(c), this::envia, this); }
    private boolean envia(Mensaje m) { EnlaceTablet q = e; return q != null && q.enviar(m); }
    private void haz(Runnable r) { try { hilo.execute(r); } catch (RejectedExecutionException x) { /* ya se cerró */ } }
    /** Empieza de cero cada vez: lee las llaves del archivo, porque la app de siempre también las cambia. Solo en su hilo. */
    private void abre() { if (!visible || e != null) return; try { File f = new File(c.getFilesDir(), "vinculos.properties"); ClavesArchivo k = new ClavesArchivo(f); Properties p = new Properties(); try (InputStream s = new FileInputStream(f)) { p.load(s); } boolean si = false; for (Object q : p.keySet()) si |= q.toString().startsWith("v."); vinculado = si; EnlaceTablet n = new EnlaceTablet(k.id(), Build.MODEL, k, new Oido(++vez)); n.vincular(porVincular); e = n; n.iniciar(); } catch (IOException x) { ui.post(() -> { estado = "No pude leer los vínculos"; oye.cambio(); }); } }
    /** Deja de oír al anterior, suelta el código que esperaba y contesta lo que quedó en el aire. */
    private void corta() { EnlaceTablet v = e; e = null; vez++; codigo.clear(); codigo.offer(""); if (v != null) v.detener(); seCorto(); }
    /** Lo que dice un vínculo. Si ya hay otro más nuevo, no se le hace caso. */
    private final class Oido implements EnlaceTablet.Oyente { final int mia; Oido(int v) { mia = v; } private boolean soy() { return mia == vez; } @Override public void conectado(String d) { if (soy()) Enlace.this.conectado(d); } @Override public void cortado(String m) { if (soy()) seCorto(); } @Override public void llego(Mensaje m) { if (soy()) Enlace.this.llego(m); } @Override public String pedirCodigo() throws IOException { if (!soy()) throw new IOException("ya no"); return Enlace.this.pedirCodigo(); } @Override public void aviso(String t) { if (soy()) Enlace.this.aviso(t); } }
    private final Runnable mira = new Runnable() { @Override public void run() { if (!visible) return; haz(() -> { String[] d = Rutas.mira(); boolean otro = !Arrays.equals(d, caminos); caminos = d; if (otro) { vueltas = 0; int q = conviene(); if (por >= 0 && q >= 0 && q < por && elegido < 0 && esperan.isEmpty()) ui.post(Enlace.this::otraVez); ui.post(oye::cambio); } }); ui.postDelayed(this, 2000); } };
    void sigue() { visible = true; cuenta = Math.max(cuenta, (int) (System.currentTimeMillis() / 1000)); haz(this::abre); ui.post(mira); } void pausa() { visible = false; ui.removeCallbacks(mira); haz(this::corta); } void cierra() { pausa(); hilo.shutdown(); }
    // ---- la app nueva llega por el mismo vínculo y Android siempre pregunta antes de ponerla ----
    private Descarga descarga; private Version nueva; private File lista; private boolean baja;
    @Override public void nueva(Version v) { ui.post(() -> { if (nueva == null || nueva.codigo != v.codigo) lista = null; nueva = v; oye.cambio(); }); } @Override public void alDia(boolean p) { ui.post(() -> { nueva = null; lista = null; oye.cambio(); }); } @Override public void avance(int n) { ui.post(() -> { estado = "Bajando: " + n + " de 100"; oye.cambio(); }); } @Override public void fallo(String t) { ui.post(() -> { baja = false; estado = "No llegó bien. Prueba otra vez"; oye.cambio(); }); }
    @Override public void lista(Version v, File f) { ui.post(() -> { baja = false; lista = f; estado = "Lista para instalar"; actualiza(); }); }
    @Override public String nueva() { return nueva == null ? null : nueva.nombre; }
    @Override public void actualiza() { if (nueva == null || baja) return; if (lista == null) { baja = true; haz(descarga::empezar); return; } if (!c.getPackageManager().canRequestPackageInstalls()) { estado = "Activa el permiso y vuelve"; oye.cambio(); try { c.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + c.getPackageName()))); } catch (ActivityNotFoundException x) { estado = "El teléfono no lo permite"; } return; } File f = lista; Version v = nueva; nexo.app.Instalador.oyente = t -> ui.post(() -> { estado = "No se instaló. Prueba otra vez"; oye.cambio(); }); haz(() -> { String mal = nexo.app.Instalador.revisar(c, f, v); try { if (mal == null) nexo.app.Instalador.instalar(c, f); } catch (IOException | RuntimeException x) { mal = "x"; } String t = mal; ui.post(() -> { estado = t == null ? "Android te preguntará" : "No se pudo instalar"; oye.cambio(); }); }); }

    boolean unido() { EnlaceTablet q = e; return por >= 0 || q != null && q.conectado(); }

    /** Sin PC se practica: la respuesta sale de aquí. Con PC, decide el juego y se espera su respuesta. */
    void pide(String clave, byte[] datos, Lienzo.Respuesta r) {
        if (!unido()) { ui.postDelayed(() -> r.llego(true, ""), 180); return; } Espera w = new Espera(); w.id = ++cuenta; w.r = r; Mensaje m = Mensaje.pedido(w.id, clave, datos); /* pasados dos segundos y medio el juego no gastó nada: se repite una vez, con el mismo número */ w.tarde = () -> { if (!esperan.containsKey(w.id)) return; if (!w.otra) { w.otra = true; haz(() -> envia(m)); ui.postDelayed(w.tarde, 2600); return; } esperan.remove(w.id); r.llego(false, "El juego no contestó"); }; esperan.put(w.id, w); ui.postDelayed(w.tarde, 2600); haz(() -> { if (!envia(m)) ui.post(() -> contesta(w.id, false, "Se cortó. Prueba otra vez")); });
    }
    private void contesta(int id, boolean si, String razon) { Espera w = esperan.remove(id); if (w == null) return; ui.removeCallbacks(w.tarde); w.r.llego(si, dice(razon)); }
    /** Las tres razones que ya usa el juego, en palabras. */ static String dice(String z) { return z.equals("materiales") ? "Faltan materiales" : z.equals("lugar") ? "Aquí no se puede" : z.equals("mala") ? "El juego no lo aceptó" : z; }

    /** El camino que conviene: el elegido a mano o, si no, el primero que haya en orden de cable, Wi-Fi y Bluetooth. */
    private int conviene() { if (elegido >= 0 && caminos[elegido] != null) return elegido; for (int i = 0; i < 3; i++) if (caminos[i] != null) return i; return -1; }
    private volatile int vueltas; private void otraVez() { haz(this::corta); ui.postDelayed(() -> haz(this::abre), 700); }
    private void conectado(String pc) { porVincular = false; vinculado = true; int k = Rutas.hacia(pc), q = conviene(); if (k >= 0 && q >= 0 && k != q && (elegido >= 0 || k > q) && vueltas < 3) { vueltas++; otraVez(); return; } por = k < 0 ? Rutas.WIFI : k; ui.post(() -> { cifras = null; estado = "Unido por " + Rutas.NOMBRE[por]; oye.cambio(); }); }
    private void seCorto() { boolean habia = por >= 0; por = -1; ui.post(() -> { cifras = null; if (habia) estado = "Sin PC: practicas"; if (baja) { baja = false; estado = "No llegó bien. Prueba otra vez"; } for (Integer id : new ArrayList<>(esperan.keySet())) contesta(id, false, "Se cortó. Prueba otra vez"); oye.cambio(); }); }
    private void llego(Mensaje m) { if (descarga != null && descarga.llego(m)) return; if (m.tipo == Tipos.RESPUESTA_JUEGO && m.sano()) { int id = m.id(); boolean si = m.si(); String z = m.razon(); ui.post(() -> contesta(id, si, z)); } else if (m.tipo == Tipos.ESTADO) for (String l : m.letras().split("\n")) { int i = l.indexOf('='); if (i > 0) { String k = l.substring(0, i), v = l.substring(i + 1); ui.post(() -> oye.estado(k, v)); } } }
    private String pedirCodigo() throws IOException { codigo.clear(); ui.post(() -> { cifras = new StringBuilder(); oye.codigo(); }); try { String s = codigo.poll(90, TimeUnit.SECONDS); ui.post(() -> { cifras = null; estado = "Comprobando"; oye.cambio(); }); if (s == null || s.isEmpty()) throw new IOException("no llegó el código"); return s; } catch (InterruptedException x) { throw new IOException(x); } }
    private void aviso(String t) { ui.post(() -> { if (por < 0) estado = t.startsWith("El código") ? "El código no coincide" : t.startsWith("No pude") ? "La red está ocupada" : "No se pudo unir"; oye.cambio(); }); }

    @Override public String[] direccion() { return caminos; } @Override public int por() { return por; } @Override public String estado() { return estado; } @Override public String cifras() { return cifras == null ? null : cifras.toString(); } @Override public int elegido() { return elegido; }
    @Override public void cifra(int d) { if (cifras == null || cifras.length() >= 6) return; cifras.append(d); if (cifras.length() == 6) codigo.offer(cifras.toString()); } @Override public void corrige() { if (cifras != null && cifras.length() > 0) cifras.setLength(cifras.length() - 1); }
    @Override public boolean vinculado() { return vinculado; } @Override public void vincula() { porVincular = true; EnlaceTablet q = e; if (q != null) q.vincular(true); estado = "Abre el Nexo en tu PC"; oye.cambio(); }
    @Override public void elige(int k) { elegido = k; oye.estado("camino", "" + k); vueltas = 0; if (por >= 0 && conviene() != por) otraVez(); }
    @Override public void ajustes(int k) { String[] a = k == Rutas.WIFI ? new String[] {Settings.ACTION_WIFI_SETTINGS} : new String[] {"android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS}; for (String q : a) try { c.startActivity(new Intent(q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (ActivityNotFoundException | SecurityException x) { /* se prueba el siguiente */ } }
}
