package com.codecinis.core.vacio;

/** La Quietud: sube quieto, a oscuras y en silencio; el ruido y la pelea la bajan. Tope de 30, el mismo de lo que se guarda en objetos. */
public final class Calma {
    public static final int TOPE = 30;
    private Calma() { }
    /** Una vez por segundo. @param quieto segundos sin moverse */
    public static int pasa(int hay, int quieto, int luz, boolean ruido, boolean pelea) {
        int n = pelea ? -3 : ruido ? -1 : quieto >= 2 && luz <= 4 ? 2 : quieto >= 2 && luz <= 7 ? 1 : 0;
        return Math.max(0, Math.min(TOPE, hay + n));
    }
}
