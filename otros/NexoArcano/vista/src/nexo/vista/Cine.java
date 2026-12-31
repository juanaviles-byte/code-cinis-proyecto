package nexo.vista;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.*;

/** Graba cuadros en un AVI sencillo; después Windows lo convierte en MP4. */
final class Cine implements Closeable {
    private final RandomAccessFile f; private final int ancho, alto, fps; private final List<int[]> indice = new ArrayList<>(); private int mayor; private static final int CABEZA = 224;
    Cine(File a, int w, int h, int fps) throws IOException { a.delete(); f = new RandomAccessFile(a, "rw"); ancho = w; alto = h; this.fps = fps; f.write(new byte[CABEZA]); }
    void cuadro(BufferedImage i) throws IOException {
        ImageWriter w = ImageIO.getImageWritersByFormatName("jpeg").next(); ImageWriteParam p = w.getDefaultWriteParam(); p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(.93f); ByteArrayOutputStream s = new ByteArrayOutputStream(1 << 18); try (javax.imageio.stream.ImageOutputStream o = ImageIO.createImageOutputStream(s)) { w.setOutput(o); w.write(null, new IIOImage(i, null, null), p); } w.dispose();
        byte[] b = s.toByteArray(); int n = b.length + (b.length & 1); indice.add(new int[] {(int) f.getFilePointer() - CABEZA + 4, b.length}); ByteBuffer c = nuevo(8 + n); letras(c, "00dc"); c.putInt(b.length).put(b); f.write(c.array()); mayor = Math.max(mayor, b.length);
    }
    @Override public void close() throws IOException { cerrar(); }
    void cerrar() throws IOException {
        int fin = (int) f.getFilePointer(), n = indice.size(); ByteBuffer x = nuevo(8 + 16 * n); letras(x, "idx1"); x.putInt(16 * n); for (int[] q : indice) { letras(x, "00dc"); x.putInt(16).putInt(q[0]).putInt(q[1]); } f.write(x.array()); int todo = (int) f.getFilePointer();
        ByteBuffer c = nuevo(CABEZA); letras(c, "RIFF"); c.putInt(todo - 8); letras(c, "AVI LIST"); c.putInt(192); letras(c, "hdrlavih"); c.putInt(56).putInt(1000000 / fps).putInt(mayor * fps).putInt(0).putInt(0x10).putInt(n).putInt(0).putInt(1).putInt(mayor).putInt(ancho).putInt(alto).putInt(0).putInt(0).putInt(0).putInt(0);
        letras(c, "LIST"); c.putInt(116); letras(c, "strlstrh"); c.putInt(56); letras(c, "vidsMJPG"); c.putInt(0).putInt(0).putInt(0).putInt(1).putInt(fps).putInt(0).putInt(n).putInt(mayor).putInt(-1).putInt(0).putShort((short) 0).putShort((short) 0).putShort((short) ancho).putShort((short) alto);
        letras(c, "strf"); c.putInt(40).putInt(40).putInt(ancho).putInt(alto).putShort((short) 1).putShort((short) 24); letras(c, "MJPG"); c.putInt(ancho * alto * 3).putInt(0).putInt(0).putInt(0).putInt(0); letras(c, "LIST"); c.putInt(fin - CABEZA + 4); letras(c, "movi"); f.seek(0); f.write(c.array()); f.close();
    }
    private static ByteBuffer nuevo(int n) { return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN); }
    private static void letras(ByteBuffer b, String t) { for (char c : t.toCharArray()) b.put((byte) c); }
}
