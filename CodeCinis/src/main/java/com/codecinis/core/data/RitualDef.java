package com.codecinis.core.data;

import com.codecinis.core.Pillar;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * Un ritual alrededor del Pedestal: {@code data/codecinis/rituals/*.json}. Se comprueba al usar, nunca por tick.
 *
 * @param pattern bloques que deben rodear al Pedestal, que está en 0,0,0
 * @param reactants pilares de los reactivos ofrecidos
 * @param offering ofrenda que decide cuando dos rituales comparten reactivos
 */
public record RitualDef(ResourceLocation id, ResourceLocation archetype, List<Part> pattern, List<Pillar> reactants,
        Optional<ExtraCodecs.TagOrElementLocation> offering) {
    public static final int MAX_BLOCKS = 125;
    public static final int MAX_RADIUS = 8;

    public static final Codec<RitualDef> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(RitualDef::id),
            ResourceLocation.CODEC.fieldOf("archetype").forGetter(RitualDef::archetype),
            Codecs.optional(Codecs.list(Part.CODEC, 0, MAX_BLOCKS), "pattern", List.<Part>of())
                    .forGetter(RitualDef::pattern),
            Codecs.optional(Codecs.list(Pillar.CODEC, 0, 2), "reactants", List.<Pillar>of())
                    .forGetter(RitualDef::reactants),
            Codecs.optional(ExtraCodecs.TAG_OR_ELEMENT_ID, "offering").forGetter(RitualDef::offering)
    ).apply(i, RitualDef::new)),
            def -> !def.pattern.isEmpty() || !def.reactants.isEmpty(),
            "Un ritual necesita pattern o reactants");

    /** Dos rituales con la misma combinación serían imposibles de distinguir. El orden no importa. */
    public String combination() {
        return Stream.concat(
                Stream.concat(
                        pattern.stream().map(part -> part.at.toShortString() + "="
                                + part.block.stream().map(Object::toString).sorted().collect(Collectors.joining("|"))),
                        reactants.stream().map(Pillar::getSerializedName)),
                offering.stream().map(o -> "ofrenda " + o)
        ).sorted().collect(Collectors.joining("; "));
    }

    /** Una posición y los bloques que valen ahí; un tag se escribe con almohadilla. */
    public record Part(Vec3i at, List<ExtraCodecs.TagOrElementLocation> block) {
        public static final Codec<Part> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
                Vec3i.CODEC.fieldOf("at").forGetter(Part::at),
                Codecs.list(ExtraCodecs.TAG_OR_ELEMENT_ID, 1, 8).fieldOf("block").forGetter(Part::block)
        ).apply(i, Part::new)),
                part -> !part.at.equals(Vec3i.ZERO) && Math.abs(part.at.getX()) <= MAX_RADIUS
                        && Math.abs(part.at.getY()) <= MAX_RADIUS && Math.abs(part.at.getZ()) <= MAX_RADIUS,
                "Posición fuera del radio " + MAX_RADIUS + " o encima del Pedestal");
    }
}
