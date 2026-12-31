package nexo.red;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.util.*;

/**
 * Lado del PC: contesta si hay una app nueva y la entrega por partes. Lo usan el simulador y el mod.
 * Cada edición tiene su propio archivo y nunca se mira el de la otra. Si no se sabe cuál pregunta, no hay nada.
 */
public final class Reparto {
    private static final class Una { File apk; Version version; long visto; }
    private final File carpeta; private final Map<Integer, Una> una = new HashMap<>();

    public Reparto(File carpeta) { this.carpeta = carpeta; }

    /** El archivo donde se publica esa edición. */
    public static String ficha(int edicion) { return "actualizacion-" + edicion + ".properties"; }

    /** Lee el archivo de esa edición, que además debe decir que es la suya. Si el APK no calza con su huella, no se ofrece. */
    public synchronized Version hay(int edicion) {
        if (edicion < 1 || edicion > 9) return null; Una u = una.computeIfAbsent(edicion, k -> new Una());
        try {
            File f = new File(carpeta, ficha(edicion)); if (!f.isFile()) return u.version = null;
            Properties p = new Properties(); try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(r); }
            if (!p.getProperty("edicion", "").trim().equals(String.valueOf(edicion))) return u.version = null;
            String a = p.getProperty("archivo", ""); if (!a.matches("[0-9A-Za-z.-]{1,60}")) return u.version = null; // solo un nombre: nunca otra carpeta
            File n = new File(carpeta, a); if (!n.isFile() || n.length() > Version.TOPE) return u.version = null;
            int codigo = Integer.parseInt(p.getProperty("codigo", "0").trim()); long marca = n.lastModified() * 31 + n.length();
            byte[] h = u.version != null && n.equals(u.apk) && marca == u.visto ? u.version.huella : huella(n);
            if (!hexa(h).equalsIgnoreCase(p.getProperty("huella", "").trim())) return u.version = null;
            Version v = new Version(codigo, (int) n.length(), h, edicion, p.getProperty("nombre", ""), p.getProperty("novedades", "")); u.apk = n; u.visto = marca; return u.version = v.sana() ? v : null;
        } catch (IOException | IllegalArgumentException e) { return u.version = null; }
    }
    /** Respuesta a lo que pide la app, o nulo si el mensaje no era para esto. Una app de antes no dice su edición: para ella no hay nada, tampoco las partes. */
    public synchronized Mensaje atender(Mensaje m) {
        if (m.tipo == Tipos.BUSCA_VERSION) return Version.mensaje(m.datos.length == 1 ? hay(m.datos[0]) : null); if (m.tipo != Tipos.PIDE_PARTE) return null;
        if (m.datos.length != 9) return Version.mensaje(null); int desde = ByteBuffer.wrap(m.datos).getInt(4), edicion = m.datos[8]; Una u = una.get(edicion); if (u == null || u.version == null) { hay(edicion); u = una.get(edicion); } Version v = u == null ? null : u.version;
        if (v == null || v.codigo != m.id() || desde < 0 || desde >= v.largo) return Version.mensaje(hay(edicion));
        try (RandomAccessFile r = new RandomAccessFile(u.apk, "r")) { byte[] d = new byte[4 + Math.min(Version.TROZO, v.largo - desde)]; ByteBuffer.wrap(d).putInt(desde); r.seek(desde); r.readFully(d, 4, d.length - 4); return Mensaje.conId(Tipos.PARTE, v.codigo, d); }
        catch (IOException e) { return Version.mensaje(null); }
    }

    static byte[] huella(File f) throws IOException {
        try (InputStream s = Files.newInputStream(f.toPath())) { MessageDigest d = MessageDigest.getInstance("SHA-256"); byte[] b = new byte[1 << 16]; int n; while ((n = s.read(b)) > 0) d.update(b, 0, n); return d.digest(); }
        catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static String hexa(byte[] h) { StringBuilder s = new StringBuilder(); for (byte b : h) s.append(String.format("%02x", b)); return s.toString(); }
}
