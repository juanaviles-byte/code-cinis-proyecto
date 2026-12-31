package com.codecinis.humo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Las ranuras de Curios que usan las pruebas. Solo se carga con Curios instalado. */
final class CuriosSlots {
    private CuriosSlots() {
    }

    private static ICuriosItemHandler of(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).orElseThrow(() -> new IllegalStateException("Sin ranuras de Curios"));
    }

    static void put(ServerPlayer player, String slot, ItemStack stack) {
        of(player).setEquippedCurio(slot, 0, stack);
        if (count(player, stack.getItem()) == 0) {
            throw new IllegalStateException("La ranura " + slot + " no existe");
        }
    }

    static ItemStack take(ServerPlayer player, Item item) {
        var found = of(player).findFirstCurio(item).orElseThrow();
        ItemStack stack = found.stack().copy();
        of(player).setEquippedCurio(found.slotContext().identifier(), found.slotContext().index(), ItemStack.EMPTY);
        return stack;
    }

    static boolean isIn(ServerPlayer player, String slot, Item item) {
        return of(player).findCurio(slot, 0).filter(found -> found.stack().is(item)).isPresent();
    }

    static int count(ServerPlayer player, Item item) {
        return of(player).findCurios(item).stream().mapToInt(found -> found.stack().getCount()).sum();
    }
}
