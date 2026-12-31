package com.codecinis.core.data;

import com.codecinis.core.Confianza;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Un grupo de frases del libro: {@code data/codecinis/mind/lines/*.json}. */
public record LinesDef(ResourceLocation id, List<Line> lines) {
    public static final int MAX_LENGTH = 140;
    private static final Set<String> VARIABLES = Set.of("lugar", "criatura", "dias", "nombre");
    private static final Pattern VARIABLE = Pattern.compile("\\{([^}]*)}");

    public static final Codec<LinesDef> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(LinesDef::id),
            Codecs.list(Line.CODEC, 1, 200).fieldOf("lines").forGetter(LinesDef::lines)
    ).apply(i, LinesDef::new));

    static boolean knownVariables(String text) {
        Matcher matcher = VARIABLE.matcher(text);
        while (matcher.find()) {
            if (!VARIABLES.contains(matcher.group(1))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Una frase, o la casilla donde irá. Sin {@code age}, {@code nature} o {@code meaning}, sirve para cualquiera.
     *
     * @param key su nombre en {@code codecinis_numeros.json}. Solo las frases con nombre se dicen: sin él no se podría
     *            recordar que ya se dijo
     * @param stage etapa de la desconfianza en que se dice, antes de Mentor
     * @param order orden dentro de su etapa, desde 1
     * @param path en la etapa {@code acepta}, a qué final pertenece
     * @param moment en qué momento se dice; está en la lista {@code moments} de {@code vocabulary/}
     * @param talk verdadero si depende de algo que el juego no detecta: queda para las conversaciones con el libro
     * @param once el momento pasa una sola vez («abre el libro por primera vez»): dicha la frase, no vuelve
     * @param warning es un aviso de peligro real: sale aunque el libro esté Callado, y una sola vez por pelea
     * @param note se dice cada vez que ocurre, como lo que el libro anota de una misión: no lleva número ni se recuerda.
     *             Así van los gestos de los animales
     * @param text vacío solo en una casilla de la desconfianza cuyo texto todavía no existe: ahí el libro hace un gesto
     * @param answers si es una pregunta, sus tres respuestas, cada una con la reacción del libro. Una pregunta se hace
     *                una sola vez, y su {@code order} (de 1 a 8) es el bit con que se recuerda si se contestó
     */
    public record Line(Optional<String> key, Optional<Confianza.Etapa> stage, int order, Optional<Confianza.Final> path,
            Optional<Age> age, Optional<Nature> nature, Optional<Intent> intent, Optional<String> meaning,
            Optional<String> moment, boolean talk, boolean once, boolean warning, boolean note, When when,
            Optional<String> text, List<Answer> answers) {
        public static final int ANSWERS = 3;
        /** Las preguntas se recuerdan con un bit cada una, en un byte. */
        public static final int MAX_QUESTIONS = 8;

        private static final Codec<Confianza.Etapa> STAGE = Codecs.named(Confianza.Etapa.values());
        private static final Codec<Confianza.Final> PATH = Codecs.named(Confianza.Final.values());
        public static final Codec<Line> CODEC = Codecs.check(Codecs.check(Codecs.check(Codecs.check(RecordCodecBuilder.<Line>create(i -> i.group(
                Codecs.optional(Codecs.text(48), "key").forGetter(Line::key),
                Codecs.optional(STAGE, "stage").forGetter(Line::stage),
                Codecs.optional(Codec.intRange(0, 99), "order", 0).forGetter(Line::order),
                Codecs.optional(PATH, "path").forGetter(Line::path),
                Codecs.optional(Age.CODEC, "age")
                        .forGetter(Line::age),
                Codecs.optional(Nature.CODEC, "nature")
                        .forGetter(Line::nature),
                Codecs.optional(Intent.CODEC, "intent").forGetter(Line::intent),
                Codecs.optional(Codecs.text(32), "meaning")
                        .forGetter(Line::meaning),
                Codecs.optional(Codecs.text(48), "moment").forGetter(Line::moment),
                Codecs.optional(Codec.BOOL, "talk", false).forGetter(Line::talk),
                Codecs.optional(Codec.BOOL, "once", false).forGetter(Line::once),
                Codecs.optional(Codec.BOOL, "warning", false).forGetter(Line::warning),
                Codecs.optional(Codec.BOOL, "note", false).forGetter(Line::note),
                Codecs.optional(When.CODEC, "when", When.ALWAYS).forGetter(Line::when),
                Codecs.optional(Codecs.check(Codecs.text(MAX_LENGTH), LinesDef::knownVariables,
                        "Variable desconocida: solo {lugar}, {criatura}, {dias} y {nombre}"), "text")
                        .forGetter(Line::text),
                Codecs.optional(Codecs.list(Answer.CODEC, ANSWERS, ANSWERS), "answers", List.<Answer>of()).forGetter(Line::answers)
        ).apply(i, Line::new)),
                line -> line.text.isPresent() || line.stage.isPresent(),
                "Falta text. Solo puede faltar en una casilla de la desconfianza, que lleva stage"),
                line -> line.stage.isEmpty() || line.key.isPresent(),
                "Una casilla con stage necesita key, su nombre en codecinis_numeros.json"),
                line -> line.answers.isEmpty() || line.stage.isPresent() && line.text.isPresent() && line.order >= 1
                        && line.order <= MAX_QUESTIONS,
                "Una pregunta (answers) necesita stage, text y un order de 1 a " + MAX_QUESTIONS),
                line -> !line.note || line.key.isPresent() && line.text.isPresent() && line.stage.isEmpty(),
                "Una frase con note necesita key y text, y no lleva stage");

        /** Verdadero si es una pregunta: trae tres respuestas para elegir. */
        public boolean asks() {
            return !answers.isEmpty();
        }
    }

    /** Una respuesta que el jugador puede elegir, y lo que el libro dice si la elige. */
    public record Answer(String text, String reaction) {
        public static final Codec<Answer> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codecs.text(MAX_LENGTH).fieldOf("text").forGetter(Answer::text),
                Codecs.text(MAX_LENGTH).fieldOf("reaction").forGetter(Answer::reaction)
        ).apply(i, Answer::new));
    }

    /** Cómo trata el libro a su dueño. Avanza y no retrocede. */
    public enum Age implements StringRepresentable {
        MENTOR, COMPANERO, COMICO, CONFIDENTE, IGUAL;

        public static final Codec<Age> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** En quién se convierte el libro («índole» en el manifiesto). */
    public enum Nature implements StringRepresentable {
        GUIA, BUFON, ERUDITO, SEVERO, TENTADOR, SALVAJE, MELANCOLICO, TEMEROSO;

        public static final Codec<Nature> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum Intent implements StringRepresentable {
        ACONSEJAR, BROMEAR, ADVERTIR, RECORDAR, PREGUNTAR, CONFESAR, CELEBRAR, REPROCHAR, PEDIR, PROPONER, CONSOLAR,
        CALLAR;

        public static final Codec<Intent> CODEC = Codecs.named(values());

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
