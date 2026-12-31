package com.codecinis.client.sonido;

import com.codecinis.sonido.Sonidos;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** En la pantalla de cada jugador: cuatro sonidos nuestros a la vez como mucho, y los del libro, sin repetir versión. */
@Mod.EventBusSubscriber(modid = "codecinis", value = Dist.CLIENT)
public final class SonidosCliente {
    public static final int A_LA_VEZ = 4;
    private static final List<SoundInstance> VAN = new ArrayList<>(A_LA_VEZ);

    private SonidosCliente() { }

    @SubscribeEvent
    public static void alSonar(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !s.getLocation().getNamespace().equals("codecinis")) return;
        VAN.removeIf(v -> !e.getEngine().isActive(v));
        if (VAN.size() >= A_LA_VEZ) e.setSound(null);
        else VAN.add(s);
    }

    /** Para BookSounds: igual que antes, pero los nuestros no repiten versión. */
    public static SoundInstance deLibro(SoundEvent s, float tono, float volumen) {
        if (!s.getLocation().getNamespace().equals("codecinis")) return SimpleSoundInstance.forUI(s, tono, volumen);
        long semilla = Sonidos.semilla(new Sonidos.Capa(s.getLocation(), volumen, tono, 0, 3));
        return new SimpleSoundInstance(s.getLocation(), SoundSource.PLAYERS, volumen, tono, RandomSource.create(semilla), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
    }

    /** Un sonido de pantalla por su clave, solo para quien mira. */
    public static void suena(String clave) {
        Sonidos.Sonido s = Sonidos.de(clave);
        if (s == null) return;
        for (Sonidos.Capa c : s.capas()) {
            SoundEvent e = net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(c.id());
            if (e == null) continue;
            SoundInstance i = deLibro(e, c.tono(), c.volumen());
            if (c.retraso() <= 0) Minecraft.getInstance().getSoundManager().play(i);
            else Minecraft.getInstance().getSoundManager().playDelayed(i, c.retraso());
        }
    }
}
