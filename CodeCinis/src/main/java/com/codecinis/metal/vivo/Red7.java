package com.codecinis.metal.vivo;

import com.codecinis.CodeCinis;
import com.codecinis.metal.vivo.Enjambre.E;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Tres mensajes: lo que se pide, como esta el metal y lo que se ve hacer. */
public final class Red7 {
    private static final SimpleChannel C = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "azogue"), () -> "1", "1"::equals, "1"::equals);
    public record Pide(String q) { void recibe(Supplier<NetworkEvent.Context> c) { ServerPlayer p = c.get().getSender(); if (p != null) { var r = Enjambre.pide(p, q.startsWith("aprende ") || q.startsWith("pone") ? "" : q); if (r != Enjambre.R.SI && r != Enjambre.R.OCUPADO) p.displayClientMessage(Component.translatable("codecinis.formas.azogue.no." + r.name().toLowerCase(Locale.ROOT)), true); } c.get().setPacketHandled(true); } }
    public record Esta(int jugador, boolean puesto, int t, int enjambre, int tope, int color, int metales, byte[] ordenes, String partes, String receta) { void recibe(Supplier<NetworkEvent.Context> c) { com.codecinis.metal.client.VistaAzogue.recibe(this); c.get().setPacketHandled(true); } }
    public record Hace(int jugador, String que, int a, int b) { void recibe(Supplier<NetworkEvent.Context> c) { com.codecinis.metal.client.VistaAzogue.recibe(this); c.get().setPacketHandled(true); } }
    public static void pide(String q) { C.sendToServer(new Pide(q)); }

    public static void registra() {
        C.messageBuilder(Pide.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> b.writeUtf(m.q, 96)).decoder(b -> new Pide(b.readUtf(96))).consumerMainThread(Pide::recibe).add();
        C.messageBuilder(Esta.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeVarInt(m.jugador); b.writeBoolean(m.puesto); b.writeVarInt(m.t); b.writeByte(m.enjambre); b.writeByte(m.tope); b.writeInt(m.color); b.writeByte(m.metales); b.writeByteArray(m.ordenes); b.writeUtf(m.partes, 160); b.writeUtf(m.receta, 96); }).decoder(b -> new Esta(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readByte(), b.readByte(), b.readInt(), b.readUnsignedByte(), b.readByteArray(6), b.readUtf(160), b.readUtf(96))).consumerMainThread(Esta::recibe).add();
        C.messageBuilder(Hace.class, 2, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeVarInt(m.jugador); b.writeUtf(m.que, 16); b.writeInt(m.a); b.writeInt(m.b); }).decoder(b -> new Hace(b.readVarInt(), b.readUtf(16), b.readInt(), b.readInt())).consumerMainThread(Hace::recibe).add();
    }
    private static Esta de(ServerPlayer p, E e) { byte[] o = new byte[6]; for (int i = 0; i < 3; i++) { o[i] = (byte) e.si[i].ordinal(); o[i + 3] = (byte) e.haz[i].ordinal(); } StringJoiner s = new StringJoiner(";"); e.partes.forEach((k, v) -> s.add(k + "=" + v)); if (!e.cuerpo.isEmpty()) s.add("cuerpo=" + com.codecinis.metal.cartas.Mazo.cuerpo(e.cuerpo)); return new Esta(p.getId(), e.puesto, e.t, e.enjambre, e.tope(), e.color, e.metales, o, s.toString(), e.receta); }
    static void avisa(ServerPlayer p, E e, ServerPlayer a) { if (p.connection == null) return; if (a == null) C.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), de(p, e)); else C.send(PacketDistributor.PLAYER.with(() -> a), de(p, e)); }
    static void hace(ServerPlayer p, String q, int a, int b) { if (p.connection != null) C.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Hace(p.getId(), q, a, b)); }
}
