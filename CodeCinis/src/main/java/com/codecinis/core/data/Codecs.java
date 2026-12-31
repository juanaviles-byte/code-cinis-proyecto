package com.codecinis.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/** Piezas comunes para leer los JSON de Code Cinis. */
final class Codecs {
    private static final Pattern COLOR = Pattern.compile("#[0-9A-Fa-f]{6}");

    /** Color escrito como {@code #RRGGBB}. */
    static final Codec<Integer> RGB = Codec.STRING.comapFlatMap(
            text -> COLOR.matcher(text).matches()
                    ? DataResult.success(Integer.parseInt(text.substring(1), 16))
                    : DataResult.error(() -> "Color no válido (se espera #RRGGBB): " + text),
            color -> String.format("#%06X", color));

    private Codecs() {
    }

    static <E extends Enum<E> & StringRepresentable> Codec<E> named(E[] values) {
        return StringRepresentable.fromEnum(() -> values);
    }

    static <T> Codec<T> check(Codec<T> codec, Predicate<T> valid, String message) {
        return ExtraCodecs.validate(codec,
                value -> valid.test(value) ? DataResult.success(value) : DataResult.error(() -> message));
    }

    static <T> Codec<List<T>> list(Codec<T> codec, int min, int max) {
        return check(codec.listOf(), list -> list.size() >= min && list.size() <= max,
                "La lista debe tener entre " + min + " y " + max + " elementos");
    }

    static Codec<String> text(int maxLength) {
        return check(ExtraCodecs.NON_EMPTY_STRING, text -> text.length() <= maxLength,
                "El texto pasa de " + maxLength + " caracteres");
    }

    /**
     * Campo opcional que avisa si está mal escrito. El {@code optionalFieldOf} de esta versión convierte en silencio
     * un valor erróneo en el valor por defecto, y así un error en un JSON pasaría inadvertido. Al volver a escribirlo
     * siempre incluye el campo: {@link DefinitionLoader} compara lo leído con lo escrito para hallar campos de más.
     */
    static <T> MapCodec<T> optional(Codec<T> codec, String name, T fallback) {
        return new MapCodec<>() {
            @Override
            public <O> DataResult<T> decode(DynamicOps<O> ops, MapLike<O> input) {
                O value = input.get(name);
                return value == null ? DataResult.success(fallback) : codec.parse(ops, value);
            }

            @Override
            public <O> RecordBuilder<O> encode(T value, DynamicOps<O> ops, RecordBuilder<O> prefix) {
                return prefix.add(name, codec.encodeStart(ops, value));
            }

            @Override
            public <O> Stream<O> keys(DynamicOps<O> ops) {
                return Stream.of(ops.createString(name));
            }
        };
    }

    /** Igual que el anterior, para campos que pueden faltar sin tener un valor por defecto. */
    static <T> MapCodec<Optional<T>> optional(Codec<T> codec, String name) {
        return new MapCodec<>() {
            @Override
            public <O> DataResult<Optional<T>> decode(DynamicOps<O> ops, MapLike<O> input) {
                O value = input.get(name);
                return value == null ? DataResult.success(Optional.empty()) : codec.parse(ops, value).map(Optional::of);
            }

            @Override
            public <O> RecordBuilder<O> encode(Optional<T> value, DynamicOps<O> ops, RecordBuilder<O> prefix) {
                return value.isPresent() ? prefix.add(name, codec.encodeStart(ops, value.get())) : prefix;
            }

            @Override
            public <O> Stream<O> keys(DynamicOps<O> ops) {
                return Stream.of(ops.createString(name));
            }
        };
    }
}
