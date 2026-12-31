package com.codecinis.viva;

/** Cómo queda un enemigo, o un compañero, para que otro jugador lo aproveche. Uno solo a la vez. Ver {@link Estados}. */
public enum Estado {
    /** Perdió la guardia. */
    QUEBRADO,
    /** Tiene una marca. */
    SENALADO,
    /** Lo cubre agua, humo o polvo. */
    IMPREGNADO,
    /** No puede moverse bien. */
    SUJETO,
    /** Atiende a otra cosa. */
    DISTRAIDO,
    /** Es el compañero, y queda protegido. */
    RESPALDADO
}
