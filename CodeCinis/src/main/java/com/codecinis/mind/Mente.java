package com.codecinis.mind;

import com.codecinis.core.Axis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Acto;
import com.codecinis.core.Confianza.Agravio;
import com.codecinis.core.PlayerDataEvents;
import com.codecinis.core.data.Definitions;
import com.codecinis.core.data.LinesDef.Nature;
import com.codecinis.core.data.MeaningDef;
import com.codecinis.magic.Fights;
import com.codecinis.mind.Voz.Frase;
import com.codecinis.mind.Voz.Gesto;
import com.codecinis.mind.Voz.Juicio;
import com.codecinis.mind.Voz.Turno;
import com.codecinis.net.BookNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * La mente del libro en el servidor: percibe, interpreta, recuerda y decide si vale la pena hablar. El cliente solo
 * muestra lo que aquí se decide. Nada corre por tick: todo entra por un hecho, y lo único periódico es
 * {@link #revisar}, que va dentro de la comprobación del jugador de cada segundo.
 *
 * <p>Puntos de entrada para las demás partes del mod:
 * <ul>
 *   <li>{@link #momento}: pasó algo de la lista {@code moments} de {@code vocabulary/} («la_presion_le_estalla_otra_vez»).</li>
 *   <li>{@link #hecho}: pasó un hecho que hay que interpretar con su contexto, quizá esperando lo que venga después.</li>
 *   <li>{@link #acto} y {@link #agravio}: algo que acerca o aleja al libro mientras desconfía.</li>
 *   <li>{@link #recelo}: pasó un momento que solo tiene frase mientras el libro desconfía (las treinta primeras).</li>
 *   <li>{@link #anotar}: lo que el libro anota de una misión, con su texto aprobado. Sale por su línea y queda en Hoy.</li>
 * </ul>
 * Ninguno castiga: los conjuros no consultan nada de esto.
 */
public final class Mente {
    private static final String AL_ACEPTAR = "mentor_guia_01";
    /** Lo que dice una sola vez, después de su primera reacción a una respuesta. */
    private static final String TRAS_CONTESTAR = "recelo_atento_09";
    private static final int ESPERA_TRAS_ACEPTAR = 8 * 20;
    private static final int PLAZO_DEL_AVISO = 30 * 20;
    private static final int AVISOS_IGNORADOS = 3;
    private static final int SEGUNDOS_JUNTO_AL_FUEGO = 30;
    private static final int LANZAMIENTOS_AL_AIRE = 6;
    private static final int COLA = 8;
    private static final long NUNCA = Long.MIN_VALUE / 2;

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final Map<UUID, Sesion> SESIONES = new HashMap<>();
    /** Momentos mal escritos de los que ya se avisó en el registro: una vez cada uno. */
    private static final Set<String> DESCONOCIDOS = new HashSet<>();

    /** Lo que la mente lleva en la cabeza mientras el jugador está conectado. No se guarda. */
    static final class Sesion {
        long ultimaFrase = NUNCA;
        long ultimoGesto = NUNCA;
        boolean enPelea;
        boolean avisoEnLaPelea;
        int dia = Integer.MIN_VALUE;
        /** Un aviso dado y todavía sin juzgar: a qué hora se dio y cuánta vida tenía. */
        long avisoDado = NUNCA;
        float vidaAlAviso;
        /** Una frase que espera unos segundos su turno, por nombre. */
        @Nullable
        String pendiente;
        long pendienteDesde;
        int juntoAlFuego;
        int alAire;
        /** Si su portador lo tiene abierto ahora, y si ayer estuvo en el mundo: para «un día entero sin abrirlo». */
        boolean abierto;
        boolean estuvoAyer;
        /** Lo que el libro anotó hoy de las misiones, para la cinta Hoy, y lo que todavía espera su turno. */
        final List<String> anotadoHoy = new ArrayList<>();
        final List<String> porAnotar = new ArrayList<>();
        int diaDeNotas = Integer.MIN_VALUE;
        final List<EnEspera> cola = new ArrayList<>();
        final Percepcion.Vista vista = new Percepcion.Vista();
    }

    /** Un hecho que se juzga más tarde, porque depende de lo que el jugador haga después. */
    private record EnEspera(String fact, Map<String, Integer> numbers, Set<String> marks, long vence, double x, double y,
            double z, Object detalle) {
    }

    private Mente() {
    }

    static Sesion sesion(ServerPlayer player) {
        Sesion sesion = SESIONES.get(player.getUUID());
        if (sesion == null) {
            sesion = new Sesion();
            SESIONES.put(player.getUUID(), sesion);
            alEntrar(player, sesion);
        }
        return sesion;
    }

    /**
     * La sesión no se guarda, pero dos cosas se deducen de lo guardado. Si el libro ya habló hoy, al volver a entrar espera
     * su ritmo completo, como si acabara de hablar: salir y entrar no le suelta la lengua. Y si lo aceptó pero el jugador
     * salió antes de oír la frase de Mentor, queda pendiente otra vez.
     */
    private static void alEntrar(ServerPlayer player, Sesion sesion) {
        CodeCinisColecciones.Entry book = libro(player);
        long now = player.level().getGameTime();
        // Lo que anoto hoy se guarda aparte: la cinta Hoy lo sigue mostrando si se sale y se vuelve a entrar.
        List<String> anotado = com.codecinis.memoria.Memoria.hoy(player);
        if (!anotado.isEmpty()) {
            sesion.anotadoHoy.addAll(anotado);
            sesion.diaDeNotas = hoy(player);
        }
        if (book.lines().saidOn(hoy(player)).length > 0) {
            sesion.ultimaFrase = now;
        }
        if (book.confianza().acepto() && Voz.porNombre(frases(), AL_ACEPTAR)
                .map(frase -> !frase.vacia() && !book.lines().wasSaid(frase.numero())).orElse(false)) {
            sesion.pendiente = AL_ACEPTAR;
            sesion.pendienteDesde = now;
        }
    }

    public static void olvidar(ServerPlayer player) {
        SESIONES.remove(player.getUUID());
    }

    static int hoy(ServerPlayer player) {
        return com.codecinis.memoria.Memoria.dia(player.server);
    }

    private static CodeCinisColecciones.Entry libro(ServerPlayer player) {
        return CodeCinisColecciones.get(player.server).of(player.getUUID());
    }

    private static void guardar(ServerPlayer player) {
        CodeCinisColecciones.get(player.server).setDirty();
    }

    private static List<Frase> frases = List.of();
    private static int frasesDe = -1;

    /** Las frases con número, en una lista que solo se rehace cuando se recargan los datos. */
    private static List<Frase> frases() {
        if (frasesDe != Definitions.LINES.generation()) {
            frasesDe = Definitions.LINES.generation();
            frases = Voz.frases(Definitions.LINES.all());
        }
        return frases;
    }

    /** Falso si ya hay un aviso sin juzgar o acaba de hacer un gesto: así un evento que se repite mucho no cuesta nada. */
    static boolean puedeAvisar(ServerPlayer player) {
        Sesion sesion = sesion(player);
        return sesion.avisoDado == NUNCA && desde(player.level().getGameTime(), sesion.ultimoGesto) >= Voz.ENTRE_GESTOS;
    }

    /**
     * Ocurrió un momento en que el libro podría tener algo que decir. Se dan uno o varios nombres de la lista de
     * momentos, del más preciso al más general. Si no le toca hablar, o no tiene frase, hace un gesto o calla.
     *
     * @param aviso verdadero si es un peligro real: pasa aunque esté Callado y cuenta una sola vez por pelea
     * @return verdadero solo si el libro dijo una frase con texto. Con un gesto, o callado, falso
     */
    public static boolean momento(ServerPlayer player, boolean aviso, String... momentos) {
        return momento(player, aviso, new Context(Map.of(), Set.of()), momentos);
    }

    public static boolean momento(ServerPlayer player, boolean aviso, Context context, String... momentos) {
        return ocurre(player, aviso, context, false, momentos);
    }

    /** @param soloFrase o dice una frase, o no hace nada: sin gesto en su lugar */
    private static boolean ocurre(ServerPlayer player, boolean aviso, Context context, boolean soloFrase, String... momentos) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        CodeCinisColecciones.Entry book = libro(player);
        Confianza trust = book.confianza();
        Sesion sesion = sesion(player);
        int today = hoy(player);
        long now = player.level().getGameTime();
        trust.empezar(today);
        for (String name : momentos) {
            if (!Definitions.LIVE.words().knowsMoment(name) && DESCONOCIDOS.add(name)) {
                LOGGER.warn("Code Cinis: el momento «{}» no está en la lista de momentos de vocabulary/. Nunca tendrá frase.", name);
            }
        }
        boolean fight = Fights.recent(player);
        Turno turno = Voz.turno(frases(), trust, ejes(book), book.lines(), today, aviso, fight, sesion.avisoEnLaPelea,
                desde(now, sesion.ultimaFrase), desde(now, sesion.ultimoGesto), context, List.of(momentos));
        if (turno.nada() || soloFrase && turno.frase() == null) {
            return false;
        }
        if (aviso) {
            // Avisa desde el primer día, aunque sea con un gesto. Después se mira si el jugador lo escuchó.
            sesion.avisoEnLaPelea |= fight;
            if (sesion.avisoDado == NUNCA) {
                sesion.avisoDado = now;
                sesion.vidaAlAviso = player.getHealth();
            }
        }
        if (turno.frase() != null) {
            return decir(player, book, sesion, turno.frase(), turno.gesto(), aviso);
        }
        gesto(player, sesion, turno.gesto());
        return false;
    }

    /**
     * Un momento de las treinta primeras frases: solo tiene algo que decir mientras el libro desconfía. Después de aceptar
     * no hace nada, ni siquiera un gesto: así lo que el libro ya hacía desde Mentor no cambia.
     */
    public static boolean recelo(ServerPlayer player, boolean aviso, String... momentos) {
        return !libro(player).confianza().acepto() && momento(player, aviso, momentos);
    }

    /**
     * Como {@link #recelo}, para lo que además lo aleja (el cofre, lanzar al aire, matar sin hambre): o dice su frase, o no
     * hace nada. Nunca se arrima por eso: el gesto de negarse lo pone el agravio. Se llama antes del agravio, porque herido
     * ya no conversa ese día.
     */
    public static boolean reproche(ServerPlayer player, String momento) {
        return !libro(player).confianza().acepto() && ocurre(player, false, new Context(Map.of(), Set.of()), true, momento);
    }

    private static long desde(long now, long then) {
        return now < then ? Long.MAX_VALUE / 4 : now - then;
    }

    /**
     * Dice una frase y la recuerda. Si su casilla todavía no tiene texto, hace solo el gesto, pero el turno se gasta igual.
     * Devuelve verdadero si la frase tenía texto y se dijo.
     */
    private static boolean decir(ServerPlayer player, CodeCinisColecciones.Entry book, Sesion sesion, Frase frase, Gesto gesto,
            boolean conGesto) {
        book.lines().say(frase.numero(), hoy(player));
        if (frase.line().asks()) {
            // Queda abierta hasta que la contesten o cambie el día.
            book.confianza().preguntar(frase.line().order());
        }
        guardar(player);
        long now = player.level().getGameTime();
        sesion.ultimaFrase = now;
        if (frase.vacia()) {
            gesto(player, sesion, gesto);
            return false;
        }
        if (conGesto) {
            sesion.ultimoGesto = now;
        }
        BookNetwork.said(player, frase.line().text().orElse(""), (conGesto ? gesto : Gesto.NINGUNO).ordinal());
        return true;
    }

    /**
     * Lo que el libro anota de una misión: un texto aprobado, tal cual. Sale por la línea del libro y queda en la cinta Hoy
     * mientras el jugador siga en el mundo. No espera el ritmo de la charla ni se pierde, ni siquiera Callado o distante:
     * es la historia. Solo espera a que termine la pelea y a que la frase anterior deje de estar a la vista.
     */
    public static void anotar(ServerPlayer player, String text) {
        if (text.isEmpty()) {
            return;
        }
        Sesion sesion = sesion(player);
        if (sesion.porAnotar.isEmpty() && player.isAlive()
                && Voz.puedeAnotar(Fights.recent(player), desde(player.level().getGameTime(), sesion.ultimaFrase))) {
            decirNota(player, sesion, text);
        } else if (sesion.porAnotar.size() < COLA) {
            sesion.porAnotar.add(text);
        } else {
            LOGGER.warn("Code Cinis: el libro tenía {} anotaciones esperando y se perdió una: «{}»", COLA, text);
        }
    }

    private static void decirNota(ServerPlayer player, Sesion sesion, String text) {
        int today = hoy(player);
        if (sesion.diaDeNotas != today) {
            sesion.diaDeNotas = today;
            sesion.anotadoHoy.clear();
        }
        sesion.anotadoHoy.remove(text);
        sesion.anotadoHoy.add(text);
        while (sesion.anotadoHoy.size() > BookNetwork.Voice.TODAY) {
            sesion.anotadoHoy.remove(0);
        }
        com.codecinis.memoria.Memoria.hoy(player, sesion.anotadoHoy);
        sesion.ultimaFrase = player.level().getGameTime();
        BookNetwork.said(player, text, Gesto.NINGUNO.ordinal());
    }

    private static void gesto(ServerPlayer player, Sesion sesion, Gesto gesto) {
        sesion.ultimoGesto = player.level().getGameTime();
        BookNetwork.said(player, "", gesto.ordinal());
    }

    /**
     * Ocurrió un hecho de la lista {@code facts}. Se interpreta con las reglas de {@code mind/meanings}; si alguna
     * depende de lo que pase después, espera hasta 60 segundos. {@code detalle} vuelve intacto a
     * {@link Percepcion#juzgado}, que sabe a qué momentos corresponde.
     */
    public static void hecho(ServerPlayer player, String fact, Map<String, Integer> numbers, Set<String> marks,
            Object detalle) {
        Sesion sesion = sesion(player);
        // Se espera solo si alguna regla que todavía puede cumplirse depende de lo que pase después.
        Context ahora = new Context(numbers, marks);
        int wait = Definitions.MEANINGS.all().stream().filter(rule -> rule.fact().equals(fact) && podria(rule, ahora))
                .mapToInt(MeaningDef::waitSeconds).max().orElse(0);
        EnEspera pending = new EnEspera(fact, new HashMap<>(numbers), new HashSet<>(marks),
                player.level().getGameTime() + wait * 20L, player.getX(), player.getY(), player.getZ(), detalle);
        if (wait == 0 || sesion.cola.size() >= COLA) {
            // Sin espera, o con la cola llena: se juzga ahora con lo que se sabe.
            juzgar(player, pending);
        } else {
            sesion.cola.add(pending);
        }
    }

    /** Verdadero si la regla se cumple con lo que ya se sabe, dejando de lado lo que depende del después. */
    static boolean podria(MeaningDef rule, Context ahora) {
        for (Map.Entry<String, com.codecinis.core.data.When.Range> limit : rule.when().range().entrySet()) {
            Integer value = ahora.numbers().get(limit.getKey());
            if (value == null || !limit.getValue().contains(value)) {
                return false;
            }
        }
        return rule.when().has().stream().allMatch(mark -> mark.startsWith("despues.") || ahora.marks().contains(mark))
                && rule.when().lacks().stream().noneMatch(mark -> !mark.startsWith("despues.") && ahora.marks().contains(mark));
    }

    /** Algo que pasó después cerca de un hecho en espera, como recoger lo que dejó el animal. */
    public static void despues(ServerPlayer player, String fact, String mark, double radius) {
        Sesion sesion = SESIONES.get(player.getUUID());
        if (sesion != null) {
            for (EnEspera pending : sesion.cola) {
                if (pending.fact.equals(fact) && player.distanceToSqr(pending.x, pending.y, pending.z) <= radius * radius) {
                    pending.marks.add(mark);
                }
            }
        }
    }

    private static void juzgar(ServerPlayer player, EnEspera pending) {
        Context context = new Context(pending.numbers, pending.marks);
        Optional<MeaningDef> meaning = Interpreter.interpret(pending.fact, context, Definitions.MEANINGS.all());
        meaning.ifPresent(rule -> {
            CodeCinisColecciones.Entry book = libro(player);
            rule.axes().forEach(book::addToAxis);
            guardar(player);
        });
        Percepcion.juzgado(player, pending.fact, meaning.orElse(null), context, pending.detalle);
    }

    /**
     * Algo que acerca al libro. Solo cuenta si en esta etapa no se había hecho.
     *
     * @param momentos el momento de las treinta primeras frases que ese acto es, si lo es («restaura_la_pagina»): se dice
     *                 cuente o no el acto, salvo que con él el libro haya avanzado de etapa, que ya es bastante
     */
    public static void acto(ServerPlayer player, Acto acto, String... momentos) {
        Confianza trust = libro(player).confianza();
        if (trust.acepto()) {
            return;
        }
        int today = hoy(player);
        boolean conto = trust.acto(acto, today);
        // Aunque no cuente, pudo quedar anotado lo que hace cierto a un final.
        guardar(player);
        if (conto && trust.avanzar(today)) {
            avanzo(player);
            return;
        }
        if (momentos.length > 0 && recelo(player, false, momentos)) {
            return;
        }
        if (conto) {
            // Lo notó: es una ocasión para un gesto.
            momento(player, false);
        }
    }

    /** Venció a un enemigo mientras el libro desconfiaba: es lo que hace cierto al final del Valor. No acerca ni aleja. */
    static void vencio(ServerPlayer player) {
        if (libro(player).confianza().anotar(Confianza.Hecho.VENCIO_A_UN_ENEMIGO)) {
            guardar(player);
        }
    }

    /**
     * Su portador abrió o guardó el libro. Abrirlo se recuerda por día, para saber si pasó un día entero cerrado; y la
     * primera vez, mientras desconfía, tiene su frase.
     */
    public static void libroAbierto(ServerPlayer player, boolean abierto) {
        sesion(player).abierto = abierto;
        if (abierto) {
            libro(player).confianza().abrir(hoy(player));
            guardar(player);
            recelo(player, false, "abre_el_libro_por_primera_vez");
        }
    }

    /**
     * Lanzó un conjuro y salió. Mientras desconfía: el primero tiene su frase, y gastar con él toda la Brasa, su pregunta.
     *
     * @param sinBrasa con ese conjuro se le acabó la Brasa
     */
    public static void lanzo(ServerPlayer player, boolean sinBrasa) {
        if (sinBrasa) {
            recelo(player, false, "gasta_toda_la_brasa", "lanza_el_primer_hechizo");
        } else {
            recelo(player, false, "lanza_el_primer_hechizo");
        }
    }

    /**
     * El jugador contestó una pregunta del libro con una de sus tres respuestas. Contestar cuenta como acto de Palabra. La
     * reacción sale de inmediato, queda en la cinta Hoy y no gasta el turno de hablar; después de la primera, y una sola
     * vez, el libro dice {@code recelo_atento_09}. Una pregunta no se contesta dos veces, ni al día siguiente.
     *
     * <p>Todavía nadie la llama: falta la respuesta en la cinta Hoy y su mensaje de red ({@link Voz#CONTESTAR_EN_HOY}).
     * Sin comprobar en el juego.
     *
     * @param order el {@code order} de la pregunta, de 1 a 8
     * @param respuesta cuál de las tres, desde 0
     */
    public static void contestar(ServerPlayer player, int order, int respuesta) {
        CodeCinisColecciones.Entry book = libro(player);
        Confianza trust = book.confianza();
        Optional<Frase> pregunta = Voz.pregunta(frases(), order);
        if (!Voz.CONTESTAR_EN_HOY || pregunta.isEmpty() || respuesta < 0
                || respuesta >= pregunta.get().line().answers().size() || !trust.contestar(order)) {
            return;
        }
        guardar(player);
        Sesion sesion = sesion(player);
        String reaccion = pregunta.get().line().answers().get(respuesta).reaction();
        int today = hoy(player);
        if (sesion.diaDeNotas != today) {
            sesion.diaDeNotas = today;
            sesion.anotadoHoy.clear();
        }
        sesion.anotadoHoy.remove(reaccion);
        sesion.anotadoHoy.add(reaccion);
        com.codecinis.memoria.Memoria.hoy(player, sesion.anotadoHoy);
        BookNetwork.said(player, reaccion, Gesto.NINGUNO.ordinal());
        acto(player, Acto.CONTESTARLE_CUANDO_PREGUNTA);
        if (sesion.pendiente == null && Voz.porNombre(frases(), TRAS_CONTESTAR)
                .map(frase -> !book.lines().wasSaid(frase.numero())).orElse(false)) {
            sesion.pendiente = TRAS_CONTESTAR;
            sesion.pendienteDesde = player.level().getGameTime();
        }
    }

    /** Algo que aleja al libro. No quita nada: hoy la etapa se queda donde está, y lo muestra negándose. */
    public static void agravio(ServerPlayer player, Agravio agravio) {
        agravio(player, agravio, hoy(player));
    }

    private static void agravio(ServerPlayer player, Agravio agravio, int day) {
        Confianza trust = libro(player).confianza();
        boolean before = trust.distante(hoy(player));
        trust.agravio(agravio, day);
        guardar(player);
        Sesion sesion = sesion(player);
        if (desde(player.level().getGameTime(), sesion.ultimoGesto) >= 5 * 20) {
            gesto(player, sesion, Gesto.NEGARSE);
        }
        if (!before) {
            enviar(player);
        }
    }

    private static void avanzo(ServerPlayer player) {
        CodeCinisColecciones.Entry book = libro(player);
        Confianza trust = book.confianza();
        Sesion sesion = sesion(player);
        guardar(player);
        if (!trust.acepto()) {
            gesto(player, sesion, Gesto.ARRIMARSE);
            enviar(player);
            return;
        }
        // Lo acepta: se abre solo por primera vez y desde aquí es Mentor.
        trust.alcanzarEdad(player.getCapability(PlayerDataEvents.DATA).map(data -> data.tier()).orElse(0));
        List<Frase> all = frases();
        // Cada final sale solo si su frase es cierta. Si ninguna lo es, se abre solo y dice la de Mentor, sin otra antes.
        Confianza.Final como = trust.comoAcepto();
        Optional<Frase> final_ = como == null ? Optional.empty() : Voz.alAceptar(all, como);
        if (final_.isPresent() && !final_.get().vacia()) {
            decir(player, book, sesion, final_.get(), Gesto.ABRIRSE, true);
            sesion.pendiente = AL_ACEPTAR;
            sesion.pendienteDesde = player.level().getGameTime();
        } else {
            final_.ifPresent(frase -> book.lines().say(frase.numero(), hoy(player)));
            Voz.porNombre(all, AL_ACEPTAR).ifPresentOrElse(frase -> decir(player, book, sesion, frase, Gesto.ABRIRSE, true),
                    () -> gesto(player, sesion, Gesto.ABRIRSE));
        }
        enviar(player);
    }

    /** Cuánto conversa, desde la Contratapa. */
    public static void charla(ServerPlayer player, int nivel) {
        libro(player).confianza().setCharla(nivel);
        guardar(player);
        enviar(player);
    }

    /** Estuvo un segundo junto a una fogata, recuperando Brasa con el libro. Lo avisa la comprobación de cada segundo. */
    public static void juntoAlFuego(ServerPlayer player) {
        Sesion sesion = sesion(player);
        if (++sesion.juntoAlFuego >= SEGUNDOS_JUNTO_AL_FUEGO) {
            sesion.juntoAlFuego = 0;
            acto(player, Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, "enciende_una_fogata_y_se_queda_cerca");
        }
    }

    /** Un conjuro suyo alcanzó a un enemigo. Si estaba en peligro, lo usó bien. */
    public static void conjuroAcerto(ServerPlayer player) {
        sesion(player).alAire = 0;
        if (Fights.recent(player) && player.getHealth() <= player.getMaxHealth() / 2) {
            acto(player, Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO);
        }
    }

    /** Un conjuro suyo se apagó sin tocar nada. Uno no importa; una y otra vez, sí. */
    public static void conjuroAlAire(ServerPlayer player) {
        Sesion sesion = sesion(player);
        if (++sesion.alAire >= LANZAMIENTOS_AL_AIRE) {
            sesion.alAire = 0;
            // Primero lo dice: herido, hoy ya no conversa.
            reproche(player, "lanza_al_aire_varias_veces");
            agravio(player, Agravio.LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ);
        }
    }

    /** Al entrar o reaparecer: cómo está el libro con él y lo que dijo hoy. */
    public static void enviar(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        CodeCinisColecciones.Entry book = libro(player);
        Confianza trust = book.confianza();
        int today = hoy(player);
        List<Frase> all = frases();
        List<String> said = new ArrayList<>();
        for (int number : book.lines().saidOn(today)) {
            Voz.porNumero(all, number).flatMap(frase -> frase.line().text()).ifPresent(said::add);
        }
        // Lo anotado de las misiones no tiene número: vive en la sesión, y se manda para que la cinta Hoy no lo borre.
        Sesion sesion = sesion(player);
        if (sesion.diaDeNotas == today) {
            said.addAll(sesion.anotadoHoy);
        }
        BookNetwork.voice(player, new BookNetwork.Voice(trust.etapa().ordinal(), trust.charla().ordinal(), trust.distante(today),
                said.subList(Math.max(0, said.size() - BookNetwork.Voice.TODAY), said.size())));
    }

    /**
     * Lo único periódico, una vez por segundo y dentro de la comprobación del jugador. Casi siempre no hace nada: compara
     * unos números guardados en la sesión. No recorre bloques ni criaturas.
     */
    public static void revisar(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        Sesion sesion = sesion(player);
        long now = player.level().getGameTime();
        int today = hoy(player);
        if (today != sesion.dia) {
            sesion.estuvoAyer = sesion.dia == today - 1;
            sesion.dia = today;
            cambioElDia(player, today);
        }
        boolean fight = Fights.recent(player);
        if (sesion.enPelea && !fight) {
            sesion.avisoEnLaPelea = false;
            Percepcion.terminoLaPelea(player, sesion.vista);
        }
        sesion.enPelea = fight;
        if (sesion.avisoDado != NUNCA && desde(now, sesion.avisoDado) >= PLAZO_DEL_AVISO) {
            juzgarAviso(player, sesion, Voz.juicioDelAviso(false, fight, sesion.vidaAlAviso, player.getHealth()));
        }
        if (!sesion.porAnotar.isEmpty() && Voz.puedeAnotar(fight, desde(now, sesion.ultimaFrase))) {
            decirNota(player, sesion, sesion.porAnotar.remove(0));
        }
        if (sesion.pendiente != null && desde(now, sesion.pendienteDesde) >= ESPERA_TRAS_ACEPTAR) {
            String key = sesion.pendiente;
            sesion.pendiente = null;
            Voz.porNombre(frases(), key).ifPresent(frase -> decir(player, libro(player), sesion, frase, Gesto.NINGUNO, false));
        }
        if (!sesion.cola.isEmpty()) {
            for (Iterator<EnEspera> each = sesion.cola.iterator(); each.hasNext();) {
                EnEspera pending = each.next();
                if (now >= pending.vence || now < pending.vence - 61 * 20L) {
                    each.remove();
                    juzgar(player, pending);
                }
            }
        }
        Percepcion.revisar(player, sesion.vista, now);
    }

    /**
     * Cierra un aviso con lo que {@link Voz#juicioDelAviso} concluyó. Pelear y recibir golpes no cuenta como ignorarlo:
     * ese aviso queda sin juzgar, y la cuenta de ignorados no sube ni se borra.
     */
    private static void juzgarAviso(ServerPlayer player, Sesion sesion, Juicio juicio) {
        sesion.avisoDado = NUNCA;
        Confianza trust = libro(player).confianza();
        switch (juicio) {
            case ESCUCHADO -> {
                trust.escucharAviso();
                guardar(player);
                acto(player, Acto.ESCUCHAR_UN_AVISO);
            }
            case IGNORADO -> {
                if (trust.ignorarAviso() >= AVISOS_IGNORADOS) {
                    trust.escucharAviso();
                    agravio(player, Agravio.IGNORAR_TRES_AVISOS);
                } else {
                    guardar(player);
                }
            }
            case SIN_JUZGAR -> {
            }
        }
    }

    /**
     * El jugador murió. Si había un aviso sin juzgar, lo ignoró: morir no es hacer caso. La pelea se da por terminada sin
     * que cuente como huida ni como victoria.
     */
    public static void murio(ServerPlayer player) {
        Sesion sesion = SESIONES.get(player.getUUID());
        if (sesion == null) {
            return;
        }
        sesion.enPelea = false;
        sesion.avisoEnLaPelea = false;
        sesion.vista.vencio = false;
        sesion.vista.zombiPorPoco = false;
        sesion.vista.mato = false;
        sesion.vista.quedoConPocaVida = false;
        if (sesion.avisoDado != NUNCA) {
            juzgarAviso(player, sesion, Voz.juicioDelAviso(true, true, sesion.vidaAlAviso, 0));
        }
    }

    /**
     * Una vez por día de juego: los ejes se acercan a cero, la índole se revisa y la confianza puede dar su paso. Lo llama
     * {@link #revisar}; las pruebas dentro del juego lo llaman con un día adelantado, para no mover la hora del mundo.
     */
    public static void cambioElDia(ServerPlayer player, int today) {
        CodeCinisColecciones.Entry book = libro(player);
        Confianza trust = book.confianza();
        trust.empezar(today);
        if (!trust.cambioElDia(today)) {
            return;
        }
        for (Axis axis : Axis.values()) {
            book.addToAxis(axis, -Integer.signum(book.axis(axis)));
        }
        Nature actual = Nature.values()[trust.indole()];
        Nature nueva = Indole.dominante(ejes(book), actual, today, trust.diaDeIndole());
        if (nueva != actual) {
            trust.setIndole(nueva.ordinal(), today);
        }
        if (trust.acepto()) {
            trust.alcanzarEdad(player.getCapability(PlayerDataEvents.DATA).map(data -> data.tier()).orElse(0));
        }
        guardar(player);
        if (!book.tornPages().isEmpty()) {
            // Amaneció con páginas arrancadas y sin restaurar: cuenta como de ayer, y hoy la etapa no avanza.
            agravio(player, Agravio.NO_RESTAURAR_LO_ARRANCADO, trust.acepto() ? today : today - 1);
        }
        // Lo que quedó de ayer mientras desconfía: preguntas sin contestar, que ya no se pueden contestar, y el libro
        // cerrado el día entero. Se anota antes de dar el paso, pero se dice solo si hoy no avanzó de etapa.
        boolean desconfiaba = !trust.acepto();
        int calladas = desconfiaba ? trust.callar() : 0;
        Sesion sesion = sesion(player);
        boolean sinAbrir = desconfiaba && trust.sinAbrirAyer(today, sesion.abierto) && sesion.estuvoAyer;
        if (trust.avanzar(today)) {
            avanzo(player);
            return;
        }
        if (calladas > 0) {
            recelo(player, false, "no_le_contesta");
        } else if (sinAbrir) {
            recelo(player, false, "pasa_un_dia_entero_sin_abrirlo");
        }
        enviar(player);
    }

    /**
     * Lo que el libro dice del gesto de un animal: la versión seca hasta que acepta a su portador; después, la de
     * confianza. Vacío si ese texto no existe: entonces el libro calla.
     *
     * @param gesto el nombre del gesto en los datos, sin la versión: {@code gesto_grune}, {@code gesto_rodeo}…
     */
    public static String gestoDeAnimal(ServerPlayer player, String gesto) {
        return Voz.nota(Definitions.LINES.all(), gesto + (libro(player).confianza().acepto() ? "_confianza" : "_seco")).orElse("");
    }

    private static int[] ejes(CodeCinisColecciones.Entry book) {
        int[] axes = new int[Axis.values().length];
        for (Axis axis : Axis.values()) {
            axes[axis.ordinal()] = book.axis(axis);
        }
        return axes;
    }
}
