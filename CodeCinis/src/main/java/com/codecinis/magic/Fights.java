package com.codecinis.magic;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Cuándo un jugador está en una pelea, y cuánta Deuda puede nacer de sus hechizos. La Deuda nace solo cuando se recibe algo
 * que importa: sin Brasa, un hechizo sale entero únicamente si alcanza a un enemigo en una pelea, y entonces la diferencia
 * se anota, hasta {@value #MAX_PER_FIGHT} por pelea y {@value #MAX_PER_DAY} por día. Después, el libro se niega.
 */
public final class Fights {
    /** Una pelea termina a los diez segundos sin golpes de un lado ni del otro. */
    public static final int FIGHT_TICKS = 200;
    public static final int MAX_PER_FIGHT = 20;
    public static final int MAX_PER_DAY = 40;
    private static final double NEAR = 12;

    /** Por jugador: la hora del último golpe y la Deuda de esa pelea. No se guarda: una pelea no sobrevive a salir del mundo. */
    private static final Map<UUID, long[]> STATE = new HashMap<>();

    private Fights() {
    }

    /** Un enemigo: un monstruo, o cualquier criatura que venga por ese jugador. */
    public static boolean isEnemy(Entity entity, ServerPlayer player) {
        Boolean duelo = com.codecinis.grimorios.Combate.rival(entity, player); if (duelo != null) return duelo;
        return entity instanceof LivingEntity living && living.isAlive() && entity != player
                && (entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() == player);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (event.getEntity() instanceof ServerPlayer hurt && attacker instanceof LivingEntity && attacker != hurt
                && (attacker instanceof Enemy || attacker instanceof Mob)) {
            touch(hurt);
        } else if (attacker instanceof ServerPlayer player && isEnemy(event.getEntity(), player)) {
            touch(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATE.remove(event.getEntity().getUUID());
        Spells.forget(event.getEntity().getUUID());
        Pago.olvida(event.getEntity().getUUID());
    }

    /** Hubo un golpe: la pelea sigue, o empieza una nueva con su cuenta en cero. */
    public static void touch(ServerPlayer player) {
        long now = player.level().getGameTime();
        long[] state = STATE.computeIfAbsent(player.getUUID(), id -> new long[] {Long.MIN_VALUE / 2, 0});
        if (now - state[0] > FIGHT_TICKS || now < state[0]) {
            state[1] = 0;
        }
        state[0] = now;
    }

    /** Hubo golpes hace poco. No mira alrededor: sirve para la comprobación de cada segundo. */
    public static boolean recent(ServerPlayer player) {
        long[] state = STATE.get(player.getUUID());
        long now = player.level().getGameTime();
        return state != null && now >= state[0] && now - state[0] <= FIGHT_TICKS;
    }

    /** Está peleando: hubo golpes hace poco, o un enemigo cercano ya viene por él. Solo se mira al lanzar sin Brasa. */
    public static boolean inFight(ServerPlayer player) {
        long[] state = STATE.get(player.getUUID());
        long now = player.level().getGameTime();
        if (state != null && now >= state[0] && now - state[0] <= FIGHT_TICKS) {
            return true;
        }
        boolean hunted = !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(NEAR),
                mob -> mob.isAlive() && mob.getTarget() == player).isEmpty();
        if (hunted) {
            touch(player);
        }
        return hunted;
    }

    private static int day(ServerPlayer player) {
        return com.codecinis.memoria.Memoria.dia(player.server);
    }

    /** Cabe esa Deuda en los topes de la pelea y del día. */
    public static boolean canOwe(ServerPlayer player, int amount) {
        long[] state = STATE.get(player.getUUID());
        long fight = state == null ? 0 : state[1];
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(player.server).of(player.getUUID());
        return fight + amount <= MAX_PER_FIGHT && book.spellDebt(day(player)) + amount <= MAX_PER_DAY;
    }

    /** Anota la Deuda de un hechizo que alcanzó a un enemigo. Devuelve falso, sin anotar nada, si ya no cabe. */
    public static boolean owe(ServerPlayer player, int amount) {
        CodeCinisPlayerData data = player.getCapability(PlayerDataEvents.DATA).orElse(null);
        if (data == null || !canOwe(player, amount)) {
            return false;
        }
        touch(player);
        STATE.get(player.getUUID())[1] += amount;
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        all.of(player.getUUID()).addSpellDebt(day(player), amount);
        all.setDirty();
        data.addDebt(amount);
        com.codecinis.aprende.Aprende.hizo(player, "debe");
        return true;
    }
}
