package com.codecinis.maestro;

import com.codecinis.CodeCinis;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Tres mensajes en un canal propio: lo que el jugador pide, las esporas sobre un enemigo y cómo va su colonia. */
public final class RedMaestro {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "vivero"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Pedido(Maestro.Accion accion) { }
    /** Cuántas esporas tiene encima ese ser. {@code color}: 0 el de la clase; si no, el hongo más uno. */
    public record Esporas(int ser, int cuantas, int color) { }
    /** Renglones «clave=valor», solo para su dueño. */
    public record Colonia(String renglones) { }

    private RedMaestro() { }

    static void registra() {
        CANAL.registerMessage(0, Pedido.class, (m, b) -> b.writeEnum(m.accion), b -> new Pedido(b.readEnum(Maestro.Accion.class)), RedMaestro::pedido, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Esporas.class, (m, b) -> { b.writeVarInt(m.ser); b.writeByte(m.cuantas); b.writeByte(m.color); }, b -> new Esporas(b.readVarInt(), b.readByte(), b.readByte()), RedMaestro::esporas, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(2, Colonia.class, (m, b) -> b.writeUtf(m.renglones, 512), b -> new Colonia(b.readUtf(512)), RedMaestro::colonia, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void pide(Maestro.Accion a) { CANAL.sendToServer(new Pedido(a)); }

    static void esporas(LivingEntity q, int cuantas, int color) { CANAL.send(PacketDistributor.TRACKING_ENTITY.with(() -> q), new Esporas(q.getId(), cuantas, color)); }

    static void colonia(ServerPlayer p, String renglones) { if (p.connection != null) CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Colonia(renglones)); }

    private static void pedido(Pedido m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> { if (p != null) Maestro.pide(p, m.accion); });
        c.get().setPacketHandled(true);
    }

    private static void esporas(Esporas m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.maestro.VistaMaestro.esporas(m.ser, m.cuantas, m.color)));
        c.get().setPacketHandled(true);
    }

    private static void colonia(Colonia m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.maestro.VistaMaestro.colonia(m.renglones)));
        c.get().setPacketHandled(true);
    }
}
