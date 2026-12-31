package com.codecinis.cargador;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Antes de que una versión cambie la forma de guardar, copia lo nuestro de ese mundo. El mundo solo se lee. */
public final class Copias {
    private static final int GUARDA = 3;

    private Copias() { }

    /** @return la carpeta de la copia, o nulo si no hacía falta */
    public static Path guarda(Path versiones, Path mundo, int datos) throws IOException {
        Path real = mundo.toAbsolutePath().normalize();
        Path suya = versiones.resolve("copias").resolve(real.getFileName().toString().replaceAll("[^\\p{Alnum} _-]", "_") + "-" + Integer.toHexString(real.toString().hashCode()));
        Path marca = suya.resolve("datos.txt");
        String antes = Files.exists(marca) ? Files.readString(marca).trim() : "sin-anotar";
        if (antes.equals(String.valueOf(datos))) return null;
        List<Path> l = new ArrayList<>();
        junta(l, real.resolve("data"), "codecinis*.dat");
        // Lo de cada jugador (clase, libro, brasa) va dentro de su archivo del mundo.
        junta(l, real.resolve("playerdata"), "*.dat");
        Path a = null;
        if (!l.isEmpty()) {
            a = suya.resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + "-datos-" + antes);
            for (Path p : l) {
                Path d = a.resolve(real.relativize(p).toString());
                Files.createDirectories(d.getParent());
                Files.copy(p, d, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            }
            viejas(suya);
        }
        Files.createDirectories(suya);
        Files.writeString(marca, String.valueOf(datos));
        return a;
    }

    private static void junta(List<Path> l, Path d, String que) throws IOException {
        if (Files.isDirectory(d)) try (DirectoryStream<Path> s = Files.newDirectoryStream(d, que)) { s.forEach(l::add); }
    }

    /** Se quedan las tres últimas de cada mundo. */
    private static void viejas(Path suya) throws IOException {
        List<Path> c;
        try (var s = Files.list(suya)) { c = s.filter(Files::isDirectory).sorted().toList(); }
        for (int i = 0; i < c.size() - GUARDA; i++) try (var s = Files.walk(c.get(i))) {
            for (Path p : s.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }
}
