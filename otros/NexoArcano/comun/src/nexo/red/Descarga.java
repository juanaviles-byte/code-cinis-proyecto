package nexo.red;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Lado de la tablet: recibe la app nueva por partes. Pide una y espera, así el libro sigue andando.
 * Si la conexión se corta, continúa donde iba. Solo entrega el archivo si su huella calza.
 * El PC no ofrece nada por su cuenta: aquí se pregunta, siempre con el número de la edición, y lo que sea de otra no cuenta.
 */
public final class Descarga {
    public interface Oyente { void nueva(Version v); void alDia(boolean pregunte); void avance(int porCiento); void lista(Version v, File apk); void fallo(String motivo); }
    public interface Envio { boolean enviar(Mensaje m); }
    private final File carpeta; private final int edicion; private final long tengo; private final Envio envio; private final Oyente oyente; private Version version; private boolean activa, pregunte; private int avisado;

    public Descarga(File carpeta, int edicion, long tengo, Envio envio, Oyente oyente) { this.carpeta = carpeta; this.edicion = edicion; this.tengo = tengo; this.envio = envio; this.oyente = oyente; }

    private File nombre(Version v, String fin) { return new File(carpeta, "app-" + v.codigo + "-" + Reparto.hexa(Arrays.copyOf(v.huella, 6)) + fin); }
    private File parte() { return nombre(version, ".parte"); }
    /** Quita restos de otras versiones. Solo toca los archivos que crea esta clase. */
    private void limpiar() { File[] f = carpeta.listFiles(); if (f != null) for (File x : f) if (x.getName().matches("app-\\d+-[0-9a-f]{12}\\.(parte|apk)") && (version == null || !x.equals(parte()) && !x.equals(nombre(version, ".apk")))) x.delete(); }

    /** Falso si no hay PC conectado. */
    public synchronized boolean buscar() { pregunte = true; if (preguntar()) return true; pregunte = false; return false; }
    /** Lo mismo, sin que nadie lo pida: al unirse al PC. También retoma lo que quedó a medias. */ public synchronized void alUnirse() { preguntar(); }
    private boolean preguntar() { return envio.enviar(new Mensaje(Tipos.BUSCA_VERSION, new byte[] {(byte) edicion})); }
    public synchronized void empezar() { if (version == null || activa) return; File a = nombre(version, ".apk"); if (a.isFile()) { oyente.lista(version, a); return; } activa = true; avisado = -1; pedir(); }

    /** Verdadero si el mensaje era para esto. */
    public synchronized boolean llego(Mensaje m) {
        if (m.tipo == Tipos.VERSION_NUEVA) { oferta(Version.leer(m)); return true; }
        if (m.tipo != Tipos.PARTE) return false;
        if (!activa || m.datos.length < 9 || m.id() != version.codigo) return true;
        File p = parte(); int desde = ByteBuffer.wrap(m.datos).getInt(4), n = m.datos.length - 8; if (desde != p.length()) return true; // repetida o de otro intento
        if (n > Version.TROZO || n > version.largo - desde) { p.delete(); falla("El envío llegó dañado."); return true; }
        try (FileOutputStream s = new FileOutputStream(p, true)) { s.write(m.datos, 8, n); } catch (IOException e) { p.delete(); falla("No pude guardarla. Revisa si queda espacio."); return true; }
        pedir(); return true;
    }
    private void oferta(Version v) {
        boolean pregunta = pregunte; pregunte = false; if (v != null && v.edicion != edicion) v = null;
        if (v == null || v.codigo <= tengo) { boolean iba = activa; activa = false; version = null; if (v != null) limpiar(); if (iba) oyente.fallo("El PC ya no tiene esa versión."); else oyente.alDia(pregunta); return; }
        boolean otra = !v.misma(version); version = v; limpiar(); if (activa) { if (otra) avisado = -1; pedir(); } else oyente.nueva(v);
    }
    private void pedir() {
        File p = parte(); if (!carpeta.isDirectory() && !carpeta.mkdirs()) { falla("No pude guardarla."); return; } if (p.length() > version.largo) p.delete(); int va = (int) p.length();
        if (va == version.largo) { terminar(p); return; }
        int c = (int) (va * 100L / version.largo); if (c != avisado) { avisado = c; oyente.avance(c); }
        envio.enviar(Mensaje.conId(Tipos.PIDE_PARTE, version.codigo, ByteBuffer.allocate(5).putInt(va).put((byte) edicion).array())); // si no sale, sigue al volver la conexión: «alUnirse» pregunta de nuevo
    }
    private void terminar(File p) {
        File a = nombre(version, ".apk"); boolean calza; try { calza = Arrays.equals(Reparto.huella(p), version.huella); } catch (IOException e) { calza = false; }
        if (!calza) { p.delete(); falla("El archivo no llegó sano. No instalé nada."); return; } if (!p.renameTo(a)) { falla("No pude guardarla."); return; }
        activa = false; oyente.avance(100); oyente.lista(version, a);
    }
    private void falla(String t) { activa = false; oyente.fallo(t); }
}
