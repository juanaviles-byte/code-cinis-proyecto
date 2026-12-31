package com.codecinis.core.grimorios;

import java.util.*;

/**
 * Cómo piensa un portador en un duelo: qué lanza y cuándo descansa. No sabe del mundo; se le dice a qué distancia está el rival y
 * cuánto aguante le queda. La usan el juego y la prueba de equilibrio.
 */
public final class Cabeza {
    public final List<Golpe> tiene; public final int nivel; public final boolean dePareja; private final Map<Golpe, Integer> espera = new IdentityHashMap<>(); private Golpe antes; private int pausa, van;
    public Cabeza(int clase, int magias, int nivel, boolean dePareja) { tiene = Portadores.golpes(clase, magias); this.nivel = nivel; this.dePareja = dePareja; pausa = 30; }

    /** Un tick sin nada entre manos. */
    public void pasa() { if (pausa > 0) pausa--; espera.replaceAll((g, n) -> n - 1); }
    public boolean lista() { return pausa <= 0; }
    /** Quedó aturdido, o le cortaron lo que preparaba. */
    public void espera(int ticks) { pausa = Math.max(pausa, ticks); }

    /** El que mejor calza ahora, o nulo si conviene acercarse. {@code azar}: de 0 a 1, uno por llamada. */
    public Golpe elige(double lejos, float leQueda, boolean amigoMal, Random azar) {
        Golpe mejor = null; float cuanto = 0;
        for (Golpe g : tiene) {
            if (espera.getOrDefault(g, 0) > 0) continue; float p = 1;
            switch (g.forma()) {
                case SI -> { if (g.tiene("cura") && leQueda > .72F && !amigoMal) continue; p = g.tiene("cura") ? 1.3F : .55F; if (van < 1) continue; }
                case ABANICO, PISADA -> { if (lejos > g.alcance() * .85) continue; p = 1.4F; }
                case CORONA -> { if (lejos < g.ancho() + .5 || lejos > g.alcance()) continue; p = 1.2F; }
                case PASO -> { if (lejos > g.alcance() || lejos < 2.5) continue; }
                default -> { if (lejos > g.alcance() * .95) continue; }
            }
            // El gesto de su clase es lo que se vino a ver: sale seguido, pero nunca de entrada.
            if (g.clave().startsWith("clase.")) { if (van < 2) continue; p *= 1.5F; } if (g == antes) p *= .35F; p *= .4F + azar.nextFloat(); if (p > cuanto) { cuanto = p; mejor = g; }
        }
        if (mejor != null) { antes = mejor; van++; espera.put(mejor, mejor.descansa()); pausa = aviso(mejor) + Fuerza.pausa(nivel, dePareja); } return mejor;
    }
    public int aviso(Golpe g) { return Fuerza.aviso(nivel, g.aviso()); }
}
