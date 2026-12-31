package com.codecinis.core.soberano;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EmpunadaTest {
    @Test void nuncaPegaMenosQueLaMateriaSola() {
        for (Forma f : Forma.values()) {
            assertEquals(f.dano(), Empunada.dano(f, -3), 1e-5);
            assertTrue(Empunada.dano(f, 6) >= f.dano());
            assertTrue(Empunada.cada(f, 1.6F) >= f.cada());
            assertEquals(f.cada(), Empunada.cada(f, 0));
        }
        assertEquals(-1, Empunada.enfrente(Forma.TOQUE));
    }

    @Test void laGastadaSeAparta() {
        assertFalse(Empunada.gastada(0, 0));
        assertFalse(Empunada.gastada(59, 56));
        assertTrue(Empunada.gastada(59, 57));
    }

    @Test void mantenerElBotonNoRepite() {
        assertTrue(Empunada.sigue(100, 104));
        assertFalse(Empunada.sigue(100, 107));
        // Otra dimensión puede tener la hora más atrás.
        assertFalse(Empunada.sigue(100, 40));
    }

    @Test void laSiluetaViajaEnteraEnUnNumero() {
        for (int k = 0; k < Sima.PIEZAS; k++) {
            int n = Silueta.junta(k, 0xD8DCE0);
            assertTrue(Silueta.es(n) && Silueta.es(Silueta.saliendo(n)));
            assertEquals(k, Silueta.clase(Silueta.saliendo(n)));
            assertEquals(0xD8DCE0, Silueta.color(n));
            assertFalse(Silueta.sale(n));
            assertTrue(Silueta.celdas(k) > 0);
        }
        // Lo que la materia trae pegado son colores sueltos: no se confunden con una pieza.
        assertFalse(Silueta.es(0) || Silueta.es(0xFFFFFF) || Silueta.es(-1));
    }

    @Test void elTironNoSePasaDeLargo() {
        assertEquals(0, Propios.tiron(.5, 0));
        assertEquals(0, Propios.tiron(4, 1));
        for (double d = .8; d < 6; d += .1) assertTrue(Propios.tiron(d, 0) < d && Propios.tiron(d, 0) <= .75);
    }
}
