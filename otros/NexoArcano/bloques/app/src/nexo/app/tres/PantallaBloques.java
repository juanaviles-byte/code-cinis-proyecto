package nexo.app.tres;

import android.opengl.*;
import android.view.Surface;
import nexo.bloques.*;
import nexo.motor.Recursos;

/** Bloques dentro de Android: abre la gráfica y le entrega la pantalla. Es el gemelo de «MotorLigero» y usa la misma «GlAndroid». */
public final class PantallaBloques {
    private final EGLDisplay pantalla; private final EGLContext contexto; private final EGLConfig config; private EGLSurface sup = EGL14.EGL_NO_SURFACE; private final EGLSurface chica; private final MotorBloques motor; private int ancho, alto;
    public PantallaBloques(Recursos rec) throws Exception {
        pantalla = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); int[] v = new int[2]; EGL14.eglInitialize(pantalla, v, 0, v, 1); EGLConfig c = null;
        for (int muestras : new int[] {4, 2, 0}) { EGLConfig[] cs = new EGLConfig[1]; int[] n = new int[1]; int[] a = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_DEPTH_SIZE, 16, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT | EGL14.EGL_PBUFFER_BIT, EGL14.EGL_SAMPLE_BUFFERS, muestras > 0 ? 1 : 0, EGL14.EGL_SAMPLES, muestras, EGL14.EGL_NONE}; if (EGL14.eglChooseConfig(pantalla, a, 0, cs, 0, 1, n, 0) && n[0] > 0) { c = cs[0]; break; } }
        if (c == null) throw new IllegalStateException("La gráfica no ofrece una pantalla compatible"); config = c; contexto = EGL14.eglCreateContext(pantalla, c, EGL14.EGL_NO_CONTEXT, new int[] {EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE}, 0); chica = EGL14.eglCreatePbufferSurface(pantalla, c, new int[] {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
        if (!EGL14.eglMakeCurrent(pantalla, chica, chica, contexto)) throw new IllegalStateException("No se pudo abrir la gráfica"); motor = new MotorBloques(new GlAndroid(), rec, "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2DArray;\n"); motor.crear();
    }
    public void superficie(Surface s, int w, int h) { sinSuperficie(); ancho = w; alto = h; sup = EGL14.eglCreateWindowSurface(pantalla, config, s, new int[] {EGL14.EGL_NONE}, 0); if (!EGL14.eglMakeCurrent(pantalla, sup, sup, contexto)) throw new IllegalStateException("No se pudo usar la pantalla"); EGL14.eglSwapInterval(pantalla, 1); }
    public void sinSuperficie() { if (sup != EGL14.EGL_NO_SURFACE) { EGL14.eglMakeCurrent(pantalla, chica, chica, contexto); EGL14.eglDestroySurface(pantalla, sup); sup = EGL14.EGL_NO_SURFACE; } }
    public boolean dibujar(Interfaz u) { if (sup == EGL14.EGL_NO_SURFACE) return false; motor.dibujar(u, 0, ancho, alto); return EGL14.eglSwapBuffers(pantalla, sup); }
    /** Para la prueba: suelta la gráfica sin avisar a nadie. */ public void perder() { EGL14.eglMakeCurrent(pantalla, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroyContext(pantalla, contexto); }
    public int triangulos() { return motor.triangulos; }
    public void cerrar() { sinSuperficie(); EGL14.eglMakeCurrent(pantalla, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(pantalla, chica); EGL14.eglDestroyContext(pantalla, contexto); }
}
