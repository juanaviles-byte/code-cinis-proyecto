// PARA: nigromante_de_escoria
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class NigromanteHumo {
    private static ItemStack gastada(Item i) {
        ItemStack s = new ItemStack(i);
        s.setDamageValue(s.getMaxDamage() - 5);
        return s;
    }

    private static void apano(Portador j, int a, int b, int usos) { j.vivo.propio(0, a | b << 4 | usos << 16); }

    /** Exprimir gasta lo gastado, y nunca lo encantado, lo que tiene nombre ni lo bueno. */
    @GameTest(template = SALA, batch = "nigromante", timeoutTicks = 300)
    public static void exprimeSoloLoGastado(GameTestHelper h) {
        ServerPlayer p = con(h, 20);
        ItemStack encantada = gastada(Items.IRON_SWORD), conNombre = gastada(Items.IRON_SWORD);
        encantada.enchant(Enchantments.SHARPNESS, 1);
        conNombre.setHoverName(Component.literal("la primera"));
        p.getInventory().setItem(20, encantada);
        p.getInventory().setItem(21, conNombre);
        p.getInventory().setItem(22, new ItemStack(Items.IRON_SWORD));
        Mob q = enemigo(h, 6, 8, 100), otro = enemigo(h, 6, 9, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.GOLPE);
        h.runAfterDelay(9, () -> {
            Vivas.pide(p, Accion.ESPECIAL);
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(hay(p, Items.IRON_SWORD) == 3, "se llevó una que no debía");
            p.getInventory().setItem(23, gastada(Items.IRON_SWORD));
        });
        h.runAfterDelay(20, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(29, () -> { Vivas.pide(p, Accion.ESPECIAL); p.setShiftKeyDown(true); Vivas.pide(p, Accion.SUELTA); p.setShiftKeyDown(false); h.assertTrue(hay(p, Items.IRON_SWORD) == 4, "se arrepintió y la gastó igual"); });
        h.runAfterDelay(170, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(182, () -> {
            float a = q.getHealth(), b = otro.getHealth();
            Vivas.pide(p, Accion.ESPECIAL);
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(hay(p, Items.IRON_SWORD) == 3 && p.getInventory().getItem(23).isEmpty(), "no gastó la gastada");
            h.assertTrue(q.getHealth() < a && otro.getHealth() < b, "la espada no cortó en línea");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "nigromante", timeoutTicks = 300)
    public static void elApanoTrabajaYSeGasta(GameTestHelper h) {
        ServerPlayer p = con(h, 20);
        Portador j = Vivas.de(p);
        apano(j, 5, 1, 2);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q.getEyePosition());
        for (int i = 0; i < 6; i++) h.runAfterDelay(1 + 14 * i, () -> { mira(p, q.getEyePosition()); Vivas.pide(p, Accion.GOLPE); });
        h.runAfterDelay(36, () -> {
            h.assertTrue(q.isOnFire() && j.vivo.propio(0) >> 16 == 1, "al tercer golpe el apaño no trabajó: usos " + (j.vivo.propio(0) >> 16));
            Vivas.pide(p, Accion.ORDENA);
            h.assertTrue(j.vivo.modo() == 1, "no se dio vuelta");
        });
        h.runAfterDelay(80, () -> { h.assertTrue(j.vivo.propio(0) == 0 && j.vivo.modo() == 0, "no se desarmó"); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "nigromante", timeoutTicks = 300)
    public static void urnaAstillasYJuntan(GameTestHelper h) {
        ServerPlayer p = con(h, 20);
        Portador j = Vivas.de(p);
        Mob q = enemigo(h, 6, 9, 100);
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.assertTrue(Estados.de(q) == null, "tiró la urna vacía");
        guarda(p, Items.BONE, 4);
        p.setXRot(-85);
        p.setYRot(180);
        q.teleportTo(q.getX(), q.getY(), q.getZ());
        for (int i = 0; i < 4; i++) j.clase.alAire(j);
        h.assertTrue(j.vivo.propio(1) == 4 && hay(p, Items.BONE) == 0, "la urna tiene " + j.vivo.propio(1));
        mira(p, q.getEyePosition());
        Vivas.pide(p, Accion.USA);
        h.runAfterDelay(8, () -> {
            h.assertTrue(Estados.de(q) == Estado.IMPREGNADO && q.getHealth() < 100 && j.vivo.propio(1) == 0, "la urna no lo cubrió");
            float a = q.getHealth();
            q.invulnerableTime = 0;
            h.assertTrue(conjuro(p, 0, 1) && q.getHealth() < a, "Astillas no lo hirió");
            float b = q.getHealth();
            q.invulnerableTime = 0;
            q.teleportTo(q.getX(), q.getY(), p.getZ() - 4);
            conjuro(p, 0, 1);
            h.assertTrue(q.getHealth() == b, "Astillas alcanzó a uno por detrás");
            q.teleportTo(q.getX(), q.getY(), p.getZ() + 3);
            apano(j, 3, 0, 5);
            p.setHealth(5);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(q), 1);
            h.assertTrue(p.hasEffect(MobEffects.ABSORPTION), "con poca vida no se juntaron");
            fin(h, p);
        });
    }

    /** Tiende el puente, no se puede llevar, y se va solo. */
    @GameTest(template = SALA, batch = "nigromante", timeoutTicks = 400)
    public static void puente(GameTestHelper h) {
        ServerPlayer p = con(h, 20);
        // Una fila de apoyo, y después nada: arriba, donde no hay piso.
        h.setBlock(new BlockPos(6, PISO + 2, 4), Blocks.STONE);
        var v = h.absolutePos(new BlockPos(6, PISO + 3, 4));
        p.teleportTo(h.getLevel(), v.getX() + .5, v.getY(), v.getZ() + .5, 0, 0);
        h.assertTrue(conjuro(p, 1, 0), "no se tendió");
        BlockPos b = h.absolutePos(new BlockPos(6, PISO + 2, 6));
        h.runAfterDelay(14, () -> {
            var s = h.getLevel().getBlockState(b);
            h.assertTrue(s.getBlock().getDescriptionId().endsWith("puente_de_hueso") && s.getDestroySpeed(h.getLevel(), b) < 0, "ahí hay " + s);
        });
        h.runAfterDelay(210, () -> { h.assertTrue(h.getLevel().getBlockState(b).isAir(), "no se fue"); fin(h, p); });
    }

    @GameTest(template = SALA, batch = "nigromante", timeoutTicks = 400)
    public static void desarmaYAmarra(GameTestHelper h) {
        ServerPlayer p = con(h, 20);
        Portador j = Vivas.de(p);
        BlockPos a = new BlockPos(6, PISO, 8);
        h.setBlock(a, Blocks.STONE);
        mira(h, p, a);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gastada(Items.WOODEN_HOE));
        p.setShiftKeyDown(true);
        Vivas.pide(p, Accion.USA);
        p.setShiftKeyDown(false);
        h.assertTrue(j.trabaja(), "no empezó");
        for (int i = 0; i < 3; i++) h.runAfterDelay(14 * (i + 1), () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(150, () -> {
            h.assertTrue(j.paso() == 3, "va en el paso " + j.paso());
            p.getInventory().setItem(20, p.getMainHandItem().copy());
            lleva(p, Items.STRING, 1);
            Vivas.pide(p, Accion.USA);
            p.getInventory().setItem(21, new ItemStack(Items.STRING));
            lleva(p, Items.BONE, 1);
            Vivas.pide(p, Accion.USA);
            Vivas.pide(p, Accion.GOLPE);
        });
        h.runAfterDelay(180, () -> {
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(!j.trabaja() && j.vivo.recuerda(Hecho.HACE) == 1 && j.vivo.modo() == 6, "no quedó amarrado: " + j.vivo.modo());
            h.assertTrue(hay(p, Items.WOODEN_HOE) == 0 && hay(p, Items.STRING) == 0 && hay(p, Items.BONE) == 0, "sobró algo");
            fin(h, p);
        });
    }
}
