package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class HeraldoHumo {
    private static final int N = 0;
    private static Item vela() { return ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", "vela_de_voto")); }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 600)
    public static void heraldoNoRetrocedeYCumple(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200);
        mira(p, q);
        golpe(p);
        h.assertTrue(q.getHealth() <= 194.6 && q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "la cera no pegó o no frenó: " + q.getHealth());
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        float[] v = new float[1];
        h.runAfterDelay(11, () -> {
            Vivas.pide(p, Vivas.Accion.SUELTA);
            h.assertTrue(j(p).vivo.animo() == 1, "la vela no quedó derecha");
            h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1, "lo pueden empujar");
        });
        h.runAfterDelay(30, () -> { v[0] = q.getHealth(); golpe(p); });
        h.runAfterDelay(31, () -> h.assertTrue(v[0] - q.getHealth() > 6.5, "con el voto no pegó más: " + (v[0] - q.getHealth())));
        h.runAfterDelay(330, () -> h.assertTrue(j(p).vivo.animo() == 3, "cerca del plazo la vela no está corta: " + j(p).vivo.necesidad()));
        h.runAfterDelay(440, () -> {
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1 && (j(p).vivo.propio(0) & 255) == 1, "no cumplió");
            h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 0 && j(p).vivo.animo() == 0, "quedó algo del voto");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 200)
    public static void heraldoRompeSuPalabra(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(15, () -> pone(h, p, 0, 0));
        h.runAfterDelay(40, () -> pone(h, p, 12, 12));
        h.runAfterDelay(65, () -> pone(h, p, 0, 0));
        h.runAfterDelay(110, () -> {
            h.assertTrue(p.hasEffect(MobEffects.WEAKNESS) && j(p).vivo.recuerda(Hecho.PROPIO_A) == 0, "se alejó y no lo pagó");
            h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) != Boton.Puede.SI, "deja jurar al tiro después de romper");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 200)
    public static void heraldoNombraYVence(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        LivingEntity vaca = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, PISO, 6));
        vaca.setHealth(2);
        Mob q = enemigo(h, 6, 9, 10);
        mira(p, q);
        usa(p);
        h.assertTrue(q.hasEffect(MobEffects.GLOWING) && j(p).vivo.animo() == 1, "no quedó nombrado");
        j(p).hiere(q, 50);
        h.assertTrue((j(p).vivo.propio(0) >> 8 & 255) == 1, "vencerlo no cumplió");
        h.assertTrue(vaca.getHealth() == 6, "la luz no curó a los suyos: " + vaca.getHealth());
        fin(h, p);
    }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 200)
    public static void heraldoCuidaAOtro(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        cambia(p); cambia(p);
        h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "promete sin nadie a quien cuidar");
        LivingEntity vaca = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, PISO, 8));
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(35, () -> {
            h.assertTrue(vaca.hasEffect(MobEffects.DAMAGE_RESISTANCE), "no la cuida");
            vaca.setHealth(3);
            mira(p, vaca);
            usa(p);
            h.assertTrue(vaca.getHealth() == 6, "no le pasó llama: " + vaca.getHealth());
            vaca.hurt(vaca.damageSources().genericKill(), 1000);
        });
        h.runAfterDelay(60, () -> { h.assertTrue(p.hasEffect(MobEffects.WEAKNESS), "cayó y no rompió el voto"); fin(h, p); });
    }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 500)
    public static void heraldoHaceUnaVelaYCuidaUnaPuerta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos c = new BlockPos(6, PISO + 1, 8);
        h.setBlock(c.below(), Blocks.CAMPFIRE);
        h.setBlock(c, Blocks.CAULDRON);
        mira(p, Vec3.atCenterOf(h.absolutePos(c)));
        mano(p, Items.HONEYCOMB, 2);
        p.getInventory().setItem(5, new ItemStack(Items.STRING));
        usaAgachado(p);
        h.runAfterDelay(3, () -> { p.getInventory().selected = 5; usa(p); });
        for (int i = 0; i < 3; i++) {
            h.runAfterDelay(10 + 40 * i, () -> golpe(p));
            h.runAfterDelay(34 + 40 * i, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
        }
        BlockPos puerta = new BlockPos(3, PISO, 6);
        Mob[] q = new Mob[1];
        h.runAfterDelay(120, () -> {
            h.assertTrue(hay(p, vela()) == 1 && hay(p, Items.HONEYCOMB) == 0 && hay(p, Items.STRING) == 0, "no salió la vela, o gastó mal");
            for (ItemStack x : p.getInventory().items) if (x.is(vela())) h.assertTrue(x.getTag() == null, "salió torcida");
            p.getInventory().clearContent();
            p.getInventory().selected = 0;
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(vela()));
            h.setBlock(puerta, Blocks.OAK_DOOR);
            mira(p, punto(h, 3.5, PISO + .5, 6.95));
            p.setShiftKeyDown(true);
            usa(p);
            p.setShiftKeyDown(false);
            h.assertTrue(hay(p, vela()) == 0 && j(p).lugares.de(1).size() == 1, "la puerta no quedó cuidada");
            q[0] = enemigo(h, 3, 7, 50);
        });
        h.runAfterDelay(165, () -> {
            h.assertTrue(q[0].position().distanceTo(Vec3.atBottomCenterOf(h.absolutePos(puerta))) > 1.5, "no lo apartó de la puerta");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "heraldo", timeoutTicks = 200)
    public static void heraldoSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 800) && pagina(p, 801), "no tiene sus páginas");
        h.assertTrue(!conjuro(p, 1, 1), "Umbral claro salió sin puerta");
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Testigo no salió");
        h.runAfterDelay(10, () -> {
            igual(h, q.getHealth(), 94, "Testigo");
            BlockPos b = new BlockPos(8, PISO, 6);
            h.setBlock(b, Blocks.OAK_DOOR);
            mira(p, punto(h, 8.5, PISO + .5, 6.95));
            h.assertTrue(conjuro(p, 1, 1), "Umbral claro no salió");
            fin(h, p);
        });
    }
}
