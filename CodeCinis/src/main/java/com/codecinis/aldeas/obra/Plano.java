package com.codecinis.aldeas.obra;

import com.codecinis.CodeCinis;
import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El plano de una aldea: un mapa visto desde arriba, hecho por los guiones de {@code taller-aldeas}. Dice qué va en cada lugar y qué
 * tiene que quedar a qué altura de qué; el terreno decide el resto. Se lee una vez.
 */
public final class Plano {
    /** Bloques con su peso. */
    public static final class Mezcla {
        final BlockState[] b; final int[] w; final int suma;
        Mezcla(JsonElement e) { if (e.isJsonPrimitive()) { b = new BlockState[]{estado(e.getAsString())}; w = new int[]{1}; suma = 1; return; } JsonObject o = e.getAsJsonObject(); b = new BlockState[o.size()]; w = new int[b.length]; int i = 0, s = 0; for (var q : o.entrySet()) { b[i] = estado(q.getKey()); s += w[i++] = q.getValue().getAsInt(); } suma = s; }
        /** Por manchas: {@code n}, de 0 a 1, sale de un ruido suave y los vecinos salen parecidos. */ BlockState de(float n) { if (b.length == 1) return b[0]; float k = n * suma; for (int i = 0; ; i++) if ((k -= w[i]) < 0 || i == b.length - 1) return b[i]; }
        BlockState de(RandomSource r) { if (b.length == 1) return b[0]; int n = r.nextInt(suma); for (int i = 0; ; i++) if ((n -= w[i]) < 0) return b[i]; }
    }
    /** Lo que significa una letra del mapa. */
    public static final class Letra {
        /** nada, libre, piso, agua, puente, cerco. */ final String tipo; final Mezcla lleno, media, escala, muro, bajo, planta, baranda; final float brota; final BlockState riega;
        Letra(JsonObject o) { tipo = o.get("tipo").getAsString(); lleno = m(o, "lleno"); media = m(o, "media"); escala = m(o, "escala"); muro = m(o, "muro"); bajo = m(o, "bajo"); planta = m(o, "planta"); baranda = m(o, "baranda"); brota = o.has("brota") ? o.get("brota").getAsFloat() : 0; riega = null; }
        private static Mezcla m(JsonObject o, String k) { return o.has(k) ? new Mezcla(o.get(k)) : null; }
        boolean es(String t) { return tipo.equals(t); }
    }
    /** Un edificio: de qué grupo sale, qué punto del mapa le toca a su puerta y a dónde mira. */
    public record Solar(String[] de, int x, int z, int giro, int nodo, int dy, boolean siempre) { }
    public record Cosa(BlockPos[] p, BlockState[] b, int x, int z, int giro, int dy) { }
    public record Pila(String[] pieza, int alto, String tapa, int x, int z, int giro, int nodo, int hasta) { }

    final String id, tipo; public final int W, D, nodos, zonas, minimo, tope, margen, agua, cimientos, hundida, bajoMar; final boolean fijo, seca; final String orienta;
    final char[] suelo; final short[] nodo; final Map<Character, Letra> letras = new HashMap<>(); final int[][] cota; final int[] quiere, pesa, zonaX, zonaZ, zonaN; final int[] ea, eb, ek; final byte[] cerro;
    final Map<String, String[]> grupos = new HashMap<>(); final List<Solar> solares = new ArrayList<>(); final List<Cosa> cosas = new ArrayList<>(); final int[][] gente; final String[] quien;
    /** Piezas que se repiten de abajo hacia arriba: escaleras y chimeneas de lo que vive bajo tierra. */ final List<Pila> pilas = new ArrayList<>(); /** Lo hondo: qué zona queda arriba, de a cuánto baja y cuánta roca pide encima. */ final int arriba, paso, techo, masHondo, resta; /** Bocas de galería: x, alto, z y hacia dónde miran. */ final int[][] ramal;

