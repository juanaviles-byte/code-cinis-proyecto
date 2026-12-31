package com.codecinis.client.viva;

import com.codecinis.viva.Boton;
import com.codecinis.viva.ClaseViva;
import com.codecinis.viva.RedViva.Vista;
import com.codecinis.viva.Vivas;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/** Lo que este juego sabe de quienes llevan una clase viva. Lo dice el servidor; aquí no se decide nada. */
public final class VistaViva {
    /** Uno que se ve, y el último gesto que hizo. */
    static final class Visto {
        Vista v;
        int gesto;
        long desde;
        @Nullable Vec3 donde;
        /** La sombra llega un poco después: hacia dónde miraba. */
        float giro;
        boolean conGiro;
    }

    /** La clase viva de ese jugador, o -1. */
    public static int clase(int id) { Visto x = TODOS.get(id); return x == null ? -1 : x.v.clase(); }
    static final Int2ObjectOpenHashMap<Visto> TODOS = new Int2ObjectOpenHashMap<>();

    private static int puede;

    private VistaViva() { }

    static void olvida() { TODOS.clear(); puede = 0; }

    public static void puede(int junto) { puede = junto; }

    // ---------------------------------------------------------------- para la pantalla

    /**
     * Lo que puede hacer ahora quien juega aquí. {@code clave + ".hace"} es qué hace; si {@code puede} no es SI, {@link #falta} es la
     * clave de lo que falta.
     */
    public record Linea(Boton boton, String clave, Boton.Puede puede) {
        public String hace() { return clave + ".hace"; }
        public String falta() {
            return switch (puede) {
                case SI -> "";
                case ESPERA -> "codecinis.viva.falta.espera";
                case BRASA -> "codecinis.viva.falta.brasa";
                case FALTA -> clave + ".falta";
            };
        }
    }

    /** Nulo si no lleva una clase viva. No pregunta nada al servidor: él avisa, hasta cuatro veces por segundo, solo si cambió. */
    @Nullable
    public static Linea linea(Boton b) {
        ClaseViva c = miClase();
        return c == null ? null : new Linea(b, b.clave(c, Boton.mira(puede)), b.puede(puede));
    }

    public static void llega(Vista v) {
        if (v.clase() < 0) TODOS.remove(v.ser());
        else TODOS.computeIfAbsent(v.ser(), i -> new Visto()).v = v;
    }

    public static void gesto(int ser, int cual, @Nullable Vec3 donde) {
        Visto x = TODOS.get(ser);
        if (x == null || Minecraft.getInstance().level == null) return;
        x.gesto = cual;
        x.donde = donde;
        x.desde = Minecraft.getInstance().level.getGameTime();
    }

    /** Lo de quien juega aquí, o nulo si no lleva una clase viva. */
    @Nullable
    public static Vista yo() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || TODOS.isEmpty()) return null;
        Visto x = TODOS.get(p.getId());
        return x == null ? null : x.v;
    }

    @Nullable
    static ClaseViva miClase() {
        Vista v = yo();
        return v == null ? null : Vivas.clase(v.clase());
    }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { olvida(); }
}
