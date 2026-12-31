package com.codecinis.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Una misión: {@code data/codecinis/missions/*.json}. Avanza por hechos, nunca revisando el mundo. */
public record MissionDef(ResourceLocation id, Type type, Step start, List<Step> trail, List<Outcome> outcomes) {

    public static final Codec<MissionDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(MissionDef::id),
            Type.CODEC.fieldOf("type").forGetter(MissionDef::type),
            Step.CODEC.fieldOf("start").forGetter(MissionDef::start),
            Codecs.list(Step.CODEC, 1, 6).fieldOf("trail").forGetter(MissionDef::trail),
            Codecs.list(Outcome.CODEC, 2, 4).fieldOf("outcomes").forGetter(MissionDef::outcomes)
    ).apply(i, MissionDef::new));

    public enum Type implements StringRepresentable {
        RUMOR, JURAMENTO, HUELLA;

        public static final Codec<Type> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * Un paso se cumple cuando ocurre {@code fact} las veces indicadas y se cumplen sus condiciones.
     *
     * @param silent el paso cuenta, pero el libro no anota nada: su {@code text} es solo la descripción aprobada
     */
    public record Step(String fact, int count, When when, String text, boolean silent) {
        public static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(48).fieldOf("fact").forGetter(Step::fact),
                Codecs.optional(Codec.intRange(1, 255), "count", 1).forGetter(Step::count),
                Codecs.optional(When.CODEC, "when", When.ALWAYS).forGetter(Step::when),
                Codecs.text(140).fieldOf("text").forGetter(Step::text),
                Codecs.optional(Codec.BOOL, "silent", false).forGetter(Step::silent)
        ).apply(i, Step::new));
    }

    /** Una salida posible. {@code meaning} es lo que la mente del libro entiende de esa decisión. */
    public record Outcome(String key, String fact, String text, Optional<ResourceLocation> meaning,
            Optional<ResourceLocation> rewardPage) {
        public static final Codec<Outcome> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(32).fieldOf("key").forGetter(Outcome::key),
                Codecs.text(48).fieldOf("fact").forGetter(Outcome::fact),
                Codecs.text(140).fieldOf("text").forGetter(Outcome::text),
                Codecs.optional(ResourceLocation.CODEC, "meaning")
                        .forGetter(Outcome::meaning),
                Codecs.optional(ResourceLocation.CODEC, "reward_page").forGetter(Outcome::rewardPage)
        ).apply(i, Outcome::new));
    }
}
