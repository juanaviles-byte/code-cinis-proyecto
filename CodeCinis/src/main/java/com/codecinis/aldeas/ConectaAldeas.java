package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.codecinis.senales.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.DistExecutor;

/** Lo que une a las aldeas con el resto: señales, golpes, y lo que cada juego necesita saber de la gente que ve. */
final class ConectaAldeas {
    static final String QUE = "gente";
    private ConectaAldeas() { }
    static void conecta() { MinecraftForge.EVENT_BUS.register(ConectaAldeas.class); MinecraftForge.EVENT_BUS.register(Fuentes.class); MinecraftForge.EVENT_BUS.register(Faenas.class); Senales.SERES.add(Contesta::oye); Senales.LUGARES.add(Contesta::pasa); Hilo.atiende(QUE, (p, t) -> { }); DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.aldeas.VistaAldeas.conecta()); }

    /** El rol viaja solo a quien ve a esa persona; nada mas de ella sale del servidor. */
    static void cuenta(Villager v, ServerPlayer j) { if (v.getServer() == null) return; Pueblo p = Aldeas.vive(v.getServer(), v.getUUID()); Alguien a = p == null ? null : p.de(v); if (a == null || a.rol == null) return; CompoundTag t = new CompoundTag(); t.putInt("ser", v.getId()); t.putInt("rol", a.rol.ordinal()); t.putInt("tipo", p.t().ordinal()); net.minecraft.world.item.Item m = Vida.enMano(a.id); if (v.getClass() != Villager.class) t.putString("mano", m == null ? "" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(m).toString()); if (j != null) Hilo.a(j, QUE, t); else Hilo.aTodos(v, QUE, t); }
    @SubscribeEvent public static void alVer(PlayerEvent.StartTracking e) { if (e.getEntity() instanceof ServerPlayer j && e.getTarget() instanceof Villager v) cuenta(v, j); }

    /** Le pegaron. Lo saben el, los que miraban y los de su casa; los demas se enteran despues. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alHerir(LivingDamageEvent e) {
        if (e.isCanceled() || e.getAmount() <= 0 || !(e.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel l)) return; Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); if (p == null) return; Vida.suelta(v); if (!(e.getSource().getEntity() instanceof ServerPlayer j) || j instanceof net.minecraftforge.common.util.FakePlayer) return; Set<UUID> ven = new HashSet<>(); for (Villager o : p.estan) if (o != v && o.isAlive() && !o.isSleeping() && o.distanceToSqr(v) < 256 && o.hasLineOfSight(v)) ven.add(o.getUUID()); p.avisa(l, p.c.golpe(v.getUUID(), j.getUUID(), e.getAmount(), ven, Memoria.dia(l.getServer()))); p.avisa(l.getServer()); Faenas.corta(j, "golpe");
    }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { Contesta.olvida(); }
}
