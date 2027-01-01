package com.codecinis.libros;

import com.codecinis.CodeCinis;
import com.codecinis.aldeas.Pueblo;
import com.codecinis.core.Edicion;
import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.Ejemplar;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.loot.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * Donde aparecen. Se decide al abrir un cofre por primera vez, asi que valen los mundos de antes: el lugar manda, y no se repite uno hasta que
 * se acaban los de ese lugar. Solo cofres que puso el mundo: uno del jugador no tiene botin.
 */
public final class Hallazgo extends LootModifier {
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> TIPOS = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CodeCinis.ID);
    private static final Codec<Hallazgo> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> codecStart(i).apply(i, Hallazgo::new));
    static { TIPOS.register("libros", () -> CODEC); }
    private Hallazgo(net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] c) { super(c); }
    @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
    static void conecta(IEventBus bus) { TIPOS.register(bus); }

    private record Cofre(String lugar, float suerte) { }
    /** Los cofres de siempre y los cuatro lugares de la mina. */
    private static final Map<String, Cofre> COFRES = Map.ofEntries(c("simple_dungeon", "mazmorra", .35F), c("abandoned_mineshaft", "mina", .28F), c("shipwreck_supply", "naufragio_bodega", .4F), c("shipwreck_map", "naufragio_mapas", .5F), c("shipwreck_treasure", "naufragio_tesoro", .5F), c("buried_treasure", "tesoro", .5F), c("igloo_chest", "iglu", 1), c("pillager_outpost", "saqueadores", .6F), c("woodland_mansion", "mansion", .35F), c("desert_pyramid", "piramide", .3F), c("jungle_temple", "selva", .5F), c("stronghold_corridor", "fortaleza", .3F), c("stronghold_crossing", "fortaleza", .3F), c("stronghold_library", "biblioteca", .8F), c("ruined_portal", "portal", .35F), c("underwater_ruin_small", "ruina_chica", .35F), c("underwater_ruin_big", "ruina_grande", .35F));
    private static Map.Entry<String, Cofre> c(String k, String l, float s) { return Map.entry(k, new Cofre(l, s)); }
    /** En una casa, uno o ninguno. */
    private static float enCasa(String cofre) { return cofre.equals("copias") ? .6F : cofre.equals("ropa") || cofre.equals("guardia") ? .16F : .08F; }

    @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> sale, LootContext c) {
        ResourceLocation k = c.getQueriedLootTableId(); String n = k.getPath(); boolean mio = k.getNamespace().equals(CodeCinis.ID); if (!mio && !k.getNamespace().equals("minecraft") || c.getParamOrNull(LootContextParams.ORIGIN) == null) return sale;
        ServerLevel l = c.getLevel(); BlockPos b = BlockPos.containing(c.getParam(LootContextParams.ORIGIN)); Ejemplar e = null;
        if (mio && n.startsWith("cofres/aldea/")) {
            String que = n.substring(13), tipo = Pueblo.tipo(l, b); if (que.equals("copias") || que.equals("cerrada")) { e = saca(l, Libros.en(que + ":" + tipo), 1, c); if (e != null) sale.add(LibroItem.de(e)); e = que.equals("copias") ? saca(l, Libros.en("aldea:" + tipo), .9F, c) : null; }
            else if (que.equals("taberna")) e = saca(l, Libros.en("taberna:" + tipo), .7F, c);
        } else if (mio && n.startsWith("cofres/hogar/")) e = saca(l, Libros.en("aldea:" + Pueblo.tipo(l, b)), enCasa(n.substring(13)), c);
        else if (mio && n.startsWith("chests/pulso/")) e = saca(l, Libros.en(n.substring(13)), .8F, c);
        else if (!mio && n.startsWith("chests/")) {
            Cofre q = COFRES.get(n.substring(7)); if (q == null) return sale;
            // Los bosques oscuros tienen la suya, en calabozos y minas.
            if (q.lugar.equals("mazmorra") || q.lugar.equals("mina")) { e = l.getBiome(b).unwrapKey().map(x -> Libros.en("bioma:" + x.location())).map(x -> saca(l, x, .35F, c)).orElse(null); if (e != null) { sale.add(LibroItem.de(e)); return sale; } }
            e = saca(l, Libros.en(q.lugar), q.suerte, c);
        }
        if (e != null) sale.add(LibroItem.de(e)); return sale;
    }
    private static Ejemplar saca(ServerLevel l, List<Ejemplar> hay, float suerte, LootContext c) {
        if (Edicion.hay()) hay = hay.stream().filter(e -> !e.libro().mina()).toList(); if (hay.isEmpty() || c.getRandom().nextFloat() >= suerte) return null;
        Salidos s = Salidos.de(l.getServer()); Ejemplar e = Libros.elige(hay, s::veces, c.getRandom().nextDouble()); if (e != null) s.salio(e.bit()); return e;
    }

    /** Cuantas veces ha salido cada uno en este mundo. */
    static final class Salidos extends SavedData {
        private final Map<Integer, Integer> n = new HashMap<>();
        static Salidos de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Salidos::lee, Salidos::new, "codecinis_libros"); }
        private static Salidos lee(CompoundTag t) { Salidos s = new Salidos(); int[] v = t.getIntArray("n"); for (int i = 0; i + 1 < v.length; i += 2) s.n.put(v[i], v[i + 1]); return s; }
        @Override public CompoundTag save(CompoundTag t) { int[] v = new int[n.size() * 2]; int i = 0; for (var e : n.entrySet()) { v[i++] = e.getKey(); v[i++] = e.getValue(); } t.putIntArray("n", v); return t; }
        int veces(int bit) { return n.getOrDefault(bit, 0); }
        void salio(int bit) { n.merge(bit, 1, Integer::sum); setDirty(); }
    }
}
