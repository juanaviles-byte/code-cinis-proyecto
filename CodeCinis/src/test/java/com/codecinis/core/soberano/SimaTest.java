package com.codecinis.core.soberano;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SimaTest {
    @Test void tomaLaQueSirveYDescansa() {
        Sima s = new Sima();
        assertEquals(-1, s.toma(Sima.CERCA, 0));
        assertTrue(s.hunde(Sima.ESPADA, 1));
        assertTrue(s.hunde(Sima.PICO, 1));
        assertTrue(s.hunde(Sima.ESCUDO, 1));
        assertFalse(s.hunde(Sima.ARCO, 1));
        assertEquals(0, s.toma(Sima.CERCA, 0));
        assertEquals(1, s.toma(Sima.PIEDRA, 0));
        assertEquals(2, s.toma(Sima.GOLPE, 0));
        assertEquals(-1, s.toma(Sima.LEJOS, 0));
        assertTrue(s.clava(2, 0));
        assertFalse(s.clava(2, 0));
        assertFalse(s.saca(2));
        assertEquals(-1, s.toma(Sima.GOLPE, 0));
        s.vuelve(2, 100, true);
        assertEquals(1, s.costra(2));
        assertEquals(-1, s.toma(Sima.GOLPE, 499));
        assertEquals(2, s.toma(Sima.GOLPE, 500));
        for (int i = 0; i < 9; i++) {
            s.clava(2, 10000L * i + 10000);
            s.vuelve(2, 10000L * i + 10001, true);
        }
        assertEquals(Sima.COSTRAS, s.costra(2));
        assertTrue(s.empunada(2) < 1.25f);
        assertTrue(s.saca(0));
        assertEquals(0, s.toma(Sima.PIEDRA, 999999));
        assertEquals(0, Sima.puesto(Sima.ESCUDO));
        assertEquals(2, Sima.puesto(Sima.ARCO));
        assertEquals(1, Sima.puesto(Sima.HOZ));
    }
}
