package com.codecinis.pulso;

import com.codecinis.CodeCinis;
import com.codecinis.core.pulso.*;
import com.codecinis.core.pulso.Taza.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.*;
import net.minecraftforge.registries.*;
import org.jetbrains.annotations.Nullable;

/** Los bloques y objetos del pulso, en sus propios registros. */
public final class Cosas {
    static final DeferredRegister<Block> BLOQUES = DeferredRegister.create(ForgeRegistries.BLOCKS, CodeCinis.ID); static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    static final DeferredRegister<Fluid> FLUIDOS = DeferredRegister.create(ForgeRegistries.FLUIDS, CodeCinis.ID); static final DeferredRegister<FluidType> TIPOS = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, CodeCinis.ID);

    public static final RegistryObject<Block> CUENCO = BLOQUES.register("cuenco", Cuenco::new), ATRIL = BLOQUES.register("atril_de_espera", Atril::new), NOTA = BLOQUES.register("nota_clavada", Nota::new), HILO = BLOQUES.register("hilo_rojo", HiloRojo::new), RUEDA = BLOQUES.register("rueda_de_molienda", Rueda::new), GUANTE = BLOQUES.register("guante", Guante::new);
    public static final RegistryObject<Item> CUENCO_ITEM = OBJETOS.register("cuenco", () -> new BlockItem(CUENCO.get(), new Item.Properties())), HILO_ITEM = OBJETOS.register("hilo_rojo", () -> new BlockItem(HILO.get(), new Item.Properties()));
    public static final RegistryObject<Item> HUSO = OBJETOS.register("huso", () -> new Huso()), CARRETE = OBJETOS.register("carrete", () -> new Carrete()), CAMPANILLA = OBJETOS.register("campanilla", () -> new Campanilla()), VENDA = OBJETOS.register("venda_escrita", () -> new Venda()), PETO = OBJETOS.register("peto_que_aprende", () -> new Peto());

    // El agua del pozo. No corre ni se lleva en balde.
    public static final RegistryObject<FluidType> GRANATE = TIPOS.register("agua_granate", () -> new FluidType(FluidType.Properties.create().descriptionId("block.codecinis.agua_granate").canExtinguish(true).canSwim(true).canDrown(true).fallDistanceModifier(0).lightLevel(4).sound(net.minecraftforge.common.SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)) {
        @Override public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions> c) { c.accept(com.codecinis.client.pulso.Agua.VE); } });
    public static final RegistryObject<FlowingFluid> AGUA = FLUIDOS.register("agua_granate", () -> new ForgeFlowingFluid.Source(agua())), AGUA_CORRE = FLUIDOS.register("agua_granate_corre", () -> new ForgeFlowingFluid.Flowing(agua()));
    public static final RegistryObject<LiquidBlock> AGUA_BLOQUE = BLOQUES.register("agua_granate", () -> new LiquidBlock(AGUA, Properties.of().mapColor(MapColor.COLOR_RED).replaceable().noCollission().strength(100).pushReaction(PushReaction.BLOCK).noLootTable().liquid().lightLevel(s -> 4)) {
        @Override public ItemStack pickupBlock(LevelAccessor l, BlockPos p, BlockState s) { return ItemStack.EMPTY; }
        /** Sube y baja como un pecho: de vez en cuando se oye. */
        @Override public void animateTick(BlockState s, Level l, BlockPos p, net.minecraft.util.RandomSource r) { if (l.getBlockState(p.above()).isAir() && l.getGameTime() % 24 < 2 && r.nextInt(6) == 0) l.playLocalSound(p, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, .5F, .7F, false); }
    });
    private static ForgeFlowingFluid.Properties agua() { return new ForgeFlowingFluid.Properties(GRANATE, AGUA, AGUA_CORRE).block(AGUA_BLOQUE).tickRate(12).levelDecreasePerBlock(4); }
    static boolean esAgua(FluidState s) { return s.getFluidType() == GRANATE.get(); }
    private Cosas() { }
    static void conecta(IEventBus bus) { TIPOS.register(bus); FLUIDOS.register(bus); BLOQUES.register(bus); OBJETOS.register(bus); }

    // ------------------------------------------------------------------ bloques de los lugares

    /** Donde estuvo la lista. Es de quien llegue: cada uno encuentra ahi su libro, asi que no se rompe ni se mueve. */
    static final class Atril extends HorizontalDirectionalBlock {
        private static final VoxelShape FORMA = Shapes.or(box(3, 0, 3, 13, 2, 13), box(6, 2, 6, 10, 11, 10), box(1, 11, 1, 15, 15, 15));
        Atril() { super(Properties.of().mapColor(MapColor.WOOD).strength(-1, 3600000).sound(SoundType.WOOD).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(s -> 5)); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player q, InteractionHand m, BlockHitResult h) { if (m != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (q instanceof ServerPlayer p) Pulso.encuentra(p); return InteractionResult.sidedSuccess(l.isClientSide); }
    }
    /** Un papel clavado. Al leerlo queda en el Cuaderno. */
    static final class Nota extends HorizontalDirectionalBlock {
        static final IntegerProperty CUAL = IntegerProperty.create("cual", 0, 3); private static final VoxelShape N = box(4, 3, 15, 12, 13, 16), S = box(4, 3, 0, 12, 13, 1), O = box(15, 3, 4, 16, 13, 12), E = box(0, 3, 4, 1, 13, 12);
        Nota() { super(Properties.of().mapColor(MapColor.SAND).strength(.4F).sound(SoundType.WOOL).noOcclusion().noCollission().noLootTable().pushReaction(PushReaction.DESTROY)); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CUAL, 0)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, CUAL); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(FACING)) { case SOUTH -> S; case WEST -> O; case EAST -> E; default -> N; }; }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player q, InteractionHand m, BlockHitResult h) { if (m != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (q instanceof ServerPlayer p) Sitios.lee(p, s.getValue(CUAL)); return InteractionResult.sidedSuccess(l.isClientSide); }
    }
    /** Cuelga del techo, con un nudo a la altura de una mano. Se corta con solo tocarlo. */
    static final class HiloRojo extends Block {
        static final BooleanProperty NUDO = BooleanProperty.create("nudo"); private static final VoxelShape FORMA = box(6, 0, 6, 10, 16, 10);
        HiloRojo() { super(Properties.of().mapColor(MapColor.COLOR_RED).strength(.1F).sound(SoundType.WOOL).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)); registerDefaultState(stateDefinition.any().setValue(NUDO, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NUDO); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }
        @Override public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { BlockState a = l.getBlockState(p.above()); return a.is(this) || a.isFaceSturdy(l, p.above(), Direction.DOWN) || a.getBlock() instanceof FenceBlock; }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) { return defaultBlockState().setValue(NUDO, !c.getLevel().getBlockState(c.getClickedPos().below()).is(this)); }
        @Override public BlockState updateShape(BlockState s, Direction d, BlockState o, LevelAccessor l, BlockPos p, BlockPos q) { return d == Direction.UP && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : d == Direction.DOWN ? s.setValue(NUDO, !o.is(this)) : s; }
        @Override public List<ItemStack> getDrops(BlockState s, net.minecraft.world.level.storage.loot.LootParams.Builder c) { return List.of(new ItemStack(this)); }
    }
    /** Un guante de la mano izquierda, dejado en el suelo. */
    static final class Guante extends HorizontalDirectionalBlock {
        Guante() { super(Properties.of().mapColor(MapColor.COLOR_BROWN).strength(.2F).sound(SoundType.WOOL).noOcclusion().noCollission().noLootTable().pushReaction(PushReaction.DESTROY)); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return box(4, 0, 4, 12, 3, 12); }
    }
    /** El eje de Krohmdal. La rueda la dibuja el juego de quien mira: gira con su pulso. */
    static final class Rueda extends HorizontalDirectionalBlock implements EntityBlock {
        Rueda() { super(Properties.of().mapColor(MapColor.WOOD).strength(-1, 3600000).sound(SoundType.WOOD).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos b, BlockState s) { return new RuedaDatos(b, s); }
    }
    static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> DATOS = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<RuedaDatos>> RUEDA_DATOS = DATOS.register("rueda_de_molienda", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(RuedaDatos::new, RUEDA.get()).build(null));
    /** No guarda nada: existe para poder dibujarla girando. */
    public static final class RuedaDatos extends net.minecraft.world.level.block.entity.BlockEntity { public float giro, antes; public long hora; RuedaDatos(BlockPos b, BlockState s) { super(RUEDA_DATOS.get(), b, s); } @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() { return new net.minecraft.world.phys.AABB(worldPosition).inflate(3); } }

    // ------------------------------------------------------------------ objetos

    /** Lo que trabaja con hilo: sobre un Cuenco manda el objeto y no el bloque. */
    abstract static class DeHilo extends Item {
        DeHilo(Item.Properties p) { super(p); }
        @Override public boolean doesSneakBypassUse(ItemStack s, LevelReader l, BlockPos p, Player q) { return false; }
        abstract InteractionResult hace(ServerPlayer p, ItemStack s, BlockPos b);
        /** Antes que el bloque: asi una cama o un cofre no se abren al atarles el hilo. */
        @Override public InteractionResult onItemUseFirst(ItemStack s, UseOnContext c) { if (c.getPlayer() == null || !(c.getLevel().getBlockState(c.getClickedPos()).getBlock() instanceof Cuenco) && !atado(s)) return InteractionResult.PASS; if (!(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS; if (!Pulso.tiene(p)) { Pulso.di(p, "callado"); return InteractionResult.CONSUME; } return hace(p, s, c.getClickedPos()); }
        boolean atado(ItemStack s) { return s.hasTag() && s.getTag().contains("desde"); }
    }
    static final class Huso extends DeHilo {
        Huso() { super(new Item.Properties().stacksTo(1)); }
        @Override InteractionResult hace(ServerPlayer p, ItemStack s, BlockPos b) {
            Level l = p.level(); boolean cuenco = l.getBlockState(b).getBlock() instanceof Cuenco; CompoundTag t = s.getOrCreateTag();
            if (cuenco && p.isShiftKeyDown()) { Atadura a = Cuencos.saca(p, b); t.remove("desde"); if (a == null) Pulso.di(p, "huso.nada"); else { Pulso.di(p, "huso.suelta", Component.translatable("codecinis.pulso.lazo." + a.lazo.id)); Pulso.suena(p, SoundEvents.WOOL_BREAK, .8F, 1.2F); } return InteractionResult.CONSUME; }
            if (cuenco && (!atado(s) || t.getLong("desde") == b.asLong() || !t.getString("mundo").equals(Cuencos.mundo(l)))) { if (atado(s) && t.getLong("desde") == b.asLong()) { t.remove("desde"); Pulso.di(p, "huso.guarda"); return InteractionResult.CONSUME; } t.putLong("desde", b.asLong()); t.putString("mundo", Cuencos.mundo(l)); Pulso.di(p, "huso.tira"); Pulso.suena(p, SoundEvents.WOOL_PLACE, .8F, 1.3F); return InteractionResult.CONSUME; }
            if (!t.getString("mundo").equals(Cuencos.mundo(l))) { t.remove("desde"); Pulso.di(p, "huso.mundo"); return InteractionResult.CONSUME; }
            Lazo z = Cuencos.lazo(l, b, l.getBlockState(b)); String no = Cuencos.ata(p, BlockPos.of(t.getLong("desde")), b, z); if (no != null) { Pulso.di(p, "lazo.no." + no); Pulso.suena(p, SoundEvents.WOOL_HIT, .7F, .6F); if (no.equals("sincuenco") || no.equals("ajeno")) t.remove("desde"); return InteractionResult.CONSUME; }
            t.remove("desde"); Pulso.di(p, "lazo.listo." + z.id); Pulso.suena(p, SoundEvents.WARDEN_HEARTBEAT, 1, 1.1F); return InteractionResult.CONSUME;
        }
        @Override public boolean isFoil(ItemStack s) { return false; }
    }
    /** Guarda un hilo ya hecho: con su lazo y con lo que toca, listo para otro Cuenco. */
    static final class Carrete extends DeHilo {
        Carrete() { super(new Item.Properties().stacksTo(1)); }
        @Override InteractionResult hace(ServerPlayer p, ItemStack s, BlockPos b) {
            if (!(p.level().getBlockState(b).getBlock() instanceof Cuenco)) return InteractionResult.PASS; CompoundTag t = s.getOrCreateTag();
            if (!t.contains("lazo")) { Atadura a = Cuencos.saca(p, b); if (a == null) { Pulso.di(p, "huso.nada"); return InteractionResult.CONSUME; } t.putInt("lazo", a.lazo.ordinal()); t.putLong("toca", new BlockPos(a.x, a.y, a.z).asLong()); t.putString("mundo", Cuencos.mundo(p.level())); Pulso.di(p, "carrete.guarda", Component.translatable("codecinis.pulso.lazo." + a.lazo.id)); Pulso.suena(p, SoundEvents.WOOL_PLACE, .8F, 1.4F); return InteractionResult.CONSUME; }
            BlockPos q = BlockPos.of(t.getLong("toca")); Lazo z = Lazo.de(t.getInt("lazo")); String no = !t.getString("mundo").equals(Cuencos.mundo(p.level())) || z == Lazo.PUERTA && q.equals(b) || com.codecinis.mas.Cargado.esta(p.level(), q) && Cuencos.lazo(p.level(), q, p.level().getBlockState(q)) != z ? "nada" : Cuencos.ata(p, b, q, z);
            if (no != null) { Pulso.di(p, "lazo.no." + no); return InteractionResult.CONSUME; } t.remove("lazo"); Pulso.di(p, "lazo.listo." + z.id); Pulso.suena(p, SoundEvents.WARDEN_HEARTBEAT, 1, 1.1F); return InteractionResult.CONSUME;
        }
        @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> d, TooltipFlag f) { super.appendHoverText(s, l, d, f); if (s.hasTag() && s.getTag().contains("lazo")) { BlockPos b = BlockPos.of(s.getTag().getLong("toca")); d.add(Component.translatable("codecinis.pulso.carrete.lleva", Component.translatable("codecinis.pulso.lazo." + Lazo.de(s.getTag().getInt("lazo")).id), b.getX(), b.getY(), b.getZ()).withStyle(ChatFormatting.GRAY)); } }
    }
    /** Suena si hay algo vivo detras de la pared. Solo en la mano, una vez por segundo. */
    static final class Campanilla extends Item {
        Campanilla() { super(new Item.Properties().stacksTo(1)); }
        @Override public void inventoryTick(ItemStack s, Level l, Entity e, int n, boolean mano) { if (e instanceof ServerPlayer p && p.tickCount % 20 == 11 && (mano || p.getOffhandItem() == s)) oye(p, false); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand m) { if (p instanceof ServerPlayer s) { oye(s, true); s.getCooldowns().addCooldown(this, 20); } return InteractionResultHolder.sidedSuccess(p.getItemInHand(m), l.isClientSide); }
        private static void oye(ServerPlayer p, boolean dice) {
            LivingEntity c = null; double d = 100; for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10, 6, 10), q -> q != p && q.isAlive() && !q.isSpectator() && !(q instanceof net.minecraft.world.entity.decoration.ArmorStand))) { double e = q.distanceToSqr(p); if (e < d && !Pulso.ve(p, q)) { d = e; c = q; } }
            if (c == null) { if (dice) Pulso.di(p, "campanilla.nada"); return; } p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, .5F, (float) (1.7 - Math.sqrt(d) * .1)); if (dice) Pulso.di(p, "campanilla.hay", (int) Math.sqrt(d));
        }
    }
    /** Devuelve antes un corazon apartado por un gesto. Vuelve vacio, como todos. */
    static final class Venda extends Item {
        Venda() { super(new Item.Properties().stacksTo(16)); }
        @Override public int getUseDuration(ItemStack s) { return 24; }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BOW; }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player q, InteractionHand m) { ItemStack s = q.getItemInHand(m); if (q instanceof ServerPlayer p && Pulso.de(p).aparte == 0) { Pulso.di(p, "venda.nada"); return InteractionResultHolder.fail(s); } q.startUsingItem(m); return InteractionResultHolder.consume(s); }
        @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity q) { if (q instanceof ServerPlayer p && Pulso.de(p).aparte > 0) { if (!p.getAbilities().instabuild) s.shrink(1); Pulso.vuelven(p, Fondo.HECHIZO); Pulso.di(p, "venda.listo"); } return s; }
    }
}
