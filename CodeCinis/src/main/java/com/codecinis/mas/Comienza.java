package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.soberano.ClaseDePrueba;
import java.nio.file.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Una partida que empieza con una clase ya puesta, en su primer rango. Lo decide un dato del mundo, {@code data/codecinis_comienza.dat}:
 * sin el, se parte sin clase, como siempre. Pasa una sola vez por jugador y nunca pisa a quien ya tiene clase. El mismo mundo sirve
 * en los dos equipos: en el del autor da la suya y, si el dato lo trae, empieza en otro lugar.
 */
public final class Comienza extends SavedData {
    private static final String ARCHIVO = "codecinis_comienza";
    private static Boolean autor;
    private final CompoundTag dato;
    private Comienza(CompoundTag t) { dato = t; }
    @Nullable private static Comienza en(MinecraftServer s) { return s.overworld().getDataStorage().get(t -> new Comienza(t.copy()), ARCHIVO); }
    @Override public CompoundTag save(CompoundTag t) { return t.merge(dato); }
    /** La edicion del autor se reconoce por un archivo de su equipo, el mismo que mira la tableta. */
    static boolean delAutor() { if (autor == null) autor = Files.exists(Path.of(System.getProperty("user.home", "."), ".nexoarcano", "edicion-del-autor")); return autor; }

    /** En una partida de una sola clase se empieza con ella, en su primer rango. */
    private static void deUna(ServerPlayer p) {
        if (!Edicion.hay() || p.server.isDedicatedServer()) return; CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null || d.archetype() >= 0 || !ClaseDePrueba.cambia(p, Edicion.clase())) return; com.codecinis.manos.Manos.da(p); com.codecinis.camino.Caminos.cuenta(p);
    }

    /** Antes que la sala, para que ella ya lo encuentre con su clase. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (Edicion.hay()) { deUna(p); return; }
        Comienza x = en(p.server); if (x == null) return;
        CompoundTag suyo = Hilo.lee(p, "comienza"); if (suyo.getBoolean("ya")) return;
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null) return;
        boolean mio = delAutor() && x.dato.contains("autor"); if (d.archetype() < 0 && !ClaseDePrueba.cambia(p, x.dato.getInt(mio ? "autor" : "clase"))) return;
        suyo.putBoolean("ya", true); Hilo.guarda(p, "comienza", suyo);
        com.codecinis.manos.Manos.da(p); com.codecinis.camino.Caminos.cuenta(p);
        if (mio && x.dato.contains("ax")) {
            ServerLevel l = p.server.overworld(); int a = x.dato.getInt("ax"), c = x.dato.getInt("az"); l.getChunk(a >> 4, c >> 4);
            BlockPos b = new BlockPos(a, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a, c), c); l.setDefaultSpawnPos(b, 0); p.teleportTo(l, a + .5, b.getY(), c + .5, 0, 0);
        }
    }
}
