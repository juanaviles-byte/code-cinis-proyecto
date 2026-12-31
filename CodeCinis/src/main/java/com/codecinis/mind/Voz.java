package com.codecinis.mind;

import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Charla;
import com.codecinis.core.Confianza.Etapa;
import com.codecinis.core.FixedNumbers;
import com.codecinis.core.SaidLines;
import com.codecinis.core.data.LinesDef;
import com.codecinis.core.data.LinesDef.Age;
import com.codecinis.core.data.LinesDef.Nature;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * Qué dice el libro, cuándo, y cuándo calla. Todo aquí son cuentas sin juego: lo usan el servidor y las pruebas.
 *
 * <p>Antes de Mentor dice la frase de su etapa de desconfianza para el momento que ocurre, y solo entonces: cada frase
 * tiene su momento. Desde Mentor dice la frase de su edad y su índole para el momento que ocurre. Una frase vuelve solo si
 * ya no hay otra nueva para ese momento y pasaron siete días de juego; si no, hace un gesto: se arrima.
 */
public final class Voz {
    /**
     * Veinte ticks por segundo. Normal: una frase cada cinco minutos. Conversador: cada dos. Cerrado: cada diez.
     * Atento habla poco: una cada ocho, como máximo.
     */
    public static final int NORMAL = 5 * 60 * 20;
    public static final int CONVERSADOR = 2 * 60 * 20;
    public static final int CERRADO = 10 * 60 * 20;
    public static final int ATENTO = 8 * 60 * 20;
    /** Lo que dura a la vista una frase del libro: lo que anota de una misión espera eso, para no tapar la anterior. */
    public static final int ENTRE_NOTAS = 6 * 20;
    /** Entre dos advertencias fuera de una pelea, y entre dos gestos. */
    public static final int ENTRE_AVISOS = 30 * 20;
    public static final int ENTRE_GESTOS = 20 * 20;
    /**
     * Contestar en la cinta Hoy todavía no existe: queda para la primera actualización. Mientras esté en falso, el libro no
     * hace ninguna de las siete preguntas de Atento; y como nadie le pregunta ni le contesta, tampoco salen
     * {@code recelo_atento_08}, {@code recelo_atento_09} ni el final de Palabra. Para encenderlo: construir la respuesta
     * en la cinta Hoy, con el mando, que llame a {@code Mente.contestar}, y poner verdadero aquí
     * ({@code docs/jugable/frases.md}).
     */
    public static final boolean CONTESTAR_EN_HOY = false;

    /**
     * Los gestos que el libro ya sabe hacer. El orden viaja por la red: lo nuevo va al final. Arrimarse es acercarse a su
     * portador un momento y volver a su lugar, sin cambiar de color ni de brillo (antes, en ese lugar, se entibiaba).
     */
    public enum Gesto {
        NINGUNO, ARRIMARSE, SACUDIRSE, NEGARSE, ABRIRSE, CERRARSE
    }

    public enum Paso {
        HABLAR, GESTO, NADA
    }

    /** Qué se concluye de un aviso, medio minuto después o cuando el jugador muere. */
    public enum Juicio {
        ESCUCHADO, IGNORADO, SIN_JUZGAR
    }

    /** Una frase con el número fijo con que se recuerda. */
    public record Frase(int numero, LinesDef.Line line) {
        public boolean vacia() {
            return line.text().isEmpty();
        }
    }

    /** @param repetida había una frase para el momento, pero ya se dijo y todavía no puede volver: toca un gesto */
    public record Eleccion(@Nullable Frase frase, boolean repetida) {
    }

    private Voz() {
    }

    /**
     * Lo que el libro hace ante un momento: decir esa frase, hacer solo ese gesto, o nada.
     *
     * @param frase la frase que dice y recuerda; si su casilla está vacía, queda en el gesto. Nulo si no dice ninguna
     */
    public record Turno(@Nullable Frase frase, Gesto gesto) {
        public static final Turno NADA = new Turno(null, Gesto.NINGUNO);

