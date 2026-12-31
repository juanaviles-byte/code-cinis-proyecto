package com.codecinis.aldeas.obra;

import com.codecinis.CodeCinis;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Una pieza como las de siempre, pero sus losas, vallas y faroles no se mojan con el agua que tengan al lado: si no, el techo de una casa junto al canal gotea. */
public final class PiezaSeca extends SinglePoolElement {
    private static final DeferredRegister<StructurePoolElementType<?>> TIPOS = DeferredRegister.create(Registries.STRUCTURE_POOL_ELEMENT, CodeCinis.ID);
    public static final Codec<PiezaSeca> CODEC = RecordCodecBuilder.create(i -> i.group(templateCodec(), processorsCodec(), projectionCodec()).apply(i, PiezaSeca::new));
    private static final RegistryObject<StructurePoolElementType<PiezaSeca>> TIPO = TIPOS.register("pieza_seca", () -> () -> CODEC);
    static void conecta(IEventBus bus) { TIPOS.register(bus); }
    private PiezaSeca(Either<ResourceLocation, StructureTemplate> t, Holder<StructureProcessorList> p, StructureTemplatePool.Projection c) { super(t, p, c); }
    static PiezaSeca de(ResourceLocation id) { return new PiezaSeca(Either.left(id), Holder.direct(new StructureProcessorList(java.util.List.of())), StructureTemplatePool.Projection.RIGID); }
    @Override protected StructurePlaceSettings getSettings(Rotation r, BoundingBox b, boolean j) { return super.getSettings(r, b, j).setKeepLiquids(false); }
    @Override public StructurePoolElementType<?> getType() { return TIPO.get(); }
}
