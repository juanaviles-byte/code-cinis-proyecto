package nexo.red;

import java.io.*;
import java.util.Properties;

/** Guarda el nombre secreto de este PC y las tablets vinculadas. Nunca guarda lo que se escribe. */
public final class ClavesArchivo implements Vinculo.Claves {
    private final File archivo;
    private final Properties p = new Properties();

    public ClavesArchivo(File archivo) throws IOException {
        this.archivo = archivo;
        if (archivo.exists()) try (InputStream e = new FileInputStream(archivo)) { p.load(e); }
        if (p.getProperty("id") == null) { p.setProperty("id", hex(Cripto.azar(16))); grabar(); }
    }

    public byte[] id() { return bytes(p.getProperty("id")); }
    @Override public synchronized byte[] buscar(byte[] otro) { String s = p.getProperty("v." + hex(otro)); return s == null ? null : bytes(s); }
    @Override public synchronized void guardar(byte[] otro, byte[] clave) { p.setProperty("v." + hex(otro), hex(clave)); try { grabar(); } catch (IOException e) { /* se pedirá el código de nuevo */ } }
    public synchronized void olvidarTodo() throws IOException { p.keySet().removeIf(k -> k.toString().startsWith("v.")); grabar(); }

    private void grabar() throws IOException {
        File dir = archivo.getAbsoluteFile().getParentFile();
        if (dir != null) dir.mkdirs();
        File nuevo = new File(archivo.getPath() + ".nuevo");
        try (OutputStream s = new FileOutputStream(nuevo)) { p.store(s, "Nexo Arcano"); }
        java.nio.file.Files.move(nuevo.toPath(), archivo.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    public static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16)); return s.toString(); }
    public static byte[] bytes(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }
}
