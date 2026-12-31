package com.codecinis.publicar;

import com.codecinis.cargador.Firma;
import com.codecinis.cargador.Red;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Pone la dirección y la llave pública de verdad en el cargador ya compilado. Uso: Sella DIRECCION LLAVE_PUBLICA ENTRADA.jar SALIDA.jar */
public final class Sella {
    public static void main(String[] a) throws Exception {
        try {
            sella(a[0], a[1], Path.of(a[2]), Path.of(a[3]));
            System.out.println("Listo: " + Path.of(a[3]).toAbsolutePath());
        } catch (Publica.No e) {
            System.err.println("NO SE HIZO: " + e.getMessage());
            System.exit(1);
        }
    }

    public static void sella(String direccion, String llave, Path de, Path a) throws Exception {
        if (!direccion.startsWith("https://")) throw new Publica.No("la dirección de verdad va con https");
        try {
            new Red(direccion);
        } catch (IOException e) {
            throw new Publica.No(e.getMessage());
        }
        try {
            if (Firma.llaves(llave).isEmpty()) throw new Publica.No("falta la llave pública");
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new Publica.No("eso no es una llave pública Ed25519");
        }
        Path t = Files.createTempFile("codecinis", ".jar");
        try (ZipFile z = new ZipFile(de.toFile()); ZipOutputStream s = new ZipOutputStream(Files.newOutputStream(t))) {
            for (ZipEntry e : Collections.list(z.entries())) {
                if (e.isDirectory()) continue;
                s.putNextEntry(new ZipEntry(e.getName()));
                s.write(e.getName().equals("cargador.properties") ? ("direccion=" + direccion + "\ncanal=pruebas\nllaves=" + llave + "\n").getBytes(StandardCharsets.UTF_8) : z.getInputStream(e).readAllBytes());
                s.closeEntry();
            }
        }
        Files.move(t, a, StandardCopyOption.REPLACE_EXISTING);
    }
}
