package com.codecinis.viva.clases.artillero_de_forja;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Piezas {
    private static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, "codecinis");
    private static final DeferredRegister<BlockEntityType<?>> SERES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "codecinis");
    public static final RegistryObject<Block> BOQUETE = BLOQUES.register("boquete", Boquete::new);
    public static final RegistryObject<BlockEntityType<Boquete.Guarda>> GUARDA = SERES.register("boquete", () -> BlockEntityType.Builder.of(Boquete.Guarda::new, BOQUETE.get()).build(null));

    private Piezas() { }

    public static void registra(IEventBus b) { BLOQUES.register(b); SERES.register(b); }
}