        public boolean nada() {
            return frase == null && gesto == Gesto.NINGUNO;
        }
    }

    /**
     * La decisión completa ante un momento, con todo lo que la mente sabe. La usan el servidor y las partidas simuladas.
     *
     * @param axes los seis ejes, en el orden de {@code Axis}
     * @param momentos nombres del momento, del más preciso al más general; vacío si solo es una ocasión para hablar
     */
    public static Turno turno(List<Frase> all, Confianza trust, int[] axes, SaidLines said, int today, boolean aviso,
            boolean enPelea, boolean yaAvisoEnLaPelea, long desdeFrase, long desdeGesto, Context context,
            List<String> momentos) {
        Paso paso = ritmo(trust.etapa(), trust.charla(), aviso, enPelea, yaAvisoEnLaPelea, desdeFrase, desdeGesto,
                trust.distante(today));
        if (paso == Paso.NADA) {
            return Turno.NADA;
        }
        Gesto gesto = aviso ? Gesto.SACUDIRSE : Gesto.ARRIMARSE;
        if (!trust.acepto()) {
            return mientrasDesconfia(all, trust, said, today, aviso, paso, enPelea, desdeFrase, desdeGesto, context, momentos);
        }
        Nature dominante = Nature.values()[trust.indole()];
        Eleccion eleccion = paraMomento(all, Age.values()[trust.edad()], dominante, Indole.queAsoma(axes, dominante), momentos,
                context, said, today);
        if (eleccion.frase() == null && !eleccion.repetida() && !aviso) {
            // No tiene nada que decir de esto: ni frase ni gesto. De un peligro avisa igual, con el gesto.
            return Turno.NADA;
        }
        if (paso == Paso.HABLAR && eleccion.frase() != null) {
            return new Turno(eleccion.frase(), gesto);
        }
        return desdeGesto >= ENTRE_GESTOS ? new Turno(null, gesto) : Turno.NADA;
    }

    /**
     * Antes de Mentor. Dice la frase de su etapa para el momento que ocurre, si le toca hablar. Las que son avisos (poca
     * vida, un rayo) siguen la regla de los avisos: salen aunque esté Callado, y una sola por pelea. Las demás siguen el
     * ritmo de la charla, aunque el hecho sea un peligro. Si no dice nada: de un peligro avisa igual, sacudiéndose; si
     * había una frase para ese momento pero ya la dijo y todavía no puede volver, o si solo notó un acto del jugador, se
     * arrima; y si no tiene nada para ese momento, o todavía no le toca hablar, no hace nada. Las preguntas no salen
     * mientras {@link #CONTESTAR_EN_HOY} esté apagado.
     *
     * @param paso lo que {@link #ritmo} permite para este hecho, sea aviso o no
     */
    private static Turno mientrasDesconfia(List<Frase> all, Confianza trust, SaidLines said, int today, boolean aviso,
            Paso paso, boolean enPelea, long desdeFrase, long desdeGesto, Context context, List<String> momentos) {
        Paso charla = aviso ? ritmo(trust.etapa(), trust.charla(), false, enPelea, false, desdeFrase, desdeGesto,
                trust.distante(today)) : paso;
        Eleccion eleccion = deEtapa(all, trust.etapa(), momentos, context, said, today,
                frase -> (CONTESTAR_EN_HOY || !frase.line().asks())
                        && (frase.line().warning() ? aviso && paso == Paso.HABLAR : charla == Paso.HABLAR));
        if (eleccion.frase() != null) {
            // Un aviso se da sacudiéndose. Una frase que no es aviso va sola, aunque el hecho sea un peligro.
            return new Turno(eleccion.frase(), eleccion.frase().line().warning() ? Gesto.SACUDIRSE : Gesto.NINGUNO);
        }
        if (desdeGesto < ENTRE_GESTOS) {
            return Turno.NADA;
        }
        if (aviso) {
            return new Turno(null, Gesto.SACUDIRSE);
        }
        // En pelea no hay gestos de charla; fuera de ella se arrima en vez de repetir, o cuando notó un acto.
        return charla != Paso.NADA && (eleccion.repetida() || momentos.isEmpty()) ? new Turno(null, Gesto.ARRIMARSE) : Turno.NADA;
    }

