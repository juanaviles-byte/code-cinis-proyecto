package com.codecinis.core.camino;

import java.util.List;
import java.util.Set;

/** Algo que hay que vivir. Se lee de {@code data/codecinis/caminos}: no lleva código por clase. */
public final class Condicion {
    /** El nombre de un {@code Hecho}. */
    public String hecho;
    public int veces = 1;
    /** En cuántos días distintos, como mínimo. */
    public int dias = 1;
    /** Todas estas marcas deben estar cuando pasa. */
    public List<String> cuando = List.of();
    /** Si no es nulo, cada vez tiene que ser con otro: especie, bioma, metal… Quien avisa manda cuál fue. */
    public String distinto;

    public boolean vale(String h, Set<String> marcas) { return hecho.equals(h) && marcas.containsAll(cuando); }
}
