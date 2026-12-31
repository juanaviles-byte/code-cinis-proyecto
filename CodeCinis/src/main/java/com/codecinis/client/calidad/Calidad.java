package com.codecinis.client.calidad;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Cuanto puede este equipo. Un solo nivel para todo lo que cuesta: granos, huellas, luz, sombra y dibujos. Se elige en Ajustes y se
 * guarda en {@code config/codecinis-calidad.properties}. Quien no elige nada queda en NORMAL: nadie pierde cuadros sin haberlo pedido.
 */
public enum Calidad {
    /** Un equipo de 8 GB o sin tarjeta propia. */ LIGERO, /** Como hasta la 13. */ NORMAL, /** Tarjeta propia. */ ALTO, /** RTX 4060 o mejor. */ MAXIMO;

    private static Calidad es = NORMAL; private static boolean leido; private static final List<Runnable> AVISA = new ArrayList<>();
    public static Calidad actual() { lee(); return es; }
    public static boolean desde(Calidad c) { return actual().ordinal() >= c.ordinal(); }
    /** Lo que hay que rehacer al cambiar de nivel. */ public static void alCambiar(Runnable r) { AVISA.add(r); }
    public static void pon(Calidad c) { lee(); if (es == c) return; es = c; guarda(); AVISA.forEach(Runnable::run); }
    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-calidad.properties"); }
    private static void lee() { if (leido) return; leido = true; if (!Files.exists(archivo())) return; Properties p = new Properties(); try (Reader r = Files.newBufferedReader(archivo())) { p.load(r); es = valueOf(p.getProperty("nivel", "normal").trim().toUpperCase(Locale.ROOT)); } catch (IOException | IllegalArgumentException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo leer la calidad; queda en normal", e); } }
    private static void guarda() { Properties p = new Properties(); p.setProperty("nivel", es.name().toLowerCase(Locale.ROOT)); try (Writer w = Files.newBufferedWriter(archivo())) { p.store(w, "Code Cinis: ligero, normal, alto o maximo"); } catch (IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo guardar la calidad", e); } }
}
