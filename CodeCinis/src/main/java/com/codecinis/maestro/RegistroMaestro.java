package com.codecinis.maestro;

import com.codecinis.CodeCinis;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Todo lo que esta clase suma al juego. Se registra siempre, también con la clase apagada: así un mundo que ya tiene una Cama o
 * una espora guardada no pierde nada.
 */
public final class RegistroMaestro {
    private static final DeferredRegister<EntityType<?>> SERES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID);
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    private static final DeferredRegister<BlockEntityType<?>> DATOS = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CodeCinis.ID);

    public static final RegistryObject<EntityType<Esbirro>> ESBIRRO = SERES.register("esbirro",
            () -> EntityType.Builder.<Esbirro>of(Esbirro::new, MobCategory.MISC).sized(.56F, .7F).noSave().noSummon().clientTrackingRange(5).build("esbirro"));
    public static final RegistryObject<Block> CAMA = BLOQUES.register("cama_de_siembra", CamaBlock::new);
    public static final RegistryObject<Item> CAMA_OBJETO = OBJETOS.register("cama_de_siembra", () -> new BlockItem(CAMA.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CamaBlockEntity>> CAMA_DATOS = DATOS.register("cama_de_siembra", () -> BlockEntityType.Builder.of(CamaBlockEntity::new, CAMA.get()).build(null));
    public static final RegistryObject<Item> ESPORA = OBJETOS.register("espora_de_esbirro", () -> new HongoItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SOMBRERO = OBJETOS.register("sombrero_de_esbirro", () -> new HongoItem(new Item.Properties().stacksTo(16)));

    /** El que echa raices. Sin objeto: solo nace de uno de los suyos. */
    public static final RegistryObject<Block> ABUELO = BLOQUES.register("abuelo", AbueloBlock::new);
    public static final RegistryObject<BlockEntityType<AbueloEntidad>> ABUELO_DATOS = DATOS.register("abuelo", () -> BlockEntityType.Builder.of(AbueloEntidad::new, ABUELO.get()).build(null));

    private RegistroMaestro() { }

    /** Una sola línea en el constructor del mod. */
    public static void conecta(IEventBus modBus) {
        SERES.register(modBus);
        BLOQUES.register(modBus);
        OBJETOS.register(modBus);
        DATOS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(ESBIRRO.get(), Esbirro.atributos().build()));
        RedMaestro.registra();
        MinecraftForge.EVENT_BUS.register(Maestro.class);
        MinecraftForge.EVENT_BUS.register(Red.class); MinecraftForge.EVENT_BUS.register(com.codecinis.terreno.Impacto.class); MinecraftForge.EVENT_BUS.register(com.codecinis.clima.Clima.class);
        Red.conecta();
        MinecraftForge.EVENT_BUS.register(HongosGrandes.class); HongosGrandes.conecta();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.codecinis.client.maestro.ConectaMaestro.conecta(modBus));
    }
}
