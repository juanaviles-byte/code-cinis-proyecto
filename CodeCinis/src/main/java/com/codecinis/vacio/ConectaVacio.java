package com.codecinis.vacio;

import com.codecinis.CodeCinis;
import com.codecinis.hilo.Hilo;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** El que Queda y las Vislumbres: lo que se conecta al empezar, en los dos lados. Nada de esto va en las listas del modo creativo. */
public final class ConectaVacio {
    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID);
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    private static final DeferredRegister<BlockEntityType<?>> CON_MEMORIA = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<Block> VELA = BLOQUES.register("vela_negra", VelaNegra::new);
    static final RegistryObject<Block> ESCARCHA = BLOQUES.register("escarcha_del_reves", Prestados.Escarcha::new), APARTADA = BLOQUES.register("roca_apartada", Prestados.Apartada::new);
    public static final RegistryObject<Item> VELA_COSA = OBJETOS.register("vela_negra", () -> new VelaNegra.Cosa(VELA.get())), HUECO = OBJETOS.register("hueco", Hueco::new);
    public static final RegistryObject<BlockEntityType<VelaNegra.Llama>> LLAMA = CON_MEMORIA.register("vela_negra", () -> BlockEntityType.Builder.of(VelaNegra.Llama::new, VELA.get()).build(null));
    static final RegistryObject<BlockEntityType<Prestados.Era>> ERA = CON_MEMORIA.register("roca_apartada", () -> BlockEntityType.Builder.of(Prestados.Era::new, APARTADA.get()).build(null));

    private ConectaVacio() { }
    public static void conecta(IEventBus bus) {
        BLOQUES.register(bus); OBJETOS.register(bus); CON_MEMORIA.register(bus); com.codecinis.magic.ConjurosDelReves.conecta();
        if (com.codecinis.core.Edicion.hay()) return;
        MinecraftForge.EVENT_BUS.register(Sucesos.class); MinecraftForge.EVENT_BUS.register(Reversos.class); Hilo.atiende("vacio", Queda::atiende);
    }
}
