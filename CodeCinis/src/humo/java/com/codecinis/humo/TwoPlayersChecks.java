package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookLooks;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.magic.Fights;
import com.codecinis.magic.SparkEntity;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookNetwork.Act;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * El mod es para dos personas en un mismo servidor. Aquí entran dos jugadores a la vez y se comprueba que nada de uno
 * toca lo del otro: libro, Brasa, Deuda, páginas, márgenes, pelea, luces, morir y volver a entrar. Y que lo que cada uno
 * ve del libro del otro sale de lo que sabe el servidor.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class TwoPlayersChecks {
    private static final int CHISPA = 0;
    private static final int CANDIL = 1;

    private TwoPlayersChecks() {
    }

    @GameTest(template = "vacio")
    public static void laBrasaLosUsosYLasPaginasSonDeCadaUno(GameTestHelper helper) {
        try (TestPlayer a = new TestPlayer(helper); TestPlayer b = new TestPlayer(helper)) {
            check(a.player.getUUID() != b.player.getUUID() && a.book() != b.book(), "Cada jugador debe tener su propio libro");
            alone(a, CHISPA);
            alone(b, CHISPA);
            cast(a);
            check(a.data().ember() == 95 && b.data().ember() == 100, "Gastó uno y bajó la Brasa de " + a.data().ember() + " y " + b.data().ember());
            check(a.book().uses(CHISPA) == 1 && b.book().uses(CHISPA) == 0, "El uso de un conjuro es de quien lo lanzó");
            check(sparks(a) == 1 && sparks(b) == 0, "La línea de Chispa es de quien la lanzó");

            BookNetwork.handle(a.player, Act.TEAR, CHISPA);
            check(a.book().isTorn(CHISPA) && !b.book().isTorn(CHISPA), "Arrancar una página no toca el libro del otro");

            // Márgenes y pares: uno cambia lo que tiene enfrente, y el otro sigue igual.
            a.data().setBookmark(0, true, CANDIL);
            a.data().setOpenPair(1);
            check(b.data().bookmark(0, true) == CodeCinisPlayerData.NO_PAGE && b.data().openPair() == 0,
                    "Los pares de páginas y el par abierto son de cada uno");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void laPeleaYLaDeudaSonDeCadaUno(GameTestHelper helper) {
        try (TestPlayer a = new TestPlayer(helper); TestPlayer b = new TestPlayer(helper)) {
            alone(a, CHISPA);
            alone(b, CHISPA);
            long now = a.level.getGameTime();
            Mob zombie = EntityType.ZOMBIE.create(a.level);
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            zombie.setPos(a.spot.add(0, 6, 0));
            zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
            a.level.addFreshEntity(zombie);
            zombie.setHealth(20);

            Fights.touch(a.player);
            check(Fights.inFight(a.player) && !Fights.inFight(b.player), "Que uno pelee no pone al otro en pelea");

            // Los dos sin Brasa. Uno está en pelea y debe; el otro no, y su conjuro sale débil sin sumar nada.
            a.data().setEmber(0, now);
            b.data().setEmber(0, now);
            cast(a);
            fly(a);
            check(a.data().debt() == 5, "Quien pelea y acierta sin Brasa debe 5: " + a.data().debt());
            cast(b);
            fly(b);
            check(b.data().debt() == 0, "El otro no pelea: no debe nada, y debe " + b.data().debt());
            check(zombie.getHealth() == 15, "Entera de uno (4) y débil del otro (1): quedó con " + zombie.getHealth());

            // El tope por pelea es de cada uno: cuando el libro de uno se niega, el del otro todavía puede deber.
            for (int i = 0; i < 6; i++) {
                zombie.setHealth(20);
                a.data().setEmber(0, a.level.getGameTime());
                cast(a);
                fly(a);
            }
            check(a.data().debt() == Fights.MAX_PER_FIGHT, "Uno llegó a su tope de la pelea: " + a.data().debt());
            Fights.touch(b.player);
            zombie.setHealth(20);
            b.data().setEmber(0, b.level.getGameTime());
            cast(b);
            fly(b);
            check(b.data().debt() == 5, "El tope de uno no le quita al otro lo que puede deber: " + b.data().debt());
            zombie.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void lasLucesSonTresPorCadaUnoYSeVanSoloLasDeQuienSale(GameTestHelper helper) {
        try (TestPlayer a = new TestPlayer(helper); TestPlayer b = new TestPlayer(helper)) {
            alone(a, CANDIL);
            alone(b, CANDIL);
            // Cada uno mira a un lado distinto y enciende cuatro: quedan tres de cada uno.
            for (int i = 0; i < 4; i++) {
                a.player.setXRot(-80 + i * 12);
                a.player.setYRot(0);
                b.player.setXRot(-80 + i * 12);
                b.player.setYRot(180);
                cast(a);
                cast(b);
            }
            check(lights(a) == 6, "Tres luces por jugador, seis en total: hay " + lights(a));
            a.rejoin();
            check(lights(b) == 3, "Al salir uno se apagan solo las suyas: quedan " + lights(b));
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void morirYVolverAEntrarNoTocaAlOtro(GameTestHelper helper) {
        try (TestPlayer a = new TestPlayer(helper); TestPlayer b = new TestPlayer(helper)) {
            alone(a, CHISPA);
            alone(b, CHISPA);
            cast(b);
            cast(b);
            BookNetwork.handle(b.player, Act.TEAR, CANDIL);
            int ember = b.data().ember();
            int uses = b.book().uses(CHISPA);

            cast(a);
            a.die();
            check(a.book().uses(CHISPA) == 1 && a.book().hasPage(CHISPA), "Quien muere conserva su libro y lo que aprendió");
            a.rejoin();
            check(a.book().uses(CHISPA) == 1 && a.book().pageCount() == 3, "Quien sale y vuelve encuentra su libro igual");

            check(b.data().ember() == ember && b.book().uses(CHISPA) == uses && b.book().isTorn(CANDIL) && !a.book().isTorn(CANDIL),
                    "Que uno muera o vuelva a entrar no cambia nada del otro");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void loQueVeElOtroLoDiceElServidor(GameTestHelper helper) {
        try (TestPlayer a = new TestPlayer(helper); TestPlayer b = new TestPlayer(helper)) {
            alone(a, CHISPA);
            alone(b, CANDIL);
            a.data().setEmber(50, a.level.getGameTime());
            BookNetwork.handle(a.player, Act.ACTIVE, 1);
            BookLooks.Look ofA = BookLooks.of(a.player);
            BookLooks.Look ofB = BookLooks.of(b.player);
            check(ofA.carried() && ofA.active() && ofA.left() == CHISPA && ofA.ember() == BookLooks.EMBER_STEPS / 2,
                    "El libro de uno se ve como es: abierto, en Chispa y a media Brasa. " + ofA);
            check(ofB.carried() && !ofB.active() && ofB.left() == CANDIL && ofB.ember() == BookLooks.EMBER_STEPS,
                    "El del otro se ve como es el suyo: guardado, en Candil y lleno. " + ofB);

            // Datos falsos: pedir cosas sobre páginas que no existen o que no se tienen no cambia nada, ni propio ni ajeno.
            int before = a.book().pageCount();
            for (int value : new int[] {-1, 5, 900, 5000, Integer.MAX_VALUE}) {
                BookNetwork.handle(b.player, Act.TEAR, value);
                BookNetwork.handle(b.player, Act.RESTORE, value);
                BookNetwork.handle(b.player, Act.OPEN_PAIR, value);
            }
            check(a.book().pageCount() == before && !a.book().isTorn(CHISPA) && b.book().pageCount() == 3 && b.data().openPair() == 0,
                    "Un pedido falso no debe cambiar ningún libro");

            // Sin el libro encima no se ve nada, aunque su juego diga que lo tiene abierto.
            b.takeBook();
            BookNetwork.handle(b.player, Act.ACTIVE, 1);
            check(!BookLooks.of(b.player).carried() && !BookLooks.of(b.player).active(), "Sin el libro encima, los demás no ven ninguno");
        }
        helper.succeed();
    }

    private static void alone(TestPlayer test, int page) {
        test.data().setBookmark(0, false, page);
        test.data().setBookmark(0, true, CodeCinisPlayerData.NO_PAGE);
        test.player.setXRot(-90);
        test.player.setYRot(0);
    }

    private static void cast(TestPlayer test) {
        test.data().readyToCast(test.level.getGameTime() - 100, 0);
        BookNetwork.handle(test.player, Act.CAST, 0);
    }

    private static int sparks(TestPlayer test) {
        int found = 0;
        for (Entity entity : test.level.getAllEntities()) {
            if (entity instanceof SparkEntity spark && spark.getOwner() == test.player && !spark.isRemoved()) {
                found++;
            }
        }
        return found;
    }

    private static void fly(TestPlayer test) {
        for (int tick = 0; tick < 20; tick++) {
            for (Entity entity : test.level.getAllEntities()) {
                if (entity instanceof SparkEntity spark && spark.getOwner() == test.player && !spark.isRemoved()) {
                    spark.tick();
                }
            }
        }
    }

    private static int lights(TestPlayer test) {
        int count = 0;
        BlockPos center = BlockPos.containing(test.spot);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-18, -2, -18), center.offset(18, 18, 18))) {
            count += test.level.getBlockState(pos).is(CodeCinis.CANDLE_LIGHT.get()) ? 1 : 0;
        }
        return count;
    }
}
