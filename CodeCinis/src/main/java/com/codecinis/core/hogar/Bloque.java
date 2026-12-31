package com.codecinis.core.hogar;

import java.util.Set;

/** Lo que hay que saber de un bloque para poder caminar al lado, apoyar algo encima o ver de noche. Solo mira el nombre. */
public final class Bloque {
    private Bloque() { }
    /** Un marco que no se ve, con algo adentro: un arco colgado, un plato sobre la mesa. */ public static final String MARCO = "marco";
    private static final Set<String> SUAVE = Set.of(MARCO, "tripwire", "tripwire_hook", "lever", "glow_lichen", "vine", "hanging_roots", "rail", "ladder", "fern", "grass", "dead_bush", "redstone_torch", "spore_blossom", "cobweb", "air", "canvas_rug");

    /** Sin el mundo, sin «minecraft:» y sin propiedades. */
    public static String corto(String b) { int c = b.indexOf('['); if (c >= 0) b = b.substring(0, c); return b.startsWith("minecraft:") ? b.substring(10) : b; }
    /** Se puede pasar por ahi: no choca. */
    public static boolean suave(String b) {
        String n = corto(b); int d = n.indexOf(':'); if (d >= 0) n = n.substring(d + 1);
        return SUAVE.contains(n) || n.endsWith("_carpet") || n.endsWith("banner") || n.endsWith("torch") || n.endsWith("_button") || n.endsWith("_pressure_plate") || n.endsWith("_wall_sign");
    }
    /** Va agarrado de lo que tiene detras. */
    public static boolean colgado(String b) { String n = corto(b); return n.endsWith("wall_banner") || n.endsWith("wall_torch") || n.equals("ladder") || n.equals("tripwire_hook") || n.endsWith("_wall_sign") || n.endsWith("_button") && b.contains("face=wall") || n.equals(MARCO) && !b.contains("facing=up"); }
    /** Va agarrado del techo. */
    public static boolean deTecho(String b) { String n = corto(b); return n.endsWith("lantern") && b.contains("hanging=true") || n.equals("spore_blossom") || n.equals("hanging_roots") || n.equals("chain") && !b.contains("axis=x") && !b.contains("axis=z") || n.equals("pointed_dripstone") && b.contains("down") || n.endsWith("rope"); }
    /** Cuanto alumbra. */
    public static int luz(String b) {
        String n = corto(b); if (b.contains("lit=false")) return 0; if (n.endsWith("candle")) return !b.contains("lit=true") ? 0 : 3 * (b.contains("candles=4") ? 4 : b.contains("candles=3") ? 3 : b.contains("candles=2") ? 2 : 1);
        if (n.endsWith("furnace") || n.equals("smoker") || n.equals("farmersdelight:stove")) return b.contains("lit=true") ? 13 : 0;
        return switch (n) { case "lantern", "shroomlight", "glowstone", "jack_o_lantern", "campfire", "ochre_froglight", "verdant_froglight", "pearlescent_froglight" -> 15; case "torch", "wall_torch" -> 14; case "soul_lantern" -> 10; case "glow_lichen" -> 7; case "amethyst_cluster" -> 5; case "large_amethyst_bud" -> 4; case "magma_block" -> 3; default -> 0; };
    }
}
