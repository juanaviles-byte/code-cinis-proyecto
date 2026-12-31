package com.codecinis.publicar;

import com.codecinis.cargador.Ficha;
import com.codecinis.cargador.Firma;
import com.codecinis.cargador.Parche;
import com.codecinis.cargador.Sueltos;
import com.codecinis.cargador.Version;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.PublicKey;
import java.security.Signature;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Revisa, firma y deja la carpeta lista para subir. No sube nada. Uso: Publica JAR NOTAS PRUEBAS CARGADOR LLAVE SALIDA [RESERVADAS]
 */
public final class Publica {
    static final class No extends Exception { No(String s) { super(s); } }

    public static void main(String[] a) throws Exception {
        try {
            hace(Path.of(a[0]), Path.of(a[1]), Path.of(a[2]), Path.of(a[3]), Path.of(a[4]), Path.of(a[5]), a.length > 6 && !a[6].isBlank() ? Path.of(a[6]) : null, Integer.parseInt(System.getenv().getOrDefault("DATOS", "1")));
        } catch (No e) {
            System.err.println("NO SE PUBLICA: " + e.getMessage());
            System.exit(1);
        }
    }

    public static void hace(Path jar, Path notas, Path pruebas, Path cargador, Path llave, Path salida, Path reservadas, int datos) throws Exception {
        Properties p = new Properties();
        try (ZipFile z = new ZipFile(cargador.toFile())) { p.load(new InputStreamReader(z.getInputStream(z.getEntry("cargador.properties")), StandardCharsets.UTF_8)); }
        List<PublicKey> publicas = Firma.llaves(p.getProperty("llaves", ""));
        String canal = p.getProperty("canal");

        String v = Sueltos.version(jar);
        if (v == null) throw new No(jar.getFileName() + " no es Code Cinis");
        if (!Version.vale(v)) throw new No("la versión de mods.toml es «" + v + "»; tiene que ser como 7.3");
        revisaJar(jar);
        List<String> n = Files.readAllLines(notas).stream().map(String::strip).filter(s -> !s.isEmpty()).toList();
        if (n.isEmpty() || n.size() > 3) throw new No("las notas van en una a tres líneas; hay " + n.size());
        for (String s : n) if (s.length() > 60) throw new No("esta nota pasa de 60 letras: " + s);
        if (reservadas != null) {
            for (String r : Files.readAllLines(reservadas)) if (!r.isBlank() && !r.startsWith("#")) for (String s : n)
                if (s.toLowerCase(Locale.ROOT).contains(r.strip().toLowerCase(Locale.ROOT))) throw new No("las notas nombran algo reservado; cambia la línea " + (n.indexOf(s) + 1));
        } else System.out.println("OJO: sin lista de palabras reservadas. Revisa a mano que las notas no nombren clases ocultas ni secretos.");
        revisaPruebas(pruebas);

        Files.createDirectories(salida);
        Path indice = salida.resolve("indice-" + canal + ".txt");
        Ficha antes = Files.exists(indice) ? Ficha.lee(Files.readAllBytes(indice), publicas) : null;
        if (antes != null && Version.compara(v, antes.version) <= 0) throw new No("ya está publicada la " + antes.version + "; esta es la " + v);
        if (antes != null && datos < antes.datos) throw new No("DATOS no puede bajar: la anterior va en " + antes.datos);

        Path destino = salida.resolve(Ficha.jar(v));
        Files.copy(jar, destino, StandardCopyOption.REPLACE_EXISTING);
        StringBuilder c = new StringBuilder("formato=1\nmod=codecinis\nminecraft=1.20.1\ncanal=" + canal + "\nversion=" + v + "\nfecha=" + LocalDate.now() + "\narchivo=" + Ficha.jar(v)
                + "\ntamano=" + Files.size(destino) + "\nsha256=" + Firma.huella(destino) + "\ndatos=" + datos + "\n");
        for (int i = 0; i < n.size(); i++) c.append("nota.").append(i + 1).append('=').append(n.get(i)).append('\n');
        if (antes != null && Files.exists(salida.resolve(antes.archivo)) && Firma.huella(salida.resolve(antes.archivo)).equals(antes.sha256)) {
            Path x = salida.resolve("codecinis-" + antes.version + "-a-" + v + ".parche"), rehecho = Files.createTempFile("codecinis", ".jar");
            HaceParche.hace(salida.resolve(antes.archivo), destino, x);
            Parche.aplica(salida.resolve(antes.archivo), x, rehecho, Files.size(destino));
            boolean bien = Files.mismatch(rehecho, destino) == -1;
            Files.delete(rehecho);
            if (bien && Files.size(x) < Files.size(destino) * 6 / 10) {
                c.append("parche.desde=").append(antes.version).append("\nparche.archivo=").append(x.getFileName()).append("\nparche.tamano=").append(Files.size(x)).append("\nparche.sha256=").append(Firma.huella(x)).append('\n');
                System.out.println("parche desde la " + antes.version + ": " + Math.max(1, Files.size(x) / 1024) + " KB en vez de " + Files.size(destino) / 1024);
            } else Files.delete(x);
        }
        byte[] cuerpo = c.toString().getBytes(StandardCharsets.UTF_8);
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(Llaves.lee(llave));
        s.update(cuerpo);
        ByteArrayOutputStream todo = new ByteArrayOutputStream();
        todo.write(("firma=" + Base64.getEncoder().encodeToString(s.sign()) + "\n").getBytes(StandardCharsets.US_ASCII));
        todo.write(cuerpo);
        // Se comprueba igual que lo hará el juego. Si la llave no es la del cargador, se detiene aquí y no en el PC de nadie.
        try {
            Ficha.lee(todo.toByteArray(), publicas);
        } catch (IOException e) {
            Files.delete(destino);
            throw new No("la llave privada no es la pareja de la que lleva el cargador");
        }
        Path t = salida.resolve("indice.parcial");
        Files.write(t, todo.toByteArray());
        Files.move(t, indice, StandardCopyOption.REPLACE_EXISTING);
        primera(cargador, destino, todo.toByteArray(), v, salida.resolve("instalar-codecinis.zip"));
        System.out.println("LISTA la " + v + " en " + salida.toAbsolutePath() + ". Nada se subió. Sube primero el JAR y el parche; el índice, al final.");
    }

