package com.codecinis.nexo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Las cuentas de lo que lee la tablet: la Brasa en pasos y cuándo se da por cambiada la hora. */
class EstadoParaNexoTest {
    @Test
    void laBrasaVaEnPasosDeCincoCentesimas() {
        assertEquals(0F, EstadoParaNexo.paso(-0.3F));
        assertEquals(1F, EstadoParaNexo.paso(1.7F));
        assertEquals(0.5F, EstadoParaNexo.paso(0.51F));
        assertEquals(0.55F, EstadoParaNexo.paso(0.53F));
    }

    @Test
    void laHoraSeAvisaAlEmpezarCadaMinutoYSiSalta() {
        assertTrue(EstadoParaNexo.avisaLaHora(Long.MIN_VALUE, 1000, 0, true), "La primera vez");
        assertFalse(EstadoParaNexo.avisaLaHora(1000, 1400, 400, true), "Corre sola: no hay que avisar");
        assertTrue(EstadoParaNexo.avisaLaHora(1000, 2200, EstadoParaNexo.MINUTO, true), "Pasó un minuto");
        assertTrue(EstadoParaNexo.avisaLaHora(1000, 13000, 100, true), "Saltó: durmió o usó un comando");
        assertFalse(EstadoParaNexo.avisaLaHora(1000, 1000, 600, false), "Detenida y quieta");
        assertTrue(EstadoParaNexo.avisaLaHora(1000, 1600, 600, false), "Detenida, pero alguien la movió");
        assertFalse(EstadoParaNexo.avisaLaHora(23900, 100, 200, true), "Pasar de un día al otro no es un salto");
    }
}
