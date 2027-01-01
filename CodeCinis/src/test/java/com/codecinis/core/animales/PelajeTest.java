package com.codecinis.core.animales;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

/** Las pieles por tierra: siempre iguales para el mismo, distintas entre tierras, sin morado salvo en lo corrupto. */
class PelajeTest {
    private static final int W = 64, H = 32;
    /** Un cuerpo inventado: un lomo arriba, costados y patas. */
    private static Pelaje.Cuerpo cuerpo() { Pelaje.Cuerpo c = new Pelaje.Cuerpo(W, H); c.escala = 20; for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int i = y * W + x; c.hay[i] = true; c.x[i] = (x % 16 - 8) / 20F; c.y[i] = 1 - y / (float) H; c.z[i] = x / (float) W; c.ny[i] = y < 6 ? 1 : 0; c.nx[i] = y < 6 ? 0 : 1; } return c; }
    private static int[] piel() { int[] p = new int[W * H]; for (int i = 0; i < p.length; i++) p[i] = 0xFF000000 | (i / 7 % 3 == 0 ? 0x443626 : 0x4C3C2A); for (int i = 0; i < 6; i++) p[700 + i] = 0xFFFFFFFF; return p; }
    private static double lejos(int[] a, int[] b) { double d = 0; for (int i = 0; i < a.length; i++) d += Math.abs((a[i] >> 16 & 255) - (b[i] >> 16 & 255)) + Math.abs((a[i] >> 8 & 255) - (b[i] >> 8 & 255)) + Math.abs((a[i] & 255) - (b[i] & 255)); return d / a.length; }
    private static boolean morado(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return b > 110 && r > 70 && b - g > 70 && r - g > 30; }

    @Test void elMismoSeVeSiempreIgual() { for (Tierra t : Tierra.values()) assertArrayEquals(Pelaje.pinta(piel(), cuerpo(), t, 3, 1, 1).piel(), Pelaje.pinta(piel(), cuerpo(), t, 3, 1, 1).piel()); }
    @Test void cadaTierraEsDistinta() { List<int[]> l = new ArrayList<>(); for (Tierra t : Tierra.values()) l.add(Pelaje.pinta(piel(), cuerpo(), t, 2, 0, 1).piel()); for (int i = 0; i < l.size(); i++) { assertTrue(lejos(piel(), l.get(i)) > 18, Tierra.de(i) + " se parece al de siempre"); for (int j = 0; j < i; j++) assertTrue(lejos(l.get(i), l.get(j)) > 9, Tierra.de(i) + " se parece a " + Tierra.de(j)); } }
    @Test void losHermanosNoSonCopias() { for (Tierra t : Tierra.values()) assertTrue(lejos(Pelaje.pinta(piel(), cuerpo(), t, 0, 0, 1).piel(), Pelaje.pinta(piel(), cuerpo(), t, 1, 0, 1).piel()) > 2, t.name()); }
    @Test void losOjosQuedan() { for (Tierra t : Tierra.values()) { int[] p = Pelaje.pinta(piel(), cuerpo(), t, 1, 0, 1).piel(); for (int i = 0; i < 6; i++) assertTrue(Pelaje.lum(p[700 + i]) > .80, t.name()); } }
    @Test void elMoradoEsSoloDeLoCorrupto() { for (Tierra t : Tierra.values()) { for (int c : Pelaje.pinta(piel(), cuerpo(), t, 4, 0, 1).piel()) assertFalse(morado(c), t.name()); int n = 0; for (int c : Pelaje.pinta(piel(), cuerpo(), t, 4, 3, 1).piel()) if (morado(c)) n++; assertTrue(n > 4, t + " corrupto no se nota"); } }
    @Test void loCorruptoSubeDeLasPatas() { double antes = 0; for (int mal = 1; mal <= 3; mal++) { int[] a = Pelaje.pinta(piel(), cuerpo(), Tierra.PRADERA, 0, 0, 1).piel(), b = Pelaje.pinta(piel(), cuerpo(), Tierra.PRADERA, 0, mal, 1).piel(); double d = lejos(a, b); assertTrue(d > antes); antes = d; if (mal == 1) { double ar = 0, ab = 0; for (int i = 0; i < a.length; i++) { double q = Math.abs(Pelaje.lum(a[i]) - Pelaje.lum(b[i])); if (i < a.length / 2) ar += q; else ab += q; } assertTrue(ab > ar * 2); } } }
    @Test void alMonstruoElLugarLeMandaMenos() { for (Tierra t : Tierra.values()) assertTrue(lejos(piel(), Pelaje.pinta(piel(), cuerpo(), t, 2, 0, .74F).piel()) < lejos(piel(), Pelaje.pinta(piel(), cuerpo(), t, 2, 0, 1).piel()), t.name()); }
    @Test void losRarosSonPocos() { Random r = new Random(5); int n = 0; for (int i = 0; i < 20000; i++) if (Pelaje.manera(r.nextLong()) >= Pelaje.CLARO) n++; assertTrue(n > 200 && n < 430, "raros " + n); }
    @Test void loQueSePegaCrece() { for (boolean a : new boolean[] {true, false}) { int antes = 0; for (int k = 1; k <= 3; k++) { int n = 0; for (int c : Pelaje.mascara(cuerpo(), a, k)) if (c != 0) n++; assertTrue(n > antes, a + " " + k); antes = n; } } }
}
