package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.piel.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Los especiales del Ingeniero: sus reglas y la pelea de papel con la que se fijaron sus números. */
class EspecialTest {
    private static Piel con(Armadura a, Arma w) {
        Piel p = new Piel();
        p.cambia(0);
        p.viste(0, a, 100);
        assertTrue(p.saca(0, w, 100));
        return p;
    }

    // ---------------------------------------------------------------- reglas

    @Test
    void cadaArmaDeLaPruebaTieneElSuyo() {
        for (Arma a : Arma.values()) assertEquals(a.lista(), Especial.de(a) != null, a.id());
        for (Especial e : Especial.values()) assertSame(e, Especial.de(e.arma));
    }

    @Test
    void elEspecialPegaCalientaYAbreUnaVez() {
        Piel p = con(Armadura.CAPARAZON, Arma.MAZO);
        assertEquals(12 * Especial.MAZO.fuerza, p.golpea(0, 100, Especial.MAZO), 1e-4);
        assertEquals(Especial.MAZO.calienta, p.calor.grados(0), 1e-4);
        assertEquals(65 - Especial.MAZO.abre, p.puesta(0, 100), 1e-3);
        assertEquals(65, p.puesta(200, 100), 1e-3);
    }

    @Test
    void conOtraArmaNoSale() {
        Piel p = con(Armadura.CENIDA, Arma.ESPADA);
        assertEquals(0, p.golpea(0, 100, Especial.MAZO));
        assertEquals(0, p.calor.grados(0));
    }

    @Test
    void mantenerSinParRecogeElArma() {
        for (Especial e : Especial.values()) {
            Piel p = con(Armadura.CENIDA, e.arma);
            long t = 0;
            for (; p.arma() != null && t < 400; t += e.cada) p.golpea(t, 100, e);
            assertNull(p.arma(), e.name());
            assertFalse(p.saca(t - e.cada, e.arma, 100), e.name());
            assertTrue(t >= 60, e.name() + " se pasó muy pronto: " + t);
        }
    }

    @Test
    void elViroteCalientaAlLlegarAunqueHayaCambiadoDeArma() {
        Piel p = con(Armadura.CENIDA, Arma.ESPADA);
        assertFalse(p.acierta(5, 100, Especial.BALLESTA.cada, Especial.BALLESTA.calienta));
        assertEquals(Especial.BALLESTA.calienta, p.calor.grados(5), 1e-4);
        assertSame(Arma.ESPADA, p.arma());
    }

    @Test
    void laGuardiaSeAbreHastaUnTope() {
        assertEquals(1, Especial.guardia(0));
        assertEquals(1.05f, Especial.guardia(1), 1e-4);
        assertEquals(1.25f, Especial.guardia(5), 1e-4);
        assertEquals(1.25f, Especial.guardia(50), 1e-4);
    }

    // ---------------------------------------------------------------- la línea del mazo

    /** Terreno plano con el suelo en y = 64, salvo lo que se cambie: a esa distancia, cuántos bloques más alto o más bajo. */
    private static Surco.Terreno terreno(Map<Integer, Integer> cambios) {
        return (x, y, z) -> y < 64 + cambios.getOrDefault(x, 0) ? 1 : 0;
    }

    private static Surco surco(Map<Integer, Integer> cambios) {
        return Surco.traza(terreno(cambios), .5, 64, .5, 1, 0, 5);
    }

    @Test
    void enPlanoCorreCincoBloques() {
        Surco s = surco(Map.of());
        assertEquals(5, s.largo());
        for (int i = 0; i < 5; i++) assertEquals(64, s.suelo(i), 1e-9);
    }

    @Test
    void subeUnEscalonYSeCortaEnParedesYHoyos() {
        Surco sube = surco(Map.of(2, 1, 3, 2, 4, 2, 5, 2));
        assertEquals(5, sube.largo());
        assertEquals(66, sube.suelo(4), 1e-9);
        assertEquals(2, surco(Map.of(3, 2)).largo());
        assertEquals(3, surco(Map.of(4, -5)).largo());
        assertEquals(5, surco(Map.of(4, -2, 5, -2)).largo());
        assertEquals(0, surco(Map.of(1, 3)).largo());
        assertEquals(0, Surco.traza((x, y, z) -> 0, 0, 64, 0, 1, 0, 5).largo());
    }

