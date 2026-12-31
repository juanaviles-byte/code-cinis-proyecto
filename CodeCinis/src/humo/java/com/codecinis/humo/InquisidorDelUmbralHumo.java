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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class InquisidorDelUmbralHumo {
    private static final int N = 12;

    /** Uno que no engaña, o uno que sí: depende de su número, siempre igual. */
    private static Mob que(GameTestHelper h, ServerPlayer p, boolean engana, double z) {
        for (int i = 0; i < 200; i++) {
            Mob q = enemigo(h, 6, z, 200, p);
            if ((Math.floorMod(q.getUUID().hashCode() * 31 + 7, 5) == 0) == engana) { firme(q, 1); return q; }
            q.discard();
        }
        throw new IllegalStateException("ninguno sirvió");
    }

    @GameTest(template = SALA, batch = "inquisidor_a", timeoutTicks = 200)
    public static void inquisidorVaYVuelve(GameTestHelper h) { vaYVuelve(h, N); }

    private static void alumbra(GameTestHelper h, ServerPlayer p, int desde, int ticks) {
        h.runAfterDelay(desde, () -> Vivas.pide(p, Accion.GOLPE));
        h.runAfterDelay(desde + 9, () -> Vivas.pide(p, Accion.ESPECIAL));
        for (int t = 5; t <= ticks; t += 5) h.runAfterDelay(desde + 9 + t, () -> Vivas.pide(p, Accion.SOSTIENE));
        h.runAfterDelay(desde + 10 + ticks, () -> Vivas.pide(p, Accion.SUELTA));
    }

    @GameTest(template = SALA, batch = "inquisidor_b", timeoutTicks = 300)
    public static void inquisidorJuntaTresYAcusa(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 4);
        Mob q = que(h, p, false, 10);
        mira(p, q);
        h.runAfterDelay(3, () -> { usa(p); h.assertTrue(q.getHealth() == 200, "acusó sin pruebas"); });
        alumbra(h, p, 10, 45);
        h.runAfterDelay(70, () -> {
            h.assertTrue(Vivas.de(p).vivo.animo() == 2, "no se convenció con tres pruebas: " + Vivas.de(p).vivo.animo());
            usa(p);
            perdio(h, q, 200, 3 * n(p, "acusa", 5), "tres pruebas");
            h.assertTrue(Estados.de(q) == Estado.SENALADO && Vivas.de(p).vivo.recuerda(Hecho.PROPIO_B) == 1, "no lo señaló, o no lo cuenta");
            System.out.printf("DICE inquisidor: revisión de un segundo %.2f µs%n", segundo(p));
            fin(h, p);
        });
    }

    /** Con una sola prueba, el que engaña lo avergüenza. */
    @GameTest(template = SALA, batch = "inquisidor_c", timeoutTicks = 300)
    public static void inquisidorSeEquivoca(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        pone(h, p, 6, 4);
        Mob q = que(h, p, true, 10);
        mira(p, q);
        alumbra(h, p, 5, 12);
        h.runAfterDelay(35, () -> {
            usa(p);
            h.assertTrue(q.getHealth() == 200 && Vivas.de(p).vivo.animo() == 3, "no se equivocó: " + q.getHealth() + " ánimo " + Vivas.de(p).vivo.animo());
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "inquisidor_d", timeoutTicks = 300)
    public static void inquisidorConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 9, 9, 100, p);
        q.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 2000));
        mira(p, q);
        h.runAfterDelay(10, () -> {
            lanza(p, 0);
            h.assertTrue(!q.hasEffect(MobEffects.INVISIBILITY) && q.hasEffect(MobEffects.GLOWING), "no lo mostró");
        });
        for (int i = 0; i < 4; i++) { int k = i; h.runAfterDelay(20 + i * 22, () -> pone(h, p, 3 + k * 2, 6)); }
        h.runAfterDelay(110, () -> {
            q.removeAllEffects();
            q.setPos(punto(h, 5, PISO, 6));
            lanza(p, 1);
            h.assertTrue(q.hasEffect(MobEffects.GLOWING), "no mostró al que pisa su rastro");
            fin(h, p);
        });
    }

    /** Papel, carbón, frotar de lado a lado y un golpe: el muro contesta. */
    @GameTest(template = SALA, batch = "inquisidor_e", timeoutTicks = 400)
    public static void inquisidorCalca(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos muro = new BlockPos(6, PISO + 1, 8);
        for (int z = 8; z <= 9; z++) h.setBlock(new BlockPos(6, PISO + 1, z), Blocks.STONE);
        BlockPos a = h.absolutePos(muro);
        barra(p, new ItemStack(Items.PAPER, 2), new ItemStack(Items.COAL, 1));
        h.runAfterDelay(5, () -> { mira(h, p, muro); p.setShiftKeyDown(true); usa(p); p.setShiftKeyDown(false); p.getInventory().selected = 1; usa(p); golpe(p); });
        double[][] van = {{2, 13}, {13, 12}, {3, 8}, {13, 5}, {2, 2}};
        // La cara norte, vista de frente: la derecha es el oeste.
        for (int i = 0; i < van.length; i++) {
            double[] v = van[i];
            for (int r = 0; r < 4; r++) h.runAfterDelay(20 + i * 12 + r * 3, () -> mira(p, new Vec3(a.getX() + 1 - v[0] / 16, a.getY() + v[1] / 16, a.getZ())));
        }
        h.runAfterDelay(85, () -> Vivas.pide(p, Accion.SUELTA));
        h.runAfterDelay(90, () -> { mira(h, p, muro); golpe(p); });
        h.runAfterDelay(95, () -> {
            h.assertTrue(Vivas.de(p).vivo.recuerda(Hecho.HACE) == 1 && hay(p, Items.PAPER) == 2 && hay(p, Items.COAL) == 0, "no calcó: paso " + Vivas.de(p).paso() + ", papel " + hay(p, Items.PAPER) + ", carbón " + hay(p, Items.COAL));
            ItemStack s = p.getInventory().items.stream().filter(x -> x.is(Items.PAPER) && x.hasTag()).findFirst().orElse(ItemStack.EMPTY);
            System.out.println("DICE inquisidor: el calco dice " + s.getTag());
            h.assertTrue(!s.isEmpty(), "el calco no dice nada");
            fin(h, p);
        });
    }

    @GameTest(template = SALA, batch = "inquisidor_f", timeoutTicks = 200)
    public static void inquisidorCasoYTrampas(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.setBlock(new BlockPos(6, PISO, 8), Blocks.STONE);
        h.setBlock(new BlockPos(7, PISO, 9), Blocks.TRAPPED_CHEST);
        mira(h, p, new BlockPos(6, PISO, 8));
        usa(p);
        for (int i = 0; i < 3; i++) Vivas.de(p).avisa(Hecho.HACE, 2, "calco");
        h.assertTrue(Vivas.de(p).vivo.propio(0) == 1, "tres calcos no hicieron un caso");
        Mob q = que(h, p, true, 6);
        q.setPos(punto(h, 9, PISO, 6));
        h.runAfterDelay(25, () -> {
            mira(p, q);
            usa(p);
            perdio(h, q, 200, 3 * n(p, "acusa", 5), "el caso");
            h.assertTrue(Vivas.de(p).vivo.propio(0) == 0, "el caso no se gastó");
            fin(h, p);
        });
    }
}
