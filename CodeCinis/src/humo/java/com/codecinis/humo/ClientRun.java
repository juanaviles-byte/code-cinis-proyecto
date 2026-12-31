package com.codecinis.humo;

import com.codecinis.CodeCinis;
import com.codecinis.book.BookSync;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.client.ArcaneBridge;
import com.codecinis.client.BookClient;
import com.codecinis.client.BookScreen;
import com.codecinis.client.BookmarkWheel;
import com.codecinis.client.BrasaBar;
import com.codecinis.client.ClientBook;
import com.codecinis.client.ClientPrefs;
import com.codecinis.client.LiveBook;
import com.codecinis.client.Muestrario;
import com.codecinis.client.fx.Fx;
import com.codecinis.client.libro.Bars;
import com.codecinis.client.libro.BookSounds;
import com.codecinis.client.libro.Library;
import com.codecinis.client.libro.Pose;
import com.codecinis.client.libro.Tomo;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.Pillar;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.Definitions;
import com.codecinis.magic.CandleLights;
import com.codecinis.magic.SparkEntity;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

/** Juega una partida mínima sin manos: crea un mundo, abre el libro, muere, sale y vuelve. Escribe humo.txt y cierra. */
final class ClientRun {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String WORLD = "humo";
    /** Opcional: un mundo guardado por una versión anterior de esta misma prueba. */
    private static final String OLD_WORLD = "antiguo";
    private static final int[] PAGES = {254, 255, 256, 1023};
    private static final int TIMEOUT_TICKS = 20 * 90;

    private final Minecraft mc = Minecraft.getInstance();
    private final List<String> report = new ArrayList<>();
    private final List<Step> steps = new ArrayList<>();
    private int current;
    private int ticks;
    private List<BlockPos> lights = List.of();
    private boolean failed;
    private long frames;
    private long countedFrames;
    private long countedSince;
    private double closedFps;
    /** Ticks del juego desde que empezó la prueba, para medir cuánto dura algo entre un paso y otro. */
    private long clock;
    private long sparkSeenAt;
    private int emberBeforeFlash;

    private record Step(String name, int minTicks, BooleanSupplier ready, Runnable then) {
    }

    static void start() {
        ClientRun run = new ClientRun();
        run.plan();
        MinecraftForge.EVENT_BUS.addListener(run::onTick);
        MinecraftForge.EVENT_BUS.addListener(run::onFrame);
    }

    private void step(String name, int minTicks, BooleanSupplier ready, Runnable then) {
        steps.add(new Step(name, minTicks, ready, then));
    }

