package com.codecinis.armadura;

import com.codecinis.CodeCinis;
import com.codecinis.manos.Manos;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * El traje de cada clase va por partes. Tomar una clase no le pone nada encima a nadie: su diseño se reparte en casco, peto,
 * pantalones y botas, y cada parte se fabrica sobre una armadura cualquiera. La pieza sigue siendo la misma: su protección, su
 * desgaste y sus encantamientos no cambian.
 */
public final class Traje {
    private static final DeferredRegister<RecipeSerializer<?>> RECETAS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, CodeCinis.ID);
    public static final RegistryObject<RecipeSerializer<Viste>> VISTE = RECETAS.register("viste", () -> new SimpleCraftingRecipeSerializer<>(Viste::new));
    public static final String MARCA = "cc_traje";
    public static final int CUANTOS = 2;
    private static final Map<Integer, String[]> CON = new TreeMap<>();
    private static final EquipmentSlot[] LUGAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static {
        try (InputStream i = Traje.class.getResourceAsStream("/data/codecinis/traje.json")) { JsonParser.parseReader(new InputStreamReader(i, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> CON.put(Integer.parseInt(e.getKey()), e.getValue().getAsString().split(","))); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private Traje() { }
    public static void conecta(IEventBus bus) { RECETAS.register(bus); }

    /** La clase cuyo diseño lleva esa pieza, o −1. */
    public static int de(ItemStack s) { return s.hasTag() && s.getTag().contains(MARCA) ? s.getTag().getInt(MARCA) : -1; }
    /** En cada juego: la pieza que el dibujo apartó un momento, por lugar de la mochila. */
    public static java.util.function.BiFunction<Player, Integer, ItemStack> aparte = (p, i) -> ItemStack.EMPTY;
    public static boolean lleva(Player p, EquipmentSlot q, int clase) { ItemStack s = p.getItemBySlot(q); return de(s.isEmpty() && p.level().isClientSide ? aparte.apply(p, q.getIndex()) : s) == clase; }
    /** Casco, peto, pantalones y botas: cuáles van vestidas para esa clase. */
    public static boolean[] zonas(Player p, int clase) { boolean[] z = new boolean[4]; for (int i = 0; i < 4; i++) z[i] = lleva(p, LUGAR[i], clase); return z; }
    public static boolean alguna(Player p, int clase) { for (EquipmentSlot q : LUGAR) if (lleva(p, q, clase)) return true; return false; }

    private static boolean sirve(ItemStack s, int clase) { for (String c : CON.getOrDefault(clase, new String[0])) if (c.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, new ResourceLocation(c.substring(1)))) : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(c)) return true; return false; }
    /** Con qué se viste, para decirlo. */
    public static Component material(int clase) { String[] c = CON.get(clase); if (c == null) return Component.empty(); return c[0].startsWith("#") ? Component.translatable("codecinis.traje.con." + clase) : BuiltInRegistries.ITEM.get(new ResourceLocation(c[0])).getDescription(); }
    /** De qué clase es ese objeto de la mano, o −1. */
    private static int dueno(ItemStack s) { if (s.getItem() instanceof Manos.Pulso q) return q.clase; for (int c : CON.keySet()) if ((c < 25 || c == 45) && Manos.suyo(c).is(s.getItem())) return c; return -1; }
    private static boolean pieza(ItemStack s) { return s.getItem() instanceof ArmorItem a && a.getEquipmentSlot().getType() == EquipmentSlot.Type.ARMOR; }

    /** Una armadura, el objeto de la clase, que vuelve, y dos de su material. Con tijeras en vez de eso, se le quita. */
    public static final class Viste extends CustomRecipe {
        public Viste(ResourceLocation id, CraftingBookCategory c) { super(id, c); }
        private static ItemStack hace(CraftingContainer c) {
            ItemStack a = ItemStack.EMPTY; int clase = -1, n = 0; boolean tijera = false; List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < c.getContainerSize(); i++) { ItemStack s = c.getItem(i); if (s.isEmpty()) continue; if (pieza(s)) { if (!a.isEmpty()) return ItemStack.EMPTY; a = s; } else if (s.is(Items.SHEARS)) { if (tijera) return ItemStack.EMPTY; tijera = true; } else { int d = dueno(s); if (d >= 0 && clase < 0) clase = d; else l.add(s); } }
            if (a.isEmpty()) return ItemStack.EMPTY; ItemStack r = a.copyWithCount(1); if (tijera) { if (clase >= 0 || !l.isEmpty() || de(a) < 0) return ItemStack.EMPTY; r.removeTagKey(MARCA); return r; } if (clase < 0 || l.size() != CUANTOS || de(a) == clase) return ItemStack.EMPTY; for (ItemStack s : l) { if (!sirve(s, clase)) return ItemStack.EMPTY; } r.getOrCreateTag().putInt(MARCA, clase); return r;
        }
        @Override public boolean matches(CraftingContainer c, Level l) { return !hace(c).isEmpty(); }
        @Override public ItemStack assemble(CraftingContainer c, RegistryAccess r) { return hace(c); }
        @Override public boolean canCraftInDimensions(int w, int h) { return w * h >= 4; }
        @Override public RecipeSerializer<?> getSerializer() { return VISTE.get(); }
        @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer c) {
            NonNullList<ItemStack> l = NonNullList.withSize(c.getContainerSize(), ItemStack.EMPTY); for (int i = 0; i < l.size(); i++) { ItemStack s = c.getItem(i); if (s.is(Items.SHEARS)) { ItemStack t = s.copy(); t.setDamageValue(t.getDamageValue() + 1); if (t.getDamageValue() < t.getMaxDamage()) l.set(i, t); } else if (!pieza(s) && dueno(s) >= 0) l.set(i, s.copyWithCount(1)); else if (s.hasCraftingRemainingItem()) l.set(i, s.getCraftingRemainingItem()); } return l;
        }
    }
}
