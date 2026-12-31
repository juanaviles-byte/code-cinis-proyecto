package nexo.enlace;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Properties;

/** La app general viaja dentro de Code Cinis. Esto la saca a una carpeta del jugador, desde donde «Reparto» se la entrega a quien la pida. Solo toca el archivo de esa edición. No sabe nada de Minecraft. */
public final class Entrega {
    public static final String DENTRO = "nexo_entrega", FICHA = nexo.red.Reparto.ficha(1), AUTOR = "edicion-del-autor";
    /** Un archivo de adentro de Code Cinis, o nulo si no viene. */
    public interface Trae { InputStream abre(String nombre) throws IOException; }
    private Entrega() { }

    /** El PC del autor manda además los datos que solo entiende su edición. Las descargas no dependen de esto: cada edición pide la suya. */
    public static boolean delAutor(File casa) { return new File(casa, AUTOR).exists(); }

    /** En ese archivo pueden venir nombres de libro que la edición del autor conoce de otra forma, «del juego=de la app», uno por línea. */
    public static java.util.Map<String, String> nombres(File casa) { java.util.Map<String, String> m = new java.util.HashMap<>(); try (InputStream s = new FileInputStream(new File(casa, AUTOR))) { lee(s).forEach((a, b) -> m.put(a.toString().trim(), b.toString().trim())); } catch (IOException e) { } return m; }
    /** El mismo lector, con esos nombres puestos. */
    public static Lector con(Lector l, java.util.Map<String, String> nombres) {
        if (nombres.isEmpty()) return l;
        return new Lector() { public int cambio() { return l.cambio(); } public java.util.Map<String, String> datos() { java.util.Map<String, String> d = l.datos(); String n = d == null ? null : nombres.get(d.get("libro")); if (n == null) return d; d = new java.util.HashMap<>(d); d.put("libro", n); return d; } };
    }

    /** Devuelve qué hizo: «nada», «igual», «mayor», «mala» o «copiada». Primero el APK completo y revisado; la ficha, al final. */
    public static String copia(Trae trae, File carpeta) throws IOException {
        byte[] f; try (InputStream s = trae.abre(FICHA)) { if (s == null) return "nada"; f = s.readAllBytes(); }
        Properties p = lee(new ByteArrayInputStream(f)); String a = p.getProperty("archivo", ""), h = p.getProperty("huella", "").trim(); if (!a.matches("[0-9A-Za-z.-]{1,60}") || !a.endsWith(".apk") || !p.getProperty("edicion", "").trim().equals("1") || ajeno(carpeta, a)) return "mala";
        File ya = new File(carpeta, FICHA); if (ya.isFile()) { Properties v; try (InputStream s = new FileInputStream(ya)) { v = lee(s); } File n = new File(carpeta, v.getProperty("archivo", "-").replaceAll("[^0-9A-Za-z.-]", "")); if (n.isFile() && huella(n).equalsIgnoreCase(v.getProperty("huella", "").trim())) { if (codigo(v) > codigo(p)) return "mayor"; if (h.equalsIgnoreCase(v.getProperty("huella", "").trim())) return "igual"; } }
        Files.createDirectories(carpeta.toPath()); File t = new File(carpeta, "llega.tmp"); try (InputStream s = trae.abre(a)) { if (s == null) return "mala"; Files.copy(s, t.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        if (!huella(t).equalsIgnoreCase(h)) { t.delete(); return "mala"; }
        Files.move(t.toPath(), new File(carpeta, a).toPath(), StandardCopyOption.REPLACE_EXISTING); Files.write(t.toPath(), f); Files.move(t.toPath(), ya.toPath(), StandardCopyOption.REPLACE_EXISTING); return "copiada";
    }
    /** Verdadero si ese nombre de archivo ya es de otra edición: no se pisa. */
    private static boolean ajeno(File carpeta, String a) throws IOException { File[] l = carpeta.listFiles((d, n) -> n.matches("actualizacion-\\d\\.properties") && !n.equals(FICHA)); if (l != null) for (File f : l) try (InputStream s = new FileInputStream(f)) { if (a.equalsIgnoreCase(lee(s).getProperty("archivo", "").trim())) return true; } return false; }
    private static Properties lee(InputStream s) throws IOException { Properties p = new Properties(); try { p.load(new InputStreamReader(s, StandardCharsets.UTF_8)); } catch (IllegalArgumentException e) { return new Properties(); } return p; }
    private static int codigo(Properties p) { try { return Integer.parseInt(p.getProperty("codigo", "0").trim()); } catch (NumberFormatException e) { return 0; } }
    private static String huella(File f) throws IOException { try (InputStream s = new FileInputStream(f)) { MessageDigest d = MessageDigest.getInstance("SHA-256"); byte[] b = new byte[1 << 16]; int n; while ((n = s.read(b)) > 0) d.update(b, 0, n); StringBuilder t = new StringBuilder(); for (byte x : d.digest()) t.append(String.format("%02x", x)); return t.toString(); } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); } }
}
