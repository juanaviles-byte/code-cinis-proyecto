package nexo.red;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.util.*;

/** Lado del PC: ofrece la app nueva que hay en su carpeta y la entrega por partes. Lo usan el simulador y, más adelante, el mod. */
public final class Reparto {
    private final File carpeta; private File apk; private Version version; private long visto;

    public Reparto(File carpeta) { this.carpeta = carpeta; }

    /** Lee «actualizacion.properties». Si el archivo no calza con su huella, no se ofrece. */
    public synchronized Version hay() {
        try {
            File f = new File(carpeta, "actualizacion.properties"); if (!f.isFile()) return version = null;
            Properties p = new Properties(); try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(r); }
            String a = p.getProperty("archivo", ""); if (!a.matches("[0-9A-Za-z.-]{1,60}")) return version = null; // solo un nombre: nunca otra carpeta
            File n = new File(carpeta, a); if (!n.isFile() || n.length() > Version.TOPE) return version = null;
            int codigo = Integer.parseInt(p.getProperty("codigo", "0").trim()); long marca = n.lastModified() * 31 + n.length();
            byte[] h = version != null && n.equals(apk) && marca == visto ? version.huella : huella(n);
            if (!hexa(h).equalsIgnoreCase(p.getProperty("huella", "").trim())) return version = null;
            Version v = new Version(codigo, (int) n.length(), h, p.getProperty("nombre", ""), p.getProperty("novedades", "")); apk = n; visto = marca; return version = v.sana() ? v : null;
        } catch (IOException | IllegalArgumentException e) { return version = null; }
    }
    public Mensaje oferta() { return Version.mensaje(hay()); }

    /** Respuesta a lo que pide la tablet, o nulo si el mensaje no era para esto. */
    public synchronized Mensaje atender(Mensaje m) {
        if (m.tipo == Tipos.BUSCA_VERSION) return oferta(); if (m.tipo != Tipos.PIDE_PARTE) return null;
        if (m.datos.length != 8) return Version.mensaje(null); int desde = ByteBuffer.wrap(m.datos).getInt(4); if (version == null) hay(); Version v = version;
        if (v == null || v.codigo != m.id() || desde < 0 || desde >= v.largo) return oferta();
        try (RandomAccessFile r = new RandomAccessFile(apk, "r")) { byte[] d = new byte[4 + Math.min(Version.TROZO, v.largo - desde)]; ByteBuffer.wrap(d).putInt(desde); r.seek(desde); r.readFully(d, 4, d.length - 4); return Mensaje.conId(Tipos.PARTE, v.codigo, d); }
        catch (IOException e) { return Version.mensaje(null); }
    }

    static byte[] huella(File f) throws IOException {
        try (InputStream s = Files.newInputStream(f.toPath())) { MessageDigest d = MessageDigest.getInstance("SHA-256"); byte[] b = new byte[1 << 16]; int n; while ((n = s.read(b)) > 0) d.update(b, 0, n); return d.digest(); }
        catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static String hexa(byte[] h) { StringBuilder s = new StringBuilder(); for (byte b : h) s.append(String.format("%02x", b)); return s.toString(); }
}
