package com.codecinis.viva;

/**
 * Un conjuro propio. Su página va en {@code data/codecinis/pages/<nombre>.json}, con el número {@code 800 + 2 × clase} el primero
 * y uno más el segundo.
 *
 * @param nombre el de su página
 * @param descansa ticks antes de repetirlo
 * @param hace lo que hace; si devuelve falso no gasta
 * @param alcanza si ahora alcanzaría a un enemigo, o nulo si no es de pelear
 */
public record Conjuro(String nombre, int descansa, Hace hace, @org.jetbrains.annotations.Nullable Alcanza alcanza) {
    @FunctionalInterface
    public interface Hace {
        /** {@code fuerza}: 0 débil (sin Brasa), 1 normal, 2 entera (al arrancar la página). */
        boolean lanza(Portador j, int fuerza);
    }

    @FunctionalInterface
    public interface Alcanza {
        boolean alcanza(Portador j);
    }
}
