package com.codecinis.senales;

import com.codecinis.core.Pillar;
import com.codecinis.viva.Lista;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.*;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.event.level.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Lo que el mundo dice solo, sin que nadie lo programe en cada lugar: un arbol que cae, mucha roca sacada, algo plantado, un yunque, una
 * campana, un rayo, un estallido, un conjuro con su pilar. Con mesura: cada cosa habla de vez en cuando, no en cada golpe.
 */
public final class Emisores {
    /** Cuantos bloques seguidos, y en cuantos ticks, son «mucho». */ private static final int MUCHO = 14, PRONTO = 240;
    private static final class Saca { int n; long desde; } private static final Map<UUID, Saca> SACAN = new HashMap<>(); private static final Map<String, Long> CALLA = new HashMap<>();
    private Emisores() { }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(Emisores.class); }
    /** Lo mismo, cerca de ahi, no se repite hasta que pase ese rato. */
    private static boolean calla(ServerLevel l, String que, BlockPos b, int ticks) { long t = l.getGameTime(); String k = que + (b.getX() >> 3) + "," + (b.getY() >> 3) + "," + (b.getZ() >> 3); Long a = CALLA.get(k); if (a != null && t >= a && t - a < ticks) return true; if (CALLA.size() > 256) CALLA.values().removeIf(x -> t - x > 1200 || t < x); CALLA.put(k, t); return false; }
    private static boolean persona(@Nullable Entity e) { return e instanceof ServerPlayer p && !(p instanceof net.minecraftforge.common.util.FakePlayer) && !p.isSpectator(); }

    /** Lo llama el libro cuando un conjuro salio de verdad. Sin pilar escrito en la pagina, vale el de su clase. */
    public static void conjuro(ServerPlayer p, Optional<Pillar> pagina, int clase, float fuerza) { Lista c = Lista.de(clase); Pillar q = pagina.orElse(c == null ? Pillar.OFICIO : c.primero); com.codecinis.mundo.Mundo.conjuro(p, q); ServerLevel l = p.serverLevel(); Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5)); Senales.emite(l, Senal.Que.CONJURO, null, BlockPos.containing(v.x, p.getY() - .2, v.z), fuerza, q.getSerializedName(), p); }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPicar(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !persona(e.getPlayer()) || !(e.getLevel() instanceof ServerLevel l)) return; BlockState s = e.getState(); BlockPos b = e.getPos(); ServerPlayer p = (ServerPlayer) e.getPlayer();
        if (s.is(BlockTags.LOGS)) { if (!calla(l, "tala", b, 60)) Senales.emite(l, Senal.Que.CAIDA, Senal.Medio.RAIZ, b, .42F, id(s), p); return; } if (s.is(Tags.Blocks.ORES)) { if (!calla(l, "mena", b, 30)) Senales.emite(l, Senal.Que.GOLPE, Senal.Medio.PIEDRA, b, .3F, id(s), p); }
        Saca q = SACAN.computeIfAbsent(p.getUUID(), u -> new Saca()); long t = l.getGameTime(); if (t - q.desde > PRONTO || t < q.desde) { q.desde = t; q.n = 0; } if (s.getDestroySpeed(l, b) < .3F || ++q.n < MUCHO) return; q.n = 0; q.desde = t; Senales.emite(l, Senal.Que.HERIDA, null, b, .5F, id(s), p);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) { if (e.isCanceled() || !persona(e.getEntity()) || !(e.getLevel() instanceof ServerLevel l)) return; BlockState s = e.getPlacedBlock(); if ((s.is(BlockTags.SAPLINGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS) || s.getBlock() instanceof BushBlock) && !calla(l, "planta", e.getPos(), 50)) Senales.emite(l, Senal.Que.CUIDADO, Senal.Medio.RAIZ, e.getPos(), s.is(BlockTags.SAPLINGS) ? .4F : .28F, id(s), e.getEntity()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alAbonar(BonemealEvent e) { if (!e.isCanceled() && persona(e.getEntity()) && e.getLevel() instanceof ServerLevel l && !calla(l, "abona", e.getPos(), 40)) Senales.emite(l, Senal.Que.CUIDADO, Senal.Medio.RAIZ, e.getPos(), .35F, id(e.getBlock()), e.getEntity()); }
    @SubscribeEvent public static void alEstallar(ExplosionEvent.Detonate e) { if (!(e.getLevel() instanceof ServerLevel l)) return; Vec3 v = e.getExplosion().getPosition(); BlockPos b = BlockPos.containing(v); if (!calla(l, "estalla", b, 20)) Senales.emite(l, Senal.Que.TEMBLOR, Senal.Medio.PIEDRA, b, .9F, "estallido", e.getExplosion().getDirectSourceEntity()); }
    @SubscribeEvent public static void alCaer(EntityJoinLevelEvent e) { if (e.getEntity() instanceof LightningBolt r && e.getLevel() instanceof ServerLevel l) { BlockPos b = r.blockPosition(); if (calla(l, "rayo", b, 40)) return; Senales.emite(l, Senal.Que.GOLPE, Senal.Medio.AIRE, b, 1, "rayo", r); Senales.emite(l, Senal.Que.FUEGO, Senal.Medio.RAIZ, b, .6F, "rayo", r); } }

    /** Lo que suena, lo haga quien lo haga: el martillo de una aldea tambien viaja por la piedra. */
    private static void suena(Level m, SoundEvent s, Vec3 v, float volumen) {
        if (!(m instanceof ServerLevel l) || s == null) return; String n = s.getLocation().getPath(); BlockPos b = BlockPos.containing(v);
        if (n.equals("block.anvil.use") || n.equals("block.anvil.land") || n.equals("block.smithing_table.use")) { if (!calla(l, "yunque", b, 50)) Senales.emite(l, Senal.Que.FORJA, Senal.Medio.PIEDRA, b, volumen < .5F ? .3F : .45F, "yunque", null); }
        else if (n.startsWith("block.bell.use")) { if (!calla(l, "campana", b, 60)) Senales.emite(l, Senal.Que.LLAMADO, Senal.Medio.AIRE, b, .9F, "campana", null); } else if (n.startsWith("block.note_block.")) { if (!calla(l, "nota", b, 50)) Senales.emite(l, Senal.Que.MUSICA, Senal.Medio.AIRE, b, .45F, "nota", null); }
    }
    @SubscribeEvent public static void alSonar(PlayLevelSoundEvent.AtPosition e) { if (e.getSound() != null) suena(e.getLevel(), e.getSound().value(), e.getPosition(), e.getNewVolume()); }
    @SubscribeEvent public static void alSonar(PlayLevelSoundEvent.AtEntity e) { if (e.getSound() != null) suena(e.getLevel(), e.getSound().value(), e.getEntity().position(), e.getNewVolume()); }
    private static String id(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { SACAN.clear(); CALLA.clear(); }
}