    private void plan() {
        if (Files.exists(mc.gameDirectory.toPath().resolve("saves").resolve(OLD_WORLD))) {
            step("Llega al menú con un mundo antiguo", 20, () -> mc.screen instanceof TitleScreen,
                    () -> mc.createWorldOpenFlows().loadLevel(mc.screen, OLD_WORLD));
            step("Abre el mundo antiguo", 60, this::playing, () -> {
                checkData("en un mundo guardado sin versión");
                leave();
            });
        }
        step("Llega al menú principal", 20,
                () -> mc.screen instanceof TitleScreen && mc.getSingleplayerServer() == null, this::createWorld);
        step("Entra a un mundo nuevo", 60, this::playing, () -> {
            check("El libro aparece en el inventario", CodeCinisItem.isCarriedBy(server()));
            Definitions.ALL.forEach(loader -> check("Lee " + loader.folder(), !loader.all().isEmpty()));
            CodeCinisPlayerData data = data();
            data.evolveTo(2, Pillar.ALQUIMIA.bit());
            data.evolveTo(11, Pillar.ALQUIMIA.bit() | Pillar.OFICIO.bit());
            data.setDebt(17, 1000L);
            CodeCinisColecciones all = CodeCinisColecciones.get(mc.getSingleplayerServer());
            for (int page : PAGES) {
                all.of(server().getUUID()).sew(page);
            }
            all.of(server().getUUID()).setTorn(1023, true);
            data.setBookmark(0, false, 254);
            data.setBookmark(0, true, 255);
            data.setBookmark(5, false, 256);
            data.setBookmark(5, true, 1023);
            data.setBookmark(2, false, 0);
            data.setBookmark(2, true, 1);
            all.setDirty();
            BookSync.send(server());
            command("time set 13500");
            check("Dos páginas con el mismo index se rechazan sin cerrar el juego",
                    Definitions.PAGES.get(page("humo_repetida_a")) == null
                            && Definitions.PAGES.get(page("humo_repetida_b")) == null
                            && Definitions.PAGES.get(page("chispa")) != null);
            screenshot("mundo.png");
            startCounting();
        });
        step("Mide con el libro cerrado", 80, () -> true, () -> {
            closedFps = framesPerSecond();
            press();
        });
        step("La tecla abre el libro", 5, () -> mc.screen instanceof BookScreen, () -> { });
        step("Escribe la nota", 30, () -> true, () -> {
            check("El juego queda en pausa", mc.isPaused());
            screenshot("libro.png");
            startCounting();
        });
        step("Mide con el libro abierto", 80, () -> true, () -> report.add(String.format(java.util.Locale.ROOT,
                "DATO  Cuadros por segundo con el libro cerrado: %.0f; abierto: %.0f "
                        + "(juego de desarrollo, mundo plano, sin otros mods)", closedFps, framesPerSecond())));
        step("Se cierra con Escape", 3, () -> true, () -> {
            mc.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
            check("Escape cierra el libro", mc.screen == null);
            press();
        });
        step("Se vuelve a abrir", 5, () -> mc.screen instanceof BookScreen, () -> {
            mc.screen.keyPressed(BookClient.OPEN_BOOK.getKey().getValue(), 0, 0);
            check("La misma tecla lo cierra", mc.screen == null);
        });
        playWithTheBook();
        step("Antes de morir", 5, this::playing, () -> server().getServer().execute(() -> server().kill()));
        step("Muere", 10, () -> mc.screen instanceof DeathScreen, () -> mc.player.respawn());
        step("Reaparece", 40, this::playing, () -> {
            checkData("tras morir");
            checkOneBook("tras morir");
            check("Al morir el libro queda guardado", !ClientBook.isActive());
            mc.player.connection.sendCommand("time set 13500");
            server().getServer().execute(() -> server().getInventory().setItem(0, new ItemStack(CodeCinis.BOOK.get())));
        });
        step("Una copia en el inventario desaparece sola", 30,
                () -> playing() && server().getInventory().countItem(CodeCinis.BOOK.get()) == 0 && bookSlot(mc.player) < 0, () -> {
                    checkOneBook("tras recibir una copia");
                    server().getServer().execute(this::takeBook);
                });
        step("Si le quitan el libro, vuelve solo", 30, () -> playing() && CodeCinisItem.isCarriedBy(server()), () -> {
            checkOneBook("tras quitárselo");
            lights = findLights();
            check("Hay luces de Candil encendidas al salir: " + lights.size(), !lights.isEmpty());
            leave();
        });
        step("Sale al menú", 20, () -> mc.screen instanceof TitleScreen && mc.getSingleplayerServer() == null,
                () -> mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD));
        step("Vuelve a entrar", 60, this::playing, () -> {
            checkData("tras salir y volver");
            checkOneBook("tras salir y volver");
            check("Ninguna luz quedó en el mundo al salir", findLights().isEmpty()
                    && lights.stream().noneMatch(pos -> server().serverLevel().getBlockState(pos).is(CodeCinis.CANDLE_LIGHT.get())));
        });
    }

    private void leave() {
        mc.level.disconnect();
        mc.clearLevel(new GenericDirtMessageScreen(Component.literal("Guardando")));
        mc.setScreen(new TitleScreen());
    }

    private void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            frames++;
        }
    }

    private void startCounting() {
        countedFrames = frames;
        countedSince = System.nanoTime();
    }

    private double framesPerSecond() {
        return (frames - countedFrames) * 1e9 / (System.nanoTime() - countedSince);
    }

    private static ResourceLocation page(String name) {
        return ResourceLocation.fromNamespaceAndPath("codecinis", name);
    }

    private void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || current > steps.size()) {
            return;
        }
        // Mantener un botón se cancela si la ventana pierde el foco, y Windows no siempre se lo da a una ventana que se
        // abre sola: la prueba fallaba según qué más se estuviera usando. Aquí el juego cree que lo tiene siempre.
        mc.setWindowActive(true);
        if (current == steps.size() || failed) {
            finish();
            return;
        }
        Step step = steps.get(current);
        ticks++;
        clock++;
        if (ticks > TIMEOUT_TICKS) {
            check(step.name + " (pantalla: " + mc.screen + ")", false);
            failed = true;
        } else if (ticks >= step.minTicks && step.ready.getAsBoolean()) {
            check(step.name, true);
            ticks = 0;
            current++;
            try {
                step.then.run();
            } catch (RuntimeException e) {
                LOGGER.error("Falló el paso {}", step.name, e);
                check(step.name + ": " + e, false);
                failed = true;
            }
        }
    }

    private void finish() {
        current = steps.size() + 1;
        long bad = report.stream().filter(line -> line.startsWith("FALLA")).count();
        long good = report.stream().filter(line -> line.startsWith("OK")).count();
        report.add("RESULTADO: " + good + " bien, " + bad + " mal");
        try {
            Files.write(mc.gameDirectory.toPath().resolve("humo.txt"), report);
        } catch (IOException e) {
            LOGGER.error("No se pudo escribir humo.txt", e);
        }
        mc.stop();
    }

    private void check(String what, boolean ok) {
        report.add((ok ? "OK    " : "FALLA ") + what);
        LOGGER.info("[humo] {}", report.get(report.size() - 1));
    }

    private void checkData(String when) {
        CodeCinisPlayerData data = data();
        check("La clase y su origen se conservan " + when, data.archetype() == 11 && data.origin() == 2);
        check("El eco y la Deuda se conservan " + when, data.hasEcho(Pillar.ALQUIMIA) && data.debt() == 17);
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(mc.getSingleplayerServer()).of(server().getUUID());
        for (int page : PAGES) {
            check("La página " + page + " se conserva " + when, book.hasPage(page));
        }
        check("Se suman solo Chispa, Candil y Aliento de Brasa " + when,
                book.pageCount() == PAGES.length + 3 && book.hasPage(0) && book.hasPage(1) && book.hasPage(2));
        check("La página arrancada se conserva " + when, book.isTorn(1023) && !book.isTorn(256));
        check("Los marcapáginas 254, 255, 256 y 1023 se conservan " + when,
                data.bookmark(0, false) == 254 && data.bookmark(0, true) == 255
                        && data.bookmark(5, false) == 256 && data.bookmark(5, true) == 1023
                        && data.bookmark(4, false) == CodeCinisPlayerData.NO_PAGE);
    }

    /** Uno en el servidor, uno en la pantalla del jugador y ninguno en el suelo. */
    private void checkOneBook(String when) {
        int onServer = server().getInventory().countItem(CodeCinis.BOOK.get()) + (keptBook() ? 1 : 0)
                + (ModList.get().isLoaded("curios") ? CuriosSlots.count(server(), CodeCinis.BOOK.get()) : 0);
        int onClient = CodeCinisItem.isCarriedBy(mc.player) ? 1 : 0;
        long onGround = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item && item.getItem().is(CodeCinis.BOOK.get())) {
                onGround++;
            }
        }
        check("Un solo libro " + when + " (servidor " + onServer + ", cliente " + onClient + ", suelo " + onGround + ")",
                onServer == 1 && onClient == 1 && onGround == 0);
    }

    private static int bookSlot(Player player) {
        return player.getInventory().findSlotMatchingItem(new ItemStack(CodeCinis.BOOK.get()));
    }

    private boolean playing() {
        return mc.level != null && mc.player != null && mc.player.isAlive() && mc.screen == null && server() != null;
    }

    private ServerPlayer server() {
        return mc.getSingleplayerServer() == null || mc.player == null ? null
                : mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    private CodeCinisPlayerData data() {
        return server().getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new);
    }

    private void press() {
        press(BookClient.OPEN_BOOK);
    }

    private static void press(KeyMapping key) {
        KeyMapping.click(key.getKey());
    }

    private void command(String line) {
        MinecraftServer running = mc.getSingleplayerServer();
        running.execute(() -> running.getCommands().performPrefixedCommand(running.createCommandSourceStack().withSuppressedOutput(), line));
    }

    private boolean keptBook() {
        return CodeCinisColecciones.get(mc.getSingleplayerServer()).of(server().getUUID()).keptBook() != null;
    }

    /** En el servidor: quita el libro de su lugar. */
    private ItemStack takeBook() {
        if (keptBook()) {
            CodeCinisColecciones all = CodeCinisColecciones.get(mc.getSingleplayerServer());
            all.of(server().getUUID()).setKeptBook(null);
            all.setDirty(); // sin esto el archivo del mundo conserva el libro y al volver habría dos
            return new ItemStack(CodeCinis.BOOK.get());
        }
        return CuriosSlots.take(server(), CodeCinis.BOOK.get());
    }

    /** Reaparecer es al azar, hasta 20 bloques más allá, y la luz queda a 16: buscar más cerca fallaba a veces. */
    private List<BlockPos> findLights() {
        List<BlockPos> found = new ArrayList<>();
        BlockPos center = server().blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-40, -4, -40), center.offset(40, 24, 40))) {
            if (server().serverLevel().getBlockState(pos).is(CodeCinis.CANDLE_LIGHT.get())) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private void look(float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
    }

    /** L1 o R1, como los envía Arcane Controller. */
    private static boolean scroll(double delta) {
        return MinecraftForge.EVENT_BUS.post(new InputEvent.MouseScrollingEvent(delta, false, false, false, 0, 0));
    }

    /** Un botón del mando dentro de una pantalla del libro, por el mismo puerto que usa Arcane Controller. */
    @SuppressWarnings("unchecked")
    private static void role(String message, String role) {
        ((BiFunction<String, Object, Object>) ArcaneBridge.greeting().get("puerto")).apply(message, role);
    }

    /** La parte 1: activar, cambiar de par, lanzar, cofre, rueda, arrancar, restaurar y cambiar de dimensión. */
    private void playWithTheBook() {
        step("Guardado no se dibuja en primera persona", 10, this::playing, () -> {
            look(0, 8);
            screenshot("guardado.png");
            check("Guardado, L1 y R1 cambian de objeto como siempre", !scroll(-1) && ClientBook.state().openPair() == 0);
            press(BookClient.BOOKMARK_WHEEL);
        });
        step("Guardado, la rueda no se abre", 5, this::playing, () -> press(BookClient.ACTIVATE_BOOK));
        step("Cruceta abajo activa el libro", 20, ClientBook::isActive, () -> {
            checkBar();
            check("R1 cambia de par", scroll(-1) && ClientBook.state().openPair() == 1);
        });
        step("El servidor sabe el par", 10, () -> data().openPair() == 1, () -> {
            check("L1 vuelve al par anterior y R1 avanza otra vez", scroll(1) && ClientBook.state().openPair() == 0 && scroll(-1));
            screenshot("activo.png");
            press(mc.options.keyUse);
        });
        step("L2 lanza Candil", 15, () -> CandleLights.count(server()) == 1, () -> {
            check("Candil gasta 10 de Brasa: " + data().ember(), data().ember() == 90);
            screenshot("candil.png");
            look(40, 0);
            KeyMapping.set(mc.options.keyUse.getKey(), true);
            press(mc.options.keyUse);
        });
        step("Mantener L2 no repite", 30, () -> true, () -> {
            check("Mantener L2 lanza una sola vez: " + CandleLights.count(server()), CandleLights.count(server()) == 2);
            KeyMapping.set(mc.options.keyUse.getKey(), false);
        });
        // Sin mover la mirada: Candil apunta al mismo lugar, donde ya hay una luz.
        step("Suelta L2", 5, () -> true, () -> {
            emberBeforeFlash = data().ember();
            Fx.resetCount();
            press(mc.options.keyUse);
        });
        step("Candil donde ya hay una luz", 12, () -> true, () -> {
            check("Sobre una luz encendida Candil da un destello, sin gastar ni encender otra: Brasa " + data().ember() + ", luces "
                    + CandleLights.count(server()) + ", dibujos " + Fx.spawned(), data().ember() == emberBeforeFlash
                    && CandleLights.count(server()) == 2 && Fx.spawned() >= 1 && Fx.spawned() <= 40);
            check("R1 pasa a Chispa", scroll(-1) && ClientBook.state().openPair() == 2);
            look(0, -5);
        });
        step("Apunta con Chispa", 10, () -> true, () -> {
            Fx.resetCount();
            press(mc.options.keyUse);
        });
        // Chispa cruza sus doce bloques en un quinto de segundo: no se espera un tiempo fijo, se mira en cada tick.
        step("Lanza Chispa", 1, () -> sparks(true) >= 1 || ticks >= 20, () -> {
            check("La línea de Chispa se ve en el cliente mientras vuela", sparks(true) >= 1);
            screenshot("chispa.png");
            sparkSeenAt = clock;
        });
        step("La línea de Chispa y su repetición se van", 1, () -> sparks(false) == 0 || ticks >= 40, () -> {
            // La línea dura 4 ticks; la repetición espera 5 junto al jugador y vuela otros 4.
            check("Chispa y su repetición desaparecen en menos de un segundo: " + (clock - sparkSeenAt) + " ticks",
                    sparks(false) == 0 && clock - sparkSeenAt <= 20);
            BlockPos front = server().blockPosition().south(2);
            command("setblock " + front.getX() + " " + front.getY() + " " + front.getZ() + " chest");
            look(0, 32);
        });
        step("Mira un cofre", 40, () -> true, () -> {
            check("Lanzó Chispa y su repetición gastando 5: " + data().ember(), data().debt() == 17);
            check("El cofre está en la lista corta", BookClient.isUsable(mc.hitResult));
            press(mc.options.keyUse);
        });
        step("Con el libro activo, L2 abre el cofre", 5, () -> mc.screen instanceof ContainerScreen, () -> {
            check("El libro sigue activo", ClientBook.isActive());
            check("Chispa y su repetición no pasan de 40 dibujos: " + Fx.spawned(), Fx.spawned() > 0 && Fx.spawned() <= 40);
            server().getServer().execute(() -> server().containerMenu.getSlot(0).set(takeBook()));
        });
        step("Guardado en el cofre, vuelve a su ranura", 30, () -> mc.screen instanceof ContainerScreen && CodeCinisItem.isCarriedBy(server()), () -> {
            check("El cofre quedó sin el libro", server().containerMenu.getSlot(0).getItem().isEmpty());
            checkOneBook("tras guardarlo en un cofre");
            mc.player.closeContainer();
        });
        // Sin apretar nada: si estaba activo cuando salió de su ranura, al volver sigue activo.
        step("Al volver a su ranura sigue activo, sin traerlo de nuevo", 40, () -> ClientBook.isActive() && mc.screen == null,
                () -> press(BookClient.BOOKMARK_WHEEL));
        step("Cruceta izquierda abre la rueda", 5, () -> mc.screen instanceof BookmarkWheel, () -> {
            check("La rueda no pausa", !mc.isPaused());
            check("La rueda tiene el dibujo de Chispa y el de Candil", Library.flat(LiveBook.book(), "codecinis:chispa", 0, 0) != null
                    && Library.flat(LiveBook.book(), "codecinis:candil", 0, 0) != null);
            screenshot("rueda.png");
            role("pulsar", "izquierda");
            role("soltar", "izquierda");
            check("Soltar no elige", mc.screen instanceof BookmarkWheel && ClientBook.state().openPair() == 2);
            role("pulsar", "volver");
            check("Círculo cierra sin elegir", mc.screen == null && ClientBook.state().openPair() == 2);
            press(BookClient.BOOKMARK_WHEEL);
        });
        step("Vuelve a abrir la rueda", 5, () -> mc.screen instanceof BookmarkWheel, () -> {
            role("pulsar", "izquierda");
            role("pulsar", "aceptar");
            check("Cruz elige el par", mc.screen == null && ClientBook.state().openPair() == 0);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            look(150, 10);
        });
        step("Tercera persona, activo", 20, this::playing, () -> {
            screenshot("tercera-activo.png");
            press(BookClient.ACTIVATE_BOOK);
        });
        step("Cruceta abajo lo guarda", 20, () -> !ClientBook.isActive(), () -> {
            screenshot("tercera-guardado.png");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            press();
        });
        step("Panel táctil abre el libro", 5, () -> mc.screen instanceof BookScreen, () -> {
            checkArcane();
            screenshot("hoy.png");
            role("pulsar", "secundaria");
        });
        step("Cuadrado abre el muestrario", 5, () -> mc.screen instanceof Muestrario, () -> {
            check("El muestrario trae solo los cinco libros del lote: " + Library.books(), Library.books().size() == 5
                    && Library.books().get(0).equals(Library.FIRST));
            check("Los sonidos comunes existen: " + BookSounds.missing(BookSounds.defaults()), BookSounds.missing(BookSounds.defaults()).isEmpty());
            for (String book : Library.books()) {
                for (int thickness = 1; thickness <= 5; thickness++) {
                    for (int rank = 1; rank <= 5; rank++) {
                        Tomo tomo = Library.tomo(book, thickness, rank);
                        check("Se arma " + book + " con grosor " + thickness + " y rango " + rank + ", con " + (tomo == null ? 0 : tomo.boxCount())
                                + " cajas", tomo != null && tomo.id().equals(book) && tomo.boxCount() <= 40);
                    }
                }
                Tomo tomo = Library.tomo(book, 3, 1);
                check("Los sonidos de " + book + " existen: " + BookSounds.missing(tomo.sounds()), BookSounds.missing(tomo.sounds()).isEmpty());
            }
            check("Existe la mezcla de sonidos de negarse", BookSounds.defaults().has("negarse"));
            checkForcedStyle();
            role("pulsar", "cinta_siguiente");
            role("pulsar", "aceptar");
        });
        step("En el muestrario, Cruz abre el libro", 20, () -> mc.screen instanceof Muestrario muestrario && muestrario.actor().open(1) > 0.99F, () -> {
            role("pulsar", "siguiente");
            screenshot("muestrario.png");
        });
        step("En el muestrario, R2 lanza", 3, () -> mc.screen instanceof Muestrario muestrario && muestrario.actor().cast(1) >= 0,
                () -> ((Muestrario) mc.screen).set("negarse", ""));
        step("En el muestrario, el libro se niega", 6, () -> mc.screen instanceof Muestrario, () -> {
            Pose pose = ((Muestrario) mc.screen).actor().pose(1, new Pose());
            check("Al negarse se cierra y se apaga, sin mensaje: avance " + pose.refuse + ", apagado " + pose.dull,
                    pose.refuse > 0 && pose.refuse < 1 && pose.dull >= 0.8F);
        });
        // Seis ticks antes y catorce ahora: veinte. Negarse dura 18.
        step("En el muestrario, negarse termina", 14, () -> mc.screen instanceof Muestrario, () -> {
            check("Negarse dura menos de un segundo y el libro vuelve", ((Muestrario) mc.screen).actor().pose(1, new Pose()).refuse < 0);
            for (int i = 0; i < 4; i++) {
                role("pulsar", "cinta_siguiente");
                role("pulsar", "abajo");
                role("pulsar", "derecha");
            }
            role("pulsar", "volver");
        });
        step("Círculo cierra el muestrario", 5, () -> mc.screen == null, () -> {
            check("Lo elegido en el muestrario no cambia el libro del jugador", !LiveBook.showing());
            check("Tras ver los cinco libros quedan cargados a lo más cuatro dibujos de barra: " + Bars.loaded(),
                    Bars.loaded() >= 1 && Bars.loaded() <= 4);
            press();
        });
        step("Vuelve a abrir el libro", 5, () -> mc.screen instanceof BookScreen, () -> {
            checkBackCover();
            role("pulsar", "cinta_siguiente");
        });
        step("R1 pasa a la cinta Páginas", 5, () -> true, () -> {
            screenshot("paginas.png");
            role("pulsar", "principal");
        });
        step("Mantiene Triángulo un segundo", 20, () -> true, () -> {
            role("soltar", "principal");
            check("Soltar antes cancela", mc.screen instanceof BookScreen && !ClientBook.state().torn().get(0));
            role("pulsar", "principal");
            role("reinicio", "");
        });
        step("El mando se desconecta mientras mantenía Triángulo", 35, () -> true, () -> {
            check("Si el mando suelta todo, lo que mantenía se cancela", mc.screen instanceof BookScreen && !ClientBook.state().torn().get(0));
            // Con el teclado: debe servir aunque Arcane Controller esté instalado y el mando apagado.
            mc.screen.keyPressed(GLFW.GLFW_KEY_R, 0, 0);
            role("reinicio", "");
        });
        step("Arranca la página", 31, this::playing, () -> { });
        step("La página queda rota", 10, () -> ClientBook.state().torn().get(0), () -> {
            server().getInventory().setItem(9, new ItemStack(Items.CHARCOAL));
            server().getInventory().setItem(10, new ItemStack(Items.INK_SAC));
        });
        step("Recibe carbón y tinta", 20, () -> mc.player.getInventory().countItem(Items.INK_SAC) == 1, this::press);
        step("Abre la página rota", 15, () -> mc.screen instanceof BookScreen, () -> {
            screenshot("rota.png");
            mc.screen.keyPressed(GLFW.GLFW_KEY_R, 0, 0);
        });
        step("La restaura con el juego en pausa", 45, () -> !ClientBook.state().torn().get(0), () -> {
            check("Seguir apretando no la vuelve a arrancar", mc.screen instanceof BookScreen && mc.isPaused());
            check("Gastó el carbón y la tinta", server().getInventory().countItem(Items.CHARCOAL) == 0
                    && server().getInventory().countItem(Items.INK_SAC) == 0);
            role("pulsar", "abrir");
            check("Panel táctil cierra el libro", mc.screen == null);
            // Sin cargar antes la zona, «fill» no hace nada y el jugador cae.
            for (String line : List.of("forceload add -2 -2 2 2", "fill -2 99 -2 2 104 2 air", "fill -2 98 -2 2 98 2 stone", "fill -2 105 -2 2 105 2 stone")) {
                command("execute in minecraft:the_nether run " + line);
            }
            command("execute in minecraft:the_nether run tp @a 0 99 0");
        });
        step("Cambia de dimensión", 60, () -> playing() && mc.level.dimension() == Level.NETHER, () -> {
            check("Hay suelo en el Nether", mc.level.getBlockState(new BlockPos(0, 98, 0)).is(Blocks.STONE));
            checkOneBook("en el Nether");
            check("El libro sabe sus páginas en el Nether", ClientBook.state().pages().get(0) && ClientBook.state().pages().get(1));
            command("execute in minecraft:overworld run tp @a 0 -60 0");
        });
        step("Vuelve al mundo", 60, () -> playing() && mc.level.dimension() == Level.OVERWORLD, () -> checkOneBook("al volver del Nether"));
    }

    /** Líneas de Chispa a la vista en el cliente; con {@code flying}, solo la principal, que vuela desde el primer tick. */
    private long sparks(boolean flying) {
        long found = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof SparkEntity spark && (!flying || !spark.isWeak())) {
                found++;
            }
        }
        return found;
    }

    /** La barra de Brasa en pantalla: a la vista con el libro activo, a un lado de la barra de objetos y sin taparla. */
    private void checkBar() {
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        int[] place = BrasaBar.LAST_PLACE;
        check("La barra de Brasa está a la vista con el libro activo: " + BrasaBar.shown(), BrasaBar.shown() >= 0.99F);
        boolean beside = ClientPrefs.barLeft() ? place[0] + place[2] <= width / 2 - 91 : place[0] >= width / 2 + 91;
        check("La barra queda a un lado de la barra de objetos, sin taparla y dentro de la pantalla: " + place[0] + ", " + place[1] + ", "
                + place[2] + " por " + place[3] + " en " + width + " por " + height,
                place[2] > 0 && place[3] > 0 && beside && place[0] >= 0 && place[0] + place[2] <= width && place[1] + place[3] <= height);
        check("De los 26 dibujos de barra solo se cargan los que se usan: " + Bars.loaded(), Bars.loaded() >= 1 && Bars.loaded() <= 4);
    }

    /** La versión de los efectos es automática; las pruebas pueden obligar una y devolverla a automática. */
    private void checkForcedStyle() {
        boolean calm = ClientPrefs.calmFx();
        ClientPrefs.forceStyle(2);
        boolean forced = Fx.styleFor(0) == 2;
        ClientPrefs.forceStyle(0);
        forced &= Fx.styleFor(2) == 0;
        ClientPrefs.forceStyle(-1);
        check("La versión de los efectos se puede obligar para probar", forced);
        check("Sin obligarla es automática: intensa, y espectacular solo en lo dominado", ClientPrefs.forcedStyle() == -1
                && Fx.styleFor(0) == (calm ? 0 : 1) && Fx.styleFor(1) == (calm ? 0 : 1) && Fx.styleFor(2) == (calm ? 0 : 2));
    }

    /** La Contratapa con el mando: se baja hasta un ajuste y se cambia hacia un lado. Todo vuelve a quedar como estaba. */
    private void checkBackCover() {
        boolean left = ClientPrefs.barLeft();
        boolean big = ClientPrefs.barBig();
        role("pulsar", "cinta_siguiente");
        role("pulsar", "cinta_siguiente");
        role("pulsar", "abajo");
        role("pulsar", "abajo");
        role("pulsar", "derecha");
        boolean sideChanged = ClientPrefs.barLeft() != left;
        role("pulsar", "izquierda");
        role("pulsar", "abajo");
        role("pulsar", "derecha");
        boolean sizeChanged = ClientPrefs.barBig() != big;
        role("pulsar", "derecha");
        check("En la Contratapa, la cruceta cambia el lado y el tamaño de la barra, y los devuelve", sideChanged && sizeChanged
                && ClientPrefs.barLeft() == left && ClientPrefs.barBig() == big && mc.screen instanceof BookScreen);
        role("pulsar", "cinta_anterior");
        role("pulsar", "cinta_anterior");
    }

    /** Con {@code -PconArcane}: el enlace real, y un botón que recorre los dos mods. */
    private void checkArcane() {
        if (!ModList.get().isLoaded("arcanecontroller")) {
            return;
        }
        try {
            var field = Class.forName("com.arcanecontroller.client.ControllerHandlers").getDeclaredField("BRIDGE");
            field.setAccessible(true);
            Object bridge = field.get(null);
            var handles = bridge.getClass().getMethod("handles", Screen.class);
            check("Arcane Controller entrega sus botones a esta pantalla", (boolean) handles.invoke(bridge, mc.screen));
            check("Y a ninguna otra", !(boolean) handles.invoke(bridge, new TitleScreen()));
            // El panel táctil recién apretado, tal como lo ve Arcane Controller, recorre los dos mods y cierra el libro.
            Class<?> input = Class.forName("com.arcanecontroller.core.model.DigitalInput");
            Object touchpad = input.getField("TOUCHPAD").get(null);
            int mask = (int) input.getMethod("mask").invoke(touchpad);
            int[] counts = new int[input.getField("COUNT").getInt(null)];
            counts[(int) input.getMethod("bit").invoke(touchpad)] = 1;
            Class<?> edges = Class.forName("com.arcanecontroller.core.processing.ButtonEdges");
            var create = edges.getDeclaredConstructor(int.class, int.class, int.class, int[].class);
            create.setAccessible(true);
            Class<?> snapshot = Class.forName("com.arcanecontroller.core.model.GamepadSnapshot");
            Class<?> motion = Class.forName("com.arcanecontroller.core.config.MotionSettings");
            bridge.getClass().getMethod("tick", Minecraft.class, edges, snapshot, motion)
                    .invoke(bridge, mc, create.newInstance(mask, 0, mask, counts), null, motion.getField("DEFAULTS").get(null));
            check("El panel táctil cierra el libro desde Arcane Controller", mc.screen == null);
            BookClient.open();
        } catch (ReflectiveOperationException e) {
            check("Enlace con Arcane Controller: " + e, false);
        }
    }

    private void screenshot(String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> { });
    }

    private void createWorld() {
        mc.createWorldOpenFlows().createFreshLevel(WORLD,
                new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(),
                        WorldDataConfiguration.DEFAULT),
                new WorldOptions(1L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions());
    }
}
