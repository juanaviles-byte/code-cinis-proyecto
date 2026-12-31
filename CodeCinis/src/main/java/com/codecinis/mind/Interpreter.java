package com.codecinis.mind;

import com.codecinis.core.data.MeaningDef;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;

/** Segundo paso de la mente: decide qué significó un hecho. El mismo acto cambia de sentido con el contexto. */
public final class Interpreter {
    private Interpreter() {
    }

    public static Optional<MeaningDef> interpret(String fact, Context context, Collection<MeaningDef> rules) {
        return interpret(fact, context, rules, tie -> { });
    }

    /**
     * Entre las reglas que encajan gana la de mayor {@code priority}; después, la que exige más condiciones. Si aún
     * empatan, gana siempre la primera por orden alfabético de su id y se avisa por {@code onTie}.
     * Vacío si ninguna encaja: el libro prefiere no juzgar a juzgar mal.
     */
    public static Optional<MeaningDef> interpret(String fact, Context context, Collection<MeaningDef> rules,
            Consumer<String> onTie) {
        MeaningDef best = null;
        MeaningDef tied = null;
        for (MeaningDef rule : rules) {
            if (!rule.fact().equals(fact) || !rule.when().matches(context)) {
                continue;
            }
            if (best == null || stronger(rule, best)) {
                best = rule;
                tied = null;
            } else if (rule.sameStrength(best)) {
                boolean ruleFirst = rule.id().compareTo(best.id()) < 0;
                tied = ruleFirst ? best : rule;
                best = ruleFirst ? rule : best;
            }
        }
        if (tied != null) {
            onTie.accept("Empate al interpretar «" + fact + "»: " + best.id() + " y " + tied.id()
                    + " tienen la misma prioridad y las mismas condiciones. Gana " + best.id()
                    + " por orden alfabético; dale priority a una.");
        }
        return Optional.ofNullable(best);
    }

    private static boolean stronger(MeaningDef rule, MeaningDef than) {
        return rule.priority() != than.priority() ? rule.priority() > than.priority()
                : rule.when().specificity() > than.when().specificity();
    }
}
