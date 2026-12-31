package com.codecinis.book;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.net.BookNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que los demás ven del libro de un jugador: si lo lleva, si lo tiene abierto, de qué clase es, qué tan grueso, cuánta
 * Brasa le queda y qué par de páginas muestra. Todo sale de lo que el servidor sabe: un jugador no puede hacer que su
 * libro se vea distinto de como es. Solo «abierto» lo dice su juego, y solo vale mientras de verdad lleva el libro.
 * No guarda nada con el mundo y solo se envía cuando cambia.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class BookLooks {
    /** La Brasa viaja en veinte pasos: basta para la veta del lomo y no manda un aviso por cada punto. */
    public static final int EMBER_STEPS = 20;

    public record Look(int entity, boolean carried, boolean active, int archetype, int pages, int ember, int left, int right, int leftUses,
            int rightUses) {
        public void write(FriendlyByteBuf out) {
            out.writeVarInt(entity);
            out.writeBoolean(carried);
            out.writeBoolean(active);
            out.writeVarInt(archetype + 1);
            out.writeVarInt(pages);
            out.writeByte(ember);
            out.writeVarInt(left);
            out.writeVarInt(right);
            out.writeByte(leftUses);
            out.writeByte(rightUses);
        }

        public static Look read(FriendlyByteBuf in) {
            return new Look(in.readVarInt(), in.readBoolean(), in.readBoolean(), in.readVarInt() - 1, in.readVarInt(), in.readUnsignedByte(),
                    in.readVarInt(), in.readVarInt(), in.readUnsignedByte(), in.readUnsignedByte());
        }
    }

    /**
     * Quién tiene el libro abierto. Va por jugador y no por objeto: al volver del End el juego crea al jugador de nuevo, y
     * así los demás no lo ven guardado hasta que lo cierre y lo abra. Se olvida al salir del mundo.
     */
    private static final Map<UUID, Boolean> ACTIVE = new HashMap<>();
    private static final Map<ServerPlayer, Look> TOLD = new WeakHashMap<>();

    private BookLooks() {
    }

    /** El jugador abrió o guardó su libro. Solo cambia cómo lo ven los demás. */
    public static void setActive(ServerPlayer player, boolean active) {
        ACTIVE.put(player.getUUID(), active);
        refresh(player);
    }

    /** Tiene el libro afuera. */
    public static boolean abierto(ServerPlayer player) {
        return ACTIVE.getOrDefault(player.getUUID(), false);
    }

    /** Lo que se ve ahora del libro de ese jugador, según el servidor. */
    public static Look of(ServerPlayer player) {
        CodeCinisPlayerData data = player.getCapability(PlayerDataEvents.DATA).orElse(null);
        boolean carried = data != null && player.isAlive() && !player.isSpectator() && CodeCinisItem.isCarriedBy(player);
        if (!carried) {
            return new Look(player.getId(), false, false, -1, 0, 0, CodeCinisPlayerData.NO_PAGE, CodeCinisPlayerData.NO_PAGE, 0, 0);
        }
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(player.server).of(player.getUUID());
        int left = data.bookmark(data.openPair(), false);
        int right = data.bookmark(data.openPair(), true);
        int ember = Math.round(data.emberAt(player.level().getGameTime()) * EMBER_STEPS / (float) CodeCinisPlayerData.MAX_EMBER);
        return new Look(player.getId(), true, ACTIVE.getOrDefault(player.getUUID(), false), data.archetype(), book.pageCount(), ember, left, right,
                left == CodeCinisPlayerData.NO_PAGE ? 0 : book.uses(left), right == CodeCinisPlayerData.NO_PAGE ? 0 : book.uses(right));
    }

    /** Avisa a quienes lo tienen a la vista, solo si algo cambió. */
    public static void refresh(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        Look now = of(player);
        if (!now.equals(TOLD.get(player))) {
            TOLD.put(player, now);
            BookNetwork.look(player, now);
        }
    }

    /** Al morir, el libro se cierra con él, como antes. Al volver del End no: sigue como estaba. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            ACTIVE.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    /** Alguien empieza a ver a otro jugador: recibe cómo está su libro en ese momento. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer && viewer.connection != null) {
            BookNetwork.lookTo(viewer, of(seen));
        }
    }
}
