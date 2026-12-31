package com.codecinis.ritual;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * El Sintonizador de Resonancia: una lente entre los brazos de un diapasón. Usado sobre el Pedestal, o al aire a ocho
 * bloques de uno, marca qué bloque falta o está mal puesto en el ritual. No se gasta. Lo de mostrar luz, bioma y altura
 * queda pendiente: pide texto en pantalla que nadie ha aprobado.
 */
public final class TunerItem extends Item {
    public TunerItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
            PedestalBlockEntity pedestal = Rituals.nearest(server, player.blockPosition());
            if (pedestal == null) {
                return InteractionResultHolder.pass(stack);
            }
            Rituals.tune(server, pedestal.getBlockPos(), pedestal, user);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
