package com.codecinis.beast;

import com.codecinis.CodeCinis;
import com.codecinis.story.Hearths;
import com.codecinis.story.Missions;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * El Lobo de Cinis: pelo gris y un lomo que arde bajo, que el agua apaga. En esta parte no se domestica: el de la
 * historia, Vharok, acompaña por decisión propia. Todo lo que hace lo decide su propia meta, una vez por segundo, mirando
 * solo al jugador que lo conoce; nada más lo revisa. No busca criaturas ni bloques: la carne la conoce porque su jugador
 * la soltó ({@link #offered}), y la fogata, porque el jugador la puso, la tocó o descansó junto a ella ({@link Hearths}).
 */
public final class CinisWolf extends TamableAnimal {
    /** Cómo está frente al jugador que lo conoce. El orden se guarda: no cambiarlo. */
    public enum Stance {
        /** Suelto: pasea y se defiende. */
        WILD,
        /** Herido, cojea hacia donde echarse. */
        FLEEING,
        /** Echado en su guarida. */
        LAIR,
        /** Acompaña a cierta distancia y duerme cerca del fuego del jugador. */
        COMPANION,
        /** Observa desde lejos. */
        WATCHER,
        /** Se va a sanar lejos: se aleja y deja de estar. */
        GONE;

        static Stance of(int number) {
            return values()[Mth.clamp(number, 0, values().length - 1)];
        }
    }

    /** Gestos: lo que hace un animal cuando todavía no habla. El número viaja al dibujo. */
    public static final int NO_GESTURE = 0;
    public static final int GROWL = 1;
    public static final int STILL = 2;

    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(CinisWolf.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> GESTURE = SynchedEntityData.defineId(CinisWolf.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> LIMP = SynchedEntityData.defineId(CinisWolf.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LYING = SynchedEntityData.defineId(CinisWolf.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> NAMED = SynchedEntityData.defineId(CinisWolf.class, EntityDataSerializers.BOOLEAN);

    /** Distancias, en bloques. */
    static final double NEAR_MIN = 6;
    static final double NEAR_MAX = 12;
    static final double FAR_MIN = 16;
    static final double FAR_MAX = 24;
    static final double SEEN_AT = 10;
    static final double TOO_CLOSE = 5;
    static final double LEFT_AT = 40;
    private static final int FLEE_TIMEOUT = 600;
    static final double DETOUR_EDGE = 7;
    static final double DETOUR_RADIUS = 11;
    private static final double DETOUR_TURN = 1.2;
    private static final int LAIR_DISTANCE = 28;
    private static final double EAT_RANGE = 5;
    private static final double FIRE_RANGE = 5;
    private static final int OFFERS = 4;

    /**
     * El lobo que conoce a cada jugador. Cada lobo se anota solo al nacer y al cargarse, así la historia lo encuentra sin
     * buscar criaturas alrededor. La referencia es débil: un lobo descargado se olvida solo.
     */
    private static final Map<UUID, WeakReference<CinisWolf>> OF_PLAYER = new HashMap<>();

    @Nullable
    private UUID companion;
    @Nullable
    private BlockPos lair;
    /** Hora del mundo en que comió por última vez: de ahí sale su hambre. */
    private long lastAte;
    /** Es el lobo de la historia. */
    private boolean vharok;
    /** El jugador ya lo vio echado; el jugador se le acercó demasiado. */
    private boolean seen;
    private boolean approached;
    private int gestureLeft;
    private int fleeing;
    /** El rodeo: alrededor de qué, en qué tramo va y cuánto lleva en él. Cero: no hay rodeo. */
    @Nullable
    private BlockPos detourCenter;
    private int detourStage;
    private int detourTime;
    private double detourAngle;
    /** La carne que su jugador soltó cerca. No se guarda: si el mundo se cierra, hay que dejársela otra vez. */
    private final List<ItemEntity> offers = new ArrayList<>(OFFERS);
    /** Solo en el dibujo: cuánto arde el lomo, de 0 a 1. El agua lo apaga rápido y tarda en volver. */
    private float glow = 1;
    private float glowBefore = 1;

    public CinisWolf(EntityType<? extends CinisWolf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STANCE, (byte) 0);
        entityData.define(GESTURE, (byte) 0);
        entityData.define(LIMP, false);
        entityData.define(LYING, false);
        entityData.define(NAMED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StoryGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true) {
            @Override
            public boolean canUse() {
                return fights() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return stance() == Stance.WILD && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return fights() && super.canUse();
            }
        });
    }

    /** Herido o echado no pelea: gruñe y aguanta. */
    private boolean fights() {
        return !isLimping() && (stance() == Stance.WILD || stance() == Stance.COMPANION);
    }

    public Stance stance() {
        return Stance.of(entityData.get(STANCE));
    }

    public void setStance(Stance stance) {
        entityData.set(STANCE, (byte) stance.ordinal());
        if (stance != Stance.LAIR) {
            setLying(false);
        }
        if (stance != Stance.WILD) {
            setPersistenceRequired();
        }
        fleeing = 0;
    }

    public boolean isLimping() {
        return entityData.get(LIMP);
    }

    public void setLimping(boolean limp) {
        entityData.set(LIMP, limp);
    }

    public boolean isLying() {
        return entityData.get(LYING);
    }

    public void setLying(boolean lying) {
        entityData.set(LYING, lying);
    }

    public int gesture() {
        return entityData.get(GESTURE);
    }

    /** Hace un gesto por ese tiempo. Mientras dura, no camina. */
    public void gesture(int kind, int ticks) {
        entityData.set(GESTURE, (byte) kind);
        gestureLeft = ticks;
        if (kind == GROWL) {
            playSound(SoundEvents.WOLF_GROWL, 1, 0.8F);
        }
    }

    public boolean isVharok() {
        return vharok;
    }

    /** El libro ya escribió su nombre: desde ahora se le ve. */
    public void reveal() {
        entityData.set(NAMED, true);
    }

    public boolean isNamed() {
        return entityData.get(NAMED);
    }

    @Nullable
    public UUID companion() {
        return companion;
    }

    public void setCompanion(@Nullable UUID player) {
        companion = player;
        enroll();
    }

    /** Se anota como el lobo de su jugador. Solo en el servidor, y solo si de verdad está en el mundo. */
    private void enroll() {
        if (companion != null && !level().isClientSide && isAddedToWorld()) {
            OF_PLAYER.put(companion, new WeakReference<>(this));
        }
    }

    /** El juego avisa cuando el lobo entra al mundo, recién nacido o al cargarse su zona: ahí se anota. */
    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        enroll();
    }

    /** El lobo que conoce a ese jugador, si está vivo, cargado y en su mismo mundo. No busca: lo tiene anotado. */
    @Nullable
    public static CinisWolf of(ServerPlayer player) {
        WeakReference<CinisWolf> known = OF_PLAYER.get(player.getUUID());
        if (known == null) {
            return null;
        }
        CinisWolf wolf = known.get();
        if (wolf == null || wolf.isRemoved() || !wolf.isAlive() || !wolf.isAddedToWorld()) {
            OF_PLAYER.remove(player.getUUID());
            return null;
        }
        return wolf.level() == player.level() ? wolf : null;
    }

    /**
     * Su jugador soltó un objeto. Si es carne y el lobo está echado, la recuerda: es lo único que mira para comer.
     * Lo avisa el juego cuando el jugador suelta algo; el lobo no revisa el suelo.
     */
    public void offered(ItemEntity item) {
        if (stance() != Stance.LAIR || !isMeat(item.getItem())) {
            return;
        }
        if (offers.size() >= OFFERS) {
            offers.remove(0);
        }
        offers.add(item);
    }

    public boolean wasApproached() {
        return approached;
    }

    @Nullable
    public BlockPos lair() {
        return lair;
    }

    /**
     * Va hasta el borde de ese lugar, se detiene, y después da un rodeo larguísimo a su alrededor sin cruzarlo. Mientras
     * dura, deja lo demás. No se guarda: si el mundo se cierra a la mitad, simplemente no lo termina.
     */
    public void detour(BlockPos center) {
        detourCenter = center;
        detourStage = 1;
        detourTime = 0;
        setLying(false);
    }

    public boolean isOnDetour() {
        return detourStage > 0;
    }

    /** Un segundo de rodeo. Primero el borde; después cuatro tramos de un círculo ancho. */
    private void detourStep() {
        BlockPos center = detourCenter;
        if (center == null) {
            detourStage = 0;
            return;
        }
        double fromX = getX() - (center.getX() + 0.5);
        double fromZ = getZ() - (center.getZ() + 0.5);
        if (detourStage == 1) {
            detourAngle = Math.atan2(fromZ, fromX);
        }
        double radius = detourStage == 1 ? DETOUR_EDGE : DETOUR_RADIUS;
        double angle = detourStage == 1 ? detourAngle : detourAngle + (detourStage - 1) * DETOUR_TURN;
        double x = center.getX() + 0.5 + Math.cos(angle) * radius;
        double z = center.getZ() + 0.5 + Math.sin(angle) * radius;
        detourTime += 20;
        if (distanceToSqr(x, getY(), z) < 9 || detourTime > 240) {
            detourTime = 0;
            if (detourStage == 1) {
                // Se detiene en el borde.
                gesture(STILL, 60);
            }
            detourStage = detourStage >= 5 ? 0 : detourStage + 1;
            return;
        }
        getNavigation().moveTo(x, getY(), z, pace());
    }

    /** El lobo de la historia vuelve sano, para que se le vea a lo lejos. Cuando termine lo suyo, se va otra vez. */
    public static CinisWolf spawnHealed(ServerLevel level, ServerPlayer player, BlockPos at) {
        return spawnGuide(level, player, at, true);
    }

    /**
     * Un lobo que llega a avisar y después se va. Si {@code vharok} es falso es otro lobo de Cinis, sin nombre: el de la
     * historia no está a la vista (quedó lejos o ya no vive) y guía el más cercano, como dice la historia.
     */
    public static CinisWolf spawnGuide(ServerLevel level, ServerPlayer player, BlockPos at, boolean vharok) {
        CinisWolf wolf = new CinisWolf(CodeCinis.WOLF.get(), level);
        wolf.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        wolf.vharok = vharok;
        wolf.seen = true;
        wolf.companion = player.getUUID();
        wolf.lastAte = level.getGameTime();
        if (vharok) {
            wolf.reveal();
        }
        wolf.setStance(Stance.GONE);
        level.addFreshEntity(wolf);
        return wolf;
    }

    /** Con hambre si pasó un día de juego desde que comió. */
    public boolean isHungry() {
        return level().getGameTime() - lastAte >= 24000;
    }

    @Nullable
    private Player companionPlayer() {
        return companion == null ? null : level().getPlayerByUUID(companion);
    }

    @Override
    protected Component getTypeName() {
        return isNamed() ? Component.translatable("entity.codecinis.lobo_de_cinis.vharok") : super.getTypeName();
    }

    /**
     * El lobo de la historia sale del humo, cojeando, y busca dónde echarse lejos de quien lo quemó: si hay un árbol, bajo
     * sus raíces.
     */
    public static CinisWolf spawnHurt(ServerLevel level, ServerPlayer player) {
        CinisWolf wolf = new CinisWolf(CodeCinis.WOLF.get(), level);
        float angle = level.random.nextFloat() * Mth.TWO_PI;
        BlockPos from = surface(level, player.blockPosition().offset(Mth.floor(Mth.cos(angle) * 6), 0, Mth.floor(Mth.sin(angle) * 6)));
        wolf.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        wolf.vharok = true;
        wolf.companion = player.getUUID();
        wolf.lastAte = level.getGameTime() - 24000;
        wolf.setLimping(true);
        wolf.setHealth(wolf.getMaxHealth() * 0.6F);
        wolf.lair = findLair(level, from, player.blockPosition());
        wolf.setStance(Stance.FLEEING);
        level.addFreshEntity(wolf);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, wolf.getX(), wolf.getY() + 0.6, wolf.getZ(), 10, 0.4, 0.3, 0.4, 0.01);
        return wolf;
    }

    /** Un punto a unos 28 bloques, en dirección contraria al jugador; de doce lugares cercanos, el primero pegado a un tronco. */
    static BlockPos findLair(ServerLevel level, BlockPos from, BlockPos awayFrom) {
        Vec3 away = new Vec3(from.getX() - awayFrom.getX(), 0, from.getZ() - awayFrom.getZ());
        away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
        BlockPos target = from.offset(Mth.floor(away.x * LAIR_DISTANCE), 0, Mth.floor(away.z * LAIR_DISTANCE));
        for (int i = 0; i < 12; i++) {
            BlockPos spot = surface(level, target.offset(level.random.nextInt(17) - 8, 0, level.random.nextInt(17) - 8));
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(spot.relative(side)).is(BlockTags.LOGS)) {
                    return spot;
                }
            }
        }
        return surface(level, target);
    }

    private static BlockPos surface(ServerLevel level, BlockPos column) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            glowBefore = glow;
            glow = Mth.clamp(glow + (isInWaterRainOrBubble() ? -0.1F : 0.004F), 0, 1);
        } else if (gestureLeft > 0 && --gestureLeft == 0) {
            entityData.set(GESTURE, (byte) NO_GESTURE);
        }
    }

    /** Para el dibujo: cuánto arde el lomo. */
    public float glow(float partial) {
        return Mth.lerp(partial, glowBefore, glow);
    }

    /** La meta de la historia. Piensa una vez por segundo. */
    private final class StoryGoal extends Goal {
        StoryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return stance() != Stance.WILD || gestureLeft > 0 || detourStage > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (gestureLeft > 0 || isLying()) {
                getNavigation().stop();
            }
            if ((tickCount + getId()) % 20 != 0 || gestureLeft > 0) {
                return;
            }
            if (detourStage > 0) {
                detourStep();
                return;
            }
            Player player = companionPlayer();
            switch (stance()) {
                case FLEEING -> flee();
                case LAIR -> rest(player);
                case COMPANION -> accompany(player, NEAR_MIN, NEAR_MAX, 32, true);
                case WATCHER -> accompany(player, FAR_MIN, FAR_MAX, 48, false);
                case GONE -> leave(player);
                default -> { }
            }
        }
    }

    private double pace() {
        return isLimping() ? 0.8 : 1.15;
    }

    private void flee() {
        fleeing += 20;
        if (lair == null || fleeing > FLEE_TIMEOUT || lair.closerToCenterThan(position(), 2.5)) {
            lair = blockPosition();
            setStance(Stance.LAIR);
            setLying(true);
            return;
        }
        getNavigation().moveTo(lair.getX() + 0.5, lair.getY(), lair.getZ() + 0.5, pace());
    }

    /** Echado. Gruñe sin levantarse cuando lo ven, y come solo si no lo miran. */
    private void rest(@Nullable Player player) {
        setLying(true);
        if (!(player instanceof ServerPlayer known) || !(level() instanceof ServerLevel level)) {
            return;
        }
        double distance = distanceTo(known);
        if (!seen && distance <= SEEN_AT) {
            seen = true;
            gesture(GROWL, 60);
            Missions.onWolfSeen(this, known);
        }
        if (distance <= TOO_CLOSE && !approached) {
            approached = true;
            gesture(GROWL, 40);
        }
        if (seen && distance <= FAR_MAX && level.isNight() && !isLookedAtBy(known) && eatOffered(level)) {
            Missions.onWolfAte(this, known);
        } else if (seen && distance >= LEFT_AT) {
            Missions.onLeftWolf(this, known);
        }
    }

    /** Come un trozo de la carne que su jugador le dejó, si quedó a cinco bloques. Solo mira lo que recuerda. */
    private boolean eatOffered(ServerLevel level) {
        offers.removeIf(item -> !item.isAlive() || item.level() != level || !isMeat(item.getItem()));
        for (ItemEntity food : offers) {
            if (food.distanceToSqr(this) > EAT_RANGE * EAT_RANGE) {
                continue;
            }
            food.getItem().shrink(1);
            if (food.getItem().isEmpty()) {
                food.discard();
            }
            lastAte = level.getGameTime();
            heal(4);
            playSound(SoundEvents.GENERIC_EAT, 0.8F, 0.9F);
            return true;
        }
        return false;
    }

    private boolean isMeat(ItemStack stack) {
        return stack.isEdible() && stack.getFoodProperties(this) != null && stack.getFoodProperties(this).isMeat();
    }

    /** El jugador tiene al lobo delante de los ojos. Darle la espalda es no mirarlo. */
    public boolean isLookedAtBy(Player player) {
        Vec3 toWolf = position().add(0, getBbHeight() / 2, 0).subtract(player.getEyePosition());
        return toWolf.lengthSqr() < 0.01 || player.getLookAngle().dot(toWolf.normalize()) > 0.2;
    }

    /** Se mantiene entre esas dos distancias. De noche, el que acompaña duerme cerca del fuego del jugador. */
    private void accompany(@Nullable Player player, double min, double max, double lost, boolean sleeps) {
        if (player == null || player.level() != level()) {
            return;
        }
        double distance = distanceTo(player);
        boolean night = level().isNight();
        if (isLying()) {
            if (!night || distance > max + 2) {
                setLying(false);
            }
            return;
        }
        if (distance > lost) {
            comeBack(player, max);
        } else if (sleeps && night && distance <= max && tickCount % 200 < 20 && Hearths.near(player, FIRE_RANGE)) {
            if (distance <= min) {
                setLying(true);
                getNavigation().stop();
            } else {
                getNavigation().moveTo(player, pace());
            }
        } else if (distance > max) {
            getNavigation().moveTo(player, pace());
        } else if (distance < min) {
            Vec3 away = DefaultRandomPos.getPosAway(this, 8, 4, player.position());
            if (away != null) {
                getNavigation().moveTo(away.x, away.y, away.z, pace());
            }
        } else if (getNavigation().isInProgress() && distance < (min + max) / 2) {
            getNavigation().stop();
        }
    }

    /** Quedó muy atrás: reaparece a la distancia de siempre, en un lugar donde quepa. */
    private void comeBack(Player player, double range) {
        for (int i = 0; i < 10; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            BlockPos spot = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition()
                    .offset(Mth.floor(Mth.cos(angle) * range), 0, Mth.floor(Mth.sin(angle) * range)));
            if (Math.abs(spot.getY() - player.getBlockY()) <= 6 && level().noCollision(this, getBoundingBox().move(
                    spot.getX() + 0.5 - getX(), spot.getY() - getY(), spot.getZ() + 0.5 - getZ()))) {
                teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
                getNavigation().stop();
                return;
            }
        }
    }

    /** Se aleja del jugador y, cuando ya no está cerca, deja de estar. */
    private void leave(@Nullable Player player) {
        if (player == null || player.level() != level() || distanceTo(player) > LEFT_AT) {
            discard();
            return;
        }
        Vec3 away = DefaultRandomPos.getPosAway(this, 16, 6, player.position());
        if (away != null) {
            getNavigation().moveTo(away.x, away.y, away.z, pace());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("st", (byte) stance().ordinal());
        tag.putByte("fl", (byte) ((isLimping() ? 1 : 0) | (isLying() ? 2 : 0) | (isNamed() ? 4 : 0) | (vharok ? 8 : 0)
                | (seen ? 16 : 0) | (approached ? 32 : 0)));
        tag.putLong("ate", lastAte);
        if (companion != null) {
            tag.putUUID("cp", companion);
        }
        if (lair != null) {
            tag.putLong("lr", lair.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STANCE, (byte) Stance.of(tag.getByte("st")).ordinal());
        int flags = tag.getByte("fl");
        setLimping((flags & 1) != 0);
        setLying((flags & 2) != 0);
        entityData.set(NAMED, (flags & 4) != 0);
        vharok = (flags & 8) != 0;
        seen = (flags & 16) != 0;
        approached = (flags & 32) != 0;
        lastAte = tag.getLong("ate");
        companion = tag.hasUUID("cp") ? tag.getUUID("cp") : null;
        lair = tag.contains("lr", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("lr")) : null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Mientras la primera misión de su jugador sigue abierta (huye o está en su guarida), el lobo de la historia no
        // puede morir: sin él la misión no tendría desenlace y el recorrido quedaría trabado.
        if (vharok && (stance() == Stance.FLEEING || stance() == Stance.LAIR)
                && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (isLying() && stance() != Stance.LAIR) {
            setLying(false);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    /** Vharok acompaña por decisión propia: no acepta correa. */
    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isLying() || isLimping() ? SoundEvents.WOLF_WHINE : SoundEvents.WOLF_PANT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.15F, 1);
    }
}
