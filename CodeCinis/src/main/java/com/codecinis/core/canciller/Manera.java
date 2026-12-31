package com.codecinis.core.canciller;

import java.io.*;

/**
 * De que manera lleva cada uno esta clase. Sin Minecraft. No se elige en un menu: cuenta en cuantos dias distintos hizo lo propio de
 * cada una, los dias viejos pesan menos, y al amanecer toma la que mas se hizo. Cambia jugando de otra manera, y no de un dia para otro.
 */
public final class Manera {
    /** El orden se guarda y viaja en el modo de la clase: lo nuevo va al final. */
    public enum Cual { NINGUNA, LEY, ACUERDO, SENUELO }
    /** Desde que rango se toma una. */
    public static final int DESDE = 2;
    /** Lo que hay que juntar en un dia para que cuente: pelear adentro del edicto, un trato bien llevado, salir sin que nadie caiga. */
    private static final int[] BASTA = {0, 6, 1, 3};
    /** Un trato toma mas de un dia: su dia pesa mas, o quien vive de acuerdos nunca lo alcanzaria. */
    private static final double[] PESA = {0, 1, 1.5, 1};
    private static final double QUEDA = .8, TOMA = 1.7, GANA = 1.0;

    private final double[] junta = new double[4]; private final int[] hoy = new int[4], veces = new int[4];
    public Cual es = Cual.NINGUNA; private int dia = -1;

    /** Hizo algo propio de esa manera. Verdadero si con eso el dia ya cuenta. */
    public boolean hace(Cual c, int cuanto) { int i = c.ordinal(), antes = hoy[i]; if (i == 0) return false; hoy[i] = Math.min(100, antes + cuanto); return antes < BASTA[i] && hoy[i] >= BASTA[i]; }
    /** Empieza otro dia. Un dia en que no hizo nada de esto no borra nada. Verdadero si su manera cambio. */
    public boolean amanece(int d, int rango) {
        if (d == dia) return false; boolean primero = dia < 0, algo = false; dia = d; for (int i = 1; i < 4; i++) algo |= hoy[i] >= BASTA[i]; if (primero && !algo) return false;
        if (algo) for (int i = 1; i < 4; i++) { boolean si = hoy[i] >= BASTA[i]; junta[i] = junta[i] * QUEDA + (si ? PESA[i] : 0); if (si) veces[i]++; } java.util.Arrays.fill(hoy, 0);
        if (rango < DESDE) { if (es == Cual.NINGUNA) return false; es = Cual.NINGUNA; return true; }
        int m = es.ordinal(); for (int i = 1; i < 4; i++) if (i != es.ordinal() && junta[i] >= TOMA && (es == Cual.NINGUNA ? m == 0 || junta[i] > junta[m] || junta[i] == junta[m] && veces[i] > veces[m] : junta[i] > junta[es.ordinal()] + GANA && (m == es.ordinal() || junta[i] > junta[m]))) m = i;
        if (m == es.ordinal()) return false; es = Cual.values()[m]; return true;
    }
    /** La que asoma, si no es la que lleva: a esa se va acercando. */
    public Cual asoma() { int m = 0; for (int i = 1; i < 4; i++) if (i != es.ordinal() && junta[i] + (hoy[i] >= BASTA[i] ? PESA[i] : 0) > .7 && (m == 0 || junta[i] > junta[m])) m = i; return m == 0 || es != Cual.NINGUNA && junta[m] < junta[es.ordinal()] * .5 ? Cual.NINGUNA : Cual.values()[m]; }
    /** Si hoy ya conto para esa. */ public boolean conto(Cual c) { return c != Cual.NINGUNA && hoy[c.ordinal()] >= BASTA[c.ordinal()]; }
    public double junta(Cual c) { return junta[c.ordinal()]; }

    void escribe(DataOutputStream o) throws IOException { o.writeByte(es.ordinal()); o.writeInt(dia); for (int i = 1; i < 4; i++) { o.writeFloat((float) junta[i]); o.writeByte(hoy[i]); o.writeInt(veces[i]); } }
    static Manera lee(DataInputStream i) throws IOException { Manera m = new Manera(); m.es = Cual.values()[i.readByte()]; m.dia = i.readInt(); for (int k = 1; k < 4; k++) { m.junta[k] = i.readFloat(); m.hoy[k] = i.readByte(); m.veces[k] = i.readInt(); } return m; }
}
