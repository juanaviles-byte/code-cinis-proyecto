package com.codecinis.cargador;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.PublicKey;
import java.util.List;
import java.util.Properties;

/**
 * La carpeta {@code codecinis/versiones}: qué versión se usa, cuál había antes y cuál entra la próxima vez. No toca nada
 * fuera de ella. Todo lo que se anota se escribe aparte y se cambia de nombre al final.
 */
public final class Deposito {
    public static final int CAIDAS = 2;
    private static final String ESTADO = "estado.properties";
    public final Path dir;
    private final List<PublicKey> llaves;
    private final Properties e = new Properties();

    public Deposito(Path dir, List<PublicKey> llaves) throws IOException {
        this.dir = dir;
        this.llaves = llaves;
        Files.createDirectories(dir);
        try (Reader r = Files.newBufferedReader(dir.resolve(ESTADO), StandardCharsets.UTF_8)) {
            e.load(r);
        } catch (IOException | IllegalArgumentException falta) {
            // Sin estado, o ilegible: se arma de nuevo con lo que haya en la carpeta.
            e.clear();
        }
    }

    public synchronized String dato(String k) { return e.getProperty(k, ""); }

    public synchronized void anota(String... kv) throws IOException {
        for (int i = 0; i < kv.length; i += 2) e.setProperty(kv[i], kv[i + 1]);
        Path t = dir.resolve(ESTADO + "." + ProcessHandle.current().pid() + ".parcial");
        try (Writer w = Files.newBufferedWriter(t, StandardCharsets.UTF_8)) {
            e.store(w, "Lo escribe el cargador de Code Cinis");
        }
        mueve(t, dir.resolve(ESTADO));
    }

