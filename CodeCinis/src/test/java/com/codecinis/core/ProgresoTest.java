package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.core.Progreso.Fact;
import org.junit.jupiter.api.Test;

class ProgresoTest {
    @Test
    void repetirPesaMenos() {
        Progreso progress = new Progreso();
        assertEquals(1, progress.record(Fact.real(7), 1));
        assertEquals(0.5F, progress.record(Fact.real(7), 1));
        assertEquals(0, progress.record(Fact.real(7), 1));
        assertEquals(0, progress.record(Fact.real(7), 1));
        assertEquals(1, progress.record(Fact.real(8), 1), "Otro hecho cuenta entero");
        assertEquals(1, progress.record(Fact.real(7), 2), "Al día siguiente vuelve a contar");
    }

    @Test
    void sinRiesgoProvocadoODeGranjaNoCuenta() {
        Progreso progress = new Progreso();
        assertEquals(0, progress.record(new Fact(1, false, false, false), 1));
        assertEquals(0, progress.record(new Fact(1, true, true, false), 1));
        assertEquals(0, progress.record(new Fact(1, true, false, true), 1));
        assertEquals(1, progress.record(Fact.real(1), 1), "Lo que no contó tampoco gastó la primera vez");
    }

    @Test
    void subirDeRangoPideTresHechosDistintosEnTresDias() {
        Progreso progress = new Progreso();
        progress.record(Fact.real(1), 1);
        progress.record(Fact.real(2), 1);
        progress.record(Fact.real(3), 1);
        assertFalse(progress.canRankUp(), "Tres hechos el mismo día no bastan");
        progress.record(Fact.real(4), 2);
        assertFalse(progress.canRankUp());
        for (int day = 3; day < 10; day++) {
            progress.record(Fact.real(1), day);
        }
        assertFalse(progress.canRankUp(), "El mismo hecho en muchos días no suma variedad");
        progress.record(Fact.real(5), 3);
        assertTrue(progress.canRankUp());
        progress.rankedUp();
        assertFalse(progress.canRankUp());
    }

    @Test
    void seGuardaYSeLeeIgual() {
        Progreso progress = new Progreso();
        progress.record(Fact.real(40000), 5);
        progress.record(Fact.real(40000), 5);
        progress.record(Fact.real(9), 5);
        byte[] saved = progress.save();
        assertEquals(Progreso.BYTES, saved.length);
        assertTrue(saved.length <= 100, "Debe caber en unos 100 bytes");
        Progreso back = Progreso.load(saved);
        assertEquals(0, back.record(Fact.real(40000), 5), "Recuerda que ya van dos");
        assertEquals(0.5F, back.record(Fact.real(9), 5));
        assertEquals(1, Progreso.load(new byte[3]).record(Fact.real(1), 1), "Datos de otro tamaño: empieza vacío");
    }

    /** Como pide el diseño: quien abusa de la repetición durante diez días no avanza más rápido que quien juega normal. */
    @Test
    void quienAbusaNoAvanzaMasQueQuienJuegaNormal() {
        Progreso abuser = new Progreso();
        Progreso player = new Progreso();
        float abused = 0;
        float played = 0;
        int abuserRanks = 0;
        int playerRanks = 0;
        for (int day = 1; day <= 10; day++) {
            // Abusa: el mismo hecho doscientas veces, cien cosas sin riesgo, cien provocadas y cien de granja.
            for (int i = 0; i < 200; i++) {
                abused += abuser.record(Fact.real(1), day);
                abused += abuser.record(new Fact(2 + i % 50, false, false, false), day);
                abused += abuser.record(new Fact(2 + i % 50, true, true, false), day);
                abused += abuser.record(new Fact(2 + i % 50, true, false, true), day);
            }
            // Juega normal: tres cosas distintas al día, y repite una.
            for (int i = 0; i < 3; i++) {
                played += player.record(Fact.real(10 + (day + i) % 7), day);
            }
            played += player.record(Fact.real(10 + day % 7), day);
            if (abuser.canRankUp()) {
                abuser.rankedUp();
                abuserRanks++;
            }
            if (player.canRankUp()) {
                player.rankedUp();
                playerRanks++;
            }
        }
        assertTrue(abused <= played, "Abusando sumó " + abused + " y jugando normal " + played);
        assertEquals(0, abuserRanks, "Repetir un solo hecho no da variedad para subir");
        assertTrue(playerRanks >= 1);
    }
}
