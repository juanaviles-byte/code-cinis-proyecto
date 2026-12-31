package com.codecinis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.core.Confianza.Acto;
import com.codecinis.core.Confianza.Agravio;
import com.codecinis.core.Confianza.Camino;
import com.codecinis.core.Confianza.Etapa;
import com.codecinis.core.Confianza.Final;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Las reglas de {@code code-cinis-confianza.md}: avance mixto, tres caminos y nunca castiga. */
class ConfianzaTest {
    private static final List<Acto> CUIDADO = List.of(Acto.RESTAURAR_UNA_PAGINA, Acto.DESCANSAR_JUNTO_A_UNA_FOGATA,
            Acto.NO_DEJAR_ATRAS_A_UN_ANIMAL);
    private static final List<Acto> VALOR = List.of(Acto.VENCER_ALGO_QUE_PODIA_MATARTE, Acto.SALIR_VIVO_DE_UNA_CUEVA,
            Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO);
    private static final List<Acto> PALABRA = List.of(Acto.CONTESTARLE_CUANDO_PREGUNTA, Acto.VOLVER_A_DONDE_DIJISTE,
            Acto.ESCUCHAR_UN_AVISO);

    /** Una partida: cada día hace esos actos y deja que el libro dé su paso, como hace el juego al cambiar el día. */
    private static Confianza jugar(int dias, List<Acto> cadaDia) {
        return seguir(new Confianza(), dias, cadaDia);
    }

    private static Confianza seguir(Confianza trust, int dias, List<Acto> cadaDia) {
        for (int dia = 0; dia < dias; dia++) {
            trust.avanzar(dia);
            for (Acto acto : cadaDia) {
                trust.acto(acto, dia);
                trust.avanzar(dia);
            }
        }
        return trust;
    }

    @Test
    void quienSoloEsperaNoAvanza() {
        Confianza trust = jugar(200, List.of());
        assertEquals(Etapa.CERRADO, trust.etapa());
        assertNull(trust.comoAcepto());
    }

    @Test
    void cadaPasoPideTresActosDistintosYUnDia() {
        Confianza trust = new Confianza();
        trust.empezar(4);
        assertTrue(trust.acto(Acto.RESTAURAR_UNA_PAGINA, 4));
        assertTrue(trust.acto(Acto.SALIR_VIVO_DE_UNA_CUEVA, 4));
        assertFalse(trust.avanzar(9), "Con dos actos no basta, aunque pasen los días");
        assertTrue(trust.acto(Acto.ESCUCHAR_UN_AVISO, 4));
        assertFalse(trust.avanzar(4), "Los tres actos el mismo día no bastan: falta un día de juego");
        assertEquals(Etapa.CERRADO, trust.etapa());
        assertTrue(trust.avanzar(5));
        assertEquals(Etapa.ATENTO, trust.etapa());
        assertEquals(0, trust.actosDeEstaEtapa(), "Cada etapa pide sus propios tres actos");
    }

    @Test
    void repetirElMismoActoNoCuenta() {
        Confianza trust = new Confianza();
        for (int dia = 0; dia < 50; dia++) {
            for (int vez = 0; vez < 50; vez++) {
                trust.acto(Acto.RESTAURAR_UNA_PAGINA, dia);
            }
            trust.avanzar(dia);
        }
        assertEquals(Etapa.CERRADO, trust.etapa(), "Cincuenta veces lo mismo no es mejor que tres cosas distintas");
        assertEquals(1, trust.actosDeEstaEtapa());
        assertEquals(1, trust.usos(Camino.CUIDADO));
    }

    @Test
    void enElMejorCasoTardaTresDias() {
        Confianza trust = new Confianza();
        int dia = 0;
        trust.empezar(dia);
        while (!trust.acepto() && dia < 20) {
            for (Acto acto : Acto.values()) {
                trust.acto(acto, dia);
                trust.avanzar(dia);
            }
            if (!trust.acepto()) {
                dia++;
                trust.avanzar(dia);
            }
        }
        assertEquals(3, dia, "Una etapa por día de juego como máximo");
        assertEquals(Etapa.ACEPTA, trust.etapa());
    }

