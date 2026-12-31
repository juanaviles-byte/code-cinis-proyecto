package com.codecinis.cargador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que se sabe de una versión, firmado. La primera línea es {@code firma=…}; la firma cubre todos los bytes que siguen.
 * El mismo archivo es el índice que se descarga y la ficha que queda junto al JAR, así se revisa otra vez al abrir.
 */
public final class Ficha {
    public static final int MAXIMO = 64 * 1024;
    /** Tope de cordura: ningún JAR nuestro llega a esto. */
    public static final long JAR_MAXIMO = 200L << 20;
    public record Trozo(String desde, String archivo, long tamano, String sha256) { }

    public final byte[] bytes;
    public final String version, canal, archivo, sha256;
    public final long tamano;
    /** Número de la forma en que se guardan los datos. Si sube, antes de abrir un mundo se copia lo nuestro. */
    public final int datos;
    public final List<String> notas = new ArrayList<>();
    /** Nulo si no trae parche. */
    public final Trozo parche;

    private Ficha(byte[] bytes, Map<String, String> m) throws IOException {
        this.bytes = bytes;
        if (!"1".equals(m.get("formato")) || !"codecinis".equals(m.get("mod")) || !"1.20.1".equals(m.get("minecraft"))) throw new IOException("la ficha es de otra cosa");
        version = m.getOrDefault("version", "");
        canal = m.getOrDefault("canal", "");
        archivo = m.getOrDefault("archivo", "");
        sha256 = m.getOrDefault("sha256", "");
        if (!Version.vale(version) || !archivo.equals(jar(version)) || !sha256.matches("[0-9a-f]{64}")) throw new IOException("ficha incompleta");
        tamano = numero(m.get("tamano"));
        datos = (int) numero(m.getOrDefault("datos", "1"));
        for (int i = 1; i <= 3; i++) if (m.containsKey("nota." + i)) notas.add(m.get("nota." + i));
        if (m.containsKey("parche.desde")) {
            String d = m.get("parche.desde");
            parche = new Trozo(d, m.getOrDefault("parche.archivo", ""), numero(m.get("parche.tamano")), m.getOrDefault("parche.sha256", ""));
            if (!Version.vale(d) || !parche.archivo.equals("codecinis-" + d + "-a-" + version + ".parche")) throw new IOException("parche mal anotado");
        } else parche = null;
    }

    public static String jar(String version) { return "codecinis-" + version + ".jar"; }
    public static String ficha(String version) { return "codecinis-" + version + ".ficha"; }

    private static long numero(String s) throws IOException {
        try {
            long n = Long.parseLong(s);
            if (n > 0 && n <= JAR_MAXIMO) return n;
        } catch (NumberFormatException e) {
            // cae abajo
        }
        throw new IOException("número fuera de lugar en la ficha");
    }

    /** Falla si la firma no calza: nada de lo que dice se mira antes de comprobarla. */
    public static Ficha lee(byte[] b, List<PublicKey> llaves) throws IOException {
        int fin = 0;
        while (fin < b.length && fin < 200 && b[fin] != '\n') fin++;
        String una = new String(b, 0, fin, StandardCharsets.US_ASCII).trim();
        byte[] firma;
        try {
            if (b.length > MAXIMO || !una.startsWith("firma=")) throw new IOException("no es una ficha");
            firma = Base64.getDecoder().decode(una.substring(6));
        } catch (IllegalArgumentException e) {
            throw new IOException("firma ilegible");
        }
        if (fin >= b.length || !Firma.calza(llaves, b, fin + 1, firma)) throw new IOException("la firma no calza");
        Map<String, String> m = new HashMap<>();
        for (String l : new String(b, fin + 1, b.length - fin - 1, StandardCharsets.UTF_8).split("\n")) {
            int i = l.indexOf('=');
            if (i > 0 && !l.startsWith("#")) m.put(l.substring(0, i).trim(), l.substring(i + 1).trim());
        }
        return new Ficha(b, m);
    }
}
