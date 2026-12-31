package com.codecinis.client;

import com.codecinis.CodeCinis;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.client.libro.BookSounds;
import com.codecinis.client.libro.Library;
import com.codecinis.net.BookNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Los controles del libro. Arcane Controller asigna sus botones por el nombre de estas teclas: no cambiarlos. Con el libro
 * activo, usar (L2) lanza y la rueda del ratón (L1 y R1) cambia de par; lo demás sigue como siempre.
 */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class BookClient {
    public static final KeyMapping OPEN_BOOK = key("open_book", GLFW.GLFW_KEY_H);
    public static final KeyMapping ACTIVATE_BOOK = key("activate_book", GLFW.GLFW_KEY_J);
    public static final KeyMapping BOOKMARK_WHEEL = key("bookmark_wheel", GLFW.GLFW_KEY_K);

    /** Lo que se usa con normalidad aunque el libro esté activo. Se amplía con datos. */
    private static final TagKey<Block> USABLE_BLOCKS = TagKey.create(Registries.BLOCK, id("usar_con_libro_activo"));
    private static final TagKey<EntityType<?>> USABLE_ENTITIES = TagKey.create(Registries.ENTITY_TYPE, id("usar_con_libro_activo"));

    /** Mantener el botón no repite el conjuro: hay que soltarlo antes de lanzar otro. */
    private static boolean useHeld;

    private BookClient() {
    }

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key.codecinis." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key,
                "key.categories.codecinis");
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, name);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new BookScreen());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.phase != TickEvent.Phase.END || player == null) {
            return;
        }
        if (!minecraft.isPaused()) {
            ClientBook.tick(player);
        }
        BookSounds.tick();
        com.codecinis.client.fx.Fx.tick();
        BookLine.tick();
        RemoteBooks.tick(minecraft.level);
        if (!minecraft.isPaused()) {
            BrasaBar.tick(player);
        }
        if (!minecraft.options.keyUse.isDown()) {
            useHeld = false;
        }
        boolean open = pressed(OPEN_BOOK);
        // Para el Ingeniero, mantener la cruceta abajo cubre o guarda la piel; un toque sigue siendo el libro.
        boolean activate = com.codecinis.client.ingeniero.EntradaIngeniero.cruceta(pressed(ACTIVATE_BOOK), ACTIVATE_BOOK.isDown());
        boolean wheel = pressed(BOOKMARK_WHEEL);
        if (minecraft.screen != null) {
            return;
        }
        if (activate) {
            ClientBook.toggle(player);
        }
        if (open) {
            if (CodeCinisItem.isCarriedBy(player)) {
                open();
            } else {
                BookLine.say(Component.translatable("codecinis.book.not_with_you"));
            }
        } else if (wheel && ClientBook.isActive()) {
            minecraft.setScreen(new BookmarkWheel());
        } else if (wheel) {
            // Con el libro guardado la cruceta izquierda no abre la rueda: si lleva la clase nueva, cambia de especie.
            if (!com.codecinis.client.viva.EntradaViva.cambia() && !com.codecinis.client.soberano.EntradaSoberano.cambia()) {
                com.codecinis.client.ingeniero.EntradaIngeniero.cambia();
            }
        }
    }

    private static boolean pressed(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        return pressed;
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || !ClientBook.isActive()) {
            return;
        }
        if (!isUsable(Minecraft.getInstance().hitResult)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (!useHeld) {
                ClientBook.askAimed(Minecraft.getInstance().player, BookNetwork.Act.CAST, 0);
            }
        }
        useHeld = true;
    }

    public static boolean isUsable(@Nullable HitResult target) {
        if (target instanceof EntityHitResult entity) {
            return entity.getEntity().getType().is(USABLE_ENTITIES);
        }
        return target instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
                && Minecraft.getInstance().level.getBlockState(block.getBlockPos()).is(USABLE_BLOCKS);
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (ClientBook.isActive() && player != null && event.getScrollDelta() != 0) {
            ClientBook.nextPair(player, event.getScrollDelta() > 0 ? -1 : 1);
            event.setCanceled(true);
        }
    }

    /**
     * Las líneas breves que manda el servidor («Esta página está rota») salen por la línea propia del libro, que se puede
     * agrandar y partir por palabras. Solo las de Code Cinis: las de otros mods siguen como siempre.
     */
    @SubscribeEvent
    public static void onSystemMessage(net.minecraftforge.client.event.ClientChatReceivedEvent.System event) {
        if (event.isOverlay() && event.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents line
                && line.getKey().startsWith("codecinis.")) {
            BookLine.say(event.getMessage());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBook.forget();
        ClientSecrets.forget();
    }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_BOOK);
            event.register(ACTIVATE_BOOK);
            event.register(BOOKMARK_WHEEL);
        }

        @SubscribeEvent
        static void onOverlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) {
            event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(), "linea_del_libro", BookLine::render);
            event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(), "barra_de_brasa", BrasaBar::render);
        }

        @SubscribeEvent
        static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(CodeCinis.SPARK.get(), com.codecinis.client.fx.SparkRenderer::new);
            event.registerBlockEntityRenderer(CodeCinis.CANDLE_LIGHT_ENTITY.get(), context -> new com.codecinis.client.fx.CandleRenderer());
        }

        @SubscribeEvent
        static void onReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(new Library());
        }

        @SubscribeEvent
        static void onLayers(EntityRenderersEvent.AddLayers event) {
            FloatingBook.attach(event);
        }

        @SubscribeEvent
        static void onEnqueue(InterModEnqueueEvent event) {
            ArcaneBridge.onEnqueue(event);
        }
    }
}
