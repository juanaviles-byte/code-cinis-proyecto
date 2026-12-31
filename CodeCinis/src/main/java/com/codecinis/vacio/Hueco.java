package com.codecinis.vacio;

import com.codecinis.hilo.Hilo;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Un agujero en el casillero. Es el Libro que Falta, y no se puede perder: si estorba o queda en otra parte, vuelve solo al libro. Cada
 * vez que sale es otra copia, y las de antes dejan de valer: asi nunca hay dos.
 */
public final class Hueco extends Item {
    Hueco() { super(new Properties().stacksTo(1).fireResistant()); }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (p instanceof ServerPlayer q && suyo(q, s)) { CompoundTag t = new CompoundTag(); t.putString("que", "rueda"); Hilo.a(q, "vacio", t); } return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
    @Override public boolean onDroppedByPlayer(ItemStack s, Player p) { if (p instanceof ServerPlayer q && suyo(q, s)) { Suyo u = Suyo.de(q); u.guardado = true; u.guarda(q); s.setCount(0); Queda.cuenta(q); } return false; }
    @Override public boolean onEntityItemUpdate(ItemStack s, ItemEntity e) { e.discard(); return true; }
    @Override public boolean canFitInsideContainerItems() { return false; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean c) { return c; }
    @Override public void initializeClient(Consumer<IClientItemExtensions> c) { c.accept(com.codecinis.client.vacio.DibujoHueco.COMO); }

    static ItemStack hace(ServerPlayer p, Suyo u) { ItemStack s = new ItemStack(ConectaVacio.HUECO.get()); CompoundTag t = s.getOrCreateTag(); t.putUUID("de", p.getUUID()); t.putInt("copia", ++u.copia); t.putInt("etapa", Math.max(1, u.c.etapa)); return s; }
    static boolean suyo(ServerPlayer p, ItemStack s) { Suyo u = Suyo.de(p); return s.is(ConectaVacio.HUECO.get()) && s.hasTag() && s.getTag().hasUUID("de") && s.getTag().getUUID("de").equals(p.getUUID()) && s.getTag().getInt("copia") == u.copia && !u.guardado && !u.c.cerrado; }

    /** Una vez por segundo, solo para quien ya lo tiene: que este el que vale y ninguno mas. */
    static void revisa(ServerPlayer p, Suyo u) {
        var v = p.getInventory(); boolean esta = false, cambio = false; for (int i = 0; i < v.getContainerSize(); i++) { ItemStack s = v.getItem(i); if (!s.is(ConectaVacio.HUECO.get())) continue; if (esta || !suyo(p, s)) { v.setItem(i, ItemStack.EMPTY); cambio = true; } else { esta = true; if (s.getTag().getInt("etapa") != u.c.etapa) s.getTag().putInt("etapa", u.c.etapa); if (v.getFreeSlot() < 0) { guarda(p, u, i); return; } } }
        ItemStack m = p.containerMenu.getCarried(); if (m.is(ConectaVacio.HUECO.get())) { if (!esta && suyo(p, m)) esta = true; else { p.containerMenu.setCarried(ItemStack.EMPTY); cambio = true; } }
        if (!esta && !u.guardado) { u.guardado = true; u.guarda(p); Queda.cuenta(p); } if (cambio) p.inventoryMenu.broadcastChanges();
    }
    private static void guarda(ServerPlayer p, Suyo u, int i) { u.guardado = true; u.guarda(p); p.getInventory().setItem(i, ItemStack.EMPTY); Queda.di(p, "codecinis.vacio.aviso.estorba"); Queda.cuenta(p); }
    /** Antes de que caiga lo demas: el no cae. */
    static void alCaer(ServerPlayer p, Suyo u) { var v = p.getInventory(); for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).is(ConectaVacio.HUECO.get())) v.setItem(i, ItemStack.EMPTY); if (!u.guardado) { u.guardado = true; u.guarda(p); } }
    static boolean saca(ServerPlayer p, Suyo u) { if (!u.guardado || u.c.etapa < 1 || u.c.cerrado || p.getInventory().getFreeSlot() < 0) return false; ItemStack s = hace(p, u); u.guardado = false; u.guarda(p); if (!p.getInventory().add(s)) { u.guardado = true; u.guarda(p); return false; } return true; }
    static boolean enMano(ServerPlayer p) { return suyo(p, p.getMainHandItem()) || suyo(p, p.getOffhandItem()); }
}
