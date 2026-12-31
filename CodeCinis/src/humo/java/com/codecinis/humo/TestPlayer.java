package com.codecinis.humo;

import static com.codecinis.humo.BookKeepingChecks.check;

import com.codecinis.CodeCinis;
import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import com.codecinis.core.CodeCinisColecciones;

/** Un jugador de verdad para el servidor, sin red, que entra, muere, reaparece y sale como cualquier otro. */
final class TestPlayer implements AutoCloseable {
    final ServerLevel level;
    private final MinecraftServer server;
    private final GameProfile profile = new GameProfile(UUID.randomUUID(), "humo");
    final Vec3 spot;
    ServerPlayer player;

    TestPlayer(GameTestHelper helper) {
        level = helper.getLevel();
        server = level.getServer();
        spot = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        join();
    }

    private void join() {
        player = new ServerPlayer(server, level, profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player);
        settle();
    }

    private void settle() {
        // Quien recién entra no recibe daño durante tres segundos. Las pruebas no esperan: se le quita ese resguardo.
        try {
            java.lang.reflect.Field shield = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            shield.setAccessible(true);
            shield.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
    }

    CodeCinisPlayerData data() {
        return player.getCapability(PlayerDataEvents.DATA).orElseThrow(IllegalStateException::new);
    }

    void rejoin() {
        server.getPlayerList().remove(player);
        join();
    }

    CodeCinisColecciones.Entry book() {
        return CodeCinisColecciones.get(server).of(player.getUUID());
    }

    /** Pone en esa casilla el único libro, esté donde esté. */
    void placeBook(int slot) {
        check(carried() == 1, "Antes de empezar debía llevar un libro y lleva " + carried());
        player.getInventory().setItem(slot, takeBook());
    }

    /** Quita el libro de su lugar o, si no está ahí, del inventario. */
    ItemStack takeBook() {
        CompoundTag kept = book().keptBook();
        if (kept != null) {
            book().setKeptBook(null);
            CodeCinisColecciones.get(server).setDirty();
            return ItemStack.of(kept);
        }
        if (ModList.get().isLoaded("curios") && CuriosSlots.count(player, CodeCinis.BOOK.get()) > 0) {
            return CuriosSlots.take(player, CodeCinis.BOOK.get());
        }
        Inventory inventory = player.getInventory();
        for (int from = 0; from < inventory.getContainerSize(); from++) {
            if (inventory.getItem(from).is(CodeCinis.BOOK.get())) {
                return inventory.removeItemNoUpdate(from);
            }
        }
        throw new GameTestAssertException("No lleva ningún libro");
    }

    void travel(ServerLevel to) {
        player.teleportTo(to, spot.x, 100, spot.z, 0, 0);
        check(player.level() == to, "No cambió de dimensión");
    }

    int booksIn(ServerLevel where) {
        int count = 0;
        for (Entity entity : where.getAllEntities()) {
            count += entity instanceof ItemEntity dropped && dropped.getItem().is(CodeCinis.BOOK.get()) ? 1 : 0;
        }
        return count;
    }

    /** Un solo libro, y en su lugar: la ranura de Curios o, sin Curios, guardado por Code Cinis. */
    void expectBookInPlace(String when) {
        expectOneBook(when);
        boolean inPlace = ModList.get().isLoaded("curios") ? CuriosSlots.isIn(player, "code_cinis", CodeCinis.BOOK.get())
                : book().keptBook() != null;
        check(inPlace, "El libro no estaba en su lugar " + when);
    }

    void kill() {
        player.kill();
        check(player.isDeadOrDying(), "No murió");
    }

    void respawn() {
        player = server.getPlayerList().respawn(player, false);
        settle();
    }

    void die() {
        kill();
        check(outside() == 0, "Al morir, el libro salió del jugador (tumba o suelo)");
        respawn();
    }

    void expectOneBook(String when) {
        check(carried() == 1, "Debía llevar un solo libro " + when + " y lleva " + carried());
        check(outside() == 0, "Hay " + outside() + " libros fuera del jugador " + when);
    }

    void expectOneBookInCurios(String when) {
        int worn = CuriosSlots.count(player, CodeCinis.BOOK.get());
        check(worn == 1 && carried() == 1 && outside() == 0, "Debía haber un solo libro, en su ranura, " + when
                + ": ranura " + worn + ", en total " + carried() + ", fuera " + outside());
    }

    /** Todos los que lleva: en su lugar, en otra ranura o en el inventario. */
    int carried() {
        return player.getInventory().countItem(CodeCinis.BOOK.get()) + (book().keptBook() != null ? 1 : 0)
                + (ModList.get().isLoaded("curios") ? CuriosSlots.count(player, CodeCinis.BOOK.get()) : 0);
    }

    int outside() {
        return outside(CodeCinis.BOOK.get());
    }

    /** Cuántos hay cerca, en el suelo o guardados en un bloque (la tumba). */
    int outside(Item item) {
        int count = 0;
        for (Entity entity : nearby()) {
            if (entity instanceof ItemEntity dropped && dropped.getItem().is(item)) {
                count += dropped.getItem().getCount();
            }
        }
        for (BlockEntity block : blocks()) {
            count += count(block.saveWithFullMetadata(), item);
        }
        return count;
    }

    int graves() {
        return (int) blocks().stream().filter(block -> block.getClass().getName().contains("gravestone")).count();
    }

    /** La marca de clase de cada tumba cercana, en el orden en que se encuentran. Cero es «sin marca». */
    List<Long> graveMarks() {
        List<Long> marks = new ArrayList<>();
        for (BlockEntity block : blocks()) {
            if (block.getClass().getName().contains("gravestone")) {
                marks.add(block.getPersistentData().getLong(com.codecinis.core.tumba.MarcaTumba.CLAVE));
            }
        }
        return marks;
    }

    private static int count(net.minecraft.nbt.Tag tag, Item item) {
        int count = 0;
        if (tag instanceof net.minecraft.nbt.CompoundTag compound) {
            if (compound.contains("id", net.minecraft.nbt.Tag.TAG_STRING) && compound.contains("Count")
                    && ItemStack.of(compound).is(item)) {
                return compound.getByte("Count");
            }
            for (String key : compound.getAllKeys()) {
                // «Equipment» es la copia de adorno con que Gravestone dibuja al fantasma: no se devuelve.
                if (!key.equalsIgnoreCase("equipment")) {
                    count += count(compound.get(key), item);
                }
            }
        } else if (tag instanceof net.minecraft.nbt.ListTag list) {
            for (net.minecraft.nbt.Tag child : list) {
                count += count(child, item);
            }
        }
        return count;
    }

    private List<Entity> nearby() {
        List<Entity> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.position().closerThan(spot, 4)) {
                found.add(entity);
            }
        }
        return found;
    }

    private List<BlockEntity> blocks() {
        List<BlockEntity> found = new ArrayList<>();
        BlockPos center = BlockPos.containing(spot);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -3, -2), center.offset(2, 4, 2))) {
            BlockEntity block = level.getBlockEntity(pos);
            if (block != null && !block.getClass().getName().contains("StructureBlock")) {
                found.add(block);
            }
        }
        return found;
    }

    /** Se va y no deja nada: el caso siguiente empieza limpio. */
    @Override
    public void close() {
        server.getPlayerList().remove(player);
        blocks().forEach(block -> level.removeBlockEntity(block.getBlockPos()));
        for (Entity entity : nearby()) {
            if (entity instanceof ItemEntity) {
                entity.discard();
            }
        }
    }
}
