package com.codecinis.metal.core;

import java.util.*;

/** Que abre cada criatura: una forma entera para el aparato y una parte para el metal. Una sola tabla para todas las clases. Sin Minecraft. */
public final class Especie {
    private static final Map<String, String> ABRE = new LinkedHashMap<>();
    private static void p(String parte, String... de) { for (String s : de) ABRE.merge("minecraft:" + s, parte, (a, b) -> a + "," + b); }
    static {
        p("horno", "blaze", "strider"); p("yunque", "iron_golem"); p("escriba", "vex", "allay"); p("geoda", "turtle", "shulker"); p("cobre", "skeleton", "stray"); p("rodador", "slime", "magma_cube"); p("enjambre", "silverfish", "bee", "endermite"); p("vaina", "creeper"); p("marea", "drowned", "guardian", "squid"); p("velo", "enderman", "phantom"); p("rastro", "wolf", "spider", "cave_spider"); p("torre", "ravager", "warden");
        p("creeper", "creeper"); p("golem", "iron_golem"); p("arana", "spider", "cave_spider"); p("enderman", "enderman"); p("fantasma", "phantom"); p("devastador", "ravager"); p("zombi", "zombie", "husk", "zombie_villager");
    }
    public static List<String> abre(String especie) { String s = ABRE.get(especie); return s == null ? List.of() : List.of(s.split(",")); }
    public static Set<String> todas() { return ABRE.keySet(); }
    /** El cuerpo entero de una criatura, con las partes que de verdad tiene. */
    public static Cuerpo6 entera(String parte) { String[] r = new String[6]; for (int z = 0; z < 6; z++) r[z] = Cuerpo6.para(z).contains(parte) ? parte : "-"; if (r[0].equals("-")) return null; if (r[4].equals("-") && !parte.equals("enjambre")) r[4] = parte.equals("devastador") ? "golem" : "-"; return new Cuerpo6(r[0], r[1], r[2], r[3], r[4], r[5]); }
    private Especie() { }
}
