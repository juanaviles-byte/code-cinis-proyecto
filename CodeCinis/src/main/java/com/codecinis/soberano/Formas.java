package com.codecinis.soberano;

import com.codecinis.CodeCinis;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.*;

/** Las tres entidades de la clase. En el constructor del mod: {@code Formas.TODAS.register(modBus); modBus.addListener(Formas::atributos);} */
public final class Formas {
    public static final DeferredRegister<EntityType<?>> TODAS = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<EntityType<Corrupto>> CORRUPTO = TODAS.register("corrupto",
            () -> EntityType.Builder.<Corrupto>of(Corrupto::new, MobCategory.MISC).sized(.9F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(6).build("corrupto"));
    public static final RegistryObject<EntityType<Dardo>> DARDO = TODAS.register("perno",
            () -> EntityType.Builder.<Dardo>of(Dardo::new, MobCategory.MISC).sized(.3F, .3F).noSave().noSummon().clientTrackingRange(5).updateInterval(10).build("perno"));
    public static final RegistryObject<EntityType<Marea>> MAREA = TODAS.register("marea",
            () -> EntityType.Builder.<Marea>of(Marea::new, MobCategory.MISC).sized(.5F, .5F).noSave().noSummon().fireImmune().clientTrackingRange(4).updateInterval(20).build("marea"));

    private Formas() { }

    public static void atributos(EntityAttributeCreationEvent e) { e.put(CORRUPTO.get(), Corrupto.atributos().build()); }
}
