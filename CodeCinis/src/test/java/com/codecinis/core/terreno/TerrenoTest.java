package com.codecinis.core.terreno;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** El impacto decide la onda, y el hoyo se cierra solo si la red llega. */
class TerrenoTest {
    private static int abre(int f) { int n = 0; for (int[] c : Cuenco.columnas(f)) n += Cuenco.baja(f, c[0], c[1]); return n; }

    @Test void aMasImpactoMasOndaYMasHoyo() {
        for (int f = 2; f <= 5; f++) { assertTrue(Cuenco.onda(f) > Cuenco.onda(f - 1)); assertTrue(abre(f) >= abre(f - 1)); }
        assertEquals(0, abre(Cuenco.TIZNA)); assertEquals(0, abre(Cuenco.RASPA)); assertEquals(1, abre(Cuenco.HOYO)); assertTrue(abre(Cuenco.HONDO) > 1); assertTrue(abre(Cuenco.CRATER) > abre(Cuenco.HONDO));
        assertTrue(Cuenco.columnas(Cuenco.TIZNA).isEmpty());
    }
    @Test void nadaBajaMasDeDos() { for (int f = 1; f <= 5; f++) for (int[] c : Cuenco.columnas(f)) assertTrue(Cuenco.baja(f, c[0], c[1]) <= 2); }

    private static final List<int[]> ORILLA = List.of(new int[] {20, 0, 0});
    @Test void porTierraLlega() { assertTrue(Raices.llega(ORILLA, 0, 1, 0, 30, (x, y, z) -> y == 0)); }
    @Test void unaFranjaLaCorta() { assertFalse(Raices.llega(ORILLA, 0, 1, 0, 30, (x, y, z) -> y == 0 && x != 10)); }
    @Test void siLaFranjaTienePasoLoEncuentra() { assertTrue(Raices.llega(ORILLA, 0, 1, 0, 30, (x, y, z) -> y == 0 && (x != 10 || z == 12))); }
    @Test void masAlaDeLoCrecidoNo() { assertFalse(Raices.llega(ORILLA, 0, 1, 0, 15, (x, y, z) -> y == 0)); }
    @Test void subeUnaLadera() { assertTrue(Raices.llega(List.of(new int[] {0, 0, 0}), 16, 17, 0, 40, (x, y, z) -> z == 0 && y <= x && y > x - 3)); }
    @Test void sinNadaQueLaLleveNo() { assertFalse(Raices.llega(ORILLA, 0, 1, 0, 30, (x, y, z) -> false)); }
}
