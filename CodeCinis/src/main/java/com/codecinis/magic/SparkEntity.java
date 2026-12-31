package com.codecinis.magic;

import com.codecinis.CodeCinis;
import com.codecinis.net.BookFx;
import com.codecinis.net.BookNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Chispa: una semilla de brasa. Vive cerca de medio segundo y nunca se guarda con el mundo. Enciende fogatas y velas; no prende fuego
 * a nada más, ni siquiera a lo que golpea.
 */
public final class SparkEntity extends ThrowableProjectile {
    /**
     * Un bloque y medio por tick: cruza su alcance en cuatro décimas de segundo, para que se alcance a ver volar. El
     * alcance, el daño y el costo no cambian. Los alcances (6, 12 y 24) son múltiplos de 1,5: nunca llega más lejos.
     */
    static final float SPEED = 1.5F;
    /** Las sumas con decimales pueden dar 11,999999 en vez de 12: con esta holgura igual cuenta como llegado. */
    private static final double RANGE_SLACK = 0.01;
    /** Cuánto ha usado este conjuro quien la lanzó: el cliente lo dibuja espectacular si ya lo domina. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> USES = net.minecraft.network.syncher.SynchedEntityData
            .defineId(SparkEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> WEAK = net.minecraft.network.syncher.SynchedEntityData
            .defineId(SparkEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

    /** Ticks que espera junto a los ojos de quien la lanza: así sale la repetición. */
    private int wait;
    private double range = Spells.SPARK_RANGE;
    private float damage = Spells.SPARK_DAMAGE;
    private Vec3 start = Vec3.ZERO;
    /** Ticks y bloques en vuelo, solo en el cliente. */
    private int flown;
    private double travelled;
    /** Es la repetición que presta Candil: suena más bajo. */
    private boolean repeat;
    /** Salió entera, de la página arrancada: raspa el suelo donde cae. Las demás solo lo tiznan. */
    private boolean entera;
    /** Lanzada sin Brasa en una pelea: Deuda que nace si alcanza a un enemigo. Si no, queda en nada. */
    private int owed;

    public SparkEntity(EntityType<? extends SparkEntity> type, Level level) {
        super(type, level);
    }

    static SparkEntity launch(LivingEntity owner, double range, float damage, int wait) {
        SparkEntity spark = new SparkEntity(CodeCinis.SPARK.get(), owner.level());
        spark.setOwner(owner);
        spark.range = range;
        spark.damage = damage;
        spark.wait = wait;
        spark.repeat = wait > 0;
        spark.entityData.set(WEAK, wait > 0);
        spark.entityData.set(USES, (byte) Math.min(255, Spells.usesOf(owner, Spells.SPARK)));
        spark.waitBeside(owner);
        if (wait == 0) {
            spark.fly(owner);
        }
        owner.level().addFreshEntity(spark);
        return spark;
    }

    /** De la página arrancada. */
    static void launchFull(LivingEntity owner, double range, float damage) {
        launch(owner, range, damage, 0).entera = true;
    }

    /** Sin Brasa y sin nada en juego: una chispa pequeña. */
    static void launchWeak(LivingEntity owner, double range, float damage) {
        launch(owner, range, damage, 0).entityData.set(WEAK, true);
    }

    /** Sin Brasa y en una pelea: vuela entera, pero solo vale si alcanza a un enemigo. */
    static void launchOwed(LivingEntity owner, double range, float damage, int owed) {
        launch(owner, range, damage, 0).owed = owed;
    }

    private void waitBeside(LivingEntity owner) {
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        start = position();
    }

    /**
     * Sale hacia donde mira quien la lanza, a su velocidad justa. No suma la velocidad de quien lanza: cayendo o planeando
     * iría a más de 3 bloques por tick y se pasaría de su alcance.
     */
    private void fly(LivingEntity owner) {
        Vec3 way = Vec3.directionFromRotation(owner.getXRot(), owner.getYRot());
        shoot(way.x, way.y, way.z, SPEED, 0);
        hasImpulse = true;
        SpellSounds.spark(level(), position(), repeat);
    }

    /** Bloques que lleva en vuelo, para dibujarla. Solo en el cliente. */
    public float travelled(float partialTick) {
        return flown == 0 ? 0 : (float) (travelled - (1 - partialTick) * getDeltaMovement().length());
    }

    public int uses() {
        return entityData.get(USES) & 0xFF;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(WEAK, false);
        entityData.define(USES, (byte) 0);
    }

    /** Es la repetición: se dibuja más pequeña y deja menos rastro. */
    public boolean isWeak() {
        return entityData.get(WEAK);
    }

    @Override
    protected float getGravity() {
        return 0;
    }

