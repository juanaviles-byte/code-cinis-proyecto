package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class SombraHumo {
    private static final int N = 8;

    @GameTest(template = "sima", batch = "sombra", timeoutTicks = 200)
    public static void sombraPorLaEspaldaEntraEntera(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200);
        q.setYRot(180); q.setYHeadRot(180); q.setYBodyRot(180);
        mira(p, q);
        golpe(p);
        float g = j(p).n("golpe", 5.5F);
        igual(h, q.getHealth(), 200 - g * .8F, "de frente");
        // Junta penumbra con R2 mantenido y le gana la espalda.
        for (int k = 0; k < 14; k++) j(p).clase.sostiene(j(p), 20);
        h.runAfterDelay(14, () -> {
            float v = q.getHealth();
            q.setYRot(0); q.setYHeadRot(0); q.setYBodyRot(0);
            golpe(p);
            h.assertTrue(v - q.getHealth() > g * 1.9F, "por la espalda quitó " + (v - q.getHealth()));
            h.assertTrue(j(p).vivo.modo() == 0 && j(p).vivo.animo() == 2, "no gastó la penumbra o no se espantó");
            h.assertTrue(j(p).vivo.recuerda(Hecho.PROPIO_A) == 1, "no lo cuenta");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "sombra", timeoutTicks = 200)
    public static void sombraSeHaceOlvidar(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 9, 50);
        q.setTarget(p);
        mira(p, q);
        usa(p);
        h.assertTrue(q.getTarget() == null && Estados.de(q) == Estado.DISTRAIDO, "no lo olvidó");
        h.runAfterDelay(25, () -> q.setTarget(p));
        // El monstruo busca blanco solo: puede volver a verlo un instante, nunca quedarse con él.
        int[] veces = {0};
        for (int i = 26; i < 50; i++) h.runAfterDelay(i, () -> { if (q.getTarget() == p) veces[0]++; });
        h.runAfterDelay(50, () -> {
            h.assertTrue(veces[0] <= 5, "lo tuvo en la mira " + veces[0] + " de 24 ticks");
            h.assertTrue(Boton.ORDENA.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "ofrece desaparecer sin penumbra");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "sombra", timeoutTicks = 200)
    public static void sombraDaUnPasoSinAtravesar(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        for (int y = PISO; y < PISO + 3; y++) for (int x = 4; x < 9; x++) h.setBlock(new BlockPos(x, y, 9), Blocks.STONE);
        mira(p, punto(h, 6.5, PISO + 1.6, 9));
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(20, () -> {
            Vivas.pide(p, Vivas.Accion.SUELTA);
            double z = p.getZ() - punto(h, 0, 0, 0).z;
            h.assertTrue(z > 7.4 && z < 8.75, "el paso lo dejó en z " + z);
            fin(h, p);
        });
    }

    /** Guarda una espada encantada: no se pierde al salir, y si rompen el bloque, cae. */
    @GameTest(template = "sima", batch = "sombra", timeoutTicks = 400)
    public static void sombraEscondeYNadaSePierde(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.STONE);
        ItemStack espada = new ItemStack(Items.IRON_SWORD);
        espada.enchant(Enchantments.SHARPNESS, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, espada);
        p.getInventory().setItem(7, new ItemStack(Items.RED_WOOL));
        // Que sea de noche adentro: el conjuro se come la luz del lugar solo para él; la prueba usa la hora.
        h.getLevel().setDayTime(18000);
        h.runAfterDelay(20, () -> {
            mira(p, Vec3.atCenterOf(h.absolutePos(b)));
            usaAgachado(p);
            golpe(p);
        });
        h.runAfterDelay(56, () -> { Vivas.pide(p, Vivas.Accion.SUELTA); p.getInventory().selected = 7; usa(p); });
        h.runAfterDelay(58, () -> {
            h.assertTrue(hay(p, Items.IRON_SWORD) == 0 && hay(p, Items.RED_WOOL) == 0 && hay(p, Items.WHITE_WOOL) == 0, "no la escondió: luz " + j(p).luz() + ", paso " + j(p).paso());
            h.assertTrue(j(p).lugares.de(1).size() == 1 && !j(p).aparte().isEmpty(), "no quedó anotada");
            p.getInventory().selected = 0;
            usa(p);
            h.assertTrue(hay(p, Items.IRON_SWORD) == 0, "la sacó antes de tiempo sin agacharse");
            usaAgachado(p);
            h.assertTrue(hay(p, Items.IRON_SWORD) == 1 && j(p).lugares.de(1).isEmpty(), "agachado no la devolvió");
            ItemStack s = p.getInventory().items.stream().filter(x -> x.is(Items.IRON_SWORD)).findFirst().get();
            h.assertTrue(s.getEnchantmentLevel(Enchantments.SHARPNESS) == 3, "perdió el encantamiento");
            // Otra vez, a mano, y alguien rompe el bloque.
            j(p).recuerda(h.absolutePos(b), 1, 0);
            j(p).aparte().put("h" + Long.toHexString(h.absolutePos(b).asLong()) + "_" + Integer.toHexString(j(p).aqui()), s.save(new net.minecraft.nbt.CompoundTag()));
            p.getInventory().clearContent();
            pone(h, p, 1, 1);
            h.setBlock(b, Blocks.AIR);
        });
        h.runAfterDelay(90, () -> {
            var l = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(h.absolutePos(b)).inflate(3));
            h.assertTrue(l.size() == 1 && l.get(0).getItem().getEnchantmentLevel(Enchantments.SHARPNESS) == 3 && j(p).lugares.de(1).isEmpty(), "al romper el bloque no cayó: " + l.size());
            h.getLevel().setDayTime(6000);
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "sombra", timeoutTicks = 200)
    public static void sombraSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 816) && pagina(p, 817), "no tiene sus páginas");
        Mob q = enemigo(h, 6, 9, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Doblez no salió");
        p.hurt(p.damageSources().mobAttack(q), 8);
        h.runAfterDelay(3, () -> {
            igual(h, p.getHealth(), 20, "la silueta no recibió el golpe");
            q.setTarget(p);
            h.assertTrue(conjuro(p, 1, 1) && q.getTarget() == null && q.hasEffect(MobEffects.BLINDNESS), "Apagón no lo cegó");
            fin(h, p);
        });
    }
}
