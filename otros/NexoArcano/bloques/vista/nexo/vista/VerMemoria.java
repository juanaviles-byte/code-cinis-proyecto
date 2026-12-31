package nexo.vista;

import static org.lwjgl.glfw.GLFW.*;
import java.lang.management.*;
import java.nio.ByteBuffer;
import java.util.*;
import nexo.bloques.*;
import nexo.motor.*;
import org.lwjgl.opengl.*;

/** Cuánta memoria ocupa cada vista en el PC: la de Java, la que se comparte con la gráfica y la que se le pide a la gráfica. Uso: VerMemoria [clases que se recorren]. */
public final class VerMemoria {
    static final int W = 2000, H = 1200; static final Recursos RL = Recursos.carpeta("motor/recursos"), RB = Recursos.carpeta("bloques/recursos");
    /** Una vista con su propia gráfica, como en la tablet. Al cerrarla se pierde todo lo que le pidió. */
    static class Una {
        long v; int lienzo; final Map<String, Long> pide = new HashMap<>(); Gl gl;
        void abre() { v = glfwCreateWindow(64, 64, "memoria", 0, 0); usa(); gl = cuenta(new GlPC(), pide); lienzo = Vista.lienzo(0); }
        void usa() { glfwMakeContextCurrent(v); GL.createCapabilities(); Vista.W = W; Vista.H = H; }
        void cierra() { usa(); pide.clear(); glfwMakeContextCurrent(0); GL.setCapabilities(null); glfwDestroyWindow(v); } long grafica() { long s = 0; for (long x : pide.values()) s += x; return s; }
    }
    static final class Libro extends Una { Escena e; MotorPropio m; Texturas[] t; void arma() throws Exception { abre(); t = new Texturas[Texturas.CUANTAS]; for (int i = 0; i < t.length; i++) t[i] = Texturas.crear(i); e = new Escena(new Fuente(RL.abrir("letra.txt")), 2600, RL); m = new MotorPropio(gl, RL, "#version 330 core\n"); m.crear(t); e.abrir(true); vive(4); } void vive(float s) { usa(); for (int i = 0; i < s * 60; i++) { e.proyeccion((float) W / H); e.actualizar(1 / 60f); if (i % 10 == 0) m.dibujar(e, lienzo, W, H); } } }
    static final class Cubo extends Una { /** Ocho segundos dibujados cuadro a cuadro: lo que ya no se usa se suelta. */ void reposa() { usa(); for (int i = 0; i < 500; i++) { u.actualizar(1 / 60f); m.dibujar(u, lienzo, W, H); } } Interfaz u; MotorBloques m; void arma() throws Exception { abre(); u = new Interfaz(RB); u.medida(W, H); u.vestir("inicial"); m = new MotorBloques(gl, RB, "#version 330 core\n"); m.crear(); vive(4); } void vive(float s) { usa(); for (int i = 0; i < s * 60; i++) { u.actualizar(1 / 60f); if (i % 10 == 0) m.dibujar(u, lienzo, W, H); } } }

