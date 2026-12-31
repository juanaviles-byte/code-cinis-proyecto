package com.codecinis.client.luces;

import com.codecinis.client.BookLine;
import com.codecinis.client.calidad.Calidad;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Si el juego va mas lento que la meta por varios segundos, la luz baja un paso sola y lo dice una vez. Antes mide cuanto tarda la tarjeta en
 * ella: si casi no pesa, bajarla no arreglaria nada y no se toca. No cambia la Calidad elegida.
 */
final class Freno {
    private static final int SEGUNDOS = 6, CALMA = 20; private static long antes, juntado; private static int n, malos, espera = CALMA; private static boolean dicho; static boolean quieto;
    private Freno() { }
    static void espera() { espera = CALMA; malos = 0; dicho = false; Medidor.prende = Prueba.va(); }
    /** 60, o menos si el jugador puso un limite menor. */ static int meta(Minecraft m) { return Math.min(60, Math.max(20, m.options.framerateLimit().get())); }

    @SubscribeEvent public static void alCuadro(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return; Minecraft m = Minecraft.getInstance(); long a = System.nanoTime(), d = a - antes; antes = a; if (quieto || Prueba.va() || Luces.nivel().ordinal() < Calidad.ALTO.ordinal() || m.level == null || m.screen != null || !m.isWindowActive() || m.isPaused()) { juntado = 0; n = 0; malos = 0; return; }
        // Un tiron suelto, de cargar terreno, no cuenta: cada cuadro vale a lo mas un cuarto de segundo.
        juntado += Math.min(d, 250_000_000L); n++; if (juntado < 1_000_000_000L) return; double cuadro = juntado / 1e6 / n; juntado = 0; n = 0; if (espera > 0) { espera--; return; } double meta = 1000.0 / meta(m);
        if (cuadro <= meta * 1.12) { malos = 0; if (Medidor.prende) { Medidor.prende = false; Medidor.cero(); } return; } if (malos++ == 0) { Medidor.cero(); Medidor.prende = true; } if (malos < SEGUNDOS) return; malos = 0; double luz = Medidor.cuadro(); Medidor.prende = false;
        if (luz > 0 && luz < Math.max(.8, (cuadro - meta) * .15)) { espera = 60; return; }
        if (Luces.baja()) { com.mojang.logging.LogUtils.getLogger().info("Code Cinis: la luz del mundo baja a {}; cuadro {} ms, meta {}, luz {} ms", Luces.nivel(), cuadro, meta, luz); espera = CALMA; if (!dicho) { dicho = true; BookLine.say(Component.translatable("codecinis.luz.freno")); } }
    }
}
