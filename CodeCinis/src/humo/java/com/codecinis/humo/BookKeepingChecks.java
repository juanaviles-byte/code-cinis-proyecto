package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookKeeping;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * El libro acompaña siempre al jugador: ni a la tumba ni al suelo. Vale igual con Gravestone Mod y sin él
 * ({@code gradlew runGameTestServer -PconTumbas}). Cada caso ocurre entero en un tick: no se mezclan entre sí.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class BookKeepingChecks {
    private static final int OFFHAND = Inventory.SLOT_OFFHAND;

    @GameTest(template = "vacio")
    public static void morirConElLibroEnLaBarra(GameTestHelper helper) {
        dieWithBookIn(helper, 3, 1);
    }

    @GameTest(template = "vacio")
    public static void morirConElLibroEnElInventario(GameTestHelper helper) {
        dieWithBookIn(helper, 20, 1);
    }

    @GameTest(template = "vacio")
    public static void morirConElLibroEnLaManoSecundaria(GameTestHelper helper) {
        dieWithBookIn(helper, OFFHAND, 1);
    }

    @GameTest(template = "vacio")
    public static void morirDosVecesSeguidas(GameTestHelper helper) {
        dieWithBookIn(helper, 3, 2);
    }

    @GameTest(template = "vacio")
    public static void morirConKeepInventory(GameTestHelper helper) {
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        MinecraftServer server = helper.getLevel().getServer();
        rule.set(true, server);
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            test.player.getInventory().setItem(10, new ItemStack(Items.DIAMOND_SWORD));
            test.die();
            test.expectOneBook("con keepInventory");
            check(test.player.getInventory().countItem(Items.DIAMOND_SWORD) == 1, "La espada no se conservó");
        } finally {
            rule.set(false, server);
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void salirYVolverAEntrar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(20);
            test.rejoin();
            test.expectOneBook("tras salir y volver");
            test.die();
            test.rejoin();
            test.expectOneBook("tras morir, reaparecer, salir y volver");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void salirEnLaPantallaDeMuerte(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            test.kill();
            test.rejoin();
            check(test.player.isDeadOrDying(), "Debía seguir muerto al volver a entrar");
            test.respawn();
            test.expectOneBook("tras salir muerto, volver y reaparecer");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void unLibroConNombreLoConserva(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            test.player.getInventory().getItem(3).setHoverName(Component.literal("Ceniza"));
            test.die();
            test.expectOneBook("con nombre");
            check(test.takeBook().getHoverName().getString().equals("Ceniza"), "El libro perdió su nombre");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void alMorirConDosLibrosQuedaUno(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            test.player.getInventory().setItem(20, new ItemStack(CodeCinis.BOOK.get()));
            test.die();
            test.expectBookInPlace("tras morir con dos libros");
        }
        helper.succeed();
    }

    /** Guardado en un cofre, vuelve a su ranura: al momento si el cofre sigue abierto, o al cerrarlo. */
    @GameTest(template = "vacio")
    public static void guardadoEnUnCofreVuelveASuRanura(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.book().sew(40);
            BlockPos pos = BlockPos.containing(test.spot).north(2);
            for (Block block : List.of(Blocks.CHEST, Blocks.BARREL, Blocks.HOPPER, Blocks.DISPENSER, Blocks.SHULKER_BOX)) {
                test.level.setBlockAndUpdate(pos, block.defaultBlockState());
                Container container = (Container) test.level.getBlockEntity(pos);
                test.player.openMenu((MenuProvider) test.level.getBlockEntity(pos));
                check(test.player.containerMenu != test.player.inventoryMenu, "No se abrió " + block);
                ItemStack mine = test.takeBook();
                mine.setHoverName(Component.literal("Ceniza"));
                container.setItem(0, mine);
                BookKeeping.check(test.player);
                check(container.getItem(0).isEmpty(), "El libro se quedó en " + block + " con el cofre abierto");
                test.expectBookInPlace("tras guardarlo en " + block);

                container.setItem(0, test.takeBook());
                test.player.closeContainer();
                check(container.getItem(0).isEmpty(), "El libro se quedó en " + block + " al cerrarlo");
                test.expectBookInPlace("tras cerrar " + block);
                check(test.takeBook().getHoverName().getString().equals("Ceniza"), "Al volver perdió su nombre");
                BookKeeping.check(test.player);
                test.level.removeBlockEntity(pos);
                test.level.removeBlock(pos, false);
            }
            check(test.book().hasPage(40) && test.book().pageCount() == 4, "Se perdió una página");
        }
        helper.succeed();
    }

    /** Las copias que ya existan desaparecen al tocarlas, sin perder páginas. */
    @GameTest(template = "vacio")
    public static void lasCopiasDesaparecenAlTocarlas(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.book().sew(40);
            BlockPos pos = BlockPos.containing(test.spot).north(2);
            test.level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
            Container chest = (Container) test.level.getBlockEntity(pos);
            chest.setItem(3, new ItemStack(CodeCinis.BOOK.get()));
            chest.setItem(4, new ItemStack(Items.APPLE, 5));

            // La toma con el cursor.
            test.player.openMenu((MenuProvider) test.level.getBlockEntity(pos));
            test.player.containerMenu.clicked(3, 0, ClickType.PICKUP, test.player);
            check(test.player.containerMenu.getCarried().is(CodeCinis.BOOK.get()), "No tomó la copia");
            BookKeeping.check(test.player);
            check(test.player.containerMenu.getCarried().isEmpty(), "La copia siguió en el cursor");
            test.expectBookInPlace("tras tomar una copia con el cursor");

            // La pasa al inventario con mayúsculas y clic.
            chest.setItem(3, new ItemStack(CodeCinis.BOOK.get()));
            test.player.containerMenu.clicked(3, 0, ClickType.QUICK_MOVE, test.player);
            test.player.closeContainer();
            test.expectBookInPlace("tras pasar una copia al inventario");
            check(chest.getItem(4).getCount() == 5, "Tocó otra cosa del cofre");

            // Un cofre roto con una copia dentro no la deja en el suelo.
            chest.setItem(3, new ItemStack(CodeCinis.BOOK.get()));
            test.level.destroyBlock(pos, true);
            check(test.booksIn(test.level) == 0, "Al romper el cofre, la copia quedó en el suelo");
            check(test.outside(Items.APPLE) == 5, "Las manzanas sí debían caer");

            // Una copia en un marco desaparece al tocarlo; y el libro no entra en un marco.
            ItemFrame frame = new ItemFrame(test.level, pos, Direction.UP);
            frame.setItem(new ItemStack(CodeCinis.BOOK.get()), false);
            test.level.addFreshEntity(frame);
            test.player.interactOn(frame, InteractionHand.MAIN_HAND);
            check(frame.getItem().isEmpty(), "La copia siguió en el marco");
            test.placeBook(0);
            test.player.getInventory().selected = 0;
            test.player.interactOn(frame, InteractionHand.MAIN_HAND);
            check(frame.getItem().isEmpty(), "El libro entró en el marco");
            test.expectBookInPlace("tras intentar ponerlo en un marco");
            frame.discard();

            // Ninguno queda tirado en el mundo.
            ItemEntity loose = new ItemEntity(test.level, test.spot.x, test.spot.y + 1, test.spot.z, new ItemStack(CodeCinis.BOOK.get()));
            test.level.addFreshEntity(loose);
            check(test.booksIn(test.level) == 0, "Un libro quedó tirado en el mundo");
            check(test.book().hasPage(40) && test.book().pageCount() == 4, "Se perdió una página");
        }
        helper.succeed();
    }

    /** Si desaparece de su lugar, vuelve: el jugador nunca se queda sin libro. */
    @GameTest(template = "vacio")
    public static void siFaltaElLibroVuelve(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.takeBook();
            check(test.carried() == 0, "Debía quedar sin libro");
            BookKeeping.check(test.player);
            test.expectBookInPlace("tras perderlo");
            test.player.getInventory().setItem(5, new ItemStack(CodeCinis.BOOK.get()));
            test.player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(CodeCinis.BOOK.get()));
            BookKeeping.check(test.player);
            test.expectBookInPlace("tras recibir dos copias");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void elUnicoLibroNoSePuedeSoltar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            test.player.getInventory().selected = 3;
            test.player.drop(true);
            test.expectOneBook("tras soltarlo con la tecla");

            test.placeBook(3);
            test.player.containerMenu.setCarried(test.player.getInventory().removeItemNoUpdate(3));
            test.player.containerMenu.clicked(-999, 0, ClickType.PICKUP, test.player);
            test.expectOneBook("tras arrojarlo fuera del inventario");

            test.player.getInventory().setItem(5, new ItemStack(Items.APPLE));
            test.player.getInventory().selected = 5;
            test.player.drop(true);
            check(test.player.getInventory().countItem(Items.APPLE) == 0, "Una manzana sí debe poder soltarse");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void sinEspacioElLibroNoCaeAlSuelo(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Inventory inventory = test.player.getInventory();
            test.takeBook();
            inventory.clearContent();
            for (int slot = 0; slot < inventory.items.size(); slot++) {
                inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            test.rejoin();
            check(test.outside() == 0, "El libro cayó al suelo por falta de espacio");
            check(test.player.getInventory().countItem(Items.DIRT) == 36 * 64, "Se perdió tierra");
            test.expectOneBook("con el inventario lleno: va a su propio lugar");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void conElInventarioLlenoTampocoCae(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Inventory inventory = test.player.getInventory();
            test.placeBook(3);
            test.player.containerMenu.setCarried(inventory.removeItemNoUpdate(3));
            for (int slot = 0; slot < inventory.items.size(); slot++) {
                inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            test.player.containerMenu.clicked(-999, 0, ClickType.PICKUP, test.player);
            test.expectOneBook("con el inventario lleno");
            check(inventory.countItem(Items.DIRT) + test.outside(Items.DIRT) == 36 * 64, "Se perdió tierra");
        }
        helper.succeed();
    }

    /**
     * Otro mod guarda el inventario al morir y lo devuelve al reaparecer, como el Amuleto de Conservación de Twilight
     * Forest: su libro vuelve y no debe llegar otro. Este aviso se registra después que el de Code Cinis, el peor caso.
     */
    @GameTest(template = "vacio")
    public static void otroModDevuelveElInventario(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.placeBook(3);
            List<ItemStack> kept = new ArrayList<>();
            Consumer<LivingDeathEvent> takes = event -> {
                if (event.getEntity() == test.player) {
                    kept.add(test.player.getInventory().removeItemNoUpdate(3));
                }
            };
            Consumer<PlayerEvent.PlayerRespawnEvent> returns = event -> {
                if (event.getEntity().getUUID().equals(test.player.getUUID())) {
                    event.getEntity().getInventory().setItem(3, kept.get(0));
                }
            };
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, LivingDeathEvent.class, takes);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerEvent.PlayerRespawnEvent.class, returns);
            try {
                test.die();
            } finally {
                MinecraftForge.EVENT_BUS.unregister(takes);
                MinecraftForge.EVENT_BUS.unregister(returns);
            }
            test.expectOneBook("cuando otro mod devuelve el inventario");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void losDatosDeUnaVersionMasNuevaSobreviven(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            CompoundTag future = test.data().serializeNBT();
            future.putByte("v", (byte) 99);
            future.putString("algo_nuevo", "x");
            test.data().deserializeNBT(future.copy());
            test.rejoin();
            check(test.data().serializeNBT().equals(future), "Se dañaron al salir y volver");
            test.die();
            check(test.data().serializeNBT().equals(future), "Se dañaron al morir");
            test.expectOneBook("con datos de una versión más nueva");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void elLibroVaASuLugar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            test.expectBookInPlace("al entrar por primera vez");
            test.placeBook(7);
            test.rejoin();
            test.expectBookInPlace("si estaba en el inventario");
            for (int time = 0; time < 2; time++) {
                test.die();
                test.expectBookInPlace("tras morir");
                test.kill();
                test.rejoin();
                test.respawn();
                test.expectBookInPlace("tras salir muerto, volver y reaparecer");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void cambiarDeDimensionConElLibroEnSuLugar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
            for (int time = 0; time < 2; time++) {
                test.travel(nether);
                test.expectBookInPlace("en otra dimensión");
                check(test.booksIn(nether) == 0, "Quedó un libro suelto en la otra dimensión");
                test.travel(helper.getLevel());
                test.expectBookInPlace("al volver");
            }
            test.travel(nether);
            test.die();
            test.expectBookInPlace("tras morir en otra dimensión");
            check(test.booksIn(nether) == 0, "Quedó un libro donde murió");
            test.travel(nether);
            test.rejoin();
            test.expectBookInPlace("tras salir en otra dimensión y volver");
        }
        helper.succeed();
    }

    /** Con {@code -PconCurios}: el libro en otra ranura que también lo admita. */
    @GameTest(template = "vacio")
    public static void morirConElLibroEnUnaRanuraDeCurios(GameTestHelper helper) {
        withCurios(helper, test -> {
            for (int time = 1; time <= 2; time++) {
                test.player.getInventory().setItem(10, new ItemStack(Items.DIAMOND_SWORD));
                CuriosSlots.put(test.player, "ring", new ItemStack(Items.DIAMOND));
                test.die();
                test.expectOneBookInCurios("tras morir " + time + " vez/veces");
                check(test.outside(Items.DIAMOND_SWORD) == time, "Falta una espada en la tumba o en el suelo");
                check(test.outside(Items.DIAMOND) == time, "Lo demás de Curios debía soltarse como siempre");
            }
        });
    }

    @GameTest(template = "vacio")
    public static void salirYVolverConElLibroEnCurios(GameTestHelper helper) {
        withCurios(helper, test -> {
            test.rejoin();
            test.expectOneBookInCurios("tras salir y volver");
            test.kill();
            test.rejoin();
            test.respawn();
            test.expectOneBookInCurios("tras salir muerto, volver y reaparecer");
        });
    }

    @GameTest(template = "vacio")
    public static void keepInventoryConElLibroEnCurios(GameTestHelper helper) {
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        rule.set(true, helper.getLevel().getServer());
        try {
            withCurios(helper, test -> {
                test.die();
                test.expectOneBookInCurios("con keepInventory");
            });
        } finally {
            rule.set(false, helper.getLevel().getServer());
        }
    }

    @GameTest(template = "vacio")
    public static void unLibroEnCuriosYOtroEnElInventarioQuedaUno(GameTestHelper helper) {
        withCurios(helper, test -> {
            test.player.getInventory().setItem(20, new ItemStack(CodeCinis.BOOK.get()));
            test.die();
            test.expectOneBookInCurios("tras morir con una copia en el inventario");
        });
    }

    private static void withCurios(GameTestHelper helper, Consumer<TestPlayer> then) {
        if (ModList.get().isLoaded("curios")) {
            try (TestPlayer test = new TestPlayer(helper)) {
                test.placeBook(3);
                CuriosSlots.put(test.player, "charm", test.player.getInventory().removeItemNoUpdate(3));
                then.accept(test);
            }
        }
        helper.succeed();
    }

    /** Muere con el libro en {@code slot} y con otros objetos, que deben seguir existiendo fuera del jugador. */
    private static void dieWithBookIn(GameTestHelper helper, int slot, int times) {
        try (TestPlayer test = new TestPlayer(helper)) {
            for (int time = 1; time <= times; time++) {
                test.placeBook(slot);
                test.player.getInventory().setItem(10, new ItemStack(Items.DIAMOND_SWORD));
                test.player.getInventory().setItem(11, new ItemStack(Items.APPLE, 7));
                test.die();
                test.expectOneBook("tras morir " + time + " vez/veces, casilla " + slot);
                check(test.outside(Items.DIAMOND_SWORD) == time, "Falta una espada en la tumba o en el suelo");
                check(test.outside(Items.APPLE) == 7 * time, "Faltan manzanas en la tumba o en el suelo");
            }
            if (ModList.get().isLoaded("gravestone")) {
                check(test.graves() == times, "Se esperaban " + times + " tumbas y hay " + test.graves());
            }
        }
        helper.succeed();
    }

    static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