    @Override
    public void tick() {
        if (!level().isClientSide && wait > 0) {
            if (!(getOwner() instanceof LivingEntity owner) || !owner.isAlive() || owner.level() != level()) {
                discard();
                return;
            }
            waitBeside(owner);
            if (--wait == 0) {
                fly(owner);
            }
            return;
        }
        double fromX = getX();
        double fromY = getY();
        double fromZ = getZ();
        Vec3 motion = getDeltaMovement();
        super.tick();
        if (!isRemoved()) {
            // El juego frena un 1 % por tick todo lo que se lanza. La línea no se frena: avanza justo 3 bloques por tick y
            // así termina en su alcance. Frenada, le faltaba un pelo al cuarto tick y volaba un quinto: 14,7 bloques y no 12.
            setDeltaMovement(motion);
        }
        if (level().isClientSide) {
            if (getDeltaMovement().lengthSqr() > 0.01 && ++flown <= 20) {
                double before = travelled;
                travelled += position().distanceTo(new Vec3(fromX, fromY, fromZ));
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.codecinis.client.fx.SparkRenderer.after(this, fromX, fromY, fromZ, before, travelled));
            }
        } else if (isInWater() || position().distanceTo(start) >= range - RANGE_SLACK || tickCount > 100) {
            fade();
        }
    }

    /**
     * Solo alcanza a criaturas. Cuadros, marcos, soportes de armadura, botes y cristales no son de quién pelea: la línea los
     * atraviesa sin tocarlos, porque ningún conjuro daña ni cambia construcciones.
     */
    @Override
    protected boolean canHitEntity(Entity target) {
        return target instanceof LivingEntity living && !(living instanceof net.minecraft.world.entity.decoration.ArmorStand)
                && super.canHitEntity(target);
    }

    @Override
    protected void onHit(HitResult result) {
        if (level().isClientSide) {
            return;
        }
        Vec3 at = result.getLocation();
        if (result instanceof EntityHitResult hit) {
            Entity target = hit.getEntity();
            // Una criatura recién herida no recibe otro golpe por medio segundo. La brasa no espera: si acierta, daña.
            // Sin esto la repetición no haría nada, y tampoco una Chispa que llega junto con un espadazo. A otro jugador
            // o a un animal con dueño no se le quita ese respiro: solo a quien se pelea.
            boolean spared = target instanceof net.minecraft.world.entity.player.Player
                    || target instanceof net.minecraft.world.entity.OwnableEntity owned && owned.getOwnerUUID() != null;
            if (!spared) {
                target.invulnerableTime = 0;
            }
            float dealt = damage;
            if (owed > 0) {
                // Alcanzó a un enemigo: recibió algo que importa, y eso sí se debe. Si no era un enemigo, o ya no cabe
                // más Deuda, pega como una chispa débil y no suma nada.
                boolean counts = getOwner() instanceof net.minecraft.server.level.ServerPlayer player && Fights.isEnemy(target, player)
                        && Fights.owe(player, owed);
                if (counts) {
                    com.codecinis.book.BookSync.send((net.minecraft.server.level.ServerPlayer) getOwner());
                } else {
                    dealt = Spells.SPARK_REPEAT_DAMAGE;
                }
            }
            if (!repeat && getOwner() instanceof net.minecraft.server.level.ServerPlayer caster && Fights.isEnemy(target, caster)) {
                com.codecinis.mind.Mente.conjuroAcerto(caster);
            }
            target.hurt(damageSources().thrown(this, getOwner()), dealt);
            BookNetwork.fx(level(), new BookFx(hitKind(), at.x, at.y, at.z, 0, 0, 0, uses()));
            SpellSounds.sparkHit(level(), position(), true);
        } else if (result instanceof BlockHitResult hit) {
            light(hit.getBlockPos());
            if (entera && hit.getDirection() == net.minecraft.core.Direction.UP && level() instanceof net.minecraft.server.level.ServerLevel world) {
                com.codecinis.terreno.Impacto.golpea(world, at, com.codecinis.core.terreno.Cuenco.RASPA, getOwner(), 0xFF5A2C);
            }
            BookNetwork.fx(level(), new BookFx(hitKind(), at.x, at.y, at.z, hit.getDirection().getStepX(),
                    hit.getDirection().getStepY(), hit.getDirection().getStepZ(), uses()));
            SpellSounds.sparkHit(level(), at, false);
        }
        discard();
    }

    private void light(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if ((CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state))
                && mayInteract(level(), pos)) {
            level().setBlock(pos, state.setValue(BlockStateProperties.LIT, true), 11);
            level().playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
        }
    }

    private BookFx.Kind hitKind() {
        return repeat ? BookFx.Kind.SPARK_HIT_SMALL : BookFx.Kind.SPARK_HIT;
    }

    /** Se le acabó el camino: se deshace en el aire. */
    private void fade() {
        if (!repeat && getOwner() instanceof net.minecraft.server.level.ServerPlayer caster) {
            com.codecinis.mind.Mente.conjuroAlAire(caster);
        }
        Vec3 way = getDeltaMovement().normalize();
        BookNetwork.fx(level(), new BookFx(BookFx.Kind.SPARK_FIZZLE, getX(), getY() + getBbHeight() / 2, getZ(), (float) way.x,
                (float) way.y, (float) way.z, uses()));
        SpellSounds.sparkFizzle(level(), position());
        discard();
    }
}
