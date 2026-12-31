package com.codecinis.client.mas;

import com.codecinis.core.duelo.Naipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

/** El dibujo chico de cada carta en las listas del Cuaderno. El duelo se juega en {@link com.codecinis.client.duelo.PantallaContienda}. */
final class PantallaDuelo {
    private PantallaDuelo() { }
    static ItemStack icono(Naipes.Naipe n) {
        if (n.mundo()) { Item i = BuiltInRegistries.ITEM.get(new ResourceLocation(n.id().substring(2) + "_spawn_egg")); if (i != Items.AIR) return new ItemStack(i); }
        return new ItemStack(switch (n.tipo()) { case CRIATURA -> switch (n.id()) { case "hongo" -> Items.BROWN_MUSHROOM; case "abeja" -> Items.HONEYCOMB; case "arana" -> Items.SPIDER_EYE; case "serpiente" -> Items.VINE; case "ciervo" -> Items.STICK; case "lobo" -> Items.BONE; case "zorro" -> Items.SWEET_BERRIES; case "cuervo" -> Items.FEATHER; case "sobre" -> Items.PAPER; case "caballero" -> Items.IRON_SWORD; case "grabadora" -> Items.JUKEBOX; case "sota" -> Items.LEATHER_CHESTPLATE; case "comodin" -> Items.BELL; default -> Items.ARMOR_STAND; }; case SUELO -> switch (n.id()) { case "lava" -> Items.LAVA_BUCKET; case "nieve" -> Items.SNOW_BLOCK; case "desierto" -> Items.SAND; case "cueva" -> Items.DEEPSLATE; default -> Items.GRASS_BLOCK; }; case CONJURO -> Items.AMETHYST_SHARD; case PACTO -> Items.WRITABLE_BOOK; case COSA -> n.id().equals("escudo") ? Items.SHIELD : Items.CHEST; });
    }
}
