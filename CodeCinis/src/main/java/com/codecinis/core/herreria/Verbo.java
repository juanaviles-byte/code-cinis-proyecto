package com.codecinis.core.herreria;

/** Lo que un mineral sabe hacer. Cada verbo se programa una sola vez, sin saber de minerales ni de tratos. El orden no se mueve. */
public enum Verbo {
    HIERE, FRENA, EMBARRA, EMPUJA, ATRAE, LEVANTA, CORRE, VUELTA, QUEMA, TIZNA, REVELA, SILENCIA, DEVUELVE, GUARDA, ABSORBE, AFIRMA, CURA, PROTEGE, REPARA, SALTA,
    COMPARTE, ALCANZA, PINCHA, PERFORA, INTERRUMPE, ASTILLA, TRASPASA, IMPULSA, SUELTA, FLOTA, ESQUIVA, AVISA, MUDA, BOTIN, SABIDURIA, ALARGA, REPITE, AFINA, VUELVE, ANIMA;

    static final Verbo[] TODOS = values();

    /** Su lado de atrás, para los tratos que lo dan vuelta: de noche, o con un encantamiento contrario. Nunca es él mismo. */
    public Verbo reves() {
        return switch (this) {
            case HIERE, ASTILLA, ANIMA -> CURA;
            case CURA -> HIERE;
            case FRENA, CORRE, INTERRUMPE -> IMPULSA;
            case IMPULSA, SUELTA -> FRENA;
            case EMBARRA, QUEMA, TRASPASA -> SUELTA;
            case EMPUJA, ALCANZA -> ATRAE;
            case ATRAE, AFIRMA -> EMPUJA;
            case LEVANTA, PERFORA -> AFIRMA;
            case FLOTA -> LEVANTA;
            case VUELTA -> INTERRUMPE;
            case TIZNA -> REVELA;
            case REVELA, AVISA -> SILENCIA;
            case SILENCIA -> AVISA;
            case DEVUELVE -> ESQUIVA;
            case ESQUIVA -> DEVUELVE;
            case GUARDA, VUELVE -> ABSORBE;
            case ABSORBE -> GUARDA;
            case PROTEGE -> PINCHA;
            case PINCHA -> EMBARRA;
            case REPARA, ALARGA -> AFINA;
            case AFINA, REPITE -> REPARA;
            case SALTA -> COMPARTE;
            case COMPARTE -> SALTA;
            case MUDA -> PERFORA;
            case BOTIN -> SABIDURIA;
            case SABIDURIA -> BOTIN;
        };
    }
}
