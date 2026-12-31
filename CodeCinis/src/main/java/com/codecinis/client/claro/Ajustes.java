package com.codecinis.client.claro;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;

/** Lo que se prende y se apaga de la ayuda, y cuántas veces se hizo cada cosa. En {@code config/codecinis-ayuda.properties}. */
public final class Ajustes {
    /** Con esto en falso no se dibuja ni se calcula nada de la ayuda, y todo queda como en la versión 6. */
    public static final boolean ENCENDIDA = true;
    /** Las veces que hay que hacer algo para que su pista deje de salir. */
    public static final int APRENDE = 3;
    private static final String HECHO = "hecho.";
    private static final Map<String, Integer> VECES = new HashMap<>();
    private static boolean leido, linea = true, pistas = true, marca = true;

    private Ajustes() { }

    /** Los dos conjuros del par, junto a la barra de Brasa. */
    public static boolean linea() { lee(); return ENCENDIDA && linea; }
    public static boolean pistas() { lee(); return ENCENDIDA && pistas; }
    /** El marco sobre lo que un conjuro alcanzó. */
    public static boolean marca() { lee(); return ENCENDIDA && marca; }

    public static void linea(boolean si) { lee(); linea = si; guarda(); }
    public static void pistas(boolean si) { lee(); pistas = si; guarda(); }
    public static void marca(boolean si) { lee(); marca = si; guarda(); }

    public static boolean sabe(String que) { lee(); return VECES.getOrDefault(que, 0) >= APRENDE; }
    public static boolean sabeAlgo() { lee(); return !VECES.isEmpty(); }

    /** Lo hizo una vez más. Después de la tercera ya no se escribe nada. */
    public static void hizo(String que) {
        if (sabe(que)) return;
        VECES.merge(que, 1, Integer::sum);
        guarda();
    }

    /** Las pistas vuelven a salir desde el principio. */
    public static void olvida() { lee(); VECES.clear(); pistas = true; guarda(); }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-ayuda.properties"); }

    private static void lee() {
        if (leido) return;
        leido = true;
        if (!Files.exists(archivo())) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(archivo())) {
            p.load(r);
            linea = !"no".equals(p.getProperty("linea"));
            pistas = !"no".equals(p.getProperty("pistas"));
            marca = !"no".equals(p.getProperty("marca"));
            for (String k : p.stringPropertyNames()) if (k.startsWith(HECHO)) VECES.put(k.substring(HECHO.length()), Integer.parseInt(p.getProperty(k).trim()));
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudo leer la ayuda; se usa la de siempre.", e);
        }
    }

    private static void guarda() {
        Properties p = new Properties();
        p.setProperty("linea", linea ? "si" : "no");
        p.setProperty("pistas", pistas ? "si" : "no");
        p.setProperty("marca", marca ? "si" : "no");
        VECES.forEach((k, v) -> p.setProperty(HECHO + k, String.valueOf(v)));
        try (Writer w = Files.newBufferedWriter(archivo())) {
            p.store(w, "Code Cinis, la ayuda: linea, pistas y marca, si o no. Lo demas cuenta lo que ya se hizo");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudo guardar la ayuda.", e);
        }
    }
}
