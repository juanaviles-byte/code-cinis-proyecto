package com.codecinis.grimorios;

import com.codecinis.core.mundo.Causas;
import com.codecinis.core.mundo.Causas.*;
import com.codecinis.grimorios.Combate.Duelo;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.codecinis.mundo.Mundo;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Cuando el mundo por causas junta a dos, uno viene a buscar a quien anda cerca. Se le puede dar la razon, oir al otro, repartir entre
 * los dos o, si ya es una crisis, pelear a su lado. Y tambien se puede seguir de largo: entonces se arreglan como puedan.
 */
public final class Asuntos {
    /** El duelo que decide uno, y de que clase es el lado del jugador. */ private static final Map<Duelo, int[]> DECIDE = new WeakHashMap<>();
    private Asuntos() { }
    static void conecta() { MinecraftForge.EVENT_BUS.register(Asuntos.class); }
    static boolean tiene(MinecraftServer s, int clase) { Asunto x = Mundo.de(s).c.abierto; return x != null && x.es(clase); }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.mundo." + c, con), true); }

    /** Una vez al dia, mientras dure, y solo si alguien esta a pie y tranquilo en la tierra. */
    @SubscribeEvent public static void pasa(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || (p.tickCount + p.getId() * 13) % 100 != 0 || p.tickCount < 600) return; Mundo.Datos d = Mundo.de(p.server); Asunto x = d.c.abierto; int dia = Memoria.dia(p.server); if (x == null || d.vino == dia || p.level().dimension() != Level.OVERWORLD || p.isSleeping() || Combate.falta(p) != null || p.getRandom().nextInt(3) != 0) return;
        Portador ya = Encuentros.esta(p.server, x.a); /* si ya anda por aqui, se acerca el mismo; si anda lejos, se espera a que se vaya */ if (ya != null) { if (ya.level() != p.level() || ya.distanceToSqr(p) > 48 * 48 || ya.sigue != null) return; ya.busca = p.getUUID(); ya.seVa = Math.max(ya.seVa, Math.max(dia + 1, x.hasta)); d.vino = dia; d.setDirty(); return; }
        if (Encuentros.trae(p, p.serverLevel(), x.a, false, Math.max(dia + 1, x.hasta))) { d.vino = dia; d.setDirty(); }
    }

    // ------------------------------------------------------------------ que se tiene y que se da

    private static int cuantos(ServerPlayer p, Cosa c) { Item i = Mundo.cosa(c.id(), 1).getItem(); int n = 0; for (ItemStack s : p.getInventory().items) if (s.is(i)) n += s.getCount(); return n; }
    /** De lo que sirve, lo que lleva. −1 si no le alcanza. */
    private static int alcanza(ServerPlayer p, int clase, int grado, boolean mitad) { List<Cosa> l = Causas.TODAS.get(clase).pide(); for (int i = 0; i < l.size(); i++) if (p.isCreative() || cuantos(p, l.get(i)) >= (mitad ? Causas.mitad(l.get(i), grado) : Causas.cuanto(l.get(i), grado))) return i; return -1; }
    private static void saca(ServerPlayer p, Cosa c, int n) { if (p.isCreative()) return; Item i = Mundo.cosa(c.id(), 1).getItem(); for (ItemStack s : p.getInventory().items) if (n > 0 && s.is(i)) { int k = Math.min(n, s.getCount()); s.shrink(k); n -= k; } p.inventoryMenu.broadcastChanges(); }
    private static void deja(ServerPlayer p, int clase, int n) { ItemStack s = Mundo.cosa(Causas.TODAS.get(clase).deja(), n); if (!p.getInventory().add(s)) p.drop(s, false); }

    // ------------------------------------------------------------------ conversar

    static void habla(ServerPlayer p, Portador s) {
        Mundo.Datos d = Mundo.de(p.server); Asunto x = d.c.abierto; if (x == null || !x.es(s.clase())) return; int yo = s.clase(), otro = x.otro(yo); if (d.oidos.add(yo)) { d.setDirty(); Mundo.cuenta(p.server); } Encuentros.cuenta(p); s.espera(600);
        CompoundTag t = new CompoundTag(); t.putString("que", "asunto"); t.putInt("ser", s.getId()); t.putInt("yo", yo); t.putInt("otro", otro); t.putInt("grado", x.grado); t.putInt("dias", Math.max(0, x.hasta - d.c.dia())); t.putString("causa", x.causa); t.putBoolean("da", alcanza(p, yo, x.grado, false) >= 0); t.putInt("con", Math.max(0, alcanza(p, yo, x.grado, false))); t.putBoolean("aqui", cerca(p, otro) != null); t.putBoolean("oyo", d.oidos.contains(otro)); t.putBoolean("mitad", alcanza(p, yo, x.grado, true) >= 0 && alcanza(p, otro, x.grado, true) >= 0); Hilo.a(p, Mundo.QUE, t);
    }
    @org.jetbrains.annotations.Nullable private static Portador cerca(ServerPlayer p, int clase) { Portador q = Encuentros.esta(p.server, clase); return q != null && q.isAlive() && q.level() == p.level() && q.distanceToSqr(p) < 32 * 32 ? q : null; }
    @org.jetbrains.annotations.Nullable private static Portador trae(ServerPlayer p, Portador s, int clase) { Portador q = cerca(p, clase); if (q != null || Encuentros.hay(p.server, clase)) return q; q = Encuentros.alLado(p, s, clase); if (q != null) { q.seVa = Memoria.dia(p.server) + 1; q.espera(1200); } return q; }

    static void haz(ServerPlayer p, Portador s, String que) {
        Mundo.Datos d = Mundo.de(p.server); Asunto x = d.c.abierto; if (x == null || !x.es(s.clase())) return; int yo = s.clase(), otro = x.otro(yo);
        switch (que) {
            case "da" -> { int i = alcanza(p, yo, x.grado, false); if (i < 0) { di(p, "no.alcanza"); return; } Cosa c = Causas.TODAS.get(yo).pide().get(i); saca(p, c, Causas.cuanto(c, x.grado)); razon(p, d, yo); s.playSound(SoundEvents.VILLAGER_YES, .7F, .9F); }
            case "oye" -> { Portador q = trae(p, s, otro); if (q == null) { di(p, "no.viene"); return; } q.getLookControl().setLookAt(p, 60, 60); q.hace(Portador.SALUDA); q.descansa(50); di(p, "viene", q.getName()); q.playSound(SoundEvents.BOOK_PAGE_TURN, 1.2F, .8F); }
            case "reparte" -> { if (!d.oidos.contains(yo) || !d.oidos.contains(otro)) { di(p, "no.oyo"); return; } int i = alcanza(p, yo, x.grado, true), j = alcanza(p, otro, x.grado, true); if (i < 0 || j < 0) { di(p, "no.alcanza"); return; } Cosa a = Causas.TODAS.get(yo).pide().get(i), b = Causas.TODAS.get(otro).pide().get(j); /* si los dos piden lo mismo, tiene que haber para los dos */ if (a.id().equals(b.id()) && !p.isCreative() && cuantos(p, a) < Causas.mitad(a, x.grado) + Causas.mitad(b, x.grado)) { di(p, "no.alcanza"); return; } saca(p, a, Causas.mitad(a, x.grado)); saca(p, b, Causas.mitad(b, x.grado)); trato(p, d); }
            case "lado" -> { if (x.grado < Causas.CRISIS) return; String f = Combate.falta(p); if (f != null) { p.displayClientMessage(Component.translatable("codecinis.portador.no." + f), true); return; } Portador q = trae(p, s, otro); if (q == null) { di(p, "no.viene"); return; } if (Combate.empieza(p.serverLevel(), List.<LivingEntity>of(p, s), List.of(q))) DECIDE.put(Combate.EN.get(p.getUUID()), new int[] {yo, otro}); }
            default -> { }
        }
    }
    private static void razon(ServerPlayer p, Mundo.Datos d, int gana) {
        Asunto x = d.c.abierto; int pierde = x.otro(gana), g = x.grado; siente(p, gana, 10 + 5 * g, 6); siente(p, pierde, -6 - 4 * g, 2); deja(p, gana, 1 + g); Mundo.termino(p.server, d, d.c.cierra(gana, false), p); di(p, "fin.razon" + (g == Causas.CRISIS ? ".crisis" : ""), Portador.titulo(gana), Portador.titulo(pierde)); Mundo.cuenta(p.server);
    }
    private static void trato(ServerPlayer p, Mundo.Datos d) {
        Asunto x = d.c.abierto; for (int c : new int[] {x.a, x.b}) { siente(p, c, 6 + 3 * x.grado, 8); deja(p, c, 1); } Mundo.termino(p.server, d, d.c.cierra(-1, false), p); di(p, "fin.trato", Portador.titulo(x.a), Portador.titulo(x.b)); p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .9F);
    }
    /** Lo recuerda aunque no este. */
    private static void siente(ServerPlayer p, int clase, int confia, int respeta) { UUID u = Portador.numero(clase); Memoria.cambia(u, p, Memoria.Faceta.CONFIANZA, confia); Memoria.cambia(u, p, Memoria.Faceta.RESPETO, respeta); }

    static void termina(Duelo d) {
        int[] q = DECIDE.remove(d); if (q == null || d.gana == -2) return; Mundo.Datos m = Mundo.de(d.l.getServer()); Asunto x = m.c.abierto; if (x == null || !x.es(q[0]) || !x.es(q[1])) return; ServerPlayer[] p = {null}; Combate.cada(d, o -> { if (o.ser instanceof ServerPlayer s) p[0] = s; }); if (p[0] == null) return;
        if (d.gana == 0) razon(p[0], m, q[0]); else { Fin f = m.c.cierra(d.gana == 1 ? q[1] : -1, false); Mundo.termino(d.l.getServer(), m, f, p[0]); di(p[0], d.gana == 1 ? "fin.perdio" : "fin.empate", Portador.titulo(q[1]), Portador.titulo(q[0])); }
    }
}
