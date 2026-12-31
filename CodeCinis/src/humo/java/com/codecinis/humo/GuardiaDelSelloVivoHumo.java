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
public final class GuardiaDelSelloVivoHumo {
    private static final int N = 18;

    @GameTest(template = SALA, batch = "guardia_a", timeoutTicks = 200)
    public static void guardiaVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** La vara lo corre, y el borde lo remata. L2 lo saca lejos. */
    @GameTest(template = SALA, batch = "guardia_b", timeoutTicks = 300)
    public static void guardiaVaraYBorde(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 2);
        // Ponerlo ahí cuenta como caminar, y su frontera empuja sola una vez: el enemigo llega después de eso.
        Mob[] e = {null};
        h.runAfterDelay(45, () -> { e[0] = enemigo(h, 6, 4, 300, p); mira(p, e[0]); });
        h.runAfterDelay(50, () -> { golpe(p); perdio(h, e[0], 300, n(p, "golpe", 6), "la vara"); });
        h.runAfterDelay(65, () -> perdio(h, e[0], 300, n(p, "golpe", 6) + n(p, "borde", 2), "el borde"));
        h.runAfterDelay(95, () -> { e[0].setPos(punto(h, 6, PISO, 4)); mira(p, e[0]); usa(p); });
        h.runAfterDelay(120, () -> { h.assertTrue(e[0].distanceTo(p) > 5, "no lo sacó: quedó a " + e[0].distanceTo(p)); fin(h, p); });
    }

    /** A paso parejo la frontera empuja sola; corriendo se corta. */
    @GameTest(template = SALA, batch = "guardia_c", timeoutTicks = 500)
    public static void guardiaCaminaYCorre(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 7, 300, p);
        firme(q, 1);
        pasea(h, p, 1, 60, 6, 5, 2);
        float[] v = {0};
        h.runAfterDelay(64, () -> {
            h.assertTrue(q.getHealth() < 300 && Vivas.de(p).vivo.recuerda(Hecho.PROPIO_B) >= 1, "caminando no empujó");
            for (int i = 0; i < 9; i++) Vivas.de(p).avisa(Hecho.CORRE, i, null);
            h.assertTrue(Vivas.de(p).vivo.animo() == 3 || Vivas.de(p).vivo.necesidad() >= 70, "correr no la cortó: " + Vivas.de(p).vivo.necesidad());
            Vivas.de(p).anima(3, 60);
            v[0] = q.getHealth();
        });
        pasea(h, p, 70, 42, 6, 5, 2);
        h.runAfterDelay(115, () -> {
            h.assertTrue(q.getHealth() == v[0], "sin aliento siguió empujando");
            System.out.printf("DICE guardia: revisión de un segundo %.2f µs%n", segundo(p));
            fin(h, p);
        });
    }

    /** Parte de la puerta, toca cuatro cosas, vuelve y cierra: la casa echa a los monstruos hasta el amanecer. */
    @GameTest(template = SALA, batch = "guardia_d", timeoutTicks = 500)
    public static void guardiaRonda(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos puerta = new BlockPos(6, PISO, 8);
        h.setBlock(puerta, Blocks.OAK_DOOR.defaultBlockState());
        h.setBlock(puerta.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        BlockPos[] cosas = {new BlockPos(4, PISO, 8), new BlockPos(3, PISO, 7), new BlockPos(9, PISO, 7), new BlockPos(8, PISO, 8)};
        for (BlockPos b : cosas) h.setBlock(b, Blocks.HAY_BLOCK);
        h.runAfterDelay(5, () -> { mira(h, p, puerta); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); h.assertTrue(Vivas.de(p).paso() == 1, "no partió: " + Vivas.de(p).paso()); });
        for (int i = 0; i < 4; i++) { BlockPos b = cosas[i]; h.runAfterDelay(15 + i * 10, () -> { mira(h, p, b); usa(p); }); }
        h.runAfterDelay(55, () -> h.assertTrue(Vivas.de(p).paso() == 2, "no contó lo tocado: " + Vivas.de(p).paso()));
        pasea(h, p, 60, 90, 6, 5, 2);
        h.runAfterDelay(160, () -> {
            pone(h, p, 6, 6);
            mira(h, p, puerta);
            h.assertTrue(Vivas.de(p).paso() == 3, "no contó la vuelta: " + Vivas.de(p).paso());
            golpe(p);
            h.assertTrue(Vivas.de(p).lugares.de(1).size() == 1, "la casa no quedó rondada");
        });
        Mob[] q = {null};
        h.runAfterDelay(165, () -> { q[0] = enemigo(h, 7, 10, 100, p); });
        h.runAfterDelay(210, () -> {
            h.assertTrue(q[0].position().distanceTo(punto(h, 6, PISO, 8)) > 3, "la casa no lo echó: " + q[0].position().distanceTo(punto(h, 6, PISO, 8)));
            Vivas.de(p).avisa(Hecho.AMANECE, 1, null);
            h.assertTrue(Vivas.de(p).lugares.vacio(), "al amanecer siguió");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "guardia_e", timeoutTicks = 300)
    public static void guardiaConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100, p);
        mira(p, q);
        h.runAfterDelay(5, () -> lanza(p, 0));
        h.runAfterDelay(45, () -> {
            h.assertTrue(q.getHealth() < 98 && q.distanceTo(p) > 3, "la vuelta no empujó: " + q.getHealth() + " a " + q.distanceTo(p));
            q.discard();
            h.setBlock(new BlockPos(6, PISO, 8), Blocks.CHEST);
            mira(p, punto(h, 6, PISO + .4, 8));
        });
        h.runAfterDelay(60, () -> { lanza(p, 1); h.assertTrue(Vivas.de(p).lugares.de(2).size() == 1, "no puso el candado"); fin(h, p); });
    }

    /** Protege a un aldeano, y nunca lo empuja ni lo hiere. */
    @GameTest(template = SALA, batch = "guardia_f", timeoutTicks = 200)
    public static void guardiaReconoce(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        LivingEntity v = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, PISO, 8));
        mira(p, v);
        h.runAfterDelay(5, () -> { usa(p); h.assertTrue(v.hasEffect(MobEffects.DAMAGE_RESISTANCE), "no lo reconoció"); lanza(p, 0); Vivas.de(p).clase.especial(Vivas.de(p)); });
        h.runAfterDelay(50, () -> { h.assertTrue(v.getHealth() == v.getMaxHealth() && v.distanceTo(p) < 3, "lo empujó o lo hirió"); fin(h, p); });
    }
}
