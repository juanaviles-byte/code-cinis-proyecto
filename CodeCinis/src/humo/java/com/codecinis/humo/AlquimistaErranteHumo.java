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
public final class AlquimistaErranteHumo {
    private static final int N = 17;
    private static String frasco(ServerPlayer p, int i) { return java.util.Arrays.toString(Vivas.de(p).aparte().getIntArray("f" + i)); }
    private static int[] f(ServerPlayer p, int i) { return Vivas.de(p).aparte().getIntArray("f" + i); }

    @GameTest(template = SALA, batch = "errante_a", timeoutTicks = 200)
    public static void erranteVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** Nace con un frasco lleno. Cada chorro gasta un trago; reventarlo lo vacía; bebiendo del suelo vuelve a llenarse. */
    @GameTest(template = SALA, batch = "errante_b", timeoutTicks = 400)
    public static void erranteTiraRevientaYBebe(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(f(p, 0).length == 8 && f(p, 0)[0] == 1 && f(p, 0)[3] == 8, "no nació con su frasco: " + frasco(p, 0));
        Mob q = enemigo(h, 6, 11, 300, p);
        firme(q, 1);
        mira(p, q);
        h.runAfterDelay(5, () -> {
            golpe(p);
            h.assertTrue(q.getHealth() < 300 && f(p, 0)[3] == 7, "el chorro no llegó o no gastó: " + frasco(p, 0));
            h.assertTrue(com.codecinis.viva.Estados.de(q) == com.codecinis.viva.Estado.IMPREGNADO, "no lo impregnó");
            float v = q.getHealth();
            usa(p);
            perdio(h, q, v, n(p, "especial", 9) * (.5F + .5F * 7 / 8), "reventarlo en su casa");
            h.assertTrue(f(p, 0)[0] == 1 && f(p, 0)[3] == 0, "el primero se perdió: " + frasco(p, 0));
        });
        mantiene(h, p, 30);
        for (int i = 0; i < 6; i++) h.runAfterDelay(39 + i * 5 + 1, () -> { });
        h.runAfterDelay(60, () -> {
            h.assertTrue(f(p, 0)[3] >= 4, "no bebió: " + frasco(p, 0));
            System.out.printf("DICE errante: revisión de un segundo %.2f µs%n", segundo(p));
            fin(h, p);
        });
    }

    /** Lejos de su casa pega el doble, y queda el hueco. */
    @GameTest(template = SALA, batch = "errante_c", timeoutTicks = 200)
    public static void erranteAnora(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        // Un segundo frasco, nacido en otro mundo.
        var j = Vivas.de(p);
        j.aparte().putIntArray("f1", new int[] {1, 4, 4, 8, 12345, -1, 0, 0});
        j.aparte().putLong("p1", 0);
        j.clase.entra(j);
        Vivas.pide(p, Accion.CAMBIA);
        h.assertTrue(j.vivo.modo() == 1, "no pasó al otro frasco");
        Mob q = enemigo(h, 6, 9, 300, p);
        firme(q, 1);
        mira(p, q);
        h.runAfterDelay(5, () -> {
            usa(p);
            perdio(h, q, 300, n(p, "especial", 9) * 2, "el que añora");
            h.assertTrue(f(p, 1)[0] == 0, "no quedó el hueco");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "errante_d", timeoutTicks = 300)
    public static void erranteSoplaVidrio(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.CAMPFIRE);
        barra(p, new ItemStack(Items.SAND, 2), new ItemStack(Items.SNOWBALL, 3));
        h.runAfterDelay(5, () -> { mira(p, punto(h, 6, PISO + .2, 8)); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); h.assertTrue(Vivas.de(p).paso() == 1, "no empezó"); });
        h.runAfterDelay(75, () -> { usa(p); h.assertTrue(Vivas.de(p).paso() == 2, "no la sacó del fuego: " + Vivas.de(p).paso() + ", mira " + Vivas.de(p).mira(16).getType() + " " + Vivas.de(p).mira(16).getLocation() + (Vivas.de(p).mira(16) instanceof net.minecraft.world.phys.EntityHitResult e ? " a " + e.getEntity() : "") + ", fuego " + h.absolutePos(b) + " " + h.getBlockState(b) + ", ojo " + p.getEyePosition() + ", ahora " + Vivas.de(p).ahora()); });
        pasea(h, p, 80, 100, 6, 5, 2.5);
        h.runAfterDelay(190, () -> {
            pone(h, p, 6, 6);
            mira(p, punto(h, 6, PISO + .2, 8));
            p.getInventory().selected = 1;
            h.assertTrue(Vivas.de(p).paso() == 3, "no contó lo caminado: " + Vivas.de(p).paso());
            usa(p);
            h.assertTrue(f(p, 1).length == 8 && f(p, 1)[0] == 1 && f(p, 1)[3] > 0 && Vivas.de(p).vivo.recuerda(Hecho.HACE) == 1, "no nació el frasco: " + frasco(p, 1));
            h.assertTrue(hay(p, Items.SAND) == 1 && hay(p, Items.SNOWBALL) == 3, "gastó mal");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "errante_e", timeoutTicks = 200)
    public static void erranteConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 10, 100, p);
        mira(p, q);
        Mob v = h.spawn(EntityType.COW, new BlockPos(2, PISO, 2));
        double[] antes = {0};
        h.runAfterDelay(5, () -> { lanza(p, 0); h.assertTrue(q.getHealth() < 96, "el sorbo no llegó"); });
        h.runAfterDelay(40, () -> { q.discard(); antes[0] = v.distanceTo(p); lanza(p, 1); });
        h.runAfterDelay(90, () -> { h.assertTrue(v.distanceTo(p) < Math.max(2.2, antes[0] - .8), "la vaca no vino: de " + antes[0] + " a " + v.distanceTo(p)); fin(h, p); });
    }
}
