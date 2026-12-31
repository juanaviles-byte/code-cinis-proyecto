package nexo.app.tres;

import android.opengl.*;
import android.view.Surface;
import nexo.motor.*;

/** El motor propio dentro de Android: abre la gráfica y le entrega la pantalla. */
public final class MotorLigero implements Motor3D {
    private final EGLDisplay pantalla; private final EGLContext contexto; private final EGLConfig config; private EGLSurface sup = EGL14.EGL_NO_SURFACE; private final EGLSurface chica; private final MotorPropio motor; private int ancho, alto;

    private final HiloLibro.Rastro rastro; private int cuadro;
    public MotorLigero(Recursos rec, Texturas[] tex, HiloLibro.Rastro r) throws Exception {
        rastro = r; r.paso("abrir la gráfica");
        pantalla = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); int[] v = new int[2]; EGL14.eglInitialize(pantalla, v, 0, v, 1); EGLConfig c = null;
        for (int muestras : r.simple() ? new int[] {0} : new int[] {4, 2, 0}) { EGLConfig[] cs = new EGLConfig[1]; int[] n = new int[1]; int[] a = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_DEPTH_SIZE, 16, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT | EGL14.EGL_PBUFFER_BIT, EGL14.EGL_SAMPLE_BUFFERS, muestras > 0 ? 1 : 0, EGL14.EGL_SAMPLES, muestras, EGL14.EGL_NONE}; if (EGL14.eglChooseConfig(pantalla, a, 0, cs, 0, 1, n, 0) && n[0] > 0) { c = cs[0]; break; } }
        if (c == null) throw new IllegalStateException("La gráfica no ofrece una pantalla compatible"); config = c; contexto = EGL14.eglCreateContext(pantalla, c, EGL14.EGL_NO_CONTEXT, new int[] {EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE}, 0); chica = EGL14.eglCreatePbufferSurface(pantalla, c, new int[] {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
        if (!EGL14.eglMakeCurrent(pantalla, chica, chica, contexto)) throw new IllegalStateException("No se pudo abrir la gráfica"); motor = new MotorPropio(new GlAndroid(), rec, "#version 300 es\nprecision highp float;\nprecision highp int;\n"); r.grafica(GLES30.glGetString(GLES30.GL_RENDERER) + ", " + GLES30.glGetString(GLES30.GL_VERSION));
        motor.llano = r.simple(); motor.paso = p -> { if (r.simple()) GLES30.glFinish(); r.paso(p); }; motor.crear(tex);
    }
    @Override public String nombre() { return "Propio"; }
    @Override public void superficie(Surface s, int w, int h) { rastro.paso("tomar la pantalla"); sinSuperficie(); ancho = w; alto = h; sup = EGL14.eglCreateWindowSurface(pantalla, config, s, new int[] {EGL14.EGL_NONE}, 0); if (!EGL14.eglMakeCurrent(pantalla, sup, sup, contexto)) throw new IllegalStateException("No se pudo usar la pantalla"); EGL14.eglSwapInterval(pantalla, 1); }
    @Override public void sinSuperficie() { if (sup != EGL14.EGL_NO_SURFACE) { EGL14.eglMakeCurrent(pantalla, chica, chica, contexto); EGL14.eglDestroySurface(pantalla, sup); sup = EGL14.EGL_NO_SURFACE; } }
    @Override public void nivel(int n) { motor.nivel = n; }
    @Override public boolean dibujar(Escena e, long nanos) { if (sup == EGL14.EGL_NO_SURFACE) return false; if (cuadro == 3) { motor.paso = null; rastro.paso("cuadro 4 o después"); } motor.dibujar(e, 0, ancho, alto); if (cuadro < 4 && ++cuadro < 4) motor.anota("mostrar"); long t = System.nanoTime(); boolean si = EGL14.eglSwapBuffers(pantalla, sup); espera = System.nanoTime() - t; return si; }
    /** Para la prueba: suelta la gráfica sin avisar a nadie. */ public void perder() { EGL14.eglMakeCurrent(pantalla, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroyContext(pantalla, contexto); }
    private long espera; @Override public long espera() { return espera; }
    @Override public void cerrar() { sinSuperficie(); EGL14.eglMakeCurrent(pantalla, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(pantalla, chica); EGL14.eglDestroyContext(pantalla, contexto); }
}
