package com.codecinis.humo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Por qué fallan a veces tres pruebas. Las corre muchas veces, cada una en una sala nueva, y anota en qué tick de la prueba esa
 * sala empieza a mover a sus seres. Lo que falle aquí no detiene nada: solo cuenta.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class CausaHumo {
    private static final int VECES = 6;

    private static void testigo(GameTestHelper h, String quien) {
        BlockPos b = h.absolutePos(new BlockPos(6, 2, 6));
        long ms = System.nanoTime();
        Mob[] m = {null};
        int[] visto = {-1, -1};
        h.runAfterDelay(1, () -> { m[0] = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(11, 2, 11)); m[0].setSilent(true); });
        for (int i = 1; i <= 300; i++) {
            int t = i;
            h.runAfterDelay(i, () -> {
                if (visto[0] < 0 && h.getLevel().isPositionEntityTicking(b)) visto[0] = t;
                if (visto[1] < 0 && m[0] != null && m[0].tickCount > 0) {
                    visto[1] = t;
                    boolean seVe = !h.getLevel().getEntitiesOfClass(LivingEntity.class, new AABB(m[0].blockPosition()).inflate(1)).isEmpty();
                    System.out.println("DICE causa " + quien + ": la sala mueve seres desde el tick " + visto[0] + "; el testigo se movió en el " + t + ", a los " + (System.nanoTime() - ms) / 1_000_000 + " ms; se encuentra: " + seVe);
                    m[0].discard();
                }
                if (t == 1) System.out.println("DICE causa " + quien + ": en el tick 1, ¿se encuentran seres en la sala? " + h.getLevel().hasChunkAt(b) + " / mueve " + h.getLevel().isPositionEntityTicking(b));
            });
        }
    }

    @GameTestGenerator
    public static Collection<TestFunction> todas() {
        List<TestFunction> l = new ArrayList<>();
        for (int i = 0; i < VECES; i++) {
            suma(l, "crece", i, 1000, MaestroHumo::creceConTresLecciones);
            suma(l, "pegados", i, 1000, IngenieroHumo::aLosPegadosTambienLesPega);
            suma(l, "espora", i, 1000, BotanicoDeCenizaHumo::botanicoSueloYBrasa);
        }
        return l;
    }

    private static void suma(List<TestFunction> l, String que, int i, int ticks, Consumer<GameTestHelper> prueba) {
        String n = "causa_" + que + "_" + i;
        l.add(new TestFunction(n, n, "codecinis_humo:sima", ticks, 0, false, h -> { testigo(h, n); prueba.accept(h); }));
    }
}
