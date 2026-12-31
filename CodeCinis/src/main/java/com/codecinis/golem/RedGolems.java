package com.codecinis.golem;

import com.codecinis.CodeCinis;
import com.codecinis.core.golem.Traje;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Un solo mensaje, del servidor a quien lo ve: este gólem lleva estos 16 bytes. */
final class RedGolems {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(new ResourceLocation(CodeCinis.ID, "golems"), () -> VERSION, VERSION::equals, VERSION::equals);

    private record Lleva(int golem, byte[] traje) { }

    private RedGolems() { }

    static void registra() { CANAL.registerMessage(0, Lleva.class, (m, b) -> { b.writeVarInt(m.golem); b.writeBytes(m.traje); }, b -> { int g = b.readVarInt(); byte[] t = new byte[Traje.LARGO]; b.readBytes(t); return new Lleva(g, t); }, RedGolems::llega, Optional.of(NetworkDirection.PLAY_TO_CLIENT)); }

    static void aTodos(Entity g, byte[] t) { CANAL.send(PacketDistributor.TRACKING_ENTITY.with(() -> g), new Lleva(g.getId(), t)); }
    static void a(ServerPlayer p, Entity g, byte[] t) { if (p.connection != null) CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Lleva(g.getId(), t)); }

    private static void llega(Lleva m, Supplier<NetworkEvent.Context> c) { c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.golem.VistaGolems.llega(m.golem, m.traje))); c.get().setPacketHandled(true); }
}
