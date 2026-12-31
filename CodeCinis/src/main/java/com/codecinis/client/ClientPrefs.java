package com.codecinis.client;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

/** Lo que el jugador elige en la Contratapa y en el muestrario. Se guarda en {@code config/codecinis-cliente.properties}. */
public final class ClientPrefs {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "codecinis-cliente.properties";
    /** Cuánto se agranda la línea breve sobre la barra de objetos con el texto «Televisor». */
    public static final float TV_LINE_SCALE = 1.75F;
    private static boolean loaded;
    private static boolean television;
    private static boolean calmFx;
    private static boolean barLeft;
    private static boolean barBig;
    private static boolean xpOwn = true;
    /** Solo para pruebas (muestrario y taller): obliga a una versión de los efectos. -1 es lo normal. No se guarda. */
    private static int forcedStyle = -1;

    private ClientPrefs() {
    }

    /** Tamaño de texto «Televisor»: para leer desde el sillón, con la pantalla lejos. */
    public static boolean television() {
        load();
        return television;
    }

    public static void setTelevision(boolean value) {
        load();
        television = value;
        save();
    }

    /** Efectos contenidos: para quien quiera menos en pantalla. Lo normal es intensa, y espectacular en lo dominado. */
    public static boolean calmFx() {
        load();
        return calmFx;
    }

    public static void setCalmFx(boolean value) {
        load();
        calmFx = value;
        save();
    }

    /** La barra de Brasa a la izquierda de la barra de objetos, en vez de a la derecha. */
    public static boolean barLeft() {
        load();
        return barLeft;
    }

    public static void setBarLeft(boolean value) {
        load();
        barLeft = value;
        save();
    }

    /** La barra de Brasa más grande, para verla desde lejos. */
    public static boolean barBig() {
        load();
        return barBig;
    }

    public static void setBarBig(boolean value) {
        load();
        barBig = value;
        save();
    }

    /** La barra de experiencia de la clase, en vez de la de Minecraft. Es lo normal. */
    public static boolean xpOwn() {
        load();
        return xpOwn;
    }

    public static void setXpOwn(boolean value) {
        load();
        xpOwn = value;
        save();
    }

    public static int forcedStyle() {
        return forcedStyle;
    }

    public static void forceStyle(int value) {
        forcedStyle = Math.max(-1, Math.min(2, value));
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                Properties saved = new Properties();
                saved.load(reader);
                television = Boolean.parseBoolean(saved.getProperty("texto_televisor", "false"));
                // Antes se guardaba un número (0 contenida, 1 intensa, 2 espectacular): el 0 sigue valiendo como «contenidos».
                String fx = saved.getProperty("efectos", "normales").trim();
                calmFx = fx.equals("contenidos") || fx.equals("0");
                barLeft = Boolean.parseBoolean(saved.getProperty("barra_izquierda", "false"));
                barBig = Boolean.parseBoolean(saved.getProperty("barra_grande", "false"));
                xpOwn = !saved.getProperty("experiencia", "clase").trim().equals("normal");
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Code Cinis: no se pudo leer {}; se usan los valores de siempre.", FILE, e);
            }
        }
    }

    private static void save() {
        Properties out = new Properties();
        out.setProperty("texto_televisor", String.valueOf(television));
        out.setProperty("efectos", calmFx ? "contenidos" : "normales");
        out.setProperty("barra_izquierda", String.valueOf(barLeft));
        out.setProperty("barra_grande", String.valueOf(barBig));
        out.setProperty("experiencia", xpOwn ? "clase" : "normal");
        try (Writer writer = Files.newBufferedWriter(file())) {
            out.store(writer, "Code Cinis: texto_televisor, barra_izquierda y barra_grande true/false; efectos normales o contenidos; "
                    + "experiencia clase o normal");
        } catch (IOException e) {
            LOGGER.warn("Code Cinis: no se pudo guardar {}.", FILE, e);
        }
    }
}
