package com.codecinis.client.interfaz;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;

/** Los cuatro interruptores de la interfaz y lo que el menú recuerda. En {@code config/codecinis-interfaz.properties}. */
public final class Gustos {
    /** Con esto en falso no se dibuja ni se carga nada, y todo queda como Minecraft. */
    public static final boolean ENCENDIDA = true;
    private static boolean leido, barra = true, inventario = true, menu = true, chispas = true;
    /** La última escena del menú y la clase que lleva quien juega, por su número. −1 es ninguna. */
    private static int ultima = -1, propia = -1;

    private Gustos() { }

    public static boolean barra() { lee(); return ENCENDIDA && barra; }
    public static boolean inventario() { lee(); return ENCENDIDA && inventario; }
    public static boolean menu() { lee(); return ENCENDIDA && menu; }
    public static boolean chispas() { lee(); return ENCENDIDA && chispas; }

    public static void barra(boolean si) { lee(); barra = si; guarda(); }
    public static void inventario(boolean si) { lee(); inventario = si; guarda(); }
    public static void menu(boolean si) { lee(); menu = si; guarda(); }
    public static void chispas(boolean si) { lee(); chispas = si; guarda(); }

    static int ultima() { lee(); return ultima; }
    static int propia() { lee(); return propia; }
    static void ultima(int n) { lee(); if (n != ultima) { ultima = n; guarda(); } }
    static void propia(int n) { lee(); if (n != propia) { propia = n; guarda(); } }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-interfaz.properties"); }

    private static void lee() {
        if (leido) return;
        leido = true;
        if (!Files.exists(archivo())) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(archivo())) {
            p.load(r);
            barra = !"no".equals(p.getProperty("barra"));
            inventario = !"no".equals(p.getProperty("inventario"));
            menu = !"no".equals(p.getProperty("menu"));
            chispas = !"no".equals(p.getProperty("particulas"));
            ultima = Integer.parseInt(p.getProperty("menu_ultima", "-1").trim());
            propia = Integer.parseInt(p.getProperty("menu_propia", "-1").trim());
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudieron leer los ajustes de la interfaz; se usan los de siempre.", e);
        }
    }

    private static void guarda() {
        Properties p = new Properties();
        p.setProperty("barra", barra ? "si" : "no");
        p.setProperty("inventario", inventario ? "si" : "no");
        p.setProperty("menu", menu ? "si" : "no");
        p.setProperty("particulas", chispas ? "si" : "no");
        p.setProperty("menu_ultima", String.valueOf(ultima));
        p.setProperty("menu_propia", String.valueOf(propia));
        try (Writer w = Files.newBufferedWriter(archivo())) {
            p.store(w, "Code Cinis, la interfaz: barra, inventario, menu y particulas, si o no");
        } catch (IOException e) {
            LogUtils.getLogger().warn("Code Cinis: no se pudieron guardar los ajustes de la interfaz.", e);
        }
    }
}
