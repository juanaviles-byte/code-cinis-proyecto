package com.codecinis.golem;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Lo que se enciende del mundo: los gólems de aldea y los monstruos con su historia. Mientras el jugador no elija, van encendidos solo
 * desde la calidad Alta; en las otras, apagados como siempre. Lo que eligió él manda sobre la calidad. Apagado, nada de eso se arma: ni capas, ni cuerpos, ni datos; el juego queda como en la versión 6. Se guarda en
 * {@code config/codecinis-mundo.properties} y vale al abrir el juego: cambiarlo a medio camino dejaría dibujos y datos a medias.
 * Las pruebas lo encienden sin tocar el archivo, con {@code -Dcodecinis.golems=si} y {@code -Dcodecinis.monstruos=si}.
 */
public enum Interruptor {
    GOLEMS("golems"), MONSTRUOS("monstruos");

    private final String clave;
    private final boolean alAbrir, aMano;
    private Boolean elegido;

    Interruptor(String clave) {
        this.clave = clave;
        String v = lee().getProperty(clave); elegido = v == null ? null : "si".equals(v.trim());
        String forzado = System.getProperty("codecinis." + clave);
        alAbrir = forzado == null ? guardado() : "si".equals(forzado.trim());
        aMano = forzado == null ? Boolean.TRUE.equals(elegido) : alAbrir;
    }

    /** Cómo estaba al abrir el juego: es lo que vale hasta cerrarlo. */
    public boolean vale() { return alAbrir; }
    /** Lo que el jugador dejó elegido para la próxima vez. */
    public boolean guardado() { return elegido == null ? com.codecinis.client.calidad.Calidad.desde(com.codecinis.client.calidad.Calidad.ALTO) : elegido; }
    /** Encendido porque el jugador lo pidió, no por la calidad. De esto cuelga lo que cambia las reglas, como la fama. */
    public boolean pedido() { return alAbrir && aMano; }
    /** Lo elegido todavía no vale: falta abrir el juego de nuevo. */
    public static boolean espera() { return GOLEMS.guardado() != GOLEMS.alAbrir || MONSTRUOS.guardado() != MONSTRUOS.alAbrir; }

    public void pon(boolean si) {
        elegido = si;
        Properties p = lee();
        p.setProperty(clave, si ? "si" : "no");
        try (Writer w = Files.newBufferedWriter(archivo())) {
            p.store(w, "Code Cinis, lo que se enciende del mundo: golems y monstruos, si o no. Vale al abrir el juego");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudo guardar lo que se enciende del mundo.", e);
        }
    }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-mundo.properties"); }

    private static Properties lee() {
        Properties p = new Properties();
        try {
            if (Files.exists(archivo())) try (Reader r = Files.newBufferedReader(archivo())) { p.load(r); }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudo leer lo que se enciende del mundo; queda apagado.", e);
        }
        return p;
    }
}
