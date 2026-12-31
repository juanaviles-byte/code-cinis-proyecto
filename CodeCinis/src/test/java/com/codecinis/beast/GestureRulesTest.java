package com.codecinis.beast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.beast.GestureRules.Kind;
import org.junit.jupiter.api.Test;

class GestureRulesTest {
    @Test
    void sonLosCuatroGestosDeLaHistoria() {
        assertEquals(4, Kind.values().length, "Gruñen, rodean, se quedan quietos o se van");
    }

    @Test
    void elGestoSaleDeLoQueElAnimalPercibe() {
        assertEquals(Kind.SE_VA, GestureRules.choose(false, false, false));
        assertEquals(Kind.QUIETO, GestureRules.choose(false, false, true));
        assertEquals(Kind.GRUNE, GestureRules.choose(false, true, false));
        assertEquals(Kind.GRUNE, GestureRules.choose(false, true, true));
        for (boolean threat : new boolean[] {false, true}) {
            for (boolean needs : new boolean[] {false, true}) {
                assertEquals(Kind.RODEA, GestureRules.choose(true, threat, needs), "La Zarza manda sobre lo demás");
            }
        }
    }

    @Test
    void heridoEsConLaMitadDeLaVidaOMenos() {
        assertTrue(GestureRules.isHurt(10, 20));
        assertTrue(GestureRules.isHurt(1, 20));
        assertFalse(GestureRules.isHurt(11, 20));
        assertFalse(GestureRules.isHurt(0, 0));
    }
}
