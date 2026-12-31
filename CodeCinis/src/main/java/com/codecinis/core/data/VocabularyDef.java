package com.codecinis.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;

/**
 * Palabras permitidas en los demás JSON: {@code data/codecinis/vocabulary/*.json}. Cada una lleva su explicación.
 * Para ampliar la lista basta añadir una línea o un archivo nuevo en esa carpeta; todos se suman.
 *
 * @param facts hechos que el mod percibe, como {@code mata_animal_manso}
 * @param numbers números del contexto, como {@code hambre}
 * @param marks marcas exactas, como {@code lleva_comida} o {@code despues.recoge_carne}
 * @param families familias abiertas: {@code animal} permite {@code animal.lobo}, {@code animal.gato}…
 * @param moments momentos en que el libro tiene algo que decir; su explicación es el texto aprobado del momento
 */
public record VocabularyDef(Map<String, String> facts, Map<String, String> numbers, Map<String, String> marks,
        Map<String, String> families, Map<String, String> moments) {
    private static final Codec<Map<String, String>> WORDS = Codec.unboundedMap(Codecs.text(48), Codecs.text(140));

    public static final Codec<VocabularyDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codecs.optional(WORDS, "facts", Map.<String, String>of()).forGetter(VocabularyDef::facts),
            Codecs.optional(WORDS, "numbers", Map.<String, String>of()).forGetter(VocabularyDef::numbers),
            Codecs.optional(WORDS, "marks", Map.<String, String>of()).forGetter(VocabularyDef::marks),
            Codecs.optional(WORDS, "families", Map.<String, String>of()).forGetter(VocabularyDef::families),
            Codecs.optional(WORDS, "moments", Map.<String, String>of()).forGetter(VocabularyDef::moments)
    ).apply(i, VocabularyDef::new));
}
