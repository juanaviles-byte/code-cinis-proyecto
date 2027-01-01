package com.codecinis.libros;

import com.codecinis.CodeCinis;
import com.codecinis.core.libros.Libros;
import com.codecinis.core.libros.Libros.*;
import com.codecinis.hilo.Hilo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.*;

/** Los libros del mundo: se encuentran, se leen y lo leido queda en el Cuaderno aunque el libro se pierda. */
public final class ConectaLibros {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    public static final RegistryObject<Item> LIBRO = OBJETOS.register("libro", LibroItem::new);
    private ConectaLibros() { }
    public static void conecta(IEventBus bus) { OBJETOS.register(bus); Hallazgo.conecta(bus); MinecraftForge.EVENT_BUS.register(ConectaLibros.class); MinecraftForge.EVENT_BUS.register(Rastros.class); Hilo.atiende("libros", (p, t) -> cuenta(p)); }

    public static Leidos leidos(ServerPlayer p) { return new Leidos(Hilo.lee(p, "libros").getByteArray("l")); }
    private static void cuenta(ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putByteArray("l", leidos(p).guarda()); Hilo.a(p, "libros", t); }

    /** Lo anota y se lo abre. Primero queda guardado y despues se muestra. Verdadero si no lo habia leido. */
    public static boolean lee(ServerPlayer p, Ejemplar e) {
        CompoundTag g = Hilo.lee(p, "libros"); Leidos l = new Leidos(g.getByteArray("l")); boolean nuevo = l.lee(e.libro(), e.parte()); if (nuevo) { g.putByteArray("l", l.guarda()); Hilo.guarda(p, "libros", g); }
        CompoundTag t = new CompoundTag(); t.putByteArray("l", l.guarda()); t.putInt("abre", e.libro().num()); t.putInt("parte", e.parte()); t.putBoolean("nuevo", nuevo); Hilo.a(p, "libros", t); return nuevo;
    }

    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) cuenta(p); }
    /** En un atril se lee ahi mismo, sin sacarlo. Agachado y con la mano vacia, se saca. */
    @SubscribeEvent public static void alTocar(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel().getBlockEntity(e.getPos()) instanceof LecternBlockEntity a)) return; Ejemplar x = LibroItem.cual(a.getBook()); if (x == null) return;
        e.setCanceled(true); e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide)); if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p)) return;
        if (!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty() || !p.mayBuild()) { lee(p, x); return; }
        ItemStack s = a.getBook().copy(); a.clearContent(); LecternBlock.resetBookState(p, p.level(), e.getPos(), p.level().getBlockState(e.getPos()), false); p.getInventory().placeItemBackInInventory(s); p.level().playSound(null, e.getPos(), SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1, 1);
    }
}
