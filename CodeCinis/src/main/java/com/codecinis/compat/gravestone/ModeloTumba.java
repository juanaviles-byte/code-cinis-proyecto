package com.codecinis.compat.gravestone;

import com.codecinis.core.tumba.EleccionTumba.Vista;
import com.codecinis.core.tumba.Giro;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Envuelve el modelo de la lápida: sin marca, devuelve el original tal cual. */
final class ModeloTumba extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Vista> VISTA = new ModelProperty<>();
    private final Map<String, BakedModel> pieles;
    /** Las caras giradas se calculan la primera vez que se ven. Se bota todo al recargar recursos. */
    private final Map<String, List<BakedQuad>> giradas = new ConcurrentHashMap<>();

    ModeloTumba(BakedModel original, Map<String, BakedModel> pieles) {
        super(original);
        this.pieles = pieles;
    }

    @Override
    public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter mundo, @NotNull BlockPos pos, @NotNull BlockState estado, @NotNull ModelData datos) {
        var b = mundo.getBlockEntity(pos);
        // Solo al armar el trozo de mundo; las astillas también pasan por aquí y no cuentan.
        if (b != null && mundo instanceof RenderChunkRegion) TumbasCliente.DIBUJADA.put(pos.immutable(), TumbasCliente.marca(b));
        return datos.derive().with(VISTA, TumbasCliente.vista(b)).build();
    }

    /** Las grietas al picar llegan sin datos (visto en LevelRenderer): se usa el bloque que se está mirando. */
    private static Vista vista(ModelData datos) {
        Vista v = datos.get(VISTA);
        if (v != null) return v;
        Minecraft mc = Minecraft.getInstance();
        return mc.isSameThread() && mc.level != null && mc.hitResult instanceof BlockHitResult h
                ? TumbasCliente.vista(mc.level, h.getBlockPos()) : Vista.ORIGINAL;
    }

    @Nullable
    private BakedModel piel(ModelData datos) {
        Vista v = vista(datos);
        return v.original() ? null : pieles.get(v.ficha().id());
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState estado, @Nullable Direction lado, @NotNull RandomSource azar, @NotNull ModelData datos, @Nullable RenderType capa) {
        BakedModel piel = estado == null ? null : piel(datos);
        if (piel == null) return super.getQuads(estado, lado, azar, datos, capa);
        Direction frente = estado.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int cuartos = (frente.get2DDataValue() + 2) & 3;
        if (lado != null && lado.getAxis().isHorizontal()) return List.of();
        return giradas.computeIfAbsent(vista(datos).ficha().id() + cuartos + lado, k -> {
            List<BakedQuad> r = new ArrayList<>();
            for (BakedQuad q : piel.getQuads(estado, lado, azar, ModelData.EMPTY, null)) {
                Direction d = q.getDirection();
                for (int i = 0; i < cuartos && d.getAxis().isHorizontal(); i++) d = d.getClockWise();
                r.add(new BakedQuad(Giro.gira(q.getVertices(), cuartos), q.getTintIndex(), d, q.getSprite(), q.isShade(), q.hasAmbientOcclusion()));
            }
            return List.copyOf(r);
        });
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon(@NotNull ModelData datos) {
        BakedModel piel = piel(datos);
        return piel == null ? super.getParticleIcon(datos) : piel.getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(@NotNull BlockState estado, @NotNull RandomSource azar, @NotNull ModelData datos) {
        BakedModel piel = piel(datos);
        return piel == null ? super.getRenderTypes(estado, azar, datos) : ChunkRenderTypeSet.of(RenderType.solid());
    }
}
