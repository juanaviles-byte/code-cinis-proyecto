package com.codecinis.client.vivo;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.*;
import org.jetbrains.annotations.Nullable;

/**
 * El hongo chico de siempre, o la mata, se aparta cuando el suyo, el vivo, ya esta en la tarjeta. Es por cubo: lejos, en Ligero o si algo falla, queda
 * el dibujo del juego, y no hay un momento sin hongo.
 */
final class SetaViva extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Boolean> APARTE = new ModelProperty<>(); private static final ModelData SI = ModelData.builder().with(APARTE, true).build(); private static volatile LongOpenHashSet tomados = new LongOpenHashSet();
    static volatile Set<Block> cuales = Set.of();
    private SetaViva(BakedModel m) { super(m); }
    static void hornea(ModelEvent.ModifyBakingResult e) { e.getModels().replaceAll((k, m) -> k instanceof ModelResourceLocation r && !r.getVariant().equals("inventory") && m != null && BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(r.getNamespace(), r.getPath())) instanceof BushBlock ? new SetaViva(m) : m); }

    static void toma(Ojo.Cubo c, boolean si) { if (c.lleno == si) return; c.lleno = si; LongOpenHashSet n = new LongOpenHashSet(tomados); if (si) n.add(c.clave); else n.remove(c.clave); tomados = n; rehace(c.clave); }
    static void nada() { LongOpenHashSet n = tomados; tomados = new LongOpenHashSet(); for (long k : n) rehace(k); }
    private static void rehace(long k) { Minecraft m = Minecraft.getInstance(); if (m.level != null && m.levelRenderer != null) m.levelRenderer.setSectionDirty(SectionPos.x(k), SectionPos.y(k), SectionPos.z(k)); }

    @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { return tomados.contains(SectionPos.asLong(p)) && cuales.contains(s.getBlock()) ? SI : super.getModelData(l, p, s, d); }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction d, RandomSource r, ModelData x, @Nullable RenderType t) { return x.has(APARTE) ? List.of() : super.getQuads(s, d, r, x, t); }
}
