package com.codecinis.aldeas.obra;

import com.codecinis.CodeCinis;
import com.codecinis.aldeas.AldeaFirme;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** El último paso de un trozo de mundo: si le toca una aldea nuestra, le pone el pasto, las plantas y los faroles. Si no, no hace nada. */
public final class Remate extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> R = DeferredRegister.create(Registries.FEATURE, CodeCinis.ID);
    static { R.register("remate_de_aldea", Remate::new); }
    public static void conecta(IEventBus bus) { R.register(bus); Suelo.conecta(bus); Ramal.conecta(bus); PiezaSeca.conecta(bus); }
    private Remate() { super(NoneFeatureConfiguration.CODEC); }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel l = c.level(); if (!(l instanceof WorldGenRegion w)) return false; ChunkPos k = new ChunkPos(c.origin()); var hay = l.getChunk(k.x, k.z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences(); boolean hecho = false;
        for (var e : hay.entrySet()) { if (!(e.getKey() instanceof AldeaFirme) || e.getValue().isEmpty()) continue; StructureManager m = w.getLevel().structureManager().forWorldGenRegion(w); List<StructureStart> s = new ArrayList<>(); m.fillStartsForStructure(e.getKey(), e.getValue(), s::add); for (StructureStart a : s) for (StructurePiece p : a.getPieces()) if (p instanceof Suelo t) { t.remata(l, a, k); hecho = true; } }
        return hecho;
    }
}
