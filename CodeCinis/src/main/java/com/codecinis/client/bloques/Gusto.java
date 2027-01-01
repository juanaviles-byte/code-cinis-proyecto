package com.codecinis.client.bloques;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraftforge.fml.loading.FMLPaths;

/** Lo que el jugador elige sobre los bloques. Se guarda en {@code config/codecinis-bloques.properties}. */
public enum Gusto {
    /** Los bloques responden al pisarlos, picarlos y romperlos. */ BLOQUES(true),
    /** El libro guarda lo que se saca. */ RECOGE(true),
    /** La magia enciende la costura del mundo. Medida en el equipo del autor, viene encendida. */ VETA(true),
    /** La luz del mundo, desde la calidad Alta. */ LUZ(true),
    /** El mundo suelta lo suyo: hongos que respiran, hojas, polen, brasas. */ VIVO(true);

    private boolean si; private static boolean leido;
    /** Lo que eligió él: solo eso se guarda, y no lo cambia lo que venga de fábrica en otra versión. */
    private boolean elegido;
    // Hasta la 12.7 se guardaba todo al tocar cualquier cosa: ahí un «no» de la veta era casi siempre el de fábrica, y no cuenta.
    Gusto(boolean si) { this.si = si; }
    public boolean si() { lee(); return si; }
    public void cambia() { lee(); si = !si; elegido = true; guarda(); if (this == RECOGE) ConectaBloques.cuenta(); if (this == BLOQUES) SueloUnido.mira(); }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-bloques.properties"); }
    private static void lee() {
        if (leido) return; leido = true; if (!Files.exists(archivo())) return; Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(archivo())) { p.load(r); for (Gusto g : values()) { String v = p.getProperty(g.name().toLowerCase(Locale.ROOT)); if (v != null && !(g == VETA && v.equals("no") && !p.containsKey("version"))) { g.si = v.equals("si"); g.elegido = true; } } } catch (IOException | IllegalArgumentException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo leer lo elegido sobre los bloques", e); }
    }
    private static void guarda() { Properties p = new Properties(); p.setProperty("version", "13"); for (Gusto g : values()) if (g.elegido) p.setProperty(g.name().toLowerCase(Locale.ROOT), g.si ? "si" : "no"); try (Writer w = Files.newBufferedWriter(archivo())) { p.store(w, "Code Cinis"); } catch (IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo guardar lo elegido sobre los bloques", e); } }
}
