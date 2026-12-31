package nexo.vista;

import static org.lwjgl.glfw.GLFW.*;
import java.awt.image.BufferedImage;
import java.io.File;
import nexo.motor.*;
import org.lwjgl.opengl.GL;

/** La costura viva en el PC: «VerCostura carpeta clase...» la muestra llena, a la mitad, apagada, en mala senda, suelta y al coserla con el dedo. */
public final class VerCostura {
    static Escena e; static float A;
    static void foto(String n) throws Exception { BufferedImage i = Vista.retrato(); javax.imageio.ImageIO.write(i, "png", new File(Vista.dir, n + ".png")); }
    static void espera(float s) { Vista.avanzar(s); }
    public static void main(String[] a) throws Exception {
        String[] med = System.getProperty("pantalla", "2000x1200").split("x"); Vista.W = Integer.parseInt(med[0]); Vista.H = Integer.parseInt(med[1]); A = Vista.A = (float) Vista.W / Vista.H; Vista.dir = a[0]; new File(a[0]).mkdirs(); Recursos rec = Recursos.carpeta("motor/recursos");
        if (!glfwInit()) throw new IllegalStateException("sin gráfica"); glfwWindowHint(GLFW_VISIBLE, 0); glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3); glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, 1); glfwMakeContextCurrent(glfwCreateWindow(64, 64, "costura", 0, 0)); GL.createCapabilities();
        Texturas[] t = new Texturas[Texturas.CUANTAS]; for (int i = 0; i < t.length; i++) t[i] = Texturas.crear(i); Escena.PENDIENTES = true; e = Vista.e = new Escena(new Fuente(rec.abrir("letra.txt")), 3400, rec); Vista.m = new MotorPropio(new GlPC(), rec, "#version 330 core\n"); Vista.m.nivel = 2; Vista.m.crear(t); e.proyeccion(A); Vista.multi = Vista.lienzo(4); Vista.plano = Vista.lienzo(0);
        for (int k = 1; k < a.length; k++) { String c = a[k]; e.vestirYa(c); e.abrir(true); e.brasa = .75f; espera(5); foto(c); if (System.getProperty("todo") == null) continue;
            e.brasa = .4f; espera(4); foto(c + "-mitad"); e.brasa = .02f; espera(4); foto(c + "-apagada"); e.brasa = .75f; e.malaSenda = true; espera(4); foto(c + "-mala"); e.malaSenda = false; espera(4);
            e.costura.saca(1); e.costura.saca(2); espera(1.2f); foto(c + "-suelta"); System.out.println("sueltas en la hoja 1: " + e.costura.faltan(1) + ", en la 2: " + e.costura.faltan(2));
            for (float z = 9; z > -9; z -= 1.2f) { float[] p = e.enPantalla(-1.1f, 2, z, A), q = e.enPantalla(1.1f, 2, z, A); e.dedoAbajo(p[0], p[1], A); for (int i = 1; i <= 8; i++) { e.dedoMueve(p[0] + (q[0] - p[0]) * i / 8, p[1] + (q[1] - p[1]) * i / 8, A); e.actualizar(1 / 60f); } e.dedoArriba(); espera(.1f); } espera(1); System.out.println("después de coser con el dedo: " + e.costura.faltan(1) + " y " + e.costura.faltan(2) + ", pliego " + e.pliego()); foto(c + "-cosida");
            long s = 0, peor = 0; for (int i = 0; i < 600; i++) { long n = System.nanoTime(); e.actualizar(1 / 60f); n = System.nanoTime() - n; if (i > 200) { s += n; peor = Math.max(peor, n); } } System.out.printf("%s: mover la escena, %.2f ms; la peor, %.1f%n", c, s / 4e8, peor / 1e6); }
        glfwTerminate();
    }
}
