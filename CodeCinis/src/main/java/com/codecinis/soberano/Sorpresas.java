package com.codecinis.soberano;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Detalles que el jugador descubre solo. Son aspecto: no dan ventaja ni dicen nada. Cada uno tiene su interruptor en
 * {@code data/codecinis/soberano/sorpresas.json}; se lee una vez, del propio JAR.
 */
public final class Sorpresas {
    /** Lo que la materia trae pegado: un pétalo, un copo o unos granos. */
    public static final int PETALO = 1, COPO = 2, GRANOS = 3;
    private static final Map<String, Integer> TRAE = new HashMap<>();
    private static boolean leidas, mano, animal, lluvia, ritmo, temple;
    private static int copia;

    private Sorpresas() { }

    private static synchronized void lee() {
        if (leidas) return;
        leidas = true;
        try (InputStream en = Sorpresas.class.getResourceAsStream("/data/codecinis/soberano/sorpresas.json")) {
            if (en == null) return;
            JsonObject j = JsonParser.parseReader(new InputStreamReader(en, StandardCharsets.UTF_8)).getAsJsonObject();
            mano = si(j, "mano_sin_nadie");
            animal = si(j, "costra_en_animal");
            lluvia = si(j, "lluvia");
            ritmo = si(j, "yunque_con_ritmo");
            temple = si(j, "primer_temple");
            copia = j.has("copia_una_de") ? j.get("copia_una_de").getAsInt() : 0;
            if (j.has("trae")) {
                String[] clases = {"", "petalo", "copo", "granos"};
                for (int c = 1; c < clases.length; c++) {
                    if (!j.getAsJsonObject("trae").has(clases[c])) continue;
                    for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("trae").getAsJsonObject(clases[c]).entrySet()) {
                        TRAE.put(e.getKey(), c << 24 | Integer.parseInt(e.getValue().getAsString().substring(1), 16));
                    }
                }
            }
        } catch (Exception e) {
            LogUtils.getLogger().error("Code Cinis: no se pudieron leer las sorpresas", e);
        }
    }

    private static boolean si(JsonObject j, String cual) { return j.has(cual) && j.get(cual).getAsBoolean(); }

    public static boolean manoSinNadie() { lee(); return mano; }
    public static boolean costraEnAnimal() { lee(); return animal; }
    public static boolean lluvia() { lee(); return lluvia; }
    public static boolean yunqueConRitmo() { lee(); return ritmo; }
    public static boolean primerTemple() { lee(); return temple; }
    /** Una de cada cuántas veces. Cero es nunca. */
    public static int copiaUnaDe() { lee(); return copia; }

    /** Qué trae pegado la materia al tocar ese bloque: la clase en el byte alto y el color debajo. Cero es nada. */
    public static int trae(BlockState s) {
        lee();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        return id == null ? 0 : TRAE.getOrDefault(id.toString(), 0);
    }
}
