package com.codecinis.beast;

import com.codecinis.story.MissionFireBlock;
import com.codecinis.story.Missions;
import com.codecinis.story.Wind;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * La Zarza Errante: un nudo de raíces oscuras con gotas de ámbar que, quieta, parece maleza. Cuando alguien se acerca, su
 * pasto se inclina contra el viento, y a quien llega al centro le cierra las raíces en los tobillos un segundo y medio.
 * Los animales la rodean. No camina, no se la puede empujar y solo muere por fuego; un golpe le corta una raíz.
 * Piensa dos veces por segundo y solo mira a los jugadores cercanos: nada más la revisa. A los animales no los busca por
 * tiempo: los aparta cuando despierta porque alguien se acerca, cuando da un latigazo y cuando uno la toca.
 */
public final class WanderingBramble extends Mob implements Enemy, MissionFireBlock.Flammable {
    public static final int ROOTS = 5;
    /** Un segundo y medio. */
    public static final int SNARE_TICKS = 30;
    public static final int SNARE_REST = 100;
    /** Bayas espinosas alrededor para que cuente como cercada. */
    public static final int HEDGE = 8;
    /** Noches distintas en que hay que regar sus flores. */
    public static final int WATER_NIGHTS = 2;
    public static final double STIR_AT = 12;
    public static final double SNARE_AT = 2.5;
    private static final double ANIMALS_AT = 6;
    private static final byte LASH_EVENT = 61;

    private static final EntityDataAccessor<Boolean> STIRRING = SynchedEntityData.defineId(WanderingBramble.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FENCED = SynchedEntityData.defineId(WanderingBramble.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> ROOTS_LEFT = SynchedEntityData.defineId(WanderingBramble.class, EntityDataSerializers.BYTE);

    private int snareRest;
    private int hedge;
    private int waterNights;
    private long lastWaterDay = -1;
    /** Hasta dónde llegó el jugador: 0 nada, 1 la vio moverse, 2, 3 y 4 cada vez más cerca. Solo crece. */
    private int reached;
    /** Solo en el dibujo: cuánto le queda al latigazo. */
    private int lash;
    /** Solo en el dibujo: ticks que le quedan haciéndose la planta, y si ya lo hizo desde que despertó. No se guarda. */
    private int posing;
    private boolean posed;
    private static final int POSING = 44;
    private static final int POSING_OUT = 8;

    public WanderingBramble(EntityType<? extends WanderingBramble> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 2);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STIRRING, false);
        entityData.define(FENCED, false);
        entityData.define(ROOTS_LEFT, (byte) ROOTS);
    }

    public boolean isStirring() {
        return entityData.get(STIRRING);
    }

    public boolean isFenced() {
        return entityData.get(FENCED);
    }

    public int roots() {
        return entityData.get(ROOTS_LEFT);
    }

    public int waterNights() {
        return waterNights;
    }

    public int hedge() {
        return hedge;
    }

    /** Para el dibujo: de 1 (recién lanzado) a 0. */
    public float lash(float partial) {
        return lash <= 0 ? 0 : Math.max(0, (lash - partial) / 12F);
    }

    /** Para el dibujo: de 0 a 1, cuánto se está haciendo la planta. Entra de golpe y se le pasa de a poco. */
    public float posing(float partial) {
        float left = posing - partial;
        return posing <= 0 ? 0 : Mth.clamp(Math.min((POSING - left) / 4F, left / POSING_OUT), 0, 1);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Siempre mira al mismo lado: así el pasto se inclina contra el viento del mundo y no contra el suyo.
        setYRot(0);
        yBodyRot = yHeadRot = 0;
        if (level().isClientSide) {
            if (lash > 0) {
                lash--;
            }
            if (posing > 0) {
                posing--;
            }
            if (!isStirring()) {
                posed = false;
            } else if (tickCount % 10 == 0 && (posing > POSING_OUT || !posed)) {
                caught();
            }
            if (isStirring() && isAlive() && posing <= POSING_OUT && tickCount % 4 == 0) {
                stirParticles();
            }
        }
    }

