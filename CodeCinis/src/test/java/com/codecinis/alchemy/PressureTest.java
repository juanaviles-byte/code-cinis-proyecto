package com.codecinis.alchemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PressureTest {
    @Test
    void laPresionSubeConElTiempoYNoPasaDeSuTope() {
        assertEquals(0, Pressure.charged(Pressure.BURST_TICKS));
        assertEquals(Pressure.FULL_TICKS, Pressure.charged(Pressure.BURST_TICKS - Pressure.FULL_TICKS));
        assertEquals(Pressure.BURST_TICKS, Pressure.charged(0));
        assertEquals(Pressure.BURST_TICKS, Pressure.charged(-5));
        assertEquals(0, Pressure.charged(Pressure.BURST_TICKS + 9));
    }

    @Test
    void elUltimoMomentoSonLosTicksJustoAntesDeEstallar() {
        assertFalse(Pressure.lastMoment(Pressure.BURST_TICKS - Pressure.LAST_TICKS - 1));
        assertTrue(Pressure.lastMoment(Pressure.BURST_TICKS - Pressure.LAST_TICKS));
        assertTrue(Pressure.lastMoment(Pressure.BURST_TICKS - 1));
        assertFalse(Pressure.lastMoment(Pressure.BURST_TICKS), "Con el tope ya estalló");
        assertTrue(Pressure.launches(Pressure.BURST_TICKS - Pressure.LAST_TICKS), "Y no cambia el lanzamiento");
    }

    @Test
    void alRojoVivoQuedaCercaDeUnSegundoAntesDeEstallar() {
        assertEquals(20, Pressure.BURST_TICKS - Pressure.FULL_TICKS);
    }

    @Test
    void elMatrazPasaPorSusCuatroTemperaturasEnOrden() {
        int last = 0;
        for (int charged = 0; charged <= Pressure.BURST_TICKS; charged++) {
            int stage = Pressure.stage(charged);
            assertTrue(stage >= last && stage < Pressure.STAGES);
            last = stage;
        }
        assertEquals(0, Pressure.stage(0));
        assertEquals(3, Pressure.stage(Pressure.FULL_TICKS));
        assertEquals(1F, Pressure.heat(Pressure.BURST_TICKS));
    }

    @Test
    void unToqueNoLanzaYMasCargaPegaMasFuerteYMasLejos() {
        assertFalse(Pressure.launches(Pressure.MIN_TICKS - 1));
        assertTrue(Pressure.launches(Pressure.MIN_TICKS));
        assertTrue(Pressure.damage(Pressure.FULL_TICKS) > Pressure.damage(Pressure.MIN_TICKS));
        assertTrue(Pressure.radius(Pressure.FULL_TICKS) > Pressure.radius(Pressure.MIN_TICKS));
        assertTrue(Pressure.speed(Pressure.FULL_TICKS) > Pressure.speed(Pressure.MIN_TICKS));
        assertEquals(Pressure.damage(Pressure.FULL_TICKS), Pressure.damage(Pressure.BURST_TICKS));
    }

    /** Lo mismo que hace el juego en cada tick: primero el aviso, después descuenta uno. */
    private static int tick(int remaining, boolean crouched) {
        return (crouched ? Pressure.ventedRemaining(remaining) : remaining) - 1;
    }

    @Test
    void agachadoLaPresionBajaDeAPocoYNuncaEstalla() {
        int remaining = Pressure.BURST_TICKS;
        for (int i = 0; i < 30; i++) {
            remaining = tick(remaining, false);
        }
        assertEquals(30, Pressure.charged(remaining));
        int before = Pressure.charged(remaining);
        remaining = tick(remaining, true);
        assertEquals(before - Pressure.VENT_PER_TICK, Pressure.charged(remaining));
        for (int i = 0; i < 200; i++) {
            remaining = tick(remaining, true);
            assertTrue(remaining > 0, "Agachado no debe llegar nunca a estallar");
        }
        assertEquals(0, Pressure.charged(remaining));
        assertTrue(Pressure.ventedOut(remaining));
        assertFalse(Pressure.launches(Pressure.charged(remaining)));
    }

    /** Decisión del 26-12-2026: soltar la presión de a poco queda guardado y apagado hasta la parte 4. */
    @Test
    void soltarLaPresionDeAPocoEstaApagado() {
        assertFalse(Pressure.VENTING, "Es de la parte 4: no se enciende sin que la persona lo apruebe");
        assertFalse(Pressure.vents(true), "Agachado no suelta nada");
        assertFalse(Pressure.vents(false));
    }

    /** Lo que usa el mod es lo mismo que se simuló ({@code docs/dia/matraz-simulacion.md}). */
    @Test
    void elMatrazUsaLosNumerosSimulados() throws java.io.IOException {
        com.google.gson.JsonObject json;
        try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("tools/equilibrio/matraz.json"))) {
            json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
        }
        assertEquals(json.get("carga_minima").getAsInt(), Pressure.MIN_TICKS);
        assertEquals(json.get("carga_llena").getAsInt(), Pressure.FULL_TICKS);
        assertEquals(json.get("estalla").getAsInt(), Pressure.BURST_TICKS);
        assertEquals(json.get("descanso").getAsInt(), Pressure.REST_TICKS);
        assertEquals(json.get("dano_minimo").getAsFloat(), Pressure.damage(0));
        assertEquals(json.get("dano_maximo").getAsFloat(), Pressure.damage(Pressure.FULL_TICKS));
        assertEquals(json.get("radio_minimo").getAsFloat(), Pressure.radius(0));
        assertEquals(json.get("radio_maximo").getAsFloat(), Pressure.radius(Pressure.FULL_TICKS));
        assertEquals(json.get("velocidad_minima").getAsFloat(), Pressure.speed(0));
        assertEquals(json.get("velocidad_maxima").getAsFloat(), Pressure.speed(Pressure.FULL_TICKS));
        assertEquals(json.get("empuje_minimo").getAsFloat(), Pressure.knockback(0));
        assertEquals(json.get("empuje_maximo").getAsFloat(), Pressure.knockback(Pressure.FULL_TICKS));
        assertEquals(json.get("dano_en_la_mano").getAsFloat(), Pressure.HAND_DAMAGE);
        assertEquals(0, json.get("brasa").getAsInt(), "El matraz lanzado no gasta Brasa");
    }

    @Test
    void elPrimerEstallidoDuelePeroNoMata() {
        for (float health = 0.5F; health <= 20; health += 0.5F) {
            assertTrue(Pressure.handDamage(health, true) < health, "Con " + health + " de vida lo mataría");
        }
        assertEquals(Pressure.HAND_DAMAGE, Pressure.handDamage(20, true));
        assertEquals(Pressure.HAND_DAMAGE, Pressure.handDamage(2, false));
        assertTrue(Pressure.FIRST_FIRE_REACH <= 7, "El fuego de la misión no cabe en su bloque");
    }
}
