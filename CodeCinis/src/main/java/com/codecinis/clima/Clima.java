package com.codecinis.clima;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * El clima no salta. Minecraft pasa de seco a lluvia en cinco segundos; aqui tarda cerca de un minuto en llegar y algo mas en irse. Solo
 * se frena la cuenta que el juego ya lleva y que ya manda a cada jugador: cuando llueve, cuanto y a quien le cae sigue igual.
 */
public final class Clima {
    static final float LLEGA = 1 / 1100F, SE_VA = 1 / 1500F, TRUENA = 1 / 700F;
    private static final Map<ServerLevel, float[]> VA = new WeakHashMap<>();
    private Clima() { }
    /** El paso que toca: hacia donde va el tiempo, sin pasarse. */
    public static float paso(float va, boolean hacia, float sube, float baja) { return Mth.clamp(va + (hacia ? sube : -baja), 0, 1); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPasar(TickEvent.LevelTickEvent e) {
        if (!(e.level instanceof ServerLevel l) || !l.dimensionType().hasSkyLight()) return;
        if (e.phase == TickEvent.Phase.START) { VA.computeIfAbsent(l, k -> new float[] {l.getRainLevel(1), l.getThunderLevel(1) / Math.max(.001F, l.getRainLevel(1))}); return; }
        float[] v = VA.get(l); if (v == null) return; float a = v[0], b = v[1]; v[0] = paso(a, l.getLevelData().isRaining(), LLEGA, SE_VA); v[1] = paso(Mth.clamp(b, 0, 1), l.getLevelData().isThundering(), TRUENA, TRUENA); if (v[0] == a && v[1] == b && l.getRainLevel(1) == a) return; l.setRainLevel(v[0]); l.setThunderLevel(v[1]);
    }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { VA.clear(); }
}
