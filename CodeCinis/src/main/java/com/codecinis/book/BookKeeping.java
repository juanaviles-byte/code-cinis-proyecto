package com.codecinis.book;

import com.codecinis.CodeCinis;
import com.codecinis.compat.CuriosCompat;
import com.codecinis.core.CodeCinisColecciones;
import java.util.Iterator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * El libro es único y tiene un solo lugar: su ranura de Curios o, sin Curios, los datos de Code Cinis. Si se guarda en un
 * cofre, una tolva, una mochila, un marco o cualquier otro sitio, vuelve a su ranura. Las copias que ya existan
 * desaparecen al tocarlas. Nada de esto toca las páginas: viven en el jugador, no en el objeto.
 *
 * <p>No recorre el mundo: mira al jugador una vez por segundo, junto con lo demás del libro, y cuando cierra un cofre o
 * suelta algo. Solo usa eventos de Forge: vale igual con mods de tumbas o de mochilas, o sin ellos.
 */
public final class BookKeeping {
    private BookKeeping() {
    }

    /**
     * Al morir, el libro de la ranura se queda en ella. Ninguno cae al suelo ni entra en una tumba: si el suyo estaba en el
     * inventario en ese instante, vuelve a su lugar con su nombre; los demás desaparecen. Actúa antes que los mods de tumbas.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack dropped = ItemStack.EMPTY;
            for (Iterator<ItemEntity> drops = event.getDrops().iterator(); drops.hasNext(); ) {
                ItemStack stack = drops.next().getItem();
                if (isBook(stack)) {
                    drops.remove();
                    dropped = dropped.isEmpty() ? stack : dropped;
                }
            }
            if (!dropped.isEmpty()) {
                settle(player, player.containerMenu, dropped);
            }
        }
    }

    /** El libro no se puede soltar: lo soltado desaparece y el suyo queda, o vuelve, a su lugar. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (isBook(event.getEntity().getItem())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                settle(player, player.containerMenu, event.getEntity().getItem());
                BookSync.send(player);
            }
        }
    }

    /** Un libro nunca queda tirado en el mundo: el que salga de un cofre roto, un marco o una tolva desaparece. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ItemEntity item && isBook(item.getItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        welcome(event.getEntity());
    }

    /** El último en actuar: otro mod puede devolver aquí el inventario que guardó al morir, con un libro dentro. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        welcome(event.getEntity());
    }

    /** Al cerrar un cofre, una mochila o lo que sea, el libro que quedó dentro vuelve. */
    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            settle(player, event.getContainer(), ItemStack.EMPTY);
            BookSync.send(player);
        }
    }

    /** En un marco no entra, y la copia que ya esté en uno desaparece al tocarlo. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean holding = isBook(event.getItemStack());
        if (event.getTarget() instanceof ItemFrame frame && isBook(frame.getItem())) {
            frame.setItem(ItemStack.EMPTY);
            event.setCanceled(true);
        } else if (holding) {
            event.setCanceled(true);
        }
        if (holding) {
            settle(player, player.containerMenu, ItemStack.EMPTY);
            BookSync.send(player);
        }
    }

    /** Provisional (D-12): más adelante el libro aparecerá entre las cenizas de una fogata. */
    private static void welcome(Player entity) {
        if (entity instanceof ServerPlayer player) {
            settle(player, player.containerMenu, ItemStack.EMPTY);
            BookSync.giveFirstPages(player);
            BookSync.send(player);
            com.codecinis.mind.Mente.enviar(player);
        }
    }

    /** La comprobación del jugador, una vez por segundo. Muerto no se toca: al reaparecer se ordena todo. */
    public static void check(ServerPlayer player) {
        if (player.isAlive() && settle(player, player.containerMenu, ItemStack.EMPTY)) {
            BookSync.send(player);
        }
    }

    /**
     * Deja un solo libro, en su lugar. Si su lugar está vacío, vuelve ahí el que ande por el cursor, el cofre abierto o el
     * inventario (con su nombre, si lo tiene) y, si no hay ninguno, uno nuevo. Los demás desaparecen. Devuelve si cambió algo.
     *
     * @param menu  lo que el jugador tiene abierto, o lo que acaba de cerrar
     * @param loose un libro que no está en ninguna casilla, como el que se intentó soltar
     */
    private static boolean settle(ServerPlayer player, AbstractContainerMenu menu, ItemStack loose) {
        CodeCinisColecciones all = CodeCinisColecciones.get(player.server);
        CodeCinisColecciones.Entry book = all.of(player.getUUID());
        // Alguien instaló Curios después: el libro guardado por Code Cinis pasa a la ranura.
        if (book.keptBook() != null && hasCurios() && CuriosCompat.equip(player, ItemStack.of(book.keptBook()))) {
            book.setKeptBook(null);
            all.setDirty();
        }
        ItemStack home = hasCurios() ? CuriosCompat.find(player) : ItemStack.EMPTY;
        boolean placed = !home.isEmpty() || book.keptBook() != null;
        ItemStack found = isBook(loose) ? loose.copy() : ItemStack.EMPTY;
        boolean changed = false;

        if (isBook(menu.getCarried())) {
            found = found.isEmpty() ? menu.getCarried().copy() : found;
            menu.setCarried(ItemStack.EMPTY);
            changed = true;
        }
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (isBook(stack) && stack != home && !(slot.container instanceof Inventory)) {
                found = found.isEmpty() ? stack.copy() : found;
                slot.set(ItemStack.EMPTY);
                changed = true;
                // Trataron de dejarlo en un cofre. Vuelve igual, pero no le gustó. Solo cuenta si el libro que faltaba de
                // su lugar era el de este jugador: uno que ya estaba dentro (un mundo antiguo, el de otro) no es culpa suya.
                // Tampoco la mesa de fabricar, que no es guardarlo.
                if (!placed && !(slot.container instanceof net.minecraft.world.inventory.CraftingContainer)) {
                    // Primero lo dice: herido, hoy ya no conversa.
                    com.codecinis.mind.Mente.reproche(player, "trata_de_guardar_el_libro_en_un_cofre_y_este");
                    com.codecinis.mind.Mente.agravio(player, com.codecinis.core.Confianza.Agravio.GUARDARLO_EN_UN_COFRE);
                }
            }
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (isBook(stack) && stack != home) {
                found = found.isEmpty() ? stack.copy() : found;
                inventory.setItem(slot, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (!placed) {
            ItemStack mine = found.isEmpty() ? new ItemStack(CodeCinis.BOOK.get()) : found;
            mine.setCount(1);
            if (!hasCurios() || !CuriosCompat.equip(player, mine)) {
                // Sin Curios, o sin su ranura: lo guarda Code Cinis.
                book.setKeptBook(mine.save(new CompoundTag()));
                all.setDirty();
            }
            changed = true;
        }
        if (changed) {
            menu.broadcastChanges();
        }
        return changed;
    }

    private static boolean hasCurios() {
        return ModList.get().isLoaded("curios");
    }

    private static boolean isBook(ItemStack stack) {
        return stack.is(CodeCinis.BOOK.get());
    }
}
