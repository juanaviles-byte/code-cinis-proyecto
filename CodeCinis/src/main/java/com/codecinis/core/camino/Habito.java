package com.codecinis.core.camino;

/** Lo que el libro mira de cómo juegas. El orden se guarda en el mundo: lo nuevo va siempre al final. */
public enum Habito {
    FILO, DISTANCIA, ESCUDO, FIRME, SIGILO, NOCHE, OSCURIDAD, QUIETUD, CARRERA, RUMBO, ALTURA, CUIDADO, PROTEGE, BESTIA, MEZCLA, METAL, OBRA,
    SIEMBRA, FUEGO, BUSCA, USO, TRATO, CUMPLE, ESTUDIO, CONJURO, TORMENTA, AGUA, DEUDA, PIEDRA, PERDONA, ALDEA;

    static Habito de(String n) { return valueOf(n.toUpperCase(java.util.Locale.ROOT)); }
}
