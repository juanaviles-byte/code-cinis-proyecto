package com.codecinis.senales;

import com.codecinis.senales.Senal.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.*;

/** De donde salen las señales de la gente: un golpe, un cultivo arrancado, un fuego puesto, un disco. Las del mundo, el yunque, la tala, la campana y los conjuros las emite {@code Emisores}. */
public final class Fuentes {
    private Fuentes() { }
    private static ServerLevel l(Object x) { return x instanceof ServerLevel l ? l : null; }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alUsar(PlayerInteractEvent.RightClickBlock e) { ServerLevel l = l(e.getLevel()); if (l == null || e.isCanceled() || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return; Block b = l.getBlockState(e.getPos()).getBlock(); if (b instanceof JukeboxBlock) Senales.emite(l, Que.MUSICA, Medio.AIRE, e.getPos(), .7F, "", e.getEntity()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alHerir(LivingDamageEvent e) { ServerLevel l = l(e.getEntity().level()); if (l != null && !e.isCanceled() && e.getAmount() > 0 && e.getEntity() instanceof AbstractVillager v) Senales.emite(l, Que.MIEDO, Medio.AIRE, v.blockPosition(), .55F, e.getSource().getEntity() instanceof Enemy ? "ataque" : e.getSource().getEntity() instanceof ServerPlayer ? "golpe" : "", v); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alRomper(BlockEvent.BreakEvent e) { ServerLevel l = l(e.getLevel()); if (l == null || e.isCanceled()) return; BlockState s = e.getState(); if (s.getBlock() instanceof MushroomBlock || s.getBlock() instanceof HugeMushroomBlock || s.getBlock() instanceof CropBlock c && !c.isMaxAge(s) || s.is(BlockTags.SAPLINGS)) Senales.emite(l, Que.HERIDA, Medio.RAIZ, e.getPos(), .45F, id(s), e.getPlayer()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alPoner(BlockEvent.EntityPlaceEvent e) { ServerLevel l = l(e.getLevel()); if (l == null || e.isCanceled()) return; BlockState s = e.getPlacedBlock(); if (s.getBlock() instanceof BaseFireBlock) Senales.emite(l, Que.FUEGO, Medio.AIRE, e.getPos(), .8F, "", e.getEntity()); }
    private static String id(BlockState s) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }
}
