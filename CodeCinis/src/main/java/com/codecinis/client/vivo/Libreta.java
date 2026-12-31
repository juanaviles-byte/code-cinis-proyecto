package com.codecinis.client.vivo;

import com.codecinis.core.vivo.*;
import com.google.gson.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.FlowingFluid;

/** Lo escrito en {@code vivo.json}, y que es cada bloque y cada bioma segun eso. Cada cosa se averigua una vez y se guarda. */
final class Libreta {
    static final String[] ESPECIE = {"pardo", "rojo", "carmesi", "torcido", "penumbra"};
    record Gesto(int gesto, int color, float fuerza) { }
    static final List<Regla> REGLAS = new ArrayList<>(); private static final Map<String, Integer> FAMILIA = new LinkedHashMap<>(); private static final Map<String, List<String>> BIOMAS = new LinkedHashMap<>(); private static final Map<String, String> SETAS = new HashMap<>(), GIGANTES = new HashMap<>(), FLECOS = new HashMap<>(); /** Las que se mecen. */ private static final Set<String> PLANTAS = new HashSet<>(); private static final Map<String, Integer> CORRUPTOS = new HashMap<>(); private static final Map<String, Map<String, Gesto>> CONJUROS = new HashMap<>(); static final Map<String, Gesto> SENALES = new HashMap<>();
    private static final Map<BlockState, Clase> CLASES = new IdentityHashMap<>(); private static final Map<Holder<Biome>, Integer> SABIDOS = new IdentityHashMap<>(); private static final Map<Block, Integer> MALOS = new IdentityHashMap<>(); private static final Clase AIRE = new Clase(); static { AIRE.aire = true; }
    private static final RandomSource R = RandomSource.create(3);
    private Libreta() { }

    static boolean lee(ResourceManager m) {
        olvida(); REGLAS.clear(); FAMILIA.clear(); BIOMAS.clear(); SETAS.clear(); GIGANTES.clear(); FLECOS.clear(); CORRUPTOS.clear(); PLANTAS.clear(); CONJUROS.clear(); SENALES.clear();
        try (Reader r = m.openAsReader(ResourceLocation.fromNamespaceAndPath("codecinis", "vivo.json"))) {
            JsonObject j = JsonParser.parseReader(r).getAsJsonObject(); for (var e : j.getAsJsonObject("biomas").entrySet()) { FAMILIA.put(e.getKey(), FAMILIA.size()); List<String> l = new ArrayList<>(); for (JsonElement x : e.getValue().getAsJsonArray()) l.add(x.getAsString()); BIOMAS.put(e.getKey(), l); }
            for (var e : j.getAsJsonObject("setas").entrySet()) SETAS.put(e.getKey(), e.getValue().getAsString()); for (var e : j.getAsJsonObject("gigantes").entrySet()) GIGANTES.put(e.getKey(), e.getValue().getAsString()); for (var e : j.getAsJsonObject("flecos").entrySet()) FLECOS.put(e.getKey(), e.getValue().getAsString()); for (var e : j.getAsJsonObject("corruptos").entrySet()) CORRUPTOS.put(e.getKey(), e.getValue().getAsInt());
            for (JsonElement x : j.getAsJsonArray("plantas")) PLANTAS.add(x.getAsString()); for (var e : j.getAsJsonObject("conjuros").entrySet()) { Map<String, Gesto> q = new HashMap<>(); for (var x : e.getValue().getAsJsonObject().entrySet()) q.put(x.getKey(), gesto(x.getValue().getAsJsonArray())); CONJUROS.put(e.getKey(), q); } for (var e : j.getAsJsonObject("senales").entrySet()) SENALES.put(e.getKey(), gesto(e.getValue().getAsJsonArray()));
            for (JsonElement e : j.getAsJsonArray("reglas")) { if (REGLAS.size() >= Regla.CABEN) throw new IllegalArgumentException("mas de " + Regla.CABEN + " reglas"); REGLAS.add(Regla.lee(e.getAsJsonObject(), REGLAS.size(), FAMILIA)); } return true;
        } catch (IOException | RuntimeException e) { com.mojang.logging.LogUtils.getLogger().error("Code Cinis: no se pudo leer vivo.json; el mundo queda como siempre", e); REGLAS.clear(); return false; }
    }
    private static Gesto gesto(JsonArray a) { int g = Regla.GESTOS.indexOf(a.get(0).getAsString()); if (g < 0) throw new IllegalArgumentException("no hay gesto " + a.get(0)); return new Gesto(g, Integer.parseInt(a.get(1).getAsString().substring(1), 16), a.size() > 2 ? a.get(2).getAsFloat() : 1); }
    static void olvida() { CLASES.clear(); SABIDOS.clear(); MALOS.clear(); }
    /** Lo que hace un conjuro de ese pilar en ese bioma. */
    static Gesto conjuro(String pilar, int bioma) { Map<String, Gesto> q = CONJUROS.get(pilar); if (q == null) return SENALES.getOrDefault("CONJURO", new Gesto(0, 0xFFFFFF, 1)); for (var e : FAMILIA.entrySet()) if (e.getValue() == bioma && q.containsKey(e.getKey())) return q.get(e.getKey()); return q.get("*"); }

