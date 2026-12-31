package com.codecinis.maestro;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

/** Lo que deja un esbirro: su espora, que se siembra, o su sombrero. De qué hongo es va en un número. */
public final class HongoItem extends Item {
    private static final String HONGO = "h", OTRO = "m";

    public HongoItem(Properties p) { super(p); }

    public static ItemStack de(RegistryObject<Item> cual, int hongo) {
        ItemStack s = new ItemStack(cual.get());
        s.getOrCreateTag().putByte(HONGO, (byte) hongo);
        return s;
    }

    /** El que acompaña, o −1. */
    public static ItemStack de(RegistryObject<Item> cual, int hongo, int otro) { ItemStack s = de(cual, hongo); if (otro >= 0 && otro != hongo) s.getTag().putByte(OTRO, (byte) (otro + 1)); return s; }
    public static int otro(ItemStack s) { int o = s.getTag() == null ? -1 : s.getTag().getByte(OTRO) - 1; return o >= Hongo.CUANTOS || o == hongo(s) ? -1 : o; }

    public static int hongo(ItemStack s) {
        int h = s.getTag() == null ? 0 : s.getTag().getByte(HONGO);
        return h < 0 || h >= Hongo.CUANTOS ? 0 : h;
    }

    @Override public Component getName(ItemStack s) { Component n = Component.translatable(getDescriptionId() + "." + Hongo.CLAVE[hongo(s)]); return otro(s) < 0 ? n : Component.translatable("codecinis.maestro.mezcla", n, Component.translatable("codecinis.maestro.con." + Hongo.CLAVE[otro(s)])); }
}
