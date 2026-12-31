package com.codecinis.core.herreria;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class HerreriaTest {
    @Test void todasLasFormasSalenEnteras() {
        int n = 0;
        for (int f = 0; f < 5; f++) for (int a = 0; a < Moldes.PARTES[f][0].length; a++) for (int b = 0; b < Moldes.PARTES[f][1].length; b++) for (int c = 0; c < Moldes.PARTES[f][2].length; c++) for (int g = f == 0 ? 380 : 600; g <= 600; g += 55) {
            Hoja h = Moldes.llena(f, a, b, c, g);
            assertTrue(h.entera(), Moldes.FAMILIA[f] + " " + a + " " + b + " " + c + " " + g);
            if (f == 0) assertEquals(g, h.granos());
            if (g == 600) n++;
        }
        assertEquals(138, n);
    }

    @Test void martillarNoCortaNiPierdeMetal() {
        Random r = new Random(3);
        for (int i = 0; i < 2000; i++) {
            int g = 380 + r.nextInt(221), a = i % 8, b = i / 8 % 4, c = i / 32 % 3;
            Martillo m = new Martillo(a, b, c, g);
            for (int k = 0; k < 14; k++) m.golpea(r.nextInt(32), r.nextInt(31), r.nextInt(3));
            assertTrue(m.hoja().entera());
            assertEquals(g, m.hoja().granos());
            Martillo otra = Martillo.desde(a, b, c, g, m.golpes());
            assertNotNull(otra);
            for (int p = 0; p < Moldes.N; p++) assertEquals(m.hoja().hay(p % 32, p / 32), otra.hoja().hay(p % 32, p / 32));
        }
    }

    @Test void cadaLadoDelMartilloHaceLoSuyo() {
        int antes = ancho(new Martillo(0, 0, 1, 430).hoja());
        Martillo ancha = new Martillo(0, 0, 1, 430), larga = new Martillo(0, 0, 1, 430), curva = new Martillo(0, 0, 1, 430);
        for (int k = 0; k < 4; k++) {
            ancha.golpea(18, 8 + k * 4, Martillo.ANCHA);
            larga.golpea(18, 8 + k * 4, Martillo.LARGA);
            curva.golpea(18, 8 + k * 4, Martillo.CURVA);
        }
        assertTrue(ancho(ancha.hoja()) > antes);
        assertTrue(ancho(larga.hoja()) < antes);
        assertTrue(curva.hoja().hay(24, 6) && !new Martillo(0, 0, 1, 430).hoja().hay(24, 6) || curva.hoja().hay(8, 6));
    }

    private static int ancho(Hoja h) {
        int m = 0;
        for (int y = 0; y < 28; y++) {
            int n = 0;
            for (int x = 0; x < 32; x++) if (h.hay(x, y)) n++;
            m = Math.max(m, n);
        }
        return m;
    }

    @Test void loQueLlegaMalNoEntra() {
        assertNull(Martillo.desde(0, 0, 0, 430, new byte[] {1}));
        assertNull(Martillo.desde(9, 0, 0, 430, new byte[0]));
        assertNull(Martillo.desde(0, 0, 0, 100, new byte[0]));
        assertNull(Martillo.desde(0, 0, 0, 430, new byte[] {5, 40}));
    }

    @Test void ningunMaterialEsMejor() {
        for (int m = 0; m < Aleacion.MATERIAL.length; m++) {
            int s = 0;
            for (int i = 0; i < 6; i++) s += Aleacion.punto(m, i);
            assertEquals(12, s, Aleacion.MATERIAL[m]);
        }
        for (int a = 0; a < 22; a++) for (int b = 0; b < 22; b++) for (int q = 2; q <= 4; q++) {
            Aleacion x = new Aleacion(a, b, q), y = Aleacion.lee(x.guardada());
            float s = 0;
            for (float v : x.reparte()) s += v;
            assertEquals(12, s, .001f);
            assertArrayEquals(x.reparte(), y.reparte());
            assertTrue(x.reaccion() >= -1 && x.reaccion() < 36);
        }
    }

    @Test void lasReaccionesSonTreintaYSeisYSinOrden() {
        boolean[] v = new boolean[36];
        for (int a = 0; a < 8; a++) for (int b = 0; b < 8; b++) {
            assertEquals(Aleacion.reaccion(a, b), Aleacion.reaccion(b, a));
            v[Aleacion.reaccion(a, b)] = true;
        }
        for (boolean b : v) assertTrue(b);
    }
}