    @Test
    void mediosBloquesCuentan() {
        Surco s = Surco.traza((x, y, z) -> y < 64 ? 1 : y == 64 && x >= 2 ? .5 : 0, .5, 64, .5, 1, 0, 5);
        assertEquals(64, s.suelo(0), 1e-9);
        assertEquals(64.5, s.suelo(1), 1e-9);
        assertEquals(5, s.largo());
    }

    @Test
    void alcanzaSoloALosDeLaLinea() {
        Surco s = surco(Map.of());
        assertTrue(s.toca(3.5, 64, .5, .3));
        assertTrue(s.toca(3.5, 64, 1.5, .3));
        assertTrue(s.toca(1.1, 64, .5, .3));
        assertFalse(s.toca(3.5, 64, 2.5, .3), "de lado");
        assertFalse(s.toca(-1.5, 64, .5, .3), "detrás");
        assertFalse(s.toca(7.5, 64, .5, .3), "más lejos");
        assertFalse(s.toca(3.5, 67, .5, .3), "volando");
        assertFalse(surco(Map.of(3, 3)).toca(4.5, 64, .5, .3), "tras la pared");
    }

    // ---------------------------------------------------------------- la pelea de papel

    private static final int VECES = 6000;
    /** Los monstruos comunes de {@code PielTest}: vida, armadura, daño, cada, de lejos, rapidez. El primero es su frecuencia. */
    private static final double[][] M = {{18.5, 16, 0, 3, 1, 0, 1}, {18.5, 20, 0, 0, 9, 0, 1}, {18.5, 16, 0, 2, 1, 0, 1.3}, {17.9, 20, 0, 3.2, 2, 1, 1}, {17.4, 20, 2, 3, 1, 0, 1}, {1.9, 40, 0, 7, 1, 0, 1.6}, {.9, 26, 0, 4, 3, 1, 1}};

    /** Cómo juega: solo toques, solo mantener, o mantener cuando hay dos o más al alcance. */
    private enum Juega { TOCA, MANTIENE, ELIGE }

    private static final class Malo {
        double vida, armadura, dano, cada, llega, pega;
        boolean lejos;
        int golpes;
        long guardia = -1;
    }

    private static double gana(Armadura a, Arma w, Juega j, int cuantos, boolean juntos) {
        int si = 0;
        for (int s = 0; s < VECES; s++) if (pelea(new Random(s * 31L + 7), a, w, j, cuantos, juntos)) si++;
        return 100.0 * si / VECES;
    }

    private static boolean pelea(Random r, Armadura armadura, Arma w, Juega j, int cuantos, boolean juntos) {
        List<Malo> e = new ArrayList<>();
        for (int i = 0; i < cuantos; i++) {
            double x = r.nextDouble() * 93.6;
            int k = 0;
            while (k < 6 && (x -= M[k][0]) > 0) k++;
            Malo q = new Malo();
            q.vida = M[k][1];
            q.armadura = M[k][2];
            q.dano = M[k][3];
            q.cada = M[k][4];
            q.lejos = M[k][5] > 0;
            q.llega = q.lejos ? 0 : (2 + i * .55 + r.nextDouble() * .6) / M[k][6];
            q.pega = q.lejos ? r.nextDouble() * q.cada + .8 : q.llega + .25;
            e.add(q);
        }
        Especial s = Especial.de(w);
        Piel p = con(armadura, w);
        double vida = 20;
        int brasa = 100;
        long turno = 8;
        for (long t = 1; t < 1200; t++) {
            double ahora = t / 20.0;
            if (e.isEmpty()) return true;
            if (p.arma() == null) p.saca(t, w, brasa);
            if (t >= turno && p.arma() != null && p.calor.grados(t) >= Calor.AL_ROJO) {
                Calor.Vapor v = p.cierra(t, brasa);
                p.saca(t, w, brasa);
                turno = t + 14;
                for (Malo q : e) if (v.dano() > 0 && !q.lejos && ahora >= q.llega) {
                    q.pega = Math.max(q.pega, ahora + v.empuje() / 20.0);
                    q.vida -= v.dano();
                }
            }
            if (t >= turno && p.arma() != null) turno = t + golpe(r, p, w, s, j, e, ahora, t, brasa, juntos);
            e.removeIf(q -> q.vida <= 0);
            for (Malo q : e) if (ahora >= q.pega) {
                q.pega = ahora + q.cada;
                double esquiva = armadura == Armadura.CENIDA ? .85 : 1;
                if (r.nextDouble() < (q.lejos ? .5 : .62) * esquiva) vida -= p.recibe(t, (float) q.dano, brasa);
            }
            p.puesta(t, brasa);
            brasa -= p.cobra();
            if (vida <= 0) return false;
        }
        return true;
    }

