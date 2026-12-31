package com.codecinis.grimorios;

import com.codecinis.CodeCinis;
import net.minecraft.world.entity.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** El combate entre grimorios: lo que se conecta al empezar, en los dos lados. */
public final class ConectaGrimorios {
    private static final DeferredRegister<EntityType<?>> SERES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<EntityType<Portador>> PORTADOR = SERES.register("portador", () -> EntityType.Builder.<Portador>of(Portador::new, MobCategory.MISC).sized(.6F, 1.8F).clientTrackingRange(8).updateInterval(2).build("portador"));
    private ConectaGrimorios() { }
    public static void conecta(IEventBus bus) {
        SERES.register(bus); bus.addListener((EntityAttributeCreationEvent e) -> e.put(PORTADOR.get(), Portador.atributos().build()));
        MinecraftForge.EVENT_BUS.register(Combate.class); MinecraftForge.EVENT_BUS.register(Encuentros.class); Encuentros.conecta();
    }
}
