package com.codecinis.client.aprende;

import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Los dos mundos para aprender llegan con la version: la primera vez que se abre el menu se dejan en la lista de partidas. Nunca se
 * toca una partida que ya esta, y si alguien borra uno, no vuelve solo. El mismo mundo sirve en cualquier equipo: que clase da lo
 * decide el equipo donde se abre.
 */
public final class Mundos {
    private static final String[] SON = {"clase", "mecanicas"}, CARPETA = {"Code Cinis - Tu clase", "Code Cinis - Mecanicas"}, TRAE = {"level.dat", "icon.png", "data/codecinis_comienza.dat", "data/codecinis_aprende.dat"};
    private static boolean mire;
    private Mundos() { }
    static void conecta() { MinecraftForge.EVENT_BUS.register(Mundos.class); }

    @SubscribeEvent public static void alMenu(ScreenEvent.Init.Post e) {
        if (mire || !(e.getScreen() instanceof TitleScreen)) return; mire = true; Path nota = FMLPaths.CONFIGDIR.get().resolve("codecinis-mundos.properties"); Properties p = new Properties();
        try {
            if (Files.exists(nota)) try (Reader r = Files.newBufferedReader(nota)) { p.load(r); } boolean cambio = false;
            for (int i = 0; i < SON.length; i++) { if (p.containsKey(SON[i])) continue; Path d = FMLPaths.GAMEDIR.get().resolve("saves").resolve(CARPETA[i]); if (!Files.exists(d)) pone(SON[i], d); p.setProperty(SON[i], "1"); cambio = true; }
            if (cambio) try (Writer w = Files.newBufferedWriter(nota)) { p.store(w, "Code Cinis: los mundos para aprender que ya se dejaron. Borra una linea para que ese vuelva a aparecer"); }
        } catch (IOException | RuntimeException x) { LogUtils.getLogger().warn("Code Cinis: no se pudieron dejar los mundos para aprender", x); }
    }
    /** Primero completo en una carpeta aparte; recien entonces toma su nombre. */
    private static void pone(String cual, Path d) throws IOException {
        Path t = d.resolveSibling("." + cual + "-codecinis"); Files.createDirectories(t.resolve("data"));
        for (String s : TRAE) try (InputStream en = Mundos.class.getResourceAsStream("/assets/codecinis/mundos/" + cual + "/" + s)) { if (en == null) throw new FileNotFoundException(cual + "/" + s); Files.copy(en, t.resolve(s), StandardCopyOption.REPLACE_EXISTING); }
        Files.move(t, d); LogUtils.getLogger().info("Code Cinis: mundo para aprender listo, {}", d.getFileName());
    }
}
