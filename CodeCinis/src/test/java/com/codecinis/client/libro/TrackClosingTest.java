package com.codecinis.client.libro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Al cerrar, lo que se apartó de la tapa vuelve junto con ella. */
class TrackClosingTest {
    @Test
    void lasPiezasLleganCuandoLaTapaTerminaDeCerrar() {
        // La tapa gira entre 0,92 y 0,30. Las piezas se mueven entre 0,06 y 0,92 de su propio camino.
        assertEquals(0.92F, Track.closingTime(0.92F), 1e-4F);
        assertEquals(0.06F, Track.closingTime(0.30F), 1e-4F);
        assertEquals(1F, Track.closingTime(1F), 1e-4F);
        assertEquals(0F, Track.closingTime(0F), 1e-4F);
    }

    @Test
    void noSaltaNiRetrocede() {
        float before = Track.closingTime(0);
        for (int i = 1; i <= 1000; i++) {
            float now = Track.closingTime(i / 1000F);
            assertTrue(now >= before, "retrocede en " + i);
            assertTrue(now - before < 0.01F, "salta en " + i);
            before = now;
        }
    }
}
