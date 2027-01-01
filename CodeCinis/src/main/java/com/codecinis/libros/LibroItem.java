package com.codecinis.libros;

import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.*;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Un libro del mundo. Cual es lo dice su NBT: {@code libro} y, si es un tomo, {@code parte}. Usarlo es leerlo; no se gasta. */
public final class LibroItem extends Item {
    LibroItem() { super(new Properties().stacksTo(16)); }
    public static ItemStack de(Ejemplar e) { ItemStack s = new ItemStack(ConectaLibros.LIBRO.get()); CompoundTag t = s.getOrCreateTag(); t.putString("libro", e.libro().id()); if (e.libro().partes() > 1) t.putInt("parte", e.parte()); return s; }
    @Nullable public static Ejemplar cual(ItemStack s) { CompoundTag t = s.getTag(); Libro l = t == null || !(s.getItem() instanceof LibroItem) ? null : Libros.de(t.getString("libro")); return l == null ? null : new Ejemplar(l, Math.max(0, Math.min(l.partes() - 1, t.getInt("parte")))); }
    /** El dibujo que le toca, de 0 a 3. */ public static int clase(ItemStack s) { Ejemplar e = cual(s); return e == null ? 0 : Math.max(0, Libros.CLASES.indexOf(e.libro().clase())); }

    @Override public Component getName(ItemStack s) { Ejemplar e = cual(s); if (e == null) return super.getName(s); Component t = Component.translatable(e.libro().clave() + ".titulo"); return e.libro().partes() > 1 ? Component.translatable("codecinis.libro.parte", t, e.parte() + 1, e.libro().partes()) : t; }
    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> d, TooltipFlag f) { Ejemplar e = cual(s); if (e == null) return; d.add(Component.translatable("codecinis.libro.de", Component.translatable("codecinis.libro.clase." + e.libro().clase()), Component.translatable(e.libro().autor(e.parte()))).withStyle(ChatFormatting.GRAY)); }
    /** Sobre un atril vacio se deja ahi. */
    @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) { var b = c.getLevel().getBlockState(c.getClickedPos()); return b.getBlock() instanceof net.minecraft.world.level.block.LecternBlock && cual(c.getItemInHand()) != null && net.minecraft.world.level.block.LecternBlock.tryPlaceBook(c.getPlayer(), c.getLevel(), c.getClickedPos(), b, c.getItemInHand()) ? InteractionResult.sidedSuccess(c.getLevel().isClientSide) : InteractionResult.PASS; }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand m) { ItemStack s = p.getItemInHand(m); Ejemplar e = cual(s); if (e == null) return InteractionResultHolder.pass(s); if (p instanceof ServerPlayer q) ConectaLibros.lee(q, e); return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
}
