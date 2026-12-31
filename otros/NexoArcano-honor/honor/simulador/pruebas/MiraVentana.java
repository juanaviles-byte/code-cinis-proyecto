package nexo.honor.sim;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.swing.*;

/** Dibuja la ventana del juego de prueba en un archivo, sin abrirla. */
public final class MiraVentana {
    public static void main(String[] a) throws Exception {
        SwingUtilities.invokeAndWait(() -> { try {
            Juego j = new Juego(new File(".")); JFrame v = j.armar(); JPanel p = (JPanel) v.getContentPane();
            j.mostrar("482913"); foto(p, a[0] + "1.png"); System.out.println("tamaño " + p.getWidth() + "x" + p.getHeight()); v.dispose();
        } catch (Exception e) { throw new RuntimeException(e); } });
        System.exit(0);
    }
    private static void foto(JPanel p, String f) throws Exception { BufferedImage m = new BufferedImage(p.getWidth(), p.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = m.createGraphics(); p.printAll(g); g.dispose(); javax.imageio.ImageIO.write(m, "png", new File(f)); }
}
