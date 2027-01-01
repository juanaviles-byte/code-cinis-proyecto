package com.codecinis.animales;

import com.codecinis.core.animales.Tierra;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * De donde es cada animal o monstruo, y que le ha ido haciendo el lugar. Nace con el pelo de su tierra; una cria saca el de su madre, el de su padre o el
 * del lugar; si vive mucho en otra parte, lo muda; y cerca de lo corrupto se le va metiendo, y lejos se le quita. Es solo como se ve: no
 * cambia su vida, lo que da ni como se porta con nadie.
 */
public final class Animales {
    public static final String GUARDA = "codecinis_animal"; /** Cada cuanto se revisa a uno. */ static final int CADA = 100; /** Revisiones viviendo en otra tierra para mudar: tres dias, mas o menos segun cada uno. */ static final int MUDA = 720;
    private static final Set<String> SON = Set.of("cow", "mooshroom", "pig", "sheep", "chicken", "horse", "donkey", "mule", "llama", "trader_llama", "camel", "goat", "rabbit", "wolf", "fox", "cat", "ocelot", "panda", "polar_bear", "parrot", "turtle", "bee", "bat", "frog", "tadpole", "axolotl", "squid", "glow_squid", "dolphin", "cod", "salmon", "pufferfish", "tropical_fish", "sniffer", "strider", "skeleton_horse", "zombie_horse");
    /** Los demas: se reconocen de lejos, asi que el lugar les manda menos. */ private static final Set<String> MONSTRUOS = Set.of("zombie", "husk", "drowned", "zombie_villager", "skeleton", "stray", "wither_skeleton", "creeper", "spider", "cave_spider", "enderman", "endermite", "silverfish", "slime", "magma_cube", "ghast", "blaze", "phantom", "guardian", "elder_guardian", "hoglin", "zoglin", "piglin", "piglin_brute", "zombified_piglin", "ravager", "shulker", "iron_golem");
    /** La gente no cambia de piel: solo se embarra, se moja y se nieva. */ private static final Set<String> GENTE = Set.of("villager", "wandering_trader", "pillager", "vindicator", "evoker", "illusioner", "witch");
    private static final Map<EntityType<?>, Boolean> ES = new IdentityHashMap<>();
    private Animales() { }
    public static boolean es(EntityType<?> t) { return ES.computeIfAbsent(t, k -> { ResourceLocation r = BuiltInRegistries.ENTITY_TYPE.getKey(k); return r.getNamespace().equals("minecraft") && nombres().contains(r.getPath()); }); }
    public static boolean es(Entity e) { return e instanceof Mob && es(e.getType()); }
    private static Set<String> todos; public static Set<String> nombres() { if (todos == null) { Set<String> t = new LinkedHashSet<>(SON); t.addAll(MONSTRUOS); t.addAll(GENTE); todos = t; } return todos; }
    /** Cuanto manda el lugar en su piel: nada en la gente. */ public static float fuerza(EntityType<?> t) { String n = BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath(); return GENTE.contains(n) ? 0 : n.equals("iron_golem") ? .45F : MONSTRUOS.contains(n) ? .74F : 1; }

    public static void conecta(IEventBus bus) { MinecraftForge.EVENT_BUS.register(Animales.class); }

