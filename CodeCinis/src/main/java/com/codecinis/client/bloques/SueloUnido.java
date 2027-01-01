package com.codecinis.client.bloques;

import com.codecinis.client.calidad.Calidad;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.*;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.*;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

/**
 * El suelo no termina en una linea recta: el material mas suelto se mete en el de al lado con un borde deshecho. Arena sobre pasto, grava sobre
 * tierra, nieve sobre piedra. No cambia ningun bloque: se decide al dibujar cada trozo y queda guardado en la tarjeta, asi que despues no cuesta nada.
 */
public final class SueloUnido extends BakedModelWrapper<BakedModel> {
    /** Del mas firme al mas suelto: cada uno se mete en los anteriores. El pasto recibe por arriba y nunca entra en otro, porque lleva el color del lugar. */
    private static final List<String> ORDEN = List.of("stone", "granite", "diorite", "andesite", "deepslate", "tuff", "calcite", "clay", "dirt", "rooted_dirt", "coarse_dirt", "mud", "mycelium", "podzol", "sand", "red_sand", "gravel", "moss_block", "snow_block");
    private static final int VARIAS = 3; private static final ModelProperty<int[]> ENTRA = new ModelProperty<>(); private static final RenderType CORTE = RenderType.cutoutMipped();
    private static final Map<Block, Integer> PUESTO = new IdentityHashMap<>(); private static volatile TextureAtlasSprite[] dibujo = {}; private static volatile boolean va = true;
    private final Map<BakedQuad, BakedQuad[]> hechos = new java.util.concurrent.ConcurrentHashMap<>(); private final Block yo; private final int puesto;
    private SueloUnido(BakedModel m, Block b) { super(m); yo = b; puesto = PUESTO.getOrDefault(b, 0); }

