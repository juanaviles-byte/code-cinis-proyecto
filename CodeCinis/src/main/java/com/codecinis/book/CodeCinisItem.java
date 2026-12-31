package com.codecinis.book;

import com.codecinis.CodeCinis;
import com.codecinis.client.BookClient;
import com.codecinis.client.ClientBook;
import com.codecinis.compat.CuriosCompat;
import com.codecinis.core.CodeCinisColecciones;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;

/** El libro como objeto. Es solo la llave: todo lo que guarda vive en el jugador, así que perderlo no borra nada. */
public final class CodeCinisItem extends Item {
    public CodeCinisItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON));
    }

    /** En su lugar (ranura de Curios o guardado por Code Cinis) o en el inventario. */
    public static boolean isCarriedBy(Player player) {
        return isKeptFor(player) || ModList.get().isLoaded("curios") && CuriosCompat.hasBook(player) || isInInventory(player);
    }

    private static boolean isKeptFor(Player player) {
        return player instanceof ServerPlayer server
                ? CodeCinisColecciones.get(server.server).of(server.getUUID()).keptBook() != null
                : DistExecutor.unsafeRunForDist(() -> ClientBook::isKept, () -> () -> false);
    }

    static boolean isInInventory(Player player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(CodeCinis.BOOK.get()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> BookClient::open);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
