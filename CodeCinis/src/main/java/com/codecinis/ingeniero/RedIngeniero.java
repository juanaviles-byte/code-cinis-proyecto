package com.codecinis.ingeniero;

import com.codecinis.CodeCinis;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Tres mensajes en un canal propio: lo que el jugador pide, un byte; cómo se ve su piel, dos números; y qué hace su arma. */
public final class RedIngeniero {
    private static final String VERSION = "3";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "ingeniero"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Pedido(Ingeniero.Accion accion) { }
    public record Ve(int jugador, int vista) { }
    /** Un gesto del arma, en un lugar y hacia un lado. {@code dato}: pasos del suelo, virotes, o si tocó a alguien. */
    public record Hace(int jugador, Ingeniero.Gesto gesto, float x, float y, float z, float lado, int dato) { }

    private RedIngeniero() { }

    public static void registra() {
        CANAL.registerMessage(0, Pedido.class, (m, b) -> b.writeEnum(m.accion), b -> new Pedido(b.readEnum(Ingeniero.Accion.class)), RedIngeniero::pedido, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Ve.class, (m, b) -> { b.writeVarInt(m.jugador); b.writeVarInt(m.vista); }, b -> new Ve(b.readVarInt(), b.readVarInt()), RedIngeniero::ve, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(2, Hace.class, (m, b) -> { b.writeVarInt(m.jugador); b.writeEnum(m.gesto); b.writeFloat(m.x); b.writeFloat(m.y); b.writeFloat(m.z); b.writeFloat(m.lado); b.writeByte(m.dato); },
                b -> new Hace(b.readVarInt(), b.readEnum(Ingeniero.Gesto.class), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte()), RedIngeniero::hace, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(3, Traje.Accion.class, (m, b) -> b.writeEnum(m), b -> b.readEnum(Traje.Accion.class), (m, c) -> {
            ServerPlayer p = c.get().getSender();
            c.get().enqueueWork(() -> {
                if (p == null) return;
                Traje.Respuesta r = Traje.pide(p, m);
                if (r == Traje.Respuesta.SIN_BRASA || r == Traje.Respuesta.SIN_FRAGUA || r == Traje.Respuesta.SIN_PIEL) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.traje.no." + r.name().toLowerCase(java.util.Locale.ROOT)), true);
            });
            c.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(4, TrajeHace.class, (m, b) -> { b.writeVarInt(m.jugador); b.writeByte(m.que); b.writeInt(m.a); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); }, b -> new TrajeHace(b.readVarInt(), b.readByte(), b.readInt(), b.readDouble(), b.readDouble(), b.readDouble()), RedIngeniero::traje, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(5, Cupula.class, (m, b) -> { b.writeVarInt(m.id); b.writeVarInt(m.t); b.writeDouble(m.cx); b.writeDouble(m.cy); b.writeDouble(m.cz); b.writeBoolean(m.toca); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); }, b -> new Cupula(b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean(), b.readDouble(), b.readDouble(), b.readDouble()), RedIngeniero::cupula, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** Algo que hace el traje, para que todos lo vean. */
    public record TrajeHace(int jugador, int que, int a, double x, double y, double z) { }
    /** t = 0: se apaga. toca: algo pego en x, y, z. */
    public record Cupula(int id, int t, double cx, double cy, double cz, boolean toca, double x, double y, double z) { }

    public static void pideTraje(Traje.Accion a) { CANAL.sendToServer(a); }
    static void trajeHace(ServerPlayer p, Traje.Accion q, int a, net.minecraft.world.phys.Vec3 v) { if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new TrajeHace(p.getId(), q.ordinal(), a, v.x, v.y, v.z)); }
    static void domo(Traje.Domo d, net.minecraft.world.phys.Vec3 v) {
        CANAL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(d.c.x, d.c.y, d.c.z, 64, d.l.dimension())), new Cupula(d.id, Math.max(0, d.t), d.c.x, d.c.y, d.c.z, v != null, v == null ? 0 : v.x, v == null ? 0 : v.y, v == null ? 0 : v.z));
    }
    private static void traje(TrajeHace m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.ingeniero.VistaTraje.recibe(m)));
        c.get().setPacketHandled(true);
    }
    private static void cupula(Cupula m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.ingeniero.VistaTraje.recibe(m)));
        c.get().setPacketHandled(true);
    }

    public static void pide(Ingeniero.Accion a) { CANAL.sendToServer(new Pedido(a)); }

    static void vista(ServerPlayer p, int n) { if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Ve(p.getId(), n)); }
    static void vistaA(ServerPlayer ve, ServerPlayer p, int n) { CANAL.send(PacketDistributor.PLAYER.with(() -> ve), new Ve(p.getId(), n)); }

    static void hace(ServerPlayer p, Ingeniero.Gesto g, net.minecraft.world.phys.Vec3 c, float lado, int dato) {
        if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Hace(p.getId(), g, (float) c.x, (float) c.y, (float) c.z, lado, dato));
    }

    private static void pedido(Pedido m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> { if (p != null) Ingeniero.pide(p, m.accion); });
        c.get().setPacketHandled(true);
    }

    private static void hace(Hace m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.ingeniero.GestosIngeniero.recibe(m)));
        c.get().setPacketHandled(true);
    }

    private static void ve(Ve m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.ingeniero.VistaIngeniero.recibe(m.jugador, m.vista)));
        c.get().setPacketHandled(true);
    }
}
