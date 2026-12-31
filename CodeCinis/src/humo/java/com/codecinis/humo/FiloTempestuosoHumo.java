package com.codecinis.humo;

import static com.codecinis.humo.AyudaHibridasA.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.Vivas.Accion;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class FiloTempestuosoHumo {
    private static final int N = 13;

    /** Cuando la hora llegue a ese punto de la vuelta de veinte: 0 es el latido, 10 es entre dos. */
    private static void en(GameTestHelper h, ServerPlayer p, int punto, Runnable que) {
        int falta = Math.floorMod(punto - (int) (Vivas.de(p).ahora() % 20), 20);
        h.runAfterDelay(falta == 0 ? 20 : falta, que);
    }

    @GameTest(template = SALA, batch = "filo_a", timeoutTicks = 200)
    public static void filoVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    /** A destiempo pega menos y no carga; en el latido carga; L2 suelta todo. Sin carga, no se puede. */
    @GameTest(template = SALA, batch = "filo_b", timeoutTicks = 300)
    public static void filoCargaYDescarga(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 300, p);
        firme(q, 1);
        mira(p, q);
        en(h, p, 10, () -> {
            golpe(p);
            perdio(h, q, 300, n(p, "golpe", 6) * .75F, "a destiempo");
            usa(p);
            h.assertTrue(Estados.de(q) == null, "descargó sin carga");
            float v = q.getHealth();
            h.runAfterDelay(30, () -> {
                golpe(p);
                perdio(h, q, v, n(p, "golpe", 6), "el primero a pulso");
                h.assertTrue(Vivas.de(p).vivo.animo() == 1, "no quedó al pulso");
                h.runAfterDelay(20, () -> {
                    golpe(p);
                    float w = q.getHealth();
                    usa(p);
                    perdio(h, q, w, 2 + 2 * n(p, "por_carga", 1.4F), "la descarga");
                    h.assertTrue(Estados.de(q) == Estado.QUEBRADO, "no lo quebró");
                    fin(h, p);
                });
            });
        });
    }

    /** Lo que no se suelta le pega a él, sin matarlo. */
    @GameTest(template = SALA, batch = "filo_c", timeoutTicks = 400)
    public static void filoLaCargaMuerde(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 300, p);
        firme(q, 1);
        mira(p, q);
        en(h, p, 0, () -> {
            for (int i = 0; i < 4; i++) h.runAfterDelay(1 + i * 20, () -> golpe(p));
            h.runAfterDelay(66, () -> h.assertTrue(p.getHealth() == p.getMaxHealth(), "lo mordió antes de tiempo"));
            h.runAfterDelay(170, () -> {
                h.assertTrue(p.getHealth() == p.getMaxHealth() - 2, "la carga le quitó " + (p.getMaxHealth() - p.getHealth()));
                System.out.printf("DICE filo: revisión de un segundo %.2f µs%n", segundo(p));
                fin(h, p);
            });
        });
    }

    /** Retener y soltar en el latido: en línea, y a los dos. */
    @GameTest(template = SALA, batch = "filo_d", timeoutTicks = 300)
    public static void filoSueltaEnLinea(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 2);
        Mob a = enemigo(h, 6, 6, 300, p), b = enemigo(h, 6, 9, 300, p);
        firme(a, 1);
        firme(b, 1);
        mira(p, a.getBoundingBox().getCenter().add(0, .5, 0));
        en(h, p, 5, () -> {
            Vivas.pide(p, Accion.GOLPE);
            h.runAfterDelay(9, () -> Vivas.pide(p, Accion.ESPECIAL));
            h.runAfterDelay(15, () -> {
                Vivas.pide(p, Accion.SUELTA);
                perdio(h, a, 300, n(p, "especial", 6), "el primero de la línea");
                perdio(h, b, 300, n(p, "especial", 6), "el segundo de la línea");
                fin(h, p);
            });
        });
    }

    /** El arco salta al que lleva metal y no al que no. Un bloque de hierro guarda la carga y la devuelve. */
    @GameTest(template = SALA, batch = "filo_e", timeoutTicks = 300)
    public static void filoConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 3);
        Mob a = enemigo(h, 6, 7, 100, p), b = enemigo(h, 8, 9, 100, p), c = enemigo(h, 4, 9, 100, p);
        b.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        mira(p, a);
        h.runAfterDelay(10, () -> {
            lanza(p, 0);
            h.assertTrue(a.getHealth() < 100 && b.getHealth() < 100 && c.getHealth() == 100, "saltó mal: " + a.getHealth() + " " + b.getHealth() + " " + c.getHealth());
            a.discard();
            b.discard();
            c.discard();
            h.setBlock(new BlockPos(6, PISO + 1, 6), Blocks.IRON_BLOCK);
            mira(h, p, new BlockPos(6, PISO + 1, 6));
        });
        h.runAfterDelay(30, () -> {
            lanza(p, 1);
            h.assertTrue(Vivas.de(p).lugares.de(1).size() == 1, "no guardó");
            usa(p);
            h.assertTrue(Vivas.de(p).lugares.de(1).isEmpty(), "no la devolvió");
            Mob q = enemigo(h, 8, 4, 100, p);
            mira(p, q);
            usa(p);
            h.assertTrue(q.getHealth() < 98, "la carga devuelta no sirvió: " + q.getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "filo_f", timeoutTicks = 400)
    public static void filoPesca(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.LIGHTNING_ROD);
        lleva(p, Items.COPPER_INGOT, 3);
        h.runAfterDelay(5, () -> { mira(h, p, b); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); });
        for (int i = 0; i < 3; i++) h.runAfterDelay(20 + i * 20, () -> golpe(p));
        h.runAfterDelay(80, () -> { usa(p); h.assertTrue(Vivas.de(p).paso() == 2, "picó antes de tiempo"); });
        h.runAfterDelay(130, () -> usa(p));
        h.runAfterDelay(140, () -> golpe(p));
        h.runAfterDelay(180, () -> {
            Vivas.pide(p, Accion.SUELTA);
            h.assertTrue(hay(p, Items.COPPER_INGOT) == 2 && Vivas.de(p).vivo.recuerda(Hecho.HACE) == 1, "no pescó: paso " + Vivas.de(p).paso() + ", cobre " + hay(p, Items.COPPER_INGOT));
            ItemStack s = p.getInventory().items.stream().filter(x -> x.is(Items.COPPER_INGOT) && x.hasTag()).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(!s.isEmpty(), "salió sin nada adentro");
            ItemStack nudo = s.copy();
            nudo.getTag().putInt("codecinis_nudo", 1);
            p.setItemInHand(InteractionHand.OFF_HAND, nudo);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Mob q = enemigo(h, 8, 6, 100, p);
            mira(p, q);
            golpe(p);
            h.assertTrue(Vivas.de(p).vivo.propio(1) != 0, "el nudo no despertó");
            fin(h, p);
        });
    }
}
