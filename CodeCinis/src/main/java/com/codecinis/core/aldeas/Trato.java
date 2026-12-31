package com.codecinis.core.aldeas;

/**
 * Lo que alguien siente por un jugador. El agravio va aparte del afecto: uno se suelta con dias y gestos, el otro se gana de a poco.
 * No es una moneda: el segundo gesto del dia vale la mitad y el tercero no vale.
 */
public final class Trato {
    /** De -100 a 100. */ public int afecto; /** De 0 a 1000. */ public int agravio; /** 0 nada, 1 de oidas, 2 en persona. */ public int conoce;
    /** Por que: golpe, familia, amigo, rechazo, muerte, ayuda, regalo, palabra. */ public String porque = "";
    /** Paso hoy y los suyos todavia no lo saben. */ boolean fresco; int diaGesto = -1, gestos, resto; public int diaRegalo = -99;

    /** @return cuanto sumo de agravio, para lo que se cuenta */
    int duele(Alguien a, int cuanto, String por) { int n = cuanto * (a.uno.duele + a.otro.duele) / 200; agravio = Math.min(1000, agravio + n); afecto = Math.max(-100, afecto - n / 30); if (n >= 40 || porque.isEmpty()) porque = por; return n; }
    /** Un gesto: conversar vale 1, un regalo 2, ayudar de verdad 3. @return si hizo alguna diferencia */
    boolean gesto(Alguien a, int cuanto, int dia, String por) {
        if (diaGesto != dia) { diaGesto = dia; gestos = 0; } if (gestos >= 2) return false; int k = gestos++ == 0 ? 2 : 1, suelta = (a.uno.perdona + a.otro.perdona) / 2; if (agravio > 0) agravio = Math.max(0, agravio - cuanto * k * (12 + suelta) / (porque.equals("muerte") ? 2 : 1)); if (agravio < 400) { afecto = Math.min(100, afecto + Math.max(1, cuanto * k / 2)); if (agravio == 0) porque = por; } return true;
    }
    /** Pasa un dia. @return si acaba de perdonar */
    boolean dia(Alguien a) {
        if (agravio > 0) { agravio = Math.max(0, agravio - (a.uno.perdona + a.otro.perdona) / 2 - 2); if (agravio == 0) { porque = "perdono"; return true; } } else if (++resto >= 3) { resto = 0; if (afecto > 40) afecto--; else if (afecto < 0) afecto++; } return false;
    }
    /** De -100 a 100. */ public int siente() { return Math.max(-100, Math.min(100, afecto - agravio / 7)); }
    boolean vacio() { return afecto == 0 && agravio == 0 && conoce < 2; }
}
