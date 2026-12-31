package com.codecinis.humo;

import com.codecinis.core.data.Definitions;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.*;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.*;
import net.minecraftforge.gametest.*;

/** Quien entra a la partida de otro: lo que el servidor le manda de verdad por la red. */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class InvitadoHumo {
    @GameTest(template = "sima", batch = "invitado", timeoutTicks = 200)
    public static void alInvitadoLeLleganLasPaginas(GameTestHelper h) {
        ServerLevel l = h.getLevel(); ServerPlayer p = new ServerPlayer(l.getServer(), l, new GameProfile(UUID.randomUUID(), "invitado"));
        Connection c = new Connection(PacketFlow.SERVERBOUND); EmbeddedChannel red = new EmbeddedChannel(c);
        l.getServer().getPlayerList().placeNewPlayer(c, p); red.runPendingTasks(); red.flushOutbound();
        Set<Integer> son = new TreeSet<>(); int veces = 0; List<Packet<?>> salen = new ArrayList<>();
        for (Object o; (o = red.readOutbound()) != null; ) if (o instanceof BundlePacket<?> b) b.subPackets().forEach(salen::add); else if (o instanceof Packet<?> q) salen.add(q);
        for (Packet<?> q : salen) if (q instanceof ClientboundCustomPayloadPacket x && x.getIdentifier().toString().equals("codecinis:hilo")) {
            FriendlyByteBuf b = new FriendlyByteBuf(x.getData().copy()); b.readByte(); if (!b.readUtf(32).equals("paginas")) continue;
            veces++; for (Tag t : b.readNbt().getList("son", Tag.TAG_COMPOUND)) son.add(((CompoundTag) t).getInt("index"));
        }
        com.mojang.logging.LogUtils.getLogger().info("INVITADO: {} paquetes, {} envios de paginas, {} paginas de {}", salen.size(), veces, son.size(), Definitions.PAGES.all().size());
        l.getServer().getPlayerList().remove(p);
        h.assertTrue(veces == 1, "se mandaron " + veces + " veces"); h.assertTrue(son.size() == Definitions.PAGES.all().size() && son.containsAll(List.of(0, 1, 2)), "llegaron " + son); h.succeed();
    }
}