    // ------------------------------------------------------------------ de que tierra es un lugar
    private static final Map<Holder<Biome>, Tierra> SABE = new WeakHashMap<>();
    private static TagKey<Biome> t(String s) { return TagKey.create(Registries.BIOME, ResourceLocation.parse(s)); }
    private static final TagKey<Biome> CIELO = t("aether:is_aether"), CREPUSCULO = t("twilightforest:is_twilight"), SECO = t("forge:is_dry/overworld");
    public static Tierra tierra(Level l, BlockPos p) {
        Holder<Biome> h = l.getBiome(p); Tierra t; synchronized (SABE) { t = SABE.get(h); if (t == null) SABE.put(h, t = busca(l, h)); } return t;
    }
    private static Tierra busca(Level l, Holder<Biome> h) {
        String d = l.dimension().location().toString(), n = h.unwrapKey().map(k -> k.location().getPath()).orElse(""); boolean de = h.unwrapKey().map(k -> k.location().getNamespace().equals("minecraft")).orElse(false); if (d.equals("twilightforest:twilight_forest") || h.is(CREPUSCULO)) return n.contains("snow") || n.contains("glacier") ? Tierra.NIEVE : Tierra.CREPUSCULO; if (d.startsWith("aether:") || h.is(CIELO)) return Tierra.CIELO;
        if (de) switch (n) { case "crimson_forest": return Tierra.CARMESI; case "warped_forest": return Tierra.TORCIDO; case "soul_sand_valley": return Tierra.ALMAS; case "basalt_deltas": return Tierra.BASALTO; case "mushroom_fields": return Tierra.HONGAL; case "flower_forest": case "sunflower_plains": case "meadow": return Tierra.FLORES; case "birch_forest": case "old_growth_birch_forest": return Tierra.ABEDUL; case "dark_forest": return Tierra.OSCURO; case "cherry_grove": return Tierra.CEREZAL; case "lush_caves": return Tierra.FRONDOSA; case "dripstone_caves": return Tierra.GOTEO; case "deep_dark": return Tierra.PROFUNDA; case "swamp": case "mangrove_swamp": return Tierra.PANTANO; case "stony_peaks": case "windswept_hills": case "windswept_gravelly_hills": case "stony_shore": return Tierra.MONTANA; case "desert": return Tierra.DESIERTO; default: }
        if (h.is(BiomeTags.IS_NETHER)) return Tierra.YERMO; if (h.is(BiomeTags.IS_END)) return Tierra.FIN; float c = h.value().getBaseTemperature(); if (c < .15F && !h.is(BiomeTags.IS_OCEAN)) return Tierra.NIEVE; if (h.is(BiomeTags.IS_BADLANDS)) return Tierra.ROJIZA; if (h.is(BiomeTags.IS_SAVANNA)) return Tierra.SABANA; if (h.is(BiomeTags.IS_JUNGLE)) return Tierra.JUNGLA; if (h.is(BiomeTags.IS_TAIGA)) return Tierra.TAIGA; if (h.is(BiomeTags.IS_OCEAN)) return Tierra.OCEANO; if (h.is(BiomeTags.IS_RIVER)) return Tierra.RIO; if (h.is(BiomeTags.IS_BEACH)) return Tierra.PLAYA; if (h.is(BiomeTags.IS_MOUNTAIN) || h.is(BiomeTags.IS_HILL)) return Tierra.MONTANA; if (h.is(BiomeTags.IS_FOREST)) return Tierra.BOSQUE; return c > 1.5F ? Tierra.DESIERTO : Tierra.PRADERA;
    }

    // ------------------------------------------------------------------ lo que lleva cada uno
    /** o: su tierra; n: cuanto lleva en la otra, y cual es; c: lo corrupto, de 0 a 100. */
    private static CompoundTag de(Entity e) { return e.getPersistentData().getCompound(GUARDA); }
    public static boolean tiene(Entity e) { return e.getPersistentData().contains(GUARDA); }
    public static Tierra origen(Entity e) { return Tierra.de(de(e).getInt("o")); } public static int corrupto(Entity e) { return de(e).getInt("c"); }
    /** De 0 a 3, como se ve. */ public static int grado(int c) { return c < 15 ? 0 : c < 45 ? 1 : c < 80 ? 2 : 3; }
    public static void pon(Entity e, Tierra o, int c) { CompoundTag t = de(e); int antes = t.getInt("o"), g = grado(t.getInt("c")); boolean era = tiene(e); t.putInt("o", o.ordinal()); t.putInt("c", Math.max(0, Math.min(100, c))); e.getPersistentData().put(GUARDA, t); if (!e.level().isClientSide && (!era || antes != o.ordinal() || g != grado(t.getInt("c")))) Hilo.aTodos(e, "animal", dice(e)); }
    private static CompoundTag dice(Entity e) { CompoundTag t = new CompoundTag(); t.putInt("i", e.getId()); t.putByte("o", (byte) de(e).getInt("o")); t.putByte("c", (byte) grado(de(e).getInt("c"))); return t; }

