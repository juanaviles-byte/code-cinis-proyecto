package com.codecinis.humo;

import static com.codecinis.humo.AyudaHibridasA.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class CaballeroDelAlbaHumo {
    private static final int N = 15;

    private static void piso(GameTestHelper h, Block b) {
        for (int x = 0; x < 13; x++) for (int z = 0; z < 13; z++) h.setBlock(new BlockPos(x, PISO - 1, z), b);
    }

    @GameTest(template = SALA, batch = "caballero_a", timeoutTicks = 200)
    public static void caballeroVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** Estocada a cuatro bloques. La carrera hiere más si viene de lejos. */
    @GameTest(template = SALA, batch = "caballero_b", timeoutTicks = 300)
    public static void caballeroEstocaYEmbiste(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 3);
        Mob q = enemigo(h, 6, 7, 300, p);
        firme(q, 1);
        mira(p, q);
        h.runAfterDelay(5, () -> { golpe(p); perdio(h, q, 300, n(p, "golpe", 6), "la estocada"); });
        h.runAfterDelay(30, () -> {
            pone(h, p, 6, 1);
            mira(p, q);
            q.setPos(punto(h, 6, PISO, 9));
            Vivas.de(p).clase.especial(Vivas.de(p));
            h.assertTrue(p.getDeltaMovement().horizontalDistance() > 1, "no corrió: " + p.getDeltaMovement());
        });
        // El jugador de la prueba no se mueve solo: lo llevo como lo llevaría su juego.
        h.runAfterDelay(34, () -> pone(h, p, 6, 4));
        h.runAfterDelay(38, () -> pone(h, p, 6, 7.4));
        h.runAfterDelay(50, () -> {
            float d = 300 - n(p, "golpe", 6) - q.getHealth();
            h.assertTrue(d > n(p, "especial", 7) + 3, "la carrera hirió " + d);
            fin(h, p);
        });
    }

    /** Ve a un animal herido, acude, lo cura y lo cuenta. Y si no alcanza, queda de luto. */
    @GameTest(template = SALA, batch = "caballero_c", timeoutTicks = 400)
    public static void caballeroAcudeYPierde(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 2, 2);
        LivingEntity v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(9, PISO, 9)), o = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, PISO, 10));
        v.hurt(p.damageSources().cactus(), 6);
        h.runAfterDelay(50, () -> {
            h.assertTrue(Vivas.de(p).vivo.animo() == 1, "el pendón no avisó: " + Vivas.de(p).vivo.animo());
            float vida = v.getHealth();
            p.setXRot(-60);
            usa(p);
            h.assertTrue(p.distanceToSqr(v) < 6 && v.getHealth() == vida + 4 && v.hasEffect(MobEffects.DAMAGE_RESISTANCE), "no llegó: " + Math.sqrt(p.distanceToSqr(v)) + " vida " + v.getHealth());
            h.assertTrue(Vivas.de(p).vivo.propio(0) == 1 && Vivas.de(p).vivo.recuerda(Hecho.PROPIO_B) == 1, "no lo cuenta");
            v.discard();
            o.hurt(p.damageSources().cactus(), 3);
        });
        h.runAfterDelay(110, () -> { h.assertTrue(o.isAlive(), "murió antes"); o.hurt(o.damageSources().cactus(), 50); });
        h.runAfterDelay(125, () -> { });
        h.runAfterDelay(140, () -> {
            h.assertTrue(Vivas.de(p).vivo.propio(1) == 1 && Vivas.de(p).vivo.animo() == 3, "no quedó de luto: " + Vivas.de(p).vivo.propio(1) + " ánimo " + Vivas.de(p).vivo.animo());
            System.out.printf("DICE caballero: revisión de un segundo %.2f µs%n", segundo(p));
            fin(h, p);
        });
    }

    /** Solo: planta, embiste, vuelve, y volver a tiempo lo cubre. Y tira al enemigo hacia atrás. */
    @GameTest(template = SALA, batch = "caballero_d", timeoutTicks = 400)
    public static void caballeroPendonYGancho(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.STONE);
        pone(h, p, 6, 3);
        mira(p, punto(h, 6, PISO, 5));
        h.runAfterDelay(5, () -> usa(p));
        Mob[] q = {null};
        h.runAfterDelay(10, () -> {
            q[0] = enemigo(h, 6, 10, 100, p);
            pone(h, p, 6, 8);
            mira(p, q[0]);
            usa(p);
            h.assertTrue(q[0].getDeltaMovement().z < -.3, "no lo enganchó: " + q[0].getDeltaMovement());
            Vivas.de(p).clase.especial(Vivas.de(p));
        });
        h.runAfterDelay(40, () -> {
            q[0].discard();
            p.setXRot(-80);
            usa(p);
            h.assertTrue(p.position().distanceTo(punto(h, 6, PISO, 5)) < 2 && p.hasEffect(MobEffects.ABSORPTION), "no volvió al pendón: " + p.position().subtract(punto(h, 6, PISO, 5)));
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "caballero_e", timeoutTicks = 400)
    public static void caballeroConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 3);
        LivingEntity v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        v.setHealth(3);
        mira(p, v);
        h.runAfterDelay(5, () -> { lanza(p, 1); h.assertTrue(v.getHealth() > 5 && v.hasEffect(MobEffects.MOVEMENT_SPEED), "el relevo no sirvió"); });
        h.runAfterDelay(30, () -> { v.setPos(punto(h, 6, PISO, 4)); lanza(p, 0); });
        h.runAfterDelay(90, () -> { h.assertTrue(v.hasEffect(MobEffects.DAMAGE_RESISTANCE) && p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "la huella no ampara"); fin(h, p); });
    }

    /** Marca la partida, corre, vuelve con un pan y lo afirma. Al otro día, por ahí va más rápido. */
    @GameTest(template = SALA, batch = "caballero_f", timeoutTicks = 500)
    public static void caballeroHaceCamino(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.DIRT);
        pone(h, p, 6, 4);
        BlockPos b = new BlockPos(6, PISO - 1, 6);
        barra(p, ItemStack.EMPTY, new ItemStack(Items.BREAD, 2));
        h.runAfterDelay(5, () -> { mira(p, punto(h, 6, PISO, 6)); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); h.assertTrue(Vivas.de(p).trabaja() && Vivas.de(p).paso() == 1, "no empezó: paso " + Vivas.de(p).paso()); });
        pasea(h, p, 10, 270, 6, 6, 5);
        h.runAfterDelay(290, () -> {
            pone(h, p, 6, 4);
            mira(p, punto(h, 6, PISO, 6));
            p.getInventory().selected = 1;
            h.assertTrue(Vivas.de(p).paso() == 2, "no contó lo corrido: paso " + Vivas.de(p).paso());
            usa(p);
            golpe(p);
        });
        h.runAfterDelay(310, () -> {
            golpe(p);
            long[] c = Vivas.de(p).aparte().getLongArray("camino");
            h.assertTrue(c.length >= 4 && hay(p, Items.BREAD) == 1, "el camino quedó con " + c.length + " puntos y " + hay(p, Items.BREAD) + " panes");
        });
        h.runAfterDelay(350, () -> { h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SPEED), "por su camino no corre más"); fin(h, p); });
    }
}
