package com.codecinis.viva;

import com.codecinis.CodeCinis;
import com.codecinis.viva.Vivas.Accion;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.jetbrains.annotations.Nullable;

/** Un canal para todas las clases: lo que se pide, cómo se ve alguien, un gesto y qué puede hacer ahora. Lo demás, solo si cambia. */
public final class RedViva {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "viva"), () -> VERSION, VERSION::equals, VERSION::equals);

    private record Pide(byte que) { }

    /** Cómo se ve lo vivo de alguien. {@code clase} −1: ya no la lleva. {@code pide} de 0 a 10. {@code oficio}: trabaja en algo. */
    public record Vista(int ser, int clase, int animo, int rango, int modo, int pide, boolean oficio) {
        long junta() { return (clase + 1L) | (long) animo << 8 | (long) rango << 10 | (long) modo << 13 | (long) pide << 17 | (oficio ? 1L << 21 : 0); }
        static Vista de(int ser, long v) { return new Vista(ser, (int) (v & 255) - 1, (int) (v >> 8 & 3), (int) (v >> 10 & 7), (int) (v >> 13 & 15), (int) (v >> 17 & 15), (v >> 21 & 1) != 0); }
    }

    private record PuedeAhora(int junto) { }

    private record Gesto(int ser, int cual, @Nullable Vec3 donde) {
        void escribe(FriendlyByteBuf b) {
            b.writeVarInt(ser);
            b.writeByte(donde == null ? cual : cual | 128);
            if (donde != null) { b.writeFloat((float) donde.x); b.writeFloat((float) donde.y); b.writeFloat((float) donde.z); }
        }
        static Gesto lee(FriendlyByteBuf b) {
            int ser = b.readVarInt(), c = b.readUnsignedByte();
            return new Gesto(ser, c & 127, c < 128 ? null : new Vec3(b.readFloat(), b.readFloat(), b.readFloat()));
        }
    }

    private RedViva() { }

    static void registra() {
        CANAL.registerMessage(0, Pide.class, (m, b) -> b.writeByte(m.que), b -> new Pide(b.readByte()), RedViva::pide, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Vista.class, (m, b) -> { b.writeVarInt(m.ser); b.writeVarLong(m.junta()); }, b -> Vista.de(b.readVarInt(), b.readVarLong()), RedViva::vista, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(2, Gesto.class, Gesto::escribe, Gesto::lee, RedViva::gesto, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(3, PuedeAhora.class, (m, b) -> b.writeVarInt(m.junto), b -> new PuedeAhora(b.readVarInt()), RedViva::puede, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    // ---------------------------------------------------------------- desde el cliente

    public static void golpe() { pide(Accion.GOLPE); }
    public static void especial() { pide(Accion.ESPECIAL); }
    public static void sostiene() { pide(Accion.SOSTIENE); }
    public static void suelta() { pide(Accion.SUELTA); }
    public static void usa() { pide(Accion.USA); }
    public static void cambia() { pide(Accion.CAMBIA); }
    public static void ordena() { pide(Accion.ORDENA); }

    private static void pide(Accion a) { CANAL.sendToServer(new Pide((byte) a.ordinal())); }

    private static void pide(Pide m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        Accion[] a = Accion.values();
        c.get().enqueueWork(() -> { if (p != null && m.que >= 0 && m.que < a.length) Vivas.pide(p, a[m.que]); });
        c.get().setPacketHandled(true);
    }

    // ---------------------------------------------------------------- hacia el cliente

    private static Vista como(Portador j) {
        return new Vista(j.p.getId(), j.clase.numero, j.vivo.animo(), j.vivo.rango(), j.vivo.modo(), j.vivo.necesidad() / 10, j.trabajo != null);
    }

    /** A él y a quienes lo ven, solo si algo de lo que se nota cambió. */
    static void vista(Portador j, boolean yaNo) {
        Vista v = yaNo ? new Vista(j.p.getId(), -1, 0, 0, 0, 0, false) : como(j);
        long s = v.junta();
        if (s == j.vista || j.p.connection == null) return;
        j.vista = s;
        CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> j.p), v);
    }

    static void vistaPara(Portador j, ServerPlayer quien) { if (quien.connection != null) CANAL.send(PacketDistributor.PLAYER.with(() -> quien), como(j)); }

    static void gesto(ServerPlayer p, int cual, @Nullable Vec3 donde) {
        if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Gesto(p.getId(), cual & 15, donde));
    }

    /** Solo a su dueño, y solo si cambió. */
    static void puede(Portador j, int junto) {
        if (junto == j.puede || j.p.connection == null) return;
        j.puede = junto;
        CANAL.send(PacketDistributor.PLAYER.with(() -> j.p), new PuedeAhora(junto));
    }

    private static void puede(PuedeAhora m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.viva.VistaViva.puede(m.junto)));
        c.get().setPacketHandled(true);
    }

    private static void vista(Vista m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.viva.VistaViva.llega(m)));
        c.get().setPacketHandled(true);
    }

    private static void gesto(Gesto m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.viva.VistaViva.gesto(m.ser, m.cual, m.donde)));
        c.get().setPacketHandled(true);
    }
}
