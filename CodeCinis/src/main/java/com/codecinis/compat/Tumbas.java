package com.codecinis.compat;

import com.codecinis.compat.gravestone.TumbasServidor;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.Pillar;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.tumba.MarcaTumba;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;

/**
 * La única puerta hacia Gravestone. No nombra ninguna clase suya en sus firmas: sin ese mod, las de la subcarpeta nunca se
 * cargan y Code Cinis sigue igual. Nunca toca los objetos de la tumba: solo anota de qué clase era quien cayó.
 */
public final class Tumbas {
    /** Para apagarlas sin tocar el código: {@code -Dcodecinis.sin_tumbas=true}. */
    private static final boolean APAGADAS = Boolean.getBoolean("codecinis.sin_tumbas");

    /** Solo para las pruebas de servidor: hace que leer la clase falle, para ver que la tumba se llena igual. */
    public static volatile boolean fallaDePrueba;

    private Tumbas() {
    }

    public static boolean hay() {
        return !APAGADAS && ModList.get().isLoaded("gravestone");
    }

    /** En el arranque común. La carga propia de cada clase todavía no existe: por ahora, tocar la tumba no reabre nada. */
    public static void enciende() {
        enciende(Tumbas::marca, (jugador, muerte) -> { });
    }

    public static void enciende(Function<ServerPlayer, MarcaTumba> clase, BiConsumer<ServerPlayer, UUID> reabreCarga) {
        if (hay()) MinecraftForge.EVENT_BUS.register(new TumbasServidor(clase, reabreCarga));
    }

    /** Lo que era el jugador en el momento de caer. */
    static MarcaTumba marca(ServerPlayer jugador) {
        if (fallaDePrueba) throw new IllegalStateException("falla pedida por la prueba");
        CodeCinisPlayerData d = jugador.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (d == null) return null;
        int pilares = 0;
        for (Pillar p : Pillar.values()) if (d.hasPillar(p)) pilares |= p.bit();
        return new MarcaTumba(d.archetype(), d.origin(), pilares);
    }
}