    static void mueve(Path de, Path a) throws IOException {
        try {
            Files.move(de, a, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException x) {
            Files.move(de, a, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Lee una ficha bajada; falla si la firma no es nuestra. */
    public Ficha lee(byte[] b) throws IOException { return Ficha.lee(b, llaves); }

    public Path jar(String version) { return dir.resolve(Ficha.jar(version)); }

    /** La ficha de una versión guardada si firma, tamaño y huella calzan; si no, nulo. */
    public Ficha revisa(String version) {
        if (!Version.vale(version)) return null;
        try {
            Ficha f = Ficha.lee(Files.readAllBytes(dir.resolve(Ficha.ficha(version))), llaves);
            return f.version.equals(version) && Files.size(jar(version)) == f.tamano && Firma.huella(jar(version)).equals(f.sha256) ? f : null;
        } catch (IOException x) {
            return null;
        }
    }

    /**
     * La versión para este arranque, o nulo si no hay ninguna que sirva. Cuenta el arranque: si van dos sin llegar al menú,
     * vuelve a la anterior. Se llama una sola vez, antes de cargar el mod.
     */
    public synchronized Ficha elige() throws IOException {
        String activa = dato("activa"), anterior = dato("anterior"), siguiente = dato("siguiente"), aviso = "";
        int caidas = "0".equals(dato("caidas")) || dato("caidas").isEmpty() ? 0 : dato("caidas").equals("1") ? 1 : CAIDAS;
        Ficha f = null;
        if (!siguiente.isEmpty()) {
            f = revisa(siguiente);
            if (f == null) aviso = "danada:" + siguiente;
            else if (!siguiente.equals(activa)) {
                anterior = activa;
                activa = siguiente;
            }
            caidas = f == null ? caidas : 0;
        }
        if (f == null && caidas >= CAIDAS) {
            f = revisa(anterior);
            if (f != null) {
                aviso = "volvio:" + activa;
                e.setProperty("descartada", activa);
                activa = anterior;
                anterior = "";
                caidas = 0;
            }
        }
        if (f == null) f = revisa(activa);
        if (f == null) {
            // La activa no sirve: la anterior, y si tampoco, la más nueva de la carpeta que calce.
            if (!activa.isEmpty()) aviso = "danada:" + activa;
            f = revisa(anterior);
            if (f == null) f = laMejor();
            if (f == null) return null;
            activa = f.version;
            anterior = "";
            caidas = 0;
        }
        anota("activa", activa, "anterior", anterior, "siguiente", "", "caidas", String.valueOf(caidas + 1), "aviso", aviso.isEmpty() ? dato("aviso") : aviso);
        limpia(activa, anterior);
        return f;
    }

    private Ficha laMejor() throws IOException {
        Ficha mejor = null;
        try (DirectoryStream<Path> d = Files.newDirectoryStream(dir, "codecinis-*.ficha")) {
            for (Path p : d) {
                String n = p.getFileName().toString();
                Ficha f = revisa(n.substring(10, n.length() - 6));
                if (f != null && (mejor == null || Version.compara(f.version, mejor.version) > 0)) mejor = f;
            }
        }
        return mejor;
    }

    /** Deja la actual y la anterior. Solo borra archivos con nombre nuestro. */
    private void limpia(String activa, String anterior) throws IOException {
        try (DirectoryStream<Path> d = Files.newDirectoryStream(dir, p -> Files.isRegularFile(p) && p.getFileName().toString().matches("(codecinis-[\\d.]+\\.(jar|ficha)|.+\\.parcial)"))) {
            for (Path p : d) {
                String n = p.getFileName().toString();
                if (n.equals(Ficha.jar(activa)) || n.equals(Ficha.ficha(activa)) || n.equals(Ficha.jar(anterior)) || n.equals(Ficha.ficha(anterior))) continue;
                // Un «parcial» reciente puede ser de otra ventana del juego.
                if (n.endsWith(".parcial") && System.currentTimeMillis() - Files.getLastModifiedTime(p).toMillis() < 600_000) continue;
                try {
                    Files.deleteIfExists(p);
                } catch (IOException enUso) {
                    // Lo tiene abierto otra ventana del juego: la próxima vez.
                }
            }
        }
    }

    /** El juego llegó al menú (o el servidor partió): esta versión abre bien. */
    public void llego() throws IOException { if (!"0".equals(dato("caidas"))) anota("caidas", "0"); }

    /** @param aMano el jugador la buscó: puede volver a ofrecer la que se descartó por caídas */
    public boolean sirve(Ficha f, boolean aMano) {
        String tope = Version.compara(dato("siguiente"), dato("activa")) > 0 ? dato("siguiente") : dato("activa");
        return Version.compara(f.version, tope) > 0 && (aMano || Version.compara(f.version, dato("descartada")) > 0);
    }

    /** Recibe un JAR ya bajado, lo revisa entero y lo deja para la próxima vez. Si no calza, lo borra y no cambia nada. */
    public void acepta(Ficha f, Path bajado) throws IOException {
        try {
            if (!sirve(f, true)) throw new IOException("no es más nueva que la que hay");
            if (Files.size(bajado) != f.tamano || !Firma.huella(bajado).equals(f.sha256)) throw new IOException("la huella no calza");
            Path t = dir.resolve(Ficha.ficha(f.version) + ".parcial");
            Files.write(t, f.bytes);
            mueve(bajado, jar(f.version));
            mueve(t, dir.resolve(Ficha.ficha(f.version)));
        } finally {
            Files.deleteIfExists(bajado);
        }
        if (revisa(f.version) == null) throw new IOException("no quedó bien guardada");
        anota("siguiente", f.version);
    }

    /** Pide usar la otra versión guardada desde el próximo arranque. La que se deja no se vuelve a ofrecer sola. */
    public String vuelve() throws IOException {
        String a = dato("anterior");
        if (revisa(a) == null) throw new IOException("no hay otra versión guardada");
        anota("siguiente", a, "descartada", Version.compara(dato("activa"), a) > 0 ? dato("activa") : dato("descartada"));
        return a;
    }
}
