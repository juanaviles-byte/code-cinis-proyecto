package com.codecinis.vivo;

import com.codecinis.aldeas.*;
import com.codecinis.core.lugares.Zona;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Le cuenta a cada juego como estan los lugares de alrededor, para que se vean: donde, que tan grande y en que etapa. Se mira cada dos
 * segundos lo que {@link Lugares} ya sabe y viaja solo si cambio. Si hay aldea, tambien cuenta su animo.
 */
public final class Cuenta {
    private static final Map<UUID, CompoundTag> DICHO = new HashMap<>();
    private Cuenta() { }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(Cuenta.class); }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 11) return; ServerLevel l = p.serverLevel(); Lugares u = Lugares.de(p.server); int d = Lugares.dia(p.server); ListTag z = new ListTag(); BlockPos b = p.blockPosition();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { String k = Lugares.clave(l, b.offset(i * Zona.LADO, 0, j * Zona.LADO)); Zona q = u.mira(k); if (q == null || !q.medio || q.etapa == Zona.NADA && !q.cansada(d) || Math.hypot(q.x - b.getX(), q.z - b.getZ()) > 130) continue; CompoundTag t = new CompoundTag(); t.putString("k", k); t.putInt("x", q.x); t.putInt("y", q.y); t.putInt("z", q.z); t.putInt("e", q.etapa); t.putInt("g", q.grado); t.putInt("p", q.peso); t.putBoolean("c", q.cansada(d)); z.add(t); }
        Pueblo a = Pueblo.de(l, b); if (a != null) { int n = a.nivel(Cosa.ANIMO), w = a.nivel(Cosa.AGUA); int etapa = n >= 3 ? Zona.SANA : n == 0 || w == 0 ? Zona.SECA : Zona.NADA; if (etapa != Zona.NADA) { CompoundTag t = new CompoundTag(); t.putString("k", "aldea" + a.clave); t.putInt("x", a.campana.getX()); t.putInt("y", a.campana.getY()); t.putInt("z", a.campana.getZ()); t.putInt("e", etapa); t.putInt("r", 34); z.add(t); } }
        CompoundTag t = new CompoundTag(); t.put("z", z); if (t.equals(DICHO.get(p.getUUID()))) return; DICHO.put(p.getUUID(), t.copy()); Hilo.a(p, "vivo", t);
    }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { DICHO.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void alCambiar(PlayerEvent.PlayerChangedDimensionEvent e) { DICHO.remove(e.getEntity().getUUID()); }
}
