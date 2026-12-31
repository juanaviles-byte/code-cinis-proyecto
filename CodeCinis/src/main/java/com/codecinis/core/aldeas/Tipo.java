package com.codecinis.core.aldeas;

import static com.codecinis.core.aldeas.Rol.*;

import java.util.*;

/**
 * Los catorce tipos de aldea, con lo que el lugar les da y les niega. {@code orden}: a quien necesitan primero. {@code vienen}: de que otros
 * lugares llega gente. {@code peligro}: lo que algunos de aqui sobrevivieron. {@code cuida}: lo que mas les preocupa, 0 agua, 1 comida, 2 abrigo, 3 seguridad.
 */
public enum Tipo {
    LLANURA("minecraft:wheat minecraft:hay_block", "minecraft:iron_ingot minecraft:coal", "taiga sabana cerro caleta", "sobrevivio_ataque", 3, 0, 4, 0, SIEMBRA, AGUADOR, COCINA, GUARDIA, CRIA, CONSTRUYE, TALLER, TABERNA, CURA, MUSICA, ESCRIBE, VIAJA, PESCA),
    DESIERTO("minecraft:glass minecraft:sandstone", "minecraft:oak_log minecraft:oak_planks", "sabana caleta cerro llanura", "sobrevivio_sequia", 0, -12, -4, 0, AGUADOR, SIEMBRA, COCINA, GUARDIA, TALLER, CONSTRUYE, VIAJA, CRIA, CURA, TABERNA, ESCRIBE, MUSICA, PESCA),
    SABANA("minecraft:leather minecraft:terracotta", "minecraft:water_bucket", "desierto llanura cerro", "sobrevivio_incendio", 0, -10, 2, 0, CRIA, AGUADOR, COCINA, GUARDIA, SIEMBRA, TALLER, CONSTRUYE, MUSICA, TABERNA, CURA, VIAJA, ESCRIBE, PESCA),
    NIEVE("minecraft:packed_ice minecraft:rabbit_hide", "minecraft:coal minecraft:oak_log", "taiga cerro herreros", "sobrevivio_invierno", 2, 0, -6, -10, CONSTRUYE, PESCA, COCINA, AGUADOR, GUARDIA, TALLER, CRIA, CURA, TABERNA, SIEMBRA, MUSICA, ESCRIBE, VIAJA),
    TAIGA("minecraft:spruce_log minecraft:sweet_berries", "minecraft:wheat minecraft:bread", "nieve llanura cascada herreros", "sobrevivio_ataque", 3, 4, 0, 4, TALLER, GUARDIA, COCINA, AGUADOR, SIEMBRA, CONSTRUYE, CRIA, TABERNA, CURA, MUSICA, VIAJA, ESCRIBE, PESCA),
    COPAS("minecraft:honeycomb minecraft:string minecraft:feather", "minecraft:cobblestone", "hongal palafitos taiga cascada", "sobrevivio_ataque", 3, 0, 0, 0, TALLER, GUARDIA, AGUADOR, COCINA, CONSTRUYE, SIEMBRA, MUSICA, CURA, CRIA, TABERNA, ESCRIBE, VIAJA, PESCA),
    ISLAS("minecraft:white_wool minecraft:dried_kelp", "minecraft:dirt minecraft:wheat_seeds", "caleta cerro palafitos", "sobrevivio_tormenta", 0, -6, 0, 0, PESCA, AGUADOR, COCINA, CRIA, CONSTRUYE, GUARDIA, TALLER, VIAJA, CURA, TABERNA, SIEMBRA, MUSICA, ESCRIBE),
    HONGAL("minecraft:brown_mushroom minecraft:glow_lichen", "minecraft:bread minecraft:sunflower", "palafitos copas cascada socavon", "paso_hambre", 1, 4, 0, 0, SIEMBRA, CURA, AGUADOR, COCINA, GUARDIA, TALLER, CONSTRUYE, ESCRIBE, MUSICA, TABERNA, CRIA, VIAJA, PESCA),
    HERREROS("minecraft:iron_ingot minecraft:copper_ingot", "minecraft:bread minecraft:potato", "socavon cerro taiga nieve", "sobrevivio_derrumbe", 2, 0, -8, 4, TALLER, COCINA, AGUADOR, CONSTRUYE, GUARDIA, SIEMBRA, TABERNA, CURA, MUSICA, ESCRIBE, VIAJA, CRIA, PESCA),
    PALAFITOS("minecraft:clay_ball minecraft:bamboo", "minecraft:cobblestone", "caleta hongal cascada", "sobrevivio_crecida", 0, 8, 4, 0, PESCA, COCINA, CONSTRUYE, AGUADOR, GUARDIA, TALLER, SIEMBRA, TABERNA, CURA, VIAJA, MUSICA, CRIA, ESCRIBE),
    CALETA("minecraft:cod minecraft:dried_kelp minecraft:glass", "minecraft:oak_log", "islas palafitos llanura desierto", "sobrevivio_crecida", 3, -4, 6, 0, PESCA, AGUADOR, COCINA, TALLER, CONSTRUYE, GUARDIA, TABERNA, SIEMBRA, VIAJA, CURA, MUSICA, ESCRIBE, CRIA),
    CERRO("minecraft:cobblestone minecraft:white_wool", "minecraft:oak_log minecraft:coal", "herreros nieve llanura cascada", "sobrevivio_derrumbe", 2, 2, 0, -2, CRIA, AGUADOR, SIEMBRA, CONSTRUYE, COCINA, GUARDIA, TALLER, MUSICA, CURA, TABERNA, ESCRIBE, VIAJA, PESCA),
    SOCAVON("minecraft:coal minecraft:raw_iron", "minecraft:torch minecraft:bread", "herreros cerro hongal", "sobrevivio_derrumbe", 3, -4, -6, 4, TALLER, GUARDIA, COCINA, AGUADOR, CONSTRUYE, SIEMBRA, CURA, TABERNA, MUSICA, ESCRIBE, VIAJA, CRIA, PESCA),
    CASCADA("minecraft:clay_ball minecraft:moss_block", "minecraft:wheat minecraft:bread", "hongal taiga palafitos cerro", "sobrevivio_crecida", 0, 12, 0, 2, AGUADOR, COCINA, PESCA, TALLER, GUARDIA, SIEMBRA, CONSTRUYE, CURA, TABERNA, MUSICA, ESCRIBE, VIAJA, CRIA);
    public final String clave = name().toLowerCase(Locale.ROOT), peligro; public final List<String> sobra, falta, vienen; public final List<Rol> orden; public final int cuida; /** cuanto les da o les niega el lugar: agua, comida, abrigo */ final int[] lugar;
    Tipo(String sobra, String falta, String vienen, String peligro, int cuida, int agua, int comida, int abrigo, Rol... orden) { this.sobra = List.of(sobra.split(" ")); this.falta = List.of(falta.split(" ")); this.vienen = List.of(vienen.split(" ")); this.peligro = peligro; this.cuida = cuida; this.lugar = new int[] {agua, comida, abrigo}; this.orden = List.of(orden); }
    private static final Map<String, Tipo> POR = new HashMap<>(); static { for (Tipo t : values()) POR.put(t.clave, t); }
    public static Tipo de(String s) { return POR.getOrDefault(s, LLANURA); } public static boolean hay(String s) { return POR.containsKey(s); }
    /** Vive bajo techo de roca: no hay cielo que mirar ni lluvia que esquivar. */ public boolean hondo() { return this == SOCAVON || this == HERREROS || this == CASCADA; }
    /** Come de lo que saca del agua. */ public boolean delAgua() { return this == PALAFITOS || this == CALETA || this == ISLAS || this == NIEVE || this == CASCADA; }
}
