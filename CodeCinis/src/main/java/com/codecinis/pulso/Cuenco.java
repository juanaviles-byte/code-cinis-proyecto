package com.codecinis.pulso;

import com.codecinis.core.pulso.Taza;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Un cuenco de piedra lisa. No pide plataforma ni nada adentro. Lo que crecio va con el, aunque se lo lleven. */
public final class Cuenco extends Block {
    public static final IntegerProperty ETAPA = IntegerProperty.create("etapa", 0, 2), CUENTA = IntegerProperty.create("cuenta", 0, 2);
    private static final VoxelShape FORMA = Shapes.or(box(5, 0, 5, 11, 2, 11), box(3, 2, 3, 13, 8, 13)), HUECO = Shapes.join(FORMA, box(5, 4, 5, 11, 8, 11), BooleanOp.ONLY_FIRST);
    Cuenco() { super(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.8F, 1200).sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK)); registerDefaultState(stateDefinition.any().setValue(ETAPA, 0).setValue(CUENTA, 0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ETAPA, CUENTA); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return HUECO; }
    @Override public void setPlacedBy(Level l, BlockPos b, BlockState s, LivingEntity q, ItemStack i) { if (q instanceof ServerPlayer p) { if (i.hasTag()) { s = s.setValue(ETAPA, Math.max(0, Math.min(2, i.getTag().getInt("etapa")))).setValue(CUENTA, Math.max(0, Math.min(2, i.getTag().getInt("cuenta")))); l.setBlock(b, s, 3); } Cuencos.pone(p, b, s); Pulso.di(p, "etapa." + s.getValue(ETAPA)); } }
    @Override public void onRemove(BlockState s, Level l, BlockPos b, BlockState n, boolean mueve) { if (!n.is(this) && !l.isClientSide) Cuencos.quita(l, b); super.onRemove(s, l, b, n, mueve); }
    @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder c) { return List.of(suyo(s)); }
    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos b, BlockState s) { return suyo(s); }
    private ItemStack suyo(BlockState s) { ItemStack i = new ItemStack(this); if (s.getValue(ETAPA) > 0) i.getOrCreateTag().putInt("etapa", s.getValue(ETAPA)); if (s.getValue(CUENTA) > 0) i.getOrCreateTag().putInt("cuenta", s.getValue(CUENTA)); return i; }

    /** Con el Huso o el Carrete manda el objeto. Si no, cruza la puerta; y sin puerta, dice como esta. */
    @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player q, InteractionHand m, BlockHitResult h) {
        if (m != InteractionHand.MAIN_HAND || q.getItemInHand(m).getItem() instanceof Cosas.DeHilo) return InteractionResult.PASS; if (!(q instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!Pulso.tiene(p)) { Pulso.di(p, "callado"); return InteractionResult.CONSUME; } if (!Cuencos.viaja(p, b)) Cuencos.dice(p, b, s); return InteractionResult.CONSUME;
    }
}
