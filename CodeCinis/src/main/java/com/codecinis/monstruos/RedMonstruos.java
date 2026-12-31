package com.codecinis.monstruos;

import com.codecinis.CodeCinis;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Un solo mensaje, del servidor a quien lo ve: este monstruo, estos 8 bytes, y si tiene fama. */
final class RedMonstruos {
    private static final String VERSION = "1";
    private static SimpleChannel canal;
    /** Mensajes mandados: para medir. */
    static long mandados;

    private record Es(int quien, long como, boolean fama) { }

    private RedMonstruos() { }

    static void registra() {
        canal = NetworkRegistry.newSimpleChannel(new ResourceLocation(CodeCinis.ID, "monstruos"), () -> VERSION, VERSION::equals, VERSION::equals);
        canal.registerMessage(0, Es.class, (m, b) -> { b.writeVarInt(m.quien); b.writeLong(m.como); if (m.fama) b.writeByte(1); }, b -> new Es(b.readVarInt(), b.readLong(), b.isReadable() && b.readByte() == 1), RedMonstruos::llega, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void aTodos(Entity m, long como, boolean fama) { mandados++; canal.send(PacketDistributor.TRACKING_ENTITY.with(() -> m), new Es(m.getId(), como, fama)); }
    static void a(ServerPlayer p, Entity m, long como, boolean fama) { if (p.connection != null) canal.send(PacketDistributor.PLAYER.with(() -> p), new Es(m.getId(), como, fama)); }

    private static void llega(Es m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.monstruos.VistaMonstruos.llega(m.quien, m.como, m.fama)));
        c.get().setPacketHandled(true);
    }
}
