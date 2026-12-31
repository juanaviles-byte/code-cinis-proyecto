package com.codecinis.vacio;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/**
 * La Vela Negra. Se pone y se enciende con el boton de usar. Encendida no da luz: alrededor oscurece por escalones, y eso lo dibuja cada
 * juego. Se apaga sola. No abre nada por su cuenta: encendida, tocarla otra vez es pedir la visita.
 */
public final class VelaNegra extends BaseEntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Tres minutos, como la luz de Candil. */ public static final int DURA = 20 * 180, RADIO = 5;
    private static final VoxelShape FORMA = Shapes.or(box(5, 0, 5, 11, 1, 11), box(6.5, 1, 6.5, 9.5, 9, 9.5));

    VelaNegra() { super(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(.2F).sound(SoundType.CANDLE).noOcclusion().pushReaction(PushReaction.DESTROY)); registerDefaultState(stateDefinition.any().setValue(LIT, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos b, CollisionContext c) { return FORMA; }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public boolean canSurvive(BlockState s, LevelReader l, BlockPos b) { return Block.canSupportCenter(l, b.below(), net.minecraft.core.Direction.UP); }
    @Override public BlockState updateShape(BlockState s, net.minecraft.core.Direction d, BlockState o, LevelAccessor l, BlockPos b, BlockPos q) { return d == net.minecraft.core.Direction.DOWN && !canSurvive(s, l, b) ? Blocks.AIR.defaultBlockState() : s; }
    @Override public BlockEntity newBlockEntity(BlockPos b, BlockState s) { return new Llama(b, s); }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player p, InteractionHand h, BlockHitResult r) {
        if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (!(p instanceof ServerPlayer q)) return InteractionResult.SUCCESS;
        if (!s.getValue(LIT)) enciende(q.serverLevel(), b, s, DURA); else if (p.isShiftKeyDown()) apaga(q.serverLevel(), b, s); else Queda.vela(q, b); return InteractionResult.CONSUME;
    }
    static void enciende(ServerLevel l, BlockPos b, BlockState s, int dura) { l.setBlock(b, s.setValue(LIT, true), 3); if (l.getBlockEntity(b) instanceof Llama x) x.pone(l.getGameTime(), l.getGameTime() + dura); l.scheduleTick(b, s.getBlock(), dura); }
    private static void apaga(ServerLevel l, BlockPos b, BlockState s) { l.setBlock(b, s.setValue(LIT, false), 3); }
    @Override public void tick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        if (!s.getValue(LIT)) return; long queda = l.getBlockEntity(b) instanceof Llama x ? x.hasta - l.getGameTime() : 0; if (queda > 0) l.scheduleTick(b, this, (int) Math.min(queda, 24000)); else apaga(l, b, s);
    }
    /** Hay una encendida a este alcance. Solo se mira cuando alguien quiere leer a oscuras. */
    static boolean cerca(Level l, BlockPos c) { return halla(l, c) != null; }
    @org.jetbrains.annotations.Nullable static BlockPos halla(Level l, BlockPos c) { for (BlockPos b : BlockPos.withinManhattan(c, RADIO, 3, RADIO)) { BlockState s = l.getBlockState(b); if (s.getBlock() instanceof VelaNegra && s.getValue(LIT)) return b.immutable(); } return null; }

    /** Cuando se encendio y hasta cuando arde: con eso baja la cera. No hace nada por tick. */
    public static final class Llama extends BlockEntity {
        public long desde, hasta; /** Lo que oscurece, visto por cada juego: lo llena quien dibuja. */ public Object sombra; public long miro;
        public Llama(BlockPos b, BlockState s) { super(ConectaVacio.LLAMA.get(), b, s); }
        void pone(long d, long h) { desde = d; hasta = h; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
        @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); t.putLong("d", desde); t.putLong("h", hasta); }
        @Override public void load(CompoundTag t) { super.load(t); desde = t.getLong("d"); hasta = t.getLong("h"); }
        @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(RADIO + 1); }
    }

    /** En la mano, en el lugar de la ultima visita, se puede encender sin ponerla: hay mundos que no dejan poner nada ahi. */
    static final class Cosa extends BlockItem {
        Cosa(Block b) { super(b, new Properties().stacksTo(16)); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (p instanceof ServerPlayer q && Queda.enSuPuesto(q)) { Queda.vela(q, null); return InteractionResultHolder.consume(s); } return InteractionResultHolder.pass(s); }
    }
}