    @Test
    void tratarloMalNoQuitaNadaSoloDetieneElDia() {
        Confianza trust = new Confianza();
        trust.empezar(0);
        CUIDADO.forEach(acto -> trust.acto(acto, 0));
        trust.agravio(Agravio.GUARDARLO_EN_UN_COFRE, 1);
        assertFalse(trust.avanzar(1), "Hoy lo trataron mal: la etapa se queda donde está");
        assertEquals(Etapa.CERRADO, trust.etapa());
        assertEquals(3, trust.actosDeEstaEtapa(), "Nunca castiga: lo hecho no se pierde");
        assertTrue(trust.distante(1));
        assertFalse(trust.avanzar(2), "Tratarlo mal cuesta un día: el paso que tocaba al amanecer no se da");
        assertFalse(trust.distante(2), "Pero solo anda distante el día en que lo hirieron");
        assertTrue(trust.avanzar(3), "Nunca se vuelve imposible: después sigue");
        for (int dia = 0; dia < 300; dia++) {
            trust.agravio(Agravio.MATAR_ANIMALES_SIN_NECESIDAD, 3);
        }
        assertEquals(Etapa.ATENTO, trust.etapa(), "Por mal que lo traten, no retrocede");
    }

    @Test
    void despuesDeAceptarNoSeVuelveAtras() {
        Confianza trust = jugar(6, CUIDADO);
        assertTrue(trust.acepto());
        trust.agravio(Agravio.NO_RESTAURAR_LO_ARRANCADO, 8);
        assertTrue(trust.acepto());
        assertTrue(trust.distante(8), "Si lo hieren, se aleja un tiempo");
        assertFalse(trust.distante(9));
        assertFalse(trust.acto(Acto.RESTAURAR_UNA_PAGINA, 9), "Ya aceptó: no queda nada que ganar");
    }

    @Test
    void elCaminoMasUsadoDecideComoTeAcepta() {
        assertEquals(Final.CUIDADO, jugar(5, CUIDADO).comoAcepto());
        assertEquals(Final.VALOR, jugar(5, VALOR).comoAcepto());
        Confianza habla = new Confianza();
        habla.preguntar(3);
        assertTrue(habla.contestar(3));
        assertEquals(Final.PALABRA, seguir(habla, 5, PALABRA).comoAcepto());
        Confianza lento = new Confianza();
        lento.empezar(0);
        for (int dia = 0; dia < 40; dia += 5) {
            VALOR.forEach(acto -> lento.acto(acto, 0));
            lento.avanzar(dia);
        }
        assertTrue(lento.acepto());
        assertEquals(Final.TARDO, lento.comoAcepto(), "Hay un final más para quien tardó mucho");
    }

    @Test
    void siDosCaminosEmpatanGanaElDelUltimoActo() {
        Confianza trust = new Confianza();
        trust.empezar(0);
        // Un acto de cada camino en cada etapa: empate entre los tres.
        for (int dia = 0; dia < 3; dia++) {
            trust.acto(Acto.RESTAURAR_UNA_PAGINA, dia);
            trust.acto(Acto.ESCUCHAR_UN_AVISO, dia);
            trust.acto(Acto.VENCER_ALGO_QUE_PODIA_MATARTE, dia);
            trust.avanzar(dia + 1);
        }
        assertEquals(Final.VALOR, trust.comoAcepto());
    }

