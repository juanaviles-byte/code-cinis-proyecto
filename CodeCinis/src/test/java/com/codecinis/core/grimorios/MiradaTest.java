package com.codecinis.core.grimorios;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** La pista «Clic dcho.: hablarle» sale la primera vez que se mira a un portador. No puede volver a salir al cerrar la conversación: taparía lo que el portador acaba de responder. */
class MiradaTest {
    private int cuenta, avisos;
    /** Lo que hace la pantalla en cada tick. */
    private void pasan(int ticks, boolean mirando, boolean pantalla) { for (int i = 0; i < ticks; i++) { if (mirando && !pantalla && cuenta == Portadores.AVISA) avisos++; cuenta = Portadores.mirada(cuenta, mirando, pantalla); } }

    @Test
    void alMirarAUnPortadorAvisaUnaSolaVez() { pasan(200, true, false); assertEquals(1, avisos); }

    @Test
    void alCerrarUnaConversacionLargaNoRepiteElAviso() { pasan(20, true, false); pasan(200, true, true); pasan(100, true, false); assertEquals(1, avisos); }

    @Test
    void siLeHablaApenasLoMiraElAvisoNoTapaLaRespuesta() { pasan(3, true, false); pasan(200, true, true); pasan(100, true, false); assertEquals(0, avisos); }

    @Test
    void siDejaDeMirarloYVuelveAvisaDeNuevo() { pasan(20, true, false); pasan(40, false, false); pasan(20, true, false); assertEquals(2, avisos); }

    @Test
    void unaPantallaSinHaberloMiradoNoCuentaComoHaberleHablado() { pasan(100, false, true); pasan(20, true, false); assertEquals(1, avisos); }
}
