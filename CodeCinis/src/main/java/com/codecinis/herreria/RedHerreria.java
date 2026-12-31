package com.codecinis.herreria;

import com.codecinis.CodeCinis;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** La herrería por la red: abrir el Fogón, pedir el temple y su respuesta. Una pieza viaja en 34 bytes como mucho. */
public final class RedHerreria {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "herreria"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static final int TOPE = 34;

    /** Lo que hay cerca del Pedestal y cuántos lingotes de hierro, cobre y oro lleva el jugador. */
    public record Abre(BlockPos pedestal, int hay, int hierro, int cobre, int oro) { }
    public record Templa(BlockPos pedestal, byte[] pieza) { }
    /** Con la pieza vacía: no se pudo, y no se cobró nada. */
    public record Templada(boolean primera, byte[] pieza) { }

    private RedHerreria() { }

    public static void registra() {
        CANAL.registerMessage(0, Abre.class, (m, b) -> { b.writeBlockPos(m.pedestal); b.writeByte(m.hay); b.writeByte(m.hierro); b.writeByte(m.cobre); b.writeByte(m.oro); },
                b -> new Abre(b.readBlockPos(), b.readByte(), b.readByte(), b.readByte(), b.readByte()), RedHerreria::abre, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(1, Templa.class, (m, b) -> { b.writeBlockPos(m.pedestal); b.writeByteArray(m.pieza); },
                b -> new Templa(b.readBlockPos(), b.readByteArray(TOPE)), RedHerreria::templa, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(2, Templada.class, (m, b) -> { b.writeBoolean(m.primera); b.writeByteArray(m.pieza); },
                b -> new Templada(b.readBoolean(), b.readByteArray(TOPE)), RedHerreria::templada, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void abre(ServerPlayer p, BlockPos pedestal, int hay, int hierro, int cobre, int oro) {
        CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Abre(pedestal, hay, hierro, cobre, oro));
    }

    static void templada(ServerPlayer p, boolean primera, byte[] pieza) { CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Templada(primera, pieza)); }

    public static void pideTemple(BlockPos pedestal, byte[] pieza) { CANAL.sendToServer(new Templa(pedestal, pieza)); }

    private static void abre(Abre m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.FogonScreen.abre(m.pedestal, m.hay, m.hierro, m.cobre, m.oro)));
        c.get().setPacketHandled(true);
    }

    private static void templa(Templa m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> { if (p != null) Fogon.templa(p, m.pedestal, m.pieza); });
        c.get().setPacketHandled(true);
    }

    private static void templada(Templada m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.FogonScreen.templada(m.primera, m.pieza)));
        c.get().setPacketHandled(true);
    }
}
