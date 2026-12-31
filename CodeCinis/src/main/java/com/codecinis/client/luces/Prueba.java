package com.codecinis.client.luces;

import com.codecinis.client.calidad.Calidad;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** {@code /codecinis_luz mide}: sin luz, Alto y Maximo, unos segundos cada uno, en la misma vista. Lo escribe en el registro. Hay que quedarse quieto. */
final class Prueba {
    private static final Calidad[] SON = {Calidad.NORMAL, Calidad.ALTO, Calidad.MAXIMO}; private static final int CALIENTA = 3500, DURA = 5000; private static int cual = -1; private static long desde, t0; private static int n; private static boolean mide, oye; private static long ultimo; private static final List<Long> SON_T = new ArrayList<>();
    private Prueba() { }
    static boolean va() { return cual >= 0; }
    static void orden(RegisterClientCommandsEvent e) { e.getDispatcher().register(Commands.literal("codecinis_luz").then(Commands.literal("mide").executes(c -> { empieza(); return 1; }))); }
    static void empieza() { if (va()) return; cual = 0; if (!oye) { oye = true; MinecraftForge.EVENT_BUS.addListener(Prueba::cuadro); } entra(); di(Component.translatable("codecinis.luz.mide")); }
    private static void di(Component c) { if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.displayClientMessage(c, false); }
    private static void entra() { Luces.obliga = SON[cual]; desde = System.nanoTime(); mide = false; }
    private static void anota(String s) { com.mojang.logging.LogUtils.getLogger().info("LUZ {}", s); }
    private static void cuadro(TickEvent.RenderTickEvent e) {
        if (!va() || e.phase != TickEvent.Phase.START) return; Minecraft m = Minecraft.getInstance(); long a = System.nanoTime(); if (m.level == null) { termina(); return; }
        if (!mide) { if (a - desde < CALIENTA * 1_000_000L) return; mide = true; Medidor.cero(); Medidor.prende = true; Luces.nanos = Luces.porTick = Luces.junta = 0; Luces.cuadros = Luces.ticks = 0; n = 0; t0 = ultimo = a; SON_T.clear(); return; }
        n++; SON_T.add(a - ultimo); ultimo = a; if (a - t0 < DURA * 1_000_000L) return; Collections.sort(SON_T); var w = m.getMainRenderTarget();
        String s = String.format(Locale.ROOT, "%s %dx%d: cuadro %.2f ms (%.0f por segundo; uno de cada cien, %.2f ms)", SON[cual].name().toLowerCase(Locale.ROOT), w.width, w.height, (a - t0) / 1e6 / n, n * 1e9 / (a - t0), SON_T.get(Math.min(SON_T.size() - 1, SON_T.size() * 99 / 100)) / 1e6); anota(s); if (cual == 0) anota("tarjeta: " + org.lwjgl.opengl.GL11C.glGetString(7937));
        if (cual > 0) { anota("  tarjeta, ms por paso: " + Medidor.dice()); anota(String.format(Locale.ROOT, "  procesador: %.4f ms por cuadro y %.4f ms por tick", Luces.nanos / 1e6 / Math.max(1, Luces.cuadros), Luces.porTick / 1e6 / Math.max(1, Luces.ticks))); s += String.format(Locale.ROOT, " · %.2f ms", Medidor.cuadro()); } di(Component.literal(s)); if (++cual >= SON.length) termina(); else entra();
    }
    private static void termina() { cual = -1; Luces.obliga = null; Medidor.prende = false; Freno.espera(); di(Component.translatable("codecinis.luz.medido")); }
}