    /**
     * Solo en el dibujo, y solo adorno. La primera vez que alguien la mira de frente desde lejos, sin haberle cortado nunca
     * una raíz, se queda tiesa un par de segundos, como una planta cualquiera. De cerca no finge: si se acercan, se le pasa.
     * Se revisa dos veces por segundo, mientras está despierta y solo hasta que lo hizo.
     */
    private void caught() {
        Player near = level().getNearestPlayer(this, STIR_AT);
        if (near == null || distanceToSqr(near) <= 36) {
            posing = Math.min(posing, POSING_OUT);
            return;
        }
        if (posed || roots() < ROOTS) {
            return;
        }
        Vec3 to = position().add(0, 0.4, 0).subtract(near.getEyePosition()).normalize();
        if (near.getViewVector(1).dot(to) > 0.97) {
            // Con las partículas en «Mínimas» no pasa. Eso solo lo sabe el juego de quien mira.
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
                posed = true;
                posing = com.codecinis.client.fx.Fx.frills() ? POSING : 0;
            });
        }
    }

    /** El humo se va con el viento y las briznas de pasto, al revés. */
    private void stirParticles() {
        double x = getX() + (random.nextDouble() - 0.5) * 2.4;
        double z = getZ() + (random.nextDouble() - 0.5) * 2.4;
        level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS.defaultBlockState()), x, getY() + 0.5, z,
                -Wind.X * 0.25, 0.05, -Wind.Z * 0.25);
        if (tickCount % 8 == 0) {
            level().addParticle(ParticleTypes.SMOKE, x, getY() + 0.9, z, Wind.X * 0.06, 0.01, Wind.Z * 0.06);
        }
    }

    @Override
    protected void customServerAiStep() {
        if (snareRest > 0) {
            snareRest--;
        }
        if ((tickCount + getId()) % 10 != 0 || !(level() instanceof ServerLevel level)) {
            return;
        }
        Player near = level.getNearestPlayer(this, STIR_AT * 2);
        double distance = near == null ? Double.MAX_VALUE : distanceTo(near);
        boolean stirs = distance <= STIR_AT;
        if (stirs && !isStirring()) {
            // Despierta porque alguien llegó: en ese momento, y no cada tanto, los animales de alrededor se apartan.
            steerAnimals(level);
        }
        entityData.set(STIRRING, stirs);
        if (near instanceof ServerPlayer player && !player.isSpectator()) {
            int stage = distance <= SNARE_AT ? 4 : distance <= 4 ? 3 : distance <= 6 ? 2 : distance <= STIR_AT - 2 ? 1 : 0;
            if (stage > reached) {
                reached = stage;
                Missions.onBrambleNear(this, player, stage);
            }
            if (distance <= SNARE_AT && snareRest == 0 && roots() > 0 && !player.isCreative()) {
                snare(level, player);
            }
        }
    }

    /** Le cierra las raíces en los tobillos: un segundo y medio sin poder caminar ni saltar. */
    public void snare(ServerLevel level, ServerPlayer player) {
        snareRest = SNARE_REST;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SNARE_TICKS, 6, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, SNARE_TICKS, 128, false, false, false));
        player.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        player.causeFoodExhaustion(2);
        level.broadcastEntityEvent(this, LASH_EVENT);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), player.getX(),
                player.getY() + 0.2, player.getZ(), 14, 0.3, 0.15, 0.3, 0.02);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1, 0.6F);
        // Dio un latigazo: los animales de alrededor se apartan.
        steerAnimals(level);
    }

    /**
     * Los animales que están cerca dan un rodeo: siguen por un círculo a su alrededor en vez de cruzarla. Se llama solo
     * cuando ella despierta o da un latigazo, nunca por tiempo.
     */
    private void steerAnimals(ServerLevel level) {
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(ANIMALS_AT, 3, ANIMALS_AT),
                animal -> animal.isAlive() && !animal.isLeashed() && !animal.isPassenger());
        int steered = 0;
        for (Animal animal : animals) {
            if (steered++ >= 6) {
                break;
            }
            steer(animal);
        }
    }

    private void steer(Animal animal) {
        double angle = Mth.atan2(animal.getZ() - getZ(), animal.getX() - getX()) + 1.0;
        double radius = ANIMALS_AT + 2;
        animal.getNavigation().moveTo(getX() + Math.cos(angle) * radius, getY(), getZ() + Math.sin(angle) * radius, 1.1);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == LASH_EVENT) {
            lash = 12;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /**
     * El fuego le hace el doble de daño. Un golpe de un jugador no la mata: le corta una raíz, y ella se defiende. Nada más
     * le hace daño, salvo lo que mata a cualquiera (el vacío, las órdenes).
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return super.hurt(source, amount * 2);
        }
        if (!level().isClientSide && source.getDirectEntity() instanceof ServerPlayer player && invulnerableTime <= 10) {
            cutRoot(player);
        }
        return false;
    }

    private void cutRoot(ServerPlayer player) {
        invulnerableTime = 20;
        if (roots() <= 0) {
            return;
        }
        entityData.set(ROOTS_LEFT, (byte) (roots() - 1));
        snareRest = 0;
        playSound(SoundEvents.SHEEP_SHEAR, 1, 0.7F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), getX(), getY() + 0.4,
                    getZ(), 10, 0.5, 0.2, 0.5, 0.02);
        }
        checkHealed(player);
    }

    /** El fuego de la misión la alcanzó: arde. */
    @Override
    public void missionFire() {
        if (!isOnFire()) {
            setSecondsOnFire(15);
        }
    }

    /** Regar sus flores con una botella de agua, una vez por noche. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.POTION) || PotionUtils.getPotion(stack) != Potions.WATER) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && water(server)) {
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, new ItemStack(Items.GLASS_BOTTLE));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /**
     * Riega las flores de debajo. Vale una vez por noche; devuelve falso si es de día o si esta noche ya se regó. Es también
     * la entrada para el conjuro Rocío cuando se junten las ramas.
     */
    public boolean water(ServerPlayer player) {
        long day = level().getServer() == null ? 0 : com.codecinis.memoria.Memoria.dia(level().getServer());
        if (!level().isNight() || day == lastWaterDay) {
            return false;
        }
        lastWaterDay = day;
        waterNights++;
        playSound(SoundEvents.BOTTLE_EMPTY, 1, 1);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.2, 0.5, 0.02);
        }
        checkHealed(player);
        return true;
    }

    private void checkHealed(ServerPlayer player) {
        if (roots() <= 0 && waterNights >= WATER_NIGHTS && isAlive()) {
            Missions.onBrambleHealed(this, player);
            dryOut();
        }
    }

    /** Se seca y deja de estar. Donde estaba vuelven las flores blancas de debajo, si hay pasto libre donde ponerlas. */
    private void dryOut() {
        if (level() instanceof ServerLevel level) {
            net.minecraft.core.BlockPos center = blockPosition();
            net.minecraft.world.level.block.state.BlockState[] flowers = {Blocks.LILY_OF_THE_VALLEY.defaultBlockState(),
                    Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.LILY_OF_THE_VALLEY.defaultBlockState()};
            int placed = 0;
            for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                if (placed < flowers.length && (level.isEmptyBlock(pos) || level.getBlockState(pos).is(MissionFireBlock.BURNS))
                        && flowers[placed].canSurvive(level, pos) && random.nextInt(3) != 0) {
                    level.setBlockAndUpdate(pos, flowers[placed++]);
                }
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 12, 0.8, 0.3, 0.8, 0);
            playSound(SoundEvents.ROOTED_DIRT_BREAK, 1, 1.2F);
        }
        discard();
    }

    /**
     * Pone una Zarza en ese lugar, sobre el suelo, y pasto a su alrededor donde haya tierra con pasto libre: es «el pasto
     * más verde de la zona», y lo que el fuego necesita para llegar a ella.
     */
    public static WanderingBramble plant(ServerLevel level, net.minecraft.core.BlockPos column) {
        net.minecraft.core.BlockPos center = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        WanderingBramble bramble = new WanderingBramble(com.codecinis.CodeCinis.BRAMBLE.get(), level);
        bramble.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0, 0);
        level.addFreshEntity(bramble);
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 1, 3))) {
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) && pos.distManhattan(center) <= 4
                    && level.random.nextInt(4) != 0) {
                level.setBlockAndUpdate(pos, Blocks.GRASS.defaultBlockState());
            }
        }
        return bramble;
    }

    /** Alguien plantó una baya espinosa a su alrededor. */
    public void hedgePlanted(ServerPlayer player) {
        hedge++;
        if (hedge >= HEDGE && !isFenced()) {
            entityData.set(FENCED, true);
            Missions.onBrambleFenced(this, player);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level && source.is(DamageTypeTags.IS_FIRE)) {
            // Se le avisa a quien esté cerca: solo cuenta para quien tenga esta misión abierta.
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(this) <= 48 * 48) {
                    Missions.onBrambleBurned(this, player);
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("rt", (byte) roots());
        tag.putByte("hd", (byte) Math.min(127, hedge));
        tag.putByte("wn", (byte) Math.min(127, waterNights));
        tag.putLong("wd", lastWaterDay);
        tag.putByte("rc", (byte) reached);
        tag.putBoolean("fn", isFenced());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("rt")) {
            entityData.set(ROOTS_LEFT, (byte) Mth.clamp(tag.getByte("rt"), 0, ROOTS));
        }
        hedge = tag.getByte("hd");
        waterNights = tag.getByte("wn");
        lastWaterDay = tag.contains("wd") ? tag.getLong("wd") : -1;
        reached = tag.getByte("rc");
        entityData.set(FENCED, tag.getBoolean("fn"));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /**
     * Algo la toca. No lo empuja; pero si es un animal suelto, se aparta por su círculo. Es el aviso con que el juego ya
     * le dice a cada criatura quién la roza: no se busca a nadie.
     */
    @Override
    protected void doPush(Entity entity) {
        if (!level().isClientSide && tickCount % 10 == 0 && entity instanceof Animal animal && animal.isAlive()
                && !animal.isLeashed() && !animal.isPassenger()) {
            steer(animal);
        }
    }

    /** Solo el fuego la daña: que nadie pierda el tiempo atacándola. Los gólems de hierro la ignoran. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    /** No se mueve de lado ni hacia arriba. Se corrige al guardar la velocidad, no cada vez que el juego la pregunta. */
    @Override
    public void setDeltaMovement(Vec3 motion) {
        super.setDeltaMovement(motion.x == 0 && motion.z == 0 && motion.y <= 0 ? motion : new Vec3(0, Math.min(0, motion.y), 0));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ROOTED_DIRT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ROOTED_DIRT_BREAK;
    }
}
