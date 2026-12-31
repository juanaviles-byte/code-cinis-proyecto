package nexo.vista;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import nexo.motor.Estante;

/** El estante tal como lo dibuja la tablet, y lo que se puede comprobar sin ella. Uso: VerEstante ancho alto puntosPorCm carpeta */
public final class VerEstante {
    static Font letra; static final Map<String, BufferedImage> tapas = new HashMap<>(); static final Set<String> faltan = new TreeSet<>();
    static final class Pincel implements Estante.Lienzo {
        final Graphics2D g; Pincel(Graphics2D g) { this.g = g; g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
        public void caja(float x, float y, float w, float h, int c) { g.setColor(new Color(c, true)); int a = Math.round(x), b = Math.round(y); g.fillRect(a, b, Math.max(1, Math.round(x + w) - a), Math.max(1, Math.round(y + h) - b)); }
        public void tapa(String id, float x, float y, float w, float h, float luz) { BufferedImage i = tapas.computeIfAbsent(id, k -> { try { return javax.imageio.ImageIO.read(new File("motor/recursos/tapas/" + k + ".jpg")); } catch (Exception e) { return null; } }); if (i == null) { faltan.add(id); caja(x, y, w, h, 0xff4a3020); return; } g.drawImage(i, Math.round(x), Math.round(y), Math.round(w), Math.round(h), null); if (luz < 1) caja(x, y, w, h, (int) ((1 - luz) * 255) << 24); }
        public void texto(String t, float cx, float y, float alto, int c) { g.setFont(letra.deriveFont(alto)); g.setColor(new Color(c, true)); g.drawString(t, cx - ancho(t, alto) / 2, y); }
        public float ancho(String t, float alto) { return (float) letra.deriveFont(alto).getStringBounds(t, g.getFontRenderContext()).getWidth(); }
    }
    static int faltas; static void falta(String t) { faltas++; System.out.println("FALTA " + t); }
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[0]), h = Integer.parseInt(a[1]); float cm = Float.parseFloat(a[2]); File dir = new File(a[3]); dir.mkdirs(); letra = Font.createFont(Font.TRUETYPE_FONT, new File("app/res/font/jersey.ttf")); List<String> ids = new ArrayList<>(), nombres = new ArrayList<>();
        nexo.motor.Recursos rec = nexo.motor.Recursos.carpeta("motor/recursos"); for (String id : nexo.ficha.Ficha.lista(rec.texto(nexo.motor.Recursos.LISTA))) { ids.add(id); nombres.add(rec.ficha(id).nombre); }
        if (ids.size() != nombres.size()) falta("nombres: " + nombres.size() + " de " + ids.size()); BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); Pincel p = new Pincel(i.createGraphics()); Estante e = new Estante(ids, nombres); e.medir(w, h, cm, p); String pieza = w + "x" + h;
        float[] c = e.casilla(), t = e.tapa(), x = e.cerrar(); System.out.printf(Locale.ROOT, "%s: casilla %.1f × %.1f cm, tapa %.1f × %.1f cm, cerrar %.1f × %.1f cm, nombre que más sobra %.2f cm%n", pieza, c[0] / cm, c[1] / cm, t[0] / cm, t[1] / cm, x[2] / cm, x[3] / cm, e.sobra() / cm); if (Math.min(Math.min(t[0], t[1]), Math.min(x[2], x[3])) < cm) falta("algo mide menos de un centímetro"); if (e.sobra() > 0) falta("un nombre no cabe");
        // se pasa entero con el dedo, de lado a lado, y cada libro se puede tocar
        Set<Integer> vistos = new TreeSet<>(); e.abrir(ids.get(0)); long ms = 0; int masVe = 0; for (int k = 0; k < 60; k++) { int[] v = e.ve(); masVe = Math.max(masVe, v[1] - v[0] + 1); for (int gx = 0; gx < w; gx += (int) (cm / 2)) for (int gy = 0; gy < h; gy += (int) (cm / 2)) { int b = e.libro(gx, gy); if (b >= 0) { vistos.add(b); if (b < v[0] || b > v[1]) falta("se toca un libro que no se dibuja"); } } e.abajo(w * .8f, h * .5f, ms); for (int q = 1; q <= 12; q++) { e.mueve(w * (.8f - .02f * q), h * .5f, ms += 48); e.vive(.048f); } if (e.arriba(w * .56f, h * .5f, ms += 120) != -1) falta("pasar el estante eligió un libro"); for (int q = 0; q < 40; q++) { e.vive(.016f); ms += 16; } } if (vistos.size() != ids.size()) falta("solo se alcanzan " + vistos.size() + " de " + ids.size()); System.out.println(pieza + ": se alcanzan " + vistos.size() + " libros; a la vez se dibujan " + masVe + " como mucho");
        e.abrir(ids.get(Math.min(5, ids.size() - 1))); for (int k = 0; k < 90; k++) e.vive(.016f); long n0 = System.nanoTime(); e.dibujar(p); System.out.printf("dibujar: %.1f ms%n", (System.nanoTime() - n0) / 1e6); foto(i, dir, pieza + "-1"); e.abrir(ids.get(ids.size() - 1)); for (int k = 0; k < 90; k++) e.vive(.016f); e.dibujar(p); foto(i, dir, pieza + "-2");
        int b = e.libro(w * .5f, h * .4f); if (b >= 0) { e.abajo(w * .5f, h * .4f, ms); e.dibujar(p); int r = e.arriba(w * .5f, h * .4f, ms + 60); if (r != b) falta("el toque eligió " + r + " y no " + b); int n = 0; while (!e.vive(.016f)) if (++n == 16) { e.dibujar(p); foto(i, dir, pieza + "-3"); } } if (!faltan.isEmpty()) falta("sin dibujo de tapa: " + faltan); System.out.println(faltas == 0 ? "estante: sin faltas" : "estante: " + faltas + " faltas");
    }
    static void foto(BufferedImage i, File d, String n) throws Exception { javax.imageio.ImageIO.write(i, "png", new File(d, "estante-" + n + ".png")); }
}
