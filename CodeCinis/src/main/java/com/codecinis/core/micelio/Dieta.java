package com.codecinis.core.micelio;

/** Lo que come un esbirro le deja algo. Guarda las dos últimas cosas distintas; algunas parejas despiertan una habilidad. */
public final class Dieta {
    /** Viajan por número: lo nuevo va siempre al final. Qué objeto del juego cae en cada uno lo dicen las etiquetas de datos. */
    public static final String[] ALIMENTO = {"hierro", "cobre", "oro", "carbon", "redstone", "lapis", "cuarzo", "diamante", "esmeralda", "amatista", "netherita",
        "carne", "carne_podrida", "hueso", "ojo_de_arana", "polvora", "perla", "vara_de_blaze", "slime", "pescado", "fruta", "verdura", "dulce", "manzana_dorada", "manzana_encantada", "brillante"};
    /** Lo que deja cada uno por separado, en el mismo orden. */
    public static final String[] DEJA = {"duro", "golpe_doble", "sana_mas_con_esporas", "golpe_caliente", "rapido", "habilidades_antes", "espinas", "mas_vida", "encargos_mejores", "ve_lo_invisible", "firme",
        "mas_fuerza", "sin_veneno", "lanza_huesos", "envenena", "estallido_al_esconderse", "aparece_al_lado", "enciende", "no_sufre_caidas", "nada", "se_recupera_antes", "algo_mas_de_vida", "se_cansa_menos", "escudo", "gran_escudo", "da_luz"};
    /** Cuántos come de una vez, y minutos de juego que tarda en hacer efecto. */
    private static final int[] CUANTOS = {4, 4, 4, 8, 8, 8, 8, 1, 2, 4, 1, 3, 6, 6, 3, 4, 2, 2, 4, 3, 4, 6, 3, 1, 1, 4};
    private static final int MINERALES = 11, MINUTOS_MINERAL = 10, MINUTOS = 4;
    /** Dos alimentos y la habilidad que despiertan juntos, en cualquier orden. */
    private static final int[][] PAREJA = {{0, 3}, {1, 4}, {13, 15}, {14, 18}, {16, 9}, {7, 6}, {19, 5}, {10, 0}, {20, 22}, {25, 2}, {11, 12}, {17, 15}, {21, 13}};
    public static final String[] HABILIDAD = {"soplo_de_fuego", "rayo", "perdigon", "charco", "eco", "puas", "chorro", "yunque", "nectar", "destello", "mordida", "cohete", "abono"};
    public static final int DESCANSO = 12, NADA = -1;

    private int a = NADA, b = NADA, digiere = NADA, faltan;

    /** Lugares: el Brote guarda una cosa; desde Joven, dos. */
    public static int lugares(int etapa) {
        return etapa <= Ramas.BROTE ? 1 : 2;
    }

    public static int cuantos(int alimento) {
        return CUANTOS[alimento];
    }

    public static int minutos(int alimento) {
        return alimento < MINERALES ? MINUTOS_MINERAL : MINUTOS;
    }

    private static boolean vale(int x) {
        return x >= 0 && x < ALIMENTO.length;
    }

    /** Falso si no puede: está digiriendo otra cosa, o eso ya lo tiene. Entonces no se gasta nada. */
    public boolean come(int alimento) {
        if (!vale(alimento) || digiere != NADA || alimento == a || alimento == b) return false;
        digiere = alimento;
        faltan = minutos(alimento);
        return true;
    }

    /** Lo que perdería si come algo nuevo: la más antigua, si no hay lugar; -1 si no pierde nada. Se muestra antes de confirmar. */
    public int pierde(int etapa) {
        return lugares(etapa) == 1 ? a : b;
    }

    /** Un minuto de juego. Verdadero si recién le hizo efecto. */
    public boolean minuto(int etapa) {
        if (digiere == NADA || --faltan > 0) return false;
        b = lugares(etapa) == 1 ? NADA : a;
        a = digiere;
        digiere = NADA;
        faltan = 0;
        return true;
    }

    public int nueva() {
        return a;
    }

    public int antigua() {
        return b;
    }

    public int digiere() {
        return digiere;
    }

    public int faltan() {
        return faltan;
    }

    /** La habilidad que despiertan dos cosas juntas, o -1. */
    public static int habilidad(int x, int y) {
        for (int i = 0; i < PAREJA.length; i++) if (PAREJA[i][0] == x && PAREJA[i][1] == y || PAREJA[i][0] == y && PAREJA[i][1] == x) return i;
        return NADA;
    }

    public int habilidad() {
        return habilidad(a, b);
    }

    public static int[] pareja(int habilidad) {
        return PAREJA[habilidad].clone();
    }

    /** Cuánto multiplica: vida, daño, golpes por segundo y daño que recibe. */
    public float[] numeros() {
        float[] n = {1, 1, 1, 1};
        for (int x : new int[] {a, b}) {
            if (x == 0) n[3] *= .9f;
            if (x == 3) n[1] *= 1.06f;
            if (x == 4) n[2] *= 1.1f;
            if (x == 7) n[0] *= 1.15f;
            if (x == 11) n[1] *= 1.1f;
            if (x == 21) n[0] *= 1.08f;
        }
        return n;
    }

    public byte[] guarda() {
        return new byte[] {1, (byte) a, (byte) b, (byte) digiere, (byte) faltan};
    }

    /** Nulo si no vale. */
    public static Dieta lee(byte[] d) {
        if (d == null || d.length < 5 || d[0] != 1) return null;
        for (int i = 1; i < 4; i++) if (d[i] != NADA && !vale(d[i])) return null;
        if (d[1] == NADA && d[2] != NADA || d[1] != NADA && d[1] == d[2] || d[3] != NADA && (d[4] < 1 || d[4] > minutos(d[3]))) return null;
        Dieta r = new Dieta();
        r.a = d[1];
        r.b = d[2];
        r.digiere = d[3];
        r.faltan = d[3] == NADA ? 0 : d[4];
        return r;
    }
}
