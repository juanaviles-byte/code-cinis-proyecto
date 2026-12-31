// PARA: maestro_del_crisol
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class CrisolHumo {
    private static void carga(ServerPlayer p, int metal) {
        Vivas.de(p).vivo.modo(metal);
        Vivas.de(p).clase.alAire(Vivas.de(p));
    }

    @GameTest(template = SALA, batch = "crisol", timeoutTicks = 300)
    public static void cargaCalientaYGolpea(GameTestHelper h) {
        ServerPlayer p = con(h, 19);
        Portador j = Vivas.de(p);
        carga(p, 0);
        h.assertTrue(j.vivo.propio(0) == 0, "cargó sin lingote");
        p.getInventory().setItem(20, new ItemStack(Items.IRON_INGOT, 2));
        p.getInventory().setItem(21, new ItemStack(Items.GOLD_INGOT, 1));
        carga(p, 0);
        carga(p, 2);
        h.assertTrue(hay(p, Items.IRON_INGOT) == 1 && hay(p, Items.GOLD_INGOT) == 0 && (j.vivo.propio(0) & 15) == 2, "la gota quedó en " + Integer.toHexString(j.vivo.propio(0)));
        h.assertTrue(j.vivo.animo() == 1, "hierro y oro no se soportan, y el ánimo es " + j.vivo.animo());
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> Vivas.pide(p, Accion.ESPECIAL));
        h.runAfterDelay(18, () -> { Vivas.pide(p, Accion.SOSTIENE); Vivas.pide(p, Accion.SUELTA); });
        h.runAfterDelay(30, () -> {
            q.removeAllEffects();
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue((float) campo(j.suyo, "fuerza") > .5F && q.hasEffect(MobEffects.WEAKNESS), "el oro no calmó, fuerza " + campo(j.suyo, "fuerza"));
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && (j.vivo.propio(0) >> 4 & 15) == 7, "el hierro no llegó después, o no gastó");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "crisol", timeoutTicks = 300)
    public static void vierteParteYSeLleva(GameTestHelper h) {
        ServerPlayer p = con(h, 19);
        Portador j = Vivas.de(p);
        p.getInventory().setItem(20, new ItemStack(Items.COPPER_INGOT, 1));
        p.getInventory().setItem(21, new ItemStack(Items.GOLD_INGOT, 1));
        carga(p, 1);
        carga(p, 2);
        Mob q = enemigo(h, EntityType.CREEPER, 6, 8, 10);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.runAfterDelay(14, () -> {
            h.assertTrue(Estados.de(q) == Estado.QUEBRADO && j.vivo.propio(0) >> 8 == 0, "no cuajó");
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(!q.isAlive() && j.vivo.propio(1) != 0 && j.vivo.recuerda(Hecho.PROPIO_B) == 1, "no se llevó el vaciado: vida " + q.getHealth());
            Mob z = enemigo(h, 6, 8, 100);
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(z.getHealth() < 100 && j.vivo.propio(1) == 0, "el costado no reventó");
            z.discard();
            // Dos metales, y chocan. Ahora solo queda uno: dice que falta.
            h.assertTrue(!conjuro(p, 0, 1), "lanzó Dos metales con uno solo");
        });
        h.runAfterDelay(30, () -> {
            p.getInventory().setItem(20, new ItemStack(Items.IRON_INGOT, 1));
            carga(p, 0);
            Mob z = enemigo(h, 6, 9, 100);
            mira(p, z.getEyePosition());
            h.assertTrue(conjuro(p, 0, 1) && z.getHealth() < 100 && z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "el hierro no pegó");
            h.runAfterDelay(8, () -> { h.assertTrue(z.hasEffect(MobEffects.WEAKNESS), "el oro no llegó después"); fin(h, p); });
        });
    }

    @GameTest(template = SALA, batch = "crisol", timeoutTicks = 300)
    public static void puntoJustoVuelve(GameTestHelper h) {
        ServerPlayer p = con(h, 19);
        BlockPos a = new BlockPos(6, PISO, 8), b = new BlockPos(7, PISO, 8);
        h.setBlock(a, Blocks.ICE);
        h.setBlock(b, Blocks.CLAY);
        mira(h, p, a);
        h.assertTrue(conjuro(p, 1, 0), "no salió");
        h.assertBlockPresent(Blocks.WATER, a);
        h.runAfterDelay(110, () -> {
            h.assertBlockPresent(Blocks.ICE, a);
            mira(h, p, b);
            h.assertTrue(conjuro(p, 1, 0), "no salió el segundo");
            // Un cierre brusco: lo de memoria se pierde, y al entrar de nuevo vuelve igual.
            campo(Vivas.de(p).suyo, "cambio", null);
            Vivas.de(p).clase.entra(Vivas.de(p));
            h.assertBlockPresent(Blocks.CLAY, b);
            h.assertTrue(conjuro(p, 1, 0), "no salió el tercero");
            // Si alguien lo saca entre medio, no se repone.
            h.setBlock(b, Blocks.AIR);
            mira(h, p, a);
            conjuro(p, 1, 2);
            com.codecinis.soberano.ClaseDePrueba.cambia(p, 19);
            h.assertBlockPresent(Blocks.ICE, a);
        });
        h.runAfterDelay(230, () -> { h.assertBlockPresent(Blocks.AIR, b); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "crisol", timeoutTicks = 300)
    public static void vaciaEnArena(GameTestHelper h) {
        ServerPlayer p = con(h, 19);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.SANDSTONE);
        h.setBlock(a, Blocks.SAND);
        mira(h, p, a);
        j.vivo.modo(1);
        lleva(p, Items.FEATHER, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja(), "no empezó");
        p.getInventory().setItem(21, new ItemStack(Items.FEATHER));
        lleva(p, Items.COPPER_INGOT, 1);
        Vivas.pide(p, Accion.USA);
        p.getInventory().setItem(22, new ItemStack(Items.COPPER_INGOT));
        lleva(p, Items.COAL, 1);
        Vivas.pide(p, Accion.USA);
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(29, () -> Vivas.pide(p, Accion.SUELTA));
        h.runAfterDelay(40, () -> {
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(!j.trabaja() && j.vivo.recuerda(Hecho.HACE) == 1 && j.vivo.propio(1) != 0, "no terminó: paso " + j.paso());
            h.assertTrue(hay(p, Items.FEATHER) == 1 && hay(p, Items.COPPER_INGOT) == 0 && hay(p, Items.COAL) == 0 && hay(p, Items.AMETHYST_SHARD) == 0, "la estampa se gastó, o salió un objeto");
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "la pluma no lo hizo liviano");
            fin(h, p);
        });
    }
}