    /** Las frases que tienen nombre y número: las únicas que el libro puede decir y recordar. En orden de número. */
    public static List<Frase> frases(Collection<LinesDef> files) {
        List<Frase> all = new ArrayList<>();
        for (LinesDef file : files) {
            for (LinesDef.Line line : file.lines()) {
                line.key().ifPresent(key -> FixedNumbers.LINES.of(key).ifPresent(number -> all.add(new Frase(number, line))));
            }
        }
        all.sort(Comparator.comparingInt(Frase::numero));
        return all;
    }

    public static Optional<Frase> porNombre(List<Frase> all, String key) {
        return all.stream().filter(frase -> frase.line().key().orElse("").equals(key)).findFirst();
    }

    public static Optional<Frase> porNumero(List<Frase> all, int number) {
        return all.stream().filter(frase -> frase.numero() == number).findFirst();
    }

    /**
     * Si al libro le toca hablar, hacer un gesto o nada.
     *
     * @param aviso es una advertencia de un peligro real: pasa aunque esté Callado, y una sola por pelea
     * @param desdeFrase ticks desde su última frase
     * @param desdeGesto ticks desde su último gesto
     * @param distante lo trataron mal hoy: no conversa, pero sigue avisando
     */
    public static Paso ritmo(Etapa etapa, Charla charla, boolean aviso, boolean enPelea, boolean yaAvisoEnLaPelea,
            long desdeFrase, long desdeGesto, boolean distante) {
        Paso gesto = desdeGesto >= ENTRE_GESTOS ? Paso.GESTO : Paso.NADA;
        if (aviso) {
            if (enPelea) {
                return yaAvisoEnLaPelea ? Paso.NADA : Paso.HABLAR;
            }
            return desdeFrase >= ENTRE_AVISOS ? Paso.HABLAR : gesto;
        }
        if (enPelea) {
            return Paso.NADA;
        }
        if (charla == Charla.CALLADO || distante) {
            return gesto;
        }
        int espera = charla == Charla.CONVERSADOR ? CONVERSADOR : NORMAL;
        if (etapa == Etapa.CERRADO) {
            espera = Math.max(espera, CERRADO);
        } else if (etapa == Etapa.ATENTO) {
            espera = Math.max(espera, ATENTO);
        }
        return desdeFrase >= espera ? Paso.HABLAR : gesto;
    }

    /**
     * Si el jugador escuchó un aviso. Pelear y recibir golpes no es ignorarlo: si a la hora de juzgar sigue en la pelea o
     * tiene más heridas, el aviso no se juzga, ni para bien ni para mal. Lo escuchó si está fuera de la pelea y sin más
     * heridas. Lo ignoró solo si murió antes de que se juzgara: morir no es hacer caso.
     *
     * @param murio murió con el aviso todavía sin juzgar
     * @param vidaAlAviso la vida que tenía cuando el libro avisó
     */
    public static Juicio juicioDelAviso(boolean murio, boolean enPelea, float vidaAlAviso, float vida) {
        if (murio) {
            return Juicio.IGNORADO;
        }
        return !enPelea && vida >= vidaAlAviso - 0.5F ? Juicio.ESCUCHADO : Juicio.SIN_JUZGAR;
    }

    /**
     * Si lo que el libro anota de una misión puede salir ya. Esas frases no se pierden ni esperan el ritmo de la charla:
     * solo esperan a que termine la pelea y a que la frase anterior deje de estar a la vista.
     */
    public static boolean puedeAnotar(boolean enPelea, long desdeFrase) {
        return !enPelea && desdeFrase >= ENTRE_NOTAS;
    }

