package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class AlquimistaHumo {
    private static final int N = 2;

    @GameTest(template = "sima", batch = "alquimista", timeoutTicks = 200)
    public static void alquimistaAgitaYLanza(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200);
        mira(p, q);
        h.assertTrue(Boton.L2.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "ofrece lanzar sin presión");
        for (int i = 0; i < 4; i++) h.runAfterDelay(1 + 13 * i, () -> golpe(p));
        float[] v = new float[1];
        h.runAfterDelay(42, () -> { v[0] = q.getHealth(); igual(h, v[0], 200 - 4 * j(p).n("golpe", 5), "cuatro golpes"); usa(p); });
        h.runAfterDelay(52, () -> {
            h.assertTrue(v[0] - q.getHealth() > j(p).n("lanza", 6) * .7F && Estados.de(q) == Estado.IMPREGNADO, "lo lanzado quitó " + (v[0] - q.getHealth()));
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no lo cuenta");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "alquimista", timeoutTicks = 300)
    public static void alquimistaSePasaYEstalla(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 400);
        mira(p, q);
        for (int i = 0; i < 10; i++) h.runAfterDelay(1 + 13 * i, () -> golpe(p));
        h.runAfterDelay(145, () -> { h.assertTrue(p.getHealth() < 20, "diez golpes seguidos y no estalló"); fin(h, p); });
    }

    /** Echa, tapa, espera lo justo y destapa. El Matraz de siempre sigue cargando con L2. */
    @GameTest(template = "sima", batch = "alquimista", timeoutTicks = 300)
    public static void alquimistaFermentaYDestapa(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, CodeCinis.PEDESTAL.get());
        mira(p, Vec3.atCenterOf(h.absolutePos(b)));
        mano(p, Items.SUGAR, 2);
        p.getInventory().setItem(3, new ItemStack(Items.GUNPOWDER, 2));
        usaAgachado(p);
        h.runAfterDelay(8, () -> { p.getInventory().selected = 3; usa(p); });
        h.runAfterDelay(16, () -> golpe(p));
        h.runAfterDelay(18, () -> {
            h.assertTrue(j(p).vivo.propio(0) == (1 | 4 << 4) && hay(p, Items.SUGAR) == 1 && hay(p, Items.GUNPOWDER) == 1 && hay(p, Items.GLASS_BOTTLE) == 0, "no quedó tapado: " + j(p).vivo.propio(0));
            j(p).vivo.propio(1, 900);
            p.getInventory().clearContent();
            pone(h, p, 2, 2);
        });
        h.runAfterDelay(30, () -> golpe(p));
        h.runAfterDelay(39, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(52, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
        h.runAfterDelay(55, () -> {
            h.assertTrue(j(p).vivo.propio(3) >> 4 == 4 && j(p).vivo.modo() == 1 && j(p).vivo.propio(0) == 0, "no salió la fórmula entera: " + j(p).vivo.propio(3));
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_B) == 1, "no lo cuenta");
            Mob q = enemigo(h, 6, 9, 100);
            mira(p, q);
            usa(p);
            h.assertTrue(j(p).vivo.propio(3) >> 4 == 3, "no gastó un tiro");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CodeCinis.FLASK.get()));
            h.assertTrue(!j(p).clase.suArma(p.getMainHandItem()), "el Matraz perdió su L2 de siempre");
        });
        h.runAfterDelay(70, () -> fin(h, p));
    }

    @GameTest(template = "sima", batch = "alquimista", timeoutTicks = 200)
    public static void alquimistaSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 804) && pagina(p, 805), "no tiene sus páginas");
        Mob q = enemigo(h, 6, 9, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Tapón no salió");
        float v = q.getHealth();
        p.hurt(p.damageSources().mobAttack(q), 8);
        h.runAfterDelay(4, () -> igual(h, p.getHealth(), 20, "la burbuja no tragó el golpe"));
        h.runAfterDelay(30, () -> {
            igual(h, v - q.getHealth(), 11, "la burbuja al reventar");
            h.assertTrue(!conjuro(p, 1, 1), "Precipitar salió sin nada que juntar");
            h.setBlock(new BlockPos(8, PISO, 6), Blocks.CAMPFIRE);
            mira(p, q);
            h.assertTrue(conjuro(p, 1, 1) && Estados.de(q) == Estado.IMPREGNADO, "Precipitar no salió");
            fin(h, p);
        });
    }
}
