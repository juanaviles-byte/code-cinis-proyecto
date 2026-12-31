package com.codecinis.core.data;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.PageMark;
import com.codecinis.core.Pillar;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Una página del libro: {@code data/codecinis/pages/*.json}. */
public record PageDef(ResourceLocation id, int index, Type type, Optional<Pillar> pillar, Optional<Margin> margin,
        int cost, Optional<ResourceLocation> effect, Map<Pillar, Reading> readings, List<Source> sources,
        int fragments) {

    public static final Codec<PageDef> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(PageDef::id),
            Codec.intRange(0, CodeCinisColecciones.PAGES - 1).fieldOf("index").forGetter(PageDef::index),
            Type.CODEC.fieldOf("type").forGetter(PageDef::type),
            Codecs.optional(Pillar.CODEC, "pillar")
                    .forGetter(PageDef::pillar),
            Codecs.optional(Margin.CODEC, "margin")
                    .forGetter(PageDef::margin),
            Codecs.optional(Codec.intRange(0, 100), "cost", 0).forGetter(PageDef::cost),
            Codecs.optional(ResourceLocation.CODEC, "effect")
                    .forGetter(PageDef::effect),
            Codecs.optional(Codec.unboundedMap(Pillar.CODEC, Reading.CODEC), "readings", Map.<Pillar, Reading>of())
                    .forGetter(PageDef::readings),
            Codecs.list(Source.CODEC, 1, 8).fieldOf("sources").forGetter(PageDef::sources),
            Codecs.optional(Codec.intRange(1, 3), "fragments", 1).forGetter(PageDef::fragments)
    ).apply(i, PageDef::new)),
            page -> page.type != Type.CONJURO || page.margin.isPresent() && page.effect.isPresent(),
            "Un conjuro necesita margin y effect");

    public enum Type implements StringRepresentable {
        CONJURO, RITUAL, CRIATURA, LUGAR, JURAMENTO, CLASE, FRAGMENTO;

        public static final Codec<Type> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Lo que una página de conjuro presta a la que tiene enfrente. */
    public enum Margin implements StringRepresentable {
        LEJOS, CERCA, ANCHO, DOBLE, LENTO, PARA_OTRO, HUELLA, ECO;

        public static final Codec<Margin> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Cómo lee este conjuro quien practica un pilar: cambia el color y un efecto. */
    public record Reading(int color, String effect) {
        public static final Codec<Reading> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.RGB.fieldOf("color").forGetter(Reading::color),
                Codecs.text(32).fieldOf("effect").forGetter(Reading::effect)
        ).apply(i, Reading::new));
    }

    /** De dónde sale la página y qué marca le queda. */
    public record Source(String from, PageMark mark) {
        public static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(64).fieldOf("from").forGetter(Source::from),
                PageMark.CODEC.fieldOf("mark").forGetter(Source::mark)
        ).apply(i, Source::new));
    }
}
