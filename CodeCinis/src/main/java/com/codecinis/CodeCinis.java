package com.codecinis;

import com.codecinis.book.BookKeeping;
import com.codecinis.book.BookSync;
import com.codecinis.book.CodeCinisItem;
import com.codecinis.compat.CuriosCompat;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.Definitions;
import com.codecinis.magic.CandleLightBlock;
import com.codecinis.magic.CandleLights;
import com.codecinis.magic.SparkEntity;
import com.codecinis.net.BookNetwork;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(CodeCinis.ID)
public final class CodeCinis {
    /* antes que nada: de esto depende que se conecta */ static { com.codecinis.core.Edicion.lee(net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()); }
    public static final String ID = "codecinis";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final RegistryObject<Item> BOOK = ITEMS.register("code_cinis", CodeCinisItem::new);

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    /** Sin objeto propio: solo la pone Candil. */
    public static final RegistryObject<Block> CANDLE_LIGHT = BLOCKS.register("luz_de_candil", CandleLightBlock::new);

    private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<com.codecinis.magic.CandleLightBlockEntity>> CANDLE_LIGHT_ENTITY =
            BLOCK_ENTITIES.register("luz_de_candil", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.codecinis.magic.CandleLightBlockEntity::new, CANDLE_LIGHT.get()).build(null));

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final RegistryObject<EntityType<SparkEntity>> SPARK = ENTITIES.register("chispa",
            () -> EntityType.Builder.<SparkEntity>of(SparkEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).noSave()
                    .noSummon().clientTrackingRange(4).updateInterval(10).build("chispa"));

    // --- El lobo y la maleza (parte 3 de la etapa 2) ---
    public static final RegistryObject<Item> FLASK = ITEMS.register("matraz_de_presion", com.codecinis.alchemy.PressureFlaskItem::new);
    public static final RegistryObject<EntityType<com.codecinis.alchemy.FlaskEntity>> FLASK_THROWN = ENTITIES.register("matraz_lanzado",
            () -> EntityType.Builder.<com.codecinis.alchemy.FlaskEntity>of(com.codecinis.alchemy.FlaskEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).noSave().noSummon().clientTrackingRange(4).updateInterval(10).build("matraz_lanzado"));
    /** Sin objeto propio: solo lo ponen las misiones. */
    public static final RegistryObject<Block> MISSION_FIRE = BLOCKS.register("fuego_de_mision", com.codecinis.story.MissionFireBlock::new);

    public static final RegistryObject<EntityType<com.codecinis.beast.CinisWolf>> WOLF = ENTITIES.register("lobo_de_cinis",
            () -> EntityType.Builder.<com.codecinis.beast.CinisWolf>of(com.codecinis.beast.CinisWolf::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.9F).clientTrackingRange(10).build("lobo_de_cinis"));

    public static final RegistryObject<EntityType<com.codecinis.beast.WanderingBramble>> BRAMBLE = ENTITIES.register("zarza_errante",
            () -> EntityType.Builder.<com.codecinis.beast.WanderingBramble>of(com.codecinis.beast.WanderingBramble::new, MobCategory.MISC)
                    .sized(1.2F, 0.7F).clientTrackingRange(8).build("zarza_errante"));

    public static final RegistryObject<EntityType<com.codecinis.story.TrailMarkEntity>> TRAIL_MARK = ENTITIES.register("marca_de_rastro",
            () -> EntityType.Builder.<com.codecinis.story.TrailMarkEntity>of(com.codecinis.story.TrailMarkEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.2F).noSummon().clientTrackingRange(3).updateInterval(20).build("marca_de_rastro"));
    /** Lo que queda de la primera misión si el jugador se lleva la ceniza. */
    public static final RegistryObject<Item> GREY_JAR = ITEMS.register("frasco_gris", () -> new Item(new Item.Properties().stacksTo(1)));

    // --- El Pedestal, el Alambique y el Sintonizador (cierre de la parte 3) ---
    public static final RegistryObject<Block> PEDESTAL = BLOCKS.register("pedestal_de_resonancia", com.codecinis.ritual.PedestalBlock::new);
    public static final RegistryObject<Item> PEDESTAL_ITEM = ITEMS.register("pedestal_de_resonancia",
            () -> new net.minecraft.world.item.BlockItem(PEDESTAL.get(), new Item.Properties()));
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<com.codecinis.ritual.PedestalBlockEntity>> PEDESTAL_ENTITY =
            BLOCK_ENTITIES.register("pedestal_de_resonancia", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.codecinis.ritual.PedestalBlockEntity::new, PEDESTAL.get()).build(null));
    public static final RegistryObject<Item> TUNER = ITEMS.register("sintonizador_de_resonancia", com.codecinis.ritual.TunerItem::new);

    /** El arma hecha en el Fogón: un solo objeto, que dibuja la pieza que lleva guardada. */
    public static final RegistryObject<Item> FORJADA = ITEMS.register("arma_forjada", com.codecinis.herreria.ArmaForjadaItem::new);

    /** La placa que deja un conjuro propio de la clase nueva: se va sola. Sin objeto. Va al final de la lista de bloques. */
    public static final RegistryObject<Block> COSTRA = BLOCKS.register("costra", com.codecinis.soberano.CostraBlock::new);

    public CodeCinis(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        BookNetwork.register();
        modBus.addListener(PlayerDataEvents::onRegisterCapabilities);
        modBus.addListener(CodeCinis::onCreativeTab);
        modBus.addListener(CodeCinis::onAttributes);

        MinecraftForge.EVENT_BUS.register(PlayerDataEvents.class);
        MinecraftForge.EVENT_BUS.register(BookKeeping.class);
        MinecraftForge.EVENT_BUS.register(BookSync.class);
        MinecraftForge.EVENT_BUS.register(CandleLights.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.magic.Fights.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.mind.Percepcion.class);
        com.codecinis.magic.Spells.listen();
        MinecraftForge.EVENT_BUS.addListener(Definitions::onReload);
        MinecraftForge.EVENT_BUS.addListener(com.codecinis.core.data.PaginasDelAnfitrion::alSincronizar);
        com.codecinis.core.data.PaginasDelAnfitrion.conecta();
        com.codecinis.story.StoryNetwork.register();
        MinecraftForge.EVENT_BUS.register(com.codecinis.story.StoryEvents.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.alchemy.PressureFlaskItem.class);
        // La clase nueva, que se prueba desde el Muestrario.
        com.codecinis.soberano.Formas.TODAS.register(modBus);
        modBus.addListener(com.codecinis.soberano.Formas::atributos);
        com.codecinis.soberano.RedSoberano.registra();
        MinecraftForge.EVENT_BUS.register(com.codecinis.soberano.Soberano.class);
        com.codecinis.ingeniero.RedIngeniero.registra();
        com.codecinis.ingeniero.FormasIngeniero.TODAS.register(modBus);
        com.codecinis.herreria.RedHerreria.registra();
        com.codecinis.maestro.RegistroMaestro.conecta(modBus);
        com.codecinis.sonido.Sonidos.conecta(modBus);
        com.codecinis.viva.Vivas.conecta(modBus);
        com.codecinis.nexo.RedPedidos.registra();
        com.codecinis.mas.Registro.conecta(modBus);
        com.codecinis.objetos.Minas.conecta(modBus);
        com.codecinis.animales.Animales.conecta(modBus);
        com.codecinis.mas.EdicionDelMundo.conecta(modBus);
        MinecraftForge.EVENT_BUS.register(com.codecinis.ingeniero.Ingeniero.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.ingeniero.Traje.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.ingeniero.Marcas.class);
        MinecraftForge.EVENT_BUS.register(com.codecinis.ingeniero.Taladro.class);
        com.codecinis.soberano.Soberano.enchufa(new com.codecinis.soberano.EnchufeDelJuego());
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.codecinis.client.soberano.ConectaSoberano.conecta(modBus));
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.register();
        }
        // La tumba de cada clase, solo si está Gravestone.
        if (com.codecinis.compat.Tumbas.hay()) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.codecinis.compat.gravestone.TumbasCliente.registra(modBus,
                            com.codecinis.compat.TumbasLista.fichas(), com.codecinis.compat.TumbasLista.nombres()));
            modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) ->
                    e.enqueueWork(() -> { com.codecinis.compat.Tumbas.enciende(); }));
        }
    }

    private static void onAttributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent event) {
        event.put(WOLF.get(), com.codecinis.beast.CinisWolf.attributes().build());
        event.put(BRAMBLE.get(), com.codecinis.beast.WanderingBramble.attributes().build());
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BOOK);
            event.accept(FLASK);
            event.accept(PEDESTAL_ITEM);
            event.accept(TUNER);
        }
    }
}
