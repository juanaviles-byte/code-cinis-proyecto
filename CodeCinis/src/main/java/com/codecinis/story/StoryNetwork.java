package com.codecinis.story;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Los mensajes de la historia, en un canal aparte del libro para no tocar el suyo: la clase del jugador hacia su juego, y
 * el pedido de un gesto al animal que mira hacia el servidor.
 */
public final class StoryNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "historia"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** La clase de quien juega, por su número fijo, o −1. Su juego elige con ella el libro y la barra. */
    public record ClassState(int archetype) {
        void write(FriendlyByteBuf out) {
            out.writeVarInt(archetype + 1);
        }

        static ClassState read(FriendlyByteBuf in) {
            return new ClassState(in.readVarInt() - 1);
        }
    }

    /** El jugador pide un gesto al animal que mira (cruceta derecha). */
    public record AskGesture(int entity) {
        void write(FriendlyByteBuf out) {
            out.writeVarInt(entity);
        }

        static AskGesture read(FriendlyByteBuf in) {
            return new AskGesture(in.readVarInt());
        }
    }

    private StoryNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, ClassState.class, ClassState::write, ClassState::read, StoryNetwork::onClass,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, AskGesture.class, AskGesture::write, AskGesture::read, StoryNetwork::onAskGesture,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendClass(ServerPlayer player) {
        com.codecinis.viva.Vivas.revisa(player);
        if (player.connection != null) {
            int archetype = player.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype)
                    .orElse(CodeCinisPlayerData.NO_ARCHETYPE);
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClassState(archetype));
        }
    }

    public static void askGesture(int entity) {
        CHANNEL.sendToServer(new AskGesture(entity));
    }

    private static void onClass(ClassState state, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.codecinis.client.story.ClientStory.acceptClass(state.archetype())));
        context.get().setPacketHandled(true);
    }

    private static void onAskGesture(AskGesture ask, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        context.get().enqueueWork(() -> {
            if (player != null) {
                StoryEvents.gesture(player, ask.entity());
            }
        });
        context.get().setPacketHandled(true);
    }
}
