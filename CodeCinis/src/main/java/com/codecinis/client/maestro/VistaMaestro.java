package com.codecinis.client.maestro;

import com.codecinis.client.story.ClientStory;
import com.codecinis.maestro.Maestro;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que este juego sabe de la clase: si quien juega la lleva, las esporas a la vista y cómo va la colonia. */
public final class VistaMaestro {
    /** Lo que duran sin noticias. El servidor avisa antes: esto es por si el aviso no llega. */
    private static final int DURAN = 260;
    static final class Esporas {
        int cuantas, color, quedan;
    }

    private static final Map<Integer, Esporas> SOBRE = new HashMap<>();
    private static volatile Map<String, String> colonia = Map.of();

    private VistaMaestro() { }

    public static boolean es() { return Maestro.encendida() && ClientStory.archetype() == Maestro.NUMERO; }

    /** Cuantas esporas lleva encima ese enemigo, para dibujarlas. */
    public static int cuantas(int ser) { Esporas e = SOBRE.get(ser); return e == null ? 0 : e.cuantas; }
    public static java.util.Set<Integer> conEsporas() { return SOBRE.keySet(); }

    public static void esporas(int ser, int cuantas, int color) {
        if (cuantas <= 0) {
            SOBRE.remove(ser);
            return;
        }
        Esporas e = SOBRE.computeIfAbsent(ser, k -> new Esporas());
        e.cuantas = Math.min(6, cuantas);
        e.color = color;
        e.quedan = DURAN;
    }

    static boolean hayEsporas() { return !SOBRE.isEmpty(); }
    static Esporas sobre(int ser) { return SOBRE.get(ser); }

    public static void colonia(String renglones) {
        Map<String, String> m = new LinkedHashMap<>();
        for (String r : renglones.split("\n")) {
            int i = r.indexOf('=');
            if (i > 0) m.put(r.substring(0, i), r.substring(i + 1));
        }
        colonia = m;
    }

    /** Para las apps, solo lectura: suma a lo que ya se les cuenta {@code vivero}, {@code siembra-N} y {@code etapa-N}. */
    public static void paraNexo(Map<String, Object> estado) { if (es()) estado.putAll(colonia); }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !SOBRE.isEmpty() && !Minecraft.getInstance().isPaused()) SOBRE.values().removeIf(x -> --x.quedan <= 0);
    }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
        SOBRE.clear();
        colonia = Map.of();
    }
}
