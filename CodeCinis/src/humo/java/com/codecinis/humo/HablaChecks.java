package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.core.Confianza;
import com.codecinis.core.Confianza.Acto;
import com.codecinis.core.Confianza.Agravio;
import com.codecinis.core.Confianza.Etapa;
import com.codecinis.core.FixedNumbers;
import com.codecinis.mind.Mente;
import com.codecinis.net.BookNetwork;
import com.codecinis.net.BookNetwork.Act;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Cómo habla el libro y cómo aprende a confiar, en el servidor. Escritas la noche del 26-12-2026 sin poder abrir el
 * juego: compilan, pero todavía no se han corrido. No mueven la hora del mundo: adelantan el día solo para la confianza.
 */
@GameTestHolder("codecinis_humo")
@PrefixGameTestTemplate(false)
public final class HablaChecks {
    private static final int CHISPA = 0;

    private static int numero(String key) {
        return FixedNumbers.LINES.of(key).orElseThrow();
    }

    /** El día de la memoria del mundo, el mismo que usa la mente del libro: nunca retrocede, aunque otra prueba atrase el reloj. */
    private static int hoy(TestPlayer test) {
        return com.codecinis.memoria.Memoria.dia(test.level.getServer());
    }

    @GameTest(template = "vacio")
    public static void empiezaCerradoYCadaFraseSaleEnSuMomento(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Confianza trust = test.book().confianza();
            check(trust.etapa() == Etapa.CERRADO && !trust.acepto(), "El libro debía empezar Cerrado");
            check(!test.book().lines().wasSaid(numero("mentor_guia_01")), "mentor_guia_01 ya no es el saludo inicial");
            Mente.momento(test.player, false, "come_carne_podrida");
            check(!test.book().lines().wasSaid(numero("recelo_cerrado_01")), "Las frases de la etapa ya no salen en orden");
            check(!test.book().lines().wasSaid(numero("mentor_bufon_04")), "Cerrado no dice frases de Mentor");
            BookNetwork.handle(test.player, Act.ACTIVE, 1);
            check(test.book().lines().wasSaid(numero("recelo_cerrado_01")), "Al abrir el libro por primera vez dice su frase");
            Mente.recelo(test.player, false, "cae_la_primera_noche");
            check(!test.book().lines().wasSaid(numero("recelo_cerrado_04")), "Cerrado: una frase cada diez minutos como máximo");
            BookNetwork.handle(test.player, Act.ACTIVE, 0);
        }
        helper.succeed();
    }

    /** Las frases de lugares salen con su momento y solo con la marca de su lugar. */
    @GameTest(template = "vacio")
    public static void lasFrasesDeLugaresPidenLaMarcaDeSuLugar(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            java.util.function.Function<String, com.codecinis.mind.Context> en =
                    marca -> new com.codecinis.mind.Context(java.util.Map.of(), java.util.Set.of(marca));
            Mente.momento(test.player, false, "entra_a_un_bioma");
            Mente.momento(test.player, false, en.apply("bioma.plains"), "entra_a_un_bioma");
            check(!test.book().lines().wasSaid(numero("lugar_tizne_cerrado")), "Dijo la frase del bosque quemado sin estar en él");
            Mente.momento(test.player, false, en.apply("bioma.burnt_forest"), "se_queda_en_un_bioma");
            check(!test.book().lines().wasSaid(numero("lugar_tizne_cerrado")), "Dijo la frase de entrar con el momento de quedarse");
            Mente.momento(test.player, false, en.apply("bioma.burnt_forest"), "entra_a_un_bioma");
            check(test.book().lines().wasSaid(numero("lugar_tizne_cerrado")), "Al entrar al bosque quemado debía decir su frase de Cerrado");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void tresActosDistintosYUnDiaPorEtapa(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Confianza trust = test.book().confianza();
            int dia = hoy(test);
            Mente.cambioElDia(test.player, dia + 30);
            check(trust.etapa() == Etapa.CERRADO, "Los días solos no bastan");
            for (int vez = 0; vez < 50; vez++) {
                Mente.acto(test.player, Acto.SALIR_VIVO_DE_UNA_CUEVA);
            }
            Mente.cambioElDia(test.player, dia + 31);
            check(trust.etapa() == Etapa.CERRADO && trust.actosDeEstaEtapa() == 1, "Repetir el mismo acto no cuenta");
            Mente.acto(test.player, Acto.VENCER_ALGO_QUE_PODIA_MATARTE);
            Mente.acto(test.player, Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO);
            check(trust.etapa() == Etapa.CERRADO, "Faltaba un día de juego");
            Mente.cambioElDia(test.player, dia + 32);
            check(trust.etapa() == Etapa.ATENTO, "Con tres actos distintos y un día debía pasar a Atento");
            test.rejoin();
            check(test.book().confianza().etapa() == Etapa.ATENTO, "La etapa no se guardó");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void alAceptarDiceLaFraseDeMentor(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Confianza trust = test.book().confianza();
            int dia = hoy(test);
            for (int paso = 1; paso <= 3; paso++) {
                Mente.acto(test.player, Acto.VENCER_ALGO_QUE_PODIA_MATARTE);
                Mente.acto(test.player, Acto.SALIR_VIVO_DE_UNA_CUEVA);
                Mente.acto(test.player, Acto.USAR_BIEN_UN_HECHIZO_EN_PELIGRO);
                Mente.cambioElDia(test.player, dia + paso);
            }
            check(trust.acepto() && trust.comoAcepto() == Confianza.Final.VALOR, "Debía aceptarlo por el camino del Valor");
            check(test.book().lines().wasSaid(numero("recelo_acepta_valor")), "Al aceptar por Valor dice la frase de ese final");
            check(!test.book().lines().wasSaid(numero("mentor_guia_01")), "«Pasa. La tapa está gastada…» sale unos segundos después");
            Mente.agravio(test.player, Agravio.GUARDARLO_EN_UN_COFRE);
            check(trust.acepto(), "Después de aceptar no se vuelve atrás");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void restaurarUnaPaginaLoAcercaYNuncaCastiga(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            Confianza trust = test.book().confianza();
            test.player.getInventory().setItem(5, new ItemStack(Items.CHARCOAL, 2));
            test.player.getInventory().setItem(6, new ItemStack(Items.INK_SAC, 2));
            BookNetwork.handle(test.player, Act.TEAR, CHISPA);
            check(test.book().isTorn(CHISPA), "Cerrado o no, arrancar funciona igual");
            BookNetwork.handle(test.player, Act.RESTORE, CHISPA);
            check(!test.book().isTorn(CHISPA) && trust.usos(Confianza.Camino.CUIDADO) == 1, "Restaurar debía contar como Cuidado");
            for (int vez = 0; vez < 10; vez++) {
                Mente.agravio(test.player, Agravio.LANZAR_AL_AIRE_UNA_Y_OTRA_VEZ);
            }
            int before = test.data().ember();
            BookNetwork.handle(test.player, Act.CAST, 0);
            check(test.data().ember() < before, "Por mal que lo traten, el conjuro sale y cuesta lo mismo");
            check(trust.etapa() == Etapa.CERRADO && trust.actosDeEstaEtapa() == 1, "Tratarlo mal no quita lo hecho");
        }
        helper.succeed();
    }

    @GameTest(template = "vacio")
    public static void cuantoConversaSeEligeYSeGuarda(GameTestHelper helper) {
        try (TestPlayer test = new TestPlayer(helper)) {
            check(test.book().confianza().charla() == Confianza.Charla.NORMAL, "Parte en Normal");
            BookNetwork.handle(test.player, Act.TALK, 0);
            check(test.book().confianza().charla() == Confianza.Charla.CALLADO, "No cambió a Callado");
            BookNetwork.handle(test.player, Act.TALK, 99);
            test.rejoin();
            check(test.book().confianza().charla() == Confianza.Charla.CONVERSADOR, "Un valor de más se acota y se guarda");
        }
        helper.succeed();
    }
}
