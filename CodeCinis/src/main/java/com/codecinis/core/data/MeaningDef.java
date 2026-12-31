package com.codecinis.core.data;

import com.codecinis.core.Axis;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * Qué significa un hecho según su contexto: {@code data/codecinis/mind/meanings/*.json}.
 *
 * @param priority cuál manda si varias reglas encajan; la más alta gana. Sin indicar vale 0
 * @param waitSeconds segundos que hay que esperar antes de juzgar, porque depende de lo que se haga después
 * @param weight cuánto pesa el recuerdo; los de menos peso se olvidan primero
 * @param milestone un hito nunca se olvida
 */
public record MeaningDef(ResourceLocation id, String fact, When when, int priority, int waitSeconds, String meaning,
        Map<Axis, Integer> axes, int trust, int weight, boolean milestone) {

    public static final Codec<MeaningDef> CODEC = Codecs.check(RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(MeaningDef::id),
            Codecs.text(48).fieldOf("fact").forGetter(MeaningDef::fact),
            Codecs.optional(When.CODEC, "when", When.ALWAYS).forGetter(MeaningDef::when),
            Codecs.optional(Codec.intRange(-100, 100), "priority", 0).forGetter(MeaningDef::priority),
            Codecs.optional(Codec.intRange(0, 60), "wait", 0).forGetter(MeaningDef::waitSeconds),
            Codecs.text(32).fieldOf("meaning").forGetter(MeaningDef::meaning),
            Codec.unboundedMap(Axis.CODEC, Codec.intRange(-100, 100)).fieldOf("axes").forGetter(MeaningDef::axes),
            Codecs.optional(Codec.intRange(-20, 20), "trust", 0).forGetter(MeaningDef::trust),
            Codec.intRange(0, 100).fieldOf("weight").forGetter(MeaningDef::weight),
            Codecs.optional(Codec.BOOL, "milestone", false).forGetter(MeaningDef::milestone)
    ).apply(i, MeaningDef::new)),
            def -> def.waitSeconds > 0 || !def.dependsOnLater(),
            "Usa marcas «despues.*» y por eso necesita wait mayor que 0");

    /** Igual prioridad e igual número de condiciones: si las dos encajan, nada las separa salvo el nombre. */
    public boolean sameStrength(MeaningDef other) {
        return priority == other.priority && when.specificity() == other.when.specificity();
    }

    private boolean dependsOnLater() {
        return when.has().stream().anyMatch(m -> m.startsWith("despues."))
                || when.lacks().stream().anyMatch(m -> m.startsWith("despues."));
    }
}
