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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class ElementosHumo {
    private static final int N = 4;
    private static void piso(GameTestHelper h, int x, int z, Block b) { h.setBlock(new BlockPos(x, PISO - 1, z), b); }

    @GameTest(template = "sima", batch = "elementos", timeoutTicks = 200)
    public static void elementosPegaConLoQuePisa(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, 6, 6, Blocks.SNOW_BLOCK);
        Mob q = enemigo(h, 6, 8, 200);
        mira(p, q);
        golpe(p);
        h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !q.isOnFire(), "la nieve no frenó");
        h.runAfterDelay(13, () -> { piso(h, 6, 6, Blocks.MAGMA_BLOCK); golpe(p); h.assertTrue(q.isOnFire(), "el magma no quemó"); q.clearFire(); });
        h.runAfterDelay(26, () -> golpe(p));
        float[] v = new float[1];
        h.runAfterDelay(39, () -> { q.clearFire(); v[0] = q.getHealth(); golpe(p); });
        h.runAfterDelay(40, () -> { igual(h, v[0] - q.getHealth(), j(p).n("golpe", 6) * .6F, "el suelo cansado"); fin(h, p); });
    }

    /** El mismo par, al revés, sale distinto. */
    @GameTest(template = "sima", batch = "elementos", timeoutTicks = 200)
    public static void elementosElOrdenImporta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, 6, 6, Blocks.COPPER_BLOCK);
        Mob q = enemigo(h, 6, 10, 200), r = enemigo(h, 8, 10, 200);
        mira(p, q);
        usa(p);
        h.assertTrue(q.getHealth() == 200, "chocó sin impregnar");
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        float[] v = new float[2];
        h.runAfterDelay(20, () -> {
            h.assertTrue(Estados.de(q) == Estado.IMPREGNADO, "no quedó impregnado");
            piso(h, 6, 6, Blocks.STONE);
            v[0] = q.getHealth(); v[1] = r.getHealth();
            mira(p, q);
            usa(p);
            // Chispa y después guijarro: imán, hiere a los dos.
            h.assertTrue(q.getHealth() < v[0] && r.getHealth() < v[1], "el imán no juntó a los dos");
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no lo cuenta");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "elementos", timeoutTicks = 200)
    public static void elementosElOlvidadoSeOfende(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.ICE);
        mira(p, Vec3.atCenterOf(h.absolutePos(b)));
        usa(p);
        Mob q = enemigo(h, 8, 6, 1000);
        mira(p, q);
        golpe(p);
        h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "la fuente que tocó no salió en el golpe");
        j(p).vivo.necesita(100);
        h.assertTrue(Boton.ORDENA.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "no ofrece darle turno al ofendido");
        ordena(p);
        h.assertTrue(j(p).vivo.animo() == 0, "darle turno no lo calmó: " + j(p).vivo.necesidad());
        fin(h, p);
    }

    @GameTest(template = "sima", batch = "elementos", timeoutTicks = 300)
    public static void elementosAbreAcequias(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos ped = new BlockPos(6, PISO, 8), a = new BlockPos(3, PISO, 6), c = new BlockPos(9, PISO, 6);
        h.setBlock(ped, CodeCinis.PEDESTAL.get());
        h.setBlock(a, Blocks.PACKED_ICE);
        h.setBlock(c, Blocks.MAGMA_BLOCK);
        Vec3 vp = Vec3.atCenterOf(h.absolutePos(ped)), va = Vec3.atCenterOf(h.absolutePos(a)), vc = Vec3.atCenterOf(h.absolutePos(c));
        mira(p, vp);
        usaAgachado(p);
        h.assertTrue(j(p).trabaja(), "no empezó");
        Runnable[] pasos = {() -> { mira(p, va); usa(p); }, () -> { mira(p, vp); usa(p); }, () -> { mira(p, vc); usa(p); }, () -> { mira(p, vp); usa(p); }, () -> golpe(p)};
        for (int i = 0; i < pasos.length; i++) h.runAfterDelay(5 + 6 * i, pasos[i]);
        h.runAfterDelay(40, () -> {
            Item piedra = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", "piedra_de_encuentro"));
            h.assertTrue(hay(p, piedra) == 1, "no salió la piedra");
            ItemStack s = p.getInventory().items.stream().filter(x -> x.is(piedra)).findFirst().get().copy();
            h.assertTrue(s.getTag().getInt("a") == 1 && s.getTag().getInt("b") == 0, "guardó otro orden: " + s.getTag());
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            Mob q = enemigo(h, 6, 4, 100);
            mira(p, q);
            usa(p);
            h.assertTrue(q.getHealth() < 95 && hay(p, piedra) == 0, "la piedra no salió: " + q.getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "elementos", timeoutTicks = 200)
    public static void elementosSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 808) && pagina(p, 809), "no tiene sus páginas");
        piso(h, 6, 10, Blocks.SNOW_BLOCK);
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Contagio no salió");
        igual(h, q.getHealth(), 94, "Contagio");
        h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && Estados.de(q) == Estado.IMPREGNADO, "no tomó la nieve que pisa");
        q.discard();
        piso(h, 6, 11, Blocks.SNOW_BLOCK);
        mira(p, punto(h, 6.5, PISO, 11.5));
        h.assertTrue(conjuro(p, 1, 1), "Cambio de suelo no salió");
        Mob r = enemigo(h, 6, 8, 100);
        mira(p, r);
        golpe(p);
        h.assertTrue(r.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "su suelo no cambió a nieve");
        fin(h, p);
    }
}
