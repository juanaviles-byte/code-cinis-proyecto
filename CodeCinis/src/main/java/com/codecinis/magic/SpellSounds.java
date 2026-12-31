package com.codecinis.magic;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Los sonidos de los conjuros: cada momento mezcla dos sonidos de Minecraft y cambia un poco el tono cada vez, para que
 * no suenen genéricos ni cansen. Los oyen todos los que están cerca.
 */
public final class SpellSounds {
    private SpellSounds() {
    }

    /**
     * Chispa sale: el chasquido del pedernal y un latigazo corto. La repetición suena más aguda y baja. Chispa y Candil no
     * comparten ningún sonido, y ninguno se parece a los de peligro (mecha, bola de fuego, explosión o siseo).
     */
    public static void spark(Level level, Vec3 at, boolean repeat) {
        float soft = repeat ? 0.6F : 1;
        float high = repeat ? 1.2F : 1;
        if (com.codecinis.sonido.Sonidos.suena(level, at, "conjuro.chispa", soft, high)) {
            return;
        }
        play(level, at, SoundEvents.FLINTANDSTEEL_USE, 0.6F * soft, 1.5F * high, 0.08F);
        play(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.22F * soft, 1.85F * high, 0.06F);
    }

    /** Chispa golpea: seco. Un golpe en la piedra o en el cuerpo, y el crujido de la marca al enfriarse. */
    public static void sparkHit(Level level, Vec3 at, boolean creature) {
        if (com.codecinis.sonido.Sonidos.suena(level, at, "conjuro.chispa_pega", 1, creature ? 1.15F : 1)) {
            return;
        }
        play(level, at, creature ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.STONE_HIT, creature ? 0.55F : 0.8F, creature ? 1.35F : 0.7F,
                0.08F);
        play(level, at, SoundEvents.CAMPFIRE_CRACKLE, creature ? 0.5F : 0.7F, 1.6F, 0.12F);
    }

    static void sparkFizzle(Level level, Vec3 at) {
        play(level, at, SoundEvents.CAMPFIRE_CRACKLE, 0.4F, 2, 0.1F);
    }

    /** Candil se apaga: la vela que se sopla. Lo que suena al encender lo pone cada cliente, para que siga al dibujo. */
    static void candleOut(Level level, Vec3 at) {
        if (!com.codecinis.sonido.Sonidos.suena(level, at, "conjuro.candil_apaga", 1, 1)) {
            play(level, at, SoundEvents.CANDLE_EXTINGUISH, 1, 0.95F, 0.12F);
        }
    }

    private static void play(Level level, Vec3 at, SoundEvent sound, float volume, float pitch, float variation) {
        float tuned = pitch * (1 - variation + level.random.nextFloat() * variation * 2);
        if (level.isClientSide) {
            // Solo el muestrario los pide desde el cliente, para oírlos sin lanzar nada.
            level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, tuned, false);
        } else {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, tuned);
        }
    }
}
