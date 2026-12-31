package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.compat.Tumbas;
import com.codecinis.core.Pillar;
import com.codecinis.core.tumba.MarcaTumba;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * La tumba de cada clase no toca los objetos: lo que había antes de morir es lo que hay después, ni más ni menos. Vale con
 * Gravestone Mod y sin él ({@code gradlew runGameTestServer -PconTumbas}).
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class TumbaChecks {
    private static final int CLASE = 42;
    private static final int PILARES = Pillar.OFICIO.bit() | Pillar.SOMBRAS.bit();

    /** Morir con cosas y con clase: la cuenta calza, hay una tumba y lleva anotada la clase de ese momento. */
    @GameTest(template = "vacio")
    public static void laTumbaAnotaLaClaseYNoPierdeNada(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.data().evolveTo(CLASE, PILARES);
            carga(test);
            test.die();
            cuenta(test, 1);
            if (ModList.get().isLoaded("gravestone")) {
                List<Long> marcas = test.graveMarks();
                check(marcas.size() == 1, "Se esperaba una tumba y hay " + marcas.size());
                MarcaTumba marca = MarcaTumba.lee(marcas.get(0));
                check(marca != null && marca.clase() == CLASE && marca.pilares() == PILARES,
                        "La tumba no anotó la clase: " + marca);
                // Cambiar de clase después no cambia la tumba que ya está.
                test.data().evolveTo(2, Pillar.ALQUIMIA.bit());
                check(test.graveMarks().get(0).equals(marcas.get(0)), "La tumba cambió al cambiar de clase");
                // La segunda caída queda en otra tumba, con la clase nueva, y cada una con lo suyo.
                carga(test);
                test.die();
                cuenta(test, 2);
                List<Long> dos = test.graveMarks();
                check(dos.size() == 2, "Se esperaban dos tumbas y hay " + dos.size());
                check(dos.contains(marcas.get(0)), "La primera tumba perdió su marca");
                check(dos.stream().map(MarcaTumba::lee).anyMatch(m -> m != null && m.clase() == 2), "La segunda tumba no anotó la clase nueva");
            }
        }
        helper.succeed();
    }

    /** Si leer la clase falla, la tumba se llena igual, nada queda dos veces y se ve la lápida de siempre. */
    @GameTest(template = "vacio")
    public static void siFallaLeerLaClaseLaTumbaSeLlenaIgual(GameTestHelper helper) {
        Tumbas.fallaDePrueba = true;
        try (TestPlayer test = new TestPlayer(helper)) {
            test.data().evolveTo(CLASE, PILARES);
            carga(test);
            test.die();
            cuenta(test, 1);
            if (ModList.get().isLoaded("gravestone")) {
                List<Long> marcas = test.graveMarks();
                check(marcas.size() == 1, "Se esperaba una tumba y hay " + marcas.size());
                check(marcas.get(0) == 0L, "La tumba quedó marcada aunque falló la lectura");
            }
        } finally {
            Tumbas.fallaDePrueba = false;
        }
        helper.succeed();
    }

    /** Sin clase también hay marca: la tumba sencilla. */
    @GameTest(template = "vacio")
    public static void sinClaseLaTumbaEsLaSencilla(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            carga(test);
            test.die();
            cuenta(test, 1);
            if (ModList.get().isLoaded("gravestone")) {
                List<Long> marcas = test.graveMarks();
                check(marcas.size() == 1, "Se esperaba una tumba y hay " + marcas.size());
                MarcaTumba marca = MarcaTumba.lee(marcas.get(0));
                check(marca != null && marca.clase() == MarcaTumba.NINGUNA, "Sin clase, la marca debía decir «ninguna»: " + marca);
            }
        }
        helper.succeed();
    }

    private static void carga(TestPlayer test) {
        test.placeBook(3);
        test.player.getInventory().setItem(10, new ItemStack(Items.DIAMOND_SWORD));
        test.player.getInventory().setItem(11, new ItemStack(Items.APPLE, 7));
        test.player.getInventory().setItem(12, new ItemStack(Items.IRON_INGOT, 64));
        test.player.getInventory().armor.set(2, new ItemStack(Items.IRON_CHESTPLATE));
    }

    private static void cuenta(TestPlayer test, int veces) {
        test.expectOneBook("tras morir " + veces + " vez/veces");
        check(test.outside(Items.DIAMOND_SWORD) == veces, "Espadas fuera del jugador: " + test.outside(Items.DIAMOND_SWORD) + ", debían ser " + veces);
        check(test.outside(Items.APPLE) == 7 * veces, "Manzanas fuera del jugador: " + test.outside(Items.APPLE) + ", debían ser " + 7 * veces);
        check(test.outside(Items.IRON_INGOT) == 64 * veces, "Lingotes fuera del jugador: " + test.outside(Items.IRON_INGOT) + ", debían ser " + 64 * veces);
        check(test.outside(Items.IRON_CHESTPLATE) == veces, "Pecheras fuera del jugador: " + test.outside(Items.IRON_CHESTPLATE) + ", debían ser " + veces);
        check(test.player.getInventory().countItem(Items.DIAMOND_SWORD) == 0 && test.player.getInventory().countItem(Items.APPLE) == 0,
                "El jugador conservó cosas que debían quedar fuera");
    }
}
