package com.codecinis.core.herreria;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Los números de las armas del Fogón, simulados antes de fijarlos: todas las formas con los tres metales. */
class ForjadaTest {
    /** Segundos que tarda en caer un zombi (20 de vida, 2 de armadura), golpeando siempre con el arma cargada. */
    private static float pelea(float dano, float rapidez) {
        float pasa = dano * (1 - Math.min(20, Math.max(2 / 5F, 2 - 4 * dano / 8)) / 25);
        return (float) Math.ceil(20 / pasa) / rapidez;
    }

    @Test
    void todasQuedanEntreLaEspadaDePiedraYLaDeDiamante() {
        float piedra = pelea(5, 1.6F), diamante = pelea(7, 1.6F), lenta = 0, veloz = 99, corta = 99, larga = 0;
        int cuantas = 0;
        for (int p = 0; p < Forjada.PUNTAS; p++) for (int c = 0; c < Forjada.CRUCES; c++) for (int m = 0; m < Forjada.MANGOS; m++)
            for (int a = 0; a < 27; a++) for (int g = 0; g <= 12; g += 6) {
                byte[] golpes = new byte[g * 2];
                Martillo martillo = new Martillo(p, c, m, Forjada.GRANOS);
                int dados = 0;
                for (int k = 0; k < 40 && dados < g; k++) if (martillo.golpea(10 + k % 12, 6 + k % 20, k % 3)) dados++;
                if (dados < g) continue;
                golpes = martillo.golpes();
                Forjada f = Forjada.de(p, c, m, a % 3, a / 3 % 3, a / 9, golpes);
                assertNotNull(f);
                Forjada.Numeros n = f.numeros();
                assertTrue(n.dps() >= Forjada.DPS_MIN - 1e-3F && n.dps() <= Forjada.DPS_MAX + 1e-3F, "dps " + n.dps());
                assertEquals(n.dps(), n.dano() * n.rapidez(), 1e-3F);
                assertTrue(n.rapidez() >= 1.1F && n.rapidez() <= 2.2F + 1e-3F, "rapidez " + n.rapidez());
                assertTrue(n.alcance() >= 2.6F && n.alcance() <= 4 + 1e-3F, "alcance " + n.alcance());
                assertTrue(n.empuje() >= 0 && n.empuje() <= 1);
                // La pelea: nunca peor que la espada de piedra ni mejor que la de diamante, con un golpe de holgura.
                float tarda = pelea(n.dano(), n.rapidez());
                assertTrue(tarda <= piedra + 1 / n.rapidez() + 1e-3F, "más lenta que la piedra: " + tarda + " contra " + piedra);
                assertTrue(tarda >= diamante - 1 / n.rapidez() - 1e-3F, "más rápida que el diamante: " + tarda + " contra " + diamante);
                lenta = Math.max(lenta, n.rapidez());
                veloz = Math.min(veloz, n.rapidez());
                corta = Math.min(corta, n.alcance());
                larga = Math.max(larga, n.alcance());
                cuantas++;
            }
        assertTrue(cuantas > 3000, "se simularon " + cuantas);
        // El molde se nota: hay armas rápidas y lentas, cortas y largas.
        assertTrue(lenta - veloz > .4F, "rapidez de " + veloz + " a " + lenta);
        assertTrue(larga - corta > .5F, "alcance de " + corta + " a " + larga);
    }

    @Test
    void elMoldeNoCambiaElTotal() {
        float uno = Forjada.de(0, 0, 0, 0, 0, 0, new byte[0]).numeros().dps();
        for (int p = 0; p < Forjada.PUNTAS; p++) for (int c = 0; c < Forjada.CRUCES; c++) for (int m = 0; m < Forjada.MANGOS; m++)
            assertEquals(uno, Forjada.de(p, c, m, 0, 0, 0, new byte[0]).numeros().dps(), 1e-4F);
        // El hierro tiene más filo que el cobre y el oro; trabajarla con el martillo la mejora un poco.
        assertTrue(uno > Forjada.de(0, 0, 0, 1, 1, 1, new byte[0]).numeros().dps());
        Martillo martillo = new Martillo(0, 0, 0, Forjada.GRANOS);
        assertTrue(martillo.golpea(16, 12, Martillo.ANCHA));
        assertTrue(Forjada.de(0, 0, 0, 0, 0, 0, martillo.golpes()).numeros().dps() > uno);
    }

    @Test
    void seGuardaEnPocosBytesYLoQueNoValeSeRechaza() {
        Martillo martillo = new Martillo(2, 1, 2, Forjada.GRANOS);
        assertTrue(martillo.golpea(14, 10, Martillo.LARGA));
        assertTrue(martillo.golpea(18, 14, Martillo.CURVA));
        Forjada f = Forjada.de(2, 1, 2, 0, 1, 2, martillo.golpes());
        byte[] b = f.bytes();
        assertEquals(14, b.length);
        assertTrue(b.length <= 34);
        Forjada otra = Forjada.lee(b);
        assertNotNull(otra);
        assertArrayEquals(b, otra.bytes());
        assertEquals(1, otra.metal(1));
        assertEquals(2, otra.golpes());
        assertEquals(Forjada.GRANOS, otra.hoja().granos());
        // Un molde que el Fogón no tiene, un metal que no es de los tres, otra familia, o bytes de más o de menos.
        assertNull(Forjada.de(4, 0, 0, 0, 0, 0, new byte[0]));
        assertNull(Forjada.de(0, 0, 0, 3, 0, 0, new byte[0]));
        byte[] mal = b.clone();
        mal[0] = Moldes.ESCUDO;
        assertNull(Forjada.lee(mal));
        assertNull(Forjada.lee(new byte[9]));
        assertNull(Forjada.lee(new byte[36]));
        mal = b.clone();
        mal[5] = 3;
        assertNull(Forjada.lee(mal), "una mezcla no es metal puro");
    }
}
