// PARA: artillero_de_forja
package com.codecinis.humo;

import static com.codecinis.humo.Banco.*;

import com.codecinis.CodeCinis;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ArtilleroHumo {
    /** De cerca pega más, y el que retrocede es él. */
    @GameTest(template = SALA, batch = "artillero", timeoutTicks = 300)
    public static void deCercaPegaMasYLoBota(GameTestHelper h) {
        ServerPlayer p = con(h, 21);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q.getEyePosition());
        p.setDeltaMovement(0, 0, 0);
        Vivas.pide(p, Accion.GOLPE);
        float cerca = 100 - q.getHealth();
        h.assertTrue(cerca > 0 && p.getDeltaMovement().z < -.3, "no lo botó: " + p.getDeltaMovement());
        h.runAfterDelay(25, () -> {
            pone(h, p, 6, 1);
            q.teleportTo(q.getX(), q.getY(), p.getZ() + 7);
            q.setHealth(100);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.GOLPE);
            float lejos = 100 - q.getHealth();
            h.assertTrue(lejos > 0 && lejos < cerca * .7F, "de cerca " + cerca + ", de lejos " + lejos);
            Vivas.de(p).vivo.necesita(100);
            h.assertTrue(Vivas.de(p).vivo.animo() == 3, "con toda la mugre no se atora");
            Vivas.pide(p, Accion.CAMBIA);
            for (int i = 0; i < 1; i++) Vivas.de(p).clase.alAire(Vivas.de(p));
            h.assertTrue(Vivas.de(p).vivo.necesidad() < 70, "limpiarlo no sirvió");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "artillero", timeoutTicks = 300)
    public static void presionYCapsula(GameTestHelper h) {
        ServerPlayer p = con(h, 21);
        Mob q = enemigo(h, 6, 10, 200);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> Vivas.pide(p, Accion.ESPECIAL));
        for (int t = 14; t < 40; t += 5) h.runAfterDelay(t, () -> Vivas.pide(p, Accion.SOSTIENE));
        h.runAfterDelay(41, () -> {
            float a = q.getHealth();
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(q.getHealth() < a && Estados.de(q) == Estado.QUEBRADO, "a presión llena no lo quebró");
            q.setHealth(200);
            pone(h, p, 6, 6);
            mira(p, q.getEyePosition());
            Vivas.pide(p, Accion.USA);
            h.assertTrue(campo(Vivas.de(p).suyo, "clavada") == q && q.getHealth() == 200, "no quedó clavada, o reventó antes");
        });
        h.runAfterDelay(110, () -> { h.assertTrue(q.getHealth() < 195 && campo(Vivas.de(p).suyo, "clavada") == null, "la mecha no llegó: " + q.getHealth()); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "artillero", timeoutTicks = 300)
    public static void armaUnaCapsula(GameTestHelper h) {
        ServerPlayer p = con(h, 21);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, CodeCinis.PEDESTAL.get());
        mira(h, p, a);
        lleva(p, Items.PAPER, 1);
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja(), "no empezó");
        p.getInventory().setItem(20, new ItemStack(Items.PAPER));
        lleva(p, Items.SAND, 1);
        Vivas.pide(p, Accion.USA);
        Vivas.pide(p, Accion.USA);
        h.assertTrue(((java.util.List<?>) campo(j.suyo, "arma")).size() == 1, "echó arena que no tenía");
        p.getInventory().setItem(21, new ItemStack(Items.SAND));
        lleva(p, Items.GUNPOWDER, 1);
        Vivas.pide(p, Accion.USA);
        for (int i = 0; i < 4; i++) Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(15, () -> {
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(!j.trabaja() && j.vivo.recuerda(Hecho.HACE) == 1, "no cerró: paso " + j.paso());
            h.assertTrue(hay(p, Items.PAPER) == 0 && hay(p, Items.SAND) == 0 && hay(p, Items.GUNPOWDER) == 0, "sobró algo");
            int v = j.vivo.propio(0);
            h.assertTrue(j.vivo.propio(1) == 1 || (v & 0xFFF) == (3 | 1 << 3) && (v >> 12 & 15) == 6, "la cápsula quedó en " + Integer.toHexString(v));
            fin(h, p);
        });
    }

    /** Se abre, no se pierde lo que había, no encierra a nadie y se cierra solo. */
    @GameTest(template = SALA, batch = "artillero", timeoutTicks = 500)
    public static void boquete(GameTestHelper h) {
        ServerPlayer p = con(h, 21);
        BlockPos a = new BlockPos(6, PISO, 8), b = a.above();
        h.setBlock(a, Blocks.STONE_BRICKS);
        h.setBlock(b, Blocks.OAK_PLANKS);
        mira(h, p, b);
        h.assertTrue(conjuro(p, 1, 0), "no se abrió");
        // El agua al lado no se lleva lo guardado.
        h.setBlock(a.east(), Blocks.WATER);
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getBlockState(a).getCollisionShape(h.getLevel(), h.absolutePos(a)).isEmpty() && h.getBlockState(b).getCollisionShape(h.getLevel(), h.absolutePos(b)).isEmpty(), "no quedó paso");
            pone(h, p, 6, 8);
        });
        h.runAfterDelay(100, () -> h.setBlock(a.east(), Blocks.AIR));
        h.runAfterDelay(190, () -> {
            h.assertTrue(!h.getBlockState(a).is(Blocks.STONE_BRICKS), "se cerró con alguien adentro");
            pone(h, p, 6, 5);
        });
        h.runAfterDelay(215, () -> {
            h.assertBlockPresent(Blocks.STONE_BRICKS, a);
            h.assertBlockPresent(Blocks.OAK_PLANKS, b);
            h.setBlock(b, Blocks.CHEST);
            mira(h, p, b);
            h.assertTrue(!conjuro(p, 1, 0), "abrió un cofre");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "artillero", timeoutTicks = 300)
    public static void reboteYPorfiada(GameTestHelper h) {
        ServerPlayer p = con(h, 21);
        Mob q = enemigo(h, 6, 9, 100), otro = enemigo(h, 9, 9, 100);
        mira(p, q.getEyePosition());
        h.assertTrue(conjuro(p, 0, 1) && q.getHealth() < 100, "Rebote no salió");
        h.runAfterDelay(8, () -> {
            h.assertTrue(otro.getHealth() < 100, "no rebotó en el segundo");
            q.discard();
            otro.discard();
            Portador j = Vivas.de(p);
            j.vivo.propio(1, 1);
            mira(p, h.absolutePos(new BlockPos(6, PISO - 1, 8)).getCenter().add(0, .5, 0));
            Vivas.pide(p, Accion.USA);
            h.assertTrue(campo(j.suyo, "mina") != null && j.vivo.propio(1) == 0, "no quedó en el suelo");
            com.codecinis.soberano.ClaseDePrueba.cambia(p, 42);
            com.codecinis.soberano.ClaseDePrueba.cambia(p, 21);
            h.assertTrue(Vivas.de(p).vivo.propio(1) == 1, "al cambiar de clase se perdió la porfiada");
            Vivas.pide(p, Accion.USA);
        });
        Mob[] z = {null};
        h.runAfterDelay(20, () -> z[0] = enemigo(h, 6, 8, 100));
        h.runAfterDelay(45, () -> { h.assertTrue(z[0].getHealth() < 100, "la pisó y no reventó"); fin(h, p); });
    }
}
