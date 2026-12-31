package com.codecinis.objetos;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Una cosa que solo su clase sabe poner en su lugar. En otras manos no queda muda: dice de quién es. */
public final class PrestadaItem extends Item {
    private final int clase;

    PrestadaItem(int clase, Properties p) {
        super(p);
        this.clase = clase;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand mano) {
        if (p instanceof ServerPlayer yo) {
            yo.displayClientMessage(Component.translatable("codecinis.objetos.no_es_tuyo", Cosas.titulo(clase)), true);
            Suena.FALTA.en(yo);
            yo.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.success(p.getItemInHand(mano));
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("codecinis.objetos.lo_hizo", Cosas.titulo(clase)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
