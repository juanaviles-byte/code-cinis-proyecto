package com.codecinis.core;

import java.nio.ByteBuffer;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * Cómo el libro aprende a confiar ({@code code-cinis-confianza.md}). Antes de ser Mentor pasa por cuatro etapas. Cada paso
 * pide tres actos distintos y al menos un día de juego: los días solos no bastan y repetir el mismo acto no cuenta.
 * Tratarlo mal no baja nada: la etapa se queda donde está hasta pasado el día siguiente. Después de aceptar no se vuelve atrás.
 *
 * <p>No hay número de confianza: solo la etapa, los actos de esta etapa y cuánto se usó cada camino. Aquí van también lo
 * poco que la mente del libro necesita recordar entre sesiones: su índole, su edad, cuánto conversa, qué preguntas hizo y
 * cuáles le contestaron, y lo que hace cierto a cada final. Son bits y días: ningún texto. Ocupa {@value #BYTES} bytes y
 * solo cambia cuando ocurre algo, nunca por tick.
 */
public final class Confianza {
    public static final int BYTES = 44;
    /** Lo que ocupaba hasta el 26-12-2026, sin las preguntas ni los finales. Se sigue leyendo: lo nuevo parte en cero. */
    public static final int BYTES_ANTES = 36;
    /** Guardado en el lugar del final cuando el libro aceptó sin que ninguna de las cuatro frases fuera cierta. */
    private static final int SIN_FINAL = 5;
    /** Las preguntas se recuerdan con un bit cada una, por su {@code order}: de 1 a 8. */
    public static final int PREGUNTAS = 8;
    public static final int ACTOS_POR_ETAPA = 3;
    /** Días de juego desde el primero para que el libro acepte «a quien tardó mucho». Decidido sin la persona. */
    public static final int DIAS_TARDO = 10;
    private static final int SIN_DIA = -1;

    public enum Etapa implements StringRepresentable {
        CERRADO, ATENTO, A_REGANADIENTES, ACEPTA;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Camino {
        CUIDADO, VALOR, PALABRA
    }

    /** Lo que acerca. Son nueve, tres por camino. El orden se guarda: lo nuevo va al final. */
    public enum Acto {
        RESTAURAR_UNA_PAGINA(Camino.CUIDADO),
        DESCANSAR_JUNTO_A_UNA_FOGATA(Camino.CUIDADO),
        NO_DEJAR_ATRAS_A_UN_ANIMAL(Camino.CUIDADO),
        VENCER_ALGO_QUE_PODIA_MATARTE(Camino.VALOR),
        SALIR_VIVO_DE_UNA_CUEVA(Camino.VALOR),
        USAR_BIEN_UN_HECHIZO_EN_PELIGRO(Camino.VALOR),
        CONTESTARLE_CUANDO_PREGUNTA(Camino.PALABRA),
        VOLVER_A_DONDE_DIJISTE(Camino.PALABRA),
        ESCUCHAR_UN_AVISO(Camino.PALABRA);

        public final Camino camino;

        Acto(Camino camino) {
            this.camino = camino;
        }
    }

    /** Lo que aleja. No resta nada: detiene el avance por ese día. */
    public enum Agravio {
        NO_RESTAURAR_LO_ARRANCADO(Camino.CUIDADO),
        GUARDARLO_EN_UN_COFRE(Camino.CUIDADO),
        MATAR_ANIMALES_SIN_NECESIDAD(Camino.CUIDADO),
        LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ(Camino.VALOR),
        IGNORAR_TRES_AVISOS(Camino.PALABRA);

        public final Camino camino;

        Agravio(Camino camino) {
            this.camino = camino;
        }
    }

    /** Cómo te acepta: por el camino más usado, o de otra manera a quien tardó mucho. */
    public enum Final implements StringRepresentable {
        CUIDADO, VALOR, PALABRA, TARDO;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Cosas que el jugador hizo alguna vez mientras el libro desconfiaba. No acercan ni alejan: sirven para saber si la
     * frase de un final es cierta. Se guardan con un bit cada una: lo nuevo va al final.
     */
    public enum Hecho {
        RESTAURO_UNA_PAGINA, VENCIO_A_UN_ENEMIGO
    }

    /** Cuánto conversa, elegido en la Contratapa. Parte en Normal. */
    public enum Charla {
        CALLADO, NORMAL, CONVERSADOR
    }

    private Etapa etapa = Etapa.CERRADO;
    private int primerDia = SIN_DIA;
    private int diaDeEtapa;
    private int actos;
    private final byte[] usos = new byte[Camino.values().length];
    private Camino ultimoCamino = Camino.CUIDADO;
    private int diaHerido = SIN_DIA;
    private int finalElegido;
    /** Momentos que solo pasan una vez («la primera noche»): un bit cada uno. Lo usa la mente. */
    private int unaVez;
    private Charla charla = Charla.NORMAL;
    private byte indole;
    private int diaDeIndole = SIN_DIA;
    private byte edad;
    private byte avisosIgnorados;
    private int ultimoDia = SIN_DIA;
    /** Preguntas que el libro hizo, las que le contestaron y las que quedaron en silencio: un bit por pregunta. */
    private int preguntadas;
    private int contestadas;
    private int calladas;
    /** Un bit por {@link Hecho}. */
    private int hechos;
    /** Último día en que su portador lo abrió, o en que amaneció abierto. */
    private int diaAbierto = SIN_DIA;

    public Etapa etapa() {
        return etapa;
    }

    public boolean acepto() {
        return etapa == Etapa.ACEPTA;
    }

    /** La primera vez que el libro está con su portador: desde ese día se cuenta. */
    public void empezar(int hoy) {
        if (primerDia == SIN_DIA) {
            primerDia = hoy;
            diaDeEtapa = hoy;
            diaAbierto = hoy;
        }
    }

    /**
     * Anota algo que acerca. Devuelve verdadero si contó: es decir, si en esta etapa todavía no se había hecho. Repetirlo
     * no suma nada. Después de aceptar ya no hay nada que ganar.
     */
    public boolean acto(Acto acto, int hoy) {
        empezar(hoy);
        int bit = 1 << acto.ordinal();
        if (acepto()) {
            return false;
        }
        // Lo que hace cierto a un final se anota aunque el acto ya no cuente en esta etapa.
        if (acto == Acto.RESTAURAR_UNA_PAGINA) {
            anotar(Hecho.RESTAURO_UNA_PAGINA);
        } else if (acto == Acto.VENCER_ALGO_QUE_PODIA_MATARTE) {
            anotar(Hecho.VENCIO_A_UN_ENEMIGO);
        }
        if ((actos & bit) != 0) {
            return false;
        }
        actos |= bit;
        int camino = acto.camino.ordinal();
        usos[camino] = (byte) Math.min(Byte.MAX_VALUE, usos[camino] + 1);
        ultimoCamino = acto.camino;
        return true;
    }

    public int actosDeEstaEtapa() {
        return Integer.bitCount(actos);
    }

    /**
     * Pasa a la etapa siguiente si ya puede: tres actos distintos, al menos un día de juego en esta etapa y sin haberlo
     * tratado mal hoy ni ayer. Como mucho una etapa por día. Devuelve verdadero si avanzó.
     */
    public boolean avanzar(int hoy) {
        empezar(hoy);
        if (acepto() || actosDeEstaEtapa() < ACTOS_POR_ETAPA || hoy <= diaDeEtapa
                || diaHerido != SIN_DIA && hoy <= diaHerido + 1) {
            return false;
        }
        etapa = Etapa.values()[etapa.ordinal() + 1];
        diaDeEtapa = hoy;
        actos = 0;
        if (acepto()) {
            Final como = elegirFinal(hoy);
            finalElegido = como == null ? SIN_FINAL : como.ordinal() + 1;
        }
        return true;
    }

    /**
     * Lo trataron mal. Nunca castiga: no pierde nada de lo hecho. La etapa se queda donde está ese día y el siguiente, así
     * que cada vez cuesta a lo más un día; y ese día el libro anda distante.
     */
    public void agravio(Agravio agravio, int hoy) {
        empezar(hoy);
        diaHerido = Math.max(diaHerido, hoy);
    }

    /** Herido hoy: flota más lejos y calla, pero los conjuros funcionan igual. */
    public boolean distante(int hoy) {
        return diaHerido != SIN_DIA && hoy <= diaHerido;
    }

    /**
     * Cada final sale solo si su frase es cierta (decisión del 26-12-2026). A quien tardó mucho le toca el suyo. Si no, el
     * del camino más usado; si su frase no es cierta, el del camino siguiente más usado que sí la cumpla. Nulo si ninguno
     * la cumple: entonces el libro se abre solo y dice la frase de Mentor, sin otra antes.
     */
    private Final elegirFinal(int hoy) {
        if (hoy - primerDia >= DIAS_TARDO) {
            return Final.TARDO;
        }
        for (Camino camino : caminosPorUso()) {
            if (usos[camino.ordinal()] > 0 && cierto(camino)) {
                return Final.values()[camino.ordinal()];
            }
        }
        return null;
    }

    /** Los caminos, del más usado al menos. Si dos empatan, va primero el del último acto que contó; si no, en su orden. */
    public Camino[] caminosPorUso() {
        Camino[] orden = Camino.values();
        java.util.Arrays.sort(orden, java.util.Comparator.<Camino>comparingInt(camino -> -usos[camino.ordinal()])
                .thenComparingInt(camino -> camino == ultimoCamino ? 0 : 1).thenComparingInt(Camino::ordinal));
        return orden;
    }

    /**
     * Si la frase del final de ese camino sería cierta. Cuidado: restauró una página. Valor: venció a un enemigo.
     * Palabra: el libro le hizo preguntas y contestó todas.
     */
    public boolean cierto(Camino camino) {
        return switch (camino) {
            case CUIDADO -> hizo(Hecho.RESTAURO_UNA_PAGINA);
            case VALOR -> hizo(Hecho.VENCIO_A_UN_ENEMIGO);
            case PALABRA -> preguntadas != 0 && contestadas == preguntadas;
        };
    }

    /** Cómo lo aceptó. Nulo si todavía no, o si lo aceptó sin que ninguna de las cuatro frases fuera cierta. */
    public Final comoAcepto() {
        return finalElegido == 0 || finalElegido == SIN_FINAL ? null : Final.values()[finalElegido - 1];
    }

    public boolean hizo(Hecho hecho) {
        return (hechos & 1 << hecho.ordinal()) != 0;
    }

    /** Anota algo que hizo, mientras el libro todavía desconfía. Verdadero si es la primera vez. */
    public boolean anotar(Hecho hecho) {
        int bit = 1 << hecho.ordinal();
        if (acepto() || (hechos & bit) != 0) {
            return false;
        }
        hechos |= bit;
        return true;
    }

    private static int bitDePregunta(int order) {
        return order >= 1 && order <= PREGUNTAS ? 1 << order - 1 : 0;
    }

    /** El libro hizo esa pregunta (por su {@code order}, de 1 a 8). Queda abierta hasta que la contesten o cambie el día. */
    public void preguntar(int order) {
        preguntadas |= bitDePregunta(order);
    }

    /** Verdadero si esa pregunta está hecha y todavía se puede contestar. */
    public boolean abierta(int order) {
        return (abiertas() & bitDePregunta(order)) != 0;
    }

    /** Las preguntas hechas que nadie contestó ni quedaron en silencio: un bit cada una, el 0 para la de order 1. */
    public int abiertas() {
        return preguntadas & ~contestadas & ~calladas;
    }

    /** Contesta una pregunta abierta. Falso si no estaba abierta: no se contesta dos veces, ni al día siguiente. */
    public boolean contestar(int order) {
        if (!abierta(order)) {
            return false;
        }
        contestadas |= bitDePregunta(order);
        return true;
    }

    /** Verdadero si ya contestó alguna pregunta. */
    public boolean contestoAlguna() {
        return contestadas != 0;
    }

    /**
     * Cambió el día con preguntas sin contestar: quedan en silencio, y el libro lo apunta. Devuelve cuántas eran. Ya no se
     * pueden contestar.
     */
    public int callar() {
        int abiertas = abiertas();
        calladas |= abiertas;
        return Integer.bitCount(abiertas);
    }

    /** Su portador lo abrió hoy. */
    public void abrir(int hoy) {
        empezar(hoy);
        diaAbierto = Math.max(diaAbierto, hoy);
    }

    /**
     * Al cambiar el día: verdadero si ayer pasó entero sin que lo abriera. Si amanece abierto, hoy ya cuenta como abierto.
     */
    public boolean sinAbrirAyer(int hoy, boolean abiertoAhora) {
        boolean entero = diaAbierto != SIN_DIA && hoy - diaAbierto >= 2;
        if (abiertoAhora) {
            diaAbierto = Math.max(diaAbierto, hoy);
        }
        return entero;
    }

    public int usos(Camino camino) {
        return usos[camino.ordinal()];
    }

    /** Verdadero si ese momento único (0 a 31) ya quedó marcado. No lo marca. */
    public boolean yaPaso(int momento) {
        return (unaVez & 1 << momento) != 0;
    }

    /**
     * Marca ese momento único (0 a 31). Verdadero la primera vez; desde entonces, falso. La mente lo llama solo cuando
     * la frase de ese momento de verdad se dijo: si no, queda para la próxima ocasión.
     */
    public boolean primeraVez(int momento) {
        int bit = 1 << momento;
        boolean nueva = (unaVez & bit) == 0;
        unaVez |= bit;
        return nueva;
    }

    public Charla charla() {
        return charla;
    }

    public void setCharla(int nivel) {
        charla = Charla.values()[Math.max(0, Math.min(Charla.values().length - 1, nivel))];
    }

    /** Índole dominante, por su número de orden. Parte en la primera: el libro nace con buen corazón. */
    public int indole() {
        return indole;
    }

    public int diaDeIndole() {
        return diaDeIndole;
    }

    public void setIndole(int numero, int hoy) {
        indole = (byte) Math.max(0, Math.min(7, numero));
        diaDeIndole = hoy;
    }

    /** Edad más alta alcanzada (0 Mentor a 4 Igual). No retrocede. */
    public int edad() {
        return edad;
    }

    public void alcanzarEdad(int numero) {
        edad = (byte) Math.max(edad, Math.min(4, numero));
    }

    /** Suma un aviso ignorado y devuelve cuántos van seguidos. */
    public int ignorarAviso() {
        avisosIgnorados = (byte) Math.min(Byte.MAX_VALUE, avisosIgnorados + 1);
        return avisosIgnorados;
    }

    public void escucharAviso() {
        avisosIgnorados = 0;
    }

    /** Verdadero una sola vez por día de juego: para lo que el libro revisa al cambiar el día. */
    public boolean cambioElDia(int hoy) {
        if (hoy == ultimoDia) {
            return false;
        }
        ultimoDia = hoy;
        return true;
    }

    public byte[] save() {
        ByteBuffer out = ByteBuffer.allocate(BYTES);
        out.put((byte) etapa.ordinal()).putInt(primerDia).putInt(diaDeEtapa).putShort((short) actos).put(usos)
                .put((byte) ultimoCamino.ordinal()).putInt(diaHerido).put((byte) finalElegido).putInt(unaVez)
                .put((byte) charla.ordinal()).put(indole).putInt(diaDeIndole).put(edad).put(avisosIgnorados).putInt(ultimoDia)
                .put((byte) preguntadas).put((byte) contestadas).put((byte) calladas).put((byte) hechos).putInt(diaAbierto);
        return out.array();
    }

    /**
     * Lo guardado; con datos de otro tamaño o dañados, empieza de nuevo: Cerrado, sin castigo. Lo guardado antes de las
     * preguntas y los finales ({@value #BYTES_ANTES} bytes) se lee igual, y lo nuevo parte en cero.
     */
    public static Confianza load(byte[] saved) {
        Confianza trust = new Confianza();
        if (saved.length != BYTES && saved.length != BYTES_ANTES) {
            return trust;
        }
        ByteBuffer in = ByteBuffer.wrap(saved);
        trust.etapa = Etapa.values()[clamp(in.get(), Etapa.values().length)];
        trust.primerDia = in.getInt();
        trust.diaDeEtapa = in.getInt();
        trust.actos = in.getShort() & (1 << Acto.values().length) - 1;
        in.get(trust.usos);
        for (int i = 0; i < trust.usos.length; i++) {
            trust.usos[i] = (byte) Math.max(0, trust.usos[i]);
        }
        trust.ultimoCamino = Camino.values()[clamp(in.get(), Camino.values().length)];
        trust.diaHerido = in.getInt();
        trust.finalElegido = clamp(in.get(), SIN_FINAL + 1);
        trust.unaVez = in.getInt();
        trust.charla = Charla.values()[clamp(in.get(), Charla.values().length)];
        trust.indole = (byte) clamp(in.get(), 8);
        trust.diaDeIndole = in.getInt();
        trust.edad = (byte) clamp(in.get(), 5);
        trust.avisosIgnorados = (byte) Math.max(0, in.get());
        trust.ultimoDia = in.getInt();
        if (in.hasRemaining()) {
            trust.preguntadas = in.get() & 0xFF;
            trust.contestadas = in.get() & trust.preguntadas;
            trust.calladas = in.get() & trust.preguntadas & ~trust.contestadas;
            trust.hechos = in.get() & (1 << Hecho.values().length) - 1;
            trust.diaAbierto = in.getInt();
        }
        if (trust.acepto() && trust.finalElegido == 0) {
            trust.finalElegido = 1;
        }
        return trust;
    }

    private static int clamp(int value, int count) {
        return Math.max(0, Math.min(count - 1, value));
    }
}
