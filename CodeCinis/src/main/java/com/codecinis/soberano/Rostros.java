package com.codecinis.soberano;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Los cinco rostros de la mascara. Sin elegir nada, sigue a la magia de la clase que llevaba antes; tambien se puede fijar uno desde
 * el libro. Los gestos son los mismos en todos: cambian el metal, la luz y la corona.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Rostros {
    public static final String[] TODOS = {"madre", "virtud", "temple", "sombras", "oficio"};
    /** Por el numero de la clase con que convive. */
    private static final int[] SEGUN = {1, 0, 0, 0, 0, 2, 0, 4, 3, 2, 3, 4, 3, 2, 4, 2, 2, 4, 2, 4, 4, 4, 1, 3, 3};
    private static final Map<UUID, Integer> VISTO = new HashMap<>();

    /** En cada juego: el rostro de cada jugador a la vista, y lo que eligio el propio: -1, el de su magia. */
    public static final Map<Integer, Integer> EN = new HashMap<>();
    public static int mio = -1;

    private Rostros() { }

    static {
        Hilo.atiende("rostro", (p, t) -> { if (es(p)) { int n = t.getInt("n"); CompoundTag q = new CompoundTag(); q.putInt("n", n < 0 || n >= TODOS.length ? -1 : n); Hilo.guarda(p, "rostro", q); VISTO.remove(p.getUUID()); } });
        Hilo.escucha("rostro", t -> { EN.put(t.getInt("e"), t.getInt("r")); if (t.contains("m")) mio = t.getInt("m"); });
    }

    private static boolean es(ServerPlayer p) { CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); return d != null && d.archetype() == ClaseDePrueba.NUMERO; }

    public static int de(ServerPlayer p) {
        CompoundTag q = Hilo.lee(p, "rostro");
        if (q.contains("n") && q.getInt("n") >= 0) return q.getInt("n");
        int a = ClaseDePrueba.antes(p);
        return a >= 0 && a < SEGUN.length ? SEGUN[a] : 0;
    }

    /** Una vez por segundo, dentro de la revision de siempre. */
    @SubscribeEvent
    public static void alPasar(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || e.player.tickCount % 20 != 7 || !(e.player instanceof ServerPlayer p) || !es(p)) return;
        int r = de(p);
        Integer v = VISTO.put(p.getUUID(), r);
        if (v == null || v != r) { CompoundTag t = cuenta(p, r); Hilo.aTodos(p, "rostro", t); t.putInt("m", Hilo.lee(p, "rostro").contains("n") ? Hilo.lee(p, "rostro").getInt("n") : -1); Hilo.a(p, "rostro", t); }
    }
    private static CompoundTag cuenta(ServerPlayer p, int r) { CompoundTag t = new CompoundTag(); t.putInt("e", p.getId()); t.putInt("r", r); return t; }

    @SubscribeEvent public static void alVer(PlayerEvent.StartTracking e) { if (e.getTarget() instanceof ServerPlayer p && e.getEntity() instanceof ServerPlayer ve && es(p)) Hilo.a(ve, "rostro", cuenta(p, de(p))); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { VISTO.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alRenacer(PlayerEvent.PlayerRespawnEvent e) { VISTO.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent e) { VISTO.remove(e.getEntity().getUUID()); }
}
