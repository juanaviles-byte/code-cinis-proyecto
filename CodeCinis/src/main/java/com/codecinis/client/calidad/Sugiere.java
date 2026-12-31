package com.codecinis.client.calidad;

import com.codecinis.CodeCinis;
import com.codecinis.core.calidad.Equipo;
import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * La primera vez que se entra a un mundo, mira que tarjeta dibuja y cuanta memoria hay, y dice que calidad le quedaria bien. Lo dice
 * una sola vez y no cambia nada: eligir es del jugador. Tambien avisa, una vez, si el juego quedo en la tarjeta chica de un equipo que
 * tiene otra mejor: en un notebook pasa seguido, y ahi ninguna calidad sirve.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class Sugiere {
    /** Se espera a que el mundo termine de armarse. */ private static final int ESPERA = 240;
    private static boolean mirado; private static int va; private static volatile Component dice; private static volatile String marca;
    private Sugiere() { }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.level == null || m.player == null || mirado && dice == null) return;
        if (!mirado) { mirado = true; va = 0; mira(); return; }
        if (m.screen != null || m.isPaused() || m.player.hurtTime > 0 || ++va < ESPERA) return;
        m.getToasts().addToast(new Aviso(dice)); dice = null; guarda(marca);
    }
    private static void mira() {
        String t = System.getProperty("codecinis.tarjeta", GlUtil.getRenderer()); double gb = memoria(); int n = Equipo.sugiere(t, gb); Calidad es = Calidad.actual(), va = Calidad.values()[n]; Properties ya = lee();
        LogUtils.getLogger().info("Code Cinis: dibuja «{}», memoria {} GB, calidad {}; le quedaria bien {}", t, Math.round(gb * 10) / 10.0, es.name().toLowerCase(Locale.ROOT), va.name().toLowerCase(Locale.ROOT));
        Runnable propone = () -> { if (va != es && !ya.containsKey("sugerida") && !Files.exists(FMLPaths.CONFIGDIR.get().resolve("codecinis-calidad.properties"))) dice("sugerida", Component.translatable("codecinis.calidad.sugiere", Equipo.nombre(t), Component.translatable("codecinis.calidad." + va.name().toLowerCase(Locale.ROOT)))); };
        if (!Equipo.chica(t)) { propone.run(); return; }
        Thread h = new Thread(() -> { if (!otra(t, ya)) propone.run(); }, "codecinis-equipo"); h.setDaemon(true); h.start(); // preguntarle a Windows puede tardar: no en el hilo del juego
    }
    /** Que otra tarjeta tiene el equipo, si la que dibuja es la chica. */
    private static boolean otra(String t, Properties ya) {
        try { for (var g : new oshi.SystemInfo().getHardware().getGraphicsCards()) if (!Equipo.chica(g.getName()) && Equipo.sugiere(g.getName(), 16) >= Equipo.ALTO) {
            LogUtils.getLogger().warn("Code Cinis: el juego dibuja con «{}», pero el equipo tiene «{}»", t, g.getName()); if (!ya.containsKey("avisada")) dice("avisada", Component.translatable("codecinis.calidad.otra", Equipo.nombre(t), Equipo.nombre(g.getName()))); return true; } }
        catch (Throwable x) { LogUtils.getLogger().debug("Code Cinis: no se pudo saber si hay otra tarjeta", x); }
        return false;
    }
    private static void dice(String que, Component c) { marca = que; dice = c; }
    private static double memoria() { String f = System.getProperty("codecinis.memoria"); if (f != null) return Double.parseDouble(f); try { return ((com.sun.management.OperatingSystemMXBean) java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize() / (double) (1L << 30); } catch (Throwable x) { return 0; } }

    private static Path archivo() { return FMLPaths.CONFIGDIR.get().resolve("codecinis-equipo.properties"); }
    private static Properties lee() { Properties p = new Properties(); if (Files.exists(archivo())) try (Reader r = Files.newBufferedReader(archivo())) { p.load(r); } catch (IOException | IllegalArgumentException x) { p.setProperty("sugerida", "si"); /* ante la duda, no molesta */ } return p; }
    private static void guarda(String que) { Properties p = lee(); p.setProperty(que, "si"); try (Writer w = Files.newBufferedWriter(archivo())) { p.store(w, "Code Cinis: lo que ya se dijo sobre este equipo, para no repetirlo"); } catch (IOException x) { LogUtils.getLogger().warn("Code Cinis: no se pudo guardar que ya se dijo la calidad", x); } }

    /** Un papel oscuro en la esquina, con orilla de pixeles. Se va solo. */
    private static final class Aviso implements Toast {
        private static final int ANCHO = 210, DURA = 14000; private final List<FormattedCharSequence> l; private long desde = -1;
        Aviso(Component c) { l = Minecraft.getInstance().font.split(c, ANCHO - 20); }
        @Override public int width() { return ANCHO; }
        @Override public int height() { return 14 + l.size() * 10; }
        @Override public Visibility render(GuiGraphics g, ToastComponent t, long ms) {
            if (desde < 0) desde = ms; int h = height(); g.fill(2, 0, ANCHO - 2, h, 0xF4140E0A); g.fill(0, 2, ANCHO, h - 2, 0xF4140E0A); g.fill(2, 0, ANCHO - 2, 1, 0xFF6A4320); g.fill(2, h - 1, ANCHO - 2, h, 0xFF6A4320); g.fill(0, 2, 1, h - 2, 0xFF6A4320); g.fill(ANCHO - 1, 2, ANCHO, h - 2, 0xFF6A4320); g.fill(1, 1, 2, 2, 0xFFB5480F); g.fill(ANCHO - 2, 1, ANCHO - 1, 2, 0xFFB5480F); g.fill(1, h - 2, 2, h - 1, 0xFFB5480F); g.fill(ANCHO - 2, h - 2, ANCHO - 1, h - 1, 0xFFB5480F);
            for (int i = 0; i < l.size(); i++) g.drawString(t.getMinecraft().font, l.get(i), 10, 8 + i * 10, 0xF4E8D0, false); return ms - desde < DURA * t.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
        }
    }
}
