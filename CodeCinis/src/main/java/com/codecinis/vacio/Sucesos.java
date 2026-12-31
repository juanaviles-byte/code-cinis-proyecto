package com.codecinis.vacio;

import static com.codecinis.vacio.Queda.*;

import com.codecinis.core.*;
import com.codecinis.core.vacio.*;
import com.codecinis.magic.Fights;
import com.codecinis.vacio.Suyo.Sitio;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.common.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModList;

/** Lo que ya pasa en el juego y este camino anota: donde puso una luz, que cama es la suya, donde algo termino. Nada busca por el mundo. */
public final class Sucesos {
    private Sucesos() { }
    private static boolean vale(Entity e) { return e instanceof ServerPlayer p && !(e instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator() && p.connection != null; }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) {
        if (e.isCanceled() || !vale(e.getEntity())) return; ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); int d = dia(p); BlockState s = e.getPlacedBlock(); Block b = s.getBlock(); BlockPos q = e.getPos(); Level l = p.level(); u.ruido = 2;
        if (b instanceof TorchBlock && !(b instanceof RedstoneTorchBlock) || b instanceof LanternBlock) { Suyo.pone(u.luces, new Sitio(l, q, d), 12); u.antorcha = new Sitio(l, q, d); }
        else if (b instanceof DoorBlock) u.puerta = new Sitio(l, q, d); else if (b instanceof BedBlock) Suyo.pone(u.camas, new Sitio(l, q, d), 6);
        else if (b instanceof SignBlock) { u.guarda(p); if (u.casa != null && u.casa.cerca(p, 12) && !l.canSeeSky(q)) Vislumbres.sucede(p, Escena.CUARTO_CON_LETREROS); return; }
        else if (s.isCollisionShapeFullBlock(l, q)) { if (u.obra != null && u.obra.dia == d && u.obra.aqui(l) && u.obra.b.closerThan(q, 12)) u.enObra++; else if (u.encargo.equals("obra") && u.encargoEn != null) { if (u.encargoEn.aqui(l) && u.encargoEn.b.closerThan(q, 12) && ++u.encargoVan >= 8) cumple(p, u); } else { u.obra = new Sitio(l, q, d); u.enObra = 1; } if (u.enObra % 8 != 1) return; }
        else return; u.guarda(p);
    }
    @SubscribeEvent public static void alPicar(BlockEvent.BreakEvent e) { if (vale(e.getPlayer())) Suyo.de((ServerPlayer) e.getPlayer()).ruido = 2; }
    @SubscribeEvent public static void alHacerSendero(BlockEvent.BlockToolModificationEvent e) { if (!e.isSimulated() && e.getToolAction() == ToolActions.SHOVEL_FLATTEN && vale(e.getPlayer())) { ServerPlayer p = (ServerPlayer) e.getPlayer(); Suyo u = Suyo.de(p); if (u.sendero == null) { u.sendero = new Sitio(p.level(), e.getPos(), dia(p)); u.guarda(p); } } }
    /** Una herramienta que se rompe, en el lugar donde se rompio. */
    @SubscribeEvent public static void alRomperse(PlayerDestroyItemEvent e) { if (!vale(e.getEntity()) || !e.getOriginal().isDamageableItem()) return; ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); Suyo.pone(u.fines, new Sitio(p.level(), p.blockPosition(), dia(p)), 4); u.recuerda(dia(p), V + "cronica.herramienta", Component.Serializer.toJson(Component.translatable(e.getOriginal().getDescriptionId()))); u.guarda(p); }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alMorir(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && vale(p)) { Suyo u = Suyo.de(p); if (e.isCanceled()) return; Hueco.alCaer(p, u); cierraVista(p, u); Suyo.pone(u.fines, new Sitio(p.level(), p.blockPosition(), dia(p)), 4); u.recuerda(dia(p), V + "cronica.caida", Component.Serializer.toJson(Queda.lugar(p, new Sitio(p.level(), p.blockPosition(), 0)))); u.guarda(p); return; }
        if (e.getEntity() instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p && vale(p) && !(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) && e.getEntity() instanceof Animal a) { Suyo u = Suyo.de(p); Suyo.pone(u.fines, new Sitio(a.level(), a.blockPosition(), dia(p)), 4); u.recuerda(dia(p), V + "cronica.animal_fin", a.getName().getString()); if (a.getName().getString().equals(u.bestia)) u.bestia = ""; u.guarda(p); }
        if (e.getSource().getEntity() instanceof ServerPlayer p && vale(p)) { Suyo u = Suyo.de(p); if (e.getEntity() instanceof ElderGuardian) { u.guardian = dia(p); u.guarda(p); } if (u.c.etapa > 0 && !u.c.cerrado && BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).toString().equals("aether:sun_spirit")) com.codecinis.mind.Mente.anotar(p, c("sol").getString()); }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAmansar(AnimalTameEvent e) { if (e.isCanceled() || !vale(e.getTamer())) return; ServerPlayer p = (ServerPlayer) e.getTamer(); Suyo u = Suyo.de(p); u.recuerda(dia(p), V + "cronica.animal", Component.Serializer.toJson(Component.translatable(e.getAnimal().getType().getDescriptionId()))); u.guarda(p); }
    /** Lo que se logra en el juego tambien es un recuerdo. */
    @SubscribeEvent public static void alLograr(AdvancementEvent.AdvancementEarnEvent e) { if (!vale(e.getEntity())) return; var a = e.getAdvancement(); if (a.getDisplay() == null || a.getDisplay().isHidden() || a.getId().getPath().startsWith("recipes") || a.getParent() == null) return; ServerPlayer p = (ServerPlayer) e.getEntity(); String s = Component.Serializer.toJson(a.getDisplay().getTitle()); if (s.length() > 200) return; Suyo u = Suyo.de(p); u.recuerda(dia(p), V + "cronica.logro", s); u.guarda(p); }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alTocar(PlayerInteractEvent.EntityInteract e) {
        if (e.isCanceled() || e.getHand() != InteractionHand.MAIN_HAND || !vale(e.getEntity())) return; ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); int d = dia(p); ItemStack s = e.getItemStack();
        if (s.is(Items.NAME_TAG) && s.hasCustomHoverName() && e.getTarget() instanceof Animal) { u.bestia = s.getHoverName().getString(); if (u.bestia.length() > 24) u.bestia = u.bestia.substring(0, 24); u.recuerda(d, V + "cronica.nombre", u.bestia); u.guarda(p); return; }
        if (!(e.getTarget() instanceof Villager v)) return;
        if (u.encargo.equals("visita") && u.encargoEn != null && u.encargoEn.cerca(p, 64) && p.level().getDayTime() % 24000 >= 6000 && p.level().getDayTime() % 24000 < 13000) cumple(p, u);
        u.vecino = new Sitio(p.level(), v.blockPosition(), d); if (u.q.abiertas.size() >= 3 && u.saludo != d) { u.saludo = d; di(p, Component.empty().append(v.getDisplayName()).append(": ").append(c("q.3"))); } u.guarda(p);
    }
    /** Comer con alguien al lado. */
    @SubscribeEvent public static void alComer(LivingEntityUseItemEvent.Finish e) { if (!vale(e.getEntity()) || !e.getItem().isEdible()) return; ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); if (u.q.abiertas.isEmpty() || Fights.recent(p) || p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5), q -> q != p && (q instanceof Villager || q instanceof Player)).isEmpty()) return; Vislumbres.cierra(p, u, "comer"); }
    @SubscribeEvent public static void alLeer(PlayerInteractEvent.RightClickItem e) {
        if (!vale(e.getEntity()) || !e.getItemStack().is(Items.WRITTEN_BOOK) || !e.getItemStack().hasTag()) return; ServerPlayer p = (ServerPlayer) e.getEntity(); CompoundTag t = e.getItemStack().getTag(); if (t.getString("author").equals(p.getGameProfile().getName())) return; Suyo u = Suyo.de(p); int n = (t.getString("title") + "|" + t.getString("author") + "|" + t.getList("pages", 8).size()).hashCode();
        if (u.leidos.contains(n)) Vislumbres.sucede(p, Escena.MEJOR_PENSADO); else { u.leidos.add(n); while (u.leidos.size() > 24) u.leidos.remove(0); u.guarda(p); }
    }

    /** Al despertar, si durmio la noche entera. */
    @SubscribeEvent public static void alDespertar(PlayerWakeUpEvent e) {
        if (!vale(e.getEntity()) || e.getEntity().level().getDayTime() % 24000 > 2000) return; ServerPlayer p = (ServerPlayer) e.getEntity(); BlockPos b = p.getSleepingPos().orElse(null); if (b == null) return; Suyo u = Suyo.de(p); int d = dia(p); Level l = p.level(); Sitio s = new Sitio(l, b, d); boolean mia = u.casa != null && u.casa.es(l, b) || u.camas.stream().anyMatch(x -> x.aqui(l) && x.b.closerThan(b, 1.5)), fuera = l.canSeeSky(b.above());
        boolean ajena = u.casa != null && !mia && !(u.otra != null && u.otra.es(l, b)); if (mia || u.casa == null || u.otra != null && u.otra.es(l, b)) u.casa = s; u.otra = s; u.recuerda(d, V + "cronica.cama", Component.Serializer.toJson(Queda.lugar(p, s))); u.guarda(p);
        if (!u.q.abiertas.isEmpty() && !l.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(8), a -> a.hasCustomName() || a instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())).isEmpty()) { Vislumbres.cierra(p, u, "dormir"); return; }
        if (u.guardian == d - 1 || u.guardian == d) Vislumbres.sucede(p, Escena.CARTA_MOJADA); if (ajena) Vislumbres.sucede(p, Escena.COCINA_AJENA); if (fuera && conoce(p, 2)) Vislumbres.sucede(p, Escena.MARCAS_A_LA_DERECHA);
    }
    /** Ese pueblo ya lo conoce. Los gremios con nombre todavia no se juegan: esto queda listo para cuando den confianza. */
    private static boolean conoce(ServerPlayer p, int pueblo) { return CodeCinisColecciones.get(p.server).of(p.getUUID()).guildTrust(pueblo) > 0; }
    /** Belquor dio su hora y se anoto. Lo llama quien construya a ese personaje. */
    public static void casiSeguro(ServerPlayer p) { Vislumbres.sucede(p, Escena.CASI_SEGURO); }
    /** Abrio el libro de noche. */
    static void leeDeNoche(ServerPlayer p) { if (p.level().isNight() && conoce(p, 3)) Vislumbres.sucede(p, Escena.TURNO_DE_GUARDIA); }

    /** Si algo lo toca, lo que estaba leyendo se cierra. No pierde nada: la pagina sigue ahi. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alDoler(LivingDamageEvent e) { if (!e.isCanceled() && e.getAmount() > 0 && vale(e.getEntity())) { ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); u.ruido = 3; cierraVista(p, u); } }

    private static final ResourceLocation TELE = new ResourceLocation("refurbished_furniture", "television");
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !vale(e.player) || e.player.tickCount % 20 != 17 || !e.player.isAlive()) return; ServerPlayer p = (ServerPlayer) e.player; Suyo u = Suyo.de(p); if (u.c.cerrado) return; Level l = p.level(); int d = dia(p);
        boolean quieto = Math.abs(p.getX() - u.x) + Math.abs(p.getY() - u.y) + Math.abs(p.getZ() - u.z) < .2; u.x = p.getX(); u.y = p.getY(); u.z = p.getZ(); u.quieto = quieto ? u.quieto + 1 : 0; if (u.ruido > 0) u.ruido--; Reversos.pasa(p);
        if (u.c.etapa > 0) { Hueco.revisa(p, u); if (Hueco.enMano(p)) { int era = u.quietud; u.quietud = Calma.pasa(era, u.quieto, l.getMaxLocalRawBrightness(p.blockPosition()), u.ruido > 0 || p.isSprinting(), Fights.recent(p)); if (era != u.quietud) { u.guarda(p); quietud(p, u); } } }
        for (Sitio s : u.luces) if (s.dia != d && s.cerca(p, 48)) s.dia = d; if (u.casa != null && u.casa.dia != d && u.casa.cerca(p, 24)) { int fuera = d - u.casa.dia; u.casa.dia = d; u.guarda(p); if (fuera >= 3) Vislumbres.sucede(p, Escena.LISTA_DE_LA_CASA); }
        // Lo pendiente: la luz se apago, o la promesa se cumplio.
        if (u.c.etapa == 4 && u.c.hecha) { if (u.encargo.equals("luz") && u.encargoEn != null && u.encargoEn.cerca(p, 32) && com.codecinis.mas.Cargado.esta(l, u.encargoEn.b) && l.getBlockState(u.encargoEn.b).getLightEmission() == 0) { u.luces.removeIf(s -> s.b.equals(u.encargoEn.b)); cumple(p, u); } else if (u.encargo.equals("promesa") && CodeCinisColecciones.get(p.server).of(p.getUUID()).missionSlot(u.mision) < 0) cumple(p, u); }
        for (Sitio s : u.cofres) if (s.dia >= 0 && s.aqui(l) && Math.abs(s.b.getX() - p.getX()) < 14 && Math.abs(s.b.getZ() - p.getZ()) < 14) { s.dia = -1; u.guarda(p); cuenta(p); }
        // La noche sin luna, pasada sin nadie mas.
        if (l.dimension() == Level.OVERWORLD) { long h = l.getDayTime() % 24000; if (l.getMoonPhase() == 4 && h > 13000 && h < 23000) { if (u.luna != -2) { u.luna = -2; u.solo = true; } if (u.solo && l.players().stream().anyMatch(q -> q != p && q.distanceToSqr(p) < 96 * 96)) u.solo = false; } else if (u.luna == -2 && h < 12000) { u.luna = d; u.guarda(p); if (p.tickCount > 200) Vislumbres.sucede(p, Escena.DIA_CORREGIDO); } }
        nota(p, u);
        boolean mapa = p.getMainHandItem().getItem() instanceof MapItem || p.getOffhandItem().getItem() instanceof MapItem; if (mapa && !u.mapa) alVerMapa(p, u); u.mapa = mapa;
        if (l.isThundering() && p.tickCount % 200 == 17 && ModList.get().isLoaded("refurbished_furniture") && tele(p)) Vislumbres.sucede(p, Escena.SIN_SENAL);
    }
    private static void alVerMapa(ServerPlayer p, Suyo u) {
        Vislumbres.sucede(p, Escena.CUENTA_DEL_CORRAL); ItemStack s = p.getMainHandItem().getItem() instanceof MapItem ? p.getMainHandItem() : p.getOffhandItem(); MapItemSavedData m = MapItem.getSavedData(s, p.level()); if (m == null || u.casa == null || !u.casa.mundo.equals(m.dimension.location().toString())) return; int lado = 64 << m.scale; if (Math.abs(u.casa.b.getX() - m.centerX) >= lado || Math.abs(u.casa.b.getZ() - m.centerZ) >= lado) return;
        int n = 0; for (byte b : m.colors) if (b == 0) n++; if (n <= 160) Vislumbres.sucede(p, Escena.PIEZA_SIN_NOMBRE);
    }
    private static boolean tele(ServerPlayer p) { for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 6, 3, 6)) { BlockState s = p.level().getBlockState(b); if (BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(TELE) && s.hasProperty(BlockStateProperties.POWERED) && s.getValue(BlockStateProperties.POWERED)) return true; } return false; }

    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (vale(e.getEntity())) { ServerPlayer p = (ServerPlayer) e.getEntity(); Suyo u = Suyo.de(p); u.muestra = null; if (u.cronica.isEmpty()) { u.recuerda(dia(p), V + "cronica.llegada", ""); u.guarda(p); } cuenta(p); } }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent e) { if (vale(e.getEntity())) cuenta((ServerPlayer) e.getEntity()); }
    @SubscribeEvent public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent e) { if (vale(e.getEntity())) cuenta((ServerPlayer) e.getEntity()); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { Suyo.de(p).guarda(p); Suyo.olvida(p.getUUID()); Reversos.olvida(p.getUUID()); } }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { Suyo.olvida(); Reversos.olvida(); }
}