    /** Un golpe del jugador. Devuelve los ticks hasta el próximo. */
    private static int golpe(Random r, Piel p, Arma w, Especial s, Juega j, List<Malo> e, double ahora, long t, int brasa, boolean juntos) {
        List<Malo> cerca = new ArrayList<>(), linea = new ArrayList<>();
        for (Malo q : e) {
            // Los que tiran de lejos se alcanzan caminando hasta ellos; los especiales largos llegan medio segundo antes.
            if (w.deLejos || (q.lejos ? ahora > 2.4 : ahora >= q.llega)) cerca.add(q);
            if (w.deLejos || (q.lejos ? ahora > 2 : ahora >= q.llega - .5)) linea.add(q);
        }
        cerca.sort(Comparator.comparingDouble(q -> q.llega));
        linea.sort(Comparator.comparingDouble(q -> q.llega));
        boolean especial = j == Juega.MANTIENE || j == Juega.ELIGE && (s.varios > 1 ? linea.size() > 1 : cerca.isEmpty() || w == Arma.TALADRO);
        List<Malo> van = especial && s.alcance > 3 ? linea : cerca;
        if (van.isEmpty()) return 4;
        double acierta = w.deLejos ? .72 : .8;
        if (!especial) {
            if (r.nextDouble() < acierta) hiere(r, van.get(0), p.golpea(t, brasa), t);
            return w.cada;
        }
        List<Malo> dan = new ArrayList<>();
        for (Malo q : van) if (dan.size() < s.varios && r.nextDouble() < (q == van.get(0) ? acierta : w == Arma.MAZO ? juntos ? .8 : .5 : juntos ? .6 : .35)) dan.add(q);
        if (w == Arma.BALLESTA) p.abre(t, brasa, s.abre);
        if (dan.isEmpty()) return s.cada;
        float dano;
        if (w == Arma.BALLESTA) {
            dano = w.dano * s.fuerza * p.calor.fuerza(t);
            p.acierta(t, brasa, s.cada, s.calienta);
        } else dano = p.golpea(t, brasa, s);
        for (Malo q : dan) {
            hiere(r, q, dano, t);
            if (w == Arma.MAZO) q.pega = Math.max(q.pega, ahora + Especial.ATURDE / 20.0);
            if (w == Arma.TALADRO) {
                q.golpes = t < q.guardia ? q.golpes + 1 : 1;
                q.guardia = t + Especial.GUARDIA_DURA;
            }
        }
        return s.cada;
    }

    private static void hiere(Random r, Malo q, double d, long t) {
        d *= t < q.guardia ? Especial.guardia(q.golpes) : 1;
        q.vida -= d * (1 - Math.min(20, Math.max(q.armadura / 5, q.armadura - 4 * d / 8)) / 25);
    }

    @Test
    void ningunaArmaGanaSiempre() {
        compara(false);
    }

    /** Lo mismo cuando vienen muy juntos, que es lo que más conviene al mazo y al abanico. */
    @Test
    void niCuandoVienenJuntos() {
        compara(true);
    }

    private static void compara(boolean juntos) {
        Map<Arma, double[]> mejor = new EnumMap<>(Arma.class);
        for (Especial s : Especial.values()) for (Armadura a : Armadura.values()) {
            StringBuilder l = new StringBuilder(String.format("PELEA %s %-9s %-9s", juntos ? "juntos " : "sueltos", s.name(), a.name()));
            for (Juega j : Juega.values()) {
                double tres = gana(a, s.arma, j, 3, juntos);
                l.append(String.format("  %s %5.1f (uno %5.1f)", j.name().toLowerCase(Locale.ROOT), tres, gana(a, s.arma, j, 1, juntos)));
                double[] m = mejor.computeIfAbsent(s.arma, k -> new double[2]);
                m[a.ordinal()] = Math.max(m[a.ordinal()], tres);
            }
            System.out.println(l);
        }
        for (Armadura a : Armadura.values()) for (Arma w : new Arma[] {Arma.MAZO, Arma.BALLESTA, Arma.TALADRO}) {
            double espada = mejor.get(Arma.ESPADA)[a.ordinal()], otra = mejor.get(w)[a.ordinal()];
            assertTrue(otra <= espada + 8, w + " con " + a + ": " + otra + " contra " + espada);
            assertTrue(otra >= espada - 20, w + " con " + a + " no sirve: " + otra + " contra " + espada);
        }
    }
}
