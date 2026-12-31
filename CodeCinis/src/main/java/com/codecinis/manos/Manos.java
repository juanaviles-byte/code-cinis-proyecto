package com.codecinis.manos;

import com.codecinis.CodeCinis;
import com.codecinis.core.*;
import com.codecinis.objetos.Cosas;
import com.codecinis.viva.Lista;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.*;

/**
 * La mano de cada clase. Todas llevan algo suyo que ocupa su casilla: las que pelean con instrumento, el instrumento; las demás, el
 * objeto propio de esa clase. Con él en la mano los poderes responden igual que con la mano vacía. El Pulso sin forma toma la de su dueño.
 */
public final class Manos {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    public static final RegistryObject<Item> PULSO = OBJETOS.register("pulso", () -> new Pulso(-1));
    private static final Map<Integer, RegistryObject<Item>> SUYO = new TreeMap<>();
    static { for (int c = 25; c < 45; c++) if (c != 40) { int n = c; SUYO.put(c, OBJETOS.register("mano_" + c, () -> new Pulso(n))); } }

    private Manos() { }

    public static void conecta(IEventBus bus) { OBJETOS.register(bus); Pestana.conecta(bus); MinecraftForge.EVENT_BUS.register(Manos.class); }

    /** Mano vacía, o con el Pulso: para los poderes es lo mismo. */
    public static boolean libre(ItemStack s) { return s.isEmpty() || es(s); }
    public static boolean es(ItemStack s) { return s.getItem() instanceof Pulso; }
    public static boolean libre(Player p) { return libre(p.getMainHandItem()); }
    public static boolean conPulso(int clase) { return SUYO.containsKey(clase); }
    private static int clase(Player p) { return p.getCapability(PlayerDataEvents.DATA).map(CodeCinisPlayerData::archetype).orElse(-1); }
    /** Lo que esa clase lleva en la mano: su instrumento o el Pulso. */
    public static ItemStack suyo(int clase) {
        if (conPulso(clase)) return new ItemStack(SUYO.get(clase).get()); if (clase == com.codecinis.alchemy.GrandAlchemist.number()) return new ItemStack(CodeCinis.FLASK.get()); Lista l = Lista.de(clase); if (l == null) return ItemStack.EMPTY;
        Item i = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, l.name().toLowerCase(Locale.ROOT))); return i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i);
    }
    /** Se lo da si no lo lleva: primero a la mano, si la tiene vacía, y si no a la barra. */
    public static void da(ServerPlayer p) {
        ItemStack s = suyo(clase(p)); Inventory i = p.getInventory(); if (s.isEmpty() || i.countItem(s.getItem()) > 0) return;
        if (i.getSelected().isEmpty()) { i.setItem(i.selected, s); return; } for (int k = 0; k < 9; k++) if (i.getItem(k).isEmpty()) { i.setItem(k, s); return; } i.placeItemBackInInventory(s);
    }

    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p && conPulso(clase(p))) da(p); }
    @SubscribeEvent public static void alRevivir(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p && conPulso(clase(p))) da(p); }
    /** El Pulso no se pierde al morir ni se acumula: vuelve solo. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void alCaer(LivingDropsEvent e) { if (e.getEntity() instanceof Player) e.getDrops().removeIf(x -> es(x.getItem())); }

    // ------------------------------------------------------------------ recoger sin tapar la mano

    private static final Map<UUID, Integer> VACIA = new HashMap<>();
    /** Si pelea con la mano vacía y la tiene vacía, lo que recoge va a otra casilla. Con la mochila llena, entra donde pueda. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alIrARecoger(EntityItemPickupEvent e) { if (e.getEntity() instanceof ServerPlayer p && !e.isCanceled()) { if (conPulso(clase(p)) && p.getInventory().getSelected().isEmpty()) VACIA.put(p.getUUID(), p.getInventory().selected); else VACIA.remove(p.getUUID()); } }
    /** Al cerrar el mundo no queda nada para el siguiente. */
    @SubscribeEvent public static void alCerrar(net.minecraftforge.event.server.ServerStoppedEvent e) { VACIA.clear(); }
    @SubscribeEvent public static void alRecoger(PlayerEvent.ItemPickupEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; Integer k = VACIA.remove(p.getUUID()); Inventory i = p.getInventory(); if (k == null || k != i.selected || i.getItem(k).isEmpty() || es(i.getItem(k))) return;
        for (int j = 9; j < 45; j++) { int c = j % 36; if (c != k && i.getItem(c).isEmpty()) { i.setItem(c, i.getItem(k)); i.setItem(k, ItemStack.EMPTY); return; } }
    }

    /** No pega más ni menos que la mano. Toma la forma de la clase de quien lo lleva; si esa clase ya tiene instrumento, se va. */
    public static final class Pulso extends Item {
        public final int clase;
        Pulso(int c) { super(new Properties().stacksTo(1).fireResistant()); clase = c; }
        @Override public void inventoryTick(ItemStack s, net.minecraft.world.level.Level l, net.minecraft.world.entity.Entity e, int k, boolean mano) {
            if (l.isClientSide || e.tickCount % 10 != 0 || !(e instanceof ServerPlayer p) || p.isCreative()) return; int c = clase(p); if (c < 0 || c == clase) return; Inventory i = p.getInventory(); if (k >= i.getContainerSize() || i.getItem(k) != s) return;
            ItemStack q = suyo(c); i.setItem(k, conPulso(c) && i.countItem(q.getItem()) == 0 ? q : ItemStack.EMPTY);
        }
        @Override public void appendHoverText(ItemStack s, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level l, List<Component> t, TooltipFlag f) { if (clase >= 0) t.add(Component.translatable("codecinis.mano." + clase).withStyle(net.minecraft.ChatFormatting.GRAY)); t.add(Component.translatable(clase < 0 ? "codecinis.pulso.dice" : "codecinis.mano.dice").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean otra) { return otra || !a.is(b.getItem()); }
    }
}