    /** Decisión del 26-12-2026: cada final sale solo si su frase es cierta; si no, pasa al camino siguiente más usado. */
    @Test
    void cadaFinalSaleSoloSiSuFraseEsCierta() {
        // Palabra es el camino más usado, pero el libro nunca le preguntó nada: pasa al siguiente que sí se cumple.
        Confianza trust = new Confianza();
        trust.empezar(0);
        for (int dia = 0; dia < 3; dia++) {
            trust.acto(Acto.ESCUCHAR_UN_AVISO, dia);
            trust.acto(Acto.VOLVER_A_DONDE_DIJISTE, dia);
            trust.acto(dia == 0 ? Acto.RESTAURAR_UNA_PAGINA : Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, dia);
            trust.avanzar(dia + 1);
        }
        assertTrue(trust.acepto());
        assertEquals(Camino.PALABRA, trust.caminosPorUso()[0]);
        assertFalse(trust.cierto(Camino.PALABRA));
        assertEquals(Final.CUIDADO, trust.comoAcepto(), "Restauró una página: el final de Cuidado es cierto");

        // Le preguntó dos veces y contestó una: no «contestó siempre».
        Confianza media = new Confianza();
        media.preguntar(1);
        media.preguntar(2);
        assertTrue(media.contestar(1));
        assertEquals(1, media.callar(), "Al cambiar el día, la otra queda en silencio");
        assertFalse(media.contestar(2), "Y ya no se puede contestar");
        assertFalse(media.contestar(1), "Ni contestar dos veces la misma");
        assertFalse(media.contestar(7), "Ni una que no hizo");
        assertFalse(media.cierto(Camino.PALABRA));
        assertTrue(seguir(media, 5, PALABRA).acepto());
        assertNull(media.comoAcepto(), "Ninguna frase es cierta: se abre solo y dice la de Mentor, sin otra antes");

        // Cuidar sin haber restaurado nunca una página, y sin haber vencido a nadie: tampoco hay final.
        Confianza cuida = new Confianza();
        cuida.empezar(0);
        for (int dia = 0; dia < 3; dia++) {
            cuida.acto(Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, dia);
            cuida.acto(Acto.NO_DEJAR_ATRAS_A_UN_ANIMAL, dia);
            cuida.acto(Acto.SALIR_VIVO_DE_UNA_CUEVA, dia);
            cuida.avanzar(dia + 1);
        }
        assertTrue(cuida.acepto());
        assertNull(cuida.comoAcepto());
        assertFalse(cuida.anotar(Confianza.Hecho.RESTAURO_UNA_PAGINA), "Después de aceptar ya no se anota nada");

        // Vencer a un enemigo se anota aunque el acto ya no cuente en la etapa.
        Confianza valiente = new Confianza();
        assertTrue(valiente.anotar(Confianza.Hecho.VENCIO_A_UN_ENEMIGO));
        assertFalse(valiente.anotar(Confianza.Hecho.VENCIO_A_UN_ENEMIGO), "Solo la primera vez es nueva");
        assertTrue(valiente.cierto(Camino.VALOR));
        assertFalse(valiente.cierto(Camino.CUIDADO));
    }

    @Test
    void unDiaEnteroSinAbrirlo() {
        Confianza trust = new Confianza();
        trust.empezar(3);
        assertFalse(trust.sinAbrirAyer(4, false), "El día en que llegó cuenta como abierto");
        assertTrue(trust.sinAbrirAyer(5, false), "El día 4 pasó entero sin abrirlo");
        trust.abrir(5);
        assertFalse(trust.sinAbrirAyer(6, true), "Lo abrió ayer");
        assertFalse(trust.sinAbrirAyer(7, false), "Amaneció abierto el día 6: ese día cuenta como abierto");
        assertTrue(trust.sinAbrirAyer(8, false));
    }

    /** Un mundo guardado antes de las preguntas y los finales no pierde nada: lo nuevo parte en cero. */
    @Test
    void loGuardadoAntesDeLasPreguntasSeLeeIgual() {
        Confianza trust = jugar(2, VALOR);
        trust.setCharla(0);
        trust.setIndole(3, 1);
        byte[] antes = Arrays.copyOf(trust.save(), Confianza.BYTES_ANTES);
        Confianza loaded = Confianza.load(antes);
        assertEquals(Etapa.ATENTO, loaded.etapa());
        assertEquals(Confianza.Charla.CALLADO, loaded.charla());
        assertEquals(3, loaded.indole());
        assertEquals(trust.usos(Camino.VALOR), loaded.usos(Camino.VALOR));
        assertEquals(0, loaded.abiertas());
        assertFalse(loaded.hizo(Confianza.Hecho.VENCIO_A_UN_ENEMIGO));
        assertFalse(loaded.sinAbrirAyer(50, false), "Sin día de apertura guardado, no reprocha nada");
        assertEquals(Confianza.BYTES, loaded.save().length, "Desde ahora se guarda completo");
        // Quien ya había sido aceptado por un camino lo sigue siendo.
        Confianza aceptado = Confianza.load(Arrays.copyOf(jugar(5, VALOR).save(), Confianza.BYTES_ANTES));
        assertTrue(aceptado.acepto());
        assertEquals(Final.VALOR, aceptado.comoAcepto());
    }

