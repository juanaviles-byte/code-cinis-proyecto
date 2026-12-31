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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class CampeonHumo {
    private static final int N = 5;
    private static void altura(ServerPlayer p, float a) { p.setYRot(0); p.setYHeadRot(0); p.setXRot(a); }

    @GameTest(template = "sima", batch = "campeon", timeoutTicks = 200)
    public static void campeonTresGuardiasYElTajo(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200);
        float[] a = {-20, 10, 45, 10};
        for (int i = 0; i < 3; i++) { int k = i; h.runAfterDelay(1 + 13 * i, () -> { altura(p, a[k]); golpe(p); }); }
        float[] v = new float[1];
        h.runAfterDelay(38, () -> { h.assertTrue(Estados.de(q) == null, "quebró antes del Tajo"); v[0] = q.getHealth(); });
        h.runAfterDelay(40, () -> { altura(p, 10); golpe(p); });
        h.runAfterDelay(41, () -> {
            igual(h, v[0] - q.getHealth(), j(p).n("golpe", 6) * 1.8F, "el Tajo");
            h.assertTrue(Estados.de(q) == Estado.QUEBRADO, "no quedó quebrado");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "campeon", timeoutTicks = 200)
    public static void campeonDesviaPorLaGuardiaJusta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200);
        altura(p, 10);
        golpe(p);
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        float[] v = new float[1];
        h.runAfterDelay(12, () -> { v[0] = q.getHealth(); p.hurt(p.damageSources().mobAttack(q), 8); });
        h.runAfterDelay(15, () -> {
            igual(h, p.getHealth(), 20, "desviar no lo salvó");
            igual(h, v[0] - q.getHealth(), j(p).n("especial", 8), "la respuesta");
            h.assertTrue(Estados.de(q) == Estado.QUEBRADO, "no quedó quebrado");
            // Por la guardia equivocada, entra.
            altura(p, 50);
            Vivas.pide(p, Vivas.Accion.SOSTIENE);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(q), 8);
        });
        h.runAfterDelay(18, () -> {
            h.assertTrue(p.getHealth() < 19, "desvió con la guardia equivocada");
            Vivas.pide(p, Vivas.Accion.SUELTA);
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "campeon", timeoutTicks = 500)
    public static void campeonEnsayaConElMuneco(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        BlockPos b = new BlockPos(6, PISO, 8);
        h.setBlock(b, Blocks.HAY_BLOCK);
        ArmorStand m = h.spawn(EntityType.ARMOR_STAND, new BlockPos(7, PISO, 8));
        mira(p, Vec3.atCenterOf(h.absolutePos(b)));
        mano(p, Items.BONE, 2);
        usaAgachado(p);
        h.assertTrue(j(p).trabaja(), "no empezó");
        // Responde a lo que pide la postura del muñeco.
        for (int i = 0; i < 40; i++) h.runAfterDelay(25 + 5 * i, () -> {
            if (!j(p).trabaja() || j(p).paso() != 1) return;
            float x = m.getBodyPose().getX();
            altura(p, x < -10 ? -30 : x > 15 ? 50 : 5);
            golpe(p);
        });
        boolean[] graba = {false};
        for (int i = 0; i < 40; i++) {
            h.runAfterDelay(30 + 5 * i, () -> {
                if (graba[0] || !j(p).trabaja() || j(p).paso() != 2) return;
                graba[0] = true;
                golpe(p);
                h.runAfterDelay(26, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
            });
        }
        h.runAfterDelay(300, () -> {
            h.assertTrue((j(p).vivo.propio(0) >> 2 & 3) == 1, "no aprendió a los que disparan: " + j(p).vivo.propio(0) + ", paso " + j(p).paso());
            h.assertTrue(hay(p, Items.BONE) == 1 && hay(p, Items.PAPER) == 0, "gastó mal: " + hay(p, Items.BONE));
            h.assertTrue(m.getBodyPose().getX() == 0, "el muñeco quedó torcido");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "campeon", timeoutTicks = 200)
    public static void campeonAburridaYConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 810) && pagina(p, 811), "no tiene sus páginas");
        for (int i = 0; i < 16; i++) j(p).hiere(enemigo(h, 6, 9, 1), 50);
        h.assertTrue(j(p).vivo.animo() == 3, "vencer siempre a los mismos no la aburrió: " + j(p).vivo.necesidad());
        Mob q = enemigo(h, 6, 9, 100);
        mira(p, q);
        h.assertTrue(!conjuro(p, 0, 1), "Devolver salió sin haber recibido nada");
        p.hurt(p.damageSources().mobAttack(q), 6);
        h.assertTrue(conjuro(p, 0, 1), "Devolver no salió");
        igual(h, q.getHealth(), 100 - 6 * 1.1F, "Devolver");
        h.assertTrue(conjuro(p, 1, 1) && q.hasEffect(MobEffects.GLOWING) && Estados.de(q) == Estado.QUEBRADO, "Lección no mostró nada");
        fin(h, p);
    }
}