    private static final Map<String, Plano> HAY = new ConcurrentHashMap<>();
    public static Plano de(String id) { return HAY.computeIfAbsent(id, k -> { try { return new Plano(k, lee("planos/" + k)); } catch (RuntimeException e) { LogUtils.getLogger().error("Code Cinis: plano roto: " + k, e); throw e; } }); }
    static JsonObject lee(String n) { try (Reader r = new InputStreamReader(Objects.requireNonNull(Plano.class.getResourceAsStream("/data/codecinis/aldeas/" + n + ".json"), n), StandardCharsets.UTF_8)) { return JsonParser.parseReader(r).getAsJsonObject(); } catch (IOException e) { throw new UncheckedIOException(e); } }
    static BlockState estado(String s) { try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState(); } catch (Exception e) { LogUtils.getLogger().error("Code Cinis: bloque que no existe en un plano: {}", s); return Blocks.AIR.defaultBlockState(); } }

    /** Donde está la puerta de cada pieza, contando desde su esquina. */
    private static volatile Map<String, BlockPos> frentes;
    static BlockPos frente(String pieza) {
        if (frentes == null) { Map<String, BlockPos> m = new HashMap<>(); for (var e : lee("piezas").entrySet()) { JsonObject o = e.getValue().getAsJsonObject(); if (o.has("frente")) { JsonArray a = o.getAsJsonArray("frente"); m.put(e.getKey(), new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt())); } } frentes = m; }
        return frentes.getOrDefault(pieza, BlockPos.ZERO);
    }

    private Plano(String id, JsonObject o) {
        this.id = id; tipo = o.get("tipo").getAsString(); W = o.get("ancho").getAsInt(); D = o.get("largo").getAsInt(); fijo = o.has("fijo"); seca = o.has("seca"); orienta = o.has("orienta") ? o.get("orienta").getAsString() : ""; tope = n(o, "tope", 9); margen = n(o, "margen", 14); agua = n(o, "agua", 12); cimientos = n(o, "cimientos", 0); hundida = n(o, "hundida", 0); minimo = n(o, "minimo", -999); bajoMar = n(o, "bajo_mar", 0);
        suelo = new char[W * D]; JsonArray s = o.getAsJsonArray("suelo"); for (int z = 0; z < D; z++) s.get(z).getAsString().getChars(0, W, suelo, z * W);
        for (var e : o.getAsJsonObject("letras").entrySet()) letras.put(e.getKey().charAt(0), new Letra(e.getValue().getAsJsonObject()));
        // Los nodos vienen por tramos: cuántos seguidos hay de cada uno.
        nodo = new short[W * D]; int[] t = ints(o, "nodo"); for (int i = 0, k = 0; i < t.length; i += 2) for (int j = 0; j < t[i]; j++) nodo[k++] = (short) t[i + 1];
        zonas = n(o, "zonas", 0); nodos = n(o, "nodos", 0); int[] c = ints(o, "cota"); cota = new int[zonas][zonas]; for (int i = 0; i < zonas; i++) System.arraycopy(c, i * zonas, cota[i], 0, zonas);
        quiere = ints(o, "quiere"); pesa = ints(o, "pesa"); int[] e = ints(o, "une"); ea = new int[e.length / 3]; eb = new int[ea.length]; ek = new int[ea.length]; for (int i = 0; i < ea.length; i++) { ea[i] = e[3 * i]; eb[i] = e[3 * i + 1]; ek[i] = e[3 * i + 2]; }
        int[] m = ints(o, "mira"); zonaX = new int[m.length / 3]; zonaZ = new int[zonaX.length]; zonaN = new int[zonaX.length]; for (int i = 0; i < zonaX.length; i++) { zonaN[i] = m[3 * i]; zonaX[i] = m[3 * i + 1]; zonaZ[i] = m[3 * i + 2]; }
        if (o.has("cerro")) { cerro = new byte[W * D]; int[] q = ints(o, "cerro"); for (int i = 0, k = 0; i < q.length; i += 2) for (int j = 0; j < q[i]; j++) cerro[k++] = (byte) q[i + 1]; } else cerro = null;
        if (o.has("grupos")) for (var g : o.getAsJsonObject("grupos").entrySet()) grupos.put(g.getKey(), textos(g.getValue().getAsJsonArray()));
        for (JsonElement q : o.getAsJsonArray("solares")) { JsonObject a = q.getAsJsonObject(); solares.add(new Solar(a.get("de").isJsonArray() ? textos(a.getAsJsonArray("de")) : grupos.get(a.get("de").getAsString()), a.get("x").getAsInt(), a.get("z").getAsInt(), n(a, "g", 0), n(a, "n", -1), n(a, "dy", 0), !a.has("quiza"))); }
        Map<String, JsonArray> mo = new HashMap<>(); if (o.has("motivos")) for (var g : o.getAsJsonObject("motivos").entrySet()) mo.put(g.getKey(), g.getValue().getAsJsonArray()); Map<String, Cosa> hechas = new HashMap<>();
        if (o.has("cosas")) for (JsonElement q : o.getAsJsonArray("cosas")) { JsonArray a = q.getAsJsonArray(); Cosa k = hechas.computeIfAbsent(a.get(0).getAsString(), n -> { JsonArray l = mo.get(n); BlockPos[] p = new BlockPos[l.size()]; BlockState[] b = new BlockState[p.length]; for (int i = 0; i < p.length; i++) { JsonArray v = l.get(i).getAsJsonArray(); p[i] = new BlockPos(v.get(0).getAsInt(), v.get(1).getAsInt(), v.get(2).getAsInt()); b[i] = estado(v.get(3).getAsString()); } return new Cosa(p, b, 0, 0, 0, 0); }); cosas.add(new Cosa(k.p, k.b, a.get(1).getAsInt(), a.get(2).getAsInt(), a.size() > 3 ? a.get(3).getAsInt() : 0, a.size() > 4 ? a.get(4).getAsInt() : 0)); }
        JsonArray g = o.getAsJsonArray("gente"); gente = new int[g.size()][]; quien = new String[gente.length]; for (int i = 0; i < gente.length; i++) { JsonArray a = g.get(i).getAsJsonArray(); quien[i] = a.get(0).getAsString(); gente[i] = new int[]{a.get(1).getAsInt(), a.get(2).getAsInt(), a.size() > 3 ? a.get(3).getAsInt() : 0}; }
        if (o.has("pilas")) for (JsonElement q : o.getAsJsonArray("pilas")) { JsonObject a = q.getAsJsonObject(); pilas.add(new Pila(textos(a.getAsJsonArray("pieza")), a.get("alto").getAsInt(), a.has("tapa") ? a.get("tapa").getAsString() : "", a.get("x").getAsInt(), a.get("z").getAsInt(), n(a, "g", 0), n(a, "n", 0), n(a, "hasta", -1))); }
        JsonObject h = o.has("hondo") ? o.getAsJsonObject("hondo") : null; arriba = h == null ? -1 : h.get("zona").getAsInt(); paso = h == null ? 0 : h.get("paso").getAsInt(); techo = h == null ? 0 : h.get("techo").getAsInt(); masHondo = h == null ? 0 : n(h, "tope", 4); resta = h == null ? 0 : n(h, "resta", 0); JsonArray w = o.has("ramal") ? o.getAsJsonArray("ramal") : new JsonArray(); ramal = new int[w.size()][5]; for (int i = 0; i < ramal.length; i++) for (int j = 0; j < 5; j++) ramal[i][j] = w.get(i).getAsJsonArray().get(j).getAsInt();
    }
    private static int n(JsonObject o, String k, int si) { return o.has(k) ? o.get(k).getAsInt() : si; }
    private static int[] ints(JsonObject o, String k) { if (!o.has(k)) return new int[0]; JsonArray a = o.getAsJsonArray(k); int[] r = new int[a.size()]; for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsInt(); return r; }
    private static String[] textos(JsonArray a) { String[] r = new String[a.size()]; for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsString(); return r; }
    Letra letra(int i) { return letras.get(suelo[i]); }
    static ResourceLocation lugar(String s) { return new ResourceLocation(s.contains(":") ? s : CodeCinis.ID + ":" + s); }
}