    /**
     * Antes de Mentor: la frase de esa etapa para alguno de esos momentos, del más preciso al más general. Cada frase sale
     * solo cuando ocurre su momento. Las nuevas van antes que las que vuelven; una pregunta, o una frase de un momento que
     * pasa una sola vez, no vuelve nunca.
     *
     * @param leToca si esa frase puede decirse ahora, por el ritmo de la charla o por la regla de los avisos
     * @return la frase, o ninguna. {@code repetida} si había una para el momento, ya dicha, que podría volver otro día
     */
    public static Eleccion deEtapa(List<Frase> all, Etapa etapa, List<String> momentos, Context context, SaidLines said,
            int today, java.util.function.Predicate<Frase> leToca) {
        List<Frase> fit = new ArrayList<>();
        for (String momento : momentos) {
            for (Frase frase : all) {
                LinesDef.Line line = frase.line();
                if (!frase.vacia() && line.stage().orElse(null) == etapa && line.path().isEmpty()
                        && line.moment().orElse("").equals(momento) && line.when().matches(context)) {
                    fit.add(frase);
                }
            }
        }
        for (Frase frase : fit) {
            if (!said.wasSaid(frase.numero()) && leToca.test(frase)) {
                return new Eleccion(frase, false);
            }
        }
        boolean repetida = false;
        for (Frase frase : fit) {
            if (said.wasSaid(frase.numero()) && !unaSolaVez(frase)) {
                if (said.canReturn(frase.numero(), today) && leToca.test(frase)) {
                    return new Eleccion(frase, false);
                }
                repetida = true;
            }
        }
        return new Eleccion(null, repetida);
    }

    /** Una pregunta se hace una sola vez; y hay momentos que pasan una sola vez. Esas frases no vuelven. */
    public static boolean unaSolaVez(Frase frase) {
        return frase.line().once() || frase.line().asks();
    }

    /** Las preguntas del libro, por su {@code order}: es el bit con que se recuerda si se contestó. */
    public static Optional<Frase> pregunta(List<Frase> all, int order) {
        return all.stream().filter(frase -> frase.line().asks() && frase.line().order() == order).findFirst();
    }

    /**
     * Lo que se dice cada vez que ocurre y no se recuerda ({@code note}), por su nombre: los gestos de los animales. Vacío
     * si no existe.
     */
    public static Optional<String> nota(Collection<LinesDef> files, String key) {
        for (LinesDef file : files) {
            for (LinesDef.Line line : file.lines()) {
                if (line.note() && line.key().orElse("").equals(key)) {
                    return line.text();
                }
            }
        }
        return Optional.empty();
    }

    /** La frase con que acepta, según el camino. */
    public static Optional<Frase> alAceptar(List<Frase> all, Confianza.Final como) {
        return all.stream().filter(frase -> frase.line().stage().orElse(null) == Etapa.ACEPTA
                && frase.line().path().orElse(null) == como).findFirst();
    }

    /**
     * Desde Mentor: la frase de esa edad para alguno de los momentos, primero con la índole dominante y después con la que
     * asoma. Las nuevas van antes que las que vuelven. Las que quedaron para las conversaciones no se dicen aquí.
     */
    public static Eleccion paraMomento(List<Frase> all, Age age, Nature dominante, @Nullable Nature asoma,
            List<String> momentos, Context context, SaidLines said, int today) {
        List<Frase> fit = new ArrayList<>();
        for (Nature nature : asoma == null ? List.of(dominante) : List.of(dominante, asoma)) {
            for (String momento : momentos) {
                for (Frase frase : all) {
                    LinesDef.Line line = frase.line();
                    if (!frase.vacia() && !line.talk() && line.stage().isEmpty() && line.age().map(a -> a == age).orElse(true)
                            && line.nature().map(n -> n == nature).orElse(true) && line.moment().orElse("").equals(momento)
                            && line.when().matches(context)) {
                        fit.add(frase);
                    }
                }
            }
        }
        for (Frase frase : fit) {
            if (!said.wasSaid(frase.numero())) {
                return new Eleccion(frase, false);
            }
        }
        for (Frase frase : fit) {
            if (said.canReturn(frase.numero(), today)) {
                return new Eleccion(frase, false);
            }
        }
        return new Eleccion(null, !fit.isEmpty());
    }
}
