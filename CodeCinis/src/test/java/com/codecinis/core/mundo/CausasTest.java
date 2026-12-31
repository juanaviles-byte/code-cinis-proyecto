package com.codecinis.core.mundo;

import static com.codecinis.core.mundo.Causas.*;
import static org.junit.jupiter.api.Assertions.*;

import com.codecinis.viva.Lista;
import java.util.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class CausasTest {
    private static Causas nuevo() { return new Causas(c -> { Lista l = Lista.de(c); return l == null ? 0 : l.pilares; }); }
    private static final class Cuenta { int sucesos; int[] grado = new int[3]; Set<Long> parejas = new HashSet<>(); String empieza = ""; }
    /** Un mundo de noventa dias en que nadie decide nada: solo se vive de una manera. */
    private static Cuenta vive(long sem, Consumer<Causas> dia) {
        Causas c = nuevo(); Random r = new Random(sem); Cuenta q = new Cuenta(); Map<Long, Integer> llego = new HashMap<>(); Asunto antes = null;
        for (int d = 0; d <= 90; d++) { dia.accept(c); c.pasa(d, r); if (c.abierto != null && c.abierto != antes) { long k = Math.min(c.abierto.a, c.abierto.b) * 1000L + Math.max(c.abierto.a, c.abierto.b); assertTrue(c.abierto.grado <= llego.getOrDefault(k, 0), "algo escalo sin pasar por lo menor"); llego.put(k, c.abierto.grado + 1); q.sucesos++; q.grado[c.abierto.grado]++; q.parejas.add(k); if (q.sucesos < 5) q.empieza += k + " "; } antes = c.abierto; }
        return q;
    }
    private static double[] mide(Consumer<Causas> dia) { double n = 0, p = 0; int[] g = new int[3]; Set<String> e = new HashSet<>(); for (int s = 0; s < 150; s++) { Cuenta q = vive(s, dia); n += q.sucesos; p += q.parejas.size(); e.add(q.empieza); for (int i = 0; i < 3; i++) g[i] += q.grado[i]; } double t = g[0] + g[1] + g[2]; return new double[] {n / 150, 100 * g[0] / t, 100 * g[1] / t, 100 * g[2] / t, p / 150, e.size()}; }

    @Test void lasCrisisSeGanan() {
        double[] nada = mide(c -> c.acto(Eje.GENTE, .5)), sombra = mide(c -> { c.acto(Eje.SECRETO, 5); c.acto(Eje.LEY, -4); }), mina = mide(c -> { c.acto(Eje.FRAGUA, 5); c.acto(Eje.TIERRA, -4); });
        System.out.println("sin meterse " + Arrays.toString(nada) + "\nsombra " + Arrays.toString(sombra) + "\nmina " + Arrays.toString(mina)); assertEquals(0, nada[3], .01, "quien no se mete no ve crisis"); assertTrue(sombra[3] > 5, "la sombra las trae");
        for (double[] x : List.of(nada, sombra, mina)) { assertTrue(x[0] > 7 && x[0] < 20, "ni vacio ni lleno: " + x[0]); assertTrue(x[4] >= 5, "siempre los mismos"); assertTrue(x[5] > 75, "todos los mundos empiezan igual"); }
    }
    @Test void elTratoEnfriaYDarLaRazonDejaEco() {
        Causas c = nuevo(); Random r = new Random(4); int d = 0; while (c.abierto == null && d < 400) { c.acto(Eje.SECRETO, 5); c.acto(Eje.LEY, -4); c.pasa(d++, r); } assertNotNull(c.abierto); Asunto x = c.abierto; double antes = c.afin(x.a); Fin f = c.cierra(x.a, false); assertEquals(x.a, f.gana()); assertTrue(c.afin(x.a) > antes || antes >= 50); assertNull(c.abierto);
        assertTrue(c.lee().stream().noneMatch(y -> y.a() == Math.min(x.a, x.b) && y.b() == Math.max(x.a, x.b)), "los mismos dos descansan");
    }
    @Test void seGuardaYVuelveIgual() {
        Causas c = nuevo(); Random r = new Random(9); for (int d = 0; d < 60; d++) { c.acto(Eje.LEY, 5); c.acto(Eje.SECRETO, -2); c.pasa(d, r); } String s = c.guarda(); Causas o = nuevo(); o.lee(s); assertEquals(s, o.guarda()); o.lee("basura\nx 99 98 0 0 0 nada\np"); assertEquals(s, o.guarda());
    }
    @Test void repetirNoMueveMasQueElTope() { Causas a = nuevo(), b = nuevo(); a.acto(Eje.FRAGUA, 6); for (int i = 0; i < 500; i++) b.acto(Eje.FRAGUA, 1); assertEquals(a.guarda(), b.guarda()); }
    @Test void cadaClaseEnJuegoTieneLoSuyo() { for (int n : com.codecinis.core.Activas.SON) if (Lista.de(n) != null && !Lista.cerrada(n)) { assertTrue(TODAS.containsKey(n), "falta " + n); assertTrue(TODAS.get(n).pide().size() >= 2, n + " deja a alguien sin salida"); } }
    /** Mientras nadie venga a contarlo, un pedido no se cierra a escondidas; pero tampoco espera para siempre. */
    @Test void unPedidoEsperaAQuienLoCuente() {
        Causas c = nuevo(); Random r = new Random(4); int d = 0; while (c.abierto == null && d < 400) { c.acto(Eje.SECRETO, 5); c.acto(Eje.LEY, -4); c.pasa(d++, r); } Asunto x = c.abierto; assertNotNull(x); int hasta = x.hasta, dias = 0; while (c.abierto == x && dias < 60) { c.espera(d); c.pasa(d++, r); dias++; }
        assertTrue(d - 1 >= hasta + 4, "se cerro antes de que alguien pudiera venir"); assertTrue(dias < 20, "espero para siempre");
    }
}
