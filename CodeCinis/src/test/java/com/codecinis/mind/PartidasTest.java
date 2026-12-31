package com.codecinis.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codecinis.ShippedJson;
import com.codecinis.core.Axis;
import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Acto;
import com.codecinis.core.Confianza.Agravio;
import com.codecinis.core.SaidLines;
import com.codecinis.core.data.Catalog;
import com.codecinis.core.data.LinesDef.Nature;
import com.codecinis.mind.Voz.Frase;
import com.codecinis.mind.Voz.Gesto;
import com.codecinis.mind.Voz.Turno;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * La prueba que pide la bitácora para esta parte: tres partidas simuladas de diez días, para leerlas y ver si parecen tres
 * libros distintos. Usa las mismas cuentas que el servidor ({@link Voz#turno}, {@link Confianza}, {@link Indole}) y las
 * frases que trae el mod. Lo que pasa cada día lo pone un guion: no hay juego. Deja el resultado en
 * {@code build/partidas-habla.md}.
 */
class PartidasTest {
    private static final String[] GESTOS = {"", "se arrima", "se sacude", "se niega", "se abre solo", "se cierra"};
    private static final Map<Acto, String> ACTOS = Map.of(
            Acto.RESTAURAR_UNA_PAGINA, "Restaura una página arrancada.",
            Acto.DESCANSAR_JUNTO_A_UNA_FOGATA, "Descansa con él junto a una fogata.",
            Acto.NO_DEJAR_ATRAS_A_UN_ANIMAL, "No deja atrás a un animal.",
            Acto.VENCER_ALGO_QUE_PODIA_MATARTE, "Vence algo que podía matarlo.",
            Acto.SALIR_VIVO_DE_UNA_CUEVA, "Sale vivo de una cueva.",
            Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO, "Usa bien un hechizo en peligro.",
            Acto.CONTESTARLE_CUANDO_PREGUNTA, "Le contesta cuando pregunta.",
            Acto.VOLVER_A_DONDE_DIJISTE, "Vuelve a donde dijo.",
            Acto.ESCUCHAR_UN_AVISO, "Escucha un aviso.");
    private static final Map<Agravio, String> AGRAVIOS = Map.of(
            Agravio.NO_RESTAURAR_LO_ARRANCADO, "Deja una página arrancada sin restaurar.",
            Agravio.GUARDARLO_EN_UN_COFRE, "Trata de guardarlo en un cofre.",
            Agravio.MATAR_ANIMALES_SIN_NECESIDAD, "Mata un animal sin necesidad.",
            Agravio.LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ, "Lanza al aire una y otra vez.",
            Agravio.IGNORAR_TRES_AVISOS, "Ignora tres avisos seguidos.");

    private final Catalog catalog = new Catalog();
    private List<Frase> frases;
    private final Map<String, String> momentos = new HashMap<>();

    /** Una partida: el estado de un libro y lo que va escribiendo. */
    private final class Partida {
        final Confianza trust = new Confianza();
        final SaidLines said = new SaidLines();
        final int[] axes = new int[Axis.values().length];
        final int[] cadaDia = new int[Axis.values().length];
        final StringBuilder out = new StringBuilder();
        final List<String> dichas = new ArrayList<>();
        long ultimaFrase = Long.MIN_VALUE / 2;
        long ultimoGesto = Long.MIN_VALUE / 2;
        int dia = -1;
        long now;

        /** Lleva el reloj a ese día y ese minuto de los veinte que dura un día de juego. */
        Partida a(int day, int minute) {
            while (dia < day) {
                dia++;
                now = dia * 24000L;
                amanece();
            }
            now = day * 24000L + minute * 1200L;
            return this;
        }

        private void amanece() {
            out.append("\n**Día ").append(dia + 1).append("**\n\n");
            trust.empezar(dia);
            for (Axis axis : Axis.values()) {
                int i = axis.ordinal();
                axes[i] = Math.max(-100, Math.min(100, axes[i] - Integer.signum(axes[i]) + cadaDia[i]));
            }
            Nature actual = Nature.values()[trust.indole()];
            Nature nueva = Indole.dominante(axes, actual, dia, trust.diaDeIndole());
            if (nueva != actual) {
                trust.setIndole(nueva.ordinal(), dia);
                nota("Su índole cambia: de " + nombre(actual) + " a " + nombre(nueva) + ".");
            }
            if (trust.avanzar(dia)) {
                avanzo();
            }
        }

        private void avanzo() {
            if (!trust.acepto()) {
                nota("Pasa a la etapa " + etapa() + ". Gesto: " + GESTOS[Gesto.ARRIMARSE.ordinal()] + ".");
                return;
            }
            trust.alcanzarEdad(0);
            // Como el servidor: el final sale solo si su frase es cierta; después, o en su lugar, la frase de Mentor.
            Confianza.Final como = trust.comoAcepto();
            if (como == null) {
                nota("Lo acepta sin que ninguna de las cuatro frases sea cierta. Gesto: " + GESTOS[Gesto.ABRIRSE.ordinal()] + ".");
            } else {
                Frase casilla = Voz.alAceptar(frases, como).orElseThrow();
                said.say(casilla.numero(), dia);
                nota("Lo acepta, " + switch (como) {
                    case CUIDADO -> "por el camino del Cuidado";
                    case VALOR -> "por el camino del Valor";
                    case PALABRA -> "por el camino de la Palabra";
                    case TARDO -> "como a quien tardó mucho";
                } + ". Gesto: " + GESTOS[Gesto.ABRIRSE.ordinal()] + ".");
                linea("El libro se abre por primera vez.", casilla.line().text().orElseThrow());
            }
            Frase saludo = Voz.porNombre(frases, "mentor_guia_01").orElseThrow();
            said.say(saludo.numero(), dia);
            ultimaFrase = now;
            linea(como == null ? "El libro se abre por primera vez." : "Unos segundos después.", saludo.line().text().orElseThrow());
        }

        private String etapa() {
            return switch (trust.etapa()) {
                case CERRADO -> "Cerrado";
                case ATENTO -> "Atento";
                case A_REGANADIENTES -> "A regañadientes";
                case ACEPTA -> "Te acepta";
            };
        }

        private void nota(String text) {
            out.append("- *").append(text).append("*\n");
        }

        private void linea(String what, String said) {
            dichas.add(said);
            out.append("- Minuto ").append((now % 24000L) / 1200L).append(". ").append(what).append(" → «").append(said)
                    .append("»\n");
        }

        private void reaccion(String what, Turno turno) {
            String when = "- Minuto " + (now % 24000L) / 1200L + ". " + what + " → ";
            if (turno.nada()) {
                out.append(when).append("(calla)\n");
            } else if (turno.frase() == null) {
                ultimoGesto = now;
                out.append(when).append("(gesto: ").append(GESTOS[turno.gesto().ordinal()]).append(")\n");
            } else {
                said.say(turno.frase().numero(), dia);
                ultimaFrase = now;
                if (turno.frase().vacia()) {
                    ultimoGesto = now;
                    out.append(when).append("(gesto: ").append(GESTOS[turno.gesto().ordinal()]).append("; casilla vacía `")
                            .append(turno.frase().line().key().orElseThrow()).append("`)\n");
                } else {
                    linea(what, turno.frase().line().text().orElseThrow());
                }
            }
        }

        private Turno turno(boolean aviso, List<String> names) {
            return Voz.turno(frases, trust, axes, said, dia, aviso, false, false, now - ultimaFrase, now - ultimoGesto,
                    new Context(Map.of(), Set.of()), names);
        }

        /** Ocurre un momento de la lista. Con asterisco: todavía no lo percibe el juego; lo avisará otra parte. */
        Partida momento(String name) {
            return momento(name, false);
        }

        Partida aviso(String name) {
            return momento(name, true);
        }

        private Partida momento(String name, boolean aviso) {
            String text = momentos.get(name);
            assertTrue(text != null, "Momento desconocido en el guion: " + name);
            reaccion(text + (Percepcion.MOMENTOS.contains(name) ? "" : " \\*"), turno(aviso, List.of(name)));
            return this;
        }

        Partida acto(Acto acto) {
            if (trust.acto(acto, dia)) {
                if (trust.avanzar(dia)) {
                    out.append("- Minuto ").append((now % 24000L) / 1200L).append(". ").append(ACTOS.get(acto)).append('\n');
                    avanzo();
                } else {
                    reaccion(ACTOS.get(acto), turno(false, List.of()));
                }
            } else {
                out.append("- Minuto ").append((now % 24000L) / 1200L).append(". ").append(ACTOS.get(acto))
                        .append(" → (ya lo había hecho en esta etapa: no cuenta)\n");
            }
            return this;
        }

        Partida agravio(Agravio agravio) {
            trust.agravio(agravio, dia);
            ultimoGesto = now;
            out.append("- Minuto ").append((now % 24000L) / 1200L).append(". ").append(AGRAVIOS.get(agravio))
                    .append(" → (gesto: ").append(GESTOS[Gesto.NEGARSE.ordinal()]).append(")\n");
            return this;
        }

        /** Cuánto suma el guion a un eje cada día: es su manera de decir cómo vive este jugador. */
        Partida vive(Axis axis, int daily) {
            cadaDia[axis.ordinal()] = daily;
            return this;
        }
    }

    private static String nombre(Nature nature) {
        return switch (nature) {
            case GUIA -> "Guía";
            case BUFON -> "Bufón";
            case ERUDITO -> "Erudito";
            case SEVERO -> "Severo";
            case TENTADOR -> "Tentador";
            case SALVAJE -> "Salvaje";
            case MELANCOLICO -> "Melancólico";
            case TEMEROSO -> "Temeroso";
        };
    }

    /** La que cuida: restaura, descansa junto al fuego, escucha. Protege y cumple. */
    private Partida protectora() {
        Partida p = new Partida().vive(Axis.COMPASION, 8).vive(Axis.PALABRA, 6);
        // Las primeras frases, cada una en su momento: abrir el libro, la primera noche y, ya a regañadientes, la fogata.
        for (int day = 0; day < 3; day++) {
            if (day == 0) {
                p.a(day, 1).momento("abre_el_libro_por_primera_vez");
            }
            p.a(day, 2).acto(Acto.RESTAURAR_UNA_PAGINA);
            if (day == 1) {
                p.a(day, 5).momento("entra_bajo_tierra");
            }
            p.a(day, 8).acto(Acto.DESCANSAR_JUNTO_A_UNA_FOGATA);
            if (day == 2) {
                p.a(day, 9).momento("enciende_una_fogata_y_se_queda_cerca");
            }
            if (day == 0) {
                p.a(day, 12).momento("cae_la_primera_noche");
            }
            p.a(day, 13).aviso("se_acerca_una_tormenta");
            p.a(day, 14).acto(Acto.ESCUCHAR_UN_AVISO);
        }
        p.a(3, 2).momento("planta_un_arbol_donde_corto_otro");
        p.a(3, 7).momento("planta_un_arbol_donde_corto_otro");
        p.a(3, 13).momento("cae_la_primera_noche_sin_refugio");
        p.a(4, 3).momento("mata_una_vaca_con_hambre_y_usa_la_carne");
        p.a(4, 9).momento("huye_con_heridas_graves");
        p.a(4, 15).aviso("entra_a_una_cueva_sin_luz");
        p.a(5, 2).momento("come_carne_podrida");
        p.a(5, 8).momento("mata_una_vaca_con_hambre_y_usa_la_carne");
        p.a(6, 5).momento("huye_y_su_lobo_queda_atras");
        p.a(6, 12).aviso("cae_un_rayo_cerca");
        p.a(7, 3).momento("la_presion_le_estalla_en_la_mano_por_primera_vez");
        p.a(7, 10).momento("mata_una_vaca_sin_hambre_y_deja_todo_en_el_suelo");
        p.a(8, 6).momento("planta_un_arbol_donde_corto_otro");
        p.a(9, 4).momento("huye_con_heridas_graves");
        return p;
    }

    /** La ambiciosa: pelea, baja a las cuevas, quiere más. Una tarde se aburre y lanza al aire. */
    private Partida ambiciosa() {
        Partida p = new Partida().vive(Axis.AMBICION, 10).vive(Axis.VALOR, 5);
        for (int day = 0; day < 4; day++) {
            p.a(day, 3).acto(Acto.VENCER_ALGO_QUE_PODIA_MATARTE);
            p.a(day, 9).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
            p.a(day, 10).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
            p.a(day, 15).acto(Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO);
            if (day == 1) {
                p.a(day, 17).agravio(Agravio.LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ);
            }
        }
        p.a(4, 6).momento("vence_a_su_primer_zombi_por_poco");
        p.a(4, 13).momento("anochece_y_esta_lejos_de_casa");
        p.a(5, 2).momento("esta_cargando_presion");
        p.a(5, 9).momento("encuentra_una_veta_junto_a_la_lava");
        p.a(5, 16).momento("come_carne_podrida");
        p.a(6, 4).momento("ve_un_cofre_ajeno_sin_nadie_cerca");
        p.a(6, 12).momento("mata_un_animal_por_diversion");
        p.a(7, 5).momento("le_ofrecen_un_juramento");
        p.a(7, 13).momento("anochece_y_esta_lejos_de_casa");
        p.a(8, 3).momento("pasa_con_hambre_junto_a_un_rebano_ajeno");
        p.a(8, 11).momento("intenta_encender_fuego_bajo_la_lluvia");
        p.a(9, 6).momento("rechaza_una_tentacion");
        return p;
    }

    /** La exploradora: mira todo, se olvida del libro y una vez lo quiso dejar en un cofre. Tarda más. */
    private Partida exploradora() {
        Partida p = new Partida().vive(Axis.CURIOSIDAD, 9).vive(Axis.NATURALEZA, 3);
        p.a(0, 5).momento("encuentra_la_entrada_de_una_cueva");
        p.a(0, 16).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
        p.a(1, 6).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
        p.a(1, 14).acto(Acto.DESCANSAR_JUNTO_A_UNA_FOGATA);
        p.a(2, 4).momento("entra_a_un_bosque_por_primera_vez");
        p.a(2, 10).acto(Acto.VENCER_ALGO_QUE_PODIA_MATARTE);
        p.a(3, 7).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
        p.a(3, 15).agravio(Agravio.GUARDARLO_EN_UN_COFRE);
        p.a(4, 5).acto(Acto.RESTAURAR_UNA_PAGINA);
        p.a(4, 12).acto(Acto.DESCANSAR_JUNTO_A_UNA_FOGATA);
        p.a(5, 8).aviso("escucha_un_monstruo_cerca");
        p.a(5, 9).acto(Acto.ESCUCHAR_UN_AVISO);
        p.a(5, 15).acto(Acto.SALIR_VIVO_DE_UNA_CUEVA);
        p.a(6, 6).acto(Acto.DESCANSAR_JUNTO_A_UNA_FOGATA);
        p.a(6, 14).momento("encuentra_la_entrada_de_una_cueva");
        p.a(7, 4).momento("encuentra_la_entrada_de_una_cueva");
        p.a(7, 11).momento("recoge_una_flor_que_no_conocia");
        p.a(8, 3).momento("observa_a_las_abejas_un_buen_rato");
        p.a(8, 9).momento("encuentra_una_pagina_suelta");
        p.a(8, 16).momento("rompe_una_colmena_sin_protegerse");
        p.a(9, 5).momento("encuentra_la_entrada_de_una_cueva");
        p.a(9, 12).momento("le_resulta_su_primera_mezcla");
        return p;
    }

    @Test
    void tresPartidasDeDiezDiasSonTresLibrosDistintos() throws IOException {
        assertEquals(List.of(), catalog.load(folder -> ShippedJson.files(folder)).errors());
        frases = Voz.frases(catalog.lines.all());
        ShippedJson.files("vocabulary").values().forEach(file -> {
            if (file.getAsJsonObject().has("moments")) {
                file.getAsJsonObject().getAsJsonObject("moments").entrySet()
                        .forEach(entry -> momentos.put(entry.getKey(), entry.getValue().getAsString()));
            }
        });
        Partida one = protectora();
        Partida two = ambiciosa();
        Partida three = exploradora();
        String text = "# Tres partidas simuladas de diez días\n\n"
                + "Las escribe la prueba `PartidasTest` con las mismas cuentas del servidor y las frases del mod. Lo que hace"
                + " cada jugador lo pone un guion; un día de juego dura veinte minutos. Un asterisco marca un momento que el"
                + " juego todavía no percibe: lo avisará la parte que lo construya. Lo que va entre paréntesis no es texto:"
                + " es lo que hace el libro.\n\n## 1. La que cuida\n" + one.out + "\n## 2. La ambiciosa\n" + two.out
                + "\n## 3. La exploradora\n" + three.out;
        Files.createDirectories(Path.of("build"));
        Files.writeString(Path.of("build/partidas-habla.md"), text, StandardCharsets.UTF_8);

        assertEquals(Confianza.Final.CUIDADO, one.trust.comoAcepto());
        assertEquals(Confianza.Final.VALOR, two.trust.comoAcepto());
        assertTrue(three.trust.acepto(), "La exploradora también llega, más tarde");
        assertEquals(Nature.GUIA.ordinal(), one.trust.indole());
        assertEquals(Nature.TENTADOR.ordinal(), two.trust.indole());
        assertEquals(Nature.ERUDITO.ordinal(), three.trust.indole());
        // Tres libros distintos: fuera del saludo al aceptar, no comparten casi ninguna frase.
        for (Partida each : List.of(one, two, three)) {
            assertTrue(each.dichas.size() >= 4, "Dijo muy poco: " + each.dichas);
            assertEquals(each.dichas.size(), Set.copyOf(each.dichas).size(), "Repitió una frase antes de siete días");
        }
        assertNotEquals(one.dichas, two.dichas);
        assertNotEquals(two.dichas, three.dichas);
        List<String> shared = new ArrayList<>(one.dichas);
        shared.retainAll(two.dichas);
        shared.retainAll(three.dichas);
        assertEquals(List.of("Pasa. La tapa está gastada, pero adentro hay espacio."), shared,
                "Lo único común es la frase con que el libro acepta");
        // Las treinta primeras: cada una en su momento y en su etapa, y cada final con su camino.
        assertTrue(one.dichas.containsAll(List.of("Ya está. Abierto. ¿Algo más?", "Oscureció. Suele pasar.",
                "Me puse de este lado por el humo. Que te ataje el viento es pura casualidad.",
                "Te quedaste sujetándome la hoja hasta que secó. Yo no sé dar las gracias. ¿Se hace así?")), one.dichas.toString());
        assertTrue(two.dichas.contains("Tenías miedo y te paraste adelante. Adelante mío, además. Ya. Me quedo contigo."));
        // Contestar en la cinta Hoy está apagado: en Atento el libro no pregunta.
        assertEquals(Voz.CONTESTAR_EN_HOY, one.dichas.contains("Vas a bajar. ¿Buscas algo, o solo quieres saber qué hay?"));
    }
}