    @SubscribeEvent public static void alEntrar(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !es(e.getEntity())) return; Mob m = (Mob) e.getEntity();
        // Al entrar puede que su trozo todavia se este cargando: la tierra se mira en su primer paso, no aqui.
        if (m instanceof Animal a && a.getNavigation() != null) a.goalSelector.addGoal(5, new Costumbre(a)); /* lo mismo que pasear: no lo interrumpe un paseo, si el miedo, la comida o su cria */
    }
    @SubscribeEvent public static void alNacer(BabyEntitySpawnEvent e) {
        AgeableMob c = e.getChild(); if (c == null || !es(c) || !(e.getParentA().level() instanceof ServerLevel l)) return; int r = l.random.nextInt(100); pon(c, r < 45 && tiene(e.getParentA()) ? origen(e.getParentA()) : r < 90 && tiene(e.getParentB()) ? origen(e.getParentB()) : tierra(l, e.getParentA().blockPosition()), 0);
    }
    @SubscribeEvent public static void alVerse(PlayerEvent.StartTracking e) { Entity x = e.getTarget(); if (e.getEntity() instanceof ServerPlayer p && es(x)) { primera(x); Hilo.a(p, "animal", dice(x)); } }
    private static void primera(Entity x) { if (!tiene(x)) pon(x, tierra(x.level(), x.blockPosition()), 0); }

    @SubscribeEvent public static void alVivir(LivingEvent.LivingTickEvent e) {
        LivingEntity x = e.getEntity(); if (x.level().isClientSide || (x.tickCount + x.getId()) % CADA != 0 || !es(x)) return; primera(x); revisa((ServerLevel) x.level(), x);
    }
    /** Una revision: lo que el lugar le hace en cinco segundos. */
    public static void revisa(ServerLevel l, LivingEntity x) {
        primera(x); CompoundTag t = de(x); int o = t.getInt("o"), c = t.getInt("c"); boolean mal = cercaDeLoCorrupto(l, x.blockPosition()); int sera = mal ? c + 3 + l.random.nextInt(3) : c - (l.random.nextInt(2)); Tierra aqui = tierra(l, x.blockPosition()); int lleva = t.getInt("n");
        // Cada uno muda a su ritmo: a algunos les toma dos dias y a otros cuatro.
        if (aqui.ordinal() == o) lleva = Math.max(0, lleva - 2); else if (t.getInt("h") != aqui.ordinal() && lleva > 0) lleva -= 3; else { t.putInt("h", aqui.ordinal()); lleva++; } int hace = MUDA * (70 + (int) Long.remainderUnsigned(x.getUUID().getLeastSignificantBits(), 65)) / 100; boolean muda = lleva >= hace; t.putInt("n", muda ? 0 : Math.max(0, lleva)); x.getPersistentData().put(GUARDA, t); pon(x, muda ? aqui : Tierra.de(o), sera);
    }

    // ------------------------------------------------------------------ lo corrupto
    /** Los mismos bloques que ensucian el mundo vivo, y hasta donde llegan. */
    private static final Map<String, Integer> MALOS = Map.of("minecraft:crying_obsidian", 7, "minecraft:nether_portal", 6, "minecraft:sculk_catalyst", 9, "minecraft:sculk_shrieker", 6, "minecraft:wither_rose", 5, "minecraft:wither_skeleton_skull", 6);
    private static final Map<Block, Integer> MALO = new IdentityHashMap<>(); private record Tramo(long hasta, List<int[]> son) { } private static final Map<ResourceLocation, Map<Long, Tramo>> TRAMOS = new HashMap<>();
    private static int malo(Block b) { return MALO.computeIfAbsent(b, k -> MALOS.getOrDefault(BuiltInRegistries.BLOCK.getKey(k).toString(), 0)); }
    /** Pregunta a cada tramo si tiene alguno; casi siempre dice que no. Lo que se supo vale diez segundos. */
    public static boolean cercaDeLoCorrupto(ServerLevel l, BlockPos b) {
        Map<Long, Tramo> sabe = TRAMOS.computeIfAbsent(l.dimension().location(), k -> new HashMap<>()); long ya = l.getGameTime(); if (sabe.size() > 2000) sabe.clear();
        for (int x = b.getX() - 9 >> 4; x <= b.getX() + 9 >> 4; x++) for (int z = b.getZ() - 9 >> 4; z <= b.getZ() + 9 >> 4; z++) for (int y = b.getY() - 9 >> 4; y <= b.getY() + 9 >> 4; y++) {
            long k = SectionPos.asLong(x, y, z); Tramo t = sabe.get(k); if (t == null || t.hasta < ya || t.hasta > ya + 400) { List<int[]> r = mira(l, x, y, z); if (r == null) continue; sabe.put(k, t = new Tramo(ya + 200, r)); } for (int[] q : t.son) if (b.distToCenterSqr(q[0] + .5, q[1] + .5, q[2] + .5) < (q[3] + 1) * (q[3] + 1)) return true;
        } return false;
    }
    private static List<int[]> mira(ServerLevel l, int x, int y, int z) { LevelChunk c = l.getChunkSource().getChunkNow(x, z); int i = l.getSectionIndexFromSectionY(y); if (c == null) return null; if (i < 0 || i >= l.getSectionsCount()) return List.of(); LevelChunkSection s = c.getSection(i); if (s.hasOnlyAir() || !s.maybeHas(q -> malo(q.getBlock()) > 0)) return List.of(); List<int[]> r = new ArrayList<>(); for (int a = 0; a < 4096 && r.size() < 64; a++) { int m = malo(s.getBlockState(a & 15, a >> 8, a >> 4 & 15).getBlock()); if (m > 0) r.add(new int[] {(x << 4) + (a & 15), (y << 4) + (a >> 8), (z << 4) + (a >> 4 & 15), m}); } return r; }
    @SubscribeEvent public static void alParar(net.minecraftforge.event.server.ServerStoppedEvent e) { TRAMOS.clear(); synchronized (SABE) { SABE.clear(); } }
}
