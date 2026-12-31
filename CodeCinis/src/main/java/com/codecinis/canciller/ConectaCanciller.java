package com.codecinis.canciller;

import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.DistExecutor;

/** Todo lo de la clase 3 que no es un boton, y el puente y la posta, que son de cualquiera. Lo llama su propia clase al registrarse: no hay que tocar nada mas. */
public final class ConectaCanciller {
    private ConectaCanciller() { }
    public static void conecta(IEventBus bus) {
        MinecraftForge.EVENT_BUS.register(ConectaCanciller.class); Hilo.atiende(Cancilleria.QUE, Cancilleria::pide);
        Eco.conecta(); Mando.conecta(bus); Memoria.tipo("acuerdo_cumplido", 0); Memoria.tipo("pacto_cumplido", Memoria.HITO); Memoria.tipo("pacto_roto", Memoria.HITO); Memoria.tipo("acuerdo_roto", 0); Memoria.tipo("acuerdo_reparado", 0); for (String s : new String[] {"llego", "tarde", "perdida", "recuperada"}) Memoria.tipo("posta_" + s, Memoria.HITO); Memoria.tipo("paso_tenido", Memoria.HITO); Memoria.tipo("paso_abierto", Memoria.HITO);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.canciller.VistaCanciller.conecta(bus));
    }
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) { if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 11 && p.isAlive() && !p.isSpectator()) { Cancilleria.segundo(p); Mando.segundo(p); } }
    /** La escena va antes que cada jugador: en el mismo segundo todos ven lo mismo. */
    @SubscribeEvent public static void alMundo(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.START) Mando.mundo(e.getServer()); if (e.phase == TickEvent.Phase.START && e.getServer().getTickCount() % 20 == 5) { PuenteYPosta.mundo(e.getServer()); Eco.pasa(e.getServer()); } }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { LivingEntity q = e.getEntity(); if (q instanceof ServerPlayer p) Cancilleria.cae(p); else if (q instanceof Villager v && v.getServer() != null) { PuenteYPosta.muere(v); for (ServerPlayer p : v.getServer().getPlayerList().getPlayers()) Cancilleria.muere(v, p); } }
    @SubscribeEvent public static void alHerir(LivingHurtEvent e) { if (e.getEntity() instanceof Villager v && e.getSource().getEntity() instanceof ServerPlayer p) Cancilleria.hiere(p, v); else if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) com.codecinis.viva.clases.ArquitectoDelSello.enciende(p, e.getEntity().position()); }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) { Cancilleria.entra(p); Mando.cuenta(p); } }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) Cancilleria.sale(p); }
    @SubscribeEvent public static void alLlegar(EntityJoinLevelEvent e) { if (!e.getLevel().isClientSide && PuenteYPosta.sobra(e.getEntity())) e.setCanceled(true); }
    /** La mula lleva remedios ajenos: no se monta, no se abre y no se amarra. */
    @SubscribeEvent public static void alUsar(PlayerInteractEvent.EntityInteract e) { if (e.getTarget().getPersistentData().contains(PuenteYPosta.SENA)) { e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME); } }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { Cancilleria.olvida(); Gente.olvida(); PuenteYPosta.olvida(); Senuelo.olvida(); Ojo.olvida(); Obra.olvida(); Mando.olvida(); Eco.olvida(); }
    /** Encendio algo. Si adentro rige su propia ley de que nada arda, la rompio. */
    @SubscribeEvent public static void alPoner(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e) { if (e.getEntity() instanceof ServerPlayer p && e.getPlacedBlock().is(net.minecraft.tags.BlockTags.FIRE)) com.codecinis.viva.clases.ArquitectoDelSello.enciende(p, net.minecraft.world.phys.Vec3.atBottomCenterOf(e.getPos())); }
}
