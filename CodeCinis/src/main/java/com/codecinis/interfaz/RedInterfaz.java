package com.codecinis.interfaz;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Lo único que la interfaz necesita y el juego de quien juega no sabía: su rango y su clase anterior. Se lo dice el servidor
 * solo a su dueño y solo si cambió. No cambia ninguna regla.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class RedInterfaz {
    private static final String VERSION = "1";
    private static final int CADA = 20;
    private static SimpleChannel canal;
    private static final Map<UUID, Integer> DICHO = new HashMap<>();

    /** Rango de 0 a 4, y el número de la clase anterior o −1. */
    public record Mio(int rango, int antes) { }

    private RedInterfaz() { }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Alta {
        private Alta() { }

        @SubscribeEvent
        public static void alPreparar(FMLCommonSetupEvent e) {
            canal = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "interfaz"), () -> VERSION,
                    NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));
            canal.registerMessage(0, Mio.class, (m, b) -> { b.writeByte(m.rango); b.writeVarInt(m.antes + 1); },
                    b -> new Mio(b.readByte(), b.readVarInt() - 1), RedInterfaz::llega, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        }
    }

    private static void llega(Mio m, Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.interfaz.Estado.llega(m.rango(), m.antes())));
        c.get().setPacketHandled(true);
    }

    @SubscribeEvent
    public static void alTic(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || (p.tickCount + p.getId()) % CADA != 0 || canal == null || p.connection == null) return;
        CodeCinisPlayerData d = p.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (d == null) return;
        // Quien nunca cambió de clase no tiene clase anterior; volver a la misma tampoco cuenta.
        int antes = d.archetype() < 0 || d.origin() == d.archetype() ? -1 : d.origin();
        int junto = d.tier() | antes + 1 << 4;
        Integer ya = DICHO.put(p.getUUID(), junto);
        if (ya == null || ya != junto) canal.send(PacketDistributor.PLAYER.with(() -> p), new Mio(d.tier(), antes));
    }

    @SubscribeEvent
    public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { DICHO.remove(e.getEntity().getUUID()); }
}