    /** Las tres partidas de cinco días de la sección 6: deben leerse como tres relaciones distintas. */
    @Test
    void tresPartidasDeCincoDiasSonTresRelaciones() {
        Confianza cuida = jugar(5, CUIDADO);
        Confianza valiente = jugar(5, VALOR);
        Confianza ignora = jugar(5, List.of());
        ignora.agravio(Agravio.IGNORAR_TRES_AVISOS, 2);
        ignora.agravio(Agravio.LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ, 4);
        System.out.println("Quien lo cuida: " + cuida.etapa() + ", " + cuida.comoAcepto());
        System.out.println("Quien es valiente: " + valiente.etapa() + ", " + valiente.comoAcepto());
        System.out.println("Quien lo ignora: " + ignora.etapa() + ", " + ignora.comoAcepto());
        assertEquals(Final.CUIDADO, cuida.comoAcepto());
        assertEquals(Final.VALOR, valiente.comoAcepto());
        assertEquals(Etapa.CERRADO, ignora.etapa());
        assertNull(ignora.comoAcepto());
    }

    @Test
    void guardarYLeerNoCambiaNada() {
        Confianza trust = jugar(2, VALOR);
        trust.acto(Acto.ESCUCHAR_UN_AVISO, 1);
        trust.agravio(Agravio.GUARDARLO_EN_UN_COFRE, 1);
        trust.setCharla(2);
        trust.setIndole(5, 1);
        assertTrue(trust.primeraVez(3));
        trust.preguntar(1);
        trust.preguntar(2);
        trust.preguntar(5);
        assertTrue(trust.contestar(2));
        trust.abrir(1);
        byte[] saved = trust.save();
        assertEquals(Confianza.BYTES, saved.length);
        Confianza loaded = Confianza.load(saved);
        assertTrue(Arrays.equals(saved, loaded.save()));
        assertEquals(Etapa.ATENTO, loaded.etapa());
        assertEquals(Confianza.Charla.CONVERSADOR, loaded.charla());
        assertEquals(5, loaded.indole());
        assertFalse(loaded.primeraVez(3), "Lo que pasa una sola vez no vuelve a pasar al cargar");
        assertFalse(loaded.yaPaso(4), "Preguntar si ya pasó no lo gasta");
        assertFalse(loaded.yaPaso(4), "Una «primera vez» sigue disponible mientras su frase no se haya dicho");
        assertTrue(loaded.primeraVez(4));
        assertTrue(loaded.yaPaso(4), "Se gasta solo al marcarla");
        assertTrue(loaded.distante(1));
        assertTrue(loaded.abierta(1) && loaded.abierta(5), "Las preguntas hechas siguen abiertas");
        assertFalse(loaded.abierta(2), "La contestada, no");
        assertTrue(loaded.contestoAlguna());
        assertTrue(loaded.hizo(Confianza.Hecho.VENCIO_A_UN_ENEMIGO), "Lo que hace cierto a un final se guarda");
        assertEquals(2, loaded.callar());
    }

    @Test
    void unosDatosDanadosEmpiezanDeNuevoSinCastigo() {
        assertEquals(Etapa.CERRADO, Confianza.load(new byte[5]).etapa());
        byte[] basura = new byte[Confianza.BYTES];
        Arrays.fill(basura, (byte) -1);
        Confianza loaded = Confianza.load(basura);
        assertEquals(Etapa.CERRADO, loaded.etapa());
        assertEquals(Confianza.Charla.CALLADO, loaded.charla());
        assertEquals(Confianza.BYTES, loaded.save().length);
    }

    @Test
    void laConfianzaSeGuardaConElJugadorYCabe() {
        CodeCinisColecciones data = new CodeCinisColecciones();
        UUID player = UUID.randomUUID();
        CodeCinisColecciones.Entry entry = data.of(player);
        int before = entry.bytes();
        CUIDADO.forEach(acto -> entry.confianza().acto(acto, 0));
        entry.confianza().avanzar(1);
        int after = entry.bytes();
        System.out.println("La confianza ocupa " + (after - before) + " bytes en las colecciones");
        assertTrue(after - before < 64, "Ocupa " + (after - before));
        CodeCinisColecciones loaded = CodeCinisColecciones.load(data.save(new net.minecraft.nbt.CompoundTag()));
        assertEquals(Etapa.ATENTO, loaded.of(player).confianza().etapa());
        CodeCinisColecciones.Entry full = new CodeCinisColecciones().of(UUID.randomUUID());
        full.fillForTest();
        assertTrue(full.bytes() < CodeCinisColecciones.MAX_BYTES_PER_PLAYER / 2, "Llenas ocupan " + full.bytes());
    }
}
