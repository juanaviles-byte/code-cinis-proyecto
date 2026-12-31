package com.codecinis.mas;

import com.codecinis.CodeCinis;
import com.codecinis.core.partes.Partes;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Una parte cortada: se recoge, se guarda en un cofre o se regala. Cual es va anotado en ella, y se ve como la de la criatura. */
public final class ParteItem extends Item {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID); private static final String CUAL = "parte";
    public static final RegistryObject<Item> PARTE = OBJETOS.register("parte", ParteItem::new);
    private ParteItem() { super(new Properties()); }
    static void conecta(IEventBus bus) { OBJETOS.register(bus); }

    /** Cual es, o vacio. */ public static String id(ItemStack s) { return s.is(PARTE.get()) && s.hasTag() ? s.getTag().getString(CUAL) : ""; }
    public static ItemStack hace(String id, int n) { ItemStack s = new ItemStack(PARTE.get(), n); s.getOrCreateTag().putString(CUAL, id); return s; }
    /** Queda en el suelo, junto al corte, y salta un poco hacia quien corto. */
    static void cae(ServerPlayer p, Vec3 q, String id) { ItemEntity i = new ItemEntity(p.level(), q.x, q.y + .3, q.z, hace(id, 1)); Vec3 v = p.position().subtract(q).multiply(1, 0, 1); v = v.lengthSqr() < .01 ? Vec3.ZERO : v.normalize().scale(.08); i.setDeltaMovement(v.x, .2, v.z); i.setPickUpDelay(12); p.level().addFreshEntity(i); }

    /** Cuantas lleva encima, por cual. */
    public static Map<String, Integer> lleva(ServerPlayer p) { Map<String, Integer> m = new TreeMap<>(); var v = p.getInventory(); for (int i = 0; i < v.getContainerSize(); i++) { String id = id(v.getItem(i)); if (Partes.de(id) != null) m.merge(id, v.getItem(i).getCount(), Integer::sum); } return m; }
    /** Saca del inventario hasta esa cantidad. @return cuantas saco */
    static int quita(ServerPlayer p, String id, int n) { return id.isEmpty() || n <= 0 ? 0 : p.getInventory().clearOrCountMatchingItems(s -> id(s).equals(id), n, p.inventoryMenu.getCraftSlots()); }

    @Override public Component getName(ItemStack s) { Partes.Parte x = Partes.de(id(s)); return x == null ? super.getName(s) : Component.literal(x.nombre()); }
    @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { Partes.Parte x = Partes.de(id(s)); if (x == null) return; t.add(Component.literal(x.aporta()).withStyle(ChatFormatting.GRAY)); t.add(Component.translatable("codecinis.partes.puntos", x.puntos()).withStyle(ChatFormatting.DARK_GRAY)); t.add(Component.translatable("codecinis.partes.usa").withStyle(ChatFormatting.DARK_GRAY)); }
    /** Usarla la pasa al libro, con todas las iguales de esa mano. */
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player q, InteractionHand h) { ItemStack s = q.getItemInHand(h); if (!(q instanceof ServerPlayer p)) return InteractionResultHolder.sidedSuccess(s, true); String id = id(s); if (Partes.de(id) == null) return InteractionResultHolder.pass(s); int n = Costura.caben(p, id, s.getCount()); if (n == 0) { Costura.di(p, "lleno"); return InteractionResultHolder.fail(s); } s.shrink(n); Costura.suma(p, id, n); Costura.di(p, "allibro", Partes.de(id).nombre(), n); Costura.suena(p, net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, .9F); return InteractionResultHolder.consume(s); }
    @Override public void initializeClient(Consumer<IClientItemExtensions> c) { c.accept(com.codecinis.client.mas.DibujoParte.COMO); }
}
