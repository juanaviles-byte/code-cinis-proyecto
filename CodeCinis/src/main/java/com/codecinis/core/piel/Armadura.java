package com.codecinis.core.piel;

/** Cuánta piel usa cada familia y cómo cede. Solo las dos primeras tienen números probados en simulación. */
public enum Armadura {
    CENIDA(60, 4f, 60, 9f),
    CAPARAZON(100, 2.4f, 44, 14f);

    /** Partes puestas cuando está completa. Lo que falta para 100 es la reserva del arma. */
    public final int completa;
    /** Partes que se abren por cada punto de daño que llega. */
    public final float cede;
    /** Ticks sin recibir golpes antes de que la piel vuelva. */
    public final int espera;
    /** Partes que vuelven por segundo. */
    public final float vuelve;

    Armadura(int completa, float cede, int espera, float vuelve) {
        this.completa = completa;
        this.cede = cede;
        this.espera = espera;
        this.vuelve = vuelve;
    }

    public int reserva() {
        return Piel.TOTAL - completa;
    }
}
