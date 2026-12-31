package com.codecinis.hilo;

import com.codecinis.CodeCinis;
import java.util.*;
import java.util.function.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Un solo hilo para lo que cambia poco: marcas, cartas, partes, rostro. Cada sistema se anota con su nombre y recibe un paquete de
 * datos. El juego del jugador solo pide; el servidor decide. Aqui tambien se guarda lo de cada jugador, que no se pierde al morir.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Hilo {
    private static final String VERSION = "1", GUARDA = "codecinis_hilo";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "hilo"), () -> VERSION, VERSION::equals, VERSION::equals);
    private record Dice(String que, CompoundTag t) { }

    private static final Map<String, BiConsumer<ServerPlayer, CompoundTag>> SERVIDOR = new HashMap<>();
    private static final Map<String, Consumer<CompoundTag>> CLIENTE = new HashMap<>();
    private static final Map<UUID, int[]> CUENTA = new HashMap<>();

    private Hilo() { }

    /** Lo que un jugador puede pedir. Pasa del limite de treinta por segundo y se ignora. */
    public static void atiende(String que, BiConsumer<ServerPlayer, CompoundTag> f) { SERVIDOR.put(que, f); }
    /** Lo que el servidor le cuenta a cada juego. */
    public static void escucha(String que, Consumer<CompoundTag> f) { CLIENTE.put(que, f); }

    @SubscribeEvent
    public static void registra(FMLCommonSetupEvent e) {
        CANAL.registerMessage(0, Dice.class, (m, b) -> { b.writeUtf(m.que, 32); b.writeNbt(m.t); }, b -> new Dice(b.readUtf(32), b.readNbt()), (m, c) -> {
            ServerPlayer p = c.get().getSender();
            c.get().enqueueWork(() -> {
                if (p != null) {
                    int[] n = CUENTA.computeIfAbsent(p.getUUID(), u -> new int[2]);
                    int s = (int) (net.minecraft.Util.getMillis() / 1000 & 0x3FFFFFFF); /* reloj de verdad: con el libro abierto el juego esta en pausa y sus ticks no avanzan */ if (n[0] != s) { n[0] = s; n[1] = 0; }
                    BiConsumer<ServerPlayer, CompoundTag> f = SERVIDOR.get(m.que);
                    if (f != null && ++n[1] <= 30 && p.isAlive()) { f.accept(p, m.t == null ? new CompoundTag() : m.t); /* con el libro abierto el juego esta en pausa: lo que cambio en el inventario se cuenta ahora */ p.containerMenu.broadcastChanges(); }
                } else {
                    Consumer<CompoundTag> f = CLIENTE.get(m.que);
                    if (f != null) f.accept(m.t == null ? new CompoundTag() : m.t);
                }
            });
            c.get().setPacketHandled(true);
        });
    }

    public static void pide(String que, CompoundTag t) { CANAL.sendToServer(new Dice(que, t)); }
    public static void pide(String que) { pide(que, new CompoundTag()); }
    public static void pide(String que, String clave, int n) { CompoundTag t = new CompoundTag(); t.putInt(clave, n); pide(que, t); }
    public static void a(ServerPlayer p, String que, CompoundTag t) { if (p.connection != null) CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Dice(que, t)); }
    /** A quien lo ve y a el mismo. */
    public static void aTodos(Entity x, String que, CompoundTag t) { CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> x), new Dice(que, t)); }

    // ------------------------------------------------------------------ guardar

    /** Lo guardado de ese sistema. Para cambiarlo hay que devolverlo con {@link #guarda}. */
    public static CompoundTag lee(Player p, String que) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(GUARDA).getCompound(que).copy(); }

    public static void guarda(Player p, String que, CompoundTag t) {
        CompoundTag r = p.getPersistentData(), todo = r.getCompound(Player.PERSISTED_NBT_TAG), n = todo.getCompound(GUARDA);
        CompoundTag antes = p instanceof ServerPlayer ? n.getCompound(que).copy() : null;
        n.put(que, t);
        todo.put(GUARDA, n);
        r.put(Player.PERSISTED_NBT_TAG, todo);
        // Primero queda guardado; recien entonces la memoria del mundo mira que cambio.
        if (p instanceof ServerPlayer s) com.codecinis.memoria.Memoria.guardo(s, que, antes, t);
    }
}
