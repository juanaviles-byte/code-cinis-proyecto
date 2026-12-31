package com.codecinis.canciller;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Lo que alguien de la aldea hace porque lo acordo: ir a un lugar y quedarse, o caminar una ruta. Sin orden vigente vive como siempre. */
final class Gente {
    /** Se renueva cada segundo; si nadie la renueva, se acaba sola. */
    private static final class Va { Vec3 a, mira; double prisa; long hasta; int sin; }
    private static final Map<UUID, Va> VAN = new HashMap<>();
    private Gente() { }
    static void olvida() { VAN.clear(); }
    static void suelta(UUID u) { VAN.remove(u); }

    static Villager vive(ServerLevel l, UUID u) { return l.getEntity(u) instanceof Villager v && v.isAlive() ? v : null; }
    static void manda(Villager v, Vec3 a, Vec3 mira, double prisa) {
        Va q = VAN.computeIfAbsent(v.getUUID(), u -> new Va()); if (q.a == null || q.a.distanceToSqr(a) > 1) q.sin = 0; q.a = a; q.mira = mira; q.prisa = prisa; q.hasta = v.level().getGameTime() + 45;
        if (v.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Cumple)) v.goalSelector.addGoal(0, new Cumple(v)); if (v.isSleeping()) v.stopSleeping();
    }
    /** Mientras cumple lo pactado aguanta mas: un trato no cobra una vida. */
    static void aguanta(LivingEntity v) { v.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3, false, false)); if (v.getHealth() < v.getMaxHealth() / 2) v.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, false, false)); }
    /** Lo dibuja o se lo pone de verdad, segun el cuerpo que tenga: con otro mod la mano se vacia sola. */ static void mano(Villager v, ItemStack s) { com.codecinis.aldeas.Vida.mano(v, s.getItem()); }

    /** El suelo en ese punto, si ese trozo ya esta cargado; nulo si no. No carga nada. */
    static BlockPos suelo(ServerLevel l, double x, double z) { BlockPos b = BlockPos.containing(x, 0, z); if (!com.codecinis.mas.Cargado.esta(l, b)) return null; return l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b); }
    /** Lo mas bajo de alrededor: la calle y no el techo. */
    static BlockPos bajo(ServerLevel l, double x, double z) { BlockPos m = null; for (int[] d : new int[][] {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}}) { BlockPos b = suelo(l, x + d[0], z + d[1]); if (b != null && pisa(l, b) && (m == null || b.getY() < m.getY())) m = b; } return m; }
    static boolean pisa(ServerLevel l, BlockPos b) { return l.getFluidState(b.below()).isEmpty() && l.getFluidState(b).isEmpty() && l.getBlockState(b.below()).isFaceSturdy(l, b.below(), Direction.UP); }
    /** Un paso mas de la ruta: doce bloques como mucho, para que el camino siempre se encuentre. */
    static Vec3 paso(ServerLevel l, Vec3 de, Vec3 a) { Vec3 d = a.subtract(de).multiply(1, 0, 1); double n = d.length(); if (n < 12) return a; Vec3 q = de.add(d.scale(11 / n)); BlockPos b = bajo(l, q.x, q.z); if (b == null) b = suelo(l, q.x, q.z); return b == null ? a : Vec3.atBottomCenterOf(b); }

    private static final class Cumple extends Goal {
        private final Villager v; Cumple(Villager v) { this.v = v; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }
        private Va va() { Va q = VAN.get(v.getUUID()); if (q != null && v.level().getGameTime() > q.hasta) { VAN.remove(v.getUUID()); return null; } return q; }
        @Override public boolean canUse() { return !v.isTrading() && !v.isPassenger() && va() != null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { v.getNavigation().stop(); }
        @Override public void tick() {
            Va q = va(); if (q == null) return; var b = v.getBrain(); b.eraseMemory(MemoryModuleType.WALK_TARGET); /* mientras cumple no se detiene a ofrecer cosas */ b.eraseMemory(MemoryModuleType.INTERACTION_TARGET); b.eraseMemory(MemoryModuleType.NEAREST_HOSTILE); b.eraseMemory(MemoryModuleType.HURT_BY); b.eraseMemory(MemoryModuleType.HURT_BY_ENTITY); if (b.isActive(Activity.PANIC)) b.setActiveActivityIfPossible(Activity.IDLE);
            if (v.distanceToSqr(q.a) > 2.6) { if (--q.sin <= 0 || v.getNavigation().isDone() && q.sin < 8) { q.sin = 14; v.getNavigation().moveTo(q.a.x, q.a.y, q.a.z, q.prisa); } } else { v.getNavigation().stop(); if (q.mira != null) v.getLookControl().setLookAt(q.mira); }
        }
    }
}
