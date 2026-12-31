package com.codecinis.core.canciller;

import static com.codecinis.core.canciller.Ajedrez.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class AjedrezTest {
    @Test void cadaMovimientoTieneSuPieza() { assertEquals(Pieza.PEON, de(0, 1)); assertEquals(Pieza.PEON, de(1, -1)); assertEquals(Pieza.TORRE, de(0, 5)); assertEquals(Pieza.TORRE, de(-4, 1)); assertEquals(Pieza.ALFIL, de(3, -3)); assertEquals(Pieza.ALFIL, de(4, 3)); assertEquals(Pieza.CABALLO, de(2, 1)); assertEquals(Pieza.CABALLO, de(-1, 2)); assertEquals(Pieza.CABALLO, de(4, 2)); assertEquals(Pieza.DAMA, de(8, 3)); }
    @Test void todasSalenJugando() { Map<Pieza, Integer> n = new EnumMap<>(Pieza.class); for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (x != 0 || z != 0) n.merge(de(x, z), 1, Integer::sum); assertEquals(5, n.size()); for (var e : n.entrySet()) assertTrue(e.getValue() >= 8, e.toString()); }
    @Test void jaqueYMate() { assertEquals(Estado.MATE, estado(salidas((x, z) -> false))); assertEquals(Estado.JAQUE, estado(salidas((x, z) -> x == 1 && z == 0))); assertEquals(Estado.LIBRE, estado(salidas((x, z) -> x >= 0))); }
    @Test void lasLineasCortanElPaso() { assertTrue(cruza(0, 0, 2, 0, 1, -1, 1, 1)); assertFalse(cruza(0, 0, 2, 0, 3, -1, 3, 1)); assertFalse(cruza(0, 0, 2, 0, 1, 1, 1, 3)); }
}