    public static void conecta(IEventBus bus) {
        bus.addListener((ModelEvent.ModifyBakingResult e) -> { if (PUESTO.isEmpty()) { for (int i = 0; i < ORDEN.size(); i++) PUESTO.put(BuiltInRegistries.BLOCK.get(new ResourceLocation(ORDEN.get(i))), i + 1); PUESTO.put(Blocks.GRASS_BLOCK, 0); } e.getModels().replaceAll((k, m) -> { if (!(k instanceof ModelResourceLocation r) || r.getVariant().equals("inventory") || m == null || !r.getNamespace().equals("minecraft")) return m; Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("minecraft", r.getPath())); return PUESTO.containsKey(b) ? new SueloUnido(m, b) : m; }); });
        bus.addListener((TextureStitchEvent.Post e) -> { if (!e.getAtlas().location().equals(InventoryMenu.BLOCK_ATLAS)) return; TextureAtlasSprite[] d = new TextureAtlasSprite[(ORDEN.size() + 1) * VARIAS]; for (int i = 0; i < ORDEN.size(); i++) for (int v = 0; v < VARIAS; v++) { TextureAtlasSprite s = e.getAtlas().getSprite(ResourceLocation.fromNamespaceAndPath("codecinis", "block/funde/" + ORDEN.get(i) + "_" + v)); d[(i + 1) * VARIAS + v] = s.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : s; } dibujo = d; });
        va = si(); Calidad.alCambiar(SueloUnido::mira);
    }
    private static boolean si() { return Gusto.BLOQUES.si() && Calidad.desde(Calidad.NORMAL); }
    /** Al cambiar en Ajustes, se rehace lo que esta a la vista una sola vez. */
    static void mira() { if (va == si()) return; va = si(); Minecraft m = Minecraft.getInstance(); if (m.level != null && m.levelRenderer != null) m.execute(m.levelRenderer::allChanged); }

    private static final Direction[] TODAS = Direction.values(); private static final Direction[][] LADOS = new Direction[6][];
    static { for (Direction d : TODAS) LADOS[d.ordinal()] = Arrays.stream(TODAS).filter(x -> x.getAxis() != d.getAxis()).toArray(Direction[]::new); }
    private static boolean tapa(BlockAndTintGetter l, BlockPos p) { BlockState s = l.getBlockState(p); return s.canOcclude() && s.isSolidRender(l, p); }

    @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) {
        ModelData q = super.getModelData(l, p, s, d); if (!va || dibujo.length == 0) return q; int[] n = null; BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (Direction c : TODAS) {
            if (tapa(l, b.setWithOffset(p, c))) continue; Direction[] o = LADOS[c.ordinal()];
            // El costado del pasto es tierra. Y una nevada encima ya tapa el borde.
            int mio = yo == Blocks.GRASS_BLOCK && c != Direction.UP ? PUESTO.get(Blocks.DIRT) : puesto; if (c == Direction.UP && l.getBlockState(b).is(Blocks.SNOW)) continue;
            for (int i = 0; i < 4; i++) { Block z = l.getBlockState(b.setWithOffset(p, o[i])).getBlock(); if (z == yo) continue; Integer k = PUESTO.get(z); if (z == Blocks.GRASS_BLOCK && c != Direction.UP) k = PUESTO.get(Blocks.DIRT); if (k == null || k <= mio || tapa(l, b.move(c))) continue; if (n == null) n = new int[6]; int v = (int) Math.floorMod(Mth.getSeed(p.getX() * 2 + o[i].getStepX(), p.getY() * 2 + o[i].getStepY(), p.getZ() * 2 + o[i].getStepZ()) >> 16, (long) VARIAS); n[c.ordinal()] |= (k * VARIAS + v + 1) << i * 8; }
        } return n == null ? q : q.derive().with(ENTRA, n).build();
    }
    @Override public ChunkRenderTypeSet getRenderTypes(BlockState s, RandomSource r, ModelData d) { ChunkRenderTypeSet t = super.getRenderTypes(s, r, d); return d.has(ENTRA) ? ChunkRenderTypeSet.union(t, ChunkRenderTypeSet.of(CORTE)) : t; }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction c, RandomSource r, ModelData x, @Nullable RenderType t) {
        int[] n = x.get(ENTRA); if (n == null || t == null) return super.getQuads(s, c, r, x, t); boolean suyo = s == null || super.getRenderTypes(s, r, x).contains(t); List<BakedQuad> l = suyo ? super.getQuads(s, c, r, x, t) : List.of(); if (t != CORTE || c == null || n[c.ordinal()] == 0) return l;
        List<BakedQuad> base = suyo ? l : super.getQuads(s, c, r, x, null); if (base.isEmpty()) return l; BakedQuad q = base.get(0); if (q.getVertices().length != 32) return l; List<BakedQuad> o = new ArrayList<>(l); int e = n[c.ordinal()]; TextureAtlasSprite[] d = dibujo; BakedQuad[] ya = hechos.computeIfAbsent(q, k -> new BakedQuad[4 * 64]);
        for (int i = 0; i < 4; i++) { int v = (e >>> i * 8 & 255) - 1; if (v < 0 || v >= d.length || d[v] == null) continue; int k = i * 64 + v; BakedQuad y = k < ya.length && v < 64 ? ya[k] : null; if (y == null) { y = borde(q, c, LADOS[c.ordinal()][i], d[v]); if (v < 64) ya[k] = y; } o.add(y); } return o;
    }
    /** La misma cara, con el dibujo apoyado en el lado por donde entra el vecino. */
    private static BakedQuad borde(BakedQuad q, Direction c, Direction lado, TextureAtlasSprite s) {
        int[] v = q.getVertices().clone(); Direction.Axis a = lado.getAxis(), o = c.getAxis() != Direction.Axis.X && a != Direction.Axis.X ? Direction.Axis.X : c.getAxis() != Direction.Axis.Y && a != Direction.Axis.Y ? Direction.Axis.Y : Direction.Axis.Z;
        for (int i = 0; i < 4; i++) { float h = Float.intBitsToFloat(v[i * 8 + a.ordinal()]), k = Float.intBitsToFloat(v[i * 8 + o.ordinal()]); if (lado.getAxisDirection() == Direction.AxisDirection.NEGATIVE) h = 1 - h; v[i * 8 + 4] = Float.floatToRawIntBits(s.getU(k * 16)); v[i * 8 + 5] = Float.floatToRawIntBits(s.getV(h * 16)); } return new BakedQuad(v, -1, q.getDirection(), s, q.isShade(), q.hasAmbientOcclusion());
    }
}
