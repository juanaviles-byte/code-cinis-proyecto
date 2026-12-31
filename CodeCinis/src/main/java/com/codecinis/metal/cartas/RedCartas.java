package com.codecinis.metal.cartas;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** Las cartas viajan solo a su dueño. Lo que se ve hacer, a todos los que miran. */
public final class RedCartas {
    private static final SimpleChannel C = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "cartas"), () -> "1", "1"::equals, "1"::equals);
    public record Una(String especie, int via, int nivel, int uso, int descansa) { }
    public static void arranca() {
        C.messageBuilder(Pide.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> { }).decoder(b -> new Pide()).consumerMainThread((m, c) -> { ServerPlayer p = c.get().getSender(); if (p != null) { var r = Corrompe.pide(p); if (r != Corrompe.R.SI) p.displayClientMessage(Component.translatable("codecinis.formas.cartas.no." + r.name().toLowerCase(Locale.ROOT)), true); } c.get().setPacketHandled(true); }).add();
        C.messageBuilder(Todas.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> b.writeCollection(m.l, (o, u) -> { o.writeUtf(u.especie, 128); o.writeByte(u.via); o.writeByte(u.nivel); o.writeByte(u.uso); o.writeVarInt(u.descansa); })).decoder(b -> new Todas(b.readList(o -> new Una(o.readUtf(128), o.readByte(), o.readByte(), o.readByte(), o.readVarInt())))).consumerMainThread((m, c) -> { com.codecinis.metal.client.VistaCartas.recibe(m); c.get().setPacketHandled(true); }).add();
        C.messageBuilder(Hace.class, 2, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeVarInt(m.jugador); b.writeByte(m.que); b.writeVarInt(m.presa); b.writeVarInt(m.n); }).decoder(b -> new Hace(b.readVarInt(), b.readByte(), b.readVarInt(), b.readVarInt())).consumerMainThread((m, c) -> { com.codecinis.metal.client.VistaCartas.recibe(m); c.get().setPacketHandled(true); }).add();
        MinecraftForge.EVENT_BUS.register(Mazo.class); MinecraftForge.EVENT_BUS.register(Corrompe.class);
    }
    public record Pide() { } public record Todas(List<Una> l) { } /** 0 empieza, 1 se doblo, 2 entra a la carta, 3 se solto. */ public record Hace(int jugador, int que, int presa, int n) { }
    public static void pide() { C.sendToServer(new Pide()); }
    static void avisa(ServerPlayer p) { if (p.connection == null) return; long t = p.level().getGameTime(); List<Una> l = new ArrayList<>(); for (var c : Mazo.de(p).values()) l.add(new Una(c.especie, c.via.ordinal(), c.nivel, c.uso.ordinal(), (int) Math.max(0, Math.min(72000, c.descansa - t)))); C.send(PacketDistributor.PLAYER.with(() -> p), new Todas(l)); }
    static void hace(ServerPlayer p, int q, int presa, int n) { if (p.connection != null) C.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Hace(p.getId(), q, presa, n)); }
}
