package com.codecinis.mas;

import com.codecinis.core.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.soberano.ClaseDePrueba;
import com.codecinis.viva.Vivas;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Un mundo que parte de cero con todo a mano. Lo decide un dato del mundo, {@code data/codecinis_desde_cero.dat}: sin el, nada de
 * esto existe. Con el, la primera vez que alguien entra se levanta la sala de llegada, y el atril deja elegir cualquier clase sin
 * requisitos. Eso ultimo se apaga y se prende en el mismo atril.
 */
public final class DesdeCero extends SavedData {
    private static final String ARCHIVO = "codecinis_desde_cero";
    private boolean armada, libre = true;
    private long sala;
    /** La unica clase por numero que se nombra en este mundo. Cero: se nombran todas. */ private int solo;
    private int solo() { return Comienza.delAutor() ? 0 : solo; }

    private DesdeCero() { }
    @Nullable static DesdeCero en(MinecraftServer s) { return s.overworld().getDataStorage().get(DesdeCero::lee, ARCHIVO); }
    /** En estos mundos, mientras se pueda elegir clase, construir no gasta. */ public static boolean regala(MinecraftServer m) { DesdeCero x = en(m); return x != null && x.libre; }
    private static DesdeCero lee(CompoundTag t) { DesdeCero x = new DesdeCero(); x.armada = t.getBoolean("armada"); x.libre = !t.contains("libre") || t.getBoolean("libre"); x.sala = t.getLong("sala"); x.solo = t.getInt("solo"); return x; }
    @Override public CompoundTag save(CompoundTag t) { t.putBoolean("armada", armada); t.putBoolean("libre", libre); t.putLong("sala", sala); t.putInt("solo", solo); return t; }

    static void conecta() {
        Hilo.atiende("clases", (p, t) -> {
            DesdeCero x = en(p.server); if (x == null) { cuenta(p); return; }
            if (t.contains("libre")) { x.libre = t.getBoolean("libre"); x.setDirty(); p.displayClientMessage(Component.translatable(x.libre ? "codecinis.clases.libre" : "codecinis.clases.cerrada"), true); }
            else if (t.contains("rango") && x.libre) rango(p, t.getInt("rango"));
            else if (t.contains("cartas") && x.libre) { com.codecinis.metal.cartas.Mazo.todas(p); p.displayClientMessage(Component.translatable("codecinis.clases.cartas.listo"), true); }
            else if (t.contains("n") && x.libre && x.son().contains(t.getInt("n"))) elige(p, t.getInt("n"));
            cuenta(p);
        });
    }

