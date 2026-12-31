package com.codecinis.mind;

import java.util.Map;
import java.util.Set;

/**
 * La situación en que ocurrió algo. Las claves permitidas están en docs/CORE_API.md.
 *
 * @param numbers por ejemplo hambre, vida, deuda o bestias_cerca
 * @param marks por ejemplo de_noche, voto_activo o despues.recoge_carne
 */
public record Context(Map<String, Integer> numbers, Set<String> marks) {
    public Context {
        numbers = Map.copyOf(numbers);
        marks = Set.copyOf(marks);
    }
}