    /** Los bloques cuyo dibujo se aparta cuando el vivo ya esta puesto. */ static Set<Block> aparte(boolean matas) { Set<Block> s = Collections.newSetFromMap(new IdentityHashMap<>()); for (String id : SETAS.keySet()) BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).ifPresent(s::add); if (matas) for (String id : PLANTAS) BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).ifPresent(s::add); return s; }

    // ------------------------------------------------------------------ bloques

    static Clase de(BlockState s) { if (s.isAir()) return AIRE; Clase c = CLASES.get(s); if (c == null) CLASES.put(s, c = saca(s)); return c; }
    /** Cuanto ensucia a su alrededor, en bloques; 0 si nada. */ static int malo(BlockState s) { return MALOS.computeIfAbsent(s.getBlock(), b -> CORRUPTOS.getOrDefault(BuiltInRegistries.BLOCK.getKey(b).toString(), 0)); }
    private static int especie(Map<String, String> m, String id) { return Arrays.asList(ESPECIE).indexOf(m.getOrDefault(id, "")); }
    private static Clase saca(BlockState s) {
        Clase c = new Clase(); c.es = s; Block b = s.getBlock(); String id = BuiltInRegistries.BLOCK.getKey(b).toString(); var f = s.getFluidState(); c.agua = f.is(FluidTags.WATER); c.lava = f.is(FluidTags.LAVA); boolean liquido = b instanceof LiquidBlock; c.cae = liquido && c.agua && f.hasProperty(FlowingFluid.FALLING) && f.getValue(FlowingFluid.FALLING);
        try { var q = s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); c.alto = q.isEmpty() ? 1 : (float) Math.min(1, q.max(Direction.Axis.Y)); c.solido = !liquido && s.blocksMotion(); c.suelo = c.solido && s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) && !s.is(BlockTags.LEAVES); } catch (RuntimeException e) { c.solido = s.blocksMotion(); }
        if (b instanceof AbstractFurnaceBlock) c.frente = switch (s.getValue(HorizontalDirectionalBlock.FACING)) { case EAST -> 0; case WEST -> 1; case SOUTH -> 2; default -> 3; }; if (b instanceof AbstractFurnaceBlock) c.frente = switch (s.getValue(HorizontalDirectionalBlock.FACING)) { case EAST -> 0; case WEST -> 1; case SOUTH -> 2; default -> 3; }; c.tallo = b == Blocks.MUSHROOM_STEM || id.endsWith("mushgloom_stem"); c.piedra = c.suelo && s.is(BlockTags.MINEABLE_WITH_PICKAXE); c.yunque = s.is(BlockTags.ANVIL); c.seta = especie(SETAS, id); c.planta = PLANTAS.contains(id); c.gigante = especie(GIGANTES, id); if (c.gigante < 0) { c.gigante = especie(FLECOS, id); c.flecos = c.gigante >= 0; } boolean pinta = false; List<Regla> l = new ArrayList<>();
        for (Regla r : REGLAS) if (toca(r, s, id, c, liquido)) { l.add(r); pinta |= r.tinte || r.color == null && c.seta < 0 && c.gigante < 0; } c.reglas = l.isEmpty() ? Clase.NINGUNA : l.toArray(new Regla[0]); if (pinta) c.colores = colores(s); return c;
    }
    private static boolean toca(Regla r, BlockState s, String id, Clase c, boolean liquido) {
        if (!r.si.isEmpty()) { String[] q = r.si.split("="); boolean esta = false; for (Property<?> p : s.getProperties()) if (p.getName().equals(q[0]) && s.getValue(p).toString().equals(q[1])) esta = true; if (!esta) return false; }
        for (String d : r.de) if (switch (d) { case "@seta" -> c.seta >= 0; case "@gigante" -> c.gigante >= 0 && !c.flecos; case "@agua" -> liquido && c.agua && !c.cae; case "@agua_cae" -> c.cae; case "@suelo" -> c.suelo; case "@piedra" -> c.piedra; case "@lava" -> liquido && c.lava; case "@horno" -> s.getBlock() instanceof AbstractFurnaceBlock && s.getValue(BlockStateProperties.LIT); default -> d.startsWith("#") ? s.is(TagKey.create(Registries.BLOCK, ResourceLocation.parse(d.substring(1)))) : d.equals(id); }) return true;
        return false;
    }
    /** Dieciseis colores de su dibujo. De una mena, los que no son piedra. */
    private static int[] colores(BlockState s) {
        TextureAtlasSprite t = null; var m = Minecraft.getInstance().getBlockRenderer().getBlockModel(s); for (Direction d : new Direction[] {Direction.UP, null, Direction.NORTH}) { var q = m.getQuads(s, d, R); if (!q.isEmpty()) { t = q.get(0).getSprite(); break; } } if (t == null) t = m.getParticleIcon(); int w = t.contents().width(), h = t.contents().height(); boolean mena = s.is(net.minecraftforge.common.Tags.Blocks.ORES), flor = s.is(BlockTags.SMALL_FLOWERS) || s.is(BlockTags.TALL_FLOWERS); int[] o = new int[16]; int n = 0; float corte = mena ? 60 : -1;
        for (int k = 0; k < 600 && n < 16; k++) { int z = t.getPixelRGBA(0, R.nextInt(w), R.nextInt(h)), r = z & 255, g = z >> 8 & 255, b = z >> 16 & 255; if ((z >>> 24) < 60 || flor && k < 500 && g >= r && g >= b) continue; if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < corte) { corte -= .12F; continue; } o[n++] = r << 16 | g << 8 | b; } if (n == 0) o[n++] = 0x9A948C; for (; n < 16; n++) o[n] = o[n / 2]; return o;
    }
    /** Las hojas de una mata tal como las pone el juego, con su corrimiento y su tinte. De cada par de caras espalda con espalda basta una. */
    static void mata(ClientLevel l, Clase c, BlockPos p, float sx, float sy, float sz, int luz, Hojas h) {
        BlockState s = (BlockState) c.es; Minecraft m = Minecraft.getInstance(); R.setSeed(s.getSeed(p)); var q = m.getBlockRenderer().getBlockModel(s).getQuads(s, null, R, net.minecraftforge.client.model.data.ModelData.EMPTY, null); if (q.isEmpty()) return; var o = s.getOffset(l, p); boolean arriba = s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER; int sem = Semilla.de(p.getX(), arriba ? p.getY() - 1 : p.getY(), p.getZ(), 3) & 0xFFFF, tinte = -2; float px = .5F + (float) o.x, pz = .5F + (float) o.z, antes = Float.NaN;
        for (var b : q) {
            int[] a = b.getVertices(); int n = a.length / 4; float suma = 0; for (int i = 0; i < 4; i++) suma += Float.intBitsToFloat(a[i * n]) * 3 + Float.intBitsToFloat(a[i * n + 1]) * 7 + Float.intBitsToFloat(a[i * n + 2]) * 13; if (Math.abs(suma - antes) < 1e-3F) continue; antes = suma; int t = -1; if (b.isTinted()) { if (tinte == -2) tinte = m.getBlockColors().getColor(s, l, p, b.getTintIndex()); t = tinte == -1 ? -1 : 0xFF000000 | tinte; }
            for (int i = 0; i < 4; i++) { float x = Float.intBitsToFloat(a[i * n]), y = Float.intBitsToFloat(a[i * n + 1]), z = Float.intBitsToFloat(a[i * n + 2]), alto = Math.max(0, y) + (arriba ? 1 : 0); h.punta(sx + x + (float) o.x, sy + y + (float) o.y, sz + z + (float) o.z, t, Math.round(Float.intBitsToFloat(a[i * n + 4]) * 65535), Math.round(Float.intBitsToFloat(a[i * n + 5]) * 65535), Math.round(px * 128) << 8 | Math.round(pz * 128), sem, luz, Seta.MATA, Math.min(255, Math.round(alto * 127.5F)), Math.min(255, Math.round(alto * 100))); }
        }
    }
    static int color(ClientLevel l, Clase c, BlockPos p, int semilla) { if (c.colores == null) return 0x9A948C; int k = c.colores[semilla >>> 5 & 15]; BlockState s = (BlockState) c.es; int z = Minecraft.getInstance().getBlockColors().getColor(s, l, p, 0); if (z == -1) return k; return (k >> 16 & 255) * (z >> 16 & 255) / 255 << 16 | (k >> 8 & 255) * (z >> 8 & 255) / 255 << 8 | (k & 255) * (z & 255) / 255; }

    // ------------------------------------------------------------------ biomas

    static int familia(ClientLevel l, BlockPos p) { Holder<Biome> h = l.getBiome(p); Integer k = SABIDOS.get(h); if (k == null) SABIDOS.put(h, k = busca(l, h)); return k; }
    private static int busca(ClientLevel l, Holder<Biome> h) {
        String id = h.unwrapKey().map(q -> q.location().toString()).orElse(""), dim = "dim:" + l.dimension().location(); for (var e : BIOMAS.entrySet()) for (String s : e.getValue()) if (s.equals(id)) return FAMILIA.get(e.getKey());
        for (var e : BIOMAS.entrySet()) for (String s : e.getValue()) if (s.equals(dim) || s.startsWith("#") && h.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(s.substring(1))))) return FAMILIA.get(e.getKey());
        // Un bioma de otro mod: por lo que dice de si mismo.
        Biome b = h.value(); String q = null; if (h.is(BiomeTags.IS_FOREST)) q = "bosque"; else if (h.is(BiomeTags.IS_TAIGA)) q = "taiga"; else if (h.is(BiomeTags.IS_MOUNTAIN) || h.is(BiomeTags.IS_HILL)) q = "montana"; else if (h.is(BiomeTags.IS_BEACH)) q = "playa"; else if (h.is(BiomeTags.IS_RIVER)) q = "rio"; else if (h.is(BiomeTags.IS_NETHER)) q = "yermo"; else if (b.getBaseTemperature() < .15F) q = "nieve"; else if (b.getBaseTemperature() > 1.5F) q = "desierto"; else q = "pradera"; return FAMILIA.getOrDefault(q, -1);
    }
    static int familia(String n) { return FAMILIA.getOrDefault(n, -1); }
}
