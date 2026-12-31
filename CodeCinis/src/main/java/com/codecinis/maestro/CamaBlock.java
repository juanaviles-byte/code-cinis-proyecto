package com.codecinis.maestro;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La Cama de siembra. Con L2 y una espora en la mano, siembra; con un balde de agua, riega; con polvo de hueso, abona. Cuando
 * brotó, con L2 sale el esbirro. Lo que se ve son dibujos del bloque: no hay criaturas ni nada que se mueva por tick.
 */
public final class CamaBlock extends BaseEntityBlock {
    static final DirectionProperty MIRA = HorizontalDirectionalBlock.FACING;
    static final BooleanProperty MOJADA = BooleanProperty.create("mojada");
    static final IntegerProperty UNO = IntegerProperty.create("uno", 0, 2 + Hongo.CUANTOS), DOS = IntegerProperty.create("dos", 0, 2 + Hongo.CUANTOS);
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 9, 16);

    public CamaBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.2F).sound(SoundType.WOOD).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(MIRA, Direction.NORTH).setValue(MOJADA, false).setValue(UNO, 0).setValue(DOS, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(MIRA, MOJADA, UNO, DOS); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(MIRA, c.getHorizontalDirection().getOpposite()); }
    @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(MIRA, r.rotate(s.getValue(MIRA))); }
    @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(MIRA))); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CamaBlockEntity(p, s); }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player quien, InteractionHand mano, BlockHitResult h) {
        if (mano != InteractionHand.MAIN_HAND || !Maestro.encendida()) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(quien instanceof ServerPlayer p) || !(l.getBlockEntity(b) instanceof CamaBlockEntity cama)) return InteractionResult.PASS;
        // Para quien no es de la clase es una caja de tierra y nada más. Se consume igual, para que un balde no se derrame encima.
        if (!Maestro.es(p) || p.isSpectator()) return InteractionResult.CONSUME;
        long ahora = l.getGameTime();
        cama.alDia(ahora);
        ItemStack en = p.getItemInHand(mano);
        if (en.is(RegistroMaestro.ESPORA.get())) {
            if (cama.siembra(HongoItem.hongo(en), HongoItem.otro(en), l.random.nextInt(Hongo.CARACTERES), ahora)) {
                if (!p.getAbilities().instabuild) en.shrink(1);
                suena(l, b, SoundEvents.ROOTED_DIRT_PLACE);
                dice(p, "sembrada");
            } else {
                dice(p, "llena");
            }
        } else if (en.is(Items.WATER_BUCKET)) {
            if (cama.riega()) {
                p.setItemInHand(mano, ItemUtils.createFilledResult(en, p, new ItemStack(Items.BUCKET)));
                if (!com.codecinis.sonido.Sonidos.suena(l, b, "clase.maestro_fungico.oficio")) suena(l, b, SoundEvents.BUCKET_EMPTY);
            }
            cuenta(p, cama);
        } else if (en.is(Items.BONE_MEAL)) {
            if (cama.abona()) {
                if (!p.getAbilities().instabuild) en.shrink(1);
                suena(l, b, SoundEvents.BONE_MEAL_USE);
            } else if (cama.mezcla(ahora, (24000 - l.getDayTime() % 24000) / 1200F)) {
                // Con los dos brotados y distintos, el polvo de hueso los junta.
                if (!p.getAbilities().instabuild) en.shrink(1);
                suena(l, b, SoundEvents.BONE_MEAL_USE);
                suena(l, b, SoundEvents.FUNGUS_PLACE);
                if (l instanceof ServerLevel w) w.sendParticles(net.minecraft.core.particles.ParticleTypes.MYCELIUM, b.getX() + .5, b.getY() + .9, b.getZ() + .5, 16, .4, .15, .3, 0);
                dice(p, "mezclada");
                com.codecinis.memoria.Memoria.confirma(p, "hongos_juntos", null, "", java.util.List.of());
                Maestro.miraCama(p, b);
                pinta(l, b, cama);
                return InteractionResult.CONSUME;
            }
            cuenta(p, cama);
        } else {
            int i = cama.listo();
            if (i < 0) {
                cuenta(p, cama);
            } else if (Maestro.nace(p, cama.lugar(i).hongo, cama.lugar(i).otro, cama.lugar(i).caracter)) {
                // Sale de aquí en el mismo momento en que entra a la colonia: nunca está en los dos lados.
                cama.lugar(i).vacia();
                cama.setChanged();
                suena(l, b, SoundEvents.FUNGUS_BREAK);
            } else {
                p.displayClientMessage(Component.translatable("codecinis.maestro.tope", Colonia.TOPE), true);
            }
        }
        Maestro.miraCama(p, b);
        pinta(l, b, cama);
        return InteractionResult.CONSUME;
    }

    private static void dice(ServerPlayer p, String que) { p.displayClientMessage(Component.translatable("codecinis.maestro.cama." + que), true); }

    /** Cómo va lo sembrado, en una línea. */
    private static void cuenta(ServerPlayer p, CamaBlockEntity cama) {
        int menos = -1;
        for (int i = 0; i < CamaBlockEntity.LUGARES; i++) {
            CamaBlockEntity.Lugar l = cama.lugar(i);
            if (l.libre() || l.listo()) continue;
            if (!l.agua) {
                dice(p, "seca");
                return;
            }
            menos = menos < 0 ? cama.minutos(i) : Math.min(menos, cama.minutos(i));
        }
        if (menos < 0) dice(p, cama.listo() >= 0 ? "lista" : "vacia");
        else p.displayClientMessage(Component.translatable("codecinis.maestro.cama.faltan", menos), true);
    }

    /** Pone el dibujo que corresponde y, si algo crece, deja anotado cuándo volver a mirarla. */
    private void pinta(Level l, BlockPos b, CamaBlockEntity cama) {
        BlockState s = l.getBlockState(b);
        if (!s.is(this)) return;
        BlockState n = s.setValue(UNO, cama.seVe(0)).setValue(DOS, cama.seVe(1)).setValue(MOJADA, cama.mojada());
        if (n != s) l.setBlock(b, n, 3);
        int espera = cama.espera();
        if (espera > 0 && !l.getBlockTicks().hasScheduledTick(b, this)) l.scheduleTick(b, this, espera);
    }

    @Override public void tick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
        if (!(l.getBlockEntity(b) instanceof CamaBlockEntity cama)) return;
        boolean antes = cama.listo() >= 0;
        cama.alDia(l.getGameTime());
        cama.setChanged();
        if (!antes && cama.listo() >= 0 && !com.codecinis.sonido.Sonidos.suena(l, b, "clase.maestro_fungico.termina")) suena(l, b, SoundEvents.FUNGUS_PLACE);
        pinta(l, b, cama);
    }

    /** Al romperla, cada espora que seguía ahí cae una vez. La Cama misma sale por su tabla de botín. */
    @Override public void onRemove(BlockState s, Level l, BlockPos b, BlockState n, boolean mueve) {
        if (!s.is(n.getBlock()) && !l.isClientSide && l.getBlockEntity(b) instanceof CamaBlockEntity cama) {
            for (int i = 0; i < CamaBlockEntity.LUGARES; i++) {
                CamaBlockEntity.Lugar x = cama.lugar(i);
                if (x.libre()) continue;
                ItemStack espora = HongoItem.de(RegistroMaestro.ESPORA, x.hongo, x.otro);
                x.vacia();
                net.minecraft.world.Containers.dropItemStack(l, b.getX(), b.getY(), b.getZ(), espora);
            }
        }
        super.onRemove(s, l, b, n, mueve);
    }

    private static void suena(Level l, BlockPos b, SoundEvent s) { l.playSound(null, b, s, SoundSource.BLOCKS, .8F, 1.1F); }
}
