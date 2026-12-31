package com.codecinis.core.aldeas;

/** Algo que le paso a alguien o a la aldea. {@code dia} negativo: fue antes de conocerla. {@code peso}: de 1 a 10; lo mas pesado se recuerda primero. */
public record Suceso(String clave, String dato, int dia, int peso) {
    /** Como lo lee el resto del mod: «vino_de:taiga», «perdio_hijo». */ public String corto() { return dato.isEmpty() ? clave : clave + ":" + dato; }
}
