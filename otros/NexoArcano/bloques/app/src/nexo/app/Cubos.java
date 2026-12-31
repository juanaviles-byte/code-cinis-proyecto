package nexo.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.*;
import java.io.IOException;
import nexo.app.tres.HiloBloques;
import nexo.bloques.Interfaz;
import nexo.motor.Escena;
import nexo.motor.Recursos;

/** Bloques dentro de Nexo Arcano: su superficie, su hilo y su dedo. Lo que necesita de la app lo pide por «Casa». */
final class Cubos extends SurfaceView {
    interface Casa {
        /** El mismo camino que usa el libro para hablar con el juego. */ void pedir(String clave, byte[] datos);
        void guardar(String nombre, byte[] datos); /** Un dibujo guardado, o nada. */ byte[] leer(String nombre); /** Nombre completo de la clase elegida. */ String clase();
        boolean cuaderno(); int ajuste(String nombre, int siNo); void guardaAjuste(String nombre, int valor); /** En el hilo de la pantalla. */ void enlace(String que, String dato);
        void cuadros(String texto); void medido(String nombre, String tabla); /** Ya se ve, después de despertar. */ void visto(); /** No llegó a verse. */ void noAbre(); /** Nada: terminó de medir. */ void avance(String texto); void falla(Throwable e); String ambiente();
    }
    private static final String[] DIBUJOS = {"trazo-chispa", "trazo-candil", "marca", "firma"}, AJUSTES = {"detalle", "luz", "cuadros", "hora", "clima", "mundo"}; private final HiloBloques hilo; private final Casa casa; private boolean varios, dos; private float largo, giro;
    @SuppressLint("ClickableViewAccessibility") Cubos(Context c, Casa casa) {
        super(c); this.casa = casa; Interfaz.tolera = true; hilo = new HiloBloques(this, Recursos.conPrestada(n -> c.getAssets().open(n.startsWith("comun/") || n.startsWith("aspectos/lista") ? n : "bloques/" + n)), oyente(casa)); hilo.escala(casa.ajuste("detalle", 1) == 0 ? .6f : 1); setOnTouchListener((v, e) -> tocar(e)); addOnLayoutChangeListener((v, a, t, d, k, a0, t0, d0, k0) -> { if (d - a != d0 - a0 || k - t != k0 - t0) { setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(0, 0, d - a, k - t))); hilo.redimensionar(); } });
    }
    private HiloBloques.Oyente oyente(Casa casa) { return new HiloBloques.Oyente() {
        public void lista(Interfaz u) throws IOException { preparar(casa, u); } public void cuadros(String t) { casa.cuadros(t); } public void medido(String n, String t) { casa.medido(n, t); } public void visto() { casa.visto(); } public void noAbre() { casa.noAbre(); } public void avance(String t) { casa.avance(t); } public void falla(Throwable e) { casa.falla(e); } public String ambiente() { return casa.ambiente(); } }; }
    /** En el hilo de Bloques, recién creada: se le devuelve lo guardado. */
    private void preparar(Casa casa, Interfaz u) throws IOException {
        for (String d : DIBUJOS) u.recordar(d, casa.leer(d)); for (String a : AJUSTES) { int v = casa.ajuste(a, -1); if (v >= 0) u.ajustar(a, v); }
        u.avisos = new Escena.Avisos() { public void pedir(String c, byte[] d) { casa.pedir(c, d); } public void guardar(String n, byte[] d) { casa.guardar(n, d.clone()); } };
        u.app = new Interfaz.App() { public void ajuste(String n, int v) { post(() -> { casa.guardaAjuste(n, v); if (n.equals("detalle")) hilo.escala(v == 0 ? .6f : 1); }); } public void enlace(String q, String d) { post(() -> casa.enlace(q, d)); } };
        u.cuaderno = casa.cuaderno(); try { u.vestir(casa.clase()); } catch (IOException | RuntimeException e) { u.vestir("inicial"); }
    }
    void perder() { hilo.perder(); } void seguir() { hilo.seguir(); } void pausar() { hilo.pausar(); } void terminar() { hilo.terminar(); } void probar() { hilo.probar(); } /** Guarda dónde estaba y suelta todo. */ void dormir(nexo.ficha.Estado s, java.util.function.Consumer<Boolean> listo) { hilo.dormir(s, listo); } void despertar(nexo.ficha.Estado s) { hilo.despertar(s); } void abrir(String que) { hilo.haz(u -> u.abrirGesto(que)); } void parar() { hilo.parar(); }
    void responder(boolean si, String razon) { hilo.responder(si, razon); } void vestir(String id) { hilo.avisa("clase", u -> { if (!u.clase().equals(id)) u.cambiar(id); }); } void inclina(float i) { hilo.suave(u -> u.inclinada = i); }
    void cielo(int hora, int clima, int lugar, boolean corre) { hilo.avisa("cielo", u -> u.cielo(hora, clima, lugar, corre)); } void acepta(boolean si) { hilo.avisa("acepta", u -> u.acepta(si)); }
    /** Las páginas del juego: el cuerpo se para en el lugar de la clase. */ void cuaderno(nexo.nuevo.Escenario s) { hilo.avisa("cuaderno", u -> u.cuaderno(s)); }
    void brasa(float b) { hilo.avisa("brasa", u -> u.brasa = b); } void mala(boolean si) { hilo.avisa("mala", u -> u.malaSenda = si); } void estadoPC(String t) { hilo.avisa("pc", u -> u.estadoPC(t)); } /** Prueba por USB: un error de verdad en el hilo del dibujo. */ void tropieza() { hilo.haz(u -> { throw new IllegalStateException("tropiezo de prueba"); }); } void pedirCodigo() { hilo.avisa("codigo", Interfaz::pedirCodigo); }
    /** Cierra lo que esté abierto; si no hay nada, avisa para salir. */ void atras(Runnable salir) { hilo.haz(u -> { if (u.apoyada()) return; if (u.enGesto()) u.atras(); else post(salir); }); }
    private void medirDos(MotionEvent e) { float a = e.getX(1) - e.getX(0), b = e.getY(1) - e.getY(0); largo = (float) Math.hypot(a, b); giro = (float) Math.toDegrees(Math.atan2(b, a)); }
    private boolean tocar(MotionEvent e) {
        float k = hilo.escala(), x = e.getX() * k, y = e.getY() * k; switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: varios = dos = false; hilo.haz(u -> u.abajo(x, y)); break;
            case MotionEvent.ACTION_POINTER_DOWN: if (!varios) hilo.haz(Interfaz::cancelar); varios = true; dos = e.getPointerCount() == 2; if (dos) medirDos(e); break; case MotionEvent.ACTION_POINTER_UP: dos = false; break;
            case MotionEvent.ACTION_MOVE: if (varios) { if (!dos || e.getPointerCount() < 2) break; float l = largo, g = giro; medirDos(e); float abre = largo / Math.max(1, l), v = giro - g, vuelta = v > 180 ? v - 360 : v < -180 ? v + 360 : v; hilo.haz(u -> u.dos(abre, vuelta)); break; } { int n = e.getHistorySize(); float[] h = new float[(n + 1) * 2]; for (int i = 0; i < n; i++) { h[i * 2] = e.getHistoricalX(i) * k; h[i * 2 + 1] = e.getHistoricalY(i) * k; } h[n * 2] = x; h[n * 2 + 1] = y; hilo.haz(u -> { for (int i = 0; i < h.length; i += 2) u.mueve(h[i], h[i + 1]); }); } break;
            case MotionEvent.ACTION_CANCEL: hilo.haz(Interfaz::cancelar); break; case MotionEvent.ACTION_UP: if (!varios) hilo.haz(Interfaz::arriba); break; default: } return true;
    }
}
