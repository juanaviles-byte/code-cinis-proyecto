package com.codecinis.objetos;

import com.codecinis.viva.Estado;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Todo lo que suena en los objetos, y nada más que aquí: <b>Sonidos cambia solo este archivo.</b> Los de Minecraft son de paso.
 */
enum Suena {
    /** No se pudo. */
    FALTA(SoundEvents.DISPENSER_FAIL, 1.5F),
    /** Un instrumento prestado encontró a su dueño. */
    DUENO(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F),
    /** Se respiró. */
    RESPIRA(SoundEvents.BREWING_STAND_BREW, 1.4F),
    /** El trapo tomó un olor. */
    TOMA(SoundEvents.WOOL_HIT, 1.2F),
    /** El trapo encontró un rastro. */
    HUELE(SoundEvents.FOX_SNIFF, 1),
    /** Lo usó alguien de su pareja de ficha. Va encima del que abre. */
    PAREJA(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5F),
    ABRE_QUEBRADO(SoundEvents.SHIELD_BREAK, 1),
    ABRE_SENALADO(SoundEvents.NOTE_BLOCK_BELL.value(), 1),
    ABRE_IMPREGNADO(SoundEvents.SPLASH_POTION_BREAK, 1),
    ABRE_SUJETO(SoundEvents.LEASH_KNOT_PLACE, 1),
    ABRE_DISTRAIDO(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1),
    ABRE_RESPALDADO(SoundEvents.AMETHYST_BLOCK_CHIME, 1);

    private final SoundEvent s;
    private final float tono;

    Suena(SoundEvent s, float tono) {
        this.s = s;
        this.tono = tono;
    }

    static Suena abre(Estado e) { return valueOf("ABRE_" + e.name()); }

    /** Un poco distinto cada vez. */
    void en(LivingEntity q) { q.level().playSound(null, q.blockPosition(), s, SoundSource.PLAYERS, .6F, tono * (.95F + .1F * q.getRandom().nextFloat())); }
}
