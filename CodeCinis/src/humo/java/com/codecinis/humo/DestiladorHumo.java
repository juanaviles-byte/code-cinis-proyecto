// PARA: destilador_sombrio
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.core.viva.Lugares.Lugar;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class DestiladorHumo {
    @GameTest(template = SALA, batch = "destilador", timeoutTicks = 400)
    public static void laNubeMasticaYSeAcaba(GameTestHelper h) {
        ServerPlayer p = con(h, 24);
        Portador j = Vivas.de(p);
        j.vivo.necesita(50);
        Mob q = enemigo(h, 6, 10, 200), otro = enemigo(h, 7, 10, 200), lejos = enemigo(h, 1, 1, 200);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.assertTrue(Estados.de(q) == Estado.IMPREGNADO, "no quedó impregnado");
        h.runAfterDelay(50, () -> {
            h.assertTrue(q.getHealth() < 200 && otro.getHealth() < 200 && lejos.getHealth() == 200, "mordió mal: " + q.getHealth() + ", " + otro.getHealth() + ", " + lejos.getHealth());
            h.assertTrue(j.vivo.necesidad() < 50 && j.vivo.recuerda(Hecho.PROPIO_A) >= 2, "no comió");
        });
        float[] v = {0};
        h.runAfterDelay(230, () -> { h.assertTrue(campo(j.suyo, "nube") == null, "no se acabó"); v[0] = q.getHealth(); });
        h.runAfterDelay(300, () -> { h.assertTrue(q.getHealth() == v[0], "sigue mordiendo después de acabarse"); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "destilador", timeoutTicks = 400)
    public static void seEscondeYLaRecoge(GameTestHelper h) {
        ServerPlayer p = con(h, 24);
        Portador j = Vivas.de(p);
        Mob q = enemigo(h, 6, 11, 200);
        int[] ve = {0, 0};
        // Primero sin nube: el zombi lo busca solo. Si no lo hiciera, esta prueba no diría nada.
        for (int t = 20; t < 60; t++) h.runAfterDelay(t, () -> { if (q.getTarget() == p) ve[0]++; });
        h.runAfterDelay(60, () -> {
            h.assertTrue(ve[0] > 10, "sin nube casi no lo ve: " + ve[0] + " de 40");
            p.setYRot(180);
            p.setXRot(-60);
            h.assertTrue(j.clase.alAire(j) && (j.vivo.modo() & 4) != 0, "no la soltó a su alrededor");
        });
        for (int t = 65; t < 265; t++) h.runAfterDelay(t, () -> { if (q.getTarget() == p) ve[1]++; });
        // Lo busca con azar: en cuarenta ticks, uno de cada veinticinco intentos pasaba la raya. En doscientos se mide de verdad.
        h.runAfterDelay(266, () -> {
            System.out.println("DICE ticks que lo ve, de 40: sin nube " + ve[0] + ", con nube, de 200: " + ve[1]);
            h.assertTrue(ve[1] < 80, "adentro lo siguen viendo: " + ve[1] + " de 200");
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue((j.vivo.modo() & 4) == 0, "no la recogió");
            q.teleportTo(p.getX(), p.getY(), p.getZ() + 3.5);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.GOLPE);
            h.assertTrue(q.getHealth() < 200, "el latigazo no llega a tres bloques y medio");
        });
        h.runAfterDelay(275, () -> { q.setDeltaMovement(0, 0, 0); Vivas.pide(p, Accion.ESPECIAL); h.assertTrue(q.getDeltaMovement().z < -.2, "no lo arrastró: " + q.getDeltaMovement()); });
        h.runAfterDelay(285, () -> fin(h, p));
    }

    @GameTest(template = SALA, batch = "destilador", timeoutTicks = 200)
    public static void redesYConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, 24);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.OAK_FENCE);
        mira(h, p, a);
        lleva(p, Items.FEATHER, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        p.getInventory().setItem(20, new ItemStack(Items.FEATHER));
        lleva(p, Items.STRING, 2);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(j.lugares.de(2).size() == 1 && hay(p, Items.STRING) == 0 && hay(p, Items.FEATHER) == 0, "no quedó tendida");
        Lugar l = j.lugares.de(2).get(0);
        j.avisa(Hecho.AMANECE, 1, null);
        h.assertTrue(j.lugares.de(2).get(0).dato() == 0, "recién tendida y ya lista");
        j.lugares.pone(new Lugar(l.pos(), l.mundo(), l.tipo(), 0, l.hora() - 100));
        j.avisa(Hecho.LLUEVE, 1, null);
        h.assertTrue(j.lugares.de(2).get(0).dato() == 1, "con lluvia no llegó");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue("estruja".equals(j.receta()), "no empezó a estrujar: " + j.receta());
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(33, () -> {
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(!j.trabaja() && (j.vivo.propio(0) >> 4 & 15) >= 2 && j.lugares.de(2).isEmpty(), "no salió niebla: " + j.vivo.propio(0));
            h.setBlock(a, Blocks.MUD);
            mira(h, p, a);
            h.assertTrue(conjuro(p, 1, 0) && h.getBlockState(a).is(Blocks.DIRT), "Decantar no separó el barro");
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
            h.assertTrue(conjuro(p, 1, 0) && !p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.REGENERATION), "no separó el mal");
            Mob q = enemigo(h, 8, 8, 100);
            h.assertTrue(conjuro(p, 0, 1), "Niebla con hambre no salió");
            h.runAfterDelay(45, () -> { h.assertTrue(q.getHealth() <= 100 - 3 * j.n("hambre", 2) + .01F, "no mordió tres veces: " + q.getHealth()); fin(h, p); });
        });
    }

    /** Cambiar de dimensión con la nube afuera no la deja muda para siempre. */
    @GameTest(template = SALA, batch = "destilador", timeoutTicks = 200)
    public static void despuesDeMudarseMastica(GameTestHelper h) {
        ServerPlayer p = con(h, 24);
        p.setYRot(180);
        p.setXRot(-60);
        h.assertTrue(Vivas.de(p).clase.alAire(Vivas.de(p)), "no la soltó");
        p.teleportTo(p.server.getLevel(net.minecraft.world.level.Level.NETHER), 40.5, 101, 40.5, 0, 0);
        h.runAfterDelay(5, () -> pone(h, p, 6, 6));
        h.runAfterDelay(60, () -> {
            Mob q = enemigo(h, 6, 9, 100);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.USA);
            h.runAfterDelay(20, () -> { h.assertTrue(q.getHealth() < 100, "dejó de masticar"); fin(h, p); });
        });
    }
}
