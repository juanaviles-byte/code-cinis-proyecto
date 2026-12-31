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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class MonarcaHumo {
    private static final int N = 1;
    private static int cuantas(ServerPlayer p) { int m = j(p).vivo.modo(); return m == 0 ? 0 : (m - 1) % 3 + 1; }
    private static int contorno(ServerPlayer p) { return (j(p).vivo.modo() - 1) / 3; }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaBarreYSuSombraRepite(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 8, 100);
        mira(p, q);
        golpe(p);
        float g = j(p).n("golpe", 4.5F), e = j(p).n("eco", 1.5F);
        igual(h, q.getHealth(), 100 - g, "el toque");
        h.runAfterDelay(8, () -> igual(h, q.getHealth(), 100 - g - e, "la sombra"));
        h.runAfterDelay(13, () -> golpe(p));
        h.runAfterDelay(14, () -> igual(h, q.getHealth(), 100 - 2 * g - e, "el segundo toque entra entero"));
        h.runAfterDelay(25, () -> fin(h, p));
    }

    private static Mob vence(GameTestHelper h, ServerPlayer p, int x, int z) {
        Mob q = enemigo(h, x, z, 1);
        j(p).hiere(q, 50);
        return q;
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 300)
    public static void monarcaLevantaRodeaYDeshace(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) == Boton.Puede.FALTA, "dice que puede levantar sin nadie caído");
        vence(h, p, 6, 9);
        h.assertTrue(Boton.ESPECIAL.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "no ofrece levantar al caído");
        h.assertTrue(j(p).vivo.animo() == 1, "vencer no la hizo crecer");
        mantiene(h, p, 2, 12);
        Mob[] q = new Mob[1];
        h.runAfterDelay(40, () -> {
            h.assertTrue(cuantas(p) == 1 && contorno(p) == 2, "no lo sigue una sombra de dos patas: modo " + j(p).vivo.modo());
            ordena(p); ordena(p);
            q[0] = enemigo(h, 6, 9, 100);
            mira(p, q[0]);
            usa(p);
            h.assertTrue(Estados.de(q[0]) == Estado.DISTRAIDO, "no quedó distraído");
            igual(h, q[0].getHealth(), 100, "rodear no hiere");
        });
        h.runAfterDelay(104, () -> {
            cambia(p);
            usa(p);
        });
        h.runAfterDelay(125, () -> {
            igual(h, q[0].getHealth(), 100 - j(p).n("deshace", 6), "deshacerse");
            h.assertTrue(cuantas(p) == 0, "siguen ahí después de deshacerse");
            fin(h, p);
        });
    }

    /** Cada sombra tiene el contorno del que venció. */
    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaSombraConSuContorno(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob a = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.SPIDER, new BlockPos(6, PISO, 9));
        j(p).hiere(a, 500);
        mantiene(h, p, 2, 12);
        h.runAfterDelay(40, () -> {
            h.assertTrue(cuantas(p) == 1 && contorno(p) == 0, "la araña no dejó contorno de araña: " + j(p).vivo.modo());
            fin(h, p);
        });
    }

    /** El especial quita lo suyo una vez por silueta, a cada uno de la zona, y nada más. */
    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaEspecialPorCadaSilueta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        ordena(p); ordena(p);
        vence(h, p, 6, 10);
        Mob a = enemigo(h, 5, 10, 100), b = enemigo(h, 7, 10, 100);
        StringBuilder dice = new StringBuilder();
        h.runAfterDelay(2, () -> { var q = j(p).enemigoEnMira(3.5); dice.append(" mira ").append(q == null ? "nada" : (q == a ? "a" : q == b ? "b" : "otro") + " a " + q.distanceTo(p) + " caja " + q.getBoundingBox()).append(" ojo ").append(p.getEyePosition()).append(" hacia ").append(p.getViewVector(1)); });
        mantiene(h, p, 2, 12);
        float[] v = {100};
        for (int i = 1; i < 36; i++) { int t = i; h.runAfterDelay(i, () -> { if (a.getHealth() != v[0]) dice.append(" tick ").append(t).append(": -").append(v[0] - a.getHealth()).append(" por ").append(a.getLastDamageSource() == null ? "?" : a.getLastDamageSource().getEntity() == p ? "él" : "otro").append(", a ").append(a.distanceTo(p)); v[0] = a.getHealth(); }); }
        h.runAfterDelay(36, () -> {
            igual(h, a.getHealth(), 100 - j(p).n("especial", 3), "una silueta;" + dice);
            igual(h, b.getHealth(), 100 - j(p).n("especial", 3), "una silueta, al otro");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 400)
    public static void monarcaLaSombraPeleaSola(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        vence(h, p, 6, 9);
        mantiene(h, p, 2, 12);
        Mob[] q = new Mob[1];
        h.runAfterDelay(40, () -> {
            q[0] = enemigo(h, 6, 11, 100);
            j(p).hiere(q[0], 1);
        });
        h.runAfterDelay(160, () -> {
            float v = q[0].getHealth();
            h.assertTrue(v < 96 && v > 85, "en seis segundos lo dejó en " + v);
            ordena(p); ordena(p);
        });
        float[] antes = new float[1];
        h.runAfterDelay(170, () -> antes[0] = q[0].getHealth());
        h.runAfterDelay(230, () -> {
            igual(h, q[0].getHealth(), antes[0], "le dijeron que espere y siguió");
            // Morir la devuelve al suelo.
            p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            h.assertTrue(cuantas(p) == 0, "al morir siguió de pie");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaCubreYPoneElPie(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        Mob q = enemigo(h, 6, 7, 100);
        h.assertTrue(p.hurt(p.damageSources().mobAttack(q), 4) && p.getHealth() < 20, "el golpe no le llegó: sin herida no hay pie que poner");
        h.assertTrue(q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no le puso el pie");
        vence(h, p, 6, 9);
        mantiene(h, p, 2, 12);
        h.runAfterDelay(40, () -> {
            ordena(p);
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().mobAttack(q), 10);
        });
        h.runAfterDelay(44, () -> {
            h.assertTrue(p.getHealth() >= 12.9, "no lo cubrió: " + p.getHealth());
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaPideLuz(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        j(p).vivo.necesita(100);
        h.assertTrue(j(p).vivo.animo() == 3, "no se destiñó");
        BlockPos t = new BlockPos(6, PISO, 8);
        h.setBlock(t, Blocks.LANTERN);
        mira(p, Vec3.atCenterOf(h.absolutePos(t)).add(0, -.2, 0));
        usa(p);
        h.assertTrue(j(p).vivo.necesidad() <= 60 && j(p).vivo.animo() == 0, "la luz no la repuso: " + j(p).vivo.necesidad());
        fin(h, p);
    }

    /** Pared en z 11, Pedestal en z 9, luz en z 7; el jugador, a un lado. */
    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 300)
    public static void monarcaRecortaUnaPuerta(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        for (int x = 4; x <= 8; x++) for (int y = PISO; y <= PISO + 3; y++) h.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
        BlockPos ped = new BlockPos(6, PISO, 9);
        h.setBlock(ped, CodeCinis.PEDESTAL.get());
        pone(h, p, 7, 7);
        mano(p, Items.OAK_DOOR, 2);
        Vec3 c = punto(h, 6.5, PISO + 1.5, 11);
        // Sin luz no se puede, y no se pierde nada.
        mira(p, Vec3.atCenterOf(h.absolutePos(ped)));
        h.assertTrue(Boton.OFICIO.puede(Vivas.puede(j(p))) == Boton.Puede.SI, "el oficio no se ofrece con una puerta en la mano");
        usaAgachado(p);
        mira(p, c.add(.4, .5, 0));
        usa(p);
        h.runAfterDelay(6, () -> h.setBlock(new BlockPos(6, PISO, 7), Blocks.CAMPFIRE));
        h.runAfterDelay(10, () -> usa(p));
        double[][] borde = {{.5, .6}, {-.5, .6}, {-.5, -.6}, {.5, -.6}};
        for (int i = 0; i < 4; i++) {
            int k = i;
            h.runAfterDelay(14 + i * 6, () -> mira(p, c.add(borde[k][0], borde[k][1], 0)));
        }
        h.runAfterDelay(44, () -> golpe(p));
        h.runAfterDelay(46, () -> {
            int traje = j(p).vivo.propio(0);
            h.assertTrue((traje & 7) == 3, "no quedó el traje de puerta: " + traje);
            h.assertTrue((traje & 16) != 0 && (traje & 8) == 0, "con fogata y pared cerca debía salir raro y chico: " + traje);
            h.assertTrue(hay(p, Items.OAK_DOOR) == 2 && hay(p, Items.BLACK_WOOL) == 0, "la puerta no quedó intacta");
            h.assertTrue(j(p).vivo.recuerda(Hecho.HACE) == 1, "no lo cuenta");
            fin(h, p);
        });
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 200)
    public static void monarcaSusDosConjuros(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        h.assertTrue(pagina(p, 802) && pagina(p, 803), "no tiene sus páginas");
        h.assertTrue(!conjuro(p, 0, 1) && !conjuro(p, 1, 1), "lanzó sin blanco");
        vence(h, p, 4, 9);
        Mob q = enemigo(h, 6, 10, 100);
        mira(p, q);
        h.assertTrue(conjuro(p, 0, 1), "Sombra larga no salió");
        igual(h, q.getHealth(), 95.5, "Sombra larga");
        h.assertTrue(Estados.de(q) == Estado.DISTRAIDO && q.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no tropezó");
        h.assertTrue(conjuro(p, 1, 1) && q.hasEffect(MobEffects.GLOWING), "Lo que queda no señaló al otro");
        fin(h, p);
    }

    @GameTest(template = "sima", batch = "monarca", timeoutTicks = 300)
    public static void monarcaCreceYLevantaMas(GameTestHelper h) {
        ServerPlayer p = con(h, N);
        for (int i = 0; i < 10; i++) j(p).avisa(Hecho.VENCE, 1, null);
        h.assertTrue(j(p).vivo.rango() == 0, "creció sin levantar a nadie");
        for (int i = 0; i < 3; i++) j(p).avisa(Hecho.PROPIO_A, 1, null);
        h.assertTrue(j(p).vivo.rango() == 1, "no llegó a Llama");
        vence(h, p, 6, 9);
        mantiene(h, p, 2, 12);
        h.runAfterDelay(150, () -> { vence(h, p, 6, 9); });
        mantiene(h, p, 152, 12);
        h.runAfterDelay(195, () -> {
            h.assertTrue(cuantas(p) == 2, "en Llama debía tener dos: " + cuantas(p));
            fin(h, p);
        });
    }
}
