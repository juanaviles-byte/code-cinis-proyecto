package com.codecinis.manos;

import com.codecinis.CodeCinis;
import com.codecinis.objetos.Cosas;
import java.util.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** Todo lo nuestro junto, en su propia pestaña y en este orden. JEI lo muestra en el mismo orden. */
public final class Pestana {
    private static final DeferredRegister<CreativeModeTab> P = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CodeCinis.ID);
    private static final String[] PRIMERO = {"code_cinis", "pedestal_de_resonancia", "sintonizador_de_resonancia", "altar_de_arcanos", "mesa_de_costura", "mortero", "cama_de_siembra", "atril_de_clases", "percha", "pila", "matraz_de_presion", "mazo", "carta_en_blanco"};
    /** Lo que no es una cosa suelta: solo existe con datos dentro o lo pone el juego. */
    private static final Set<String> NO = Set.of("arma_forjada", "mineral", "mineral_dejado", "brebaje", "polvo", "pulso", "mascara", "luz_de_candil", "fuego_de_mision", "parte", "libro");

    /** En la pantalla del creativo cada quien ve lo suyo: lo de una clase cerrada solo aparece para quien la lleva. Lo dice el lado del cliente. */
    public static java.util.function.Predicate<ItemStack> esconde = s -> false;
    private static final class Suya extends CreativeModeTab {
        Suya(Builder b) { super(b); }
        private static Collection<ItemStack> ve(Collection<ItemStack> l) { return l.stream().filter(s -> !esconde.test(s) && !com.codecinis.mas.EdicionDelMundo.esconde(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())).toList(); }
        @Override public Collection<ItemStack> getDisplayItems() { return ve(super.getDisplayItems()); }
        /** El buscador del creativo y JEI leen esta otra lista: en la partida de una sola clase tampoco lleva lo que queda fuera. */
        @Override public Collection<ItemStack> getSearchTabDisplayItems() { Collection<ItemStack> l = super.getSearchTabDisplayItems(); return com.codecinis.core.Edicion.hay() ? l.stream().filter(s -> !com.codecinis.mas.EdicionDelMundo.esconde(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())).toList() : l; }
    }
    private Pestana() { }
    static void conecta(IEventBus bus) {
        P.register("todo", () -> CreativeModeTab.builder().title(Component.literal("Code Cinis")).icon(() -> uno("code_cinis")).withTabFactory(Suya::new).displayItems((q, s) -> todo().forEach(i -> s.accept(i, CERRADO.test(i) ? CreativeModeTab.TabVisibility.PARENT_TAB_ONLY : CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS))).build()); P.register(bus);
    }
    /** Lo que nunca sale en el buscador general. */
    private static final java.util.function.Predicate<ItemStack> CERRADO = s -> { String n = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(); return n.startsWith("mano_") && !n.equals("mano_43") || Set.of("cama_de_siembra", "percha", "pila", "espora_de_esbirro", "sombrero_de_esbirro", "costra", "vela_negra", "hueco", "cuenco", "hilo_rojo", "huso", "carrete", "campanilla", "venda_escrita", "peto_que_aprende").contains(n); };
    private static ItemStack uno(String n) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, n))); }
    static List<ItemStack> todo() {
        Map<String, ItemStack> l = new LinkedHashMap<>(); for (String n : PRIMERO) { ItemStack s = uno(n); if (!s.isEmpty()) l.put(n, s); }
        for (Item i : Cosas.todos()) { String n = BuiltInRegistries.ITEM.getKey(i).getPath(); l.putIfAbsent(n, new ItemStack(i)); }
        for (ResourceLocation r : BuiltInRegistries.ITEM.keySet()) if (r.getNamespace().equals(CodeCinis.ID) && !NO.contains(r.getPath())) l.putIfAbsent(r.getPath(), uno(r.getPath()));
        return new ArrayList<>(l.values());
    }
}
