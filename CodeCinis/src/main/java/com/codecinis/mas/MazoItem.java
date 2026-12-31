package com.codecinis.mas;

import com.codecinis.hilo.Hilo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** El mazo. Se lleva en su lugar o en la mano; al usarlo se abre en el libro. */
public final class MazoItem extends Item {
    MazoItem(Properties p) { super(p); }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand m) { if (p instanceof ServerPlayer s) { CompoundTag t = new CompoundTag(); t.putString("cual", "mazo"); Hilo.a(s, "abre", t); } return InteractionResultHolder.sidedSuccess(p.getItemInHand(m), l.isClientSide); }
}
