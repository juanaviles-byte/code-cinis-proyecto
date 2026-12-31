package com.codecinis.nexo;

import com.codecinis.CodeCinis;
import com.codecinis.core.nexo.Pedidos;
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

/** Los pedidos de las apps por la red: el pedido sube al servidor y baja su respuesta, de un byte. */
public final class RedPedidos {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "pedidos"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Con los datos nulos: llegó de más o no se pudo leer, y se descarta. {@code llego} lo pone el servidor al leerlo. */
    public record Pedido(int numero, String clave, byte[] datos, long llego) { }
    public record Respuesta(int numero, byte codigo) { }

    private RedPedidos() { }

    public static void registra() {
        CANAL.registerMessage(0, Pedido.class, (m, b) -> { b.writeInt(m.numero); b.writeUtf(m.clave); b.writeByteArray(m.datos); },
                RedPedidos::lee, RedPedidos::pedido, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Respuesta.class, (m, b) -> { b.writeInt(m.numero); b.writeByte(m.codigo); },
                b -> new Respuesta(b.readInt(), b.readByte()), RedPedidos::respuesta, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** En milisegundos, de un reloj que no retrocede. */
    static long reloj() { return System.nanoTime() / 1_000_000L; }

    /** Lee lo que mandó el jugador sin fiarse de nada: nunca lanza una excepción ni reserva más de 1.100 bytes. */
    private static Pedido lee(FriendlyByteBuf b) {
        long llego = reloj();
        int numero = 0;
        String clave = "";
        byte[] datos = null;
        try {
            numero = b.readInt();
            clave = b.readUtf(Pedidos.CLAVE);
            int largo = b.readVarInt();
            if (largo >= 0 && largo <= Pedidos.TOPE && largo <= b.readableBytes()) {
                datos = new byte[largo];
                b.readBytes(datos);
            }
        } catch (RuntimeException e) {
            datos = null;
        }
        // Lo que sobre no se lee.
        b.readerIndex(b.writerIndex());
        return new Pedido(numero, clave, datos, llego);
    }

    /** Solo desde el hilo del juego del jugador, y con partida. */
    static void pide(int numero, String clave, byte[] datos) { CANAL.sendToServer(new Pedido(numero, clave, datos, 0)); }

    static void responde(ServerPlayer p, int numero, byte codigo) { CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Respuesta(numero, codigo)); }

    private static void pedido(Pedido m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> { if (p != null) PedidosServidor.atiende(p, m.numero, m.clave, m.datos, m.llego); });
        c.get().setPacketHandled(true);
    }

    private static void respuesta(Respuesta m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PedidosDeNexo.llega(m.numero, m.codigo)));
        c.get().setPacketHandled(true);
    }
}
