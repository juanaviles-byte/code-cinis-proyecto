package com.codecinis.mas;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Una carta sin nada escrito. Sobre una criatura debil o tranquila, queda su retrato. */
public final class CartaEnBlanco extends Item {
    CartaEnBlanco(Properties p) { super(p); }
    @Override public InteractionResult interactLivingEntity(ItemStack s, Player p, LivingEntity q, InteractionHand m) { if (p instanceof ServerPlayer sp) Cartas.captura(sp, q, sp.getItemInHand(m)); return InteractionResult.sidedSuccess(p.level().isClientSide); }
}
