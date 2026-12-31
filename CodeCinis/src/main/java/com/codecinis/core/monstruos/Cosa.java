package com.codecinis.core.monstruos;

import static com.codecinis.core.monstruos.Verbo.*;

/** Lo que un monstruo puede tener alrededor, y con qué gestos le sale contestar. El orden viaja por la red. */
public enum Cosa {
    SOLO("nada cerca", RASCA, BALANCEA, INCLINA, ACOMODA, ESCUCHA, EMPINA),
    PUERTA("una puerta", GOLPETEA, HUELE, ESCUCHA, TOCA, EMPINA),
    FUEGO("una fogata", CALIENTA, TAPA, MIRA, ENCOGE, TOCA),
    LUZ("una luz", TAPA, MIRA, EMPINA, TOCA, BALANCEA),
    LLUVIA("la lluvia", TAPA, SACUDE, EMPINA, ENCOGE, TIRITA),
    AGUA("el agua", INCLINA, TOCA, PISOTEA, HUELE, MIRA),
    IGUAL("uno de los suyos", IMITA, MUESTRA, MIRA, GOLPETEA, BALANCEA),
    OTRO("un monstruo distinto", MIRA, HUELE, ESCONDE, IMITA, CUENTA),
    ANIMAL("un animal", INCLINA, IMITA, HUELE, QUIETO, ESCONDE),
    COSA("algo botado en el suelo", INCLINA, TOCA, HUELE, CUENTA, MUESTRA),
    CAIDO("uno que cayó", INCLINA, MIRA, TOCA, ENCOGE, QUIETO),
    JUGADOR("alguien que lo mira", IMITA, ESCONDE, MIRA, MUESTRA, QUIETO),
    FLOR("una flor", HUELE, TOCA, INCLINA, MIRA),
    CULTIVO("un sembrado", PISOTEA, INCLINA, CUENTA, HUELE),
    RUIDO("un ruido", ESCUCHA, MIRA, ENCOGE, QUIETO),
    NIEVE("la nieve que cae", SACUDE, EMPINA, TIRITA, MIRA),
    TRUENO("un trueno", ENCOGE, TAPA, QUIETO, MIRA),
    GOLPE("un golpe recién", SACUDE, RASCA, ENCOGE, MIRA),
    TRONCO("un árbol", RASCA, GOLPETEA, QUIETO, HUELE, EMPINA),
    TELA("una telaraña", SACUDE, TOCA, RASCA, MIRA),
    PARED("una pared", TOCA, GOLPETEA, ESCUCHA, RASCA, HUELE),
    TECHO("un techo bajo", EMPINA, TOCA, ENCOGE, GOLPETEA),
    CAMPANA("una campana", GOLPETEA, ESCUCHA, MIRA, EMPINA),
    SOL("el amanecer", TAPA, MIRA, ENCOGE, EMPINA),
    ALTURA("un borde alto", INCLINA, TIRITA, BALANCEA, MIRA),
    COFRE("un cofre", GOLPETEA, HUELE, ESCUCHA, ESCONDE),
    CAMA("una cama", INCLINA, TOCA, IMITA, RASCA);

    public final String dice; private final Verbo[] salen;
    Cosa(String dice, Verbo... salen) { this.dice = dice; this.salen = salen; }
    public Verbo[] salen() { return salen; }
    private static final Cosa[] TODAS = values();
    public static final int CUANTAS = TODAS.length;
    public static Cosa de(int n) { return TODAS[n < 0 || n >= TODAS.length ? 0 : n]; }
}
