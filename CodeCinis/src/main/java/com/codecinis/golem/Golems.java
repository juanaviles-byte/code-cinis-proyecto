package com.codecinis.golem;

import com.codecinis.CodeCinis;
import com.codecinis.core.golem.*;
import com.codecinis.core.vestuario.Vestuario;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los gólems de hierro del juego, vestidos por la gente de su aldea. Aquí se decide quién es cada uno y se guarda en él. No
 * cambia su vida, su golpe, su reparación ni su conducta. Solo toca a los del juego, no a los de otros mods.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Golems {
    /** Apagado, todos se ven como siempre. Lo guardado queda y vuelve al encenderlo. De fábrica va apagado: lo decide {@link Interruptor}, al abrir el juego. */
    public static final boolean ENCENDIDO = Interruptor.GOLEMS.vale();
    /** Con la mano vacía, el gólem dice quién es sobre la barra. */
    public static final boolean SALUDA = false;
    private static final String GUARDA = "codecinis_golem";
    /** Cuántos se visten por ciclo, si aparecen muchos juntos. */
    private static final int POR_CICLO = 2;

    private record Espera(IronGolem golem, BlockPos donde) { }
    private static final ArrayDeque<Espera> ESPERAN = new ArrayDeque<>();
    private static Reparto reparto; private static Map<Block, List<Reparto.Bloque>> bloques;

    private Golems() { }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AlArmar { @SubscribeEvent public static void listo(FMLCommonSetupEvent e) { e.enqueueWork(RedGolems::registra); } }

    public static Reparto reparto() { if (reparto == null) reparto = Reparto.lee(); return reparto; }
    public static Traje de(Entity g) { return Traje.lee(g.getPersistentData().getByteArray(GUARDA)); }
    private static boolean esDelJuego(Entity e) { return e.getType() == EntityType.IRON_GOLEM && e.getClass() == IronGolem.class; }
    static long hoy(ServerLevel m) { return m.getGameTime() / 24000 & 0xffff; }

    private static void guarda(IronGolem g, Traje t) { byte[] b = t.bytes(); g.getPersistentData().putByteArray(GUARDA, b); RedGolems.aTodos(g, b); }

    @SubscribeEvent public static void alLlegar(EntityJoinLevelEvent e) { if (ENCENDIDO && !e.getLevel().isClientSide() && esDelJuego(e.getEntity()) && de(e.getEntity()) == null) ESPERAN.add(new Espera((IronGolem) e.getEntity(), e.getEntity().blockPosition())); }

    /** Se viste al ciclo siguiente: al llegar, su trozo de mundo puede no estar listo para preguntarle. */
    @SubscribeEvent public static void alPasar(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ESPERAN.isEmpty()) return;
        for (int i = 0, n = ESPERAN.size(); i < Math.min(POR_CICLO, n); i++) { Espera q = ESPERAN.poll(); if (q.golem.isRemoved() || !(q.golem.level() instanceof ServerLevel m)) continue;
            if (!m.hasChunkAt(q.donde)) { ESPERAN.add(q); continue; } try { nace(m, q.golem, q.donde); } catch (RuntimeException x) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo vestir a un gólem en {}", q.donde, x); } }
    }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { ESPERAN.clear(); }

    private static void nace(ServerLevel m, IronGolem g, BlockPos p) {
        if (de(g) != null) return; Reparto r = reparto(); Holder<Biome> bioma = m.getBiome(p); String id = bioma.unwrapKey().map(k -> k.location().toString()).orElse(""), oscuro = r.oscuros.get(id), quien = null; int ax = p.getX() >> 4, az = p.getZ() >> 4; long azar = 0;
        if (g.isPlayerCreated()) { quien = porBloques(m, p); azar = g.getUUID().getLeastSignificantBits(); }
        if (quien == null) {
            Reparto.Lugar l = null;
            if (!g.isPlayerCreated()) { // la aldea que ocupa este trozo de mundo, sin cargar ningún otro
                Registry<Structure> todas = m.registryAccess().registryOrThrow(Registries.STRUCTURE);
                for (var x : m.structureManager().getAllStructuresAt(p).entrySet()) { ResourceLocation n = todas.getKey(x.getKey()); if (n == null || x.getValue().isEmpty()) continue; Reparto.Lugar q = r.deEstructura(n.toString()); if (q == null && !todas.wrapAsHolder(x.getKey()).is(StructureTags.VILLAGE)) continue; ChunkPos c = new ChunkPos(x.getValue().longStream().min().getAsLong()); ax = c.x; az = c.z; l = q; if (q != null) break; }
            }
            if (l == null) l = porBioma(r, bioma, id);
            // Los del jugador se reparten por cuadros de una pieza de mundo: dos armados lado a lado no son del mismo tipo.
            quien = g.isPlayerCreated() ? r.toca(m.getSeed(), l, p.getX() >> 2, p.getZ() >> 2, oscuro) : r.toca(m.getSeed(), l, Math.floorDiv(ax, Reparto.CUADRO), Math.floorDiv(az, Reparto.CUADRO), oscuro);
        }
        Vestuario v = Vestuario.comun(); guarda(g, Traje.nace(v, v.identidad(quien), Reparto.semilla(m.getSeed() ^ azar, ax, az, p.getX(), p.getY(), p.getZ()), hoy(m)));
    }

    private static Reparto.Lugar porBioma(Reparto r, Holder<Biome> b, String id) {
        for (Reparto.Lugar l : r.lugares.values()) if (l.biomas().contains(id)) return l;
        for (Reparto.Lugar l : r.lugares.values()) for (String x : l.biomas()) if (x.startsWith("#") && b.is(TagKey.create(Registries.BIOME, new ResourceLocation(x.substring(1))))) return l;
        return r.lugares.get("llanura");
    }

    /** Lo que el jugador tiene alrededor pesa más que el bioma. Se mira una sola vez, al armarlo. */
    private static String porBloques(ServerLevel m, BlockPos p) {
        if (bloques == null) { Map<Block, List<Reparto.Bloque>> t = new HashMap<>(); for (Reparto.Bloque b : reparto().bloques) if (!b.id().startsWith("#")) { Block q = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(b.id())); if (q != null && q != net.minecraft.world.level.block.Blocks.AIR) t.computeIfAbsent(q, k -> new ArrayList<>()).add(b); } bloques = t; }
        List<Reparto.Bloque> marcas = reparto().bloques.stream().filter(b -> b.id().startsWith("#")).toList(); List<TagKey<Block>> llaves = marcas.stream().map(b -> BlockTags.create(new ResourceLocation(b.id().substring(1)))).toList(); Map<String, Integer> suma = new LinkedHashMap<>();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-5, -1, -5), p.offset(5, 4, 5))) { BlockState s = m.getBlockState(q); if (s.isAir()) continue; for (Reparto.Bloque b : bloques.getOrDefault(s.getBlock(), List.of())) suma.merge(b.golem(), b.peso(), Integer::sum); for (int i = 0; i < llaves.size(); i++) if (s.is(llaves.get(i))) suma.merge(marcas.get(i).golem(), marcas.get(i).peso(), Integer::sum); }
        return suma.entrySet().stream().filter(x -> x.getValue() >= 3).max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse(null);
    }

    @SubscribeEvent public static void alVerlo(PlayerEvent.StartTracking e) { if (ENCENDIDO && e.getEntity() instanceof ServerPlayer p && esDelJuego(e.getTarget())) { Traje t = de(e.getTarget()); if (t != null) RedGolems.a(p, e.getTarget(), t.bytes()); } }

    /** Los golpes gastan lo que lleva puesto. El hierro es el de siempre. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRecibir(LivingDamageEvent e) { if (!ENCENDIDO || e.getEntity().level().isClientSide() || !esDelJuego(e.getEntity())) return; Traje t = de(e.getEntity()); if (t == null) return; float d = Math.min(e.getAmount(), e.getEntity().getHealth()); boolean ve = t.recibe(d); e.getEntity().getPersistentData().putByteArray(GUARDA, t.bytes()); if (ve) RedGolems.aTodos(e.getEntity(), t.bytes()); }

    /** Repararlo es lo de siempre; aquí solo se nota. Con la mano vacía dice quién es. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alUsar(PlayerInteractEvent.EntityInteract e) {
        if (!ENCENDIDO || !(e.getEntity() instanceof ServerPlayer p) || p.isSpectator() || !esDelJuego(e.getTarget())) return; IronGolem g = (IronGolem) e.getTarget(); Traje t = de(g); if (t == null || !g.isAlive()) return;
        if (e.getItemStack().is(Items.IRON_INGOT)) { if (g.getHealth() < g.getMaxHealth()) { t.repara(); guarda(g, t); } return; }
        if (SALUDA && e.getHand() == InteractionHand.MAIN_HAND && e.getItemStack().isEmpty()) { Vestuario.Identidad i = Vestuario.comun().identidad("golem", t.quien()); if (i != null) p.displayClientMessage(Component.literal(i.visible() + " · «" + i.frase() + "»"), true); }
    }
}