    /** Tiene que ser el JAR para jugar, con la ventana y el aviso de que llegó al menú. */
    private static void revisaJar(Path jar) throws IOException, No {
        try (ZipFile z = new ZipFile(jar.toFile())) {
            if (z.getEntry("com/codecinis/client/AvisoVersion.class") == null || z.getEntry("com/codecinis/ArranqueVersion.class") == null) throw new No("el JAR no trae la ventana de versiones: sin ella nadie podría salir de esta versión");
            int buenos = 0;
            for (ZipEntry e : java.util.Collections.list(z.entries())) if (e.getName().startsWith("com/codecinis/") && e.getName().endsWith(".class") && new String(z.getInputStream(e).readAllBytes(), StandardCharsets.ISO_8859_1).matches("(?s).*[mf]_\\d+_.*")) buenos++;
            if (buenos < 20) throw new No("es el JAR de desarrollo: en un juego real se cae al abrir. Usa el de build/libs, o pásalo antes por reofusca.sh");
        }
    }

    private static void revisaPruebas(Path r) throws IOException, No {
        String t = Files.readString(r, StandardCharsets.UTF_8);
        String conocidas = System.getenv().getOrDefault("CONOCIDAS", "");
        if (!conocidas.isBlank()) { sinJuego(t, r, Path.of(conocidas)); return; }
        Matcher m = Pattern.compile("All (\\d+) required tests passed").matcher(t);
        if (!m.find()) throw new No("en " + r.getFileName() + " no dice que pasaran todas las pruebas");
        if (Pattern.compile("[1-9]\\d* required tests failed").matcher(t).find()) throw new No("hay pruebas que fallaron en " + r.getFileName());
        System.out.println("pruebas: " + m.group(1) + " de " + m.group(1));
    }

    /** La salida de «gradlew test»: se acepta si lo único que falla está en la lista de fallas conocidas, una clase por línea. Se dice cuáles son. */
    private static void sinJuego(String t, Path r, Path conocidas) throws IOException, No {
        List<String> si = Files.readAllLines(conocidas).stream().map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#")).toList();
        Matcher m = Pattern.compile("(\\d+) tests? completed, (\\d+) failed").matcher(t);
        if (!m.find()) throw new No("en " + r.getFileName() + " no está el total de las pruebas, como «273 tests completed, 2 failed»");
        int malas = 0;
        for (Matcher f = Pattern.compile("(?m)^\\s*([\\w.$]+) > .+ FAILED\\s*$").matcher(t); f.find(); malas++)
            if (!si.contains(f.group(1).substring(f.group(1).lastIndexOf('.') + 1))) throw new No("falla " + f.group(1) + ", y no está entre las conocidas");
        if (malas != Integer.parseInt(m.group(2))) throw new No("dice que fallan " + m.group(2) + ", pero solo nombra " + malas);
        System.out.println("pruebas sin juego: " + m.group(1) + ", con " + malas + " fallas conocidas: " + String.join(", ", si));
    }

    /** Para la única instalación a mano: se descomprime en la carpeta del juego y listo. */
    private static void primera(Path cargador, Path jar, byte[] ficha, String v, Path zip) throws IOException {
        try (ZipOutputStream s = new ZipOutputStream(Files.newOutputStream(zip))) {
            pon(s, "mods/codecinis-cargador.jar", Files.readAllBytes(cargador));
            pon(s, "codecinis/versiones/" + Ficha.jar(v), Files.readAllBytes(jar));
            pon(s, "codecinis/versiones/" + Ficha.ficha(v), ficha);
        }
    }

    private static void pon(ZipOutputStream s, String n, byte[] b) throws IOException {
        s.putNextEntry(new ZipEntry(n));
        s.write(b);
        s.closeEntry();
    }
}
