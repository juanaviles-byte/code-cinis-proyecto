package com.codecinis.core.data;

import com.codecinis.mind.Context;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;

/**
 * Condiciones comunes a la mente, las frases, las misiones y los diálogos. Deben cumplirse todas.
 *
 * @param range números entre dos límites, por ejemplo {@code "hambre": {"max": 12}}
 * @param has marcas que deben estar, por ejemplo {@code despues.recoge_carne}
 * @param lacks marcas que no deben estar
 */
public record When(Map<String, Range> range, List<String> has, List<String> lacks) {
    public static final When ALWAYS = new When(Map.of(), List.of(), List.of());

    public static final Codec<When> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codecs.optional(Codec.unboundedMap(Codec.STRING, Range.CODEC), "range", Map.<String, Range>of())
                    .forGetter(When::range),
            Codecs.optional(Codec.STRING.listOf(), "has", List.<String>of()).forGetter(When::has),
            Codecs.optional(Codec.STRING.listOf(), "lacks", List.<String>of()).forGetter(When::lacks)
    ).apply(i, When::new));

    /** Un número que el contexto no trae no cumple ningún límite: ante la duda, la regla no se aplica. */
    public boolean matches(Context context) {
        for (Map.Entry<String, Range> entry : range.entrySet()) {
            Integer value = context.numbers().get(entry.getKey());
            if (value == null || !entry.getValue().contains(value)) {
                return false;
            }
        }
        return context.marks().containsAll(has) && lacks.stream().noneMatch(context.marks()::contains);
    }

    /** Cierto si es imposible que esta condición y la otra se cumplan a la vez. Falso no garantiza lo contrario. */
    public boolean excludes(When other) {
        return has.stream().anyMatch(other.lacks::contains) || lacks.stream().anyMatch(other.has::contains)
                || range.entrySet().stream().anyMatch(entry -> {
                    Range theirs = other.range.get(entry.getKey());
                    return theirs != null && (entry.getValue().max() < theirs.min() || theirs.max() < entry.getValue().min());
                });
    }

    /** Cuántas cosas exige. La regla que exige más es la más específica. */
    public int specificity() {
        return range.size() + has.size() + lacks.size();
    }

    public record Range(int min, int max) {
        public static final Codec<Range> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
                Codecs.optional(Codec.INT, "min", Integer.MIN_VALUE).forGetter(Range::min),
                Codecs.optional(Codec.INT, "max", Integer.MAX_VALUE).forGetter(Range::max)
        ).apply(i, Range::new)), r -> r.min <= r.max, "min es mayor que max");

        public boolean contains(int value) {
            return value >= min && value <= max;
        }
    }
}
