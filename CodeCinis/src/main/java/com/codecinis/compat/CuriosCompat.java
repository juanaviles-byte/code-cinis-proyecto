package com.codecinis.compat;

import com.codecinis.CodeCinis;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * El libro en una ranura de Curios, la suya o cualquier otra que lo admita: al morir se queda en ella. Es la única clase que nombra a Curios, que es opcional:
 * solo se usa si está instalado, y sin él nunca llega a cargarse.
 */
public final class CuriosCompat {
    /** La ranura propia: {@code data/codecinis/curios/slots/code_cinis.json}. */
    private static final String SLOT = "code_cinis";

    private CuriosCompat() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(CuriosCompat::onDropRules);
    }

    /** Curios suelta lo de sus ranuras a la vez que {@code BookKeeping} aparta el libro: esta regla evita que lo suelte. */
    private static void onDropRules(DropRulesEvent event) {
        if (event.getEntity() instanceof Player) {
            event.addOverride(stack -> stack.is(CodeCinis.BOOK.get()), ICurio.DropRule.ALWAYS_KEEP);
        }
    }

    /** Lo pone en su ranura. Devuelve falso si la ranura no existe o está ocupada. */
    public static boolean equip(Player player, ItemStack book) {
        return CuriosApi.getCuriosInventory(player).resolve().flatMap(slots -> slots.getStacksHandler(SLOT)).map(handler -> {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (handler.getStacks().getStackInSlot(slot).isEmpty()) {
                    handler.getStacks().setStackInSlot(slot, book);
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }

    /** El libro que está en una ranura, o vacío. Es el mismo objeto de la ranura, no una copia. */
    public static ItemStack find(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve().flatMap(slots -> slots.findFirstCurio(CodeCinis.BOOK.get()))
                .map(result -> result.stack()).orElse(ItemStack.EMPTY);
    }

    public static boolean hasBook(Player player) {
        return CuriosApi.getCuriosInventory(player).map(slots -> slots.isEquipped(CodeCinis.BOOK.get())).orElse(false);
    }
}
