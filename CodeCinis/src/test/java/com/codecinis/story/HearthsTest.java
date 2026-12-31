package com.codecinis.story;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** La fogata del jugador se sabe por hechos; aquí, solo la cuenta de si le queda cerca. */
class HearthsTest {
    @Test
    void laFogataConocidaCuentaSoloSiQuedaCerca() {
        BlockPos fire = new BlockPos(10, 64, 10);
        assertTrue(Hearths.close(fire, 10.5, 64, 10.5, 5), "De pie sobre ella");
        assertTrue(Hearths.close(fire, 14.5, 64, 10.5, 5), "A cuatro bloques");
        assertFalse(Hearths.close(fire, 16.5, 64, 10.5, 5), "A seis bloques ya no es su fuego de esta noche");
        assertFalse(Hearths.close(fire, 10.5, 72, 10.5, 5), "Ni si quedó varios pisos más abajo");
    }
}
