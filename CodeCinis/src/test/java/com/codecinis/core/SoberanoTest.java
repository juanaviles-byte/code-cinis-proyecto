package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.soberano.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class SoberanoTest {
    @Test void laArenaNoCambia() {
        Corte c = new Corte();
        assertEquals(.4F, c.protege(), 1e-5);
        c.sale(1, Especie.ZOMBI, 0, false);
        c.sale(2, Especie.ARANA, 0, false);
        assertEquals(5, c.prestados());
        assertEquals(10, c.prestados() + c.cubren());
        assertTrue(c.vuelve(1));
        assertFalse(c.vuelve(1));
        assertEquals(8, c.cubren());
    }

    @Test void topePorRango() {
        assertArrayEquals(new int[] {1, 1, 2, 3, 3}, new int[] {Corte.tope(0), Corte.tope(1), Corte.tope(2), Corte.tope(3), Corte.tope(4)});
        Corte c = new Corte();
        c.sale(1, Especie.ARANA, 0, false);
        assertEquals(Corte.Respuesta.LLENA, c.puede(Especie.ARANA, 0, 100, 1000));
        assertEquals(Corte.Respuesta.ESPERA, c.puede(Especie.ARANA, 3, 100, 10));
        assertEquals(Corte.Respuesta.SIN_BRASA, c.puede(Especie.ARANA, 3, 11, 1000));
        assertEquals(Corte.Respuesta.SALE, c.puede(Especie.ARANA, 3, 12, 1000));
        c.sale(2, Especie.ZOMBI, 0, true);
        c.sale(3, Especie.ZOMBI, 0, true);
        assertEquals(8, c.prestados());
        assertThrows(IllegalStateException.class, () -> c.sale(4, Especie.ARANA, 0, true));
    }

    @Test void seVanSolos() {
        Corte c = new Corte();
        c.sale(7, Especie.ARANA, 100, false);
        assertEquals(0, c.cumplidos(100 + Especie.ARANA.dura() - 1).length);
        assertArrayEquals(new int[] {7}, c.cumplidos(100 + Especie.ARANA.dura()));
    }

    @Test void recogerNoEsUnAbuso() {
        Corte c = new Corte();
        assertFalse(c.recoge(0), "sin corte no hay nada que recoger");
        c.sale(1, Especie.ZOMBI, 0, false);
        assertTrue(c.recoge(50));
        assertEquals(0, c.cuantos());
        assertEquals(0, c.recibe(10), 1e-5, "10 por 0,6 son 6: caben en el manto");
        assertEquals(4, c.recibe(10), 1e-5);
        c.sale(2, Especie.ZOMBI, 200, false);
        assertFalse(c.recoge(349), "quince segundos");
        assertTrue(c.recoge(350));
    }

    @Test void marea() {
        Corte c = new Corte();
        assertFalse(c.puedeMarea(19, 0));
        assertTrue(c.puedeMarea(20, 0));
        c.saleMarea(0);
        assertFalse(c.puedeMarea(100, Corte.MAREA_CADA - 1));
        assertTrue(c.puedeMarea(100, Corte.MAREA_CADA));
    }

    @Test void elLibroAvisaYLaMascaraResponde() {
        Vinculo v = new Vinculo();
        assertTrue(v.avisa(9, 0));
        assertFalse(v.avisa(8, 10), "de a uno");
        assertEquals(Vinculo.Momento.AVISO, v.momento());
        assertFalse(v.caso(20));
        assertTrue(v.avisa(9, 200));
        assertTrue(v.caso(210), "al segundo caso, Acorde");
        assertEquals(Vinculo.Momento.ACORDE, v.momento());
        assertTrue(v.gastaAcorde());
        assertFalse(v.gastaAcorde());
        v.avisa(9, 400); v.caso(401); v.avisa(9, 600);
        assertFalse(v.caso(601), "una vez por pelea");
        v.terminaPelea();
        v.avisa(9, 800); v.caso(801); v.avisa(9, 1000);
        assertTrue(v.caso(1001));
    }

    @Test void desoirAgrieta() {
        Vinculo v = new Vinculo();
        v.avisa(3, 0);
        v.pasa(Vinculo.OYE - 1);
        assertEquals(0, v.grieta());
        v.pasa(Vinculo.OYE);
        assertEquals(1, v.grieta());
        assertEquals(Vinculo.Momento.DESOYE, v.momento());
        v.avisa(5, 1000);
        assertFalse(v.golpe(6, 1001), "lo hirió otro");
        assertTrue(v.golpe(5, 1002));
        assertEquals(2, v.grieta());
        v.agrieta(-5);
        assertEquals(2, v.grieta(), "no se cierra");
        v.agrieta(1000);
        assertEquals(100, v.grieta());
        assertEquals(1.12F, v.fuerza(), 1e-5);
    }

    @Test void gestos() {
        assertEquals(Gesto.CALMA, Gesto.de(20, 20, false, false));
        assertEquals(Gesto.DESAFIO, Gesto.de(20, 20, true, false));
        assertEquals(Gesto.HERIDA, Gesto.de(6, 20, true, false));
        assertEquals(Gesto.CONJURO, Gesto.de(6, 20, true, true));
    }

    @Test void vistaCabeEnUnNumero() {
        Random r = new Random(4);
        for (int i = 0; i < 20000; i++) {
            Vista v = new Vista(r.nextBoolean(), r.nextInt(11), Gesto.de(r.nextInt(4)), r.nextInt(5), Especie.de(r.nextInt(3)),
                    Vinculo.Momento.values()[r.nextInt(4)], r.nextInt(16), r.nextBoolean());
            assertEquals(v, Vista.separa(v.junta()));
        }
        assertEquals(0, Vista.rumbo(0, 5));
        assertEquals(4, Vista.rumbo(-5, 0));
        assertEquals(8, Vista.rumbo(0, -5));
    }

    /** La materia toma la forma que hace falta: varios cerca, látigo; uno cerca, garra; uno lejos, lanza; si no, solo toca. */
    @Test
    void laFormaSaleDeLoQueHayDelante() {
        assertEquals(Forma.LATIGO, Forma.elige(2, false));
        assertEquals(Forma.LATIGO, Forma.elige(5, true));
        assertEquals(Forma.GARRA, Forma.elige(1, true));
        assertEquals(Forma.LANZA, Forma.elige(0, true));
        assertEquals(Forma.TOQUE, Forma.elige(0, false));
        // Los números de partida: 4 por segundo, 3 cada 1,2 s y 2,5 a cada uno cada segundo. Tocar no hiere.
        assertEquals(4F, Forma.GARRA.dano() * 20 / Forma.GARRA.cada(), 1e-4F);
        assertEquals(3F, Forma.LANZA.dano(), 1e-4F);
        assertEquals(24, Forma.LANZA.cada());
        assertEquals(2.5F, Forma.LATIGO.dano(), 1e-4F);
        assertEquals(0F, Forma.TOQUE.dano(), 1e-4F);
        for (Forma f : Forma.values()) assertTrue(f.granos() == 60 || f.granos() == 140 || f.granos() == 260, f.id());
    }

    /** Los colores de la dirección artística, y la costra: 20 % menos de golpe y cinco segundos más para un corrupto. */
    @Test
    void elBrilloDiceQueHaceLaAccion() {
        assertEquals(0xE8323C, Brillo.ATACA.color());
        assertEquals(0x46E16E, Brillo.AYUDA.color());
        assertEquals(0xFFC850, Brillo.PROTEGE.color());
        assertEquals(0x78D2FF, Brillo.SUJETA.color());
        assertEquals(0xF2F6FF, Brillo.REVELA.color());
        assertEquals(0xFF9632, Brillo.TRANSFORMA.color());
        assertEquals(0, Brillo.ESCONDE.color());
        assertEquals(8F, Propios.pega(10, true), 1e-4F);
        assertEquals(10F, Propios.pega(10, false), 1e-4F);
        Corte corte = new Corte();
        corte.sale(7, Especie.ZOMBI, 0, false);
        assertEquals(1, corte.cumplidos(Especie.ZOMBI.dura()).length);
        assertTrue(corte.alarga(7, Propios.COSTRA_DURA));
        assertEquals(0, corte.cumplidos(Especie.ZOMBI.dura() + Propios.COSTRA_DURA - 1).length);
        assertEquals(1, corte.cumplidos(Especie.ZOMBI.dura() + Propios.COSTRA_DURA).length);
        assertFalse(corte.alarga(99, 10));
    }
}
