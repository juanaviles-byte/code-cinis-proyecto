package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class VigiaHumo {
    private static final int N = 6;

    /** Lo que tapa el cielo sobre ese bloque, si algo lo tapa. */
    private static String techo(GameTestHelper h, BlockPos ped) {
        BlockPos b = h.absolutePos(ped);
        int y = h.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, b.getX(), b.getZ());
        return ", techo a " + (y - b.getY()) + ": " + h.getLevel().getBlockState(b.atY(y - 1)) + ", taller " + h.getLevel().getBlockState(b);
    }

    @GameTest(template = "sima", batch = "vigia", timeoutTicks = 200)
    public static void vigiaTiroCortoYEmpellon(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q);
        golpe(p);
        igual(h, q.getHealth(), 100 - j(p).n("golpe", 5), "el tiro corto");
        q.discard();
        Mob r = enemigo(h, 6, 7, 100);
        h.runAfterDelay(13, () -> { mira(p, r); golpe(p); igual(h, r.getHealth(), 100 - j(p).n("golpe", 5) * .8F, "de cerca, empuja"); fin(h, p); });
    }

    /** Suelta en la nota fina, y la flecha llega. */
    @GameTest(template = "sima", batch = "vigia", timeoutTicks = 200)
    public static void vigiaTensaYSueltaJusto(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 1);
        Mob q = enemigo(h, 6, 11, 200);
        mira(p, q);
        usa(p);
        h.assertTrue(Estados.de(q) == Estado.SENALADO && q.hasEffect(MobEffects.GLOWING), "no quedó anotado");
        float[] v = new float[1];
        h.runAfterDelay(2, () -> golpe(p));
        h.runAfterDelay(11, () -> { Vivas.pide(p, Vivas.Accion.ESPECIAL); v[0] = q.getHealth(); mira(p, q); });
        for (int i = 16; i < 30; i += 5) h.runAfterDelay(i, () -> Vivas.pide(p, Vivas.Accion.SOSTIENE));
        // A diez bloques lo justo son 25 ticks, más tres.
        h.runAfterDelay(30, () -> { mira(p, q); Vivas.pide(p, Vivas.Accion.SUELTA); });
        h.runAfterDelay(45, () -> {
            h.assertTrue(v[0] - q.getHealth() > j(p).n("especial", 9) * 1.25F, "el tiro justo quitó " + (v[0] - q.getHealth()));
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no lo cuenta como tiro justo");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "vigia", timeoutTicks = 200)
    public static void vigiaNoHiereAQuienNoDebe(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, PISO, 9));
        mira(p, a);
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(30, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
        h.runAfterDelay(50, () -> { h.assertTrue(a.getHealth() == a.getMaxHealth(), "la flecha hirió a un aldeano"); fin(h, p); });
    }

    @GameTest(template = "sima", batch = "vigia", timeoutTicks = 900)
    public static void vigiaEncumbra(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos ped = new BlockPos(6, PISO, 8);
        // La sala está bajo tierra: se abre un pozo hasta el cielo.
        // Con paredes de vidrio: el pozo cruza el terreno de verdad, y lo de los lados (agua, arena) no puede caer adentro.
        for (BlockPos x = h.absolutePos(ped); x.getY() < h.getLevel().getMaxBuildHeight(); x = x.above()) {
            if (x.getY() > h.absolutePos(ped).getY() + 5) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (!h.getLevel().getBlockState(x.relative(d)).isAir()) h.getLevel().setBlock(x.relative(d), net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), 2);
            if (!h.getLevel().getBlockState(x).isAir()) h.getLevel().setBlock(x, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        h.setBlock(ped, CodeCinis.PEDESTAL.get());
        mira(p, Vec3.atCenterOf(h.absolutePos(ped)));
        mano(p, Items.PAPER, 1);
        p.getInventory().setItem(4, new ItemStack(Items.STRING));
        usaAgachado(p);
        h.runAfterDelay(3, () -> { p.getInventory().selected = 4; usa(p); });
        h.runAfterDelay(6, () -> golpe(p));
        h.runAfterDelay(46, () -> { Vivas.pide(p, Vivas.Accion.SUELTA); h.assertTrue(j(p).paso() == 3, "no subió: paso " + j(p).paso()); });
        // Recoge a cada rato: solo cuenta cuando cabecea.
        for (int i = 0; i < 60; i++) h.runAfterDelay(50 + 8 * i, () -> { if (j(p).trabaja() && j(p).paso() == 3) usa(p); });
        for (int i = 0; i < 60; i++) h.runAfterDelay(53 + 8 * i, () -> { if (j(p).trabaja() && j(p).paso() == 4) golpe(p); });
        h.runAfterDelay(545, () -> {
            h.assertTrue(j(p).vivo.recuerda(Hecho.HACE) == 1 && j(p).vivo.propio(0) != 0 && j(p).vivo.modo() == 1, "no bajó un viento: paso " + j(p).paso() + ", cielo " + h.getLevel().canSeeSky(h.absolutePos(ped).above()) + ", trabaja " + j(p).trabaja() + ", hizo " + j(p).vivo.recuerda(Hecho.HACE) + ", vientos " + Integer.toHexString(j(p).vivo.propio(0)) + ", modo " + j(p).vivo.modo() + ", perdidos " + j(p).lugares.de(2).size() + ", papel " + hay(p, Items.PAPER) + ", hilo " + hay(p, Items.STRING) + techo(h, ped));
            h.assertTrue(hay(p, Items.PAPER) == 0 && hay(p, Items.STRING) == 0, "no gastó papel e hilo");
            cambia(p);
            h.assertTrue(j(p).vivo.modo() == 0, "no soltó el nudo");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "vigia", timeoutTicks = 200)
    public static void vigiaSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 812) && pagina(p, 813), "no tiene sus páginas");
        Mob q = enemigo(h, 6, 11, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Hilo de vista no salió");
        igual(h, q.getHealth(), 97, "Hilo de vista");
        h.runAfterDelay(12, () -> { golpe(p); igual(h, q.getHealth(), 97 - j(p).n("golpe", 5) * 1.4F, "el tiro con hilo"); q.removeAllEffects(); h.assertTrue(conjuro(p, 1, 1) && q.hasEffect(MobEffects.GLOWING), "Resonar no lo mostró"); });
        h.runAfterDelay(40, () -> fin(h, p));
    }
}
