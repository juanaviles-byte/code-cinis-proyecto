package com.codecinis.core.aldeas;

import java.util.Locale;

/** Lo que cada quien hace por los demas. Se guarda por su orden: lo nuevo va al final. */
public enum Rol {
    ALCALDE, AGUADOR, COCINA, SIEMBRA, CRIA, PESCA, TALLER, CONSTRUYE, GUARDIA, CURA, ESCRIBE, TABERNA, VIAJA, MUSICA, ABUELO, NINO;
    public final String clave = name().toLowerCase(Locale.ROOT);
    /** Que cuenta de la aldea sostiene: agua, comida, abrigo, seguridad, animo, o -1. */
    public int sostiene() { return switch (this) { case AGUADOR -> 0; case COCINA, SIEMBRA, CRIA, PESCA -> 1; case CONSTRUYE, TALLER -> 2; case GUARDIA -> 3; case MUSICA, TABERNA -> 4; default -> -1; }; }
    /** Cuanto calza con el oficio que ya tiene en el juego. El oficio no se le cambia: solo inclina la balanza. */
    public int calza(String oficio) {
        return switch (oficio) {
            case "farmer" -> this == SIEMBRA ? 9 : this == AGUADOR || this == COCINA ? 3 : 0; case "fisherman" -> this == PESCA ? 9 : this == AGUADOR ? 4 : 0; case "shepherd" -> this == CRIA ? 9 : this == MUSICA ? 3 : 0; case "butcher" -> this == COCINA ? 9 : this == CRIA ? 4 : 0;
            case "leatherworker" -> this == TALLER ? 6 : this == CRIA ? 5 : 0; case "fletcher" -> this == GUARDIA ? 8 : this == TALLER ? 4 : 0; case "mason" -> this == CONSTRUYE ? 9 : this == TALLER ? 4 : 0; case "toolsmith" -> this == TALLER ? 8 : this == CONSTRUYE ? 5 : 0; case "weaponsmith" -> this == TALLER ? 7 : this == GUARDIA ? 6 : 0; case "armorer" -> this == GUARDIA ? 6 : this == TALLER ? 7 : 0;
            case "cleric" -> this == CURA ? 9 : 0; case "librarian" -> this == ESCRIBE ? 9 : this == ALCALDE ? 3 : 0; case "cartographer" -> this == VIAJA ? 9 : this == ESCRIBE ? 3 : 0; case "nitwit" -> this == MUSICA ? 7 : this == TABERNA ? 5 : -2; default -> this == TABERNA || this == VIAJA || this == MUSICA ? 2 : 1;
        };
    }
}
