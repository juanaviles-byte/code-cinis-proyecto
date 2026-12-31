// PARA: boticario_del_alba
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.CodeCinis;
import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class BoticarioHumo {
    /** Se quita su veneno y se lo devuelve a un creeper. */
    @GameTest(template = SALA, batch = "boticario", timeoutTicks = 200)
    public static void seQuitaElMalYLoDevuelve(GameTestHelper h) {
        ServerPlayer p = con(h, 22);
        Portador j = Vivas.de(p);
        Mob q = enemigo(h, EntityType.CREEPER, 6, 9, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.assertTrue(q.getHealth() == 100, "devolvió un mal que no tiene");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
        p.setYRot(180);
        p.setXRot(-60);
        h.assertTrue(j.clase.alAire(j), "no se lo respiró");
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && (j.vivo.propio(0) & 7) == 1 && j.vivo.modo() == 0, "quedó " + j.vivo.propio(0));
        h.assertTrue(j.vivo.recuerda(Hecho.PROPIO_A) == 0, "curarse a sí mismo cuenta como curar a otro");
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.runAfterDelay(10, () -> { h.assertTrue(q.hasEffect(MobEffects.POISON) && q.getHealth() < 100 && j.vivo.propio(0) == 0, "no se lo devolvió"); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "boticario", timeoutTicks = 200)
    public static void curaYElHumoBusca(GameTestHelper h) {
        ServerPlayer p = con(h, 22);
        Portador j = Vivas.de(p);
        Cow v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        v.setHealth(2);
        mira(p, v.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.assertTrue(v.getHealth() == 7 && (j.vivo.propio(0) >> 3 & 7) == 1 && j.vivo.recuerda(Hecho.PROPIO_A) == 1, "la vaca quedó en " + v.getHealth());
        v.setHealth(3);
        p.setYRot(180);
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> { Vivas.pide(p, Accion.ESPECIAL); h.assertTrue(campo(j.suyo, "paciente") == v, "el humo no la encontró"); });
        for (int t = 14; t < 50; t += 5) h.runAfterDelay(t, () -> Vivas.pide(p, Accion.SOSTIENE));
        h.runAfterDelay(55, () -> {
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(v.getHealth() >= 9, "mientras mantiene no la sana: " + v.getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "boticario", timeoutTicks = 200)
    public static void conjuros(GameTestHelper h) {
        ServerPlayer p = con(h, 22);
        h.assertTrue(!conjuro(p, 0, 1), "Vapor manso salió con todos sanos");
        Cow v = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        v.setHealth(3);
        v.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
        Mob q = enemigo(h, 8, 8, 50);
        q.setHealth(20);
        h.assertTrue(conjuro(p, 1, 1) && v.hasEffect(MobEffects.GLOWING) && !q.hasEffect(MobEffects.GLOWING), "Sahumerio no mostró a la enferma");
        h.assertTrue(conjuro(p, 0, 1) && !v.hasEffect(MobEffects.POISON) && v.getHealth() == 8 && q.getHealth() == 20, "Vapor manso dejó a la vaca en " + v.getHealth() + " y al enemigo en " + q.getHealth());
        fin(h, p);
    }

    /** Cuelga, seca, muele y usa. Con la hierba verde no gasta nada. */
    @GameTest(template = SALA, batch = "boticario", timeoutTicks = 300)
    public static void cuelgaSecaYMuele(GameTestHelper h) {
        ServerPlayer p = con(h, 22);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.OAK_LOG);
        mira(h, p, a);
        lleva(p, Items.POPPY, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        p.getInventory().setItem(20, new ItemStack(Items.POPPY));
        lleva(p, Items.STRING, 1);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(!j.trabaja() && (j.vivo.propio(2) & 7) == 1 && (j.vivo.propio(2) & 8) == 0, "no quedó colgada: " + j.vivo.propio(2));
        h.assertTrue(hay(p, Items.POPPY) == 0 && hay(p, Items.STRING) == 0, "sobró algo");
        j.avisa(Hecho.AMANECE, 1, null);
        h.assertTrue((j.vivo.propio(2) & 8) != 0, "no secó al amanecer");
        h.setBlock(a, CodeCinis.PEDESTAL.get());
        mira(h, p, a);
        lleva(p, Items.BOWL, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja() && "muele".equals(j.receta()), "no empezó a moler");
        // El trazo con la mirada lo prueba la base. Aquí, lo que sale.
        com.codecinis.core.viva.Receta r = receta("muele");
        j.clase.sale(j, r, 2, new ItemStack(Items.BOWL));
        h.assertTrue(j.vivo.propio(1) == (1 | 3 << 3) && j.vivo.propio(2) == 0, "el sahumerio quedó en " + j.vivo.propio(1));
        p.setHealth(4);
        p.setXRot(-80);
        Vivas.pide(p, Accion.ORDENA);
        h.assertTrue(p.getHealth() == 16 && j.vivo.propio(1) >> 3 == 2, "era justo para su mal y quedó en " + p.getHealth());
        fin(h, p);
    }

    private static com.codecinis.core.viva.Receta receta(String nombre) {
        try (var en = new java.io.InputStreamReader(CodeCinis.class.getResourceAsStream("/data/codecinis/oficios/boticario_del_alba.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            for (var r : com.codecinis.core.viva.Receta.lee(en)) if (r.nombre.equals(nombre)) return r;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return null;
    }
}
