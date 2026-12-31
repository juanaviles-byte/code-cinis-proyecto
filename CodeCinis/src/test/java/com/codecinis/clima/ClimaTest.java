package com.codecinis.clima;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** La lluvia llega y se va de a poco. */
class ClimaTest {
    private static int tarda(float desde, boolean hacia) { float v = desde; int n = 0; while (v != (hacia ? 1 : 0) && n < 9999) { v = Clima.paso(v, hacia, Clima.LLEGA, Clima.SE_VA); n++; } return n; }
    @Test void ningunCambioEsDeGolpe() { assertTrue(tarda(0, true) >= 900 && tarda(0, true) <= 1300); assertTrue(tarda(1, false) >= 1200 && tarda(1, false) <= 1700); }
    @Test void siSeArrepienteVuelveDesdeDondeIba() { assertEquals(.5F, Clima.paso(.5F, true, 0, 0)); assertTrue(Clima.paso(.5F, false, .1F, .1F) < .5F); assertEquals(0, Clima.paso(0, false, .1F, .1F)); assertEquals(1, Clima.paso(1, true, .1F, .1F)); }
}
