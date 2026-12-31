package com.codecinis.core;

import java.util.*;

/** Las ocho notas de la alquimia. Cada cosa reparte doce puntos entre ellas; las dos mas altas mandan y la tercera cobra. Sin nada del juego. */
public final class Notas {
    public static final int ARDOR = 0, FRIO = 1, VIDA = 2, PONZONA = 3, PESO = 4, AIRE = 5, LUZ = 6, SOMBRA = 7, CUANTAS = 8;
    public static final String[] CLAVE = {"ardor", "frio", "vida", "ponzona", "peso", "aire", "luz", "sombra"};
    public static final int[] COLOR = {0xE8702A, 0x9AD0E8, 0x8CC85A, 0x8AA03A, 0x8A7A6E, 0xDCE8EC, 0xFFE07A, 0x4A4468};
    private static final Map<String, int[]> DE = new HashMap<>();
    private static void n(String cosas, int... par) { int[] v = new int[CUANTAS]; for (int i = 0; i < par.length; i += 2) v[par[i]] = par[i + 1]; for (String c : cosas.split(" ")) DE.put(c, v); }
    static {
        n("blaze_powder magma_cream fire_charge lava_bucket codecinis:brasa_viva", ARDOR, 9, LUZ, 3); n("coal charcoal gunpowder", ARDOR, 7, PESO, 5); n("redstone", ARDOR, 5, AIRE, 4, LUZ, 3); n("snowball ice packed_ice blue_ice powder_snow_bucket", FRIO, 10, PESO, 2); n("prismarine_crystals prismarine_shard kelp dried_kelp", FRIO, 6, VIDA, 3, LUZ, 3);
        n("apple carrot beetroot potato melon_slice glistering_melon_slice golden_apple golden_carrot sweet_berries wheat", VIDA, 10, LUZ, 2); n("honeycomb honey_block bone_meal wheat_seeds moss_block fern grass vine codecinis:savia_viva", VIDA, 8, PESO, 4); n("spider_eye poisonous_potato pufferfish lily_of_the_valley", PONZONA, 9, SOMBRA, 3); n("fermented_spider_eye wither_rose rotten_flesh", PONZONA, 6, SOMBRA, 6);
        n("iron_ingot iron_nugget obsidian cobblestone deepslate clay_ball slime_ball mud codecinis:barro_de_ceniza codecinis:costra_fraguada", PESO, 10, FRIO, 2); n("feather phantom_membrane codecinis:vaho rabbit_foot", AIRE, 10, FRIO, 2); n("sugar sugar_cane bamboo", AIRE, 7, VIDA, 5); n("ghast_tear", AIRE, 5, VIDA, 7); n("glowstone_dust glow_berries glow_ink_sac sunflower torch codecinis:ambar", LUZ, 9, ARDOR, 3); n("gold_ingot gold_nugget amethyst_shard quartz diamond emerald", LUZ, 7, PESO, 5); n("copper_ingot", LUZ, 4, AIRE, 5, PESO, 3);
        n("ink_sac echo_shard sculk ender_pearl", SOMBRA, 10, FRIO, 2); n("lapis_lazuli soul_sand soul_soil", SOMBRA, 6, FRIO, 6); n("nether_wart crimson_fungus", ARDOR, 5, PONZONA, 4, VIDA, 3); n("warped_fungus chorus_fruit", AIRE, 6, SOMBRA, 6); n("brown_mushroom codecinis:espora_viva", VIDA, 6, SOMBRA, 6); n("red_mushroom", PONZONA, 6, VIDA, 6); n("bone codecinis:ceniza_viva", PESO, 6, SOMBRA, 6); n("cactus sweet_berry_bush", VIDA, 5, PONZONA, 4, ARDOR, 3); n("dandelion oxeye_daisy azure_bluet", LUZ, 6, VIDA, 6); n("poppy red_tulip rose_bush", ARDOR, 5, VIDA, 7); n("cornflower blue_orchid allium", FRIO, 5, AIRE, 7); n("string cobweb", AIRE, 6, PONZONA, 6); n("salmon cod tropical_fish", VIDA, 6, FRIO, 6); n("beef chicken porkchop mutton rabbit cooked_beef bread egg", VIDA, 8, PESO, 4);
    }
    private Notas() { }
    /** Las notas de esa cosa, o nulo si no sirve para cocinar. El id va sin «minecraft:». */
    public static int[] de(String id) { int[] v = DE.get(id.startsWith("minecraft:") ? id.substring(10) : id); return v == null ? null : v.clone(); }
    /** De mayor a menor; con empate manda la primera. */
    public static int[] orden(int[] v) { Integer[] o = {0, 1, 2, 3, 4, 5, 6, 7}; Arrays.sort(o, (a, b) -> v[b] - v[a]); int[] r = new int[CUANTAS]; for (int i = 0; i < CUANTAS; i++) r[i] = o[i]; return r; }
    public static int color(int[] v) { int t = 0, r = 0, g = 0, b = 0; for (int i = 0; i < CUANTAS; i++) { t += v[i]; r += (COLOR[i] >> 16 & 255) * v[i]; g += (COLOR[i] >> 8 & 255) * v[i]; b += (COLOR[i] & 255) * v[i]; } return t == 0 ? 0x5A8AC0 : r / t << 16 | g / t << 8 | b / t; }
}
