package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.piel.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class PielTest {
    private static Piel con(Armadura a, Arma w) {
        Piel p = new Piel();
        p.cambia(0);
        p.viste(0, a, 100);
        if (w != null) assertTrue(p.saca(0, w, 100));
        return p;
    }

    @Test
    void protegeLoAprobado() {
        assertEquals(.36f, con(Armadura.CENIDA, Arma.ESPADA).proteccion(0, 100), 1e-4);
        assertEquals(.51f, con(Armadura.CAPARAZON, Arma.ESPADA).proteccion(0, 100), 1e-4);
        assertEquals(.36f, con(Armadura.CENIDA, Arma.MAZO).proteccion(0, 100), 1e-4);
        assertEquals(.39f, con(Armadura.CAPARAZON, Arma.MAZO).proteccion(0, 100), 1e-4);
        assertEquals(0, new Piel().proteccion(0, 100));
    }

    @Test
    void cedeYVuelveGastandoBrasa() {
        Piel p = con(Armadura.CENIDA, null);
        p.recibe(100, 5, 100);
        assertEquals(40, p.puesta(100, 100), 1e-3);
        assertEquals(40, p.puesta(159, 100), 1e-3);
        assertEquals(49, p.puesta(180, 100), 1e-3);
        assertEquals(60, p.puesta(400, 100), 1e-3);
        assertEquals(2, p.cobra());
        assertEquals(0, p.cobra());
    }

    @Test
    void consultarSeguidoOUnaVezDaLoMismo() {
        Piel a = con(Armadura.CAPARAZON, null), b = con(Armadura.CAPARAZON, null);
        a.recibe(10, 20, 100);
        b.recibe(10, 20, 100);
        for (int t = 10; t < 90; t++) a.puesta(t, 100);
        assertEquals(b.puesta(90, 100), a.puesta(90, 100), .01);
    }

    @Test
    void sinBrasaNoVuelve() {
        Piel p = con(Armadura.CENIDA, null);
        p.recibe(0, 5, 0);
        assertEquals(40, p.puesta(1000, 0), 1e-3);
    }

    @Test
    void elCalorPideCerrarATiempo() {
        Piel p = con(Armadura.CENIDA, Arma.ESPADA);
        long t = 0;
        float antes = 0;
        for (int i = 0; i < 6; i++, t += 13) antes = p.golpea(t, 100);
        assertEquals(6 * Calor.FUERZA_AL_ROJO, antes, 1e-3);
        assertTrue(p.cierra(t, 100).dano() > 2);
        assertNull(p.arma());
        p.saca(t, Arma.ESPADA, 100);
        int golpes = 0;
        while (p.arma() != null) {
            p.golpea(t += 13, 100);
            golpes++;
        }
        assertTrue(golpes == 7 || golpes == 8, "" + golpes);
        assertFalse(p.saca(t, Arma.ESPADA, 100));
        assertTrue(p.saca(t + Calor.RECOGIDA, Arma.ESPADA, 100));
    }

    @Test
    void prestarPielDescubre() {
        Piel p = con(Armadura.CAPARAZON, null);
        assertTrue(p.presta(25));
        assertEquals(75, p.puesta(0, 100), 1e-3);
        assertFalse(p.presta(80));
        p.recoge();
        assertEquals(100, p.puesta(0, 100), 1e-3);
    }

    @Test
    void lasArmasSinNumerosNoSalen() {
        assertFalse(con(Armadura.CENIDA, null).saca(0, Arma.SIERRA, 100));
    }

    /** La misma pelea de papel con la que se fijaron los números: tres monstruos comunes contra espada y Ceñida. */
    @Test
    void cerrarAlRojoGanaMasQueNoCerrar() {
        int nunca = gana(0), pronto = gana(2), rojo = gana(4);
        System.out.println("PELEA nunca " + nunca + " pronto " + pronto + " al rojo " + rojo);
        assertTrue(rojo >= nunca + 4 && nunca >= pronto + 5, nunca + " " + pronto + " " + rojo);
        assertTrue(rojo > 78 && rojo < 91, "" + rojo);
    }

    private static final double[][] M = {{18.5, 16, 0, 3, 1, 0, 1}, {18.5, 20, 0, 0, 9, 0, 1}, {18.5, 16, 0, 2, 1, 0, 1.3}, {17.9, 20, 0, 3.2, 2, 1, 1}, {17.4, 20, 2, 3, 1, 0, 1}, {1.9, 40, 0, 7, 1, 0, 1.6}, {.9, 26, 0, 4, 3, 1, 1}};

    private static int gana(int cierra) {
        int si = 0, veces = 4000;
        for (int s = 0; s < veces; s++) if (pelea(new Random(s * 31L + 7), cierra)) si++;
        return Math.round(100f * si / veces);
    }

    private static boolean pelea(Random r, int cierra) {
        List<double[]> e = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            double x = r.nextDouble() * 93.7;
            int k = 0;
            while (k < 6 && (x -= M[k][0]) > 0) k++;
            double[] m = M[k];
            double llega = m[5] > 0 ? 0 : (2 + i * .55 + r.nextDouble() * .6) / m[6];
            e.add(new double[] {m[1], m[2], m[3], m[4], m[5], llega, m[5] > 0 ? r.nextDouble() * m[4] + .8 : llega + .25});
        }
        Piel p = con(Armadura.CENIDA, Arma.ESPADA);
        double vida = 20, turno = .4;
        int brasa = 100;
        for (long t = 1; t < 1200; t++) {
            double ahora = t / 20.0;
            turno -= .05;
            if (e.isEmpty()) return true;
            if (p.arma() == null) p.saca(t, Arma.ESPADA, brasa);
            if (cierra > 0 && turno <= 0 && p.arma() != null && p.calor.grados(t) >= cierra) {
                Calor.Vapor v = p.cierra(t, brasa);
                p.saca(t, Arma.ESPADA, brasa);
                turno = .7;
                for (double[] q : e) if (v.dano() > 0 && ahora >= q[5] && q[4] == 0) {
                    q[6] = Math.max(q[6], ahora + 1.4);
                    q[0] -= v.dano();
                }
            }
            if (turno <= 0 && p.arma() != null) {
                double[] cerca = null;
                for (double[] q : e) if ((q[4] == 0 ? ahora >= q[5] : ahora > 2.4) && (cerca == null || q[5] < cerca[5])) cerca = q;
                if (cerca != null && r.nextDouble() < .8) cerca[0] -= baja(p.golpea(t, brasa) * (r.nextDouble() < .2 ? 1.25 : 1), cerca[1]);
                turno = .625;
            }
            e.removeIf(q -> q[0] <= 0);
            for (double[] q : e) if (ahora >= q[6]) {
                q[6] = ahora + q[3];
                if (r.nextDouble() < (q[4] == 0 ? .62 : .5) * .85) vida -= p.recibe(t, (float) q[2], brasa);
            }
            p.puesta(t, brasa);
            brasa -= p.cobra();
            if (vida <= 0) return false;
        }
        return true;
    }

    private static double baja(double d, double a) {
        return d * (1 - Math.min(20, Math.max(a / 5, a - 4 * d / 8)) / 25);
    }

    /** Lo que viaja para dibujar la piel: un número, con la piel en dieciseisavos de la armadura completa. */
    @org.junit.jupiter.api.Test
    void laVistaDeLaPielCabeEnUnNumero() {
        int n = com.codecinis.ingeniero.Ingeniero.junta(Armadura.CAPARAZON, 50, Arma.MAZO, true);
        org.junit.jupiter.api.Assertions.assertEquals(1, n & 1);
        org.junit.jupiter.api.Assertions.assertEquals(Armadura.CAPARAZON.ordinal(), n >> 1 & 1);
        org.junit.jupiter.api.Assertions.assertEquals(8, n >> 2 & 31);
        org.junit.jupiter.api.Assertions.assertEquals(Arma.MAZO.ordinal() + 1, n >> 7 & 15);
        org.junit.jupiter.api.Assertions.assertEquals(1, n >> 11 & 1);
        // Guardada no muestra nada; con muy poca piel, igual se ve el primer paso.
        org.junit.jupiter.api.Assertions.assertEquals(0, com.codecinis.ingeniero.Ingeniero.junta(Armadura.CENIDA, 0, null, false) >> 2 & 31);
        org.junit.jupiter.api.Assertions.assertEquals(1, com.codecinis.ingeniero.Ingeniero.junta(Armadura.CENIDA, 1, null, false) >> 2 & 31);
        org.junit.jupiter.api.Assertions.assertEquals(16, com.codecinis.ingeniero.Ingeniero.junta(Armadura.CENIDA, 60, null, false) >> 2 & 31);
    }
}