    /** Que clases hay para elegir y si se puede. */
    static void cuenta(ServerPlayer p) {
        DesdeCero x = en(p.server); CompoundTag t = new CompoundTag(); t.putBoolean("hay", x != null); t.putBoolean("libre", x != null && x.libre);
        t.putIntArray("son", x == null ? List.of() : x.son()); t.putInt("solo", x == null ? 0 : x.solo()); CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); t.putInt("mia", d == null ? -1 : d.archetype()); t.putInt("rango", d == null ? 0 : d.tier()); Hilo.a(p, "clases", t);
    }
    private static List<Integer> todas() { List<Integer> l = new ArrayList<>(); List<Integer> cerradas = new ArrayList<>(); Vivas.elegibles().forEach(c -> (com.codecinis.viva.Lista.cerrada(c.numero) ? cerradas : l).add(c.numero)); l.add(ClaseDePrueba.INGENIERO); if (com.codecinis.maestro.Maestro.encendida()) l.add(com.codecinis.maestro.Maestro.NUMERO); l.add(ClaseDePrueba.NUMERO); l.add(ClaseDePrueba.METAL); l.addAll(cerradas); return l; }

    /** Las de este mundo: con una sola nombrada, esa primero y despues las que ve todo el mundo. Sin ninguna nombrada, solo es cero, que tambien es el numero de una clase: esa no se salva por eso. */
    private List<Integer> son() { int solo = solo(); List<Integer> l = new ArrayList<>(todas()); l.removeIf(n -> !com.codecinis.core.Edicion.ofrece(n) || (solo == 0 || n != solo) && !com.codecinis.core.Activas.es(n)); if (solo == 0) return l; l.removeIf(n -> n == solo || n == ClaseDePrueba.NUMERO || n == ClaseDePrueba.METAL || n == com.codecinis.maestro.Maestro.NUMERO || com.codecinis.viva.Lista.cerrada(n)); l.add(0, solo); return l; }

    private static void elige(ServerPlayer p, int n) {
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null || d.archetype() == n || !todas().contains(n)) return;
        // Un cuerpo ajeno puesto se suelta antes de cambiar de clase.
        if (ClaseDePrueba.cambia(p, n)) { com.codecinis.manos.Manos.da(p); com.codecinis.camino.Caminos.cuenta(p); p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 1, .7F); p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.1F); p.setHealth(p.getMaxHealth()); }
    }
    private static void rango(ServerPlayer p, int r) {
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null); if (d == null || d.archetype() < 0) return;
        r = Math.max(0, Math.min(4, r)); d.setTier(r); CodeCinisColecciones c = CodeCinisColecciones.get(p.server); c.of(p.getUUID()).reachRank(d.archetype(), r); c.setDirty();
        com.codecinis.story.StoryNetwork.sendClass(p); com.codecinis.book.BookSync.send(p);
    }

    // ------------------------------------------------------------------ al entrar

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DesdeCero x = en(p.server); cuenta(p); if (x == null) return;
        if (!x.armada) { x.sala = Sala.levanta(p.server.overworld(), x.solo() != 0).asLong(); x.armada = true; x.setDirty(); } else Sala.alDia(p.server.overworld(), BlockPos.of(x.sala), x.solo() != 0);
        CompoundTag suyo = Hilo.lee(p, "llegada");
        if (!suyo.getBoolean("ya")) {
            suyo.putBoolean("ya", true); Hilo.guarda(p, "llegada", suyo); BlockPos b = BlockPos.of(x.sala);
            p.teleportTo(p.server.overworld(), b.getX() + .5, b.getY() + .1, b.getZ() + 5.5, 180, 0); p.setRespawnPosition(p.level().dimension(), b.offset(0, 0, 5), 180, true, false);
            ItemStack libro = objeto("code_cinis"); if (p.getInventory().countItem(libro.getItem()) == 0) p.getInventory().placeItemBackInInventory(libro);
            CompoundTag t = new CompoundTag(); t.putString("cual", "novedades"); Hilo.a(p, "abre", t);
        }
    }

    @SubscribeEvent
    public static void ordenes(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("codecinis").requires(s -> s.hasPermission(2)).then(Commands.literal("desde_cero").executes(c -> { marca(c.getSource().getServer(), c.getSource().getPlayer()); return 1; })));
    }
    /** Convierte este mundo en uno de estos. Solo a pedido. */
    static void marca(MinecraftServer s, @Nullable ServerPlayer p) {
        DesdeCero x = en(s); if (x == null) { x = new DesdeCero(); s.overworld().getDataStorage().set(ARCHIVO, x); } x.setDirty();
        if (p != null) { x.sala = Sala.levanta(s.overworld(), false).asLong(); x.armada = true; BlockPos b = BlockPos.of(x.sala); p.teleportTo(s.overworld(), b.getX() + .5, b.getY() + .1, b.getZ() + 5.5, 180, 0); cuenta(p); }
    }
    static ItemStack objeto(String n) { ResourceLocation r = n.contains(":") ? new ResourceLocation(n) : ResourceLocation.fromNamespaceAndPath("codecinis", n); return new ItemStack(BuiltInRegistries.ITEM.get(r)); }
    static BlockState bloque(String n) { return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("codecinis", n)).defaultBlockState(); }
}
