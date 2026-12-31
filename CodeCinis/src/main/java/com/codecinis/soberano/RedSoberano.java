package com.codecinis.soberano;

import com.codecinis.CodeCinis;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** La red de la clase, en un canal propio: lo que el jugador pide, cómo se ve, lo que hace su materia y lo que tiene hundido. */
public final class RedSoberano {
    private static final String VERSION = "3";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "soberano"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Pedido(Soberano.Accion accion) { }
    public record Ve(int jugador, int vista) { }
    /** La materia de ese jugador sale por su mano hacia un punto. */
    public record Sale(int jugador, int forma, int brillo, float x, float y, float z, int extra) { }
    /** La materia brota lejos del brazo: del suelo o sobre alguien. */
    public record Brota(int tipo, int ser, float x, float y, float z, int dato) { }

    /** Lo hundido que la materia puede tomar ahora. Solo le llega a su dueño. {@code es}: si lleva la clase. */
    public record Tiene(boolean es, java.util.List<net.minecraft.world.item.ItemStack> piezas) { }

    private RedSoberano() { }

    public static void registra() {
        CANAL.registerMessage(0, Pedido.class, (m, b) -> b.writeEnum(m.accion), b -> new Pedido(b.readEnum(Soberano.Accion.class)), RedSoberano::pedido, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Ve.class, (m, b) -> { b.writeVarInt(m.jugador); b.writeInt(m.vista); }, b -> new Ve(b.readVarInt(), b.readInt()), RedSoberano::ve, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(2, Sale.class, (m, b) -> { b.writeVarInt(m.jugador); b.writeByte(m.forma); b.writeByte(m.brillo); b.writeFloat(m.x); b.writeFloat(m.y); b.writeFloat(m.z); b.writeInt(m.extra); },
                b -> new Sale(b.readVarInt(), b.readByte(), b.readByte(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt()), RedSoberano::sale, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(3, Brota.class, (m, b) -> { b.writeByte(m.tipo); b.writeVarInt(m.ser + 1); b.writeFloat(m.x); b.writeFloat(m.y); b.writeFloat(m.z); b.writeVarInt(m.dato); },
                b -> new Brota(b.readByte(), b.readVarInt() - 1, b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt()), RedSoberano::brota, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(4, Tiene.class, (m, b) -> { b.writeBoolean(m.es); b.writeCollection(m.piezas, FriendlyByteBuf::writeItem); },
                b -> new Tiene(b.readBoolean(), b.readList(FriendlyByteBuf::readItem)), RedSoberano::tiene, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void sale(ServerPlayer p, com.codecinis.core.soberano.Forma f, com.codecinis.core.soberano.Brillo brillo, net.minecraft.world.phys.Vec3 c, int extra) {
        if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Sale(p.getId(), f.ordinal(), brillo.ordinal(), (float) c.x, (float) c.y, (float) c.z, extra));
    }

    /** Lo mismo, para los que miran a ese jugador y no para él: su juego ya lo dibujó. */
    static void saleParaOtros(ServerPlayer p, com.codecinis.core.soberano.Forma f, com.codecinis.core.soberano.Brillo brillo, net.minecraft.world.phys.Vec3 c, int extra) {
        CANAL.send(PacketDistributor.TRACKING_ENTITY.with(() -> p), new Sale(p.getId(), f.ordinal(), brillo.ordinal(), (float) c.x, (float) c.y, (float) c.z, extra));
    }

    static void hundidas(ServerPlayer p, boolean es, java.util.List<net.minecraft.world.item.ItemStack> l) {
        // Se copian: en un mundo de un jugador el mensaje no pasa por la red y llevaría los mismos objetos.
        if (p.connection != null) CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Tiene(es, l.stream().map(net.minecraft.world.item.ItemStack::copy).toList()));
    }

    private static void tiene(Tiene m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> Hundidas.recibe(m.es, m.piezas));
        c.get().setPacketHandled(true);
    }

    static void brota(net.minecraft.server.level.ServerLevel l, net.minecraft.world.phys.Vec3 c, com.codecinis.core.soberano.Brote tipo, int ser, int dato) {
        CANAL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(c.x, c.y, c.z, 48, l.dimension())), new Brota(tipo.ordinal(), ser, (float) c.x, (float) c.y, (float) c.z, dato));
    }

    private static void sale(Sale m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.soberano.MateriaViva.sale(m.jugador, m.forma, m.brillo, m.x, m.y, m.z, m.extra)));
        c.get().setPacketHandled(true);
    }

    private static void brota(Brota m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.soberano.MateriaViva.brota(m.tipo, m.ser, m.x, m.y, m.z, m.dato)));
        c.get().setPacketHandled(true);
    }

    public static void pide(Soberano.Accion a) { CANAL.sendToServer(new Pedido(a)); }

    static void vista(ServerPlayer p, int n) { if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Ve(p.getId(), n)); }
    static void vistaA(ServerPlayer ve, ServerPlayer p, int n) { CANAL.send(PacketDistributor.PLAYER.with(() -> ve), new Ve(p.getId(), n)); }

    /** Dejó la clase: los demás deben dejar de dibujarlo. Lo llama quien integra. */
    public static void yaNoEs(ServerPlayer p) { vista(p, 0); }

    private static void pedido(Pedido m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> { if (p != null) Soberano.pide(p, m.accion); });
        c.get().setPacketHandled(true);
    }

    private static void ve(Ve m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.soberano.VistaSoberano.recibe(m.jugador, m.vista)));
        c.get().setPacketHandled(true);
    }
}
