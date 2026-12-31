package com.codecinis.core.data;

import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.Pillar;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Una clase: {@code data/codecinis/archetypes/*.json}. */
public record ArchetypeDef(ResourceLocation id, int number, Kind kind, List<Pillar> pillars, float mastery,
        EchoSet originEcho, Essence essence) {

    public static final Codec<ArchetypeDef> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(ArchetypeDef::id),
            Codec.intRange(0, CodeCinisColecciones.ARCHETYPES - 1).fieldOf("number").forGetter(ArchetypeDef::number),
            Kind.CODEC.fieldOf("kind").forGetter(ArchetypeDef::kind),
            Codecs.list(Pillar.CODEC, 1, 3).fieldOf("pillars").forGetter(ArchetypeDef::pillars),
            Codec.floatRange(0.5F, 1.0F).fieldOf("mastery").forGetter(ArchetypeDef::mastery),
            EchoSet.CODEC.fieldOf("originEcho").forGetter(ArchetypeDef::originEcho),
            Essence.CODEC.fieldOf("essence").forGetter(ArchetypeDef::essence)
    ).apply(i, ArchetypeDef::new)),
            def -> (def.kind != Kind.PURA || def.pillars.size() == 1)
                    && (def.kind != Kind.HIBRIDA || def.pillars.size() == 2),
            "Una clase pura tiene un pilar y una hibrida, dos");

    /** Oculta: nunca se muestra en JEI, logros, pestaña creativa ni en el árbol. */
    public enum Kind implements StringRepresentable {
        PURA, HIBRIDA, OCULTA;

        public static final Codec<Kind> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Qué queda del pasado al llegar desde otra clase. {@code from} se busca primero; si no está, {@code any}. */
    public record EchoSet(Echo any, Map<ResourceLocation, Echo> from) {
        public static final Codec<EchoSet> CODEC = RecordCodecBuilder.create(i -> i.group(
                Echo.CODEC.fieldOf("any").forGetter(EchoSet::any),
                Codecs.optional(Codec.unboundedMap(ResourceLocation.CODEC, Echo.CODEC), "from",
                        Map.<ResourceLocation, Echo>of()).forGetter(EchoSet::from)
        ).apply(i, EchoSet::new));
    }

    /**
     * @param synergy nombre de la pequeña ventaja heredada
     * @param strength su tamaño, como máximo 0,05
     */
    public record Echo(String synergy, float strength, String bookText, String beastReaction) {
        public static final Codec<Echo> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(32).fieldOf("synergy").forGetter(Echo::synergy),
                Codec.floatRange(0.0F, 0.05F).fieldOf("strength").forGetter(Echo::strength),
                Codecs.text(140).fieldOf("book_text").forGetter(Echo::bookText),
                Codecs.text(140).fieldOf("beast_reaction").forGetter(Echo::beastReaction)
        ).apply(i, Echo::new));
    }

    /**
     * @param verb la capacidad que ninguna otra clase tiene; no puede repetirse
     * @param rankDeeds qué hay que hacer para llegar a Llama, Fragua, Corona y Ceniza Eterna
     * @param visual cómo se nota cada uno de los cinco rangos
     */
    public record Essence(String idea, String verb, List<Deed> rankDeeds, List<Look> visual) {
        public static final Codec<Essence> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(48).fieldOf("idea").forGetter(Essence::idea),
                Codecs.text(48).fieldOf("verb").forGetter(Essence::verb),
                Codecs.list(Deed.CODEC, 4, 4).fieldOf("rank_deeds").forGetter(Essence::rankDeeds),
                Codecs.list(Look.CODEC, 5, 5).fieldOf("visual").forGetter(Essence::visual)
        ).apply(i, Essence::new));
    }

    public record Deed(String fact, int count) {
        public static final Codec<Deed> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(48).fieldOf("fact").forGetter(Deed::fact),
                Codec.intRange(1, 1000).fieldOf("count").forGetter(Deed::count)
        ).apply(i, Deed::new));
    }

    public record Look(int color, String detail) {
        public static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.RGB.fieldOf("color").forGetter(Look::color),
                Codecs.text(48).fieldOf("detail").forGetter(Look::detail)
        ).apply(i, Look::new));
    }
}
