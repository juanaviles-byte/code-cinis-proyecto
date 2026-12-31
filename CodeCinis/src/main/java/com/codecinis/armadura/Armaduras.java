package com.codecinis.armadura;

import com.codecinis.CodeCinis;
import com.codecinis.core.Pillar;
import java.util.*;
import net.minecraft.sounds.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Siete armaduras, una por pilar. Protegen como el hierro; lo propio es lo que suman a la respuesta de cada clase. */
public final class Armaduras {
    private static final DeferredRegister<Item> OBJETOS = DeferredRegister.create(ForgeRegistries.ITEMS, CodeCinis.ID);
    private static final String[] PIEZA = {"casco", "peto", "pantalones", "botas"};
    private static final ArmorItem.Type[] TIPO = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private Armaduras() { }

    /** El material de un pilar. Su nombre lleva el del mod: así Minecraft encuentra su hoja. */
    public record De(Pillar pilar) implements ArmorMaterial {
        private boolean blanda() { return pilar == Pillar.SOMBRAS || pilar == Pillar.OFICIO; }
        @Override public int getDurabilityForType(ArmorItem.Type t) { return switch (t) { case HELMET -> 11; case CHESTPLATE -> 16; case LEGGINGS -> 15; default -> 13; } * 17; }
        @Override public int getDefenseForType(ArmorItem.Type t) { return switch (t) { case HELMET, BOOTS -> 2; case CHESTPLATE -> 6; default -> 5; }; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public SoundEvent getEquipSound() { return blanda() ? SoundEvents.ARMOR_EQUIP_LEATHER : pilar == Pillar.VIRTUD ? SoundEvents.ARMOR_EQUIP_GOLD : SoundEvents.ARMOR_EQUIP_IRON; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(blanda() ? Items.LEATHER : pilar == Pillar.ALQUIMIA ? Items.COPPER_INGOT : Items.IRON_INGOT); }
        @Override public String getName() { return CodeCinis.ID + ":" + pilar.getSerializedName(); }
        @Override public float getToughness() { return 0; }
        @Override public float getKnockbackResistance() { return 0; }
    }

    public static void conecta(IEventBus bus) {
        for (Pillar q : Pillar.values()) { De m = new De(q); for (int i = 0; i < 4; i++) { ArmorItem.Type t = TIPO[i]; OBJETOS.register(PIEZA[i] + "_de_" + q.getSerializedName(), () -> new ArmorItem(m, t, new Item.Properties())); } } OBJETOS.register(bus);
    }
    /** De qué pilar es esa pieza, o nulo. */
    public static Pillar pilar(ItemStack s) { return s.getItem() instanceof ArmorItem a && a.getMaterial() instanceof De d ? d.pilar() : null; }
    /** Si ese pilar es de esa clase. */
    public static boolean suyo(int clase, Pillar q) {
        var l = com.codecinis.viva.Lista.de(clase); if (l != null) return (l.pilares & q.bit()) != 0;
        return switch (clase) { case 41 -> q == Pillar.OFICIO || q == Pillar.ALQUIMIA; case 42 -> q == Pillar.CORRUPCION || q == Pillar.SOMBRAS; case 43 -> q == Pillar.OFICIO || q == Pillar.TEMPLE; case 44 -> q == Pillar.ALQUIMIA || q == Pillar.OFICIO; default -> false; };
    }
    /** Lleva las cuatro del mismo pilar. */
    public static boolean completa(net.minecraft.world.entity.player.Player p, Pillar q) { for (ItemStack s : p.getArmorSlots()) if (pilar(s) != q) return false; return true; }
}
