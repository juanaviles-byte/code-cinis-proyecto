package com.codecinis.ritual;

import com.codecinis.CodeCinis;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * El Pedestal de Resonancia: una columna de piedra con un cuenco y un anillo de cobre. Guarda un objeto y se usa con un
 * solo botón:
 * <ul>
 * <li>vacío y con algo en la mano, lo recibe;</li>
 * <li>en cualquier caso mira si lo construido a su alrededor completa un ritual, y si es así lo cumple;</li>
 * <li>si ya guardaba algo y no hay ritual completo, lo devuelve: nunca se pierde nada.</li>
 * </ul>
 * Con el Sintonizador en la mano no recibe nada: marca lo que falta. Agachado no se usa, para poder construir pegado a
 * él. Solo revisa el mundo cuando alguien lo usa.
 */
public final class PedestalBlock extends Block implements EntityBlock {
    /** Despierto: acaba de cumplir un ritual. Se apaga solo, con el aviso que el propio bloque pide. */
    public static final BooleanProperty AWAKE = BlockStateProperties.LIT;
    /** Cuánto queda despierto y sin poder usarse otra vez: dos segundos. */
    public static final int AWAKE_TICKS = 40;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 3, 14), Block.box(4, 3, 4, 12, 11, 12),
            Block.box(1, 11, 1, 15, 14, 15));

    public PedestalBlock() {
        super(Properties.of().mapColor(MapColor.STONE).strength(2, 6).sound(SoundType.STONE).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(AWAKE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKE);
    }

    /** No se rompe a mano ni con herramientas: se guarda en una carta. Con {@code true} vuelve lo anterior, agachado y con un pico. */
    private static final boolean CON_PICO = false;
    private static boolean loRecoge(Player player) { return CON_PICO && player.isShiftKeyDown() && player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES); }

    @Override
    @SuppressWarnings("deprecation")
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return loRecoge(player) ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    /** Quien viene con un pico quiere sacarlo: se le dice cómo. */
    @Override
    @SuppressWarnings("deprecation")
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && !loRecoge(player) && player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES)) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.pedestal.recoge"), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable BlockGetter level, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("codecinis.pedestal.recoge").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PedestalBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (com.codecinis.manos.Manos.libre(held)) held = ItemStack.EMPTY;
        if (held.is(CodeCinis.TUNER.get())) {
            Rituals.tune(server, pos, pedestal, user);
            return InteractionResult.CONSUME;
        }
        if (pedestal.resting(level.getGameTime())) {
            return InteractionResult.CONSUME;
        }
        // La carta en blanco no se deja encima: guarda el altar.
        if (held.is(com.codecinis.mas.Registro.CARTA.get())) {
            CartaDeAltar.imprime(user, pos, hand);
            return InteractionResult.CONSUME;
        }
        boolean hadItem = !pedestal.item().isEmpty();
        // Mano vacía sobre el Pedestal vacío, con algo de la herrería cerca: el libro se posa y se abre el Fogón.
        if (!hadItem && held.isEmpty() && com.codecinis.herreria.Fogon.abre(user, pos)) {
            return InteractionResult.CONSUME;
        }
        if (!hadItem && !held.isEmpty()) {
            pedestal.setItem(player.getAbilities().instabuild ? held.copyWithCount(1) : held.split(1));
            if (!com.codecinis.sonido.Sonidos.suena(level, pos, "pedestal.pone")) level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.8F);
        }
        if (Rituals.attempt(server, pos, pedestal, user)) {
            level.setBlock(pos, state.setValue(AWAKE, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, AWAKE_TICKS);
        } else if (hadItem) {
            giveBack(level, pos, pedestal, player);
        }
        return InteractionResult.CONSUME;
    }

    /** Devuelve lo que guardaba: a la mano o a la mochila y, si no cabe, al suelo junto al jugador. */
    private static void giveBack(Level level, BlockPos pos, PedestalBlockEntity pedestal, Player player) {
        ItemStack back = pedestal.take();
        if (!player.getInventory().add(back)) {
            player.drop(back, false);
        }
        if (!com.codecinis.sonido.Sonidos.suena(level, pos, "pedestal.quita")) level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 0.8F);
    }

    /** Pasaron los dos segundos: se apaga. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AWAKE)) {
            level.setBlock(pos, state.setValue(AWAKE, false), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) {
                pedestal.setState(PedestalBlockEntity.QUIET);
            }
        }
    }

    /** Al romperlo, lo que guardaba cae al suelo. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal
                && !pedestal.item().isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pedestal.item());
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
