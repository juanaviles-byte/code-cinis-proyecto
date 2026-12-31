package com.codecinis.client.libro;

import com.codecinis.CodeCinis;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Los libros, sus materiales y los dibujos de las páginas, leídos de {@code assets/codecinis/libros}. Cada libro es un
 * archivo de datos: para sumar uno no se toca el código. Solo se arma el que hace falta, y se guarda mientras se usa.
 */
public final class Library implements ResourceManagerReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "libros";
    /** El propio, el de otro jugador y los de una pelea entre grimorios: con menos se rearmarían en cada cuadro. */
    private static final int KEPT = 8;
    /** El libro de antes de tener clase. Siempre existe. */
    public static final String FIRST = "inicial";

    static final Map<String, Material> MATERIALS = new HashMap<>();
    static final Map<Character, String> LEGEND = new HashMap<>();
    static final Map<String, String> RANK_FIVE = new HashMap<>();
    static final Map<String, String[]> ART = new HashMap<>();
    private static final List<String> GLYPHS = new ArrayList<>();
    /** Por conjuro: sus tres aspectos, cada uno con sus cuadros. Los emblemas de los libros no están aquí. */
    static final Map<String, String[][][]> SPELLS = new HashMap<>();
    static final Map<String, Integer> RHYTHM = new HashMap<>();
    /** La manera de lanzar de cada conjuro: 0 golpe, 1 aliento. */
    private static final Map<String, Integer> GESTURE = new HashMap<>();
    /** Colores de la Brasa por pilar, en su orden: carbón encendido, carbón apagado y cómo se estropea. */
    static final List<String> PILLARS = new ArrayList<>();
    static final Map<String, JsonObject> EMBERS = new HashMap<>();
    private static int usedAt = 25;
    private static int masteredAt = 120;
    private static final Map<String, JsonObject> BOOKS = new LinkedHashMap<>();
    private static final LinkedHashMap<String, Tomo> BUILT = new LinkedHashMap<>();
    /** Cambia cada vez que un libro armado deja de valer: al recargar los datos o al soltar uno para hacer lugar. */
    private static int generation;

    public static int generation() {
        return generation;
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        // Si algo falla aquí el libro y la barra no se dibujan: que nunca pase en silencio.
        try {
            load(manager);
        } catch (Throwable e) {
            LOGGER.error("Code Cinis: no se pudieron cargar los libros ni las barras", e);
        }
    }

    private void load(ResourceManager manager) {
        MATERIALS.clear();
        LEGEND.clear();
        RANK_FIVE.clear();
        ART.clear();
        GLYPHS.clear();
        SPELLS.clear();
        RHYTHM.clear();
        GESTURE.clear();
        PILLARS.clear();
        EMBERS.clear();
        BOOKS.clear();
        forgetBuilt();
        List<JsonObject> books = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Resource> entry : manager
                .listResources(FOLDER, name -> name.getNamespace().equals(CodeCinis.ID) && name.getPath().endsWith(".json")).entrySet()) {
            String file = entry.getKey().getPath().substring(FOLDER.length() + 1);
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonObject json = GsonHelper.parse(reader);
                if (file.startsWith("_")) {
                    shared(json);
                } else {
                    json.addProperty("id", file.substring(0, file.length() - 5));
                    books.add(json);
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Code Cinis: no se pudo leer el libro {}", entry.getKey(), e);
            }
        }
        Bars.forget();
        try (Reader reader = manager.openAsReader(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "barras.json"))) {
            Bars.read(GsonHelper.parse(reader));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Code Cinis: no se pudo leer la lista de barras de Brasa", e);
            Bars.read(null);
        }
        books.sort(Comparator.comparingInt(json -> GsonHelper.getAsInt(json, "orden", 99)));
        books.forEach(json -> BOOKS.put(json.get("id").getAsString(), json));
        LOGGER.info("Code Cinis: {} libros, {} materiales y {} dibujos de página.", BOOKS.size(), MATERIALS.size(), GLYPHS.size());
    }

    private static void shared(JsonObject json) {
        if (json.has("materiales")) {
            json.getAsJsonObject("materiales").entrySet()
                    .forEach(entry -> MATERIALS.put(entry.getKey(), Material.read(entry.getValue().getAsJsonObject())));
        }
        if (json.has("leyenda")) {
            json.getAsJsonObject("leyenda").entrySet()
                    .forEach(entry -> LEGEND.put(entry.getKey().charAt(0), entry.getValue().getAsString()));
        }
        if (json.has("rango5")) {
            json.getAsJsonObject("rango5").entrySet().forEach(entry -> RANK_FIVE.put(entry.getKey(), entry.getValue().getAsString()));
        }
        if (json.has("sonido")) {
            BookSounds.defaults = json.getAsJsonObject("sonido");
        }
        if (json.has("dibujos")) {
            json.getAsJsonObject("dibujos").entrySet().forEach(entry -> ART.put(entry.getKey(), rows(entry.getValue())));
        }
        if (json.has("conjuros")) {
            json.getAsJsonObject("conjuros").entrySet().forEach(entry -> {
                JsonObject spell = entry.getValue().getAsJsonObject();
                JsonArray aspects = spell.getAsJsonArray("aspectos");
                String[][][] frames = new String[aspects.size()][][];
                for (int a = 0; a < frames.length; a++) {
                    JsonArray list = aspects.get(a).getAsJsonArray();
                    frames[a] = new String[list.size()][];
                    for (int f = 0; f < list.size(); f++) {
                        frames[a][f] = rows(list.get(f));
                    }
                }
                GLYPHS.add(entry.getKey());
                SPELLS.put(entry.getKey(), frames);
                RHYTHM.put(entry.getKey(), GsonHelper.getAsInt(spell, "ritmo", 6));
                GESTURE.put(entry.getKey(), GsonHelper.getAsString(spell, "gesto", "golpe").equals("aliento") ? 1 : 0);
                ART.put("glifo:" + entry.getKey(), frames[0][0]);
            });
        }
        if (json.has("usos")) {
            usedAt = GsonHelper.getAsInt(json.getAsJsonObject("usos"), "usado", 25);
            masteredAt = GsonHelper.getAsInt(json.getAsJsonObject("usos"), "dominado", 120);
        }
        if (json.has("brasas")) {
            json.getAsJsonObject("brasas").entrySet()
                    .forEach(entry -> EMBERS.put(com.codecinis.core.Pillar.key(entry.getKey()), entry.getValue().getAsJsonObject()));
            if (json.has("orden_brasas")) {
                json.getAsJsonArray("orden_brasas").forEach(name -> PILLARS.add(com.codecinis.core.Pillar.key(name.getAsString())));
            } else {
                PILLARS.addAll(EMBERS.keySet());
            }
        }
        if (json.has("glifos")) {
            json.getAsJsonObject("glifos").entrySet().forEach(entry -> {
                GLYPHS.add(entry.getKey());
                ART.put("glifo:" + entry.getKey(), rows(entry.getValue()));
            });
        }
    }

    static String[] rows(JsonElement json) {
        String[] rows = new String[json.getAsJsonArray().size()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = json.getAsJsonArray().get(i).getAsString();
        }
        return rows;
    }

    /** Los libros que hay, en su orden. */
    public static List<String> books() {
        // Los que no son de una clase no salen en ninguna lista.
        return new ArrayList<>(BOOKS.keySet().stream().filter(id -> !GsonHelper.getAsBoolean(BOOKS.get(id), "aparte", false)).toList());
    }

    public static String title(String book) {
        JsonObject json = BOOKS.get(book);
        return json == null ? book : GsonHelper.getAsString(json, "nombre", book);
    }

    /** El libro de una clase por su número fijo, o el inicial si aún no tiene uno propio. */
    public static String bookOf(int archetype) {
        if (archetype < 0) {
            // Sin clase, el inicial. Los libros que todavía no dicen su clase no cuentan como «el de quien no tiene».
            return FIRST;
        }
        for (Map.Entry<String, JsonObject> entry : BOOKS.entrySet()) {
            if (GsonHelper.getAsInt(entry.getValue(), "clase", -1) == archetype) {
                return entry.getKey();
            }
        }
        return FIRST;
    }

    /** Aspecto del dibujo de un conjuro según cuánto se ha lanzado: 0 recién escrito, 1 usado, 2 dominado. Solo se ve. */
    public static int aspectOf(int uses) {
        return uses >= masteredAt ? 2 : uses >= usedAt ? 1 : 0;
    }

    /** La manera de lanzar de un conjuro, por su nombre o por el número de su dibujo: 0 golpe, 1 aliento. */
    public static int gesture(String spell) {
        return GESTURE.getOrDefault(spell, 0);
    }

    public static int gesture(int glyph) {
        return glyph >= 0 && glyph < GLYPHS.size() ? gesture(GLYPHS.get(glyph)) : 0;
    }

    private static final Map<String, int[]> FLAT = new HashMap<>();

    /** Cada cuántos ticks cambia de cuadro el dibujo de ese conjuro. */
    public static int rhythm(String spell) {
        return Math.max(1, RHYTHM.getOrDefault(spell, 6));
    }

    /**
     * El dibujo de un conjuro en plano, para la interfaz: 144 colores, de izquierda a derecha y de arriba abajo, con la tinta
     * y el papel de ese libro. Cero es papel a la vista. Nulo si ese conjuro no tiene dibujo.
     */
    @Nullable
    public static int[] flat(String book, String spell, int aspect, int frame) {
        String[][][] frames = SPELLS.get(spell);
        if (frames == null || frames.length == 0) {
            return null;
        }
        String[][] chosen = frames[Mth.clamp(aspect, 0, frames.length - 1)];
        int which = Math.floorMod(frame, chosen.length);
        return FLAT.computeIfAbsent(book + "|" + spell + "|" + aspect + "|" + which, key -> {
            String[] rows = chosen[which];
            int[] out = new int[rows.length * rows[0].length()];
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    char letter = rows[y].charAt(x);
                    String name = LEGEND.get(letter);
                    if (letter == '.' || letter == ' ' || name == null) {
                        continue;
                    }
                    Material material = material(book, name);
                    out[y * rows[y].length() + x] = letter == 'o' || letter == 'y' ? material.litColor(x, y, 5) : material.color(x, y, 5);
                }
            }
            return out;
        });
    }

    /** El color del papel de ese libro. */
    public static int paper(String book) {
        return material(book, "pagina").color(0, 0, 0);
    }

    /** El material con ese nombre: el propio del libro si lo cambia, o el común. */
    private static Material material(String book, String name) {
        JsonObject json = BOOKS.get(book);
        if (json != null && json.has("materiales") && json.getAsJsonObject("materiales").has(name)) {
            return Material.read(json.getAsJsonObject("materiales").getAsJsonObject(name));
        }
        return MATERIALS.getOrDefault(name, Material.MISSING);
    }

    /** Los pilares que tienen color de Brasa, en su orden. */
    public static List<String> pillars() {
        return PILLARS;
    }

    /** Los datos de un libro, para quien dibuja sus hojas en plano. Nulo si no existe. */
    @Nullable
    static JsonObject datos(String book) {
        return BOOKS.get(book);
    }

    /** Los que no son de una clase: cambian por etapas y no salen en las listas. */
    public static boolean aparte(String book) {
        JsonObject json = BOOKS.get(book);
        return json != null && GsonHelper.getAsBoolean(json, "aparte", false);
    }

    public static boolean hay(String book) {
        return BOOKS.containsKey(book);
    }

    static List<String> glyphs() {
        return GLYPHS;
    }

    /** Número del dibujo de una página o del emblema de un libro; negativo si no tiene. */
    public static int glyph(String name) {
        return GLYPHS.indexOf(name);
    }

    /** El modelo armado de un libro con su grosor y su rango, de 1 a 5. Nulo si ese libro no existe. */
    @Nullable
    public static Tomo tomo(String book, int thickness, int rank) {
        String key = book + "/" + thickness + "/" + rank;
        Tomo built = BUILT.remove(key);
        if (built == null) {
            JsonObject json = BOOKS.get(book);
            if (json == null) {
                return book.equals(FIRST) ? null : tomo(FIRST, thickness, rank);
            }
            try {
                built = new TomoBuilder(json, thickness, rank).build();
            } catch (RuntimeException e) {
                LOGGER.error("Code Cinis: no se pudo armar el libro {}", book, e);
                BOOKS.remove(book);
                return book.equals(FIRST) ? null : tomo(FIRST, thickness, rank);
            }
            while (BUILT.size() >= KEPT) {
                String oldest = BUILT.keySet().iterator().next();
                BUILT.remove(oldest).close();
                generation++;
            }
        }
        BUILT.put(key, built);
        return built;
    }

    private static void forgetBuilt() {
        FLAT.clear();
        BUILT.values().forEach(Tomo::close);
        BUILT.clear();
        Hojas.olvida();
        generation++;
    }
}
