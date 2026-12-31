package nexo.vista;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import nexo.motor.*;
import nexo.nuevo.*;

/** Las páginas del juego en el PC, sobre el motor de verdad de cada vista. DATOS dice de dónde salen los del juego; sin eso, van vacías. TOCA=x,y toca ahí antes de la foto. VARIAS=dato=a~dato=b saca una con cada uno. «pagina=tapa» es el libro cerrado. */
final class Paginas implements Pincel {
    interface Vuelta { void pasa(Escenario s); } interface Foto { BufferedImage toma(); }
    private Graphics2D g; private final Font f; private final Deque<Shape> s = new ArrayDeque<>(); private Paginas(Font f) { this.f = f; }
    @Override public void caja(float x, float y, float w, float h, int c) { g.setColor(new Color(c, true)); int a = Math.round(x), b = Math.round(y); g.fillRect(a, b, Math.max(1, Math.round(x + w) - a), Math.max(1, Math.round(y + h) - b)); }
    @Override public void trama(int[] px, int l, float x, float y, float w, float h, float k) { BufferedImage i = new BufferedImage(l, l, 2); i.setRGB(0, 0, l, l, px, 0, l); g.setPaint(new TexturePaint(i, new Rectangle(Math.round(x), Math.round(y), Math.round(l * k), Math.round(l * k)))); g.fillRect(Math.round(x), Math.round(y), Math.round(w), Math.round(h)); }
    @Override public void texto(String t, float x, float y, float a, int c) { g.setFont(f.deriveFont(a)); g.setColor(new Color(c, true)); g.drawString(t, x, y); } @Override public float ancho(String t, float a) { return (float) f.deriveFont(a).getStringBounds(t, g.getFontRenderContext()).getWidth(); }
    @Override public void recorta(float x, float y, float w, float h) { s.push(g.getClip()); g.clipRect(Math.round(x), Math.round(y), Math.round(w), Math.round(h)); } @Override public void suelta() { g.setClip(s.pop()); }

    /** Para mirar «prestada1»: la ficha que venga en DATOS, o en blanco. */ static void prestada() throws IOException { String f = ""; if (System.getenv("DATOS") != null) for (String l : Files.readAllLines(Paths.get(System.getenv("DATOS")), StandardCharsets.UTF_8)) if (l.startsWith("ficha=")) f = l.substring(6); Prestada.presta(f); }
    static Estilo estilo(String id, boolean cubos) throws IOException {
        Recursos rec = Recursos.carpeta(cubos ? "bloques/recursos" : "motor/recursos"); nexo.ficha.Ficha f = rec.ficha(id); int[] t = f.brasa[nexo.ficha.Ficha.VIVA]; if (!cubos) try (InputStream e = rec.abrir("aspectos/" + id + ".txt")) { Aspecto a = Aspecto.leer(e, f); return Estilo.libro(a.papelI, a.papelD, a.tintaD, a.cuero & 0xffffff, a.metal, t[3], t[4]); }
        int panel = 0xc6c6c6, boton = 0x6b6b6b; for (String l : rec.texto("clases/" + id + ".txt").split("\r?\n")) { if (l.startsWith("panel ")) panel = Integer.parseInt(l.substring(6).trim(), 16); else if (l.startsWith("boton ")) boton = Integer.parseInt(l.substring(6).trim(), 16); } return Estilo.cubos(panel, boton, t[3], t[4]);
    }
    /** Una foto de cada página que empiece así; «todas» son todas. */
    static void fotos(String cual, String clase, boolean cubos, int w, int h, String dir, Vuelta abre, Runnable cuadro, Foto foto) throws Exception {
        String base = "comun/recursos/datos"; Datos d = new Datos(); if (System.getenv("DATOS") != null) for (String l : Files.readAllLines(Paths.get(System.getenv("DATOS")), StandardCharsets.UTF_8)) d.llega(l);
        Textos t = new Textos(new Textos.Trae() { public String texto(String n) throws IOException { return new String(Files.readAllBytes(Paths.get(base, n)), StandardCharsets.UTF_8); } public Textos.Foto foto(String n) throws IOException { return Textos.Foto.leer(Files.readAllBytes(Paths.get(base, n))); } });
        Cuaderno c = new Cuaderno(d, t, new Cuaderno.Fuera() { public boolean pedir(String q, byte[] b) { System.out.println("  pide " + q); return true; } public void cerrar() { System.out.println("  cierra"); } public void toque() { } }); c.estilo(estilo(clase, cubos), clase); c.medir(w, h, 82); c.tapa(cual.equals("tapa")); c.abrir(); abre.pasa(c.foro);
        Paginas p = new Paginas(Font.createFont(Font.TRUETYPE_FONT, new File("app/res/font/jersey.ttf"))); BufferedImage nada = new BufferedImage(w, h, 2); boolean todas = cual.equals("todas");
        String[] varias = System.getenv("VARIAS") == null ? new String[] {""} : System.getenv("VARIAS").split("~"); for (String n : c.nombres()) for (int v = 0; v < varias.length; v++) { if (!todas && !c.tapa() && !n.startsWith(cual)) continue; d.llega(varias[v]); c.ir(n); for (int k = 0; k < 230; k++) { if (k % 3 == 0) { p.g = nada.createGraphics(); p.g.setClip(0, 0, w, h); c.dibujar(p, 1 / 20f); p.g.dispose(); } if (k == 130 && System.getenv("TOCA") != null) { String[] z = System.getenv("TOCA").split(","); float x = Float.parseFloat(z[0]) * w, y = Float.parseFloat(z[1]) * h; c.abajo(x, y, 1000); c.arriba(x, y, 1050); } cuadro.run(); }
            BufferedImage i = foto.toma(); p.g = i.createGraphics(); p.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); p.g.setClip(0, 0, w, h); c.dibujar(p, 1 / 60f); BufferedImage m = new BufferedImage(w / 2, h / 2, 1); m.createGraphics().drawImage(i.getScaledInstance(w / 2, h / 2, Image.SCALE_SMOOTH), 0, 0, null); javax.imageio.ImageIO.write(m, "png", new File(dir, (cubos ? "b" : "l") + (h > w ? "-par-" : "-aco-") + n.replace(' ', '_').replace("é", "e").replace("á", "a").replace("í", "i") + (c.tapa() ? "tapa" : "") + (varias.length > 1 ? "-" + v : "") + ".png")); System.out.printf("%s: %d caras, quieta %s%n", n, c.foro.bulto == null ? 0 : c.foro.bulto.cuantas, c.quieto()); }
        abre.pasa(null);
    }
}
