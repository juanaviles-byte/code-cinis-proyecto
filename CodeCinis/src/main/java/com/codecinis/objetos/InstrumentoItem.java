package com.codecinis.objetos;

import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * El instrumento de una clase. Con su clase, los botones los atiende ella: aquí solo se cuida su aspecto. En manos de otro no
 * pega ni hace conjuros: con L2 dice dónde está quien sabe usarlo.
 */
public final class InstrumentoItem extends Item {
    public final int clase;
    private final String nombre;

    InstrumentoItem(int clase, String nombre) {
        super(new Properties().stacksTo(1).fireResistant());
        this.clase = clase;
        this.nombre = nombre;
    }

    /** Una vez por segundo y solo en la mano: toma el aspecto del rango de su dueño. Prestado, conserva el último. */
    @Override
    public void inventoryTick(ItemStack s, Level l, Entity e, int casilla, boolean enMano) {
        if (l.isClientSide || !enMano || e.tickCount % 20 != 0 || !Cosas.ENCENDIDA || !(e instanceof ServerPlayer p)) return;
        Portador j = Vivas.de(p);
        if (j == null || j.clase.numero != clase) return;
        int a = Cosas.aspectoDe(j.vivo.rango());
        if (a != Cosas.aspecto(s)) s.getOrCreateTag().putInt(Cosas.ASPECTO, a);
    }

    /** Que crezca no baja y sube la mano. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack antes, ItemStack s, boolean otraCasilla) { return otraCasilla || !antes.is(s.getItem()); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand mano) {
        ItemStack s = p.getItemInHand(mano);
        if (!(p instanceof ServerPlayer yo)) return InteractionResultHolder.success(s);
        ServerPlayer de = null;
        for (ServerPlayer q : yo.serverLevel().players()) {
            Portador j = q == yo ? null : Vivas.de(q);
            if (j != null && j.clase.numero == clase && (de == null || q.distanceToSqr(yo) < de.distanceToSqr(yo))) de = q;
        }
        yo.displayClientMessage(de == null ? Component.translatable("codecinis.objetos.no_es_tuyo", Cosas.titulo(clase))
                : Component.translatable("codecinis.objetos.su_dueno", Cosas.titulo(clase), (int) Math.sqrt(de.distanceToSqr(yo)), rumbo(yo, de)), true);
        (de == null ? Suena.FALTA : Suena.DUENO).en(yo);
        yo.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(s);
    }

    static Component rumbo(Entity de, Entity a) {
        return Component.translatable("codecinis.objetos.rumbo." + Direction.getNearest(a.getX() - de.getX(), 0, a.getZ() - de.getZ()).getName());
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("codecinis.objetos.instrumento", Cosas.titulo(clase)).withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("codecinis.viva." + nombre + ".oficio.hace").withStyle(ChatFormatting.DARK_GRAY));
    }
}
