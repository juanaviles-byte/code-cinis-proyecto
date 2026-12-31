package com.codecinis.core.micelio;

/** Las cuatro ramas, los cuatro caminos y las etapas, con sus números de partida en un solo lugar. */
public final class Ramas {
    public static final int BROTE = 0, JOVEN = 1, ADULTO = 2, ANCIANO = 3, SIN = -1, COLMILLO = 0, ENJAMBRE = 1, CORTEZA = 2, SAVIA = 3;
    public static final String[] ETAPA = {"brote", "joven", "adulto", "anciano"}, RAMA = {"colmillo", "enjambre", "corteza", "savia"}, CAMINO = {"aire", "agua", "raiz", "rescoldo"};
    public static final float[] ALTO = {.4f, .7f, 1, 1.4f};
    /** Dos habilidades por paso; se elige una. */
    public static final String[][][] HABILIDAD = {
        {{"embestida", "mordisco"}, {"partecascara", "salto"}, {"golpe_guardado", "remate"}},
        {{"escupir", "dedos_rapidos"}, {"pegajosas", "rebrote"}, {"nube_propia", "frenesi"}},
        {{"sombrerazo", "pisoton"}, {"espinas", "atajo"}, {"muro", "cascaron"}},
        {{"rocio", "cosecha"}, {"aliento", "compas"}, {"sombra_fresca", "otra_vuelta"}}};
    /** Por rama y por camino. */
    public static final String[][] FORMA = {{"caida_parda", "boca_de_poza", "topo_bravo", "muela_de_escoria"}, {"nubarron", "cardumen", "cien_dedos", "crepiton"},
        {"toldo", "dique", "tronco_viejo", "ladrillo"}, {"garua", "vertiente", "madriguera", "brasero"}};
    /** Lecciones que pide cada paso de etapa, y cuántas valen por día: en total, y desde el teléfono. */
    public static final int[] LECCIONES = {3, 6, 9};
    public static final int POR_DIA = 2, TELEFONO = 1, PROPIOS = 3, PRESTADOS = 2;

    private Ramas() {
    }

    /** Vida, daño, segundos entre golpes, cuánto atrae (un Joven sin rama es 1), cuánto recibe de menos y cuánto sana por segundo. */
    public static float[] numeros(int etapa, int rama) {
        if (etapa == BROTE) return new float[] {6, 1.2f, 1.2f, .3f, 0, 0};
        float k = etapa == JOVEN ? 0 : etapa == ADULTO ? .5f : 1;
        switch (rama) {
            case COLMILLO: return new float[] {12, 3.2f + .8f * k, 2, 1, 0, 0};
            case ENJAMBRE: return new float[] {12, 1.3f + .25f * k, .8f, 1, 0, 0};
            case CORTEZA: return new float[] {15, 1.3f + .2f * k, 1.4f, 1.45f, .12f, 0};
            case SAVIA: return new float[] {12, 1.3f + .2f * k, 1.3f, .9f, 0, .17f};
            default: return new float[] {12, 2, 1.2f, 1, 0, 0};
        }
    }

    /** Verdadero si con esas lecciones ya puede pasar a la etapa siguiente. Se empieza de cero en cada una. */
    public static boolean puede(int etapa, int lecciones) {
        return etapa >= BROTE && etapa < ANCIANO && lecciones >= LECCIONES[etapa];
    }

    /** Lo que cada etapa puede llevar puesto. El Brote no lleva nada; el Joven, herramientas y armas cortas; el Adulto, cualquiera y su barda. */
    public static boolean lleva(int etapa, boolean barda, boolean pesada) {
        return barda ? etapa >= ADULTO : pesada ? etapa >= ADULTO : etapa >= JOVEN;
    }

    /** Lo que suma el arma que lleva: una parte de lo que daría en la mano del jugador, repartida en su ritmo. */
    public static float arma(float danoDelArma, float cadaCuanto) {
        return Math.max(0, danoDelArma - 1) * .16f * cadaCuanto / 1.2f;
    }
}
