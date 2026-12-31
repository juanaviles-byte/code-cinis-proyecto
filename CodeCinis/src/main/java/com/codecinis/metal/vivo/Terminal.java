package com.codecinis.metal.vivo;

import com.codecinis.CodeCinis;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** En lugar del altar: la percha, donde se deja el traje, y la pila, donde se programa. */
public final class Terminal {
    private static final DeferredRegister<Block> B = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID); private static final DeferredRegister<Item> I = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID); private static final DeferredRegister<BlockEntityType<?>> T = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CodeCinis.ID); private static final DeferredRegister<EntityType<?>> N = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<Block> PERCHA = B.register("percha", () -> new Bloque(false)), PILA = B.register("pila", () -> new Bloque(true));
    public static final RegistryObject<Item> PERCHA_I = I.register("percha", () -> new BlockItem(PERCHA.get(), new Item.Properties())), PILA_I = I.register("pila", () -> new BlockItem(PILA.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<Percha>> ES = T.register("terminal", () -> BlockEntityType.Builder.of(Percha::new, PERCHA.get(), PILA.get()).build(null));
    public static final RegistryObject<EntityType<Doble>> DOBLE = N.register("doble", () -> EntityType.Builder.<Doble>of(Doble::new, MobCategory.MISC).sized(.7F, 1.9F).clientTrackingRange(8).noSave().build("doble"));
    public static void registra(IEventBus b) { B.register(b); I.register(b); T.register(b); N.register(b); b.addListener((EntityAttributeCreationEvent e) -> e.put(DOBLE.get(), Doble.numeros().build())); }
    /** Donde quedo el traje de cada jugador, para poder llamarlo. */
    private static final Map<UUID, GlobalPosT> DONDE = new HashMap<>(); private record GlobalPosT(ServerLevel l, BlockPos p) { }
    static Percha lejos(ServerPlayer p) { GlobalPosT g = DONDE.get(p.getUUID()); return g == null || g.l != p.level() || !com.codecinis.mas.Cargado.esta(g.l, g.p) ? null : g.l.getBlockEntity(g.p) instanceof Percha h && p.getUUID().equals(h.dueno) && h.guardado ? h : null; }

    public static final class Percha extends BlockEntity {
        public boolean guardado; public UUID dueno; public long desde; public int color = 0xE8E4DA;
        public Percha(BlockPos p, BlockState s) { super(ES.get(), p, s); }
        /** En la percha el metal descansa: un punto cada 12 ticks, aunque el dueño ande lejos. */
        int descanso() { return level == null ? 0 : (int) Math.max(0, Math.min(100, (level.getGameTime() - desde) / 12)); }
        void suelta() { guardado = false; cambia(); DONDE.remove(dueno); }
        void cambia() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
        @Override protected void saveAdditional(CompoundTag n) { super.saveAdditional(n); n.putBoolean("guardado", guardado); n.putInt("color", color); n.putLong("desde", desde); if (dueno != null) n.putUUID("dueno", dueno); }
        @Override public void load(CompoundTag n) { super.load(n); guardado = n.getBoolean("guardado"); color = n.getInt("color"); desde = n.getLong("desde"); dueno = n.hasUUID("dueno") ? n.getUUID("dueno") : null; if (guardado && dueno != null && level instanceof ServerLevel l) DONDE.put(dueno, new GlobalPosT(l, worldPosition)); }
        @Override public void onLoad() { super.onLoad(); if (guardado && dueno != null && level instanceof ServerLevel l) DONDE.put(dueno, new GlobalPosT(l, worldPosition)); }
        @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); } @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(1.5, 2.5, 1.5); }
    }
    public static final class Bloque extends BaseEntityBlock {
        public static final DirectionProperty MIRA = BlockStateProperties.HORIZONTAL_FACING; final boolean pila; private static final VoxelShape PLANO = Block.box(1, 0, 1, 15, 2, 15), CUENCO = Block.box(1, 0, 1, 15, 15, 15);
        Bloque(boolean pila) { super(Properties.of().strength(3, 9).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> 5)); this.pila = pila; registerDefaultState(stateDefinition.any().setValue(MIRA, net.minecraft.core.Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(MIRA); } @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(MIRA, c.getHorizontalDirection().getOpposite()); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Percha(p, s); } @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return pila ? CUENCO : PLANO; }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player j, InteractionHand h, BlockHitResult r) {
            if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (pila) { if (l.isClientSide) com.codecinis.metal.client.PantallaTerminal.abre(b); return InteractionResult.sidedSuccess(l.isClientSide); }
            if (!(j instanceof ServerPlayer p) || !(l.getBlockEntity(b) instanceof Percha e)) return InteractionResult.sidedSuccess(l.isClientSide); return InteractionResult.sidedSuccess(false).consumesAction() && usa(p, e) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        @Override public void onRemove(BlockState s, Level l, BlockPos b, BlockState n, boolean m) { if (!s.is(n.getBlock()) && l.getBlockEntity(b) instanceof Percha e && e.dueno != null) DONDE.remove(e.dueno); super.onRemove(s, l, b, n, m); }
    }
    public static final int HIERRO = 5;
    /** Deja el traje o se lo pone. El traje de otro no se toca. */
    public static boolean usa(ServerPlayer p, Percha e) {
        var x = Enjambre.de(p); if (e.guardado) { if (!p.getUUID().equals(e.dueno)) { p.displayClientMessage(Component.translatable("codecinis.formas.azogue.ajeno"), true); return false; } if (x.puesto) return false; x.enjambre = Math.min(100, x.enjambre + e.descanso()); e.suelta(); return Enjambre.pide(p, "pone") == Enjambre.R.SI; }
        // La primera vez el traje se hace aqui, con hierro. Despues va siempre con el dueño: la percha es donde descansa y se luce.
        if (!x.puesto) { if (lejos(p) != null) return false; if (!x.tiene) { ItemStack i = p.getMainHandItem(); if (!Enjambre.PUERTA.test(p) || !i.is(Items.IRON_INGOT) || i.getCount() < HIERRO && !p.getAbilities().instabuild) { p.displayClientMessage(Component.translatable("codecinis.formas.azogue.falta", HIERRO), true); return false; } if (!p.getAbilities().instabuild) i.shrink(HIERRO); } return Enjambre.pide(p, "pone") == Enjambre.R.SI; }
        if (!x.listo()) return false; e.color = x.color; if (Enjambre.pide(p, "saca") != Enjambre.R.SI) return false; e.guardado = true; e.dueno = p.getUUID(); e.desde = p.level().getGameTime(); e.cambia(); DONDE.put(p.getUUID(), new GlobalPosT(p.serverLevel(), e.getBlockPos())); return true;
    }
}
