package com.codecinis.core.data;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** La lista cerrada de hechos, números y marcas, ya sumada de todos los archivos de {@code vocabulary/}. */
public final class Vocabulary {
    private final Set<String> facts = new HashSet<>();
    private final Set<String> numbers = new HashSet<>();
    private final Set<String> marks = new HashSet<>();
    private final Set<String> families = new HashSet<>();
    private final Set<String> moments = new HashSet<>();

    Vocabulary(Collection<VocabularyDef> files) {
        files.forEach(file -> {
            facts.addAll(file.facts().keySet());
            numbers.addAll(file.numbers().keySet());
            marks.addAll(file.marks().keySet());
            families.addAll(file.families().keySet());
            moments.addAll(file.moments().keySet());
        });
    }

    public boolean knowsFact(String fact) {
        return facts.contains(fact);
    }

    public boolean knowsMoment(String moment) {
        return moments.contains(moment);
    }

    public Set<String> moments() {
        return java.util.Collections.unmodifiableSet(moments);
    }

    public boolean knowsNumber(String number) {
        return numbers.contains(number);
    }

    /** Una marca vale si está en la lista o si pertenece a una familia abierta, como {@code animal.lobo}. */
    public boolean knowsMark(String mark) {
        int dot = mark.indexOf('.');
        return marks.contains(mark) || dot > 0 && families.contains(mark.substring(0, dot));
    }
}
