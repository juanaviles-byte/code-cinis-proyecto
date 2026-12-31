package com.codecinis.story;

import com.codecinis.CodeCinis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * El fuego controlado de las misiones. No es el fuego de Minecraft y no se le parece por dentro:
 * <ul>
 * <li>solo ocupa el lugar de plantas de la lista {@code codecinis:arde_en_mision} (pasto, helechos, flores);</li>
 * <li>cada llama lleva contado cuánto le queda por avanzar, así la zona tiene un tamaño máximo desde que nace;</li>
 * <li>se apaga solo en pocos segundos. La mitad de las veces deja un rescoldo: ceniza que humea, no quema ni enciende
 * nada, se apaga de un golpe y, si nadie la toca, se apaga sola al anochecer;</li>
 * <li>no nace cerca de construcciones ni toca una planta que tenga algo construido a dos bloques ({@link Builds});</li>
 * <li>no quema a personas ni animales: solo le duele a la Zarza Errante;</li>
 * <li>no da luz ({@link MissionRules#FIRE_LIGHT}): así poner y quitar cientos de llamas no obliga a recalcular la luz del
 * lugar. La llama se dibuja con brillo propio para que se vea de noche.</li>
 * </ul>
 * Avanza con el aviso que el propio bloque pide al nacer; nada recorre el mundo.
 */
public final class MissionFireBlock extends Block {
    public static final TagKey<Block> BURNS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "arde_en_mision"));
    /** Cuántos bloques más puede avanzar esta llama. */
    public static final IntegerProperty REACH = IntegerProperty.create("alcance", 0, 7);
    /** 0 recién nacida, 1 ardiendo, 2 apagándose, 3 rescoldo: ya no hay llama, solo ceniza que humea. */
    public static final IntegerProperty AGE = IntegerProperty.create("edad", 0, 3);
    public static final int SMOLDER = 3;
    public static final int MAX_REACH = 7;
    private static final int START_RADIUS = 2;
    private static final int SMOLDER_CHECK = 200;
    private static final VoxelShape ASH = Block.box(0, 0, 0, 16, 1, 16);

    public MissionFireBlock() {
        super(Properties.of().mapColor(MapColor.FIRE).replaceable().noCollission().instabreak().noLootTable()
                .lightLevel(state -> MissionRules.FIRE_LIGHT).emissiveRendering((state, level, pos) -> state.getValue(AGE) != SMOLDER)
                .pushReaction(PushReaction.DESTROY));
        registerDefaultState(stateDefinition.any().setValue(REACH, 0).setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(REACH, AGE);
    }

    /**
     * Enciende las plantas que haya a dos bloques de ese punto. Devuelve cuántas llamas nacieron: cero si no hay plantas o
     * si hay algo construido cerca.
     */
    public static int ignite(ServerLevel level, BlockPos center, int reach) {
        if (Builds.near(level, center)) {
            return 0;
        }
        int lit = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-START_RADIUS, -1, -START_RADIUS),
                center.offset(START_RADIUS, 1, START_RADIUS))) {
            if (light(level, pos, reach)) {
                lit++;
            }
        }
        if (lit > 0) {
            level.playSound(null, center, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return lit;
    }

    private static boolean light(ServerLevel level, BlockPos pos, int reach) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BURNS) || Builds.close(level, pos)) {
            return false;
        }
        BlockState fire = CodeCinis.MISSION_FIRE.get().defaultBlockState().setValue(REACH, Math.max(0, Math.min(MAX_REACH, reach)));
        if (!fire.canSurvive(level, pos)) {
            return false;
        }
        level.setBlock(pos, fire, Block.UPDATE_ALL);
        return true;
    }

    public static boolean isSmolder(BlockState state) {
        return state.is(CodeCinis.MISSION_FIRE.get()) && state.getValue(AGE) == SMOLDER;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, 8 + level.random.nextInt(8));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age == SMOLDER) {
            // Lo que todavía humea se apaga solo al anochecer.
            if (level.isNight()) {
                level.removeBlock(pos, false);
            } else {
                level.scheduleTick(pos, this, SMOLDER_CHECK);
            }
            return;
        }
        if (age == 2) {
            if (random.nextBoolean()) {
                level.setBlock(pos, state.setValue(AGE, SMOLDER), Block.UPDATE_ALL);
                level.scheduleTick(pos, this, SMOLDER_CHECK);
            } else {
                level.removeBlock(pos, false);
            }
            return;
        }
        int reach = state.getValue(REACH);
        if (age == 0 && reach > 0) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                // Sube y baja un escalón, como la hierba de una ladera.
                if (!light(level, next, reach - 1) && !light(level, next.above(), reach - 1)) {
                    light(level, next.below(), reach - 1);
                }
            }
        }
        level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 40 + random.nextInt(40));
    }

    /** Con una botella de vidrio se junta la ceniza de un rescoldo en un frasco gris. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (state.getValue(AGE) != SMOLDER || !stack.is(Items.GLASS_BOTTLE)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            ItemStack jar = new ItemStack(CodeCinis.GREY_JAR.get());
            if (!player.getInventory().add(jar)) {
                player.drop(jar, false);
            }
            level.removeBlock(pos, false);
            if (!com.codecinis.sonido.Sonidos.suena(level, pos, "fuego.apaga")) level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8F, 0.7F);
            Missions.onAshCollected(server);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    /** La llama no se puede apuntar, como el fuego de Minecraft. El rescoldo sí: es una capa de ceniza. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AGE) == SMOLDER ? ASH : Shapes.empty();
    }

    /** Solo le duele a quien la misión dice: {@link Flammable}. A los demás no les hace nada. El rescoldo, a nadie. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof Flammable target && !level.isClientSide && state.getValue(AGE) != SMOLDER) {
            target.missionFire();
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean smolder = state.getValue(AGE) == SMOLDER;
        if (random.nextInt(smolder ? 5 : 3) == 0) {
            // El humo se va siempre hacia el mismo lado: así se ve el viento.
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble(), pos.getY() + (smolder ? 0.1 : 0.6) + random.nextDouble() * 0.4,
                    pos.getZ() + random.nextDouble(), Wind.X * 0.05, 0.04, Wind.Z * 0.05);
        }
        if (!smolder && random.nextInt(24) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    0.6F + random.nextFloat() * 0.3F, 0.5F + random.nextFloat() * 0.5F, false);
        }
    }

    /** Lo único que este fuego quema además de plantas. */
    public interface Flammable {
        void missionFire();
    }
}
