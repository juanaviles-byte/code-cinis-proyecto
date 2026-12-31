package com.codecinis.memoria;

import com.codecinis.core.lugares.*;
import com.codecinis.core.memoria.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Lugares;
import com.codecinis.magic.Fights;
import com.codecinis.mas.Pueblos;
import com.codecinis.monstruos.FamaEvent;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;

/** De donde vienen los recuerdos: sucesos que ya pasaban en el juego. Y el unico recordatorio al volver a un lugar. */
public final class Cruces {
    private static final Map<UUID, String> EN = new HashMap<>(); private record Falta(int pagina, long desde) { } private static final Map<UUID, Falta> RECUERDA = new HashMap<>();
    private Cruces() { }
    private static boolean vale(Entity e) { return e instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator(); }

    /** Lo que cada sistema guarda del jugador, comparado con lo de antes. Asi ninguno tuvo que aprender a avisar. */
    static void guardo(ServerPlayer p, String que, CompoundTag a, CompoundTag b) {
        if (!vale(p)) return; switch (que) {
            case "red" -> { int n = b.getInt("paso"); if (n > a.getInt("paso")) Memoria.confirma(p, "red_paso", null, "" + n); }
            case "mascara" -> { int n = b.getInt("paso"); if (n > 0 && n != a.getInt("paso")) Memoria.confirma(p, "mascara_paso", null, "" + n); }
            case "cartas" -> { for (String k : new String[] {"ganados", "perdidos"}) if (b.getInt(k) > a.getInt(k)) Memoria.confirma(p, k.equals("ganados") ? "duelo_ganado" : "duelo_perdido", null, "", List.of()); }
            case "pueblos" -> { CompoundTag x = a.getCompound("vistos"), y = b.getCompound("vistos"); for (String k : y.getAllKeys()) { String[] s = Pueblos.de(k); if (s == null) continue; if (!x.contains(k)) Memoria.confirma(p, "pueblo_conocido", null, s[2], List.of()); if (y.getCompound(k).getInt("hechos") > x.getCompound(k).getInt("hechos")) Memoria.confirma(p, "encargo_hecho", null, s[2]); } }
            default -> { }
        }
    }
    /** Un lugar cambio y alguien volvio a verlo. */
    public static void lugar(ServerPlayer p, Zona z, String zona, boolean obra) { Memoria.confirma(p, obra ? "lugar_obra" : "lugar_cambia", null, "@codecinis.lugares." + (obra ? "tiene." + z.obra : "vuelve." + Zona.ETAPA[z.etapa]), List.of(), zona); }
    /** Se cerro un duelo entre dos. Se anota como termino y nada mas: ni manos, ni cartas, ni escenario. */
    public static void duelo(ServerPlayer gana, ServerPlayer pierde) { if (gana != null && pierde != null) Memoria.confirma(gana, "duelo_entre", pierde, ""); }

    // ------------------------------------------------------------------ la gente

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alHerir(LivingDamageEvent e) { if (!e.isCanceled() && e.getAmount() > 0 && e.getEntity() instanceof AbstractVillager v && vale(e.getSource().getEntity())) Memoria.confirma((ServerPlayer) e.getSource().getEntity(), "aldeano_golpeado", v, ""); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMorir(LivingDeathEvent e) {
        if (e.isCanceled() || e.getEntity().level().isClientSide) return; LivingEntity q = e.getEntity(); if (q instanceof Villager v) Vecinos.falta(v); if (!vale(e.getSource().getEntity())) return; ServerPlayer p = (ServerPlayer) e.getSource().getEntity();
        if (q instanceof AbstractVillager) Memoria.confirma(p, "aldeano_muerto", q, ""); else if (q instanceof Mob m && q instanceof Enemy) { LivingEntity v = m.getTarget() instanceof AbstractVillager ? m.getTarget() : m.getLastHurtMob() instanceof AbstractVillager && m.tickCount - m.getLastHurtMobTimestamp() < 200 ? m.getLastHurtMob() : null; if (v != null && v.isAlive()) Memoria.confirma(p, "aldeano_ayudado", v, ""); }
    }
    @SubscribeEvent public static void alSanar(LivingConversionEvent.Post e) { if (!(e.getEntity() instanceof ZombieVillager z) || !(e.getOutcome() instanceof Villager v) || !(z.level() instanceof ServerLevel l)) return; CompoundTag t = z.saveWithoutId(new CompoundTag()); ServerPlayer p = t.hasUUID("ConversionPlayer") ? l.getServer().getPlayerList().getPlayer(t.getUUID("ConversionPlayer")) : null; if (p != null && p.level() == l) Memoria.confirma(p, "aldeano_curado", v, "", Memoria.testigos(v, p)); }
    /** El que se acuerda de ti, y tu de el. */
    @SubscribeEvent public static void alHacerseFama(FamaEvent e) { boolean ella = e.ser().equals("bruja") || e.ser().equals("arana") || e.ser().equals("cueva"); Memoria.confirma(e.jugador(), "fama_" + e.momento().name().toLowerCase(Locale.ROOT), null, "@" + e.apodo().clave(ella)); }

    // ------------------------------------------------------------------ volver a un lugar

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 17 || !vale(p) || !p.isAlive()) return; Cronica c = Memoria.de(p.server); UUID u = p.getUUID(); long t = p.level().getGameTime(); Vecinos.alPasar(p, c);
        String k = Lugares.clave(p.level(), p.blockPosition()), antes = EN.put(u, k); if (!k.equals(antes)) { int hoy = Memoria.dia(p.server); if (antes != null) c.sale(u, antes, hoy); Pagina q = c.vuelve(u, k, hoy); if (q != null) RECUERDA.put(u, new Falta(q.n, t)); else RECUERDA.remove(u); }
        // Un rato despues de llegar, y nunca en medio de una pelea.
        Falta f = RECUERDA.get(u); if (f == null || t - f.desde < 80 || Fights.recent(p)) return; RECUERDA.remove(u); Pagina q = c.pagina(u, f.pagina); if (q == null || t - f.desde > 1200) return; CompoundTag x = Vista.nota(c, q.notas.get(q.notas.size() - 1)); x.putString("que", "recuerda"); Hilo.a(p, "memoria", x);
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) { Cronica c = Memoria.de(p.server); c.lector(p.getUUID()); Memoria.llama(c, p); Vista.manda(p); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { String k = EN.remove(p.getUUID()); RECUERDA.remove(p.getUUID()); if (k != null) Memoria.de(p.server).sale(p.getUUID(), k, Memoria.dia(p.server)); } }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { EN.clear(); RECUERDA.clear(); Vecinos.olvida(); }
}
