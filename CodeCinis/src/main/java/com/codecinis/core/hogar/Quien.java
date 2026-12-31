package com.codecinis.core.hogar;

import java.util.List;

/**
 * De quien es una casa, contado en pocas palabras: que hace, como es, con quien vive, que le paso y como esta. Lo llena el juego con la
 * persona de verdad, o una prueba con una inventada. {@code tambien}: lo que hacen los otros adultos de la casa.
 */
public record Quien(String oficio, List<String> rasgos, int adultos, int ninos, int abuelos, List<String> pasado, int animo, long semilla, List<String> tambien) {
    /** Cuantos duermen aqui. */ public int duermen() { return Math.max(1, adultos + ninos + abuelos); }
    public boolean es(String rasgo) { return rasgos.contains(rasgo); }
    /** «solo», «pareja», «ninos» o «abuelo»: con lo que se elige un mueble. */
    public boolean familia(String que) { return switch (que) { case "solo" -> duermen() == 1; case "pareja" -> adultos >= 2; case "ninos" -> ninos > 0; case "abuelo" -> abuelos > 0 || oficio.equals("abuelo"); default -> false; }; }
}
