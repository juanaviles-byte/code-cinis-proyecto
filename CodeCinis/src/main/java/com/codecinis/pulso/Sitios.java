package com.codecinis.pulso;

import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.*;

/** Los cuatro lugares: cual pisa, que nota leyo y hacia donde tira el hilo. */
public final class Sitios {
    /** En el orden de los textos: la Casa de Espera, el Pozo Granate, la Sala de los Hilos y el Molino sin Viento. */
    static final String[] SON = {"hravgard", "skuldrim", "ysgrald", "krohmdal"};
    private Sitios() { }
    private static Holder<Structure> de(ServerLevel l, int i) { return l.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("codecinis", SON[i]))).orElse(null); }

    /** Cada dos segundos, y solo si el pedazo de mundo donde esta tiene algo levantado. */
    static void mira(ServerPlayer p, Pulso.V v) {
        ServerLevel l = p.serverLevel(); String aqui = ""; if (l.structureManager().hasAnyStructureAt(p.blockPosition())) for (int i = 0; i < 4; i++) { Holder<Structure> s = de(l, i); if (s != null && l.structureManager().getStructureAt(p.blockPosition(), s.value()).isValid()) { aqui = SON[i]; if ((v.lugares >> i & 1) == 0) { v.lugares |= 1 << i; Pulso.guarda(p); Pulso.cuenta(p); Pulso.di(p, "llega." + aqui); Memoria.confirma(p, "lugar_del_pulso", null, aqui); } break; } }
        if (!aqui.isEmpty() && !aqui.equals(v.aqui)) Pulso.dice(p, aqui); v.aqui = aqui;
    }
    static void lee(ServerPlayer p, int n) { Pulso.V v = Pulso.de(p); Pulso.suena(p, SoundEvents.BOOK_PAGE_TURN, 1, 1); CompoundTag t = new CompoundTag(); t.putString("c", "codecinis.pulso.nota." + SON[n]); Hilo.a(p, "pulso_dice", t); if ((v.notas >> n & 1) == 0) { v.notas |= 1 << n; Pulso.guarda(p); Pulso.cuenta(p); } }
    // ------------------------------------------------------------------ hacia donde tira el hilo

    /** Una busqueda en curso: va por anillos de celdas, en un hilo aparte, como cuando nace el terreno. No carga ni crea ningun trozo de mundo. */
    private static final class Busca { final ServerLevel l; final int cx, cz, faltan; boolean pista; int r, i; BlockPos mejor; double d = Double.MAX_VALUE; volatile boolean deja; java.util.concurrent.CompletableFuture<Boolean> va; Busca(ServerLevel l, BlockPos b, int faltan) { this.l = l; cx = b.getX() >> 4; cz = b.getZ() >> 4; this.faltan = faltan; } }
    private static final Map<UUID, Busca> VAN = new HashMap<>(); private static final int ANILLOS = 9;
    /** Cuanto tardo la ultima, para las pruebas. */ public static volatile long tardo;

    /** Que edificio naceria en ese trozo, con el mismo sorteo que usa Minecraft. Menos uno: ninguno. */
    private static int nace(ServerLevel l, StructureSet q, ChunkPos k) {
        List<StructureSet.StructureSelectionEntry> son = new ArrayList<>(q.structures()); net.minecraft.world.level.levelgen.WorldgenRandom r = new net.minecraft.world.level.levelgen.WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(0)); var g = l.getChunkSource().getGenerator(); r.setLargeFeatureSeed(l.getSeed(), k.x, k.z); int peso = 0; for (var e : son) peso += e.weight();
        while (!son.isEmpty()) { int j = r.nextInt(peso), n = 0; for (var e : son) { j -= e.weight(); if (j < 0) break; n++; } var e = son.remove(n); peso -= e.weight(); Structure s = e.structure().value();
            if (s.findValidGenerationPoint(new Structure.GenerationContext(l.registryAccess(), g, g.getBiomeSource(), l.getChunkSource().randomState(), l.getStructureManager(), l.getSeed(), k, l, s.biomes()::contains)).isPresent()) { String c = e.structure().unwrapKey().map(x -> x.location().getPath()).orElse(""); for (int i = 0; i < 4; i++) if (SON[i].equals(c)) return i; return -1; } } return -1;
    }
    /** Un mundo de antes ya tiene terreno hecho sin estos lugares: ahi no hay nada que buscar. Se lee del disco, en el hilo de la busqueda. */
    private static boolean puede(ServerLevel l, ChunkPos k, int cual) {
        CompoundTag t; try { t = l.getChunkSource().chunkMap.read(k).get(5, java.util.concurrent.TimeUnit.SECONDS).orElse(null); } catch (Exception x) { return true; } if (t == null) return true; String s = t.getString("Status"); if (s.isEmpty() || s.endsWith("empty")) return true;
        String id = "codecinis:" + SON[cual]; CompoundTag e = t.getCompound("structures").getCompound("starts"); return e.contains(id) && !"INVALID".equals(e.getCompound(id).getString("id"));
    }
    private static StructureSet todos(ServerLevel l) { return l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(ResourceLocation.fromNamespaceAndPath("codecinis", "pulso")); }
    /** Mira la celda que sigue. Verdadero si ya no hay mas que mirar. */
    private static boolean paso(Busca v) {
        StructureSet q = todos(v.l); if (q == null || !(q.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement e)) return true; int lado = v.r * 2, cuantas = Math.max(1, lado * 4);
        // Cada anillo se recorre entero antes de elegir: el mas cercano puede ser el ultimo.
        if (v.i >= cuantas) { v.i = 0; return v.mejor != null || ++v.r > ANILLOS; }
        int k = v.i++, a = lado == 0 ? 0 : k % lado, x = lado == 0 ? 0 : switch (k / lado) { case 0 -> -v.r + a; case 1 -> v.r; case 2 -> v.r - a; default -> -v.r; }, z = lado == 0 ? 0 : switch (k / lado) { case 0 -> -v.r; case 1 -> -v.r + a; case 2 -> v.r; default -> v.r - a; };
        ChunkPos c = e.getPotentialStructureChunk(v.l.getSeed(), v.cx + x * e.spacing(), v.cz + z * e.spacing()); int n = nace(v.l, q, c); if (n < 0 || (v.faltan >> n & 1) == 0 || !puede(v.l, c, n)) return false;
        double d = Math.pow(c.x - v.cx, 2) + Math.pow(c.z - v.cz, 2); if (d < v.d) { v.d = d; v.mejor = c.getMiddleBlockPosition(0); } return false;
    }
    /** El hilo tira hacia el lugar mas cercano que falta. A pedido y de a uno por jugador. */
    static void busca(ServerPlayer p) {
        if (VAN.containsKey(p.getUUID())) { Pulso.di(p, "busca.espera"); return; } int hay = 0; StructureSet q = todos(p.serverLevel()); if (q != null) for (var x : q.structures()) for (int i = 0; i < 4; i++) if (x.structure().is(ResourceLocation.fromNamespaceAndPath("codecinis", SON[i]))) hay |= 1 << i; int faltan = hay & ~Pulso.de(p).lugares; if (faltan == 0) { Pulso.di(p, "busca.todos"); return; } if (p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) { Pulso.di(p, "busca.nada"); return; }
        Pulso.di(p, "busca.va"); busca(p, faltan, false);
    }
    private static void busca(ServerPlayer p, int faltan, boolean pista) {
        Busca v = new Busca(p.serverLevel(), p.blockPosition(), faltan); v.pista = pista; v.va = java.util.concurrent.CompletableFuture.supplyAsync(() -> { long ya = System.nanoTime(); while (!v.deja && !paso(v)) { } tardo = System.nanoTime() - ya; return true; }, net.minecraft.Util.backgroundExecutor()).exceptionally(x -> { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: la busqueda del hilo no termino: {}", x.toString()); return false; }); VAN.put(p.getUUID(), v);
    }
    // ------------------------------------------------------------------ la pista

    private static final String PISTA = "pulso_pista";
    /** Desde el quinto dia, un vecino cuenta de un lugar solo, y el libro lo anota en la Cronica: para donde queda. Una vez en la vida. */
    static void pista(ServerPlayer p) {
        if (p.tickCount % 200 != 7 || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD || p.level().isNight() || VAN.containsKey(p.getUUID()) || Pulso.tiene(p) || (Pulso.de(p).lugares & 1) != 0 || com.codecinis.magic.Fights.recent(p)) return; int hoy = Memoria.dia(p.server); CompoundTag t = Hilo.lee(p, PISTA); if (t.getBoolean("ya") || hoy < 5 || t.contains("dia") && hoy < t.getInt("dia")) return;
        if (p.level().getEntitiesOfClass(net.minecraft.world.entity.npc.AbstractVillager.class, p.getBoundingBox().inflate(6, 3, 6), q -> !q.isBaby() && !q.isSleeping()).isEmpty()) return; busca(p, 1, true);
    }
    /** Lo que hallo, en el libro. Si no hay ninguno cerca, se pregunta de nuevo otro dia, desde otro lado. */
    private static void cuenta(ServerPlayer p, Busca v, int rumbo) { CompoundTag t = Hilo.lee(p, PISTA); if (v.mejor == null) { t.putInt("dia", Memoria.dia(p.server) + 2); Hilo.guarda(p, PISTA, t); return; } t.putBoolean("ya", true); Hilo.guarda(p, PISTA, t); Memoria.confirma(p, "pista_del_lugar", null, "@codecinis.lugares.rumbo." + rumbo); p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.cronica.pista.aviso"), true); Pulso.suena(p, SoundEvents.BOOK_PAGE_TURN, .8F, .9F); }

    @net.minecraftforge.eventbus.api.SubscribeEvent public static void alCorrer(net.minecraftforge.event.TickEvent.ServerTickEvent e) {
        if (VAN.isEmpty() || e.phase != net.minecraftforge.event.TickEvent.Phase.END) return; var i = VAN.entrySet().iterator(); var x = i.next(); Busca v = x.getValue(); ServerPlayer p = e.getServer().getPlayerList().getPlayer(x.getKey()); if (p == null || p.level() != v.l) { v.deja = true; i.remove(); return; }
        // Aqui solo se pregunta si ya termino: el juego nunca espera.
        if (!v.va.isDone()) return; i.remove(); if (v.mejor == null) { if (v.pista) cuenta(p, v, 0); else Pulso.di(p, "busca.nada"); return; }
        double dx = v.mejor.getX() - p.getX(), dz = v.mejor.getZ() - p.getZ(); int rumbo = Math.floorMod(Math.round((float) (Mth.atan2(dx, -dz) / (Math.PI / 4))), 8); if (v.pista) { cuenta(p, v, rumbo); return; } Pulso.di(p, "busca.hay", net.minecraft.network.chat.Component.translatable("codecinis.lugares.rumbo." + rumbo), (int) Math.sqrt(dx * dx + dz * dz) / 10 * 10);
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent public static void alParar(net.minecraftforge.event.server.ServerStoppedEvent e) { VAN.values().forEach(v -> v.deja = true); VAN.clear(); }
    /** De una vez, para las pruebas. */
    public static BlockPos halla(ServerLevel l, BlockPos b, String cual) { Busca v = new Busca(l, b, 1 << Arrays.asList(SON).indexOf(cual)); while (!paso(v)) { } return v.mejor; }
}
