package com.codecinis.cargador;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.LongConsumer;

/**
 * Solo descarga, desde una dirección y por HTTPS. No manda nada del jugador: ni su nombre, ni su versión, ni qué mods usa.
 * Localhost vale sin HTTPS para las pruebas.
 */
public final class Red {
    private final URI base;

    public Red(String direccion) throws IOException {
        try {
            base = URI.create(direccion.trim());
        } catch (IllegalArgumentException e) {
            throw new IOException("dirección mal escrita");
        }
        if (!direccion.trim().endsWith("/") || base.getHost() == null || !segura(base)) throw new IOException("la dirección debe ser https y terminar en «/»");
    }

    private static boolean local(URI u) { return "localhost".equals(u.getHost()) || "127.0.0.1".equals(u.getHost()); }

    private boolean segura(URI u) {
        if (u.getHost() == null || u.getUserInfo() != null) return false;
        if ("http".equals(u.getScheme())) return local(u) && local(base);
        if (!"https".equals(u.getScheme())) return false;
        // GitHub entrega los archivos de una versión desde su otro dominio.
        return u.getHost().equalsIgnoreCase(base.getHost()) || base.getHost().equals("github.com") && u.getHost().endsWith(".githubusercontent.com");
    }

    private HttpURLConnection abre(String archivo, int espera) throws IOException {
        URI u = base.resolve(archivo);
        for (int salto = 0; salto < 5; salto++) {
            if (!segura(u)) throw new IOException("salto a una dirección que no es la nuestra");
            HttpURLConnection c = (HttpURLConnection) new URL(u.toString()).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(espera);
            c.setReadTimeout(espera);
            c.setRequestProperty("User-Agent", "codecinis");
            c.setRequestProperty("Cache-Control", "no-cache");
            c.setRequestProperty("Accept-Encoding", "identity");
            int r = c.getResponseCode();
            if (r == 200) return c;
            String a = r >= 300 && r < 400 ? c.getHeaderField("Location") : null;
            c.disconnect();
            if (a == null) throw new IOException("respuesta " + r);
            try {
                u = u.resolve(a);
            } catch (IllegalArgumentException e) {
                throw new IOException("salto mal escrito");
            }
        }
        throw new IOException("demasiados saltos");
    }

    public byte[] trae(String archivo, int maximo) throws IOException {
        HttpURLConnection c = abre(archivo, 4500);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            for (int n; (n = in.read(b)) > 0; ) {
                if (s.size() + n > maximo) throw new IOException("más grande de lo que debe");
                s.write(b, 0, n);
            }
            return s.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    /** Baja a {@code destino} y corta si no mide justo lo firmado. La huella la revisa quien llama. */
    public void baja(String archivo, Path destino, long tamano, LongConsumer avance) throws IOException {
        HttpURLConnection c = abre(archivo, 15000);
        long van = 0;
        try (InputStream in = c.getInputStream(); OutputStream s = Files.newOutputStream(destino)) {
            byte[] b = new byte[1 << 15];
            for (int n; (n = in.read(b)) > 0; ) {
                if ((van += n) > tamano) throw new IOException("más grande de lo firmado");
                s.write(b, 0, n);
                avance.accept(van);
            }
        } finally {
            c.disconnect();
        }
        if (van != tamano) throw new IOException("se cortó en " + van + " de " + tamano);
    }
}
