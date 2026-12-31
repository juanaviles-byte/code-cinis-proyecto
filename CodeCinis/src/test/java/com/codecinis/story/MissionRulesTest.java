package com.codecinis.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.core.PageMark;
import com.codecinis.story.MissionRules.FirstEnd;
import com.codecinis.story.MissionRules.SecondEnd;
import org.junit.jupiter.api.Test;

class MissionRulesTest {
    @Test
    void cadaDesenlaceTraeLaManchaQueDiceLaHistoria() {
        assertEquals(PageMark.BARRO, FirstEnd.QUEDARSE.mark());
        assertEquals(PageMark.HOLLIN, FirstEnd.ALEJARSE.mark());
        assertEquals(PageMark.CENIZA, FirstEnd.RECOGER.mark());
        assertEquals(PageMark.HOLLIN, SecondEnd.QUEMAR.mark());
        assertEquals(PageMark.SAVIA, SecondEnd.SANAR.mark());
        assertEquals(PageMark.ESPINAS, SecondEnd.SEMBRAR.mark());
    }

    @Test
    void alAlejarseDelLoboDecideLoQueElJugadorHizo() {
        assertNull(MissionRules.onLeaving(0, false), "Irse sin hacer nada deja la misión abierta");
        assertNull(MissionRules.onLeaving(0, true));
        assertEquals(FirstEnd.ALEJARSE, MissionRules.onLeaving(MissionRules.PUT_OUT, false));
        assertNull(MissionRules.onLeaving(MissionRules.PUT_OUT, true), "Si se le acercó, no se fue «sin acercarse»");
        assertEquals(FirstEnd.ALEJARSE, MissionRules.onLeaving(MissionRules.NOTHING_SMOKED, false),
                "Si no quedó nada humeando, basta con irse sin acercarse");
        assertEquals(FirstEnd.RECOGER, MissionRules.onLeaving(MissionRules.ASH, false));
        assertEquals(FirstEnd.RECOGER, MissionRules.onLeaving(MissionRules.ASH | MissionRules.PUT_OUT, true),
                "Llevarse la ceniza pesa más que haber apagado");
    }

    /** La misión 2 no se intenta por tiempo: se intenta cuando el jugador entra a un bosque o amanece en uno. */
    @Test
    void laMisionDosSeIntentaPorHechosYNoPorTiempo() {
        assertTrue(MissionRules.secondChance(true, false, 5, 5), "Entró a un bosque");
        assertFalse(MissionRules.secondChance(true, true, 5, 5), "Seguir en el bosque el mismo día no es un hecho nuevo");
        assertTrue(MissionRules.secondChance(true, true, 6, 5), "Amaneció y sigue en el bosque");
        assertFalse(MissionRules.secondChance(false, true, 6, 5), "Fuera del bosque no empieza");
        assertFalse(MissionRules.secondChance(false, false, 6, 5));
        assertTrue(MissionRules.secondChance(true, false, 0, Long.MIN_VALUE), "La primera vez después de entrar al mundo cuenta como entrar");
        int tries = 0;
        boolean was = false;
        long last = Long.MIN_VALUE;
        // Una hora de juego dentro de un bosque (tres días), mirando cada diez segundos: tres intentos, no trescientos sesenta.
        for (int check = 0; check < 360; check++) {
            long day = check / 120;
            if (MissionRules.secondChance(true, was, day, last)) {
                tries++;
            }
            was = true;
            last = day;
        }
        assertEquals(3, tries);
    }

    @Test
    void elFuegoDeLaMisionNoDaLuz() {
        assertEquals(0, MissionRules.FIRE_LIGHT, "Con luz, cada llama obliga a recalcular la luz al nacer y al apagarse");
    }

    @Test
    void elRastroNoRetrocede() {
        assertEquals(3, MissionRules.step(3, 1));
        assertEquals(3, MissionRules.step(0, 3));
        assertEquals(MissionRules.WOLF_SEEN, MissionRules.step(MissionRules.WOLF_SEEN, 2));
    }
}
