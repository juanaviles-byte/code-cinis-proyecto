package com.codecinis.core.tarot;

import static com.codecinis.core.tarot.Cielo.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class CieloTest {
    @Test void cadaCasaTieneSuHora() { assertEquals(Casa.SOL, manda(6000, 0, 0)); assertEquals(Casa.LUNA, manda(18000, 0, 0)); assertEquals(Casa.ESTRELLAS, manda(18000, 4, 0)); assertEquals(Casa.ESTRELLAS, manda(6000, 0, 2)); }
    @Test void nuncaDejaSinFuerzaNiSePasa() { for (Casa c : Casa.values()) for (int h = 0; h < 24000; h += 250) for (int l = 0; l < 8; l++) for (int w = 0; w < 3; w++) { float f = fuerza(c, h, l, w); assertTrue(f >= .69F && f <= 1.5F, c + " " + h + " " + l + " " + w + " " + f); } }
    @Test void salenTodasYPesaLaElegida() { Random r = new Random(3); int[] n = new int[9]; for (int i = 0; i < 9000; i++) n[saca(Casa.LUNA, 1000, 0, 0, List.of(), r).ordinal()]++; for (int x : n) assertTrue(x > 200, Arrays.toString(n)); assertTrue(n[0] + n[1] + n[2] > 3000, Arrays.toString(n)); for (int i = 0; i < 500; i++) assertNotEquals(Carta.MAREA, saca(Casa.LUNA, 1000, 0, 0, List.of(Carta.MAREA), r)); }
    @Test void lasLineasNoSeCruzan() { double[][] p = {{0, 0}, {4, 4}, {4, 0}, {0, 4}}; int[] o = une(p); double[][] q = new double[4][]; for (int i = 0; i < 4; i++) q[i] = p[o[i]]; assertTrue(dentro(q, 2, 1)); assertTrue(dentro(q, 1, 2)); assertTrue(dentro(q, 3, 2)); assertFalse(dentro(q, 5, 2)); assertEquals(1, lejos(new double[] {0, 0}, new double[] {4, 0}, 2, 1), 1e-9); }
    @Test void lasFiguras() { assertNull(Figura.de(2)); assertEquals(Figura.LANZA, Figura.de(3)); assertEquals(Figura.CORONA, Figura.de(5)); assertEquals(Figura.CORONA, Figura.de(9)); assertEquals(Casa.SOL, domina(List.of(Carta.ASCUA, Carta.MAREA, Carta.ESPEJO))); }
}
