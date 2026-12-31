package com.codecinis.alchemy;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisColecciones;
import com.codecinis.story.Builds;
import com.codecinis.story.MissionFireBlock;
import com.codecinis.story.Missions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * El Matraz de Presión, el objeto del Gran Alquimista. Con el libro guardado se mantiene «usar» (L2) para cargar y se
 * suelta para lanzar. Se enrojece con la presión; al rojo vivo queda un segundo antes de estallar en la mano. La primera
 * carga completa al aire libre y lejos de construcciones estalla siempre: así empieza la primera misión.
 *
 * <p>Soltar la presión de a poco, agachado, es de la parte 4: el código queda, pero apagado ({@link Pressure#VENTING}).
 */
public final class PressureFlaskItem extends Item {
    public PressureFlaskItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!GrandAlchemist.is(player)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return Pressure.BURST_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    /** Al llegar al rojo vivo, y solo en ese tick, se decide si es el primer estallido. */
    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remaining) {
        if (Pressure.charged(remaining) == Pressure.FULL_TICKS && !Pressure.vents(living.isShiftKeyDown()) && living instanceof ServerPlayer player
                && level instanceof ServerLevel world) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS,
                    0.5F, 1.6F);
            if (isFirstBurst(world, player)) {
                player.stopUsingItem();
                burst(world, player, true);
            }
        }
    }

    /** La misión del primer estallido no ha empezado ni terminado, y está al aire libre y lejos de construcciones. */
    public static boolean isFirstBurst(ServerLevel level, ServerPlayer player) {
        CodeCinisColecciones.Entry book = CodeCinisColecciones.get(level.getServer()).of(player.getUUID());
        BlockPos pos = player.blockPosition();
        return Missions.neverStarted(book, Missions.FIRST) && level.canSeeSky(pos.above()) && !Builds.near(level, pos);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int remaining) {
        int charged = Pressure.charged(remaining);
        if (level.isClientSide && Pressure.lastMoment(charged)) {
            // Soltado a último momento: silba. Solo en el juego de quien lo soltó, y solo sonido.
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.codecinis.client.fx.Fx.whistle(living.getX(), living.getY() + 1, living.getZ()));
        }
        if (!Pressure.launches(charged) || !(level instanceof ServerLevel world) || !(living instanceof Player player)) {
            return;
        }
        FlaskEntity.launch(world, player, charged);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS,
                0.7F, 0.6F + Pressure.heat(charged) * 0.6F);
        player.getCooldowns().addCooldown(this, Pressure.REST_TICKS);
    }

    /** Se pasó: estalla en la mano. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
        if (level instanceof ServerLevel world && living instanceof ServerPlayer player) {
            burst(world, player, false);
        }
        return stack;
    }

    /**
     * El estallido en la mano. El primero no mata, deja correr un fuego corto por la hierba y abre la primera misión; los
     * demás solo duelen. Ninguno rompe bloques.
     */
    public static void burst(ServerLevel level, ServerPlayer player, boolean first) {
        player.getCooldowns().addCooldown(CodeCinis.FLASK.get(), Pressure.REST_TICKS * 2);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 1.3F);
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
        float damage = Pressure.handDamage(player.getHealth(), first);
        if (damage > 0) {
            player.hurt(level.damageSources().magic(), damage);
        }
        if (first) {
            Missions.onFirstBurst(level, player, MissionFireBlock.ignite(level, player.blockPosition(), Pressure.FIRST_FIRE_REACH));
        }
    }

    /**
     * Agachado mientras carga, la presión baja como vapor. Ocurre igual en el juego del jugador, para que el dibujo calce.
     * Apagado hasta la parte 4: con {@link Pressure#VENTING} en falso sale de inmediato y no hace nada.
     */
    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        LivingEntity living = event.getEntity();
        if (!Pressure.vents(living.isShiftKeyDown()) || !(event.getItem().getItem() instanceof PressureFlaskItem)) {
            return;
        }
        boolean empty = Pressure.ventedOut(event.getDuration());
        event.setDuration(Pressure.ventedRemaining(event.getDuration()));
        if (!empty && living.level() instanceof ServerLevel level && living.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, living.getX(), living.getY() + 1.1, living.getZ(), 2, 0.15, 0.1, 0.15, 0.01);
            level.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 2);
        }
    }
}
