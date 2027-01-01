package com.codecinis.compat;

import com.codecinis.CodeCinis;
import com.codecinis.client.ClientSecrets;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * JEI no cuenta secretos: lo que el servidor marca como oculto para este jugador sale de su lista, y vuelve cuando lo
 * descubre. Solo existe si JEI está instalado: es JEI quien carga esta clase.
 */
@JeiPlugin
public final class JeiSecrets implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "secretos");
    private static IJeiRuntime runtime;
    private static final List<ItemStack> REMOVED = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    /** Una hoja de explicacion por cosa: para que sirve y, en los instrumentos, como se llega a su clase. */
    @Override
    public void registerRecipes(mezz.jei.api.registration.IRecipeRegistration r) {
        for (String n : new String[] {"code_cinis", "pedestal_de_resonancia", "sintonizador_de_resonancia", "altar_de_arcanos", "mesa_de_costura", "mortero", "pulso", "carta_en_blanco", "mazo", "matraz_de_presion", "mesa_de_viaje"}) if (!com.codecinis.mas.EdicionDelMundo.esconde(n)) hoja(r, n, net.minecraft.network.chat.Component.translatable("codecinis.jei." + n));
        for (List<String> k : List.of(com.codecinis.objetos.Minas.MINERALES, com.codecinis.objetos.Minas.PIEZAS)) for (String n : k) hoja(r, n, net.minecraft.network.chat.Component.translatable("codecinis.jei." + n));
        for (com.codecinis.viva.Lista l : com.codecinis.viva.Lista.values()) {
            String n = l.name().toLowerCase(java.util.Locale.ROOT); if (com.codecinis.viva.Lista.cerrada(l.numero) || l.numero == 2 || !com.codecinis.core.Activas.es(l.numero)) continue;
            hoja(r, n, net.minecraft.network.chat.Component.translatable("codecinis.jei.instrumento", l.titulo, net.minecraft.network.chat.Component.translatable("codecinis.camino.nota." + l.numero)));
        }
    }
    private static void hoja(mezz.jei.api.registration.IRecipeRegistration r, String n, net.minecraft.network.chat.Component dice) {
        Item i = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, n)); if (i != null && i != Items.AIR) r.addIngredientInfo(new ItemStack(i), VanillaTypes.ITEM_STACK, dice);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) {
        runtime = jei;
        REMOVED.clear();
        ClientSecrets.listen(JeiSecrets::apply);
        apply();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        REMOVED.clear();
    }

    /** Los instrumentos de las clases en suspension: existen, pero no salen en la lista. */
    private static final java.util.Set<ResourceLocation> ESPERAN = java.util.Arrays.stream(com.codecinis.viva.Lista.values()).filter(l -> !com.codecinis.viva.Lista.cerrada(l.numero) && !com.codecinis.core.Activas.es(l.numero)).map(l -> ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, l.name().toLowerCase(java.util.Locale.ROOT))).collect(java.util.stream.Collectors.toSet());
    /** Lo de la partida de una sola clase se mira al entrar al mundo y no al cargar esta clase: JEI la carga antes de que existan nuestras cosas, y entonces no encontraba ninguna. */
    private static boolean mirada;
    private static void deLaEdicion() { if (mirada) return; mirada = true; for (ResourceLocation id : ForgeRegistries.ITEMS.getKeys()) if (id.getNamespace().equals(CodeCinis.ID) && com.codecinis.mas.EdicionDelMundo.esconde(id.getPath())) ESPERAN.add(id); }
    private static boolean esconde(ResourceLocation id) { return ClientSecrets.hidesItem(id) || ESPERAN.contains(id); }

    /** Devuelve a la lista lo que ya no es secreto y quita lo que lo es. */
    private static void apply() {
        if (runtime == null) {
            return;
        }
        deLaEdicion();
        List<ItemStack> back = REMOVED.stream()
                .filter(stack -> !esconde(ForgeRegistries.ITEMS.getKey(stack.getItem()))).toList();
        if (!back.isEmpty()) {
            runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, back);
            REMOVED.removeAll(back);
        }
        List<ItemStack> out = new ArrayList<>();
        java.util.Set<ResourceLocation> fuera = new java.util.HashSet<>(ClientSecrets.items()); fuera.addAll(ESPERAN);
        for (ResourceLocation id : fuera) {
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && item != Items.AIR && REMOVED.stream().noneMatch(stack -> stack.is(item))) {
                out.add(new ItemStack(item));
            }
        }
        if (!out.isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, out);
            REMOVED.addAll(out);
        }
    }

    /** Si JEI ya cargó esta pieza y le entregó su lista. Para las pruebas. */
    public static boolean ready() {
        return runtime != null;
    }

    /** Cuántas cosas tiene escondidas ahora. Para las pruebas. */
    public static int removed() {
        return REMOVED.size();
    }
}
