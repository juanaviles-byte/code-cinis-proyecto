package com.codecinis.publicar;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.*;

/**
 * Arma el ZIP para jugar, el mismo para todos. Uso: Paquete BASE.zip MODS.txt CONFIG INSTALAR.zip PARTIDAS.zip GUIA.txt SALIDA.zip
 * Los mods salen de BASE y se comparan con las huellas de MODS.txt; de CONFIG entra solo lo de los mods que siguen. No sube nada.
 */
public final class Paquete {
    /** Ajustes que hacen que los dos juegos sean iguales. Nada de rendimiento, historial ni mapas, que son de cada equipo. */
    private static final List<String> AJUSTES = List.of("villagersreborn", "nyctophobia_config.json5", "jade/", "refurbished_furniture", "farmersdelight", "twilightforest", "aether", "artifacts/", "crittersandcompanions", "rightclickharvest", "sophisticated", "curios", "gravestone", "terrablender.toml");
    /** Los pone el programa con que cada uno abre Minecraft, o van aparte. */
    private static final List<String> FUERA = List.of("tl_skin_cape", "codecinis-");

    public static void main(String[] a) throws Exception {
        try { hace(Path.of(a[0]), Path.of(a[1]), Path.of(a[2]), Path.of(a[3]), Path.of(a[4]), Path.of(a[5]), Path.of(a[6])); } catch (IOException e) { System.err.println("NO SE ARMA: " + e.getMessage()); System.exit(1); }
    }

    static void hace(Path base, Path lista, Path config, Path instalar, Path partidas, Path guia, Path salida) throws Exception {
        Map<String, String> mods = new LinkedHashMap<>();
        for (String s : Files.readAllLines(lista)) { String[] p = s.strip().split("\\s+", 3); if (p.length == 3 && p[0].matches("[0-9a-f]{64}") && p[2].endsWith(".jar") && FUERA.stream().noneMatch(p[2]::startsWith)) mods.put(p[2].strip(), p[0]); }
        if (mods.size() < 20) throw new IOException("la lista de mods trae solo " + mods.size());
        Path t = salida.resolveSibling(salida.getFileName() + ".parcial"); int n = 0;
        try (ZipFile b = new ZipFile(base.toFile()); ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(t)))) {
            for (var m : mods.entrySet()) { ZipEntry e = b.getEntry("mods/" + m.getKey()); if (e == null) throw new IOException("falta " + m.getKey() + " en " + base.getFileName()); byte[] q = b.getInputStream(e).readAllBytes(); if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(q)).equals(m.getValue())) throw new IOException(m.getKey() + " no es el de la lista"); junto(z, "mods/" + m.getKey(), q); n++; }
            copia(instalar, z); copia(partidas, z, "saves/"); int c = 0;
            try (Stream<Path> w = Files.walk(config)) { for (Path p : w.filter(Files::isRegularFile).sorted().toList()) { String r = config.relativize(p).toString().replace('\\', '/'); if (r.contains(".antes-de") || AJUSTES.stream().noneMatch(r::startsWith)) continue; pon(z, "config/" + r, Files.readAllBytes(p)); c++; } }
            pon(z, "LEEME.txt", Files.readAllBytes(guia)); System.out.println(n + " mods, " + c + " ajustes");
        } catch (IOException e) { Files.deleteIfExists(t); throw e; }
        Files.move(t, salida, StandardCopyOption.REPLACE_EXISTING); System.out.println("LISTO " + salida.toAbsolutePath() + ", " + Files.size(salida) / (1 << 20) + " MB. No se subio nada.");
    }

    private static void copia(Path zip, ZipOutputStream z) throws IOException { copia(zip, z, ""); }
    private static void copia(Path zip, ZipOutputStream z, String en) throws IOException { try (ZipFile q = new ZipFile(zip.toFile(), StandardCharsets.UTF_8)) { for (ZipEntry e : Collections.list(q.entries())) if (!e.isDirectory()) { byte[] b = q.getInputStream(e).readAllBytes(); if (e.getName().endsWith(".jar")) junto(z, en + e.getName(), b); else pon(z, en + e.getName(), b); } } }
    private static void pon(ZipOutputStream z, String n, byte[] b) throws IOException { z.setMethod(ZipOutputStream.DEFLATED); z.putNextEntry(new ZipEntry(n)); z.write(b); z.closeEntry(); }
    /** Un JAR ya viene comprimido: se guarda tal cual, mas rapido. */
    private static void junto(ZipOutputStream z, String n, byte[] b) throws IOException { CRC32 c = new CRC32(); c.update(b); ZipEntry e = new ZipEntry(n); e.setMethod(ZipEntry.STORED); e.setSize(b.length); e.setCompressedSize(b.length); e.setCrc(c.getValue()); z.putNextEntry(e); z.write(b); z.closeEntry(); }
}
