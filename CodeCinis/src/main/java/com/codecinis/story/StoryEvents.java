package com.codecinis.story;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lo que la historia escucha del juego. Todo por evento. */
public final class StoryEvents {
    private StoryEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryNetwork.sendClass(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryNetwork.sendClass(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StoryNetwork.sendClass(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Hearths.forget(event.getEntity().getUUID());
        Missions.forget(event.getEntity().getUUID());
    }

    /**
     * El jugador soltó un objeto. Si su lobo está echado y es carne, el lobo la recuerda: así come lo que le dejaron sin
     * tener que revisar el suelo.
     */
    @SubscribeEvent
    public static void onToss(net.minecraftforge.event.entity.item.ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            com.codecinis.beast.CinisWolf wolf = com.codecinis.beast.CinisWolf.of(player);
            if (wolf != null) {
                wolf.offered(event.getEntity());
            }
        }
    }

    /** Tocar una fogata (encenderla, cocinar en ella): desde ahora se sabe dónde está el fuego de ese jugador. */
    @SubscribeEvent
    public static void onUseCampfire(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof net.minecraft.world.level.block.CampfireBlock) {
            Hearths.seen(player, event.getPos());
        }
    }

    /** Apagar con la mano algo que todavía humea. */
    @SubscribeEvent
    public static void onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getState().is(com.codecinis.CodeCinis.MISSION_FIRE.get()) && event.getPlayer() instanceof ServerPlayer player) {
            Missions.onSmolderOut(player);
        }
    }

    /** Una baya espinosa plantada junto a una Zarza Errante cuenta para su cerco. Una fogata puesta es el fuego del jugador. */
    @SubscribeEvent
    public static void onPlace(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (event.getPlacedBlock().getBlock() instanceof net.minecraft.world.level.block.CampfireBlock && event.getEntity() instanceof ServerPlayer player) {
            Hearths.seen(player, event.getPos());
        }
        if (event.getPlacedBlock().is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH) && event.getEntity() instanceof ServerPlayer player
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            brambleNear(level, event.getPos(), HEDGE_RANGE).ifPresent(bramble -> bramble.hedgePlanted(player));
        }
    }

    /**
     * Encender fuego (yesca o carga ígnea) en el claro de una Zarza Errante no pone el fuego de Minecraft: pone el de la
     * misión, que solo quema plantas, tiene alcance contado y se apaga solo.
     */
    @SubscribeEvent
    public static void onLight(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        net.minecraft.world.item.ItemStack stack = event.getItemStack();
        if (!stack.is(net.minecraft.world.item.Items.FLINT_AND_STEEL) && !stack.is(net.minecraft.world.item.Items.FIRE_CHARGE)) {
            return;
        }
        java.util.Optional<com.codecinis.beast.WanderingBramble> bramble = brambleNear(event.getLevel(), event.getPos(), CLEARING_RANGE);
        if (bramble.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getEntity() instanceof ServerPlayer player && event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            // La yesca o la carga se gastan solo si de verdad encendió algo.
            if (!burnClearing(level, player, event.getPos().relative(event.getFace() == null ? net.minecraft.core.Direction.UP : event.getFace()),
                    bramble.get())) {
                return;
            }
            if (stack.is(net.minecraft.world.item.Items.FLINT_AND_STEEL)) {
                stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(event.getHand()));
            } else if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
    }

    private static final double HEDGE_RANGE = 7;
    private static final double CLEARING_RANGE = 8;

    /**
     * Prende el claro con el fuego de la misión. Es también la entrada para Aliento de Brasa cuando se junten las ramas.
     * Si hay algo construido cerca, no enciende nada. Devuelve verdadero solo si encendió algo: una planta o la Zarza.
     */
    public static boolean burnClearing(net.minecraft.server.level.ServerLevel level, ServerPlayer player, net.minecraft.core.BlockPos at,
            com.codecinis.beast.WanderingBramble bramble) {
        if (Builds.near(level, at)) {
            return false;
        }
        boolean lit = MissionFireBlock.ignite(level, at, MissionFireBlock.MAX_REACH) > 0;
        if (bramble.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) <= 9) {
            bramble.missionFire();
            lit = true;
        }
        return lit;
    }

    private static java.util.Optional<com.codecinis.beast.WanderingBramble> brambleNear(net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos, double range) {
        return level.getEntitiesOfClass(com.codecinis.beast.WanderingBramble.class, new net.minecraft.world.phys.AABB(pos).inflate(range, 4, range),
                bramble -> bramble.isAlive()).stream().findFirst();
    }

    /** El jugador pide un gesto al animal que mira (cruceta derecha). */
    static void gesture(ServerPlayer player, int entity) {
        net.minecraft.world.entity.Entity target = player.level().getEntity(entity);
        if (target != null) {
            com.codecinis.beast.Gestures.ask(player, target);
        }
    }
}