    /** La misma gráfica, anotando lo que se le pide. */
    static Gl cuenta(Gl g, Map<String, Long> p) {
        return (Gl) java.lang.reflect.Proxy.newProxyInstance(Gl.class.getClassLoader(), new Class<?>[] {Gl.class}, (o, q, a) -> { Object r = q.invoke(g, a); switch (q.getName()) {
            case "textura": p.put("t" + r, (int) a[0] * (long) (int) a[1] * ((int) a[2] == Gl.SOMBRA ? 2 : 4)); break; case "arreglo": p.put("t" + r, (int) a[0] * (long) (int) a[0] * (int) a[1] * 4 * 4 / 3); break;
            case "lienzo": if ((int) a[1] < 0) p.put((SUELTA ? "l" + r : "z" + p.size() + "-" + r), (int) a[2] * (long) (int) a[3] * 2); break; case "datos": p.put("m" + ((int[]) a[0])[0], (long) ((ByteBuffer) a[1]).remaining() + ((ByteBuffer) a[3]).remaining()); break;
            case "borrarTextura": p.remove("t" + a[0]); break; case "borrarLienzo": p.remove("l" + a[0]); break; case "borrarMalla": p.remove("m" + ((int[]) a[0])[0]); break; default: } return r; });
    }
    /** Si al borrar un lienzo se va también su profundidad. */ static boolean SUELTA = System.getProperty("suelta") != null;
    static double mb(long b) { return b / 1048576.0; }
    static double[] dice(String que, Una... vivas) {
        for (int i = 0; i < 3; i++) { System.gc(); try { Thread.sleep(60); } catch (InterruptedException e) { return null; } } long java = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(), dir = 0, gr = 0; for (BufferPoolMXBean b : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) dir += b.getMemoryUsed(); for (Una v : vivas) gr += v.grafica();
        System.out.printf(Locale.ROOT, "%-46s Java %6.1f MB · compartida %5.1f MB · gráfica %6.1f MB · en total %6.1f MB%n", que, mb(java), mb(dir), mb(gr), mb(java + dir + gr)); return new double[] {mb(java), mb(dir), mb(gr)};
    }
    static int ms(long t) { return (int) ((System.nanoTime() - t) / 1000000); }
    public static void main(String[] a) throws Exception {
        if (!glfwInit()) throw new IllegalStateException("sin gráfica"); glfwWindowHint(GLFW_VISIBLE, 0); glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3); glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, 1);
        dice("nada abierto"); Libro l = new Libro(); l.arma(); dice("solo el libro", l); Cubo c = new Cubo(); c.arma(); dice("las dos vistas armadas", l, c);
        l.e = null; l.m = null; l.t = null; l.cierra(); l = null; dice("Bloques despierta, el libro suelto", c); c.u = null; c.m = null; c.cierra(); c = null; dice("las dos sueltas");
        for (int k = 0; k < 4; k++) { long t = System.nanoTime(); l = new Libro(); l.arma(); int q = ms(t); l.e = null; l.m = null; l.t = null; l.cierra(); l = null; t = System.nanoTime(); c = new Cubo(); c.arma(); int r = ms(t); if (k == 3) dice("tras cuatro idas y vueltas, con Bloques", c); c.u = null; c.m = null; c.cierra(); c = null; System.out.println("   vuelta " + (k + 1) + ": libro " + q + " ms, Bloques " + r + " ms, con cuatro segundos de vida cada uno"); }
        String[] ids = a.length > 0 ? a : new String[] {"gran_alquimista", "juez_crepuscular", "monarca_del_abismo", "vigia_del_horizonte", "guardia_del_sello_vivo", "destilador_sombrio"};
        c = new Cubo(); c.arma(); dice("Bloques, una clase", c); for (String id : ids) { c.u.vestir(id); c.vive(2); c.u.abrirGesto("trazo"); c.vive(1); c.u.cerrar(); c.vive(5); } c.reposa(); dice("Bloques, tras pasar por " + ids.length + " clases", c); for (int i = 0; i < 6; i++) { c.usa(); c.u.medida(i % 2 == 0 ? H : W, i % 2 == 0 ? W : H); c.u.abrirGesto("misiones"); for (int k = 0; k < 20; k++) { c.u.actualizar(1 / 60f); c.m.dibujar(c.u, c.lienzo, i % 2 == 0 ? H : W, i % 2 == 0 ? W : H); } c.u.cerrar(); } c.usa(); c.u.medida(W, H); c.reposa(); dice("Bloques, tras girar seis veces", c); c.u = null; c.m = null; c.cierra(); c = null;
        l = new Libro(); l.arma(); dice("Libro, una clase", l); for (String id : ids) { l.e.vestir(id); l.vive(3); l.e.saltar(Escena.OFICIO); l.vive(3); l.e.saltar(0); l.vive(2); } dice("Libro, tras pasar por " + ids.length + " clases", l); glfwTerminate();
    }
}
