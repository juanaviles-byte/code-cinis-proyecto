package com.codecinis.cargador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Busca un JAR de Code Cinis puesto a mano en {@code mods}. Solo mira: no borra ni mueve nada. */
public final class Sueltos {
    public record Suelto(String archivo, String version) { }
    private static final Pattern DATO = Pattern.compile("^\\s*(modId|version)\\s*=\\s*[\"']([^\"']*)[\"'].*");

    private Sueltos() { }

    /** El de versión más alta, o nulo si no hay. */
    public static Suelto busca(Path mods) {
        Suelto mejor = null;
        try (DirectoryStream<Path> d = Files.newDirectoryStream(mods, "*.jar")) {
            for (Path p : d) {
                String v = version(p);
                if (v != null && (mejor == null || Version.compara(v, mejor.version) > 0)) mejor = new Suelto(p.getFileName().toString(), v);
            }
        } catch (IOException e) {
            // Sin carpeta de mods no hay nada que avisar.
        }
        return mejor;
    }

    /** La versión si ese JAR trae el mod «codecinis»; nulo si es otro. Un mod que solo lo nombra como dependencia no cuenta. */
    public static String version(Path jar) {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            ZipEntry e = z.getEntry("META-INF/mods.toml");
            if (e == null) return null;
            boolean mod = false;
            String id = "", v = "";
            for (String l : (new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8) + "\n[[fin]]").split("\n")) {
                if (l.trim().startsWith("[")) {
                    if (mod && id.equals("codecinis")) return v.contains("${") ? delManifiesto(z) : v;
                    mod = l.trim().startsWith("[[mods]]");
                    id = v = "";
                }
                Matcher m = DATO.matcher(l);
                if (mod && m.matches()) if (m.group(1).equals("modId")) id = m.group(2); else v = m.group(2);
            }
        } catch (IOException | RuntimeException e) {
            // Un archivo roto en «mods» es asunto de Forge.
        }
        return null;
    }

    private static String delManifiesto(ZipFile z) throws IOException {
        ZipEntry e = z.getEntry("META-INF/MANIFEST.MF");
        if (e != null) for (String l : new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) if (l.startsWith("Implementation-Version: ")) return l.substring(24).trim();
        return "0";
    }
}
