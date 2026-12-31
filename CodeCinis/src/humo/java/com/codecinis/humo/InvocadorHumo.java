package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import com.codecinis.viva.clases.invocador_de_materia.Cuerpo;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class InvocadorHumo {
    private static final int N = 7;

    private static List<Cuerpo> cuerpos(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(Cuerpo.class, new AABB(h.absolutePos(new BlockPos(-3, -2, -3)), h.absolutePos(new BlockPos(16, 12, 16))));
    }

    private static void piso(GameTestHelper h, Block b) {
        for (int x = 3; x <= 9; x++) for (int z = 4; z <= 11; z++) h.setBlock(new BlockPos(x, PISO - 1, z), b);
    }

    private static void clava(GameTestHelper h, ServerPlayer p, int x, int z) {
        mira(p, punto(h, x + .5, PISO, z + .5));
        usa(p);
    }

    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 200)
    public static void invocadorMuescaDelOtroLado(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q);
        golpe(p);
        float g = j(p).n("golpe", 5.5F);
        igual(h, q.getHealth(), 100 - g, "el toque");
        h.runAfterDelay(14, () -> { pone(h, p, 6, 10); mira(p, q); golpe(p); });
        h.runAfterDelay(15, () -> { igual(h, q.getHealth(), 100 - 2.6 * g, "del otro lado"); fin(h, p); });
    }

    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 200)
    public static void invocadorElSueloGolpeaYVuelve(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.OAK_PLANKS);
        Mob q = enemigo(h, 6, 11, 100);
        mira(p, q);
        h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "no ofrece el especial");
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(12, () -> h.assertTrue(cuerpos(h).size() == 1, "no salió el bloque: " + cuerpos(h).size()));
        h.runAfterDelay(32, () -> {
            igual(h, q.getHealth(), 100 - j(p).n("especial", 8), "el bloque");
            h.assertTrue(cuerpos(h).isEmpty(), "la copia no volvió a su hoyo");
            h.assertTrue(h.getBlockState(new BlockPos(6, PISO - 1, 11)).is(Blocks.OAK_PLANKS), "faltó el bloque de verdad");
            h.assertTrue(j(p).vivo.modo() >> 1 == 1, "la cuña no tomó la madera");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 400)
    public static void invocadorElConstructoCuidaYSeDerrumba(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.STONE);
        Mob[] q = new Mob[1];
        mira(p, punto(h, 6.5, PISO + 1, 12));
        ordena(p);
        clava(h, p, 6, 8);
        h.assertTrue(cuerpos(h).size() == 1, "no despertó: " + cuerpos(h).size());
        h.assertTrue(j(p).vivo.animo() == 1, "no quedó conforme");
        h.runAfterDelay(5, () -> q[0] = enemigo(h, 8, 9, 100));
        h.runAfterDelay(110, () -> {
            float v = q[0].getHealth();
            h.assertTrue(v < 96 && v > 75, "solo, en cinco segundos lo dejó en " + v);
            mira(p, q[0]);
            usa(p);
            h.assertTrue(Estados.de(q[0]) == Estado.DISTRAIDO, "no se le plantó delante");
        });
        float[] antes = new float[1];
        h.runAfterDelay(114, () -> { antes[0] = q[0].getHealth(); ordena(p); });
        h.runAfterDelay(116, () -> {
            h.assertTrue(antes[0] - q[0].getHealth() >= 7.9, "el derrumbe quitó " + (antes[0] - q[0].getHealth()));
            h.assertTrue(cuerpos(h).isEmpty(), "quedaron pedazos");
            fin(h, p);
        });
    }

    /** El metal espera; tres órdenes seguidas empacan a la piedra, y un toque la arregla. */
    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 400)
    public static void invocadorCadaGenioCumpleASuManera(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.IRON_BLOCK);
        clava(h, p, 6, 8);
        Mob q = enemigo(h, 7, 9, 200);
        h.runAfterDelay(80, () -> {
            igual(h, q.getHealth(), 200, "el metal peleó sin orden");
            mira(p, q);
            usa(p);
        });
        h.runAfterDelay(125, () -> {
            h.assertTrue(q.getHealth() < 194, "con la orden no pegó: " + q.getHealth());
            ordena(p);
            piso(h, Blocks.STONE);
        });
        h.runAfterDelay(170, () -> clava(h, p, 5, 8));
        for (int i = 0; i < 3; i++) h.runAfterDelay(172 + 17 * i, () -> { mira(p, q); usa(p); });
        h.runAfterDelay(208, () -> {
            h.assertTrue(j(p).vivo.animo() == 2, "no se empacó");
            golpe(p);
            h.assertTrue(j(p).vivo.animo() == 1, "un toque no la arregló");
            fin(h, p);
            h.assertTrue(cuerpos(h).isEmpty(), "al salir quedó el constructo");
        });
    }

    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 400)
    public static void invocadorTallaYLevanta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.OAK_LOG);
        Vec3 c = Vec3.atCenterOf(h.absolutePos(b));
        mira(p, c);
        mano(p, Items.FLINT, 1);
        h.assertTrue(Boton.OFICIO.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "el oficio no se ofrece");
        usaAgachado(p);
        for (int i = 0; i < 5; i++) h.runAfterDelay(12 * (i + 1), () -> golpe(p));
        h.runAfterDelay(64, () -> { p.getInventory().setItem(20, new ItemStack(Items.FLINT)); p.getInventory().setItem(0, ItemStack.EMPTY); p.getInventory().selected = 0; mano(p, Items.STONE_BRICKS, 1); });
        h.runAfterDelay(90, () -> usa(p));
        h.runAfterDelay(94, () -> golpe(p));
        h.runAfterDelay(100, () -> {
            Item cuna = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", "cuna_tallada"));
            h.assertTrue(cuna != Items.AIR && hay(p, cuna) == 1, "no salió la cuña");
            h.assertTrue(hay(p, Items.FLINT) == 0 && hay(p, Items.STONE_BRICKS) == 0, "no gastó lo justo");
            ItemStack s = ItemStack.EMPTY;
            for (ItemStack x : p.getInventory().items) if (x.is(cuna)) s = x;
            String t = s.getTag().toString();
            h.assertTrue(t.contains("oak_log") && t.contains("stone_bricks") && !s.getTag().getBoolean("chueca"), "la cuña guardó otra cosa: " + t);
            h.assertTrue(h.getBlockState(b).is(Blocks.OAK_LOG), "gastó el bloque del mundo");
            ItemStack x = s.copy();
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.MAIN_HAND, x);
            clava(h, p, 6, 9 - 2);
            h.assertTrue(cuerpos(h).size() == 2, "con la cuña debían despertar dos: " + cuerpos(h).size());
            h.assertTrue(hay(p, cuna) == 1, "la cuña se gastó");
            h.assertTrue(j(p).vivo.recuerda(Hecho.HACE) == 1, "no lo cuenta");
        });
        h.runAfterDelay(110, () -> {
            cambia(p);
            h.assertTrue((j(p).vivo.modo() & 1) == 1, "no cambió de forma");
            p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(cuerpos(h).isEmpty(), "al morir quedó el constructo");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "invocador_solo", timeoutTicks = 500)
    public static void invocadorSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        piso(h, Blocks.STONE);
        h.assertTrue(pagina(p, 814) && pagina(p, 815), "no tiene sus páginas");
        Mob q = enemigo(h, 6, 11, 100);
        h.setBlock(new BlockPos(8, PISO + 1, 11), Blocks.STONE);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Puño prestado no salió");
        h.runAfterDelay(25, () -> {
            igual(h, q.getHealth(), 94, "Puño prestado");
            q.discard();
            mira(p, punto(h, 6.5, PISO, 8.5));
            h.assertTrue(conjuro(p, 1, 0), "Despertar no salió");
            h.spawnItem(Items.EMERALD, 8, PISO, 6);
        });
        h.runAfterDelay(90, () -> h.assertTrue(hay(p, Items.EMERALD) == 1 || h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(1)).size() == 1, "no trajo lo tirado"));
        h.runAfterDelay(230, () -> { h.assertTrue(cuerpos(h).isEmpty(), "siguió despierto"); fin(h, p); });
    }

    /** Lo que otro soltó al lado se queda donde está. */
    @GameTest(template = "sima", batch = "invocador", timeoutTicks = 300)
    public static void invocadorNoTocaLoAjeno(GameTestHelper h) {
        ServerPlayer p = con(h, N), otro = con(h, N);
        pone(h, otro, 11, 11);
        piso(h, Blocks.STONE);
        var x = h.spawnItem(Items.DIAMOND, 8, PISO, 8);
        x.setDeltaMovement(Vec3.ZERO);
        mira(p, punto(h, 6.5, PISO, 8.5));
        h.assertTrue(conjuro(p, 1, 0), "Despertar no salió");
        h.runAfterDelay(80, () -> {
            h.assertTrue(x.isAlive() && hay(p, Items.DIAMOND) == 0, "se llevó lo que otro dejó");
            fin(h, p, otro);
        });
    }
}
