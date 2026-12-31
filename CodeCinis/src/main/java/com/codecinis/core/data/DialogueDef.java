package com.codecinis.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/** Lo que puede decir un animal: {@code data/codecinis/dialogue/*.json}. */
public record DialogueDef(ResourceLocation id, List<ExtraCodecs.TagOrElementLocation> animals, List<Reply> replies) {

    public static final Codec<DialogueDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(DialogueDef::id),
            Codecs.list(ExtraCodecs.TAG_OR_ELEMENT_ID, 1, 16).fieldOf("animals").forGetter(DialogueDef::animals),
            Codecs.list(Reply.CODEC, 1, 100).fieldOf("replies").forGetter(DialogueDef::replies)
    ).apply(i, DialogueDef::new));

    /** @param bond vínculo mínimo (0 a 100) para que el animal se exprese así */
    public record Reply(Question question, int bond, When when, String text) {
        public static final Codec<Reply> CODEC = RecordCodecBuilder.create(i -> i.group(
                Question.CODEC.fieldOf("question").forGetter(Reply::question),
                Codecs.optional(Codec.intRange(0, 100), "bond", 0).forGetter(Reply::bond),
                Codecs.optional(When.CODEC, "when", When.ALWAYS).forGetter(Reply::when),
                Codecs.text(140).fieldOf("text").forGetter(Reply::text)
        ).apply(i, Reply::new));
    }

    /** ESCUCHA vale para cualquier clase; las otras cuatro son las preguntas de quien sabe conversar. */
    public enum Question implements StringRepresentable {
        ESCUCHA, SIENTES, NECESITAS, MUESTRAME, RECUERDAS;

        public static final Codec<Question> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
