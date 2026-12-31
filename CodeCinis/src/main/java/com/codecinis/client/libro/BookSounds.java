package com.codecinis.client.libro;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los sonidos del libro: cada momento combina dos o tres sonidos de Minecraft, con su volumen, su tono y su retraso, y el
 * tono varía un poco cada vez para que no canse. Cada libro puede traer los suyos, del material del que está hecho.
 */
public final class BookSounds {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final List<Pending> QUEUE = new ArrayList<>();
    static JsonObject defaults = new JsonObject();
    /** El muestrario y las mediciones pueden callarlo. */
    public static boolean muted;

    private static final class Pending {
        final SoundEvent sound;
        final float volume;
        final float pitch;
        int delay;

        Pending(SoundEvent sound, float volume, float pitch, int delay) {
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
            this.delay = delay;
        }
    }

    private BookSounds() {
    }

    /** Toca la mezcla de ese momento: la del libro si la tiene, o la común. */
    public static void play(Tomo tomo, String moment) {
        JsonObject own = tomo.sounds();
        play(own.has(moment) ? own.getAsJsonArray(moment) : defaults.has(moment) ? defaults.getAsJsonArray(moment) : null);
    }

    /** Una mezcla común por su nombre, como las de los conjuros. */
    public static void play(String moment) {
        play(defaults.has(moment) ? defaults.getAsJsonArray(moment) : null);
    }

    private static void play(JsonArray mix) {
        if (mix == null || muted) {
            return;
        }
        for (JsonElement element : mix) {
            JsonArray part = element.getAsJsonArray();
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.tryParse(part.get(0).getAsString()));
            if (sound != null) {
                float pitch = part.get(2).getAsFloat() * (0.94F + RANDOM.nextFloat() * 0.12F);
                QUEUE.add(new Pending(sound, part.get(1).getAsFloat(), pitch, part.size() > 3 ? part.get(3).getAsInt() : 0));
            }
        }
        flush();
    }

    /** Una vez por tick del cliente. */
    public static void tick() {
        for (Pending pending : QUEUE) {
            pending.delay--;
        }
        flush();
    }

    private static void flush() {
        for (Iterator<Pending> all = QUEUE.iterator(); all.hasNext(); ) {
            Pending pending = all.next();
            if (pending.delay <= 0) {
                all.remove();
                Minecraft.getInstance().getSoundManager().play(com.codecinis.client.sonido.SonidosCliente.deLibro(pending.sound, pending.pitch, pending.volume));
            }
        }
    }

    /** Los nombres de sonido que no existen en este juego, para las pruebas. */
    public static List<String> missing(JsonObject mixes) {
        List<String> missing = new ArrayList<>();
        for (String moment : mixes.keySet()) {
            if (!mixes.get(moment).isJsonArray()) {
                continue;
            }
            for (JsonElement element : mixes.getAsJsonArray(moment)) {
                String name = element.getAsJsonArray().get(0).getAsString();
                ResourceLocation id = ResourceLocation.tryParse(name);
                if (id == null || !ForgeRegistries.SOUND_EVENTS.containsKey(id)) {
                    missing.add(moment + ": " + name);
                }
            }
        }
        return missing;
    }

    public static JsonObject defaults() {
        return defaults;
    }
}
