package nexo.vista;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import java.awt.image.BufferedImage;
import java.io.*;
import nexo.bloques.*;
import nexo.motor.*;
import nexo.bloques.Recorrido;
import org.lwjgl.opengl.GL;

/** Dibuja Bloques en el PC, sin ventana. Usa la gráfica y el grabador que ya existen en «vista/», sin cambiarlos. */
public final class VistaBloques {
    static Interfaz u; static MotorBloques m; static String dir;
    public static void main(String[] a) throws Exception {
        String[] med = System.getProperty("pantalla", "2000x1200").split("x"); int w = Vista.W = Integer.parseInt(med[0]), h = Vista.H = Integer.parseInt(med[1]); dir = a[0]; new File(dir).mkdirs();
        if (!glfwInit()) throw new IllegalStateException("sin gráfica"); glfwWindowHint(GLFW_VISIBLE, 0); glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3); glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE); glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, 1); long v = glfwCreateWindow(64, 64, "bloques", 0, 0); glfwMakeContextCurrent(v); GL.createCapabilities();
        Recursos rec = Recursos.carpeta("bloques/recursos"); Paginas.prestada(); u = new Interfaz(rec); u.medida(w, h); m = new MotorBloques(new GlPC(), rec, "#version 330 core\n"); m.crear(); Vista.multi = Vista.lienzo(4); Vista.plano = Vista.lienzo(0);
        u.avisos = new Escena.Avisos() { public void pedir(String c, byte[] d) { System.out.println("pide " + c + " " + (d.length > 60 ? d.length + " bytes" : java.util.Arrays.toString(d))); if (!responde.isEmpty()) u.respuesta(responde.equals("si"), responde); } public void guardar(String n, byte[] d) {} };
        for (int i = 1; i < a.length; i++) { String[] p = a[i].split("="); String x = p.length > 1 ? p[1] : "";
            switch (p[0]) {
                case "pantalla": { String[] q = x.split("x"); w = Vista.W = Integer.parseInt(q[0]); h = Vista.H = Integer.parseInt(q[1]); glDeleteFramebuffers(new int[] {Vista.multi, Vista.plano}); Vista.multi = Vista.lienzo(4); Vista.plano = Vista.lienzo(0); u.medida(w, h); if (u.lista()) avanzar(.1f); break; }
                case "hora": case "clima": case "mundo": u.ajustar(p[0], Integer.parseInt(x)); avanzar(5); break; case "ahorra": m.ahorra = x.equals("1"); break;
                case "libro": { float[] g = u.libroEn(x); u.abajo(g[0], g[1]); avanzar(.1f); u.arriba(); avanzar(.1f); break; } case "estado": System.out.println("estado: " + u.clase() + " en «" + u.abierta() + "»"); break; case "acepta": u.acepta(x.equals("1")); break;
                case "mide": mide(Float.parseFloat(x), p.length > 2 ? p[2] : ""); break;
                case "cambia": u.cambiar(x); break;
                case "revisa": { java.util.List<String> mal = u.revisar(16); System.out.printf("revisión %s %dx%d: %d textos, %d zonas, el que menos se lee %.1f a 1 (%s), %d problemas%n", x, w, h, u.cuantosTextos(), u.cuantasZonas(), u.peorContraste, u.peorTexto, mal.size()); for (String s : mal) System.out.println("   " + s); break; }
                case "pesa": m.dibujar(u, Vista.multi, w, h); m.dibujar(u, Vista.multi, w, h); System.out.printf("peso %s: %d llamadas, %d triángulos (%d del artefacto), %d KB subidos en un cuadro quieto%n", x, m.dibujos, m.triangulos, m.triangulosPieza, m.subidos / 1024); break;
                case "cierra": u.cerrar(); break; case "abre": u.abrirGesto(x); avanzar(.2f); break; case "zona": { String[] q = x.split(":"); float[] c = u.centro(q[0], Integer.parseInt(q[1])); if (c == null) throw new IllegalStateException("no está la zona " + x); u.abajo(c[0], c[1]); avanzar(.1f); u.arriba(); avanzar(.1f); break; }
                case "arrastra": { float[] q = nums(x); float[] c = u.enPantalla(q[0], q[1]); u.abajo(c[0], c[1]); int n = Math.max(1, Math.round(q[4] * 60)); for (int k = 1; k <= n; k++) { float f = Math.min(1, k / (n * .5f)); c = u.enPantalla(q[0] + (q[2] - q[0]) * f, q[1] + (q[3] - q[1]) * f); u.mueve(c[0], c[1]); avanzar(1 / 60f); } u.arriba(); break; }
                case "desliza": { float[] q = nums(x); float[] c = u.enGrilla(q[0], q[1]); u.abajo(c[0], c[1]); int n = Math.max(1, Math.round(q[4] * 60)); for (int k = 1; k <= n; k++) { c = u.enGrilla(q[0] + (q[2] - q[0]) * k / n, q[1] + (q[3] - q[1]) * k / n); u.mueve(c[0], c[1]); avanzar(1 / 60f); } u.arriba(); avanzar(.1f); break; }
                case "limpia": { int n = u.restos(); if (n > 0) System.out.printf("   «%s» deja %d granos sueltos%n", x, n); break; }
                case "remueve": { float s = Float.parseFloat(x); float[] c = u.enPantalla(118, 90); u.abajo(c[0], c[1]); for (int k = 0; k < s * 60; k++) { double g = k * .11; c = u.enPantalla(104 + 15 * (float) Math.cos(g), 90 + 10 * (float) Math.sin(g)); u.mueve(c[0], c[1]); avanzar(1 / 60f); if (!u.huella().startsWith("2")) { System.out.printf("removido en %.1f s%n", k / 60f); break; } } u.arriba(); break; }
                case "gira": { float[] q = nums(x); int n = Math.round(q[1] * 60); for (int k = 0; k <= n; k++) { double g = Math.toRadians(-90 + q[0] * k / n); float[] c = u.enPantalla(144 + 44 * (float) Math.cos(g), 70 + 44 * (float) Math.sin(g)); if (k == 0) u.abajo(c[0], c[1]); else u.mueve(c[0], c[1]); avanzar(1 / 60f); } u.arriba(); break; }
                case "firma": { float s = Float.parseFloat(x); int n = Math.round(s * 60); for (int k = 0; k <= n; k++) { float f = k / (float) n; float[] c = u.enPantalla(17 + 46 * f + 5 * (float) Math.sin(f * 22), 92 + 8 * (float) Math.cos(f * 22) * (1 - f * .6f)); if (k == 0) u.abajo(c[0], c[1]); else u.mueve(c[0], c[1]); avanzar(1 / 60f); } u.arriba(); break; }
                case "recorrido": { Recorrido r = new Recorrido(rec.texto("recorrido.txt")); int van = 0; long t0 = System.nanoTime(); while (!r.termino()) { int k = r.tramo(); r.paso(u, 1 / 60f); u.actualizar(1 / 60f); van++; if (m.ahorra && !u.hayNuevo()) { } else { long t = System.nanoTime(); m.dibujar(u, Vista.multi, Vista.W, Vista.H); glFinish(); t = System.nanoTime() - t; suma += t; peor = Math.max(peor, t); cuenta++; } if (r.tramo() != k) { System.out.printf("%-24s %5.1f s, dibujó %4d de %4d cuadros: media %.2f ms, peor %.1f ms   %s%n", r.nombre(k), van / 60f, cuenta, van, suma / 1e6 / Math.max(1, cuenta), peor / 1e6, u.huella()); suma = peor = cuenta = van = 0; if (!x.isEmpty()) foto("tramo-" + k); } } System.out.printf("en total %.1f s de reloj%n", (System.nanoTime() - t0) / 1e9); break; }
                case "pagina": Paginas.fotos(x.replace('_', ' '), u.clase(), true, w, h, dir, s -> u.cuaderno(s), () -> u.actualizar(1 / 60f), () -> { m.dibujar(u, Vista.multi, Vista.W, Vista.H); return Vista.toma(); }); break;
                case "responde": responde = x; break; case "di": System.out.printf("%s %s   cuadro: media %.2f ms, peor %.1f ms, %d cuadros%n", x, u.huella(), suma / 1e6 / Math.max(1, cuenta), peor / 1e6, cuenta); suma = peor = cuenta = 0; break; case "video": if (x.equals("fin")) { cine.cerrar(); cine = null; } else cine = new Cine(new File(dir, x + ".avi"), w, h, 30); break; case "clase": { long t = System.nanoTime(); u.vestir(x); System.out.printf("%s lista en %d ms%n", x, (System.nanoTime() - t) / 1000000); avanzar(3); break; } case "foto": foto(x); break; case "espera": avanzar(Float.parseFloat(x)); break; case "brasa": u.brasa = Float.parseFloat(x); avanzar(.5f); break; case "mala": u.malaSenda = !u.malaSenda; avanzar(.5f); break; case "toca": { String[] q = x.split(","); u.abajo(Float.parseFloat(q[0]) * w, Float.parseFloat(q[1]) * h); u.arriba(); avanzar(.12f); break; } default: throw new IllegalArgumentException(p[0]); } }
        glfwTerminate();
    }
    /** Cuánto cuesta un rato: cada cuadro se dibuja como en la tablet y se espera a la gráfica. Con «ahorra=0» dibuja siempre todo. */
    static void mide(float s, String que) throws IOException {
        int n = Math.round(s * 60), van = 0, lugares = m.lugaresDibujados; long gasto = 0, subido = 0, mueve = 0; m.dibujar(u, Vista.multi, Vista.W, Vista.H); glFinish(); lugares = m.lugaresDibujados;
        for (int k = 0; k < n; k++) { long t = System.nanoTime(); u.actualizar(1 / 60f); mueve += System.nanoTime() - t; if (m.ahorra && !u.hayNuevo()) continue; t = System.nanoTime(); m.dibujar(u, Vista.multi, Vista.W, Vista.H); glFinish(); gasto += System.nanoTime() - t; van++; subido += m.subidos; }
        System.out.printf("mide %-14s ahorra=%d  dibujó %3d de %d cuadros, el lugar %3d veces, %6.2f ms de gráfica y %5.2f ms de cuentas por cuadro de reloj, %6.0f KB por segundo%n", que, m.ahorra ? 1 : 0, van, n, m.lugaresDibujados - lugares, gasto / 1e6 / n, mueve / 1e6 / n, subido / 1024f / s);
    }
    static String responde = "si"; static Cine cine; static int cuadro; static float falta; static long suma, peor; static int cuenta;
    static float[] nums(String s) { String[] q = s.split(","); float[] r = new float[q.length]; for (int i = 0; i < r.length; i++) r[i] = Float.parseFloat(q[i]); return r; }
    static void avanzar(float s) throws IOException { falta += s; while (falta >= 1 / 120f) { falta -= 1 / 60f; long t = System.nanoTime(); u.actualizar(1 / 60f); t = System.nanoTime() - t; suma += t; cuenta++; peor = Math.max(peor, t); if (cine != null && cuadro++ % 2 == 0) cine.cuadro(retrato()); } }
    static BufferedImage retrato() {
        int W = Vista.W, H = Vista.H; m.dibujar(u, Vista.multi, W, H); int err = glGetError(); if (err != 0) System.out.println("error de gráfica " + err); glBindFramebuffer(GL_READ_FRAMEBUFFER, Vista.multi); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, Vista.plano); glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST); glBindFramebuffer(GL_FRAMEBUFFER, Vista.plano);
        java.nio.ByteBuffer b = org.lwjgl.BufferUtils.createByteBuffer(W * H * 4); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, b); byte[] c = new byte[W * H * 4]; b.get(c); BufferedImage i = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); int[] f = ((java.awt.image.DataBufferInt) i.getRaster().getDataBuffer()).getData(); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int k = ((H - 1 - y) * W + x) * 4; f[y * W + x] = (c[k] & 255) << 16 | (c[k + 1] & 255) << 8 | c[k + 2] & 255; } return i;
    }
    static void foto(String n) throws Exception { BufferedImage i = retrato(); javax.imageio.ImageIO.write(i, "png", new File(dir, n + ".png")); System.out.printf("foto %s: %d llamadas, %d triángulos%n", n, m.dibujos, m.triangulos); }
}
