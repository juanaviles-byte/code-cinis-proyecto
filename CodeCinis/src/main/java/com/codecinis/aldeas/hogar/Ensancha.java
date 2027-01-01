package com.codecinis.aldeas.hogar;

import com.google.gson.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Las casas que ya estaban en un mundo tambien quedan con puertas dobles, pasos anchos y escaleras de dos. Cada arreglo va entero o no va: si
 * alguien cambio uno solo de esos bloques, ese arreglo se salta. Que cambia en cada casa lo escribe {@code tools/aldeas/ensancha.py}.
 */
final class Ensancha {
    /** Un arreglo: donde, que habia y que queda. */ private record Arreglo(String que, int[] celdas) { }
    private static List<BlockState> estados; private static Map<String, List<Arreglo>> piezas;
    private Ensancha() { }

    private static synchronized void lee() {
        if (piezas != null) return; Map<String, List<Arreglo>> m = new HashMap<>(); List<BlockState> e = new ArrayList<>();
        try (InputStream i = Ensancha.class.getResourceAsStream("/data/codecinis/aldeas/ensanches.json")) {
            JsonObject d = JsonParser.parseReader(new InputStreamReader(i, StandardCharsets.UTF_8)).getAsJsonObject(); for (JsonElement s : d.getAsJsonArray("estados")) e.add(s.getAsString().isEmpty() ? null : Pone.estado(s.getAsString()));
            for (var p : d.getAsJsonObject("piezas").entrySet()) { List<Arreglo> l = new ArrayList<>(); for (JsonElement g : p.getValue().getAsJsonArray()) { JsonArray a = g.getAsJsonArray(); int[] c = new int[a.size() - 1]; for (int k = 0; k < c.length; k++) c[k] = a.get(k + 1).getAsInt(); l.add(new Arreglo(a.get(0).getAsString(), c)); } m.put(p.getKey(), l); }
        } catch (IOException | RuntimeException x) { LogUtils.getLogger().error("Hogar: no se pudieron leer los ensanches", x); m.clear(); } estados = e; piezas = m;
    }
    private static BlockPos donde(Casita c, int x, int y, int z) { return StructureTemplate.transform(new BlockPos(x, y, z), Mirror.NONE, c.giro(), BlockPos.ZERO).offset(c.lugar()); }
    /** Lo que hay ahi es lo que habia al nacer, sin contar musgo, faroles que se corrieron ni para donde se une. */
    private static boolean igual(BlockState h, BlockState e) { if (e == null || e.isAir()) return h.isAir() || h.canBeReplaced() && h.getFluidState().isEmpty(); return Faena.nacio(e, h); }
    private static boolean calza(ServerLevel l, Casita c, int[] a, int cual) { for (int i = 0; i < a.length; i += 5) { BlockState e = estados.get(a[i + cual]); BlockState h = l.getBlockState(donde(c, a[i], a[i + 1], a[i + 2])); if (!igual(h, e)) return false; if (e != null && e.hasProperty(DoorBlock.FACING) && h.hasProperty(DoorBlock.FACING) && h.getValue(DoorBlock.FACING) != e.rotate(c.giro()).getValue(DoorBlock.FACING)) return false; } return true; }

    /** Si a esa casa le falta algo de esto y se puede hacer. */
    static boolean falta(ServerLevel l, Casita c) { lee(); for (Arreglo a : piezas.getOrDefault(c.plantilla().toString(), List.of())) if (!a.que.equals("une") && !calza(l, c, a.celdas, 4) && calza(l, c, a.celdas, 3)) return true; return false; }
    /** Lo hace. Devuelve cuantos arreglos quedaron. */
    static int hace(ServerLevel l, Casita c) {
        lee(); int n = 0; for (Arreglo a : piezas.getOrDefault(c.plantilla().toString(), List.of())) { if (calza(l, c, a.celdas, 4) || !calza(l, c, a.celdas, 3)) continue; int[] k = a.celdas;
            // Primero lo que se va, despues lo que queda: asi nada cuelga del aire ni suelta nada.
            for (int i = k.length - 5; i >= 0; i -= 5) { BlockState e = estados.get(k[i + 4]); if (e == null || e.isAir()) l.setBlock(donde(c, k[i], k[i + 1], k[i + 2]), Blocks.AIR.defaultBlockState(), 18); } for (int i = 0; i < k.length; i += 5) { BlockState e = estados.get(k[i + 4]); if (e != null && !e.isAir()) l.setBlock(donde(c, k[i], k[i + 1], k[i + 2]), e.rotate(c.giro()), 18); }
            if (!a.que.equals("une")) n++; } return n;
    }
    /** Para probar: deja la casa como nacia antes. */
    static int deshace(ServerLevel l, Casita c) { lee(); int n = 0; List<Arreglo> as = piezas.getOrDefault(c.plantilla().toString(), List.of()); for (int q = as.size() - 1; q >= 0; q--) { int[] k = as.get(q).celdas; for (int i = 0; i < k.length; i += 5) { BlockState e = estados.get(k[i + 3]); l.setBlock(donde(c, k[i], k[i + 1], k[i + 2]), e == null ? Blocks.AIR.defaultBlockState() : e.rotate(c.giro()), 18); } n++; } return n; }
    static Set<String> todas() { lee(); return piezas.keySet(); }
}
