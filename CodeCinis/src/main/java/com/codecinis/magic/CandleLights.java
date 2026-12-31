package com.codecinis.magic;

import com.codecinis.CodeCinis;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Las luces de Candil encendidas: tres por jugador, tres minutos cada una, y ninguna queda al salir del mundo. */
public final class CandleLights {
    public static final int LIFETIME = 20 * 180;
    public static final int MAX = 3;

    public static final net.minecraft.world.level.block.state.properties.BooleanProperty WEAK =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("debil");
    private record Light(GlobalPos where, long until) {
    }

    private static final Map<UUID, Deque<Light>> LIGHTS = new HashMap<>();

    private CandleLights() {
    }

    /** Solo ocupa aire. La cuarta apaga la más antigua. */
    static boolean place(ServerPlayer player, BlockPos pos) {
        return place(player, pos, false, 0);
    }

    /** Débil: una luz pequeña que dura medio minuto, para cuando no queda Brasa. */
    static boolean place(ServerPlayer player, BlockPos pos, boolean weak, int uses) {
        ServerLevel level = player.serverLevel();
        if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).isAir() || !level.mayInteract(player, pos)
                || !level.setBlockAndUpdate(pos, CodeCinis.CANDLE_LIGHT.get().defaultBlockState().setValue(WEAK, weak))) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof CandleLightBlockEntity light) {
            light.setUses(uses);
        }
        Deque<Light> mine = LIGHTS.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        mine.addLast(new Light(GlobalPos.of(level.dimension(), pos.immutable()),
                level.getGameTime() + (weak ? Spells.WEAK_CANDLE_TICKS : LIFETIME)));
        if (mine.size() > MAX) {
            remove(player.server, mine.removeFirst());
        }
        return true;
    }

    /** Parte de la comprobación del jugador, una vez por segundo: mira a lo más tres horas. */
    public static void expire(ServerPlayer player, long now) {
        Deque<Light> mine = LIGHTS.get(player.getUUID());
        while (mine != null && !mine.isEmpty() && mine.peekFirst().until <= now) {
            remove(player.server, mine.removeFirst());
        }
    }

    /** Lo que le queda a la luz de ese lugar; cero si nadie la recuerda, como tras un cierre brusco. */
    static long ticksLeft(ServerLevel level, BlockPos pos) {
        GlobalPos where = GlobalPos.of(level.dimension(), pos);
        return LIGHTS.values().stream().flatMap(Deque::stream).filter(light -> light.where.equals(where))
                .mapToLong(light -> light.until - level.getGameTime()).max().orElse(0);
    }

    public static int count(ServerPlayer player) {
        return LIGHTS.getOrDefault(player.getUUID(), new ArrayDeque<>()).size();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Deque<Light> mine = LIGHTS.remove(event.getEntity().getUUID());
        if (mine != null && event.getEntity().getServer() != null) {
            mine.forEach(light -> remove(event.getEntity().getServer(), light));
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        LIGHTS.values().forEach(mine -> mine.forEach(light -> remove(event.getServer(), light)));
        LIGHTS.clear();
    }

    /** Si el jugador ya se alejó, carga ese trozo de mundo un momento para no dejarla encendida. */
    private static void remove(MinecraftServer server, Light light) {
        ServerLevel level = server.getLevel(light.where.dimension());
        if (level != null && level.getBlockState(light.where.pos()).is(CodeCinis.CANDLE_LIGHT.get())) {
            level.removeBlock(light.where.pos(), false);
            net.minecraft.world.phys.Vec3 at = net.minecraft.world.phys.Vec3.atCenterOf(light.where.pos());
            com.codecinis.net.BookNetwork.fx(level, new com.codecinis.net.BookFx(com.codecinis.net.BookFx.Kind.CANDLE_OUT, at.x, at.y, at.z,
                    0, 0, 0));
            SpellSounds.candleOut(level, at);
        }
    }
}
