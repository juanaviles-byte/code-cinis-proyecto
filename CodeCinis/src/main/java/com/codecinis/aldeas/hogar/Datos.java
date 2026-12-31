package com.codecinis.aldeas.hogar;

import com.codecinis.CodeCinis;
import com.codecinis.core.hogar.*;
import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lee como se vive en cada tipo de aldea y lo que obra dice de cada construccion. Si algo no se puede leer, no se amuebla y el juego sigue. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID)
public final class Datos extends SimplePreparableReloadListener<Datos.Todo> {
    /** Lo que dice obra de una plantilla: para que es, sus cuartos de aire, y si ya venia con muebles. */
    public record Plano(String es, String aldea, boolean vieja, int camas, BlockPos punto, List<int[]> cajas, List<String> usos) { }
    record Todo(Libro libro, Map<String, Plano> planos) { }
    static volatile Libro libro; static volatile Map<String, Plano> planos = Map.of(); private static final Map<String, Boolean> HAY = new ConcurrentHashMap<>();
    private static final String CARPETA = "aldeas/hogares";

    @SubscribeEvent public static void alCargar(AddReloadListenerEvent e) { e.addListener(new Datos()); }
    /** Si ese bloque existe en este juego: lo de otro mod se usa solo si el mod esta. */
    static boolean existe(String b) { return HAY.computeIfAbsent(b, k -> { ResourceLocation r = ResourceLocation.tryParse(k); return r != null && BuiltInRegistries.BLOCK.containsKey(r); }); }

    @Override protected Todo prepare(ResourceManager m, ProfilerFiller f) {
        try { Map<String, JsonObject> d = new HashMap<>(); for (var e : m.listResources(CARPETA, r -> r.getNamespace().equals(CodeCinis.ID) && r.getPath().endsWith(".json")).entrySet()) { String p = e.getKey().getPath(); d.put(p.substring(CARPETA.length() + 1, p.length() - 5), lee(e.getValue())); }
            Map<String, Plano> ps = new HashMap<>(); var r = m.getResource(new ResourceLocation(CodeCinis.ID, "aldeas/piezas.json")); if (r.isPresent()) for (var e : lee(r.get()).entrySet()) if (e.getValue().isJsonObject()) try { ps.put(e.getKey(), plano(e.getValue().getAsJsonObject())); } catch (RuntimeException x) { LogUtils.getLogger().warn("Hogar: no se entiende la pieza {}", e.getKey()); } return new Todo(new Libro(d), ps);
        } catch (IOException | RuntimeException e) { LogUtils.getLogger().error("Hogar: no se pudieron leer los datos; las casas quedan como nacieron", e); return new Todo(null, Map.of()); }
    }
    @Override protected void apply(Todo t, ResourceManager m, ProfilerFiller f) { libro = t.libro; planos = t.planos; }
    private static JsonObject lee(Resource r) throws IOException { try (Reader e = new InputStreamReader(r.open(), StandardCharsets.UTF_8)) { return JsonParser.parseReader(e).getAsJsonObject(); } }
    private static Plano plano(JsonObject o) {
        List<int[]> c = new ArrayList<>(); List<String> u = new ArrayList<>(); if (o.has("cuartos")) for (JsonElement x : o.getAsJsonArray("cuartos")) { JsonArray a = x.getAsJsonArray(); int[] v = new int[6]; for (int i = 0; i < 6; i++) v[i] = a.get(i).getAsInt(); c.add(v); u.add(a.size() > 6 ? a.get(6).getAsString() : "estar"); }
        JsonArray p = o.has("punto") ? o.getAsJsonArray("punto") : null; return new Plano(o.has("es") ? o.get("es").getAsString() : "", o.has("aldea") ? o.get("aldea").getAsString() : "", o.has("vieja") && o.get("vieja").getAsBoolean(), o.has("camas") ? o.get("camas").getAsInt() : 0, p == null ? null : new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()), c, u);
    }
}
