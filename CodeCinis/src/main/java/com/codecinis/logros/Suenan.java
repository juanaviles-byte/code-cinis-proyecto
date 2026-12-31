package com.codecinis.logros;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Un instrumento por pilar. La melodia la pone cada logro; el instrumento, la clase de quien lo gana. */
public final class Suenan {
    private static final DeferredRegister<SoundEvent> R = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CodeCinis.ID);
    public static final Map<String, RegistryObject<SoundEvent>> DE = new HashMap<>();
    static { for (String s : new String[] {"alquimia", "vigilia", "sombras", "corrupcion", "virtud", "oficio", "temple", "naturaleza", "ninguno"}) DE.put(s, R.register("logro." + s, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "logro." + s)))); }
    private Suenan() { }
    public static void conecta(IEventBus bus) { R.register(bus); }
}
