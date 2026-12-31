package com.codecinis.core.guerra;

import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.core.guerra.Batalla.*;
import com.codecinis.core.guerra.Estratega.Manera;
import java.util.*;
import org.junit.jupiter.api.Test;

class BatallaTest {
    private interface Manda { void ordena(Batalla b, Random r); }
    private static Batalla nueva(List<Cual> a, List<Cual> b, Random r) {
        Batalla q = new Batalla(); if (r.nextInt(3) == 0) for (int x = 0; x < 9; x++) q.suelo[4][x] = Suelo.RIO; for (int i = 0; i < 10; i++) q.suelo[2 + r.nextInt(5)][r.nextInt(9)] = Suelo.values()[new int[] {1, 1, 4, 5}[r.nextInt(4)]]; q.abrePaso(r); q.plantaPuestos(r); q.pon(0, a, r); q.pon(1, b, r); q.empieza(); return q;
    }
    private static final Manda PIENSA = (b, r) -> Estratega.ordena(b, 0, Manera.CAUTA, 0, r), QUIETO = (b, r) -> { for (Pieza p : b.son) if (p.lado == 0) p.postura = Postura.SOSTIENE; },
        FRENTE = (b, r) -> { for (Pieza p : b.son) if (p.lado == 0 && p.vive() && p.es != Cual.REY) { int[] m = null; for (int[] c : b.puede(p)) if (m == null || c[1] > m[1]) m = c; b.ordena(p, m[0], m[1], Postura.ATACA); } };
    private static double gana(Manda m, List<Cual> yo, double torpe, int n) { Random r = new Random(7); int g = 0; for (int i = 0; i < n; i++) { Batalla b = nueva(yo, Estratega.vienen(yo, 1, r), r); Manera q = Manera.values()[r.nextInt(4)]; while (b.gano < 0) { m.ordena(b, r); Estratega.ordena(b, 1, q, torpe, r); b.pasa(r); } assertTrue(b.jornada <= Batalla.TOPE); assertFalse(b.por.isEmpty()); if (b.gano == 0) g++; } return 100.0 * g / n; }

    @Test void pensarGanaYQuedarseQuietoNo() {
        for (List<Cual> l : List.of(Estratega.leva(0, 0, 0, List.of()), Estratega.leva(4, 4, 2, List.of()))) { double piensa = gana(PIENSA, l, .4, 300), quieto = gana(QUIETO, l, .4, 150), frente = gana(FRENTE, l, .4, 150); assertTrue(piensa > 35 && piensa < 80, "pensar " + piensa); assertTrue(quieto < 10, "quieto " + quieto); assertTrue(frente < 30, "de frente " + frente); }
        assertTrue(gana(PIENSA, Estratega.leva(0, 0, 0, List.of()), 1.1, 300) > 55, "la primera tiene que poder ganarse");
    }
    @Test void nadieEntraAlAguaYSiempreHayPaso() { Random r = new Random(3); for (int i = 0; i < 60; i++) { Batalla b = nueva(Estratega.leva(4, 4, 2, List.of()), Estratega.leva(4, 4, 2, List.of()), r); assertEquals(3, b.puestos.size()); for (int j = 0; j < 8 && b.gano < 0; j++) { Estratega.ordena(b, 0, Manera.PINZA, .2, r); Estratega.ordena(b, 1, Manera.FINTA, .2, r); b.pasa(r); Set<Integer> en = new HashSet<>(); for (Pieza p : b.son) if (p.vive()) { assertTrue(b.suelo[p.y][p.x].pasa()); assertTrue(en.add(p.y * 9 + p.x), "dos en la misma casilla"); } } } }
    @Test void loQueNoSeVeNoViaja() {
        Random r = new Random(5); Batalla b = nueva(Estratega.leva(4, 4, 2, List.of()), Estratega.leva(4, 4, 2, List.of()), r); b.manera = Manera.PINZA; Batalla v = b.paraVer(0); assertEquals(Manera.DIRECTA, v.manera); assertEquals(b.son.size(), v.son.size()); int escondidos = 0;
        for (Pieza p : b.son) { Pieza q = v.son.get(p.id); if (p.lado == 0 || b.ve(0, p)) { assertEquals(p.x, q.x); assertEquals(p.es, q.es); } else { escondidos++; assertFalse(q.vive(), "se ve a quien no se ve"); assertEquals(Cual.PEON, q.es, "dice que clase de gente es"); } } assertTrue(escondidos > 5);
        // Y nunca la orden del otro.
        for (int i = 0; i < 6; i++) { Estratega.ordena(b, 0, Manera.DIRECTA, 0, r); Estratega.ordena(b, 1, Manera.DIRECTA, 0, r); for (Pieza p : b.paraVer(0).son) if (p.lado == 1) { assertEquals(p.x, p.ax); assertEquals(p.y, p.ay); assertEquals(Postura.ATACA, p.postura); } b.pasa(r); }
    }
    @Test void seGuardaYVuelveIgual() { Random r = new Random(9); Batalla b = nueva(Estratega.leva(2, 2, 2, List.of()), Estratega.leva(2, 2, 2, List.of()), r); for (int i = 0; i < 4; i++) { Estratega.ordena(b, 0, Manera.DIRECTA, 0, r); Estratega.ordena(b, 1, Manera.DIRECTA, 0, r); b.pasa(r); } assertArrayEquals(b.escribe(), Batalla.lee(b.escribe()).escribe()); assertNull(Batalla.lee(new byte[] {99, 1, 2})); assertNull(Batalla.lee(new byte[0])); }
    @Test void rodeadosSeQuedanSinProvisiones() { Batalla b = new Batalla(); Random r = new Random(1); b.pon(0, List.of(Cual.PEON), r); b.pon(1, List.of(Cual.TORRE, Cual.TORRE, Cual.TORRE), r); b.empieza(); Pieza p = b.son.get(1); p.x = p.ax = 0; p.y = p.ay = 8; p.postura = Postura.SOSTIENE; int k = 0; int[][] en = {{1, 8}, {0, 7}, {1, 7}}; for (Pieza q : b.son) if (q.es == Cual.TORRE) { q.x = q.ax = en[k][0]; q.y = q.ay = en[k++][1]; } assertFalse(b.ruta(0)[8][0]); assertTrue(b.ruta(0)[0][0]); }
    @Test void losHeridosNoSalenYSiempreHayQuienDefienda() { assertEquals(4, Estratega.leva(0, 0, 0, List.of()).size()); assertEquals(3, Estratega.leva(0, 0, 0, List.of(Cual.PEON)).size()); assertTrue(Estratega.leva(0, 0, 0, List.of(Cual.PEON, Cual.PEON, Cual.TORRE, Cual.ALFIL)).size() >= 3); assertEquals(9, Estratega.leva(4, 4, 3, List.of()).size()); }
}
