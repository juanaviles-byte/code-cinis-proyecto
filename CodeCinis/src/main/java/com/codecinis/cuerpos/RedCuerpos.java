package com.codecinis.cuerpos;

import com.codecinis.CodeCinis;
import com.codecinis.core.cuerpos.Cambio;
import com.codecinis.core.cuerpos.Cuerpo;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Lo que se pide y lo que ven los demás. Solo viaja algo cuando cambia. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RedCuerpos {
    private static final String VERSION = "1";
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "cuerpos"), () -> VERSION, VERSION::equals, VERSION::equals);
    public static final int VUELVE = -1, ESPECIAL = -2;

    /** Un cuerpo, o {@link #VUELVE}, o {@link #ESPECIAL}. El servidor decide si se puede. */
    public record Pide(int que) { }
    public record Ve(int jugador, int cuerpo, int fase, int t, int dura, int tomados, int confianza) { }
    /** Hizo lo suyo con L2: cada juego lo dibuja con sus granos. */
    public record Hace(int jugador) { }

    /** Los pone el cliente. */
    public static Consumer<Ve> alVer = v -> { };
    public static Consumer<Hace> alHacer = h -> { };

    private RedCuerpos() { }

    @SubscribeEvent
    public static void registra(FMLCommonSetupEvent e) {
        CANAL.registerMessage(0, Pide.class, (m, b) -> b.writeByte(m.que), b -> new Pide(b.readByte()), RedCuerpos::pedido, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CANAL.registerMessage(1, Ve.class, RedCuerpos::escribe, RedCuerpos::lee, (m, c) -> { c.get().enqueueWork(() -> alVer.accept(m)); c.get().setPacketHandled(true); }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CANAL.registerMessage(2, Hace.class, (m, b) -> b.writeVarInt(m.jugador), b -> new Hace(b.readVarInt()), (m, c) -> { c.get().enqueueWork(() -> alHacer.accept(m)); c.get().setPacketHandled(true); }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void escribe(Ve m, FriendlyByteBuf b) {
        b.writeVarInt(m.jugador);
        b.writeByte(m.cuerpo);
        b.writeByte(m.fase);
        b.writeVarInt(m.t);
        b.writeByte(m.dura);
        b.writeByte(m.tomados);
        b.writeByte(m.confianza);
    }

    private static Ve lee(FriendlyByteBuf b) { return new Ve(b.readVarInt(), b.readByte(), b.readByte(), b.readVarInt(), b.readByte(), b.readByte(), b.readByte()); }

    public static void pide(int que) { CANAL.sendToServer(new Pide(que)); }

    private static void pedido(Pide m, Supplier<NetworkEvent.Context> c) {
        ServerPlayer p = c.get().getSender();
        c.get().enqueueWork(() -> {
            if (p == null) return;
            if (m.que == ESPECIAL) {
                Cuerpos.especial(p);
                return;
            }
            Cuerpos.Respuesta r = m.que == VUELVE ? Cuerpos.vuelve(p) : Cuerpos.entra(p, Cuerpo.de(m.que));
            if (r != Cuerpos.Respuesta.SI) p.displayClientMessage(Component.translatable("codecinis.cuerpos.no." + r.name().toLowerCase(Locale.ROOT)), true);
        });
        c.get().setPacketHandled(true);
    }

    private static Ve de(ServerPlayer p, Cambio q) {
        Cuerpo c = q.cuerpo();
        return new Ve(p.getId(), c == null ? -1 : c.ordinal(), q.fase().ordinal(), q.t(), q.dura(), q.tomados(), c == null ? 0 : q.confianza(c));
    }

    static void avisa(ServerPlayer p, Cambio q) { if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), de(p, q)); }
    static void avisaA(ServerPlayer ve, ServerPlayer p, Cambio q) { CANAL.send(PacketDistributor.PLAYER.with(() -> ve), de(p, q)); }
    /** Al entrar al mundo, a él: cuánto se conoce con cada cuerpo, para que la rueda avise bien cuánto duele. */
    static void conoce(ServerPlayer p, Cambio q) {
        if (p.connection != null) for (Cuerpo c : Cuerpo.values()) if (q.confianza(c) > 0) CANAL.send(PacketDistributor.PLAYER.with(() -> p), new Ve(p.getId(), c.ordinal(), 0, 0, 0, 0, q.confianza(c)));
    }
    static void hace(ServerPlayer p) { if (p.connection != null) CANAL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Hace(p.getId())); }
}
