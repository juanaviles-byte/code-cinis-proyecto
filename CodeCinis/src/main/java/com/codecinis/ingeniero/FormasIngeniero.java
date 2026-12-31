package com.codecinis.ingeniero;

import com.codecinis.CodeCinis;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Lo que la clase agrega al juego: solo el virote. En el constructor del mod: {@code FormasIngeniero.TODAS.register(modBus);} */
public final class FormasIngeniero {
    public static final DeferredRegister<EntityType<?>> TODAS = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<EntityType<Virote>> VIROTE = TODAS.register("virote",
            () -> EntityType.Builder.<Virote>of(Virote::new, MobCategory.MISC).sized(.25F, .25F).noSave().noSummon().clientTrackingRange(4).updateInterval(20).build("virote"));

    private FormasIngeniero() { }
}
