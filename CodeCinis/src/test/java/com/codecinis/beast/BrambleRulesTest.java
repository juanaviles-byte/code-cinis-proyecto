package com.codecinis.beast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Los números de la Zarza Errante que fija la bitácora. Son constantes: leerlas no necesita el juego. */
class BrambleRulesTest {
    @Test
    void atrapaUnSegundoYMedio() {
        assertEquals(30, WanderingBramble.SNARE_TICKS, "1,5 segundos son 30 ticks");
        assertTrue(WanderingBramble.SNARE_REST > WanderingBramble.SNARE_TICKS, "Debe soltar antes de volver a atrapar");
    }

    @Test
    void seVeMoverseAntesDeQueAtrape() {
        assertTrue(WanderingBramble.STIR_AT > WanderingBramble.SNARE_AT * 3, "El pasto debe moverse mucho antes del centro");
        assertEquals(2, WanderingBramble.WATER_NIGHTS, "La historia pide regar dos noches");
    }
}
