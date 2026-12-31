package com.codecinis.humo;

import static com.codecinis.humo.Sala.*;

import com.codecinis.core.viva.Hecho;
import com.codecinis.viva.Boton;
import com.codecinis.viva.Estado;
import com.codecinis.viva.Estados;
import com.codecinis.viva.Vivas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class BaluarteHumo {
    private static final int N = 9;

    @GameTest(template = "sima", batch = "baluarte", timeoutTicks = 200)
    public static void baluarteGuardaYSueltaLaOnda(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 200), r = enemigo(h, 7, 9, 200);
        mira(p, q);
        golpe(p);
        igual(h, q.getHealth(), 200 - j(p).n("golpe", 5), "el empellón");
        h.assertTrue(Boton.L2.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "ofrece soltar sin nada guardado");
        h.runAfterDelay(9, () -> Vivas.pide(p, Vivas.Accion.ESPECIAL));
        h.runAfterDelay(12, () -> p.hurt(p.damageSources().mobAttack(q), 10));
        h.runAfterDelay(15, () -> {
            igual(h, p.getHealth(), 20, "plantado justo a tiempo");
            h.assertTrue(j(p).vivo.modo() == 1, "no lo guardó");
            Vivas.pide(p, Vivas.Accion.SOSTIENE);
            p.invulnerableTime = 0;
        });
        h.runAfterDelay(30, () -> {
            Vivas.pide(p, Vivas.Accion.SOSTIENE);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(q), 10);
        });
        h.runAfterDelay(34, () -> {
            h.assertTrue(p.getHealth() < 19 && j(p).vivo.modo() == 2, "tarde debía entrar algo y guardarse: " + p.getHealth() + ", " + j(p).vivo.modo());
            Vivas.pide(p, Vivas.Accion.SUELTA);
            float a = q.getHealth(), b = r.getHealth();
            mira(p, q);
            usa(p);
            h.assertTrue(a - q.getHealth() > 9 && b - r.getHealth() > 5, "la onda quitó " + (a - q.getHealth()) + " y " + (b - r.getHealth()));
            h.assertTrue(Estados.de(q) == Estado.QUEBRADO && Estados.de(r) == Estado.QUEBRADO && j(p).vivo.modo() == 0, "no quebró a los dos");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "baluarte", timeoutTicks = 600)
    public static void baluarteDoraUnaGrieta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 1, 1, 50);
        p.hurt(p.damageSources().mobAttack(q), 7);
        h.assertTrue(j(p).vivo.propio(0) != 0 && j(p).vivo.animo() == 1, "un golpe grande no dejó grieta");
        BlockPos b = new BlockPos(6, PISO + 1, 8);
        h.setBlock(b, Blocks.STONE);
        Vec3 cara = Vec3.atLowerCornerOf(h.absolutePos(b));
        mira(p, cara.add(.5, .5, 0));
        mano(p, Items.GOLD_NUGGET, 3);
        usaAgachado(p);
        for (int i = 1; i <= 3; i++) h.runAfterDelay(14 * i, () -> golpe(p));
        h.runAfterDelay(50, () -> { h.assertTrue(j(p).paso() == 2, "no aplastó el oro: paso " + j(p).paso()); golpe(p); });
        // Se mira la cara norte: la derecha de quien mira es el oeste.
        Vec3 der = Vec3.atLowerCornerOf(Direction.NORTH.getCounterClockWise().getNormal());
        double[][] puntos = {{3, 13}, {6, 9}, {10, 8}, {13, 3}};
        for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) {
            int n = i, m = k;
            h.runAfterDelay(52 + 4 * i + k, () -> {
                double[] a = puntos[Math.max(0, n - 1)], z = puntos[n];
                double x = a[0] + (z[0] - a[0]) * (m + 1) / 4, y = a[1] + (z[1] - a[1]) * (m + 1) / 4;
                mira(p, cara.add(.5, 0, 0).add(der.scale((x - 8) / 16)).add(0, y / 16, 0));
            });
        }
        h.runAfterDelay(72, () -> Vivas.pide(p, Vivas.Accion.SUELTA));
        h.runAfterDelay(260, () -> {
            h.assertTrue(j(p).vivo.propio(0) == 0 && j(p).vivo.propio(1) != 0, "no despertó la veta: paso " + j(p).paso() + ", grietas " + j(p).vivo.propio(0));
            h.assertTrue(hay(p, Items.GOLD_NUGGET) == 2, "gastó mal el oro: " + hay(p, Items.GOLD_NUGGET));
            h.assertTrue(j(p).vivo.recuerda(Hecho.HACE) == 1, "no lo cuenta");
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(q), 5);
        });
        h.runAfterDelay(263, () -> { h.assertTrue(p.getHealth() > 16.5, "la veta no traga ese golpe: " + p.getHealth()); fin(h, p); });
    }

    @GameTest(template = "sima", batch = "baluarte", timeoutTicks = 300)
    public static void baluarteFirmeYConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 818) && pagina(p, 819), "no tiene sus páginas");
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Hondo no salió");
        FallingBlockEntity[] arena = new FallingBlockEntity[1];
        h.runAfterDelay(20, () -> {
            igual(h, q.getHealth(), 94, "Hondo");
            h.assertTrue(Estados.de(q) == Estado.QUEBRADO, "no quedó quebrado");
            arena[0] = FallingBlockEntity.fall(h.getLevel(), h.absolutePos(new BlockPos(8, PISO + 5, 6)), Blocks.SAND.defaultBlockState());
            h.assertTrue(conjuro(p, 1, 0) && p.hasEffect(MobEffects.SLOW_FALLING), "Puntal no salió");
        });
        double[] y = new double[1];
        h.runAfterDelay(45, () -> y[0] = arena[0].getY());
        h.runAfterDelay(120, () -> {
            h.assertTrue(arena[0].isAlive() && Math.abs(arena[0].getY() - y[0]) < .1, "la arena siguió cayendo");
            h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > .9, "quieto no se afirmó: " + p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        });
        h.runAfterDelay(240, () -> { h.assertTrue(!arena[0].isAlive() || !arena[0].isNoGravity(), "la arena quedó colgada"); fin(h, p); });
    }
}
